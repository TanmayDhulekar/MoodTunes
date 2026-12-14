package com.example.ui;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Dialog;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;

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

import java.util.List;
import java.util.Locale;

/**
 * Full-Screen Cyber-Obsidian Glassmorphic Player dialog wired to Media3 MusicPlayer & Room SongRepository.
 */
public final class FullPlayerDialogHelper {

    private FullPlayerDialogHelper() {}

    public static Dialog show(AppCompatActivity activity,
                              MusicPlayer musicPlayer,
                              SongRepository songRepository,
                              MoodRepository moodRepository,
                              Runnable onLibraryChanged) {
        if (activity == null || musicPlayer == null || activity.isFinishing() || activity.isDestroyed()) {
            return null;
        }

        Dialog dialog = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setWindowAnimations(R.style.GlassPlayerAnimation);
        }
        dialog.setContentView(R.layout.dialog_full_player);

        MoodAtmosphereView moodAtmosphere = dialog.findViewById(R.id.player_mood_atmosphere);
        View btnCollapse = dialog.findViewById(R.id.player_btn_collapse);
        View btnSoundSettings = dialog.findViewById(R.id.player_btn_sound_settings);
        View btnDevice = dialog.findViewById(R.id.player_btn_device);
        View btnSettings = dialog.findViewById(R.id.player_btn_settings);
        View btnQueue = dialog.findViewById(R.id.player_btn_queue_bottom);

        TextView tvAlbumTitle = dialog.findViewById(R.id.player_tv_album_title);
        View badgeMood = dialog.findViewById(R.id.player_badge_mood);
        TextView tvMoodEmoji = dialog.findViewById(R.id.player_tv_mood_emoji);
        TextView tvMoodLabel = dialog.findViewById(R.id.player_tv_mood_label);

        TextView btnModeVinyl = dialog.findViewById(R.id.player_btn_mode_vinyl);
        TextView btnModeDetails = dialog.findViewById(R.id.player_btn_mode_details);
        View vinylStage = dialog.findViewById(R.id.player_vinyl_stage);
        View vinylDiscRotator = dialog.findViewById(R.id.player_vinyl_disc_rotator);
        View detailsStage = dialog.findViewById(R.id.player_details_stage);
        ImageView imgCover = dialog.findViewById(R.id.player_img_cover);

        TextView infoTitle = dialog.findViewById(R.id.player_info_title);
        TextView infoArtist = dialog.findViewById(R.id.player_info_artist);
        TextView infoDurationMood = dialog.findViewById(R.id.player_info_duration_mood);
        TextView infoUri = dialog.findViewById(R.id.player_info_uri);
        Button btnRetagMood = dialog.findViewById(R.id.player_btn_retag_mood);

        TextView tvTitle = dialog.findViewById(R.id.player_tv_title);
        TextView tvArtist = dialog.findViewById(R.id.player_tv_artist);
        ImageView btnLike = dialog.findViewById(R.id.player_btn_like);

        AudioVisualizerView visualizer = dialog.findViewById(R.id.player_visualizer_bars);
        SeekBar seekBar = dialog.findViewById(R.id.player_seekbar);
        TextView tvCurrentTime = dialog.findViewById(R.id.player_tv_current_time);
        TextView tvDuration = dialog.findViewById(R.id.player_tv_duration);

        ImageView btnShuffle = dialog.findViewById(R.id.player_btn_shuffle);
        ImageView btnPrev = dialog.findViewById(R.id.player_btn_prev);
        ImageView btnPlayPause = dialog.findViewById(R.id.player_btn_play_pause);
        ImageView btnNext = dialog.findViewById(R.id.player_btn_next);
        ImageView btnRepeat = dialog.findViewById(R.id.player_btn_repeat);

        ObjectAnimator vinylAnimator = ObjectAnimator.ofFloat(vinylDiscRotator, View.ROTATION, 0f, 360f);
        vinylAnimator.setDuration(14000);
        vinylAnimator.setRepeatCount(ValueAnimator.INFINITE);
        vinylAnimator.setInterpolator(new LinearInterpolator());

        final boolean[] isSeeking = {false};

