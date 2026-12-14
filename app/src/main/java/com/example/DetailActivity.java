package com.example;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.data.MoodRepository;
import com.example.data.SongRepository;
import com.example.model.EmotionType;
import com.example.model.MoodCategory;
import com.example.model.Song;
import com.example.model.UserPlaylist;
import com.example.music.MusicPlayer;
import com.example.ui.FullPlayerDialogHelper;
import com.example.ui.MoodAtmosphereView;
import com.example.ui.QueueBottomSheetFragment;
import com.example.ui.SongAdapter;
import com.example.util.AlbumArtCache;
import com.example.util.HapticUtil;
import com.example.util.LocalAudioImporter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Detail collection view for Mood buckets, Favorites, All Local Songs, and Custom Playlists.
 * Strictly backed by Room SongRepository and Storage Access Framework audio imports.
 */

public class DetailActivity extends AppCompatActivity {

    public static final String EXTRA_MODE = "extra_mode";
    public static final String EXTRA_MOOD = "extra_mood";
    public static final String EXTRA_PLAYLIST_ID = "extra_playlist_id";

    public static final String MODE_MOOD = "mood";
    public static final String MODE_FAVORITES = "favorites";
    public static final String MODE_LOCAL_ALL = "local_all";
    public static final String MODE_PLAYLIST = "playlist";

    private SongRepository songRepository;
    private MoodRepository moodRepository;
    private MusicPlayer musicPlayer;

    private String mode = MODE_MOOD;
    private String selectedMood = MoodCategory.ALL;
    private String playlistId;
    private String searchQuery = "";

    private MoodAtmosphereView atmosphereView;
    private TextView tvHeaderCategory, tvHeroIcon, tvTitle, tvSubtitle, tvTrackCount, tvTracksHeader;
    private View layoutPlaylistActions, btnDeletePlaylist, layoutEmptyCard;
    private TextView tvEmpty;
    private EditText etSearch;
    private View scrollMoods;
    private LinearLayout layoutMoodChips;
    private RecyclerView rvTracks;

    private View layoutMiniPlayer;
    private ImageView imgMiniCover, btnMiniPlay, btnMiniQueue;
    private TextView tvMiniTitle, tvMiniArtist;

    private SongAdapter adapter;
    private List<Song> currentDisplaySongs = new ArrayList<>();

