package com.example.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import com.example.R;
import com.example.model.MoodCategory;
import com.example.model.Song;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Asynchronous LRU-cached embedded album artwork loader for local audio URIs.
 */
public final class AlbumArtCache {

    private static final LruCache<String, Bitmap> cache = new LruCache<>(48);
    private static final Set<String> noArtKeys = new HashSet<>();
    private static final ExecutorService executor = Executors.newFixedThreadPool(2);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private AlbumArtCache() {}

    public static int getFallbackArtworkRes(String mood) {
        String bucket = MoodCategory.toPrimaryBucket(mood);
        switch (bucket) {
            case MoodCategory.HAPPY:
                return R.drawable.img_poster_energetic;
            case MoodCategory.SAD:
                return R.drawable.img_poster_sad;
            case MoodCategory.ANGRY:
                return R.drawable.img_cover_enemy;
            case MoodCategory.NATURAL:
            default:
                return R.drawable.img_poster_nature;
        }
    }

    public static void loadInto(Context context, Song song, ImageView imageView) {
        if (imageView == null || context == null) return;
        if (song == null || song.getContentUri() == null) {
            imageView.setImageResource(R.drawable.img_poster_nature);
            return;
        }

        String uriStr = song.getContentUri();
        imageView.setTag(uriStr);

        Bitmap cached = cache.get(uriStr);
        if (cached != null) {
            imageView.setImageBitmap(cached);
            return;
        }

        int fallbackRes = getFallbackArtworkRes(song.getMood());
        imageView.setImageResource(fallbackRes);

        synchronized (noArtKeys) {
            if (noArtKeys.contains(uriStr)) {
                return;
            }
        }

        Context appContext = context.getApplicationContext();
        executor.execute(() -> {
            Bitmap extracted = extractEmbeddedBitmap(appContext, uriStr);
            if (extracted != null) {
                cache.put(uriStr, extracted);
                mainHandler.post(() -> {
                    Object tag = imageView.getTag();
                    if (uriStr.equals(tag)) {
                        imageView.setImageBitmap(extracted);
                    }
                });
            } else {
                synchronized (noArtKeys) {
                    noArtKeys.add(uriStr);
                }
            }
        });
    }

    public static Bitmap extractEmbeddedBitmap(Context context, String uriStr) {
        if (context == null || uriStr == null || uriStr.isEmpty()) return null;
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, Uri.parse(uriStr));
            byte[] art = retriever.getEmbeddedPicture();
            if (art != null && art.length > 0) {
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(art, 0, art.length, opts);
                int sampleSize = 1;
                while (opts.outWidth / sampleSize > 512 || opts.outHeight / sampleSize > 512) {
                    sampleSize *= 2;
                }
                BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
                decodeOpts.inSampleSize = sampleSize;
                return BitmapFactory.decodeByteArray(art, 0, art.length, decodeOpts);
            }
        } catch (Exception ignored) {
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {
            }
        }
        return null;
    }
}
