package com.example.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.example.R;
import com.example.data.MoodRepository;
import com.example.data.SongRepository;
import com.example.ml.EmotionClassifier;
import com.example.ml.FaceAnalyzer;
import com.example.model.EmotionType;
import com.example.model.MoodCategory;
import com.example.model.Song;
import com.example.music.MusicPlayer;
import com.example.util.HapticUtil;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Controller for AI Mood Scanner tab:
 * CameraX PreviewView + ML Kit FaceDetection + FaceOverlayView bounding boxes +
 * TensorFlow Lite FER+ EmotionClassifier (with 1.25s stabilization debounce and graceful fallback).
 */
public class ScanTabController {

    public interface Host {
        void requestCameraPermission();
        void onMoodDetected(EmotionType emotion, float confidence);
    }

    private static final String TAG = "ScanTabController";
    private static final long STABILIZATION_MS = 1250L;
    private static final long DETECTION_COOLDOWN_MS = 3500L;
    private static final long NO_FACE_TIMEOUT_MS = 3500L;

    private final AppCompatActivity activity;
    private final SongRepository songRepository;
    private final MoodRepository moodRepository;
    private final MusicPlayer musicPlayer;
    private final Host host;

    private final View layoutTfliteMissing, layoutCameraPrompt, layoutFaceException;
    private final PreviewView previewView;
    private final FaceOverlayView faceOverlayView;
    private final TextView tvStatusChip, tvModelTag, tvCameraPromptText, tvFaceExceptionMsg;
    private final Button btnStartScan, btnPlayMoodSongs;
    private final SwitchCompat switchAutoPlay;

    private final ExecutorService cameraExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private EmotionClassifier classifier;
    private FaceAnalyzer faceAnalyzer;
    private ProcessCameraProvider cameraProvider;

    private boolean isScanning = false;
    private boolean autoPlayEnabled = true;
    private String lastMoodLabel = MoodCategory.HAPPY;

    private String candidateMood = null;
    private long candidateStartMs = 0L;
    private long lastCommittedTimeMs = 0L;
    private long scanStartedAtMs = 0L;
    private long lastFaceSeenAtMs = 0L;

