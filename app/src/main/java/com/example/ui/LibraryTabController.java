package com.example.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.DetailActivity;
import com.example.R;
import com.example.data.MoodRepository;
import com.example.data.SongRepository;
import com.example.model.EmotionType;
import com.example.model.MoodCategory;
import com.example.model.Song;
import com.example.model.UserPlaylist;
import com.example.music.MusicPlayer;
import com.example.util.HapticUtil;
import com.example.util.LocalAudioImporter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Controller for Library tab: Local Room Tracks, Favorites, Custom Playlists,
 * 8-Class FER+ Mood Chips, and A-Z / Duration / Mood Sorting.
 */
public class LibraryTabController {

    public interface Host {
        void launchAudioImport(String defaultMood);
        void onLibraryMutated();
    }

    private static final int MODE_LOCAL = 0;
    private static final int MODE_FAVORITES = 1;
    private static final int MODE_PLAYLISTS = 2;

    private static final int SORT_ALPHA = 0;
    private static final int SORT_DURATION = 1;
    private static final int SORT_MOOD = 2;

    private final AppCompatActivity activity;
    private final SongRepository songRepository;
    private final MoodRepository moodRepository;
    private final MusicPlayer musicPlayer;
    private final Host host;

    private int viewMode = MODE_LOCAL;
    private int sortMode = SORT_ALPHA;
    private String selectedMood = MoodCategory.ALL;

    private final TextView tvSummary, chipLocal, chipFavorites, chipPlaylists;
    private final View scrollMoods, layoutSortRow, layoutPlaylistsSection, layoutEmpty;
    private final TextView btnSortAz, btnSortDuration, btnSortMood;
    private final TextView tvEmptyTitle, tvEmptySub, tvPlaylistsEmpty;
    private final LinearLayout layoutMoodChips, containerPlaylists;
    private final RecyclerView rvSongs;
    private final SongAdapter adapter;

    public LibraryTabController(AppCompatActivity activity,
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

        tvSummary = root.findViewById(R.id.tv_library_summary);
        chipLocal = root.findViewById(R.id.chip_lib_local);
        chipFavorites = root.findViewById(R.id.chip_lib_favorites);
        chipPlaylists = root.findViewById(R.id.chip_lib_playlists);

        scrollMoods = root.findViewById(R.id.scroll_lib_moods);
        layoutMoodChips = root.findViewById(R.id.layout_lib_mood_chips);
        layoutSortRow = root.findViewById(R.id.layout_lib_sort_row);
        btnSortAz = root.findViewById(R.id.btn_sort_title_az);
        btnSortDuration = root.findViewById(R.id.btn_sort_duration);
        btnSortMood = root.findViewById(R.id.btn_sort_mood);

        layoutPlaylistsSection = root.findViewById(R.id.layout_library_playlists_section);
        containerPlaylists = root.findViewById(R.id.container_library_custom_playlists);
        tvPlaylistsEmpty = root.findViewById(R.id.tv_library_playlists_empty);

        layoutEmpty = root.findViewById(R.id.layout_library_empty);
        tvEmptyTitle = root.findViewById(R.id.tv_library_empty_title);
        tvEmptySub = root.findViewById(R.id.tv_library_empty_sub);
        rvSongs = root.findViewById(R.id.rv_library_songs);

        adapter = new SongAdapter(new SongAdapter.SongInteractionListener() {
            @Override
            public void onSongClicked(Song song, int position, List<Song> currentList) {
                HapticUtil.performClick(rvSongs);
                musicPlayer.playOrToggle(song, currentList);
                moodRepository.addMoodRecord(
                        EmotionType.fromMoodCategory(song.getMood()),
                        0.90f,
                        "Library Play",
                        song.getTitle(),
                        song.getArtist(),
                        song.getId()
                );
            }

            @Override
            public void onFavoriteClicked(Song song, int position) {
                HapticUtil.performClick(rvSongs);
                songRepository.toggleFavorite(song, fav -> host.onLibraryMutated());
            }

            @Override
            public void onOptionsClicked(Song song, View anchorView, int position) {
                HapticUtil.performClick(anchorView);
                LocalAudioImporter.showSongOptionsDialog(
                        activity,
                        song,
                        songRepository,
                        moodRepository,
                        musicPlayer,
                        host::onLibraryMutated
                );
            }
        });
        rvSongs.setLayoutManager(new LinearLayoutManager(activity));
        rvSongs.setAdapter(adapter);

        setupListeners(root);
        buildMoodChips();
    }

