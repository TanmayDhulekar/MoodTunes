package com.example.ui;

import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.DetailActivity;
import com.example.ProfileActivity;
import com.example.R;
import com.example.data.MoodRepository;
import com.example.data.SongRepository;
import com.example.model.EmotionType;
import com.example.model.MoodCategory;
import com.example.model.Song;
import com.example.model.UserProfile;
import com.example.music.MusicPlayer;
import com.example.util.AlbumArtCache;
import com.example.util.HapticUtil;
import com.example.util.LocalAudioImporter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Controller for Home tab (Explore Moods Bento, Favorites carousel, Your Local Music)
 * and Search sub-tab (tab_navigate).
 */
public class HomeTabController {

    public interface Host {
        void switchToTab(int tabId);
        void launchAudioImport(String defaultMood);
        void onLibraryMutated();
    }

    private final AppCompatActivity activity;
    private final SongRepository songRepository;
    private final MoodRepository moodRepository;
    private final MusicPlayer musicPlayer;
    private final Host host;

    // Home views
    private final TextView tvGreeting, tvLibraryStatus;
    private final ImageView btnAvatar;
    private final TextView tvBentoHappy, tvBentoNatural, tvBentoSad, tvBentoAngry;
    private final View scrollFavorites;
    private final LinearLayout containerFavorites;
    private final TextView tvFavoritesEmpty;
    private final View layoutEmptyMusic;
    private final LinearLayout containerLocalSongs;

    // Search views (tab_navigate)
    private final EditText etSearchQuery;
    private final View btnSearchClear, layoutSearchEmptyState;
    private final TextView tvSearchEmptyTitle, tvSearchEmptySub;
    private final LinearLayout containerSearchResults;
    private final TextView pillHappy, pillNatural, pillSad, pillAngry;
    private String activeSearchMoodFilter = null;

    public HomeTabController(AppCompatActivity activity,
                             View homeRoot,
                             View searchRoot,
                             SongRepository songRepository,
                             MoodRepository moodRepository,
                             MusicPlayer musicPlayer,
                             Host host) {
        this.activity = activity;
        this.songRepository = songRepository;
        this.moodRepository = moodRepository;
        this.musicPlayer = musicPlayer;
        this.host = host;

        tvGreeting = homeRoot.findViewById(R.id.tv_home_greeting);
        tvLibraryStatus = homeRoot.findViewById(R.id.tv_home_library_status);
        btnAvatar = homeRoot.findViewById(R.id.btn_home_avatar);

        tvBentoHappy = homeRoot.findViewById(R.id.tv_bento_happy_count);
        tvBentoNatural = homeRoot.findViewById(R.id.tv_bento_natural_count);
        tvBentoSad = homeRoot.findViewById(R.id.tv_bento_sad_count);
        tvBentoAngry = homeRoot.findViewById(R.id.tv_bento_angry_count);

        scrollFavorites = homeRoot.findViewById(R.id.scroll_home_favorites);
        containerFavorites = homeRoot.findViewById(R.id.container_home_favorites);
        tvFavoritesEmpty = homeRoot.findViewById(R.id.tv_home_favorites_empty);
        layoutEmptyMusic = homeRoot.findViewById(R.id.layout_home_empty_music);
        containerLocalSongs = homeRoot.findViewById(R.id.container_home_local_songs);

        etSearchQuery = searchRoot.findViewById(R.id.et_search_query);
        btnSearchClear = searchRoot.findViewById(R.id.btn_search_clear);
        layoutSearchEmptyState = searchRoot.findViewById(R.id.layout_search_empty_state);
        tvSearchEmptyTitle = searchRoot.findViewById(R.id.tv_search_empty_title);
        tvSearchEmptySub = searchRoot.findViewById(R.id.tv_search_empty_sub);
        containerSearchResults = searchRoot.findViewById(R.id.container_search_results);
        pillHappy = searchRoot.findViewById(R.id.pill_search_happy);
        pillNatural = searchRoot.findViewById(R.id.pill_search_natural);
        pillSad = searchRoot.findViewById(R.id.pill_search_sad);
        pillAngry = searchRoot.findViewById(R.id.pill_search_angry);

        setupHomeListeners(homeRoot);
        setupSearchListeners(searchRoot);
    }

