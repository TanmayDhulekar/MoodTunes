package com.example.ui;

import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.R;
import com.example.data.MoodRepository;
import com.example.data.SongRepository;
import com.example.model.EmotionType;
import com.example.model.MoodAnalyticsSummary;
import com.example.model.MoodCategory;
import com.example.model.MoodRecord;
import com.example.model.Song;
import com.example.music.MusicPlayer;
import com.example.util.HapticUtil;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Controller for Trends tab: quick mood check-ins, 7D/4W/6M charts, Room library breakdown,
 * and filterable Mood History list.
 */
public class TrendsTabController {

    public interface Host {
        void switchToTab(int tabId);
        void onMoodSelectedAtmosphere(EmotionType emotion);
    }

    private final AppCompatActivity activity;
    private final MoodRepository moodRepository;
    private final SongRepository songRepository;
    private final MusicPlayer musicPlayer;
    private final Host host;

    private String currentRange = MoodRepository.RANGE_WEEK;
    private int barMode = MoodBarChartView.MODE_MOODS;
    private EmotionType historyFilter = null; // null = All

    private final View layoutWelcome, cardLatestAnalysis;
    private final TextView tvAnalysisBadge, tvAnalysisTime, tvAnalysisEmoji, tvAnalysisTitle,
            tvAnalysisConfidence, tvAnalysisRecommendedTrack, btnAnalysisPlay;
    private final TextView btnRangeDays, btnRangeWeeks, btnRangeMonths, tvChartTitle;
    private final MoodTrendChartView chartTrends;
    private final TextView tvStatTotal, tvStatDominant, tvStatActiveDays;
    private final TextView btnBarModeMoods, btnBarModeLibrary;
    private final MoodBarChartView chartBars;

    private final ProgressBar progHappy, progNatural, progSad, progAngry;
    private final TextView tvPctHappy, tvPctNatural, tvPctSad, tvPctAngry;

    private final TextView chipAll, chipHappy, chipNatural, chipSad, chipAngry;
    private final TextView tvHistoryEmptyFilter;
    private final LinearLayout containerHistory;

    private final SimpleDateFormat historyTimeFmt = new SimpleDateFormat("MMM d • h:mm a", Locale.US);

    public TrendsTabController(AppCompatActivity activity,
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

        layoutWelcome = root.findViewById(R.id.layout_trends_welcome);
        cardLatestAnalysis = root.findViewById(R.id.card_first_scan_analysis);
        tvAnalysisBadge = root.findViewById(R.id.tv_analysis_badge);
        tvAnalysisTime = root.findViewById(R.id.tv_analysis_time);
        tvAnalysisEmoji = root.findViewById(R.id.tv_analysis_emoji);
        tvAnalysisTitle = root.findViewById(R.id.tv_analysis_title);
        tvAnalysisConfidence = root.findViewById(R.id.tv_analysis_confidence);
        tvAnalysisRecommendedTrack = root.findViewById(R.id.tv_analysis_recommended_track);
        btnAnalysisPlay = root.findViewById(R.id.btn_analysis_play_track);

        btnRangeDays = root.findViewById(R.id.btn_trends_days);
        btnRangeWeeks = root.findViewById(R.id.btn_trends_weeks);
        btnRangeMonths = root.findViewById(R.id.btn_trends_months);
        tvChartTitle = root.findViewById(R.id.tv_chart_title);
        chartTrends = root.findViewById(R.id.chart_mood_trends);

        tvStatTotal = root.findViewById(R.id.tv_stat_total_scans);
        tvStatDominant = root.findViewById(R.id.tv_stat_dominant_mood);
        tvStatActiveDays = root.findViewById(R.id.tv_stat_streak_days);

        btnBarModeMoods = root.findViewById(R.id.btn_bar_mode_moods);
        btnBarModeLibrary = root.findViewById(R.id.btn_bar_mode_library);
        chartBars = root.findViewById(R.id.chart_mood_bars);

        progHappy = root.findViewById(R.id.progress_mood_happy);
        progNatural = root.findViewById(R.id.progress_mood_natural);
        progSad = root.findViewById(R.id.progress_mood_sad);
        progAngry = root.findViewById(R.id.progress_mood_angry);
        tvPctHappy = root.findViewById(R.id.tv_pct_happy);
        tvPctNatural = root.findViewById(R.id.tv_pct_natural);
        tvPctSad = root.findViewById(R.id.tv_pct_sad);
        tvPctAngry = root.findViewById(R.id.tv_pct_angry);

        chipAll = root.findViewById(R.id.chip_filter_all);
        chipHappy = root.findViewById(R.id.chip_filter_happy);
        chipNatural = root.findViewById(R.id.chip_filter_natural);
        chipSad = root.findViewById(R.id.chip_filter_sad);
        chipAngry = root.findViewById(R.id.chip_filter_angry);
        tvHistoryEmptyFilter = root.findViewById(R.id.tv_history_empty_filter);
        containerHistory = root.findViewById(R.id.container_mood_history);

        setupListeners(root);
    }

