package com.example.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.model.MoodCategory;
import com.example.model.Song;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Asynchronous repository over Room SongDataAccessObject for device-local audio tracks.
 */
public class SongRepository {

    public interface DataCallback<T> {
        void onDataLoaded(T data);
    }

    private final SongDataAccessObject songDao;
    private final ExecutorService executorService;
    private final Handler mainHandler;

    public SongRepository(Context context) {
        this.songDao = AppDatabase.getInstance(context).songDao();
        this.executorService = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void addSong(Song song, Runnable onComplete) {
        executorService.execute(() -> {
            songDao.insertSong(song);
            if (onComplete != null) {
                mainHandler.post(onComplete);
            }
        });
    }

    public void addSongs(List<Song> songs, DataCallback<Integer> callback) {
        executorService.execute(() -> {
            List<Long> ids = songDao.insertSongs(songs);
            int inserted = 0;
            if (ids != null) {
                for (Long id : ids) {
                    if (id != null && id > 0) inserted++;
                }
            }
            int finalInserted = inserted;
            if (callback != null) {
                mainHandler.post(() -> callback.onDataLoaded(finalInserted));
            }
        });
    }

    public void updateSong(Song song, Runnable onComplete) {
        executorService.execute(() -> {
            songDao.updateSong(song);
            if (onComplete != null) {
                mainHandler.post(onComplete);
            }
        });
    }

    public void toggleFavorite(Song song, DataCallback<Boolean> callback) {
        if (song == null) return;
        boolean next = !song.isFavorite();
        song.setFavorite(next);
        executorService.execute(() -> {
            songDao.updateSong(song);
            if (callback != null) {
                mainHandler.post(() -> callback.onDataLoaded(next));
            }
        });
    }

    public void deleteSong(Song song, Runnable onComplete) {
        executorService.execute(() -> {
            songDao.deleteSong(song);
            if (onComplete != null) {
                mainHandler.post(onComplete);
            }
        });
    }

    public void getAllSongs(DataCallback<List<Song>> callback) {
        executorService.execute(() -> {
            List<Song> songs = songDao.getAllSongs();
            mainHandler.post(() -> callback.onDataLoaded(songs != null ? songs : new ArrayList<>()));
        });
    }

    public void getFavoriteSongs(DataCallback<List<Song>> callback) {
        executorService.execute(() -> {
            List<Song> songs = songDao.getFavoriteSongs();
            mainHandler.post(() -> callback.onDataLoaded(songs != null ? songs : new ArrayList<>()));
        });
    }

    public void getSongsByMood(String mood, DataCallback<List<Song>> callback) {
        executorService.execute(() -> {
            String normalized = MoodCategory.normalizeMood(mood);
            List<Song> songs;
            if (MoodCategory.ALL.equalsIgnoreCase(normalized)) {
                songs = songDao.getAllSongs();
            } else if (MoodCategory.NATURAL.equalsIgnoreCase(normalized)) {
                songs = songDao.getSongsByMoods(Arrays.asList("natural", "neutral"));
            } else {
                songs = songDao.getSongsByMood(normalized);
            }
            mainHandler.post(() -> callback.onDataLoaded(songs != null ? songs : new ArrayList<>()));
        });
    }

    public void getSongsByPrimaryBucket(String mood, DataCallback<List<Song>> callback) {
        executorService.execute(() -> {
            String bucket = MoodCategory.toPrimaryBucket(mood);
            List<String> matchingMoods;
            switch (bucket) {
                case MoodCategory.HAPPY:
                    matchingMoods = Arrays.asList("happy", "surprised");
                    break;
                case MoodCategory.SAD:
                    matchingMoods = Arrays.asList("sad", "fear");
                    break;
                case MoodCategory.ANGRY:
                    matchingMoods = Arrays.asList("angry", "anger", "disgust", "contempt");
                    break;
                case MoodCategory.NATURAL:
                default:
                    matchingMoods = Arrays.asList("natural", "neutral");
                    break;
            }
            List<Song> songs = songDao.getSongsByMoods(matchingMoods);
            mainHandler.post(() -> callback.onDataLoaded(songs != null ? songs : new ArrayList<>()));
        });
    }

    public void searchSongs(String query, DataCallback<List<Song>> callback) {
        executorService.execute(() -> {
            List<Song> all = songDao.getAllSongs();
            List<Song> filtered = new ArrayList<>();
            String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            if (all != null) {
                for (Song s : all) {
                    if (q.isEmpty()
                            || s.getTitle().toLowerCase(Locale.ROOT).contains(q)
                            || s.getArtist().toLowerCase(Locale.ROOT).contains(q)
                            || s.getMood().toLowerCase(Locale.ROOT).contains(q)) {
                        filtered.add(s);
                    }
                }
            }
            mainHandler.post(() -> callback.onDataLoaded(filtered));
        });
    }

    public void getSongById(int id, DataCallback<Song> callback) {
        executorService.execute(() -> {
            Song song = songDao.getSongById(id);
            mainHandler.post(() -> callback.onDataLoaded(song));
        });
    }

    public void getStats(DataCallback<int[]> callback) {
        executorService.execute(() -> {
            int total = songDao.getSongCount();
            int favs = songDao.getFavoriteCount();
            int happy = songDao.getCountByMoods(Arrays.asList("happy", "surprised"));
            int natural = songDao.getCountByMoods(Arrays.asList("natural", "neutral"));
            int sad = songDao.getCountByMoods(Arrays.asList("sad", "fear"));
            int angry = songDao.getCountByMoods(Arrays.asList("angry", "anger", "disgust", "contempt"));
            mainHandler.post(() -> callback.onDataLoaded(new int[]{total, favs, happy, natural, sad, angry}));
        });
    }
}
