package com.example;

import android.Manifest;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.data.MoodRepository;
import com.example.data.SongRepository;
import com.example.model.EmotionType;
import com.example.model.MoodCategory;
import com.example.model.Song;
import com.example.music.MusicPlayer;
import com.example.ui.FullPlayerDialogHelper;
import com.example.ui.HomeTabController;
import com.example.ui.LibraryTabController;
import com.example.ui.MoodAtmosphereView;
import com.example.ui.PersonalTabController;
import com.example.ui.QueueBottomSheetFragment;
import com.example.ui.ScanTabController;
import com.example.ui.TrendsTabController;
import com.example.util.AlbumArtCache;
import com.example.util.HapticUtil;
import com.example.util.LocalAudioImporter;

import java.util.List;

/**
 * Unified MoodTunes MainActivity:
 * Cyber-Obsidian 5-Tab Navigation + Search sub-view + Persistent Mini-Player +
 * CameraX/ML Kit/FER+ TFLite Scanner + Room Local Music & SAF Import.
 */

public class MainActivity extends AppCompatActivity {

    public static final int TAB_HOME = 0;
    public static final int TAB_TRENDS = 1;
    public static final int TAB_SCAN = 2;
    public static final int TAB_LIBRARY = 3;
    public static final int TAB_PERSONAL = 4;
    public static final int TAB_SEARCH = 5;

    private MoodRepository moodRepository;
    private SongRepository songRepository;
    private MusicPlayer musicPlayer;

    private MoodAtmosphereView moodAtmosphereView;
    private View viewTabHome, viewTabTrends, viewTabScan, viewTabLibrary, viewTabPersonal, viewTabNavigate;

    private ImageView navIconHome, navIconTrends, navIconLibrary, navIconPersonal;
    private TextView navTextHome, navTextTrends, navTextLibrary, navTextPersonal;

    private View layoutMiniPlayer;
    private ImageView miniCover, miniBtnPlayPause, miniBtnQueue;
    private TextView tvMiniTitle, tvMiniArtist;
    private ProgressBar miniProgress;

    private HomeTabController homeController;
    private TrendsTabController trendsController;
    private ScanTabController scanController;
    private LibraryTabController libraryController;
    private PersonalTabController personalController;

    private int activeTab = TAB_HOME;
    private String pendingImportMood = MoodCategory.NATURAL;

