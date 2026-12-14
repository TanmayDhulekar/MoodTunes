package com.example.music;

import android.content.Context;
import android.media.audiofx.Equalizer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import com.example.model.Song;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Singleton Media3 ExoPlayer engine managing local song queues, shuffle/repeat modes,
 * Equalizer audio bands, 500ms progress polling, and UI playback callbacks.
 */
public class MusicPlayer {

    public interface PlaybackCallback {
        void onTrackChanged(Song song);
        void onPlaybackStateChanged(boolean isPlaying);
        void onProgressUpdate(long currentMs, long totalMs);
        default void onQueueChanged(List<Song> queue, int currentIndex) {}
    }

    public static final int REPEAT_OFF = 0;
    public static final int REPEAT_ONE = 1;
    public static final int REPEAT_ALL = 2;

    private static volatile MusicPlayer instance;

    private final ExoPlayer exoPlayer;
    private final Handler progressHandler = new Handler(Looper.getMainLooper());
    private final List<PlaybackCallback> callbacks = new CopyOnWriteArrayList<>();

    private Song currentSong = null;
    private final List<Song> originalQueue = new ArrayList<>();
    private final List<Song> songQueue = new ArrayList<>();
    private int currentQueueIndex = -1;
    private boolean shuffleEnabled = false;
    private int repeatMode = REPEAT_OFF;

    private Equalizer equalizer;
    private int bassLevel = 50;
    private int midLevel = 50;
    private int trebleLevel = 50;

    private final Runnable progressRunnable = new Runnable() {
        @Override
        public void run() {
            if (currentSong != null) {
                long pos = Math.max(0L, exoPlayer.getCurrentPosition());
                long dur = Math.max(0L, exoPlayer.getDuration());
                if (dur <= 0 && currentSong.getDurationMs() > 0) {
                    dur = currentSong.getDurationMs();
                }
                notifyProgress(pos, dur);
            }
            progressHandler.postDelayed(this, 500);
        }
    };

    private final Player.Listener internalListener = new Player.Listener() {
        @Override
        public void onPlaybackStateChanged(int playbackState) {
            if (playbackState == Player.STATE_READY) {
                ensureEqualizer();
                notifyState(exoPlayer.isPlaying());
            } else if (playbackState == Player.STATE_ENDED) {
                if (repeatMode == REPEAT_ONE && currentSong != null) {
                    playSong(currentSong);
                } else {
                    playNext();
                }
            }
        }

        @Override
        public void onIsPlayingChanged(boolean isPlaying) {
            notifyState(isPlaying);
        }
    };

    private MusicPlayer(Context context) {
        exoPlayer = new ExoPlayer.Builder(context.getApplicationContext()).build();
        exoPlayer.addListener(internalListener);
        progressHandler.postDelayed(progressRunnable, 500);
    }

    public static synchronized MusicPlayer getInstance(Context context) {
        if (instance == null) {
            instance = new MusicPlayer(context);
        }
        return instance;
    }

    public void addCallback(PlaybackCallback callback) {
        if (callback != null && !callbacks.contains(callback)) {
            callbacks.add(callback);
        }
    }

    public void removeCallback(PlaybackCallback callback) {
        callbacks.remove(callback);
    }

    public void addListener(Player.Listener listener) {
        if (listener != null) {
            exoPlayer.addListener(listener);
        }
    }

    public void removeListener(Player.Listener listener) {
        if (listener != null) {
            exoPlayer.removeListener(listener);
        }
    }

    public Song getCurrentSong() {
        return currentSong;
    }

    public void setQueue(List<Song> songs, Song selectedSong) {
        originalQueue.clear();
        songQueue.clear();

        if (songs == null || songs.isEmpty()) {
            currentQueueIndex = -1;
            notifyQueueChanged();
            return;
        }

        originalQueue.addAll(songs);
        songQueue.addAll(songs);
        if (shuffleEnabled) {
            Song anchor = selectedSong != null ? selectedSong : songQueue.get(0);
            List<Song> remaining = new ArrayList<>();
            for (Song s : originalQueue) {
                if (anchor.getContentUri() == null || !anchor.getContentUri().equals(s.getContentUri())) {
                    remaining.add(s);
                }
            }
            Collections.shuffle(remaining);
            songQueue.clear();
            songQueue.add(anchor);
            songQueue.addAll(remaining);
            currentQueueIndex = 0;
        } else {
            currentQueueIndex = findSongIndex(selectedSong);
        }
        notifyQueueChanged();
    }

    public void playPlaylist(List<Song> songs, int startIndex) {
        if (songs == null || songs.isEmpty()) return;
        int safeIndex = Math.max(0, Math.min(startIndex, songs.size() - 1));
        Song target = songs.get(safeIndex);
        setQueue(songs, target);
        playSong(target);
    }