    private void setupHomeListeners(View homeRoot) {
        btnAvatar.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            activity.startActivity(new Intent(activity, ProfileActivity.class));
        });

        homeRoot.findViewById(R.id.card_home_search_bar).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            host.switchToTab(5);
            etSearchQuery.requestFocus();
        });

        View.OnClickListener importAction = v -> {
            HapticUtil.performClick(v);
            host.launchAudioImport(MoodCategory.NATURAL);
        };
        homeRoot.findViewById(R.id.btn_home_import_music).setOnClickListener(importAction);
        homeRoot.findViewById(R.id.btn_home_empty_import).setOnClickListener(importAction);

        homeRoot.findViewById(R.id.btn_home_manage_music).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            host.switchToTab(3);
        });
        homeRoot.findViewById(R.id.btn_home_open_library).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            host.switchToTab(3);
        });

        homeRoot.findViewById(R.id.btn_view_all_moods).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            openDetailMood(MoodCategory.ALL);
        });
        homeRoot.findViewById(R.id.bento_card_happy).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            openDetailMood(MoodCategory.HAPPY);
        });
        homeRoot.findViewById(R.id.bento_card_chill).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            openDetailMood(MoodCategory.NATURAL);
        });
        homeRoot.findViewById(R.id.bento_card_sad).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            openDetailMood(MoodCategory.SAD);
        });
        homeRoot.findViewById(R.id.bento_card_energetic).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            openDetailMood(MoodCategory.ANGRY);
        });

        homeRoot.findViewById(R.id.btn_home_view_favorites).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            Intent intent = new Intent(activity, DetailActivity.class);
            intent.putExtra(DetailActivity.EXTRA_MODE, DetailActivity.MODE_FAVORITES);
            activity.startActivity(intent);
        });
    }

    private void setupSearchListeners(View searchRoot) {
        searchRoot.findViewById(R.id.btn_search_back).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            host.switchToTab(0);
        });

        btnSearchClear.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            activeSearchMoodFilter = null;
            etSearchQuery.setText("");
            updateSearchMoodPills();
            runSearch("");
        });

        etSearchQuery.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String q = s != null ? s.toString().trim() : "";
                btnSearchClear.setVisibility(!q.isEmpty() || activeSearchMoodFilter != null ? View.VISIBLE : View.GONE);
                runSearch(q);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        setupSearchPill(pillHappy, MoodCategory.HAPPY);
        setupSearchPill(pillNatural, MoodCategory.NATURAL);
        setupSearchPill(pillSad, MoodCategory.SAD);
        setupSearchPill(pillAngry, MoodCategory.ANGRY);
    }

    private void setupSearchPill(TextView pill, String mood) {
        pill.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            if (mood.equals(activeSearchMoodFilter)) {
                activeSearchMoodFilter = null;
            } else {
                activeSearchMoodFilter = mood;
            }
            updateSearchMoodPills();
            String q = etSearchQuery.getText() != null ? etSearchQuery.getText().toString().trim() : "";
            btnSearchClear.setVisibility(!q.isEmpty() || activeSearchMoodFilter != null ? View.VISIBLE : View.GONE);
            runSearch(q);
        });
    }

    private void updateSearchMoodPills() {
        styleSearchPill(pillHappy, MoodCategory.HAPPY.equals(activeSearchMoodFilter));
        styleSearchPill(pillNatural, MoodCategory.NATURAL.equals(activeSearchMoodFilter));
        styleSearchPill(pillSad, MoodCategory.SAD.equals(activeSearchMoodFilter));
        styleSearchPill(pillAngry, MoodCategory.ANGRY.equals(activeSearchMoodFilter));
    }

    private void styleSearchPill(TextView pill, boolean active) {
        pill.setBackgroundResource(active ? R.drawable.bg_ios_pill_active : R.drawable.bg_ios_pill);
        pill.setTextColor(ContextCompat.getColor(activity, active ? android.R.color.black : R.color.text_secondary));
    }

    private void openDetailMood(String mood) {
        Intent intent = new Intent(activity, DetailActivity.class);
        intent.putExtra(DetailActivity.EXTRA_MODE, DetailActivity.MODE_MOOD);
        intent.putExtra(DetailActivity.EXTRA_MOOD, mood);
        activity.startActivity(intent);
    }

    public void refresh() {
        UserProfile profile = moodRepository.getUserProfile();
        String name = profile.getName() != null && !profile.getName().isEmpty() ? profile.getName() : "Listener";
        tvGreeting.setText("Hi, " + name);
        btnAvatar.setImageResource(profile.getAvatarResId() != 0 ? profile.getAvatarResId() : R.drawable.avatar_1);

        songRepository.getStats(stats -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            int total = stats[0];
            int favs = stats[1];
            tvLibraryStatus.setText(total + (total == 1 ? " local track" : " local tracks") + " • " + favs + " favorites • Room DB");
            tvBentoHappy.setText(stats[2] + (stats[2] == 1 ? " track" : " tracks"));
            tvBentoNatural.setText(stats[3] + (stats[3] == 1 ? " track" : " tracks"));
            tvBentoSad.setText(stats[4] + (stats[4] == 1 ? " track" : " tracks"));
            tvBentoAngry.setText(stats[5] + (stats[5] == 1 ? " track" : " tracks"));
        });

        songRepository.getFavoriteSongs(favs -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            renderFavoritesCarousel(favs);
        });

        songRepository.getAllSongs(all -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            renderLocalSongs(all);
        });

        String q = etSearchQuery.getText() != null ? etSearchQuery.getText().toString().trim() : "";
        if (!q.isEmpty() || activeSearchMoodFilter != null) {
            runSearch(q);
        }
    }

    private void renderFavoritesCarousel(List<Song> favs) {
        containerFavorites.removeAllViews();
        if (favs == null || favs.isEmpty()) {
            scrollFavorites.setVisibility(View.GONE);
            tvFavoritesEmpty.setVisibility(View.VISIBLE);
            return;
        }
        scrollFavorites.setVisibility(View.VISIBLE);
        tvFavoritesEmpty.setVisibility(View.GONE);

        float dp = activity.getResources().getDisplayMetrics().density;
        int cardW = (int) (142 * dp);
        int margin = (int) (10 * dp);

        for (int i = 0; i < Math.min(favs.size(), 12); i++) {
            Song song = favs.get(i);
            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_glass_card_subtle);
            card.setPadding((int) (10 * dp), (int) (10 * dp), (int) (10 * dp), (int) (10 * dp));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardW, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(margin);
            card.setLayoutParams(lp);
            card.setClickable(true);
            card.setFocusable(true);

            ImageView cover = new ImageView(activity);
            LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, (int) (96 * dp));
            cover.setLayoutParams(imgLp);
            cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cover.setContentDescription(song.getTitle());
            AlbumArtCache.loadInto(activity, song, cover);
            card.addView(cover);

            TextView title = new TextView(activity);
            title.setText(song.getTitle());
            title.setTextColor(ContextCompat.getColor(activity, R.color.text_primary));
            title.setTextSize(13f);
            title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
            title.setMaxLines(1);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            title.setPadding(0, (int) (8 * dp), 0, 0);
            card.addView(title);

            TextView sub = new TextView(activity);
            sub.setText(MoodCategory.getLabelForMood(song.getMood()));
            sub.setTextColor(ContextCompat.getColor(activity, R.color.theme_primary));
            sub.setTextSize(11f);
            sub.setMaxLines(1);
            card.addView(sub);

            final int idx = i;
            card.setOnClickListener(v -> {
                HapticUtil.performClick(v);
                musicPlayer.playPlaylist(favs, idx);
            });
            containerFavorites.addView(card);
        }
    }

    private void renderLocalSongs(List<Song> songs) {
        containerLocalSongs.removeAllViews();
        if (songs == null || songs.isEmpty()) {
            layoutEmptyMusic.setVisibility(View.VISIBLE);
            containerLocalSongs.setVisibility(View.GONE);
            return;
        }
        layoutEmptyMusic.setVisibility(View.GONE);
        containerLocalSongs.setVisibility(View.VISIBLE);

        int limit = Math.min(songs.size(), 10);
        for (int i = 0; i < limit; i++) {
            addSongRowToContainer(containerLocalSongs, songs.get(i), songs);
        }
    }

    public void runSearch(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty() && activeSearchMoodFilter == null) {
            containerSearchResults.setVisibility(View.GONE);
            layoutSearchEmptyState.setVisibility(View.VISIBLE);
            tvSearchEmptyTitle.setText("Search Your Device Music");
            tvSearchEmptySub.setText("Type a song title, artist, or mood pill above to filter tracks imported into MoodTunes.");
            return;
        }

        songRepository.getAllSongs(all -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            List<Song> matches = new ArrayList<>();
            for (Song s : all) {
                boolean textMatch = q.isEmpty()
                        || s.getTitle().toLowerCase(Locale.ROOT).contains(q)
                        || s.getArtist().toLowerCase(Locale.ROOT).contains(q)
                        || s.getMood().toLowerCase(Locale.ROOT).contains(q);
                boolean moodMatch = activeSearchMoodFilter == null
                        || activeSearchMoodFilter.equalsIgnoreCase(MoodCategory.toPrimaryBucket(s.getMood()));
                if (textMatch && moodMatch) {
                    matches.add(s);
                }
            }

            containerSearchResults.removeAllViews();
            if (matches.isEmpty()) {
                containerSearchResults.setVisibility(View.GONE);
                layoutSearchEmptyState.setVisibility(View.VISIBLE);
                tvSearchEmptyTitle.setText("No Matching Local Tracks");
                tvSearchEmptySub.setText(all.isEmpty()
                        ? "Your Room library has no audio files yet. Import local songs from Home or Library."
                        : "Try a different keyword or clear the active mood filter.");
            } else {
                layoutSearchEmptyState.setVisibility(View.GONE);
                containerSearchResults.setVisibility(View.VISIBLE);
                for (Song song : matches) {
                    addSongRowToContainer(containerSearchResults, song, matches);
                }
            }
        });
    }

    private void addSongRowToContainer(LinearLayout container, Song song, List<Song> contextQueue) {
        View row = LayoutInflater.from(activity).inflate(R.layout.item_song, container, false);
        ImageView imgCover = row.findViewById(R.id.img_song_cover);
        TextView tvTitle = row.findViewById(R.id.tv_song_title);
        TextView tvArtist = row.findViewById(R.id.tv_song_artist);
        TextView tvBadge = row.findViewById(R.id.tv_song_mood_badge);
        ImageView btnFav = row.findViewById(R.id.btn_song_favorite);
        ImageView btnPlay = row.findViewById(R.id.btn_song_play);
        ImageView btnMore = row.findViewById(R.id.btn_song_more);

        tvTitle.setText(song.getTitle());
        tvArtist.setText(song.getArtist() + " • " + song.getFormattedDuration());
        tvBadge.setText(MoodCategory.getLabelForMood(song.getMood()));
        AlbumArtCache.loadInto(activity, song, imgCover);

        Song playingSong = musicPlayer.getCurrentSong();
        boolean isCurrent = playingSong != null && playingSong.getContentUri() != null
                && playingSong.getContentUri().equals(song.getContentUri());
        tvTitle.setTextColor(isCurrent ? 0xFF2BE3C2 : 0xFFFFFFFF);
        btnPlay.setImageResource(isCurrent && musicPlayer.isPlaying() ? R.drawable.ic_pause : R.drawable.ic_play);
        btnFav.setImageResource(song.isFavorite() ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);

        View.OnClickListener playClick = v -> {
            HapticUtil.performClick(v);
            musicPlayer.playOrToggle(song, contextQueue);
            moodRepository.addMoodRecord(
                    EmotionType.fromMoodCategory(song.getMood()),
                    0.88f,
                    "Library Play",
                    song.getTitle(),
                    song.getArtist(),
                    song.getId()
            );
        };
        row.setOnClickListener(playClick);
        btnPlay.setOnClickListener(playClick);

        btnFav.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            songRepository.toggleFavorite(song, fav -> {
                Toast.makeText(activity,
                        Boolean.TRUE.equals(fav) ? "Added to Favorites" : "Removed from Favorites",
                        Toast.LENGTH_SHORT).show();
                host.onLibraryMutated();
            });
        });

        btnMore.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            LocalAudioImporter.showSongOptionsDialog(
                    activity,
                    song,
                    songRepository,
                    moodRepository,
                    musicPlayer,
                    host::onLibraryMutated
            );
        });

        container.addView(row);
    }
}