    private void setupListeners(View root) {
        View.OnClickListener importAction = v -> {
            HapticUtil.performClick(v);
            String moodTag = MoodCategory.ALL.equalsIgnoreCase(selectedMood) ? MoodCategory.NATURAL : selectedMood;
            host.launchAudioImport(moodTag);
        };
        root.findViewById(R.id.btn_library_import).setOnClickListener(importAction);
        root.findViewById(R.id.btn_library_empty_import).setOnClickListener(importAction);

        root.findViewById(R.id.btn_library_add_playlist).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            showCreatePlaylistDialog();
        });

        chipLocal.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            viewMode = MODE_LOCAL;
            refresh();
        });
        chipFavorites.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            viewMode = MODE_FAVORITES;
            refresh();
        });
        chipPlaylists.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            viewMode = MODE_PLAYLISTS;
            refresh();
        });

        btnSortAz.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            sortMode = SORT_ALPHA;
            refresh();
        });
        btnSortDuration.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            sortMode = SORT_DURATION;
            refresh();
        });
        btnSortMood.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            sortMode = SORT_MOOD;
            refresh();
        });
    }

    private void buildMoodChips() {
        layoutMoodChips.removeAllViews();
        float dp = activity.getResources().getDisplayMetrics().density;
        for (String mood : MoodCategory.getLibraryFilterMoods()) {
            TextView chip = new TextView(activity);
            boolean active = mood.equalsIgnoreCase(selectedMood);
            chip.setText(MoodCategory.getLabelForMood(mood));
            chip.setTextSize(12f);
            chip.setTypeface(chip.getTypeface(), android.graphics.Typeface.BOLD);
            chip.setPadding((int) (14 * dp), (int) (8 * dp), (int) (14 * dp), (int) (8 * dp));
            chip.setBackgroundResource(active ? R.drawable.bg_ios_pill_active : R.drawable.bg_ios_pill);
            chip.setTextColor(ContextCompat.getColor(activity, active ? android.R.color.black : R.color.text_secondary));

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
                refresh();
            });
            layoutMoodChips.addView(chip);
        }
    }

    public void updatePlaybackState(Song current, boolean isPlaying) {
        adapter.setPlaybackState(current != null ? current.getContentUri() : null, isPlaying);
    }

    public void refresh() {
        styleModeChips();
        styleSortChips();

        List<UserPlaylist> playlists = moodRepository.getCustomPlaylists();
        songRepository.getStats(stats -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            int total = stats[0];
            int favs = stats[1];
            tvSummary.setText(total + " local tracks • " + favs + " favorites • " + playlists.size() + " playlists");
            chipLocal.setText("Local (" + total + ")");
            chipFavorites.setText("Favorites (" + favs + ")");
            chipPlaylists.setText("Playlists (" + playlists.size() + ")");
        });

        if (viewMode == MODE_PLAYLISTS) {
            scrollMoods.setVisibility(View.GONE);
            layoutSortRow.setVisibility(View.GONE);
            rvSongs.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.GONE);
            layoutPlaylistsSection.setVisibility(View.VISIBLE);
            renderPlaylists(playlists);
            return;
        }

        layoutPlaylistsSection.setVisibility(View.GONE);
        layoutSortRow.setVisibility(View.VISIBLE);
        scrollMoods.setVisibility(viewMode == MODE_LOCAL ? View.VISIBLE : View.GONE);

        if (viewMode == MODE_FAVORITES) {
            songRepository.getFavoriteSongs(this::sortAndRenderSongs);
        } else {
            songRepository.getSongsByMood(selectedMood, this::sortAndRenderSongs);
        }
    }

    private void sortAndRenderSongs(List<Song> loaded) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        List<Song> sorted = new ArrayList<>(loaded);
        if (sortMode == SORT_ALPHA) {
            sorted.sort(Comparator.comparing(s -> s.getTitle().toLowerCase()));
        } else if (sortMode == SORT_DURATION) {
            sorted.sort((a, b) -> Long.compare(b.getDurationMs(), a.getDurationMs()));
        } else if (sortMode == SORT_MOOD) {
            sorted.sort(Comparator.comparing(s -> MoodCategory.normalizeMood(s.getMood())));
        }

        adapter.setSongs(sorted);
        Song current = musicPlayer.getCurrentSong();
        adapter.setPlaybackState(current != null ? current.getContentUri() : null, musicPlayer.isPlaying());

        if (sorted.isEmpty()) {
            layoutEmpty.setVisibility(View.VISIBLE);
            rvSongs.setVisibility(View.GONE);
            if (viewMode == MODE_FAVORITES) {
                tvEmptyTitle.setText("No Favorite Songs Yet");
                tvEmptySub.setText("Tap the heart icon on any imported local track to save it to Favorites.");
            } else if (!MoodCategory.ALL.equalsIgnoreCase(selectedMood)) {
                tvEmptyTitle.setText("No " + selectedMood + " Songs Yet");
                tvEmptySub.setText("Import audio files or tap ⋮ on any track to re-tag it as " + selectedMood + ".");
            } else {
                tvEmptyTitle.setText(R.string.empty_library_title);
                tvEmptySub.setText(R.string.empty_library_subtitle);
            }
        } else {
            layoutEmpty.setVisibility(View.GONE);
            rvSongs.setVisibility(View.VISIBLE);
        }
    }

    private void renderPlaylists(List<UserPlaylist> playlists) {
        containerPlaylists.removeAllViews();
        if (playlists.isEmpty()) {
            tvPlaylistsEmpty.setVisibility(View.VISIBLE);
            return;
        }
        tvPlaylistsEmpty.setVisibility(View.GONE);
        float dp = activity.getResources().getDisplayMetrics().density;

        for (UserPlaylist pl : playlists) {
            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(android.view.Gravity.CENTER_VERTICAL);
            card.setBackgroundResource(R.drawable.bg_glass_card);
            card.setPadding((int) (16 * dp), (int) (14 * dp), (int) (16 * dp), (int) (14 * dp));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (10 * dp);
            card.setLayoutParams(lp);
            card.setClickable(true);
            card.setFocusable(true);

            TextView emoji = new TextView(activity);
            emoji.setText("🎶");
            emoji.setTextSize(22f);
            card.addView(emoji);

            LinearLayout info = new LinearLayout(activity);
            info.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            infoLp.setMarginStart((int) (12 * dp));
            info.setLayoutParams(infoLp);

            TextView name = new TextView(activity);
            name.setText(pl.getName());
            name.setTextColor(ContextCompat.getColor(activity, R.color.text_primary));
            name.setTextSize(15f);
            name.setTypeface(name.getTypeface(), android.graphics.Typeface.BOLD);
            info.addView(name);

            TextView count = new TextView(activity);
            int c = pl.getSongIds().size();
            count.setText(c + (c == 1 ? " local track" : " local tracks"));
            count.setTextColor(ContextCompat.getColor(activity, R.color.text_secondary));
            count.setTextSize(12f);
            info.addView(count);

            card.addView(info);

            card.setOnClickListener(v -> {
                HapticUtil.performClick(v);
                Intent intent = new Intent(activity, DetailActivity.class);
                intent.putExtra(DetailActivity.EXTRA_MODE, DetailActivity.MODE_PLAYLIST);
                intent.putExtra(DetailActivity.EXTRA_PLAYLIST_ID, pl.getId());
                activity.startActivity(intent);
            });
            containerPlaylists.addView(card);
        }
    }

    public void showCreatePlaylistDialog() {
        songRepository.getAllSongs(allSongs -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            View view = activity.getLayoutInflater().inflate(R.layout.dialog_create_playlist, null);
            EditText etName = view.findViewById(R.id.et_playlist_name);
            LinearLayout container = view.findViewById(R.id.container_playlist_song_checks);

            List<CheckBox> boxes = new ArrayList<>();
            if (allSongs.isEmpty()) {
                TextView empty = new TextView(activity);
                empty.setText("Import local audio files first to add tracks immediately, or create an empty playlist now.");
                empty.setTextColor(ContextCompat.getColor(activity, R.color.text_secondary));
                empty.setTextSize(12f);
                empty.setPadding(8, 12, 8, 12);
                container.addView(empty);
            } else {
                for (Song s : allSongs) {
                    CheckBox cb = new CheckBox(activity);
                    cb.setText(s.getTitle() + " — " + s.getArtist());
                    cb.setTextColor(ContextCompat.getColor(activity, R.color.text_primary));
                    cb.setTag(s.getId());
                    cb.setPadding(8, 12, 8, 12);
                    boxes.add(cb);
                    container.addView(cb);
                }
            }

            AlertDialog dialog = new AlertDialog.Builder(activity).setView(view).create();
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            }
            view.findViewById(R.id.btn_playlist_dialog_cancel).setOnClickListener(v -> dialog.dismiss());
            view.findViewById(R.id.btn_playlist_dialog_save).setOnClickListener(v -> {
                String name = etName.getText() != null ? etName.getText().toString().trim() : "";
                if (name.isEmpty()) {
                    Toast.makeText(activity, "Please enter a playlist name", Toast.LENGTH_SHORT).show();
                    return;
                }
                List<Integer> ids = new ArrayList<>();
                for (CheckBox cb : boxes) {
                    if (cb.isChecked() && cb.getTag() instanceof Integer) {
                        ids.add((Integer) cb.getTag());
                    }
                }
                moodRepository.createCustomPlaylist(name, ids);
                Toast.makeText(activity, "Created playlist \"" + name + "\"", Toast.LENGTH_SHORT).show();
                host.onLibraryMutated();
                dialog.dismiss();
            });
            dialog.show();
        });
    }

    private void styleModeChips() {
        styleChip(chipLocal, viewMode == MODE_LOCAL);
        styleChip(chipFavorites, viewMode == MODE_FAVORITES);
        styleChip(chipPlaylists, viewMode == MODE_PLAYLISTS);
    }

    private void styleSortChips() {
        styleChip(btnSortAz, sortMode == SORT_ALPHA);
        styleChip(btnSortDuration, sortMode == SORT_DURATION);
        styleChip(btnSortMood, sortMode == SORT_MOOD);
    }

    private void styleChip(TextView chip, boolean active) {
        chip.setBackgroundResource(active ? R.drawable.bg_ios_pill_active : R.drawable.bg_ios_pill);
        chip.setTextColor(ContextCompat.getColor(activity, active ? android.R.color.black : R.color.text_secondary));
    }
}
