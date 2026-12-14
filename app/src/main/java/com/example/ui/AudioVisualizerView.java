package com.example.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.example.model.EmotionType;
import com.example.model.Song;

/**
 * Animated frequency bar visualizer styled with cyber-neon gradients and glowing peak caps.
 */
public class AudioVisualizerView extends View {

    private int bpm = 115;
    private float energy = 0.72f;
    private EmotionType emotion = EmotionType.HAPPY;
    private boolean isPlaying = false;

    private static final int BAR_COUNT = 32;
    private final RectF barRect = new RectF();
    private final RectF glowRect = new RectF();
    private final RectF capRect = new RectF();

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint capPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int topGlowColor = 0xFF00F5D4;
    private int midColor = 0xFFFFD60A;
    private int baseColor = 0xFFFFA000;

    private long startTimestamp = 0;

    public AudioVisualizerView(Context context) {
        super(context);
        init();
    }

    public AudioVisualizerView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public AudioVisualizerView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        startTimestamp = SystemClock.uptimeMillis();
        updateThemeColors();
        capPaint.setStyle(Paint.Style.FILL);
        capPaint.setColor(Color.WHITE);
        glowPaint.setStyle(Paint.Style.FILL);
        barPaint.setStyle(Paint.Style.FILL);
    }

    private void updateThemeColors() {
        if (emotion == EmotionType.ANGRY) {
            topGlowColor = 0xFFFF9F0A;
            midColor = 0xFFFF453A;
            baseColor = 0xFFFF2A6D;
        } else if (emotion == EmotionType.SAD) {
            topGlowColor = 0xFF00F5D4;
            midColor = 0xFF0A84FF;
            baseColor = 0xFF5E5CE6;
        } else if (emotion == EmotionType.NATURAL) {
            topGlowColor = 0xFF00FF66;
            midColor = 0xFF34C759;
            baseColor = 0xFF007A3D;
        } else {
            topGlowColor = 0xFF00F5D4;
            midColor = 0xFFFFD60A;
            baseColor = 0xFFFFA000;
        }
    }

    public void setSong(@Nullable Song song) {
        if (song != null) {
            this.emotion = EmotionType.fromMoodCategory(song.getMood());
            switch (this.emotion) {
                case ANGRY:
                    this.bpm = 140;
                    this.energy = 0.90f;
                    break;
                case HAPPY:
                    this.bpm = 122;
                    this.energy = 0.80f;
                    break;
                case SAD:
                    this.bpm = 78;
                    this.energy = 0.45f;
                    break;
                case NATURAL:
                default:
                    this.bpm = 96;
                    this.energy = 0.62f;
                    break;
            }
        } else {
            this.bpm = 110;
            this.energy = 0.65f;
            this.emotion = EmotionType.NATURAL;
        }
        updateThemeColors();
        postInvalidateOnAnimation();
    }

    public void setPlaying(boolean playing) {
        if (this.isPlaying != playing) {
            this.isPlaying = playing;
            postInvalidateOnAnimation();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        long elapsed = SystemClock.uptimeMillis() - startTimestamp;
        float speed = isPlaying ? ((bpm / 60.0f) * 2.8f) : 0.8f;
        double phase = (elapsed / 1000.0) * speed;

        float density = getResources().getDisplayMetrics().density;
        float spacing = 2.0f * density;
        float totalSpacing = spacing * (BAR_COUNT - 1);
        float barWidth = Math.max(2.0f * density, (width - totalSpacing) / BAR_COUNT);
        float cornerRadius = barWidth / 2.0f;

        for (int i = 0; i < BAR_COUNT; i++) {
            float norm = (float) i / (BAR_COUNT - 1);
            float envelope = Math.max(0.25f, Math.min(1.0f, (float) Math.sin(norm * Math.PI)));

            float barHeightFraction;
            if (isPlaying) {
                double w1 = Math.sin(phase * 1.0 + (norm * 4.5));
                double w2 = Math.sin(phase * 2.2 + (norm * 8.0) + 1.2);
                double w3 = Math.sin(phase * 0.6 - (norm * 3.2));
                double raw = Math.abs(w1 * 0.45 + w2 * 0.35 + w3 * 0.20);
                float dynamic = 0.20f + (energy * 0.80f);
                barHeightFraction = (float) (0.12f + (raw * envelope * dynamic * 0.88f));
                barHeightFraction = Math.max(0.12f, Math.min(1.0f, barHeightFraction));
            } else {
                double idle = Math.sin(phase * 0.5 + (norm * 2.5));
                barHeightFraction = Math.max(0.06f, Math.min(0.16f, (float) (0.10f + 0.04f * idle)));
            }

            float barH = Math.max(3.0f * density, height * barHeightFraction);
            float x = i * (barWidth + spacing);
            float y = height - barH;

            if (isPlaying) {
                int glowAlpha = Math.max(20, Math.min(85, (int) (255 * (0.20f * energy * barHeightFraction))));
                glowPaint.setColor((topGlowColor & 0x00FFFFFF) | (glowAlpha << 24));
                glowRect.set(x - 1.5f * density, Math.max(0, y - 2.0f * density), x + barWidth + 1.5f * density, height);
                canvas.drawRoundRect(glowRect, cornerRadius + 1.5f * density, cornerRadius + 1.5f * density, glowPaint);
            }

            int topCol = isPlaying ? topGlowColor : ((topGlowColor & 0x00FFFFFF) | (0x7F << 24));
            int btmCol = isPlaying ? baseColor : ((baseColor & 0x00FFFFFF) | (0x4D << 24));
            LinearGradient gradient = new LinearGradient(
                    x, y, x, height,
                    new int[]{topCol, midColor, btmCol},
                    new float[]{0.0f, 0.5f, 1.0f},
                    Shader.TileMode.CLAMP
            );
            barPaint.setShader(gradient);
            barRect.set(x, y, x + barWidth, height);
            canvas.drawRoundRect(barRect, cornerRadius, cornerRadius, barPaint);

            if (isPlaying && barHeightFraction > 0.25f) {
                float capH = 2.0f * density;
                float capY = Math.max(0, y - 3.0f * density);
                capPaint.setAlpha(Math.max(120, Math.min(255, (int) (255 * (0.65f + 0.35f * energy)))));
                capRect.set(x, capY, x + barWidth, capY + capH);
                canvas.drawRoundRect(capRect, 1.0f * density, 1.0f * density, capPaint);
            }
        }

        if (isPlaying) {
            postInvalidateOnAnimation();
        }
    }
}
