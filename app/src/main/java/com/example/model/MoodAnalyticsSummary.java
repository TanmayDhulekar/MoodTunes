package com.example.model;

import java.util.List;
import java.util.Map;

public class MoodAnalyticsSummary {
    public final String rangeLabel;
    public final int totalScans;
    public final EmotionType dominantMood;
    public final float averageConfidence;
    public final float averageValence;
    public final int deltaPercent;
    public final int activeStreakDays;
    public final List<Float> trendPoints;
    public final List<String> trendAxisLabels;
    public final Map<EmotionType, Integer> moodCounts;

    public MoodAnalyticsSummary(
            String rangeLabel,
            int totalScans,
            EmotionType dominantMood,
            float averageConfidence,
            float averageValence,
            int deltaPercent,
            int activeStreakDays,
            List<Float> trendPoints,
            List<String> trendAxisLabels,
            Map<EmotionType, Integer> moodCounts) {
        this.rangeLabel = rangeLabel;
        this.totalScans = totalScans;
        this.dominantMood = dominantMood;
        this.averageConfidence = averageConfidence;
        this.averageValence = averageValence;
        this.deltaPercent = deltaPercent;
        this.activeStreakDays = activeStreakDays;
        this.trendPoints = trendPoints;
        this.trendAxisLabels = trendAxisLabels;
        this.moodCounts = moodCounts;
    }
}