    public void playOrToggle(Song song, List<Song> contextQueue) {
        if (song == null || song.getContentUri() == null) return;
        if (currentSong != null && song.getContentUri().equals(currentSong.getContentUri())) {
            togglePlayPause();
            return;
        }
        if (contextQueue != null && !contextQueue.isEmpty()) {
            setQueue(contextQueue, song);
        } else if (findSongIndex(song) < 0) {
            setQueue(Collections.singletonList(song), song);
        }
        playSong(song);
    }

    public void skipToQueueIndex(int index) {
        if (index >= 0 && index < songQueue.size()) {
            currentQueueIndex = index;
            playSong(songQueue.get(index));
        }
    }

    private int findSongIndex(Song song) {
        if (song == null || song.getContentUri() == null) return -1;
        for (int i = 0; i < songQueue.size(); i++) {
            Song queuedSong = songQueue.get(i);
            if (song.getContentUri().equals(queuedSong.getContentUri())) {
                return i;
            }
        }
        return -1;
    }

    public void playSong(@NonNull Song song) {
        if (song.getContentUri() == null) return;
        int idx = findSongIndex(song);
        if (idx < 0) {
            originalQueue.clear();
            originalQueue.add(song);
            songQueue.clear();
            songQueue.add(song);
            currentQueueIndex = 0;
        } else {
            currentQueueIndex = idx;
        }

        currentSong = song;
        MediaItem mediaItem = MediaItem.fromUri(Uri.parse(song.getContentUri()));
        exoPlayer.setMediaItem(mediaItem);
        exoPlayer.prepare();
        exoPlayer.play();
        notifyTrackChanged(song);
        notifyQueueChanged();
        notifyState(true);
    }

    public void togglePlayPause() {
        if (currentSong == null) {
            if (!songQueue.isEmpty()) {
                playSong(songQueue.get(0));
            }
            return;
        }
        if (exoPlayer.isPlaying()) {
            pause();
        } else {
            resume();
        }
    }

    public void resume() {
        exoPlayer.play();
        notifyState(true);
    }

    public void pause() {
        exoPlayer.pause();
        notifyState(false);
    }

    public void playNext() {
        if (songQueue.isEmpty() || currentQueueIndex < 0) return;

        if (currentQueueIndex >= songQueue.size() - 1) {
            if (repeatMode != REPEAT_ALL) {
                return;
            }
            if (shuffleEnabled) {
                Song lastPlayed = songQueue.get(currentQueueIndex);
                List<Song> nextCycle = new ArrayList<>();
                for (Song song : originalQueue) {
                    if (lastPlayed.getContentUri() == null || !lastPlayed.getContentUri().equals(song.getContentUri())) {
                        nextCycle.add(song);
                    }
                }
                Collections.shuffle(nextCycle);
                songQueue.clear();
                songQueue.add(lastPlayed);
                songQueue.addAll(nextCycle);
                currentQueueIndex = songQueue.size() > 1 ? 1 : 0;
            } else {
                currentQueueIndex = 0;
            }
        } else {
            currentQueueIndex++;
        }

        playSong(songQueue.get(currentQueueIndex));
    }

    public void playPrevious() {
        if (songQueue.isEmpty() || currentQueueIndex < 0) return;

        if (exoPlayer.getCurrentPosition() > 3500) {
            seekTo(0);
            return;
        }

        if (currentQueueIndex <= 0) {
            if (repeatMode == REPEAT_ALL) {
                currentQueueIndex = songQueue.size() - 1;
            } else {
                seekTo(0);
                return;
            }
        } else {
            currentQueueIndex--;
        }

        playSong(songQueue.get(currentQueueIndex));
    }

    public boolean isShuffleEnabled() {
        return shuffleEnabled;
    }

    public void toggleShuffle() {
        setShuffleEnabled(!shuffleEnabled);
    }

    public int getRepeatMode() {
        return repeatMode;
    }

    public void cycleRepeatMode() {
        repeatMode = (repeatMode + 1) % 3;
    }

    public void setShuffleEnabled(boolean enabled) {
        if (shuffleEnabled == enabled) return;
        shuffleEnabled = enabled;
        Song current = currentSong;

        if (enabled) {
            int currentIndex = findSongIndex(current);
            List<Song> playedSongs = new ArrayList<>();
            List<Song> remainingSongs = new ArrayList<>();

            if (currentIndex >= 0) {
                playedSongs.addAll(songQueue.subList(0, currentIndex + 1));
                remainingSongs.addAll(songQueue.subList(currentIndex + 1, songQueue.size()));
            } else {
                remainingSongs.addAll(songQueue);
            }
            Collections.shuffle(remainingSongs);
            songQueue.clear();
            songQueue.addAll(playedSongs);
            songQueue.addAll(remainingSongs);
        } else {
            songQueue.clear();
            songQueue.addAll(originalQueue);
        }

        currentQueueIndex = findSongIndex(current);
        notifyQueueChanged();
    }

