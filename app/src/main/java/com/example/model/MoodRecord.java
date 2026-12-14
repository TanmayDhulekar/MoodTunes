package com.example.model;

/**
 * Timestamped mood event logged from live FER+ face scan, quick check-in, or local song playback.
 */
public class MoodRecord {
    private String id;
    private EmotionType emotion;
    private float confidence;
    private long timestamp;
    private String source; // "Face Scan", "Quick Check-in", "Playback"
    private String songTitle;
    private String songArtist;
    private int songId;

    public MoodRecord() {
    }

    public MoodRecord(String id, EmotionType emotion, float confidence, long timestamp, String source,
                      String songTitle, String songArtist, int songId) {
        this.id = id;
        this.emotion = emotion != null ? emotion : EmotionType.NATURAL;
        this.confidence = confidence;
        this.timestamp = timestamp;
        this.source = source != null ? source : "Face Scan";
        this.songTitle = songTitle;
        this.songArtist = songArtist;
        this.songId = songId;
    }

    public String getId() { return id; }
    public EmotionType getEmotion() { return emotion != null ? emotion : EmotionType.NATURAL; }
    public float getConfidence() { return confidence; }
    public long getTimestamp() { return timestamp; }
    public String getSource() { return source != null ? source : "Face Scan"; }
    public String getSongTitle() { return songTitle; }
    public String getSongArtist() { return songArtist; }
    public int getSongId() { return songId; }
}