    private final ActivityResultLauncher<String[]> audioPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), this::handlePickedUris);

    private final MusicPlayer.PlaybackCallback playbackCallback = new MusicPlayer.PlaybackCallback() {
        @Override
        public void onTrackChanged(Song song) {
            runOnUiThread(() -> updatePlaybackUi());
        }

        @Override
        public void onPlaybackStateChanged(boolean isPlaying) {
            runOnUiThread(() -> updatePlaybackUi());
        }

        @Override
        public void onProgressUpdate(long currentMs, long totalMs) {
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        songRepository = new SongRepository(this);
        moodRepository = MoodRepository.getInstance(this);
        musicPlayer = MusicPlayer.getInstance(this);

        Intent intent = getIntent();
        if (intent != null) {
            String m = intent.getStringExtra(EXTRA_MODE);
            if (m != null && !m.isEmpty()) mode = m;
            String moodExtra = intent.getStringExtra(EXTRA_MOOD);
            if (moodExtra != null && !moodExtra.isEmpty()) {
                selectedMood = MoodCategory.normalizeMood(moodExtra);
            }
            playlistId = intent.getStringExtra(EXTRA_PLAYLIST_ID);
        }

        bindViews();
        setupRecyclerView();
        buildMoodChips();
        setupListeners();
        renderHeader();
        loadSongs();
        updatePlaybackUi();
    }

    @Override
    protected void onStart() {
        super.onStart();
        musicPlayer.addCallback(playbackCallback);
        updatePlaybackUi();
    }

    @Override
    protected void onStop() {
        super.onStop();
        musicPlayer.removeCallback(playbackCallback);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSongs();
    }

    private void bindViews() {
        atmosphereView = findViewById(R.id.detail_mood_atmosphere);
        tvHeaderCategory = findViewById(R.id.tv_detail_header_category);
        tvHeroIcon = findViewById(R.id.tv_detail_hero_icon);
        tvTitle = findViewById(R.id.tv_detail_title);
        tvSubtitle = findViewById(R.id.tv_detail_subtitle);
        tvTrackCount = findViewById(R.id.tv_detail_track_count);
        tvTracksHeader = findViewById(R.id.tv_tracks_header);

        layoutPlaylistActions = findViewById(R.id.layout_detail_playlist_actions);
        btnDeletePlaylist = findViewById(R.id.btn_detail_delete_playlist);
        layoutEmptyCard = findViewById(R.id.layout_detail_empty_card);
        tvEmpty = findViewById(R.id.tv_detail_empty);
        etSearch = findViewById(R.id.et_detail_search);
        scrollMoods = findViewById(R.id.scroll_detail_moods);
        layoutMoodChips = findViewById(R.id.layout_detail_mood_chips);
        rvTracks = findViewById(R.id.rv_detail_tracks);

        layoutMiniPlayer = findViewById(R.id.layout_detail_mini_player);
        imgMiniCover = findViewById(R.id.img_detail_mini_cover);
        tvMiniTitle = findViewById(R.id.tv_detail_mini_title);
        tvMiniArtist = findViewById(R.id.tv_detail_mini_artist);
        btnMiniQueue = findViewById(R.id.btn_detail_mini_queue);
        btnMiniPlay = findViewById(R.id.btn_detail_mini_play);
    }

    private void setupRecyclerView() {
        adapter = new SongAdapter(new SongAdapter.SongInteractionListener() {
            @Override
            public void onSongClicked(Song song, int position, List<Song> currentList) {
                HapticUtil.performClick(rvTracks);
                musicPlayer.playOrToggle(song, currentList);
                EmotionType type = EmotionType.fromMoodCategory(song.getMood());
                moodRepository.addMoodRecord(type, 0.90f, "Detail Play", song.getTitle(), song.getArtist(), song.getId());
            }

            @Override
            public void onFavoriteClicked(Song song, int position) {
                HapticUtil.performClick(rvTracks);
                songRepository.toggleFavorite(song, fav -> loadSongs());
            }

            @Override
            public void onOptionsClicked(Song song, View anchorView, int position) {
                HapticUtil.performClick(anchorView);
                LocalAudioImporter.showSongOptionsDialog(
                        DetailActivity.this,
                        song,
                        songRepository,
                        moodRepository,
                        musicPlayer,
                        () -> loadSongs()
                );
            }
        });
        rvTracks.setLayoutManager(new LinearLayoutManager(this));
        rvTracks.setAdapter(adapter);
    }

    private void setupListeners() {
        findViewById(R.id.btn_detail_back).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            finish();
        });

        View.OnClickListener importAction = v -> {
            HapticUtil.performClick(v);
            audioPickerLauncher.launch(new String[]{"audio/*"});
        };
        findViewById(R.id.btn_detail_import).setOnClickListener(importAction);
        findViewById(R.id.btn_detail_empty_import).setOnClickListener(importAction);

        findViewById(R.id.btn_detail_search_toggle).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            if (etSearch.getVisibility() == View.VISIBLE) {
                etSearch.setVisibility(View.GONE);
                etSearch.setText("");
            } else {
                etSearch.setVisibility(View.VISIBLE);
                etSearch.requestFocus();
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim() : "";
                loadSongs();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.btn_detail_play_all).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            if (currentDisplaySongs.isEmpty()) {
                Toast.makeText(this, "Import local audio files first", Toast.LENGTH_SHORT).show();
                return;
            }
            musicPlayer.setShuffleEnabled(false);
            musicPlayer.playPlaylist(currentDisplaySongs, 0);
        });

        findViewById(R.id.btn_detail_shuffle).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            if (currentDisplaySongs.isEmpty()) {
                Toast.makeText(this, "Import local audio files first", Toast.LENGTH_SHORT).show();
                return;
            }
            List<Song> shuffled = new ArrayList<>(currentDisplaySongs);
            Collections.shuffle(shuffled);
            musicPlayer.playPlaylist(shuffled, 0);
            Toast.makeText(this, "Shuffling " + shuffled.size() + " tracks", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btn_detail_manage_songs).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            showManagePlaylistSongsDialog();
        });

        btnDeletePlaylist.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            confirmDeletePlaylist();
        });

        layoutMiniPlayer.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            FullPlayerDialogHelper.show(this, musicPlayer, songRepository, moodRepository, this::loadSongs);
        });

        btnMiniPlay.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            musicPlayer.togglePlayPause();
        });

        btnMiniQueue.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            new QueueBottomSheetFragment().show(getSupportFragmentManager(), "detail_queue_sheet");
        });
    }

    private void buildMoodChips() {
        if (!MODE_MOOD.equals(mode) && !MODE_LOCAL_ALL.equals(mode)) {
            scrollMoods.setVisibility(View.GONE);
            return;
        }
        scrollMoods.setVisibility(View.VISIBLE);
        layoutMoodChips.removeAllViews();

        float dp = getResources().getDisplayMetrics().density;
        for (String mood : MoodCategory.getLibraryFilterMoods()) {
            TextView chip = new TextView(this);
            boolean active = mood.equalsIgnoreCase(selectedMood);
            chip.setText(MoodCategory.getLabelForMood(mood));
            chip.setTextSize(12f);
            chip.setTypeface(chip.getTypeface(), android.graphics.Typeface.BOLD);
            chip.setPadding((int) (14 * dp), (int) (8 * dp), (int) (14 * dp), (int) (8 * dp));
            chip.setBackgroundResource(active ? R.drawable.bg_ios_pill_active : R.drawable.bg_ios_pill);
            chip.setTextColor(ContextCompat.getColor(this, active ? android.R.color.black : R.color.text_secondary));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMarginEnd((int) (8 * dp));
            chip.setLayoutParams(lp);
            chip.setClickable(true);
            chip.setFocusable(true);

            chip.setOnClickListener(v -> {
                HapticUtil.performClick(v);
                selectedMood = mood;
                buildMoodChips();
                renderHeader();
                loadSongs();
            });
            layoutMoodChips.addView(chip);
        }
    }

    private void renderHeader() {
        if (MODE_FAVORITES.equals(mode)) {
            tvHeaderCategory.setText("Favorite Tracks");
            tvHeroIcon.setText("❤️");
            tvTitle.setText("Your Favorites");
            tvSubtitle.setText("Pinned local songs from your Room music database");
            layoutPlaylistActions.setVisibility(View.GONE);
            atmosphereView.setMood(EmotionType.HAPPY);
        } else if (MODE_PLAYLIST.equals(mode)) {
            UserPlaylist playlist = moodRepository.getCustomPlaylistById(playlistId);
            String name = playlist != null ? playlist.getName() : "Custom Playlist";
            tvHeaderCategory.setText("Custom Playlist");
            tvHeroIcon.setText("🎶");
            tvTitle.setText(name);
            tvSubtitle.setText("Curated from your local device music");
            layoutPlaylistActions.setVisibility(View.VISIBLE);
            btnDeletePlaylist.setVisibility(View.VISIBLE);
            atmosphereView.setMood(EmotionType.NATURAL);
        } else if (MODE_LOCAL_ALL.equals(mode) || MoodCategory.ALL.equalsIgnoreCase(selectedMood)) {
            tvHeaderCategory.setText("Local Music");
            tvHeroIcon.setText("🎵");
            tvTitle.setText("All Imported Songs");
            tvSubtitle.setText("Device-local audio persisted via Room SQLite");
            layoutPlaylistActions.setVisibility(View.GONE);
            atmosphereView.setMood(EmotionType.NATURAL);
        } else {
            tvHeaderCategory.setText(selectedMood + " Mood");
            tvHeroIcon.setText(MoodCategory.getEmojiForMood(selectedMood));
            tvTitle.setText(selectedMood + " Collection");
            tvSubtitle.setText("Local audio tracks tagged for " + selectedMood.toLowerCase(Locale.ROOT) + " sessions");
            layoutPlaylistActions.setVisibility(View.GONE);
            atmosphereView.setMood(EmotionType.fromMoodCategory(selectedMood));
        }
    }

    private void loadSongs() {
        if (MODE_FAVORITES.equals(mode)) {
            songRepository.getFavoriteSongs(this::applyFilterAndRender);
        } else if (MODE_PLAYLIST.equals(mode)) {
            UserPlaylist playlist = moodRepository.getCustomPlaylistById(playlistId);
            if (playlist == null) {
                applyFilterAndRender(new ArrayList<>());
                return;
            }
            Set<Integer> allowedIds = new HashSet<>(playlist.getSongIds());
            songRepository.getAllSongs(all -> {
                List<Song> matched = new ArrayList<>();
                for (Song s : all) {
                    if (allowedIds.contains(s.getId())) {
                        matched.add(s);
                    }
                }
                applyFilterAndRender(matched);
            });
        } else if (MoodCategory.ALL.equalsIgnoreCase(selectedMood)) {
            songRepository.getAllSongs(this::applyFilterAndRender);
        } else if (isPrimaryFourMood(selectedMood)) {
            songRepository.getSongsByPrimaryBucket(selectedMood, this::applyFilterAndRender);
        } else {
            songRepository.getSongsByMood(selectedMood, this::applyFilterAndRender);
        }
    }

    private boolean isPrimaryFourMood(String mood) {
        return MoodCategory.HAPPY.equalsIgnoreCase(mood)
                || MoodCategory.NATURAL.equalsIgnoreCase(mood)
                || MoodCategory.SAD.equalsIgnoreCase(mood)
                || MoodCategory.ANGRY.equalsIgnoreCase(mood);
    }

    private void applyFilterAndRender(List<Song> loaded) {
        if (isFinishing() || isDestroyed()) return;
        List<Song> filtered = new ArrayList<>();
        String q = searchQuery.toLowerCase(Locale.ROOT);
        for (Song s : loaded) {
            if (q.isEmpty()
                    || s.getTitle().toLowerCase(Locale.ROOT).contains(q)
                    || s.getArtist().toLowerCase(Locale.ROOT).contains(q)
                    || s.getMood().toLowerCase(Locale.ROOT).contains(q)) {
                filtered.add(s);
            }
        }
        currentDisplaySongs = filtered;
        adapter.setSongs(filtered);

        tvTrackCount.setText(filtered.size() + (filtered.size() == 1 ? " local track" : " local tracks"));
        tvTracksHeader.setText(MODE_PLAYLIST.equals(mode) ? "PLAYLIST TRACKS" : "LOCAL TRACKS");

        if (filtered.isEmpty()) {
            layoutEmptyCard.setVisibility(View.VISIBLE);
            rvTracks.setVisibility(View.GONE);
            if (MODE_FAVORITES.equals(mode)) {
                tvEmpty.setText("No favorite tracks yet. Tap the heart icon on any song to pin it here.");
            } else if (MODE_PLAYLIST.equals(mode)) {
                tvEmpty.setText("This playlist has no tracks yet. Tap \"+ Add / Remove Tracks\" above.");
            } else {
                tvEmpty.setText("No local songs in \"" + selectedMood + "\" yet. Import device audio or re-tag an existing song.");
            }
        } else {
            layoutEmptyCard.setVisibility(View.GONE);
            rvTracks.setVisibility(View.VISIBLE);
        }
    }

    private void handlePickedUris(List<Uri> uris) {
        if (uris == null || uris.isEmpty()) return;
        String defaultMood = (MODE_MOOD.equals(mode) && !MoodCategory.ALL.equalsIgnoreCase(selectedMood))
                ? selectedMood
                : MoodCategory.NATURAL;

        LocalAudioImporter.importUrisAsync(this, uris, defaultMood, songRepository, count -> {
            if (isFinishing() || isDestroyed()) return;
            if (count > 0) {
                Toast.makeText(this,
                        "Imported " + count + " track(s) as " + MoodCategory.getLabelForMood(defaultMood),
                        Toast.LENGTH_SHORT).show();
                loadSongs();
            } else {
                Toast.makeText(this, "No new tracks added (duplicates skipped)", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showManagePlaylistSongsDialog() {
        UserPlaylist playlist = moodRepository.getCustomPlaylistById(playlistId);
        if (playlist == null) return;

        songRepository.getAllSongs(allSongs -> {
            if (isFinishing() || isDestroyed()) return;
            if (allSongs.isEmpty()) {
                Toast.makeText(this, "Import local audio files first", Toast.LENGTH_SHORT).show();
                return;
            }
            View view = getLayoutInflater().inflate(R.layout.dialog_create_playlist, null);
            TextView dTitle = view.findViewById(R.id.tv_playlist_dialog_title);
            TextView dSub = view.findViewById(R.id.tv_playlist_dialog_subtitle);
            EditText etName = view.findViewById(R.id.et_playlist_name);
            LinearLayout container = view.findViewById(R.id.container_playlist_song_checks);

            dTitle.setText("Manage Playlist Tracks");
            dSub.setText("Check local tracks to include in \"" + playlist.getName() + "\"");
            etName.setText(playlist.getName());
            etName.setEnabled(false);

            Set<Integer> selectedIds = new HashSet<>(playlist.getSongIds());
            List<CheckBox> boxes = new ArrayList<>();
            for (Song s : allSongs) {
                CheckBox cb = new CheckBox(this);
                cb.setText(s.getTitle() + " — " + s.getArtist());
                cb.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                cb.setChecked(selectedIds.contains(s.getId()));
                cb.setTag(s.getId());
                cb.setPadding(8, 12, 8, 12);
                boxes.add(cb);
                container.addView(cb);
            }

            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setView(view)
                    .create();
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            }
            view.findViewById(R.id.btn_playlist_dialog_cancel).setOnClickListener(v -> dialog.dismiss());
            view.findViewById(R.id.btn_playlist_dialog_save).setOnClickListener(v -> {
                List<Integer> updated = new ArrayList<>();
                for (CheckBox cb : boxes) {
                    if (cb.isChecked() && cb.getTag() instanceof Integer) {
                        updated.add((Integer) cb.getTag());
                    }
                }
                moodRepository.updateCustomPlaylistSongs(playlist.getId(), updated);
                loadSongs();
                Toast.makeText(this, "Playlist updated (" + updated.size() + " tracks)", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
            dialog.show();
        });
    }

    private void confirmDeletePlaylist() {
        UserPlaylist playlist = moodRepository.getCustomPlaylistById(playlistId);
        if (playlist == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Delete Playlist?")
                .setMessage("Delete \"" + playlist.getName() + "\"? Your local audio files remain in Library.")
                .setPositiveButton("Delete", (d, w) -> {
                    moodRepository.deleteCustomPlaylist(playlist.getId());
                    Toast.makeText(this, "Playlist deleted", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updatePlaybackUi() {
        Song current = musicPlayer.getCurrentSong();
        boolean playing = musicPlayer.isPlaying();

        if (adapter != null) {
            adapter.setPlaybackState(current != null ? current.getContentUri() : null, playing);
        }

        if (current == null) {
            layoutMiniPlayer.setVisibility(View.GONE);
            return;
        }
        layoutMiniPlayer.setVisibility(View.VISIBLE);
        tvMiniTitle.setText(current.getTitle());
        tvMiniArtist.setText(current.getArtist() + " • " + MoodCategory.getLabelForMood(current.getMood()));
        AlbumArtCache.loadInto(this, current, imgMiniCover);
        btnMiniPlay.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
    }
}