        Runnable syncUi = () -> {
            Song song = musicPlayer.getCurrentSong();
            boolean playing = musicPlayer.isPlaying();

            if (song != null) {
                tvTitle.setText(song.getTitle());
                tvArtist.setText(song.getArtist());
                tvAlbumTitle.setText(MoodCategory.getLabelForMood(song.getMood()));
                tvMoodEmoji.setText(MoodCategory.getEmojiForMood(song.getMood()));
                tvMoodLabel.setText(MoodCategory.normalizeMood(song.getMood()) + " • Re-tag");
                AlbumArtCache.loadInto(activity, song, imgCover);

                infoTitle.setText(song.getTitle());
                infoArtist.setText(song.getArtist());
                infoDurationMood.setText(song.getFormattedDuration() + " • " + MoodCategory.getLabelForMood(song.getMood()));
                infoUri.setText(song.getContentUri() != null ? song.getContentUri() : "Device storage");

                btnLike.setImageResource(song.isFavorite() ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
                moodAtmosphere.setMood(EmotionType.fromMoodCategory(song.getMood()));
            } else {
                tvTitle.setText("No track selected");
                tvArtist.setText("Import audio files to play");
                tvAlbumTitle.setText("MoodTunes Studio");
                tvMoodEmoji.setText("😐");
                tvMoodLabel.setText("Natural");
                moodAtmosphere.setMood(EmotionType.NATURAL);
            }

            visualizer.setSong(song);
            visualizer.setPlaying(playing);
            btnPlayPause.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);

            if (playing) {
                if (!vinylAnimator.isStarted()) {
                    vinylAnimator.start();
                } else if (vinylAnimator.isPaused()) {
                    vinylAnimator.resume();
                }
            } else if (vinylAnimator.isRunning()) {
                vinylAnimator.pause();
            }

            int teal = ContextCompat.getColor(activity, R.color.theme_primary);
            int muted = 0xFF8FA6C4;
            btnShuffle.setColorFilter(musicPlayer.isShuffleEnabled() ? teal : muted);

            int rep = musicPlayer.getRepeatMode();
            if (rep == MusicPlayer.REPEAT_OFF) {
                btnRepeat.setColorFilter(muted);
                btnRepeat.setAlpha(0.7f);
            } else if (rep == MusicPlayer.REPEAT_ONE) {
                btnRepeat.setColorFilter(teal);
                btnRepeat.setAlpha(1.0f);
            } else {
                btnRepeat.setColorFilter(teal);
                btnRepeat.setAlpha(0.95f);
            }

            long dur = musicPlayer.getDuration();
            long pos = musicPlayer.getCurrentPosition();
            tvCurrentTime.setText(formatMs(pos));
            tvDuration.setText(formatMs(dur));
            if (!isSeeking[0] && dur > 0) {
                seekBar.setMax((int) dur);
                seekBar.setProgress((int) Math.min(pos, dur));
            }
        };

        MusicPlayer.PlaybackCallback callback = new MusicPlayer.PlaybackCallback() {
            @Override
            public void onTrackChanged(Song song) {
                activity.runOnUiThread(syncUi);
            }

            @Override
            public void onPlaybackStateChanged(boolean isPlaying) {
                activity.runOnUiThread(syncUi);
            }

            @Override
            public void onProgressUpdate(long currentMs, long totalMs) {
                activity.runOnUiThread(() -> {
                    if (!dialog.isShowing() || isSeeking[0]) return;
                    tvCurrentTime.setText(formatMs(currentMs));
                    tvDuration.setText(formatMs(totalMs));
                    if (totalMs > 0) {
                        seekBar.setMax((int) totalMs);
                        seekBar.setProgress((int) Math.min(currentMs, totalMs));
                    }
                });
            }

            @Override
            public void onQueueChanged(List<Song> queue, int currentIndex) {
                activity.runOnUiThread(syncUi);
            }
        };

        musicPlayer.addCallback(callback);
        dialog.setOnDismissListener(d -> {
            musicPlayer.removeCallback(callback);
            vinylAnimator.cancel();
        });