    private final ActivityResultLauncher<String[]> audioImportLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), this::onAudioUrisPicked);

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (scanController != null) {
                    scanController.onCameraPermissionResult(Boolean.TRUE.equals(granted));
                }
            });

    private final MusicPlayer.PlaybackCallback playbackCallback = new MusicPlayer.PlaybackCallback() {
        @Override
        public void onTrackChanged(Song song) {
            runOnUiThread(() -> {
                updateMiniPlayerUi();
                if (song != null) {
                    moodAtmosphereView.setMood(EmotionType.fromMoodCategory(song.getMood()));
                }
                if (libraryController != null) {
                    libraryController.updatePlaybackState(song, musicPlayer.isPlaying());
                }
                if (homeController != null && activeTab == TAB_HOME) {
                    homeController.refresh();
                }
            });
        }

        @Override
        public void onPlaybackStateChanged(boolean isPlaying) {
            runOnUiThread(() -> {
                updateMiniPlayerUi();
                if (libraryController != null) {
                    libraryController.updatePlaybackState(musicPlayer.getCurrentSong(), isPlaying);
                }
            });
        }

        @Override
        public void onProgressUpdate(long currentMs, long totalMs) {
            runOnUiThread(() -> {
                if (totalMs > 0) {
                    miniProgress.setMax((int) totalMs);
                    miniProgress.setProgress((int) Math.min(currentMs, totalMs));
                }
            });
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        moodRepository = MoodRepository.getInstance(this);
        songRepository = new SongRepository(this);
        musicPlayer = MusicPlayer.getInstance(this);

        bindViews();
        initControllers();
        setupNavigation();
        setupMiniPlayer();
        setupBackNavigation();

        switchToTab(TAB_HOME);
        refreshAllTabs();
    }

    @Override
    protected void onStart() {
        super.onStart();
        musicPlayer.addCallback(playbackCallback);
        updateMiniPlayerUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAllTabs();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (scanController != null) {
            scanController.stopCameraScan();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        musicPlayer.removeCallback(playbackCallback);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (scanController != null) {
            scanController.release();
        }
    }

    private void bindViews() {
        moodAtmosphereView = findViewById(R.id.view_mood_atmosphere);
        viewTabHome = findViewById(R.id.view_tab_home);
        viewTabNavigate = findViewById(R.id.view_tab_navigate);
        viewTabScan = findViewById(R.id.view_tab_scan);
        viewTabLibrary = findViewById(R.id.view_tab_library);
        viewTabPersonal = findViewById(R.id.view_tab_personal);
        viewTabTrends = findViewById(R.id.view_tab_trends);

        navIconHome = findViewById(R.id.nav_icon_home);
        navIconTrends = findViewById(R.id.nav_icon_trends);
        navIconLibrary = findViewById(R.id.nav_icon_library);
        navIconPersonal = findViewById(R.id.nav_icon_personal);

        navTextHome = findViewById(R.id.nav_text_home);
        navTextTrends = findViewById(R.id.nav_text_trends);
        navTextLibrary = findViewById(R.id.nav_text_library);
        navTextPersonal = findViewById(R.id.nav_text_personal);

        layoutMiniPlayer = findViewById(R.id.layout_mini_player);
        miniCover = findViewById(R.id.mini_player_cover);
        tvMiniTitle = findViewById(R.id.tv_mini_title);
        tvMiniArtist = findViewById(R.id.tv_mini_artist);
        miniBtnPlayPause = findViewById(R.id.mini_btn_play_pause);
        miniBtnQueue = findViewById(R.id.mini_btn_queue);
        miniProgress = findViewById(R.id.mini_player_progress);
    }

    private void initControllers() {
        homeController = new HomeTabController(
                this, viewTabHome, viewTabNavigate, songRepository, moodRepository, musicPlayer,
                new HomeTabController.Host() {
                    @Override
                    public void switchToTab(int tabId) {
                        MainActivity.this.switchToTab(tabId);
                    }

                    @Override
                    public void launchAudioImport(String defaultMood) {
                        MainActivity.this.launchAudioImport(defaultMood);
                    }

                    @Override
                    public void onLibraryMutated() {
                        refreshAllTabs();
                    }
                });

        trendsController = new TrendsTabController(
                this, viewTabTrends, moodRepository, songRepository, musicPlayer,
                new TrendsTabController.Host() {
                    @Override
                    public void switchToTab(int tabId) {
                        MainActivity.this.switchToTab(tabId);
                    }

                    @Override
                    public void onMoodSelectedAtmosphere(EmotionType emotion) {
                        moodAtmosphereView.setMood(emotion);
                    }
                });

        scanController = new ScanTabController(
                this, viewTabScan, songRepository, moodRepository, musicPlayer,
                new ScanTabController.Host() {
                    @Override
                    public void requestCameraPermission() {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
                    }

                    @Override
                    public void onMoodDetected(EmotionType emotion, float confidence) {
                        moodAtmosphereView.setMood(emotion);
                        if (trendsController != null) trendsController.refresh();
                        if (personalController != null) personalController.refresh();
                    }
                });

        libraryController = new LibraryTabController(
                this, viewTabLibrary, songRepository, moodRepository, musicPlayer,
                new LibraryTabController.Host() {
                    @Override
                    public void launchAudioImport(String defaultMood) {
                        MainActivity.this.launchAudioImport(defaultMood);
                    }

                    @Override
                    public void onLibraryMutated() {
                        refreshAllTabs();
                    }
                });

        personalController = new PersonalTabController(
                this, viewTabPersonal, moodRepository, songRepository, musicPlayer,
                new PersonalTabController.Host() {
                    @Override
                    public void switchToTab(int tabId) {
                        MainActivity.this.switchToTab(tabId);
                    }

                    @Override
                    public void openCreatePlaylistDialog() {
                        libraryController.showCreatePlaylistDialog();
                    }
                });
    }

    private void setupNavigation() {
        findViewById(R.id.nav_item_home).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            switchToTab(TAB_HOME);
        });
        findViewById(R.id.nav_item_trends).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            switchToTab(TAB_TRENDS);
        });
        findViewById(R.id.nav_item_center_scan).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            switchToTab(TAB_SCAN);
        });
        findViewById(R.id.nav_item_library).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            switchToTab(TAB_LIBRARY);
        });
        findViewById(R.id.nav_item_personal).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            switchToTab(TAB_PERSONAL);
        });
    }

    private void setupMiniPlayer() {
        layoutMiniPlayer.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            FullPlayerDialogHelper.show(this, musicPlayer, songRepository, moodRepository, this::refreshAllTabs);
        });
        miniBtnPlayPause.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            musicPlayer.togglePlayPause();
        });
        miniBtnQueue.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            new QueueBottomSheetFragment().show(getSupportFragmentManager(), "main_queue_sheet");
        });
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (activeTab != TAB_HOME) {
                    switchToTab(TAB_HOME);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    public void switchToTab(int tabId) {
        if (activeTab == TAB_SCAN && tabId != TAB_SCAN && scanController != null) {
            scanController.stopCameraScan();
        }
        activeTab = tabId;

        viewTabHome.setVisibility(tabId == TAB_HOME ? View.VISIBLE : View.GONE);
        viewTabTrends.setVisibility(tabId == TAB_TRENDS ? View.VISIBLE : View.GONE);
        viewTabScan.setVisibility(tabId == TAB_SCAN ? View.VISIBLE : View.GONE);
        viewTabLibrary.setVisibility(tabId == TAB_LIBRARY ? View.VISIBLE : View.GONE);
        viewTabPersonal.setVisibility(tabId == TAB_PERSONAL ? View.VISIBLE : View.GONE);
        viewTabNavigate.setVisibility(tabId == TAB_SEARCH ? View.VISIBLE : View.GONE);

        updateBottomNavStyling(tabId);

        if (tabId == TAB_HOME && homeController != null) homeController.refresh();
        if (tabId == TAB_TRENDS && trendsController != null) trendsController.refresh();
        if (tabId == TAB_SCAN && scanController != null) scanController.onTabSelected();
        if (tabId == TAB_LIBRARY && libraryController != null) libraryController.refresh();
        if (tabId == TAB_PERSONAL && personalController != null) personalController.refresh();
    }

    private void updateBottomNavStyling(int tabId) {
        int activeColor = ContextCompat.getColor(this, R.color.theme_primary);
        int inactiveColor = ContextCompat.getColor(this, R.color.text_secondary);

        navIconHome.setColorFilter(tabId == TAB_HOME ? activeColor : inactiveColor);
        navTextHome.setTextColor(tabId == TAB_HOME ? activeColor : inactiveColor);

        navIconTrends.setColorFilter(tabId == TAB_TRENDS ? activeColor : inactiveColor);
        navTextTrends.setTextColor(tabId == TAB_TRENDS ? activeColor : inactiveColor);

        navIconLibrary.setColorFilter(tabId == TAB_LIBRARY ? activeColor : inactiveColor);
        navTextLibrary.setTextColor(tabId == TAB_LIBRARY ? activeColor : inactiveColor);

        navIconPersonal.setColorFilter(tabId == TAB_PERSONAL ? activeColor : inactiveColor);
        navTextPersonal.setTextColor(tabId == TAB_PERSONAL ? activeColor : inactiveColor);
    }

    private void launchAudioImport(String defaultMood) {
        this.pendingImportMood = MoodCategory.normalizeMood(defaultMood);
        if (MoodCategory.ALL.equalsIgnoreCase(this.pendingImportMood)) {
            this.pendingImportMood = MoodCategory.NATURAL;
        }
        audioImportLauncher.launch(new String[]{"audio/*"});
    }

    private void onAudioUrisPicked(List<Uri> uris) {
        if (uris == null || uris.isEmpty()) return;
        String targetMood = pendingImportMood;
        LocalAudioImporter.importUrisAsync(this, uris, targetMood, songRepository, insertedCount -> {
            if (isFinishing() || isDestroyed()) return;
            if (insertedCount > 0) {
                Toast.makeText(this,
                        "Imported " + insertedCount + " local song(s) as " + MoodCategory.getLabelForMood(targetMood),
                        Toast.LENGTH_SHORT).show();
                refreshAllTabs();
            } else {
                Toast.makeText(this, "Selected song(s) are already in your library", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void refreshAllTabs() {
        if (homeController != null) homeController.refresh();
        if (trendsController != null) trendsController.refresh();
        if (libraryController != null) libraryController.refresh();
        if (personalController != null) personalController.refresh();
        updateMiniPlayerUi();
    }

    private void updateMiniPlayerUi() {
        Song current = musicPlayer.getCurrentSong();
        boolean playing = musicPlayer.isPlaying();
        if (current == null) {
            layoutMiniPlayer.setVisibility(View.GONE);
            return;
        }
        layoutMiniPlayer.setVisibility(View.VISIBLE);
        tvMiniTitle.setText(current.getTitle());
        tvMiniArtist.setText(current.getArtist() + " • " + MoodCategory.getLabelForMood(current.getMood()));
        AlbumArtCache.loadInto(this, current, miniCover);
        miniBtnPlayPause.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
        long dur = musicPlayer.getDuration();
        long pos = musicPlayer.getCurrentPosition();
        if (dur > 0) {
            miniProgress.setMax((int) dur);
            miniProgress.setProgress((int) Math.min(pos, dur));
        }
    }
}