    public List<Song> getQueue() {
        return new ArrayList<>(songQueue);
    }

    public int getCurrentQueueIndex() {
        return currentQueueIndex;
    }

    public void removeFromQueueIfPresent(Song removed) {
        if (removed == null || removed.getContentUri() == null) return;
        String targetUri = removed.getContentUri();
        for (int i = originalQueue.size() - 1; i >= 0; i--) {
            if (targetUri.equals(originalQueue.get(i).getContentUri())) {
                originalQueue.remove(i);
            }
        }
        for (int i = songQueue.size() - 1; i >= 0; i--) {
            if (targetUri.equals(songQueue.get(i).getContentUri())) {
                songQueue.remove(i);
            }
        }
        if (currentSong != null && targetUri.equals(currentSong.getContentUri())) {
            if (!songQueue.isEmpty()) {
                int nextIdx = Math.min(Math.max(0, currentQueueIndex), songQueue.size() - 1);
                playSong(songQueue.get(nextIdx));
            } else {
                stop();
            }
        } else {
            currentQueueIndex = findSongIndex(currentSong);
            notifyQueueChanged();
        }
    }

    public void stop() {
        exoPlayer.stop();
        currentSong = null;
        currentQueueIndex = -1;
        notifyTrackChanged(null);
        notifyState(false);
        notifyQueueChanged();
    }

    public boolean isPlaying() {
        return exoPlayer.isPlaying();
    }

    public long getCurrentPosition() {
        return Math.max(0L, exoPlayer.getCurrentPosition());
    }

    public long getDuration() {
        long d = exoPlayer.getDuration();
        if (d > 0) return d;
        return currentSong != null ? currentSong.getDurationMs() : 0L;
    }

    public void seekTo(long positionMs) {
        exoPlayer.seekTo(Math.max(0L, positionMs));
        notifyProgress(Math.max(0L, positionMs), getDuration());
    }

    // --- Equalizer Controls for SoundSettingsDialog ---

    private void ensureEqualizer() {
        if (equalizer != null) return;
        int sessionId = exoPlayer.getAudioSessionId();
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return;
        try {
            equalizer = new Equalizer(0, sessionId);
            equalizer.setEnabled(true);
            applyBand(0, bassLevel);
            applyBand(1, midLevel);
            applyBand(2, trebleLevel);
        } catch (Exception ignored) {
            equalizer = null;
        }
    }

    public void setBassLevel(int progress0To100) {
        this.bassLevel = progress0To100;
        applyBand(0, progress0To100);
    }

    public void setMidLevel(int progress0To100) {
        this.midLevel = progress0To100;
        applyBand(1, progress0To100);
    }

    public void setTrebleLevel(int progress0To100) {
        this.trebleLevel = progress0To100;
        applyBand(2, progress0To100);
    }

    public int getBassLevel() { return bassLevel; }
    public int getMidLevel() { return midLevel; }
    public int getTrebleLevel() { return trebleLevel; }

    private void applyBand(int logicalBand, int progress) {
        if (equalizer == null) {
            ensureEqualizer();
        }
        if (equalizer == null) return;
        try {
            short numBands = equalizer.getNumberOfBands();
            if (numBands <= 0) return;
            short[] range = equalizer.getBandLevelRange();
            short minLevel = range[0];
            short maxLevel = range[1];
            short targetLevel = (short) (minLevel + (progress / 100f) * (maxLevel - minLevel));
            short bandIdx;
            if (logicalBand == 0) {
                bandIdx = 0;
            } else if (logicalBand == 1) {
                bandIdx = (short) (numBands / 2);
            } else {
                bandIdx = (short) Math.max(0, numBands - 1);
            }
            equalizer.setBandLevel(bandIdx, targetLevel);
        } catch (Exception ignored) {
        }
    }

    private void notifyTrackChanged(Song song) {
        for (PlaybackCallback cb : callbacks) {
            cb.onTrackChanged(song);
        }
    }

    private void notifyState(boolean isPlaying) {
        for (PlaybackCallback cb : callbacks) {
            cb.onPlaybackStateChanged(isPlaying);
        }
    }

    private void notifyProgress(long currentMs, long totalMs) {
        for (PlaybackCallback cb : callbacks) {
            cb.onProgressUpdate(currentMs, totalMs);
        }
    }

    private void notifyQueueChanged() {
        List<Song> copy = new ArrayList<>(songQueue);
        for (PlaybackCallback cb : callbacks) {
            cb.onQueueChanged(copy, currentQueueIndex);
        }
    }

    public void release() {
        progressHandler.removeCallbacks(progressRunnable);
        if (equalizer != null) {
            try {
                equalizer.release();
            } catch (Exception ignored) {
            }
            equalizer = null;
        }
        exoPlayer.release();
    }
}
