package com.example.ui;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.annotation.Nullable;

import com.example.model.EmotionType;

/**
 * Dynamic breathing ambient glow background synchronized to the active mood.
 */
public class MoodAtmosphereView extends View {

    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int currentColor = Color.parseColor("#152F2E");
    private int targetColor = Color.parseColor("#152F2E");
    private float pulseScale = 1.0f;

    private ValueAnimator pulseAnimator;
    private ValueAnimator colorTransitionAnimator;
    private final ArgbEvaluator argbEvaluator = new ArgbEvaluator();

    public MoodAtmosphereView(Context context) {
        super(context);
        init();
    }

    public MoodAtmosphereView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public MoodAtmosphereView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        backgroundPaint.setColor(Color.parseColor("#0B0E14"));
        pulseAnimator = ValueAnimator.ofFloat(0.85f, 1.15f);
        pulseAnimator.setDuration(3500);
        pulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseAnimator.addUpdateListener(animation -> {
            pulseScale = (float) animation.getAnimatedValue();
            updateShader();
            invalidate();
        });
        pulseAnimator.start();
    }

    public void setMood(EmotionType emotion) {
        int newTarget;
        if (emotion == null) {
            newTarget = Color.parseColor("#143634");
        } else {
            switch (emotion) {
                case HAPPY:
                    newTarget = Color.parseColor("#47340D");
                    break;
                case ANGRY:
                    newTarget = Color.parseColor("#4A141A");
                    break;
                case SAD:
                    newTarget = Color.parseColor("#11284D");
                    break;
                case NATURAL:
                default:
                    newTarget = Color.parseColor("#133D2E");
                    break;
            }
        }

        if (newTarget == targetColor) return;
        targetColor = newTarget;

        if (colorTransitionAnimator != null && colorTransitionAnimator.isRunning()) {
            colorTransitionAnimator.cancel();
        }

        colorTransitionAnimator = ValueAnimator.ofFloat(0f, 1f);
        colorTransitionAnimator.setDuration(800);
        int startColor = currentColor;
        colorTransitionAnimator.addUpdateListener(animation -> {
            float fraction = animation.getAnimatedFraction();
            currentColor = (int) argbEvaluator.evaluate(fraction, startColor, targetColor);
            updateShader();
            invalidate();
        });
        colorTransitionAnimator.start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateShader();
    }

    private void updateShader() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float centerX = w * 0.5f;
        float centerY = h * 0.35f;
        float radius = Math.max(w, h) * 0.65f * pulseScale;

        int[] colors = new int[]{
                currentColor,
                adjustAlpha(currentColor, 0.45f),
                Color.parseColor("#0B0E14")
        };
        float[] stops = new float[]{0.0f, 0.55f, 1.0f};

        RadialGradient gradient = new RadialGradient(centerX, centerY, radius, colors, stops, Shader.TileMode.CLAMP);
        glowPaint.setShader(gradient);
    }

    private int adjustAlpha(int color, float factor) {
        int alpha = Math.round(Color.alpha(color) * factor);
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawRect(0, 0, getWidth(), getHeight(), backgroundPaint);
        canvas.drawRect(0, 0, getWidth(), getHeight(), glowPaint);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (pulseAnimator != null) pulseAnimator.cancel();
        if (colorTransitionAnimator != null) colorTransitionAnimator.cancel();
    }
}
