package com.example.model;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Mood categories supported by MoodTunes' FER+ neural classifier and local music library.
 */
public final class MoodCategory {
    public static final String ALL = "All";
    public static final String HAPPY = "Happy";
    public static final String NATURAL = "Natural";
    public static final String NEUTRAL = "Natural";
    public static final String SAD = "Sad";
    public static final String ANGRY = "Angry";
    public static final String SURPRISED = "Surprised";
    public static final String DISGUST = "Disgust";
    public static final String FEAR = "Fear";
    public static final String CONTEMPT = "Contempt";

    private MoodCategory() {}

    /**
     * Maps raw FER+ model emotion labels into canonical MoodTunes mood categories.
     */
    public static String getMoodFromEmotion(String rawEmotion) {
        if (rawEmotion == null) return NATURAL;
        switch (rawEmotion.trim().toLowerCase(Locale.ROOT)) {
            case "happy":
                return HAPPY;
            case "sad":
                return SAD;
            case "anger":
            case "angry":
                return ANGRY;
            case "surprised":
            case "surprise":
                return SURPRISED;
            case "disgust":
                return DISGUST;
            case "fear":
                return FEAR;
            case "contempt":
                return CONTEMPT;
            case "neutral":
            case "natural":
            default:
                return NATURAL;
        }
    }

    /**
     * Collapses 8-class FER+ moods to one of the 4 primary Home Bento mood buckets
     * (Happy, Natural, Sad, Angry) when needed for mood-bucket playback or trend buckets.
     */
    public static String toPrimaryBucket(String mood) {
        String normalized = normalizeMood(mood);
        switch (normalized) {
            case HAPPY:
            case SURPRISED:
                return HAPPY;
            case SAD:
            case FEAR:
                return SAD;
            case ANGRY:
            case DISGUST:
            case CONTEMPT:
                return ANGRY;
            case NATURAL:
            default:
                return NATURAL;
        }
    }

    public static String normalizeMood(String mood) {
        if (mood == null || mood.trim().isEmpty()) return NATURAL;
        String lower = mood.trim().toLowerCase(Locale.ROOT);
        if (lower.equals("all")) return ALL;
        return getMoodFromEmotion(lower);
    }

    public static String getEmojiForMood(String mood) {
        String normalized = normalizeMood(mood);
        switch (normalized) {
            case HAPPY:
                return "😄";
            case SAD:
                return "😢";
            case ANGRY:
                return "😡";
            case SURPRISED:
                return "😲";
            case DISGUST:
                return "🤢";
            case FEAR:
                return "😨";
            case CONTEMPT:
                return "😒";
            case ALL:
                return "🌟";
            case NATURAL:
            default:
                return "😐";
        }
    }

    public static String getLabelForMood(String mood) {
        return getEmojiForMood(mood) + " " + normalizeMood(mood);
    }

    public static List<String> getLibraryFilterMoods() {
        return Arrays.asList(ALL, HAPPY, NATURAL, SAD, ANGRY, SURPRISED, FEAR, DISGUST, CONTEMPT);
    }

    public static List<String> getTaggingMoods() {
        return Arrays.asList(HAPPY, NATURAL, SAD, ANGRY, SURPRISED, FEAR, DISGUST, CONTEMPT);
    }
}