    private void setupListeners(View root) {
        root.findViewById(R.id.btn_checkin_happy).setOnClickListener(v -> logQuickCheckIn(v, EmotionType.HAPPY));
        root.findViewById(R.id.btn_checkin_natural).setOnClickListener(v -> logQuickCheckIn(v, EmotionType.NATURAL));
        root.findViewById(R.id.btn_checkin_sad).setOnClickListener(v -> logQuickCheckIn(v, EmotionType.SAD));
        root.findViewById(R.id.btn_checkin_angry).setOnClickListener(v -> logQuickCheckIn(v, EmotionType.ANGRY));

        root.findViewById(R.id.btn_welcome_start_scan).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            host.switchToTab(2);
        });

        btnRangeDays.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            currentRange = MoodRepository.RANGE_WEEK;
            tvChartTitle.setText("7-Day Sentiment Curve");
            refresh();
        });
        btnRangeWeeks.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            currentRange = MoodRepository.RANGE_MONTH;
            tvChartTitle.setText("4-Week Sentiment Curve");
            refresh();
        });
        btnRangeMonths.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            currentRange = MoodRepository.RANGE_SIX_MONTHS;
            tvChartTitle.setText("6-Month Sentiment Curve");
            refresh();
        });

        btnBarModeMoods.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            barMode = MoodBarChartView.MODE_MOODS;
            chartBars.setChartMode(barMode);
            styleBarToggle();
        });
        btnBarModeLibrary.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            barMode = MoodBarChartView.MODE_LIBRARY;
            chartBars.setChartMode(barMode);
            styleBarToggle();
        });

        root.findViewById(R.id.btn_history_clear).setOnClickListener(v -> {
            HapticUtil.performClick(v);
            new AlertDialog.Builder(activity)
                    .setTitle("Clear Mood History?")
                    .setMessage("This clears all logged facial scans and check-ins. Your local music stays untouched.")
                    .setPositiveButton("Clear", (d, w) -> {
                        moodRepository.clearMoodHistory();
                        refresh();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        chipAll.setOnClickListener(v -> selectHistoryFilter(v, null));
        chipHappy.setOnClickListener(v -> selectHistoryFilter(v, EmotionType.HAPPY));
        chipNatural.setOnClickListener(v -> selectHistoryFilter(v, EmotionType.NATURAL));
        chipSad.setOnClickListener(v -> selectHistoryFilter(v, EmotionType.SAD));
        chipAngry.setOnClickListener(v -> selectHistoryFilter(v, EmotionType.ANGRY));
    }

    private void logQuickCheckIn(View v, EmotionType emotion) {
        HapticUtil.performSuccessTick(v);
        host.onMoodSelectedAtmosphere(emotion);
        songRepository.getSongsByPrimaryBucket(emotion.getMoodCategory(), matched -> {
            String title = matched.isEmpty() ? "Mood Check-in" : matched.get(0).getTitle();
            String artist = matched.isEmpty() ? "Personal Log" : matched.get(0).getArtist();
            int songId = matched.isEmpty() ? 0 : matched.get(0).getId();
            moodRepository.addMoodRecord(emotion, 1.0f, "Quick Check-in", title, artist, songId);
            Toast.makeText(activity, "Logged " + emotion.getEmoji() + " " + emotion.getLabel(), Toast.LENGTH_SHORT).show();
            refresh();
        });
    }

    private void selectHistoryFilter(View v, EmotionType filter) {
        HapticUtil.performClick(v);
        historyFilter = filter;
        renderHistoryList(moodRepository.getMoodHistory());
        styleFilterChips();
    }

    public void refresh() {
        List<MoodRecord> history = moodRepository.getMoodHistory();
        MoodAnalyticsSummary summary = moodRepository.getAnalyticsSummary(currentRange);

        styleRangeButtons();
        styleBarToggle();
        styleFilterChips();

        if (history.isEmpty()) {
            layoutWelcome.setVisibility(View.VISIBLE);
            cardLatestAnalysis.setVisibility(View.GONE);
        } else {
            layoutWelcome.setVisibility(View.GONE);
            cardLatestAnalysis.setVisibility(View.VISIBLE);
            bindLatestAnalysisCard(history.get(0));
        }

        int maxPoints = MoodRepository.RANGE_WEEK.equals(currentRange) ? 10
                : (MoodRepository.RANGE_MONTH.equals(currentRange) ? 20 : 35);
        chartTrends.setMoodRecords(history, maxPoints);

        tvStatTotal.setText(String.valueOf(summary.totalScans));
        tvStatDominant.setText(summary.totalScans == 0
                ? "—"
                : summary.dominantMood.getEmoji() + " " + summary.dominantMood.getLabel());
        tvStatActiveDays.setText(String.valueOf(summary.activeStreakDays));

        songRepository.getStats(stats -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            Map<String, Integer> libCounts = new LinkedHashMap<>();
            libCounts.put(MoodCategory.HAPPY, stats[2]);
            libCounts.put(MoodCategory.NATURAL, stats[3]);
            libCounts.put(MoodCategory.SAD, stats[4]);
            libCounts.put(MoodCategory.ANGRY, stats[5]);
            chartBars.setData(summary.moodCounts, libCounts, summary.totalScans);
        });

        updateBreakdownProgressBars(summary);
        renderHistoryList(history);
    }

    private void bindLatestAnalysisCard(MoodRecord latest) {
        EmotionType em = latest.getEmotion();
        tvAnalysisBadge.setText(latest.getSource() != null ? latest.getSource().toUpperCase(Locale.US) : "MOOD LOG");
        tvAnalysisTime.setText(historyTimeFmt.format(new Date(latest.getTimestamp())));
        tvAnalysisEmoji.setText(em.getEmoji());
        tvAnalysisTitle.setText(em.getLabel());
        tvAnalysisConfidence.setText(Math.round(latest.getConfidence() * 100f) + "% Confidence");
        String trackNote = (latest.getSongTitle() != null && !latest.getSongTitle().isEmpty())
                ? "Synced: " + latest.getSongTitle()
                : "Tap Play Mood to listen to matching local tracks";
        tvAnalysisRecommendedTrack.setText(trackNote);

        btnAnalysisPlay.setOnClickListener(v -> {
            HapticUtil.performClick(v);
            playMoodBucket(em.getMoodCategory());
        });
    }

    private void updateBreakdownProgressBars(MoodAnalyticsSummary summary) {
        int total = Math.max(1, summary.totalScans);
        int h = summary.moodCounts.containsKey(EmotionType.HAPPY) ? summary.moodCounts.get(EmotionType.HAPPY) : 0;
        int n = summary.moodCounts.containsKey(EmotionType.NATURAL) ? summary.moodCounts.get(EmotionType.NATURAL) : 0;
        int s = summary.moodCounts.containsKey(EmotionType.SAD) ? summary.moodCounts.get(EmotionType.SAD) : 0;
        int a = summary.moodCounts.containsKey(EmotionType.ANGRY) ? summary.moodCounts.get(EmotionType.ANGRY) : 0;

        int ph = summary.totalScans == 0 ? 0 : Math.round((h * 100f) / total);
        int pn = summary.totalScans == 0 ? 0 : Math.round((n * 100f) / total);
        int ps = summary.totalScans == 0 ? 0 : Math.round((s * 100f) / total);
        int pa = summary.totalScans == 0 ? 0 : Math.round((a * 100f) / total);

        progHappy.setProgress(ph);
        progNatural.setProgress(pn);
        progSad.setProgress(ps);
        progAngry.setProgress(pa);
        tvPctHappy.setText(ph + "%");
        tvPctNatural.setText(pn + "%");
        tvPctSad.setText(ps + "%");
        tvPctAngry.setText(pa + "%");
    }

    private void renderHistoryList(List<MoodRecord> allHistory) {
        containerHistory.removeAllViews();
        List<MoodRecord> filtered = new ArrayList<>();
        for (MoodRecord r : allHistory) {
            if (historyFilter == null || r.getEmotion() == historyFilter) {
                filtered.add(r);
            }
        }

        if (filtered.isEmpty()) {
            tvHistoryEmptyFilter.setVisibility(View.VISIBLE);
            tvHistoryEmptyFilter.setText(allHistory.isEmpty()
                    ? "No mood entries yet. Scan your face or log a quick check-in above."
                    : "No entries matching " + historyFilter.getLabel() + ".");
            return;
        }
        tvHistoryEmptyFilter.setVisibility(View.GONE);

        int limit = Math.min(filtered.size(), 40);
        for (int i = 0; i < limit; i++) {
            MoodRecord record = filtered.get(i);
            View row = LayoutInflater.from(activity).inflate(R.layout.item_mood_history, containerHistory, false);
            TextView tvEmoji = row.findViewById(R.id.tv_history_emoji);
            TextView tvEmotion = row.findViewById(R.id.tv_history_emotion);
            TextView tvConf = row.findViewById(R.id.tv_history_confidence);
            TextView tvSource = row.findViewById(R.id.tv_history_source);
            TextView tvMusic = row.findViewById(R.id.tv_history_music);
            TextView tvTime = row.findViewById(R.id.tv_history_time);
            ImageView btnPlay = row.findViewById(R.id.btn_history_play);
            ImageView btnDelete = row.findViewById(R.id.btn_history_delete);

            EmotionType em = record.getEmotion();
            tvEmoji.setText(em.getEmoji());
            tvEmotion.setText(em.getLabel());
            tvConf.setText(Math.round(record.getConfidence() * 100f) + "% Match");
            tvSource.setText(record.getSource() != null ? record.getSource() : "Log");
            tvMusic.setText(record.getSongTitle() != null && !record.getSongTitle().isEmpty()
                    ? "🎵 " + record.getSongTitle()
                    : "🎵 Local Mood Session");
            tvTime.setText(historyTimeFmt.format(new Date(record.getTimestamp())));

            btnPlay.setOnClickListener(v -> {
                HapticUtil.performClick(v);
                playMoodBucket(em.getMoodCategory());
            });
            btnDelete.setOnClickListener(v -> {
                HapticUtil.performClick(v);
                moodRepository.deleteMoodRecord(record.getId());
                refresh();
            });
            containerHistory.addView(row);
        }
    }

    private void playMoodBucket(String mood) {
        songRepository.getSongsByPrimaryBucket(mood, matched -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (!matched.isEmpty()) {
                List<Song> queue = new ArrayList<>(matched);
                Collections.shuffle(queue);
                musicPlayer.playPlaylist(queue, 0);
                Toast.makeText(activity, "Playing " + mood + " local tracks", Toast.LENGTH_SHORT).show();
            } else {
                songRepository.getAllSongs(all -> {
                    if (all.isEmpty()) {
                        Toast.makeText(activity, "Import local audio files first to play!", Toast.LENGTH_SHORT).show();
                    } else {
                        List<Song> queue = new ArrayList<>(all);
                        Collections.shuffle(queue);
                        musicPlayer.playPlaylist(queue, 0);
                        Toast.makeText(activity, "No " + mood + " songs tagged yet; shuffling library", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void styleRangeButtons() {
        styleSegButton(btnRangeDays, MoodRepository.RANGE_WEEK.equals(currentRange));
        styleSegButton(btnRangeWeeks, MoodRepository.RANGE_MONTH.equals(currentRange));
        styleSegButton(btnRangeMonths, MoodRepository.RANGE_SIX_MONTHS.equals(currentRange));
    }

    private void styleSegButton(TextView btn, boolean active) {
        btn.setBackgroundResource(active ? R.drawable.bg_ios_pill_active : R.drawable.bg_glass_service_item);
        btn.setTextColor(ContextCompat.getColor(activity, active ? android.R.color.black : R.color.text_secondary));
    }

    private void styleBarToggle() {
        boolean moodsActive = barMode == MoodBarChartView.MODE_MOODS;
        btnBarModeMoods.setBackgroundResource(moodsActive ? R.drawable.bg_ios_pill_active : 0);
        btnBarModeMoods.setTextColor(ContextCompat.getColor(activity, moodsActive ? android.R.color.black : R.color.text_secondary));
        btnBarModeLibrary.setBackgroundResource(!moodsActive ? R.drawable.bg_ios_pill_active : 0);
        btnBarModeLibrary.setTextColor(ContextCompat.getColor(activity, !moodsActive ? android.R.color.black : R.color.text_secondary));
    }

    private void styleFilterChips() {
        styleChip(chipAll, historyFilter == null);
        styleChip(chipHappy, historyFilter == EmotionType.HAPPY);
        styleChip(chipNatural, historyFilter == EmotionType.NATURAL);
        styleChip(chipSad, historyFilter == EmotionType.SAD);
        styleChip(chipAngry, historyFilter == EmotionType.ANGRY);
    }

    private void styleChip(TextView chip, boolean active) {
        chip.setBackgroundResource(active ? R.drawable.bg_ios_pill_active : R.drawable.bg_ios_pill);
        chip.setTextColor(ContextCompat.getColor(activity, active ? android.R.color.black : R.color.text_primary));
    }
}
