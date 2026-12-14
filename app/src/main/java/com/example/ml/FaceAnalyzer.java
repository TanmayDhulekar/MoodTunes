package com.example.ml;

import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RectF;
import android.media.Image;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.view.PreviewView;
import androidx.camera.view.transform.CoordinateTransform;
import androidx.camera.view.transform.ImageProxyTransformFactory;
import androidx.camera.view.transform.OutputTransform;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * CameraX ImageAnalysis.Analyzer using ML Kit FaceDetection + CoordinateTransform for
 * FaceOverlayView bounding boxes and 300ms throttled TensorFlow Lite FER+ inference.
 */
public class FaceAnalyzer implements ImageAnalysis.Analyzer {

    public interface Listener {
        void onFace(List<RectF> boxes);
    }

    public interface EmotionListener {
        void onEmotion(float[] probabilities, Bitmap faceCrop);
    }

    private static final String TAG = "FaceAnalyzer";
    private static final long CLASSIFY_INTERVAL_MS = 300L;

    private final FaceDetector detector;
    private final Listener listener;
    private final PreviewView cameraView;
    @Nullable
    private final EmotionClassifier classifier;
    private final EmotionListener emotionListener;
    private final ExecutorService inferenceExecutor = Executors.newSingleThreadExecutor();
    private final AtomicBoolean busy = new AtomicBoolean(false);
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private long lastClassifyTime = 0L;

    public FaceAnalyzer(
            Listener listener,
            PreviewView cameraView,
            @Nullable EmotionClassifier classifier,
            EmotionListener emotionListener) {
        this.listener = listener;
        this.cameraView = cameraView;
        this.classifier = classifier;
        this.emotionListener = emotionListener;

        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .build();
        detector = FaceDetection.getClient(options);
    }

    @OptIn(markerClass = ExperimentalGetImage.class)
    @Override
    public void analyze(@NonNull ImageProxy imageProxy) {
        if (closed.get()) {
            imageProxy.close();
            return;
        }

        Image mediaImage = imageProxy.getImage();
        if (mediaImage == null) {
            imageProxy.close();
            return;
        }

        int rotation = imageProxy.getImageInfo().getRotationDegrees();
        InputImage image = InputImage.fromMediaImage(mediaImage, rotation);

        detector.process(image).addOnSuccessListener(faces -> {
            boolean handedOff = false;
            try {
                OutputTransform target = cameraView.getOutputTransform();
                if (target == null) return;

                ImageProxyTransformFactory factory = new ImageProxyTransformFactory();
                factory.setUsingRotationDegrees(true);
                OutputTransform source = factory.getOutputTransform(imageProxy);
                CoordinateTransform transform = new CoordinateTransform(source, target);

                List<RectF> boxes = new ArrayList<>();
                Face largest = null;

                for (Face face : faces) {
                    RectF box = new RectF(face.getBoundingBox());
                    transform.mapRect(box);
                    boxes.add(box);
                    if (largest == null || area(face) > area(largest)) {
                        largest = face;
                    }
                }

                if (listener != null) {
                    listener.onFace(boxes);
                }

                long now = SystemClock.elapsedRealtime();
                if (largest != null
                        && classifier != null
                        && emotionListener != null
                        && now - lastClassifyTime >= CLASSIFY_INTERVAL_MS
                        && busy.compareAndSet(false, true)) {
                    lastClassifyTime = now;
                    Rect faceRect = new Rect(largest.getBoundingBox());
                    try {
                        inferenceExecutor.execute(() -> {
                            try {
                                Bitmap crop = cropFace(imageProxy, rotation, faceRect);
                                if (crop != null && !closed.get()) {
                                    float[] probs = classifier.classify(crop);
                                    emotionListener.onEmotion(probs, crop);
                                }
                            } catch (Exception e) {
                                Log.e(TAG, "Classification failed", e);
                            } finally {
                                busy.set(false);
                                imageProxy.close();
                            }
                        });
                        handedOff = true;
                    } catch (RejectedExecutionException e) {
                        busy.set(false);
                        Log.w(TAG, "Classification task rejected after close", e);
                    }
                }
            } finally {
                if (!handedOff) {
                    imageProxy.close();
                }
            }
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Detection failed", e);
            imageProxy.close();
        });
    }

    private static int area(Face f) {
        Rect r = f.getBoundingBox();
        return r.width() * r.height();
    }

    @Nullable
    private Bitmap cropFace(ImageProxy imageProxy, int rotation, Rect faceRect) {
        Bitmap full = imageProxy.toBitmap();
        Matrix m = new Matrix();
        m.postRotate(rotation);
        Bitmap upright = Bitmap.createBitmap(full, 0, 0, full.getWidth(), full.getHeight(), m, true);
        int left = Math.max(0, faceRect.left);
        int top = Math.max(0, faceRect.top);
        int right = Math.min(upright.getWidth(), faceRect.right);
        int bottom = Math.min(upright.getHeight(), faceRect.bottom);
        if (right - left < 20 || bottom - top < 20) return null;
        return Bitmap.createBitmap(upright, left, top, right - left, bottom - top);
    }

    public void close() {
        if (closed.compareAndSet(false, true)) {
            inferenceExecutor.shutdownNow();
            detector.close();
        }
    }
}
