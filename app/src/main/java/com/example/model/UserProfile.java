package com.example.model;

public class UserProfile {
    private String name;
    private String soundId;
    private int avatarResId;
    private String avatarName;
    private boolean autoPlayOnDetection;
    private boolean hapticFeedbackEnabled;
    private int totalScansCount;

    public UserProfile() {
        this.name = "Listener";
        this.soundId = "MT-1024";
        this.avatarName = "avatar_1";
        this.autoPlayOnDetection = true;
        this.hapticFeedbackEnabled = true;
        this.totalScansCount = 0;
    }

    public UserProfile(String name, String soundId, int avatarResId, String avatarName,
                       boolean autoPlayOnDetection, boolean hapticFeedbackEnabled, int totalScansCount) {
        this.name = name;
        this.soundId = soundId;
        this.avatarResId = avatarResId;
        this.avatarName = avatarName;
        this.autoPlayOnDetection = autoPlayOnDetection;
        this.hapticFeedbackEnabled = hapticFeedbackEnabled;
        this.totalScansCount = totalScansCount;
    }

    public String getName() { return name != null && !name.trim().isEmpty() ? name : "Listener"; }
    public void setName(String name) { this.name = name; }

    public String getSoundId() { return soundId != null ? soundId : "MT-1024"; }
    public void setSoundId(String soundId) { this.soundId = soundId; }

    public int getAvatarResId() { return avatarResId; }
    public void setAvatarResId(int avatarResId) { this.avatarResId = avatarResId; }

    public String getAvatarName() { return avatarName != null ? avatarName : "avatar_1"; }
    public void setAvatarName(String avatarName) { this.avatarName = avatarName; }

    public boolean isAutoPlayOnDetection() { return autoPlayOnDetection; }
    public void setAutoPlayOnDetection(boolean autoPlayOnDetection) { this.autoPlayOnDetection = autoPlayOnDetection; }

    public boolean isHapticFeedbackEnabled() { return hapticFeedbackEnabled; }
    public void setHapticFeedbackEnabled(boolean hapticFeedbackEnabled) { this.hapticFeedbackEnabled = hapticFeedbackEnabled; }

    public int getTotalScansCount() { return totalScansCount; }
    public void setTotalScansCount(int totalScansCount) { this.totalScansCount = totalScansCount; }
}
