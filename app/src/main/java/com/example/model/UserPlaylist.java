package com.example.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom user playlist storing references to Room Song IDs.
 */
public class UserPlaylist {
    private String id;
    private String name;
    private long createdAt;
    private List<Integer> songIds;

    public UserPlaylist() {
        this.songIds = new ArrayList<>();
    }

    public UserPlaylist(String id, String name, long createdAt, List<Integer> songIds) {
        this.id = id;
        this.name = name;
        this.createdAt = createdAt;
        this.songIds = songIds != null ? new ArrayList<>(songIds) : new ArrayList<>();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public long getCreatedAt() { return createdAt; }
    public List<Integer> getSongIds() {
        if (songIds == null) songIds = new ArrayList<>();
        return songIds;
    }
    public void setSongIds(List<Integer> songIds) {
        this.songIds = songIds != null ? new ArrayList<>(songIds) : new ArrayList<>();
    }
}
