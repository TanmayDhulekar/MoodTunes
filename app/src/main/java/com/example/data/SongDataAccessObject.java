package com.example.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.model.Song;

import java.util.List;

@Dao
public interface SongDataAccessObject {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    List<Long> insertSongs(List<Song> songs);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insertSong(Song song);

    @Update
    void updateSong(Song song);

    @Delete
    void deleteSong(Song song);

    @Query("SELECT * FROM songs ORDER BY title COLLATE NOCASE ASC")
    List<Song> getAllSongs();

    @Query("SELECT * FROM songs WHERE isFavorite = 1 ORDER BY title COLLATE NOCASE ASC")
    List<Song> getFavoriteSongs();

    @Query("SELECT * FROM songs WHERE LOWER(mood) = LOWER(:mood) ORDER BY title COLLATE NOCASE ASC")
    List<Song> getSongsByMood(String mood);

    @Query("SELECT * FROM songs WHERE LOWER(mood) IN (:moods) ORDER BY title COLLATE NOCASE ASC")
    List<Song> getSongsByMoods(List<String> moods);

    @Query("SELECT * FROM songs WHERE id = :id LIMIT 1")
    Song getSongById(int id);

    @Query("SELECT COUNT(*) FROM songs")
    int getSongCount();

    @Query("SELECT COUNT(*) FROM songs WHERE isFavorite = 1")
    int getFavoriteCount();

    @Query("SELECT COUNT(*) FROM songs WHERE LOWER(mood) IN (:moods)")
    int getCountByMoods(List<String> moods);
}
