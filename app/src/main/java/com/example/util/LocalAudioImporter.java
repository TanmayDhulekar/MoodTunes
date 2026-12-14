package com.example.util;

import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.widget.Toast;

import com.example.data.MoodRepository;
import com.example.data.SongRepository;
import com.example.model.MoodCategory;
import com.example.model.Song;
import com.example.model.UserPlaylist;
import com.example.music.MusicPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Helper for Storage-Access-Framework local audio importing (persistable URIs + ID3 metadata)
 * and song mood-tagging / Room removal menus.
 */
public final class LocalAudioImporter {

    public interface ImportCallback {
        void onImported(int insertedCount);
    }

    private static final ExecutorService IO_EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private LocalAudioImporter() {}

    public static void importUrisAsync(Context context, List<Uri> uris, String defaultMood,
                                       SongRepository songRepository, ImportCallback callback) {
        if (context == null || uris == null || uris.isEmpty() || songRepository == null) {
            if (callback != null) callback.onImported(0);
            return;
        }
        Context appContext = context.getApplicationContext();
        List<Uri> urisCopy = new ArrayList<>(uris);
        IO_EXECUTOR.execute(() -> {
            List<Song> songs = new ArrayList<>();
            for (Uri uri : urisCopy) {
                if (uri == null) continue;
                try {
                    appContext.getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                    );
                } catch (Exception ignored) {
                }
                Song song = buildSongFromUri(appContext, uri, defaultMood);
                if (song != null) {
                    songs.add(song);
                }
            }
            if (songs.isEmpty()) {
                MAIN_HANDLER.post(() -> {
                    if (callback != null) callback.onImported(0);
                });
            } else {
                songRepository.addSongs(songs, inserted -> {
                    if (callback != null) {
                        callback.onImported(inserted != null ? inserted : 0);
                    }
                });
            }
        });
    }

    public static Song buildSongFromUri(Context context, Uri uri, String defaultMood) {
        if (context == null || uri == null) return null;

        String title = null;
        String artist = null;
        long durationMs = 0L;

        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, uri);
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
            String durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (durStr != null && !durStr.trim().isEmpty()) {
                durationMs = Long.parseLong(durStr.trim());
            }
        } catch (Exception ignored) {
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {
            }
        }

        if (title == null || title.trim().isEmpty()) {
            title = stripExtension(queryDisplayName(context.getContentResolver(), uri));
        }
        if (title == null || title.trim().isEmpty()) {
            title = "Local Track";
        }
        if (artist == null || artist.trim().isEmpty()) {
            artist = "Unknown Artist";
        }

        return new Song(
                title.trim(),
                artist.trim(),
                MoodCategory.normalizeMood(defaultMood),
                uri.toString(),
                Math.max(0L, durationMs),
                false
        );
    }

    private static String queryDisplayName(ContentResolver resolver, Uri uri) {
        if (resolver == null || uri == null) return null;
        try (Cursor cursor = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    return cursor.getString(idx);
                }
            }
        } catch (Exception ignored) {
        }
        return uri.getLastPathSegment();
    }

    private static String stripExtension(String name) {
        if (name == null) return null;
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            return name.substring(0, dot);
        }
        return name;
    }

    public static void showSongOptionsDialog(Context context, Song song,
                                             SongRepository songRepository,
                                             MoodRepository moodRepository,
                                             MusicPlayer musicPlayer,
                                             Runnable onChanged) {
        if (context == null || song == null) return;
        String[] options = new String[]{
                "Change Mood Tag (" + MoodCategory.getLabelForMood(song.getMood()) + ")",
                song.isFavorite() ? "Remove from Favorites" : "Add to Favorites",
                "Remove from MoodTunes Library"
        };

        new AlertDialog.Builder(context)
                .setTitle(song.getTitle())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showRetagMoodDialog(context, song, songRepository, onChanged);
                    } else if (which == 1) {
                        songRepository.toggleFavorite(song, fav -> {
                            Toast.makeText(context,
                                    Boolean.TRUE.equals(fav) ? "Added to Favorites" : "Removed from Favorites",
                                    Toast.LENGTH_SHORT).show();
                            if (onChanged != null) onChanged.run();
                        });
                    } else if (which == 2) {
                        confirmDeleteSong(context, song, songRepository, moodRepository, musicPlayer, onChanged);
                    }
                })
                .show();
    }

    public static void showRetagMoodDialog(Context context, Song song,
                                           SongRepository songRepository, Runnable onChanged) {
        if (context == null || song == null || songRepository == null) return;
        List<String> moods = MoodCategory.getTaggingMoods();
        String[] labels = new String[moods.size()];
        int checked = 0;
        for (int i = 0; i < moods.size(); i++) {
            String m = moods.get(i);
            labels[i] = MoodCategory.getLabelForMood(m);
            if (m.equalsIgnoreCase(MoodCategory.normalizeMood(song.getMood()))) {
                checked = i;
            }
        }

        new AlertDialog.Builder(context)
                .setTitle("Assign Mood for \"" + song.getTitle() + "\"")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    String chosen = moods.get(which);
                    song.setMood(chosen);
                    songRepository.updateSong(song, () -> {
                        Toast.makeText(context, "Mood updated to " + MoodCategory.getLabelForMood(chosen), Toast.LENGTH_SHORT).show();
                        if (onChanged != null) onChanged.run();
                    });
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void confirmDeleteSong(Context context, Song song,
                                          SongRepository songRepository,
                                          MoodRepository moodRepository,
                                          MusicPlayer musicPlayer,
                                          Runnable onChanged) {
        new AlertDialog.Builder(context)
                .setTitle("Remove from Library?")
                .setMessage("\"" + song.getTitle() + "\" will be removed from MoodTunes. The audio file stays safely on your device.")
                .setPositiveButton("Remove", (d, w) -> {
                    if (musicPlayer != null) {
                        musicPlayer.removeFromQueueIfPresent(song);
                    }
                    if (moodRepository != null) {
                        for (UserPlaylist pl : moodRepository.getCustomPlaylists()) {
                            if (pl.getSongIds().contains(song.getId())) {
                                List<Integer> updated = new ArrayList<>(pl.getSongIds());
                                updated.remove(Integer.valueOf(song.getId()));
                                moodRepository.updateCustomPlaylistSongs(pl.getId(), updated);
                            }
                        }
                    }
                    songRepository.deleteSong(song, () -> {
                        Toast.makeText(context, "Removed from MoodTunes", Toast.LENGTH_SHORT).show();
                        if (onChanged != null) onChanged.run();
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
