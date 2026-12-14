package com.example.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.model.EmotionType;

import java.util.HashSet;
import java.util.Set;

public class SettingsManager {
    private static final String PREF_NAME = "moodtunes_settings";
    private static final String KEY_HIDDEN_MOODS = "key_hidden_moods";

    private final SharedPreferences prefs;

    public SettingsManager(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public boolean isMoodEnabled(EmotionType type) {
        Set<String> hidden = prefs.getStringSet(KEY_HIDDEN_MOODS, new HashSet<>());
        return !hidden.contains(type.name());
    }

    public void setMoodEnabled(EmotionType type, boolean enabled) {
        Set<String> hidden = new HashSet<>(prefs.getStringSet(KEY_HIDDEN_MOODS, new HashSet<>()));
        if (enabled) {
            hidden.remove(type.name());
        } else {
            hidden.add(type.name());
        }
        prefs.edit().putStringSet(KEY_HIDDEN_MOODS, hidden).apply();
    }
}
