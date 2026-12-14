package com.example.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.R;
import com.example.model.EmotionType;
import com.example.model.MoodAnalyticsSummary;
import com.example.model.MoodRecord;
import com.example.model.UserPlaylist;
import com.example.model.UserProfile;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Local SharedPreferences + Gson store for UserProfile, MoodRecord history,
 * Trends analytics, and custom UserPlaylists (linking to Room Song IDs).
 */
public class MoodRepository {

    public static final String RANGE_WEEK = "7D";
    public static final String RANGE_MONTH = "4W";
    public static final String RANGE_SIX_MONTHS = "6M";

    private static final String PREF_NAME = "moodtunes_prefs_v2";
    private static final String KEY_PROFILE = "user_profile";
    private static final String KEY_RECORDS = "mood_records";
    private static final String KEY_PLAYLISTS = "user_playlists";
    private static final String KEY_ONBOARDED = "profile_onboarded";

    private static MoodRepository instance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final Gson gson;

    private UserProfile userProfile;
    private List<MoodRecord> moodHistory;
    private List<UserPlaylist> customPlaylists;

    private MoodRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.gson = new Gson();
        loadState();
    }

    public static synchronized MoodRepository getInstance(Context context) {
        if (instance == null) {
            instance = new MoodRepository(context);
        }
        return instance;
    }

    private void loadState() {
        String profileJson = prefs.getString(KEY_PROFILE, null);
        if (profileJson != null) {
            try {
                userProfile = gson.fromJson(profileJson, UserProfile.class);
            } catch (Exception ignored) {
                userProfile = null;
            }
        }
        if (userProfile == null) {
            userProfile = new UserProfile("Listener", "MT-1024", R.drawable.avatar_1, "avatar_1", true, true, 0);
        } else if (userProfile.getAvatarResId() == 0) {
            userProfile.setAvatarResId(resolveAvatarResId(userProfile.getAvatarName()));
        }

        String recordsJson = prefs.getString(KEY_RECORDS, null);
        if (recordsJson != null) {
            try {
                Type type = new TypeToken<List<MoodRecord>>() {}.getType();
                moodHistory = gson.fromJson(recordsJson, type);
            } catch (Exception ignored) {
                moodHistory = null;
            }
        }
        if (moodHistory == null) {
            moodHistory = new ArrayList<>();
        }

        String playlistsJson = prefs.getString(KEY_PLAYLISTS, null);
        if (playlistsJson != null) {
            try {
                Type type = new TypeToken<List<UserPlaylist>>() {}.getType();
                customPlaylists = gson.fromJson(playlistsJson, type);
            } catch (Exception ignored) {
                customPlaylists = null;
            }
        }
        if (customPlaylists == null) {
            customPlaylists = new ArrayList<>();
        }
    }

    public static int resolveAvatarResId(String avatarName) {
        if ("avatar_2".equals(avatarName)) return R.drawable.avatar_2;
        if ("avatar_3".equals(avatarName)) return R.drawable.avatar_3;
        if ("avatar_4".equals(avatarName)) return R.drawable.avatar_4;
        if ("avatar_5".equals(avatarName)) return R.drawable.avatar_5;
        if ("avatar_6".equals(avatarName)) return R.drawable.avatar_6;
        return R.drawable.avatar_1;
    }

    public static String resolveAvatarName(int resId) {
        if (resId == R.drawable.avatar_2) return "avatar_2";
        if (resId == R.drawable.avatar_3) return "avatar_3";
        if (resId == R.drawable.avatar_4) return "avatar_4";
        if (resId == R.drawable.avatar_5) return "avatar_5";
        if (resId == R.drawable.avatar_6) return "avatar_6";
        return "avatar_1";
    }

    public synchronized boolean isProfileCreated() {
        return prefs.getBoolean(KEY_ONBOARDED, false);
    }

    public synchronized UserProfile getUserProfile() {
        return userProfile;
    }

    public synchronized void createOrUpdateProfile(String username, int avatarResId) {
        String cleanName = (username == null || username.trim().isEmpty()) ? "Listener" : username.trim();
        userProfile.setName(cleanName);
        if (avatarResId != 0) {
            userProfile.setAvatarResId(avatarResId);
            userProfile.setAvatarName(resolveAvatarName(avatarResId));
        }
        String prefix = cleanName.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.US);
        if (prefix.length() > 2) prefix = prefix.substring(0, 2);
        if (prefix.isEmpty()) prefix = "MT";
        int suffix = Math.abs(cleanName.hashCode() % 9000) + 1000;
        userProfile.setSoundId(prefix + "-" + suffix);
        prefs.edit()
                .putString(KEY_PROFILE, gson.toJson(userProfile))
                .putBoolean(KEY_ONBOARDED, true)
                .apply();
    }

    public synchronized void saveProfilePreferences() {
        prefs.edit().putString(KEY_PROFILE, gson.toJson(userProfile)).apply();
    }

    public synchronized void resetProfileSession() {
        prefs.edit().putBoolean(KEY_ONBOARDED, false).apply();
    }

    public synchronized void addMoodRecord(EmotionType emotion, float confidence, String source,
                                           String songTitle, String songArtist, int songId) {
        MoodRecord record = new MoodRecord(
                UUID.randomUUID().toString(),
                emotion,
                confidence,
                System.currentTimeMillis(),
                source,
                songTitle,
                songArtist,
                songId
        );
        moodHistory.add(0, record);
        if (moodHistory.size() > 150) {
            moodHistory = new ArrayList<>(moodHistory.subList(0, 150));
        }
        if ("Face Scan".equalsIgnoreCase(source) || "Quick Check-in".equalsIgnoreCase(source)) {
            userProfile.setTotalScansCount(userProfile.getTotalScansCount() + 1);
            saveProfilePreferences();
        }
        saveRecords();
    }

    public synchronized void deleteMoodRecord(String id) {
        if (id == null) return;
        for (int i = 0; i < moodHistory.size(); i++) {
            if (id.equals(moodHistory.get(i).getId())) {
                moodHistory.remove(i);
                saveRecords();
                return;
            }
        }
    }

    public synchronized void clearMoodHistory() {
        moodHistory.clear();
        saveRecords();
    }

    public synchronized List<MoodRecord> getMoodHistory() {
        return new ArrayList<>(moodHistory);
    }

    private void saveRecords() {
        prefs.edit().putString(KEY_RECORDS, gson.toJson(moodHistory)).apply();
    }

    // --- Custom Playlists ---

    public synchronized List<UserPlaylist> getCustomPlaylists() {
        return new ArrayList<>(customPlaylists);
    }

    public synchronized UserPlaylist getCustomPlaylistById(String id) {
        if (id == null) return null;
        for (UserPlaylist pl : customPlaylists) {
            if (id.equals(pl.getId())) return pl;
        }
        return null;
    }

    public synchronized UserPlaylist createCustomPlaylist(String name, List<Integer> songIds) {
        UserPlaylist pl = new UserPlaylist(
                UUID.randomUUID().toString(),
                name.trim(),
                System.currentTimeMillis(),
                songIds
        );
        customPlaylists.add(0, pl);
        savePlaylists();
        return pl;
    }

    public synchronized void updateCustomPlaylistSongs(String id, List<Integer> songIds) {
        UserPlaylist pl = getCustomPlaylistById(id);
        if (pl != null) {
            pl.setSongIds(songIds);
            savePlaylists();
        }
    }

    public synchronized void deleteCustomPlaylist(String id) {
        for (int i = 0; i < customPlaylists.size(); i++) {
            if (id.equals(customPlaylists.get(i).getId())) {
                customPlaylists.remove(i);
                savePlaylists();
                return;
            }
        }
    }

    private void savePlaylists() {
        prefs.edit().putString(KEY_PLAYLISTS, gson.toJson(customPlaylists)).apply();
    }

    // --- Analytics Computation ---

    public synchronized MoodAnalyticsSummary getAnalyticsSummary(String range) {
        long now = System.currentTimeMillis();
        long cutoffMs;
        int buckets;
        String label;

        if (RANGE_MONTH.equals(range)) {
            cutoffMs = now - 28L * 86400_000L;
            buckets = 4;
            label = "4W";
        } else if (RANGE_SIX_MONTHS.equals(range)) {
            cutoffMs = now - 180L * 86400_000L;
            buckets = 6;
            label = "6M";
        } else {
            cutoffMs = now - 7L * 86400_000L;
            buckets = 7;
            label = "7D";
        }

        List<MoodRecord> inRange = new ArrayList<>();
        for (MoodRecord r : moodHistory) {
            if (r.getTimestamp() >= cutoffMs) {
                inRange.add(r);
            }
        }

        Map<EmotionType, Integer> counts = new EnumMap<>(EmotionType.class);
        for (EmotionType t : EmotionType.values()) {
            counts.put(t, 0);
        }

        float confSum = 0f;
        float valSum = 0f;
        Set<String> activeDays = new HashSet<>();
        SimpleDateFormat dayFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        for (MoodRecord r : inRange) {
            EmotionType e = r.getEmotion();
            counts.put(e, counts.get(e) + 1);
            confSum += r.getConfidence();
            valSum += valenceScore(e);
            activeDays.add(dayFmt.format(new Date(r.getTimestamp())));
        }

        EmotionType dominant = EmotionType.NATURAL;
        int maxCount = -1;
        for (EmotionType t : EmotionType.values()) {
            int c = counts.get(t);
            if (c > maxCount) {
                maxCount = c;
                dominant = t;
            }
        }
        if (inRange.isEmpty()) {
            dominant = EmotionType.NATURAL;
        }

        float avgConf = inRange.isEmpty() ? 0f : confSum / inRange.size();
        float avgVal = inRange.isEmpty() ? 0.5f : valSum / inRange.size();

        List<Float> points = new ArrayList<>();
        List<String> axisLabels = new ArrayList<>();
        long span = now - cutoffMs;
        long bucketMs = Math.max(1L, span / buckets);

        SimpleDateFormat dFmt = new SimpleDateFormat("EEE", Locale.US);
        SimpleDateFormat mFmt = new SimpleDateFormat("MMM", Locale.US);

        for (int b = 0; b < buckets; b++) {
            long start = cutoffMs + b * bucketMs;
            long end = (b == buckets - 1) ? now + 1 : start + bucketMs;
            float sum = 0f;
            int n = 0;
            for (MoodRecord r : inRange) {
                if (r.getTimestamp() >= start && r.getTimestamp() < end) {
                    sum += valenceScore(r.getEmotion());
                    n++;
                }
            }
            points.add(n == 0 ? 0.5f : (sum / n));
            if (RANGE_MONTH.equals(range)) {
                axisLabels.add("W" + (b + 1));
            } else if (RANGE_SIX_MONTHS.equals(range)) {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis((start + end) / 2);
                axisLabels.add(mFmt.format(cal.getTime()));
            } else {
                axisLabels.add(dFmt.format(new Date(end - 1)));
            }
        }

        int deltaPercent = 0;
        if (points.size() >= 2) {
            float first = points.get(0);
            float last = points.get(points.size() - 1);
            deltaPercent = Math.round((last - first) * 100f);
        }

        return new MoodAnalyticsSummary(
                label,
                inRange.size(),
                dominant,
                avgConf,
                avgVal,
                deltaPercent,
                activeDays.size(),
                points,
                axisLabels,
                counts
        );
    }

    private float valenceScore(EmotionType e) {
        if (e == null) return 0.55f;
        switch (e) {
            case HAPPY:
                return 0.92f;
            case NATURAL:
                return 0.68f;
            case SAD:
                return 0.28f;
            case ANGRY:
                return 0.22f;
            default:
                return 0.5f;
        }
    }
}
