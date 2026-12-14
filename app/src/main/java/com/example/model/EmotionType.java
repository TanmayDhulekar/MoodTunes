package com.example.model;

import java.util.Locale;

/**
 * Primary visual and analytics emotion buckets used by MoodAtmosphereView,
 * Trend charts, and Home Bento mood cards.
 */
public enum EmotionType {
    HAPPY(MoodCategory.HAPPY, "😄", "#FFD60A", "Upbeat & Radiant", "Joyful, bright, and feel-good tracks from your library"),
    NATURAL(MoodCategory.NATURAL, "😐", "#34C759", "Balanced & Calm", "Steady acoustic, chill, and grounded tracks"),
    SAD(MoodCategory.SAD, "😢", "#0A84FF", "Deep & Reflective", "Emotional melodies for quiet reflection"),
    ANGRY(MoodCategory.ANGRY, "😡", "#FF453A", "High Voltage", "Intense, driving beats for release and energy");

    private final String label;
    private final String emoji;
    private final String hexColor;
    private final String playlistTitle;
    private final String playlistDesc;

    EmotionType(String label, String emoji, String hexColor, String playlistTitle, String playlistDesc) {
        this.label = label;
        this.emoji = emoji;
        this.hexColor = hexColor;
        this.playlistTitle = playlistTitle;
        this.playlistDesc = playlistDesc;
    }

    public String getLabel() {
        return label;
    }

    public String getMoodCategory() {
        return label;
    }

    public String getEmoji() {
        return emoji;
    }

    public String getHexColor() {
        return hexColor;
    }

    public String getPlaylistTitle() {
        return playlistTitle;
    }

    public String getPlaylistDesc() {
        return playlistDesc;
    }

    public static EmotionType fromMoodCategory(String mood) {
        if (mood == null) return NATURAL;
        String bucket = MoodCategory.toPrimaryBucket(mood).toLowerCase(Locale.ROOT);
        switch (bucket) {
            case "happy":
                return HAPPY;
            case "sad":
                return SAD;
            case "angry":
                return ANGRY;
            case "natural":
            default:
                return NATURAL;
        }
    }
}
