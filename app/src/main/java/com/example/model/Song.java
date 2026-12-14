package com.example.model;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.Locale;

/**
 * Room entity representing a local audio track imported by the user via SAF.
 */
@Entity(
        tableName = "songs",
        indices = {
                @Index(value = {"contentUri"}, unique = true),
                @Index(value = {"mood"})
        }
)
public class Song {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String title;
    public String artist;
    public String mood;
    public String contentUri;
    public long durationMs;
    public boolean isFavorite;

    public Song() {
    }

    @Ignore
    public Song(String title, String artist, String mood, String contentUri, long durationMs) {
        this(title, artist, mood, contentUri, durationMs, false);
    }

    @Ignore
    public Song(String title, String artist, String mood, String contentUri, long durationMs, boolean isFavorite) {
        this.title = title;
        this.artist = artist;
        this.mood = MoodCategory.normalizeMood(mood);
        this.contentUri = contentUri;
        this.durationMs = Math.max(0L, durationMs);
        this.isFavorite = isFavorite;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title != null && !title.trim().isEmpty() ? title : "Unknown Track";
    }

    public String getArtist() {
        return artist != null && !artist.trim().isEmpty() ? artist : "Local Artist";
    }

    public String getMood() {
        return MoodCategory.normalizeMood(mood);
    }

    public void setMood(String mood) {
        this.mood = MoodCategory.normalizeMood(mood);
    }

    public String getContentUri() {
        return contentUri;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public void setFavorite(boolean favorite) {
        this.isFavorite = favorite;
    }

    public String getFormattedDuration() {
        long totalSeconds = Math.max(0L, durationMs) / 1000L;
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        return String.format(Locale.US, "%d:%02d", minutes, seconds);
    }
}