        btnModeVinyl.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            vinylStage.setVisibility(View.VISIBLE);
            detailsStage.setVisibility(View.GONE);
            btnModeVinyl.setBackgroundResource(R.drawable.bg_ios_pill_active);
            btnModeVinyl.setTextColor(ContextCompat.getColor(activity, android.R.color.black));
            btnModeDetails.setBackgroundResource(0);
            btnModeDetails.setTextColor(ContextCompat.getColor(activity, R.color.text_secondary));
        });

        btnModeDetails.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            vinylStage.setVisibility(View.GONE);
            detailsStage.setVisibility(View.VISIBLE);
            btnModeDetails.setBackgroundResource(R.drawable.bg_ios_pill_active);
            btnModeDetails.setTextColor(ContextCompat.getColor(activity, android.R.color.black));
            btnModeVinyl.setBackgroundResource(0);
            btnModeVinyl.setTextColor(ContextCompat.getColor(activity, R.color.text_secondary));
        });

        View.OnClickListener retagAction = v -> {
            HapticUtil.performClick(v);
            Song current = musicPlayer.getCurrentSong();
            if (current != null) {
                LocalAudioImporter.showRetagMoodDialog(activity, current, songRepository, () -> {
                    syncUi.run();
                    if (onLibraryChanged != null) onLibraryChanged.run();
                });
            }
        };
        badgeMood.setOnClickListener(retagAction);
        btnRetagMood.setOnClickListener(retagAction);

        btnLike.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            Song current = musicPlayer.getCurrentSong();
            if (current != null && songRepository != null) {
                songRepository.toggleFavorite(current, fav -> {
                    syncUi.run();
                    if (onLibraryChanged != null) onLibraryChanged.run();
                });
            }
        });

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser) {
                    tvCurrentTime.setText(formatMs(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                isSeeking[0] = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                isSeeking[0] = false;
                musicPlayer.seekTo(bar.getProgress());
            }
        });

        btnPlayPause.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            musicPlayer.togglePlayPause();
        });
        btnPrev.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            musicPlayer.playPrevious();
        });
        btnNext.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            musicPlayer.playNext();
        });
        btnShuffle.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            musicPlayer.toggleShuffle();
            syncUi.run();
            Toast.makeText(activity,
                    musicPlayer.isShuffleEnabled() ? "Shuffle On" : "Shuffle Off",
                    Toast.LENGTH_SHORT).show();
        });
        btnRepeat.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            musicPlayer.cycleRepeatMode();
            syncUi.run();
            int mode = musicPlayer.getRepeatMode();
            String msg = mode == MusicPlayer.REPEAT_ONE ? "Repeat One"
                    : (mode == MusicPlayer.REPEAT_ALL ? "Repeat All" : "Repeat Off");
            Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show();
        });

        btnSoundSettings.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            SoundSettingsDialog.show(activity, musicPlayer);
        });
        btnDevice.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            SoundSettingsDialog.show(activity, musicPlayer);
        });

        btnSettings.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            showMusicPreferencesDialog(activity, moodRepository);
        });

        btnQueue.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            new QueueBottomSheetFragment().show(activity.getSupportFragmentManager(), "queue_sheet");
        });

        btnCollapse.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            dialog.dismiss();
        });

        syncUi.run();
        dialog.show();
        return dialog;
    }

    public static void showMusicPreferencesDialog(AppCompatActivity activity, MoodRepository moodRepository) {
        if (activity == null || moodRepository == null) return;
        Dialog prefDialog = new Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_music_settings, null);
        prefDialog.setContentView(view);

        UserProfile profile = moodRepository.getUserProfile();
        SwitchCompat switchAutoPlay = view.findViewById(R.id.switch_pref_autoplay);
        SwitchCompat switchHaptics = view.findViewById(R.id.switch_pref_haptics);
        View btnClose = view.findViewById(R.id.settings_btn_close);
        Button btnSave = view.findViewById(R.id.btn_save_settings);

        switchAutoPlay.setChecked(profile.isAutoPlayOnDetection());
        switchHaptics.setChecked(profile.isHapticFeedbackEnabled());

        btnClose.setOnClickListener(v -> prefDialog.dismiss());
        btnSave.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            profile.setAutoPlayOnDetection(switchAutoPlay.isChecked());
            profile.setHapticFeedbackEnabled(switchHaptics.isChecked());
            moodRepository.saveProfilePreferences();
            Toast.makeText(activity, "Preferences saved", Toast.LENGTH_SHORT).show();
            prefDialog.dismiss();
        });

        prefDialog.show();
    }

    private static String formatMs(long ms) {
        if (ms <= 0) return "0:00";
        long totalSec = ms / 1000L;
        long mins = totalSec / 60L;
        long secs = totalSec % 60L;
        return String.format(Locale.US, "%d:%02d", mins, secs);
    }
}