    private final Runnable faceWatchdogRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isScanning) return;
            long now = SystemClock.elapsedRealtime();
            if (lastFaceSeenAtMs == 0L && now - scanStartedAtMs > NO_FACE_TIMEOUT_MS) {
                showFaceException("No face detected in frame. Ensure good lighting or pick your mood manually.");
            } else if (lastFaceSeenAtMs > 0L && now - lastFaceSeenAtMs > NO_FACE_TIMEOUT_MS) {
                showFaceException("Face moved out of frame. Tap Retry or choose your mood below.");
            } else {
                mainHandler.postDelayed(this, 600L);
            }
        }
    };

    public ScanTabController(AppCompatActivity activity,
                             View root,
                             SongRepository songRepository,
                             MoodRepository moodRepository,
                             MusicPlayer musicPlayer,
                             Host host) {
        this.activity = activity;
        this.songRepository = songRepository;
        this.moodRepository = moodRepository;
        this.musicPlayer = musicPlayer;
        this.host = host;

        layoutTfliteMissing = root.findViewById(R.id.layout_tflite_missing_banner);
        layoutCameraPrompt = root.findViewById(R.id.layout_camera_prompt);
        layoutFaceException = root.findViewById(R.id.layout_face_exception);
        previewView = root.findViewById(R.id.camera_preview_view);
        faceOverlayView = root.findViewById(R.id.face_overlay_view);
        tvStatusChip = root.findViewById(R.id.tv_scanner_status_chip);
        tvModelTag = root.findViewById(R.id.tv_scanner_model_tag);
        tvCameraPromptText = root.findViewById(R.id.tv_camera_prompt_text);
        tvFaceExceptionMsg = root.findViewById(R.id.tv_face_exception_msg);
        btnStartScan = root.findViewById(R.id.btn_start_scan);
        btnPlayMoodSongs = root.findViewById(R.id.btn_scanner_play_mood);
        switchAutoPlay = root.findViewById(R.id.switch_auto_play);

        autoPlayEnabled = moodRepository.getUserProfile().isAutoPlayOnDetection();
        switchAutoPlay.setChecked(autoPlayEnabled);

        initClassifierIfPresent();
        setupListeners(root);
    }

    private void initClassifierIfPresent() {
        if (EmotionClassifier.isModelAssetPresent(activity)) {
            try {
                classifier = new EmotionClassifier(activity);
                layoutTfliteMissing.setVisibility(View.GONE);
                tvModelTag.setText("FER+ TFLite Ready");
                return;
            } catch (Exception e) {
                Log.w(TAG, "Failed to initialize TFLite classifier", e);
            }
        }
        classifier = null;
        layoutTfliteMissing.setVisibility(View.VISIBLE);
        tvModelTag.setText("Face Box Only");
    }

    private void setupListeners(View root) {
        root.findViewById(R.id.btn_refresh_scan).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            initClassifierIfPresent();
            if (isScanning) {
                stopCameraScan();
            }
            startScanRequested();
        });

        btnStartScan.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            if (isScanning) {
                stopCameraScan();
            } else {
                startScanRequested();
            }
        });

        root.findViewById(R.id.btn_retry_face_scan).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            layoutFaceException.setVisibility(View.GONE);
            lastFaceSeenAtMs = SystemClock.elapsedRealtime();
            scanStartedAtMs = SystemClock.elapsedRealtime();
            mainHandler.removeCallbacks(faceWatchdogRunnable);
            mainHandler.postDelayed(faceWatchdogRunnable, 800L);
        });

        switchAutoPlay.setOnCheckedChangeListener((buttonView, isChecked) -> {
            autoPlayEnabled = isChecked;
            moodRepository.getUserProfile().setAutoPlayOnDetection(isChecked);
            moodRepository.saveProfilePreferences();
        });

        // Manual Mood Fallback Tiles inside face-exception overlay
        root.findViewById(R.id.btn_manual_mood_happy).setOnClickListener(v -> selectManualMood(v, MoodCategory.HAPPY));
        root.findViewById(R.id.btn_manual_mood_natural).setOnClickListener(v -> selectManualMood(v, MoodCategory.NATURAL));
        root.findViewById(R.id.btn_manual_mood_sad).setOnClickListener(v -> selectManualMood(v, MoodCategory.SAD));
        root.findViewById(R.id.btn_manual_mood_angry).setOnClickListener(v -> selectManualMood(v, MoodCategory.ANGRY));

        // Calibration bar below scanner
        root.findViewById(R.id.btn_calib_happy).setOnClickListener(v -> selectManualMood(v, MoodCategory.HAPPY));
        root.findViewById(R.id.btn_calib_natural).setOnClickListener(v -> selectManualMood(v, MoodCategory.NATURAL));
        root.findViewById(R.id.btn_calib_sad).setOnClickListener(v -> selectManualMood(v, MoodCategory.SAD));
        root.findViewById(R.id.btn_calib_angry).setOnClickListener(v -> selectManualMood(v, MoodCategory.ANGRY));

        btnPlayMoodSongs.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            playSongsForMood(lastMoodLabel, true);
        });
    }

    public void onTabSelected() {
        initClassifierIfPresent();
        autoPlayEnabled = moodRepository.getUserProfile().isAutoPlayOnDetection();
        switchAutoPlay.setChecked(autoPlayEnabled);
    }

    public void startScanRequested() {
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            host.requestCameraPermission();
        }
    }

    public void onCameraPermissionResult(boolean granted) {
        if (granted) {
            startCamera();
        } else {
            tvCameraPromptText.setText("Camera permission is required for live face scanning. You can also calibrate your mood manually below.");
            Toast.makeText(activity, "Camera permission denied — manual mood calibration ready", Toast.LENGTH_SHORT).show();
        }
    }

    private void startCamera() {
        layoutCameraPrompt.setVisibility(View.GONE);
        layoutFaceException.setVisibility(View.GONE);
        isScanning = true;
        candidateMood = null;
        candidateStartMs = 0L;
        scanStartedAtMs = SystemClock.elapsedRealtime();
        lastFaceSeenAtMs = 0L;
        btnStartScan.setText(R.string.btn_stop_scan);
        tvStatusChip.setText("Aligning face...");

        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(activity);
        future.addListener(() -> {
            if (!isScanning || activity.isFinishing() || activity.isDestroyed()) return;
            try {
                cameraProvider = future.get();
                bindCameraUseCases();
            } catch (Exception e) {
                Log.e(TAG, "Camera provider unavailable", e);
                tvStatusChip.setText("Camera unavailable");
                showFaceException("Could not open camera on this device. Choose a mood manually below.");
            }
        }, ContextCompat.getMainExecutor(activity));

        mainHandler.removeCallbacks(faceWatchdogRunnable);
        mainHandler.postDelayed(faceWatchdogRunnable, 1000L);
    }

    private void bindCameraUseCases() {
        if (cameraProvider == null) return;
        cameraProvider.unbindAll();

        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        ImageAnalysis analysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();

        if (faceAnalyzer != null) {
            faceAnalyzer.close();
        }

        faceAnalyzer = new FaceAnalyzer(
                this::onFaceBoxesDetected,
                previewView,
                classifier,
                this::onEmotionInferred
        );
        analysis.setAnalyzer(cameraExecutor, faceAnalyzer);

        CameraSelector selector = CameraSelector.DEFAULT_FRONT_CAMERA;
        try {
            if (!cameraProvider.hasCamera(selector)) {
                selector = CameraSelector.DEFAULT_BACK_CAMERA;
            }
            cameraProvider.bindToLifecycle(activity, selector, preview, analysis);
        } catch (Exception e) {
            Log.e(TAG, "Failed to bind camera use cases", e);
            tvStatusChip.setText("Camera error");
            showFaceException("No active camera feed available. Use manual mood tiles below.");
        }
    }

    private void onFaceBoxesDetected(List<RectF> boxes) {
        mainHandler.post(() -> {
            if (!isScanning) return;
            faceOverlayView.update(boxes);
            if (boxes != null && !boxes.isEmpty()) {
                lastFaceSeenAtMs = SystemClock.elapsedRealtime();
                if (layoutFaceException.getVisibility() == View.VISIBLE) {
                    layoutFaceException.setVisibility(View.GONE);
                }
                if (classifier == null) {
                    tvStatusChip.setText("Face tracked • Model missing");
                }
            }
        });
    }

    private void onEmotionInferred(float[] probabilities, Bitmap faceCrop) {
        if (probabilities == null || probabilities.length == 0) return;

        int bestIdx = 0;
        for (int i = 1; i < probabilities.length && i < EmotionClassifier.LABELS.length; i++) {
            if (probabilities[i] > probabilities[bestIdx]) {
                bestIdx = i;
            }
        }
        String rawLabel = EmotionClassifier.LABELS[bestIdx];
        String mappedMood = MoodCategory.getMoodFromEmotion(rawLabel);
        float confidence = probabilities[bestIdx];
        long now = SystemClock.elapsedRealtime();

        mainHandler.post(() -> {
            if (!isScanning) return;
            tvStatusChip.setText(MoodCategory.getEmojiForMood(mappedMood) + " "
                    + mappedMood + " (" + Math.round(confidence * 100f) + "%)");

            if (!mappedMood.equals(candidateMood)) {
                candidateMood = mappedMood;
                candidateStartMs = now;
            } else if (now - candidateStartMs >= STABILIZATION_MS
                    && now - lastCommittedTimeMs >= DETECTION_COOLDOWN_MS) {
                lastCommittedTimeMs = now;
                commitDetectedMood(mappedMood, confidence, "Face Scan");
            }
        });
    }

    private void selectManualMood(View v, String mood) {
        HapticUtil.performSuccessTick(v);
        layoutFaceException.setVisibility(View.GONE);
        commitDetectedMood(mood, 1.0f, "Manual Calibration");
    }

    private void commitDetectedMood(String mood, float confidence, String source) {
        lastMoodLabel = mood;
        EmotionType emotionType = EmotionType.fromMoodCategory(mood);
        tvStatusChip.setText(MoodCategory.getEmojiForMood(mood) + " Locked: " + mood);
        btnPlayMoodSongs.setText("Play " + mood + " Songs");
        host.onMoodDetected(emotionType, confidence);

        if ("Face Scan".equals(source)) {
            stopCameraScan();
            Toast.makeText(activity,
                    "Detected " + MoodCategory.getLabelForMood(mood) + " (" + Math.round(confidence * 100f) + "%)",
                    Toast.LENGTH_SHORT).show();
        }

        songRepository.getSongsByPrimaryBucket(mood, matched -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            String sTitle = matched.isEmpty() ? "" : matched.get(0).getTitle();
            String sArtist = matched.isEmpty() ? "" : matched.get(0).getArtist();
            int sId = matched.isEmpty() ? 0 : matched.get(0).getId();
            moodRepository.addMoodRecord(emotionType, confidence, source, sTitle, sArtist, sId);

            if (autoPlayEnabled || !"Face Scan".equals(source)) {
                playSongsForMood(mood, false);
            }
        });
    }

    private void playSongsForMood(String mood, boolean forceToastOnFallback) {
        songRepository.getSongsByPrimaryBucket(mood, matched -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (!matched.isEmpty()) {
                List<Song> queue = new ArrayList<>(matched);
                Collections.shuffle(queue);
                musicPlayer.playPlaylist(queue, 0);
                Toast.makeText(activity,
                        "Playing " + queue.size() + " " + mood.toLowerCase(Locale.ROOT) + " track(s)",
                        Toast.LENGTH_SHORT).show();
            } else {
                songRepository.getAllSongs(all -> {
                    if (all.isEmpty()) {
                        Toast.makeText(activity,
                                "No local songs imported yet. Import audio files in Home or Library.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        List<Song> queue = new ArrayList<>(all);
                        Collections.shuffle(queue);
                        musicPlayer.playPlaylist(queue, 0);
                        if (forceToastOnFallback) {
                            Toast.makeText(activity,
                                    "No tracks tagged \"" + mood + "\" yet; playing your local library",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        });
    }

    private void showFaceException(String msg) {
        tvFaceExceptionMsg.setText(msg);
        layoutFaceException.setVisibility(View.VISIBLE);
    }

    public void stopCameraScan() {
        isScanning = false;
        mainHandler.removeCallbacks(faceWatchdogRunnable);
        btnStartScan.setText(R.string.btn_start_scan);
        layoutCameraPrompt.setVisibility(View.VISIBLE);
        faceOverlayView.clear();
        if (cameraProvider != null) {
            try {
                cameraProvider.unbindAll();
            } catch (Exception ignored) {
            }
        }
        if (faceAnalyzer != null) {
            faceAnalyzer.close();
            faceAnalyzer = null;
        }
    }

    public void release() {
        stopCameraScan();
        if (classifier != null) {
            classifier.close();
            classifier = null;
        }
        cameraExecutor.shutdownNow();
    }
}
