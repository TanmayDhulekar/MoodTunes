package com.example.ui;

import android.content.Intent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.DetailActivity;
import com.example.ProfileActivity;
import com.example.R;
import com.example.SplashActivity;
import com.example.data.MoodRepository;
import com.example.data.SongRepository;
import com.example.model.UserPlaylist;
import com.example.model.UserProfile;
import com.example.music.MusicPlayer;
import com.example.util.HapticUtil;

import java.util.List;

/**
 * Controller for Personal tab: Profile summary, library & scan counters, custom playlists,
 * expandable 7-day trend waveform, equalizer sheet, and onboarding reset.
 */
public class PersonalTabController {

    public interface Host {
        void switchToTab(int tabId);
        void openCreatePlaylistDialog();
    }

    private final AppCompatActivity activity;
    private final MoodRepository moodRepository;
    private final SongRepository songRepository;
    private final MusicPlayer musicPlayer;
    private final Host host;

    private final ImageView imgAvatar;
    private final TextView tvName, tvSoundId;
    private final TextView tvCountLocal, tvCountFavorites, tvCountPlaylists, tvCountScans;
    private final TextView tvWishlistCount;
    private final LinearLayout containerPlaylists;
    private final View layoutEmbeddedChart;
    private final MoodTrendChartView personalTrendChart;

    public PersonalTabController(AppCompatActivity activity,
                                 View root,
                                 MoodRepository moodRepository,
                                 SongRepository songRepository,
                                 MusicPlayer musicPlayer,
                                 Host host) {
        this.activity = activity;
        this.moodRepository = moodRepository;
        this.songRepository = songRepository;
        this.musicPlayer = musicPlayer;
        this.host = host;

        imgAvatar = root.findViewById(R.id.img_personal_avatar);
        tvName = root.findViewById(R.id.tv_personal_name);
        tvSoundId = root.findViewById(R.id.tv_personal_sound_id);
        tvCountLocal = root.findViewById(R.id.tv_count_local);
        tvCountFavorites = root.findViewById(R.id.tv_count_collect);
        tvCountPlaylists = root.findViewById(R.id.tv_count_playlists);
        tvCountScans = root.findViewById(R.id.tv_count_lately);
        tvWishlistCount = root.findViewById(R.id.tv_self_wishlist_count);
        containerPlaylists = root.findViewById(R.id.container_personal_custom_playlists);
        layoutEmbeddedChart = root.findViewById(R.id.layout_embedded_chart);
        personalTrendChart = root.findViewById(R.id.personal_trend_chart);

        setupListeners(root);
    }

    private void setupListeners(View root) {
        root.findViewById(R.id.card_stat_local).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            host.switchToTab(3);
        });
        root.findViewById(R.id.card_stat_collect).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            openFavorites();
        });
        root.findViewById(R.id.card_stat_playlists).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            host.switchToTab(3);
        });
        root.findViewById(R.id.card_stat_lately).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            host.switchToTab(1);
        });

        root.findViewById(R.id.card_self_wishlist).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            openFavorites();
        });

        root.findViewById(R.id.btn_add_self_song_list).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            host.openCreatePlaylistDialog();
        });

        root.findViewById(R.id.btn_view_trend_chart_modal).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            boolean visible = layoutEmbeddedChart.getVisibility() == View.VISIBLE;
            layoutEmbeddedChart.setVisibility(visible ? View.GONE : View.VISIBLE);
            if (!visible) {
                personalTrendChart.setMoodRecords(moodRepository.getMoodHistory(), 10);
            }
        });

        root.findViewById(R.id.btn_personal_equalizer).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            SoundSettingsDialog.show(activity, musicPlayer);
        });

        root.findViewById(R.id.btn_personal_edit_profile).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            activity.startActivity(new Intent(activity, ProfileActivity.class));
        });

        root.findViewById(R.id.btn_personal_signout).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            moodRepository.resetProfileSession();
            Intent intent = new Intent(activity, SplashActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(intent);
            activity.finish();
        });
    }

    private void openFavorites() {
        Intent intent = new Intent(activity, DetailActivity.class);
        intent.putExtra(DetailActivity.EXTRA_MODE, DetailActivity.MODE_FAVORITES);
        activity.startActivity(intent);
    }

    public void refresh() {
        UserProfile user = moodRepository.getUserProfile();
        tvName.setText(user.getName());
        tvSoundId.setText("Sound ID: " + user.getSoundId() + " • Local Room Studio");
        imgAvatar.setImageResource(user.getAvatarResId() != 0 ? user.getAvatarResId() : R.drawable.avatar_1);

        List<UserPlaylist> playlists = moodRepository.getCustomPlaylists();
        tvCountPlaylists.setText(String.valueOf(playlists.size()));
        tvCountScans.setText(String.valueOf(moodRepository.getMoodHistory().size()));

        songRepository.getStats(stats -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            tvCountLocal.setText(String.valueOf(stats[0]));
            tvCountFavorites.setText(String.valueOf(stats[1]));
            tvWishlistCount.setText(stats[1] + (stats[1] == 1 ? " track" : " tracks"));
        });

        renderCustomPlaylists(playlists);

        if (layoutEmbeddedChart.getVisibility() == View.VISIBLE) {
            personalTrendChart.setMoodRecords(moodRepository.getMoodHistory(), 10);
        }
    }

    private void renderCustomPlaylists(List<UserPlaylist> playlists) {
        containerPlaylists.removeAllViews();
        float dp = activity.getResources().getDisplayMetrics().density;

        for (UserPlaylist pl : playlists) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.bg_glass_card_subtle);
            row.setPadding((int) (12 * dp), (int) (12 * dp), (int) (12 * dp), (int) (12 * dp));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = (int) (8 * dp);
            row.setLayoutParams(lp);
            row.setClickable(true);
            row.setFocusable(true);

            TextView icon = new TextView(activity);
            icon.setText("🎶");
            icon.setTextSize(18f);
            icon.setBackgroundResource(R.drawable.bg_ios_pill);
            icon.setGravity(android.view.Gravity.CENTER);
            icon.setLayoutParams(new LinearLayout.LayoutParams((int) (44 * dp), (int) (44 * dp)));
            row.addView(icon);

            LinearLayout info = new LinearLayout(activity);
            info.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            infoLp.setMarginStart((int) (14 * dp));
            info.setLayoutParams(infoLp);

            TextView title = new TextView(activity);
            title.setText(pl.getName());
            title.setTextColor(ContextCompat.getColor(activity, R.color.text_primary));
            title.setTextSize(14f);
            title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
            info.addView(title);

            TextView count = new TextView(activity);
            int c = pl.getSongIds().size();
            count.setText(c + (c == 1 ? " track" : " tracks"));
            count.setTextColor(ContextCompat.getColor(activity, R.color.text_secondary));
            count.setTextSize(12f);
            info.addView(count);

            row.addView(info);

            row.setOnClickListener(v -> {
                HapticUtil.performClick(v);
                Intent intent = new Intent(activity, DetailActivity.class);
                intent.putExtra(DetailActivity.EXTRA_MODE, DetailActivity.MODE_PLAYLIST);
                intent.putExtra(DetailActivity.EXTRA_PLAYLIST_ID, pl.getId());
                activity.startActivity(intent);
            });
            containerPlaylists.addView(row);
        }
    }
}
