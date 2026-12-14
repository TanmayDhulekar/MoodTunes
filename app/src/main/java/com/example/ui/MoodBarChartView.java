package com.example.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;

import com.example.model.EmotionType;
import com.example.util.HapticUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Animated touch-interactive bar chart for Mood Breakdown and Local Library Mood Balance.
 */
public class MoodBarChartView extends View {

    public static final int MODE_MOODS = 0;
    public static final int MODE_LIBRARY = 1;

    private static class BarEntry {
        final String label;
        final String shortLabel;
        final int count;
        final int color;

        BarEntry(String label, String shortLabel, int count, int color) {
            this.label = label;
            this.shortLabel = shortLabel;
            this.count = count;
            this.color = color;
        }
    }

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final List<BarEntry> entries = new ArrayList<>();
    private Map<EmotionType, Integer> moodCounts = new LinkedHashMap<>();
    private Map<String, Integer> libraryCounts = new LinkedHashMap<>();
    private int totalEntries = 0;
    private int chartMode = MODE_MOODS;
    private int selectedIndex = -1;
    private float animationProgress = 1f;

    public MoodBarChartView(Context context) {
        super(context);
        init();
    }

    public MoodBarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public MoodBarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        gridPaint.setColor(Color.parseColor("#18FFFFFF"));
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(dpToPx(1f));
        gridPaint.setPathEffect(new DashPathEffect(new float[]{dpToPx(4), dpToPx(4)}, 0));

        barPaint.setStyle(Paint.Style.FILL);

        barBorderPaint.setStyle(Paint.Style.STROKE);
        barBorderPaint.setStrokeWidth(dpToPx(1.5f));
        barBorderPaint.setColor(Color.WHITE);

        trackBgPaint.setStyle(Paint.Style.FILL);
        trackBgPaint.setColor(Color.parseColor("#12FFFFFF"));

        labelPaint.setColor(Color.parseColor("#B8C0D0"));
        labelPaint.setTextSize(dpToPx(11f));
        labelPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(Color.WHITE);
        valuePaint.setTextSize(dpToPx(11f));
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setFakeBoldText(true);

        badgeBgPaint.setColor(Color.parseColor("#EC12171E"));
        badgeBgPaint.setStyle(Paint.Style.FILL);

        badgeTextPaint.setColor(Color.parseColor("#2BE3C2"));
        badgeTextPaint.setTextSize(dpToPx(11f));
        badgeTextPaint.setTextAlign(Paint.Align.CENTER);
        badgeTextPaint.setFakeBoldText(true);
    }

    public void setData(Map<EmotionType, Integer> moodCounts, Map<String, Integer> libraryCounts, int totalEntries) {
        this.moodCounts = (moodCounts != null) ? new LinkedHashMap<>(moodCounts) : new LinkedHashMap<>();
        this.libraryCounts = (libraryCounts != null) ? new LinkedHashMap<>(libraryCounts) : new LinkedHashMap<>();
        this.totalEntries = Math.max(0, totalEntries);
        rebuildEntries();
        startRevealAnimation();
    }

    public void setChartMode(int mode) {
        if (this.chartMode != mode) {
            this.chartMode = mode;
            this.selectedIndex = -1;
            rebuildEntries();
            startRevealAnimation();
        }
    }

    public int getChartMode() {
        return chartMode;
    }

    private void rebuildEntries() {
        entries.clear();
        if (chartMode == MODE_MOODS) {
            addMoodEntry(EmotionType.HAPPY);
            addMoodEntry(EmotionType.NATURAL);
            addMoodEntry(EmotionType.SAD);
            addMoodEntry(EmotionType.ANGRY);
        } else {
            int[] palette = new int[]{
                    Color.parseColor("#FFD60A"),
                    Color.parseColor("#34C759"),
                    Color.parseColor("#0A84FF"),
                    Color.parseColor("#FF453A"),
                    Color.parseColor("#2BE3C2")
            };
            int idx = 0;
            for (Map.Entry<String, Integer> e : libraryCounts.entrySet()) {
                if (idx >= 5) break;
                String full = e.getKey() != null ? e.getKey() : "Natural";
                String shortLbl = full.length() > 10 ? full.substring(0, 9) + "…" : full;
                entries.add(new BarEntry(full, shortLbl, e.getValue() != null ? e.getValue() : 0, palette[idx % palette.length]));
                idx++;
            }
        }
        if (!entries.isEmpty() && (selectedIndex < 0 || selectedIndex >= entries.size())) {
            int maxIdx = 0;
            for (int i = 1; i < entries.size(); i++) {
                if (entries.get(i).count > entries.get(maxIdx).count) {
                    maxIdx = i;
                }
            }
            selectedIndex = entries.get(maxIdx).count > 0 ? maxIdx : -1;
        }
    }

    private void addMoodEntry(EmotionType type) {
        Integer c = moodCounts.get(type);
        int count = (c != null) ? c : 0;
        int color = Color.parseColor(type.getHexColor());
        entries.add(new BarEntry(type.getLabel(), type.getEmoji() + " " + type.getLabel(), count, color));
    }

    private void startRevealAnimation() {
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(600);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(anim -> {
            animationProgress = (float) anim.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        float padLeft = dpToPx(14);
        float padRight = dpToPx(14);
        float padTop = dpToPx(34);
        float padBottom = dpToPx(34);

        float chartW = width - padLeft - padRight;
        float chartH = height - padTop - padBottom;
        if (chartW <= 0 || chartH <= 0) return;

        for (int i = 0; i < 4; i++) {
            float y = padTop + (chartH / 3f) * i;
            canvas.drawLine(padLeft, y, width - padRight, y, gridPaint);
        }

        int effectiveTotal = 0;
        for (BarEntry e : entries) effectiveTotal += e.count;
        if (effectiveTotal == 0) effectiveTotal = totalEntries;

        if (entries.isEmpty() || effectiveTotal <= 0) {
            Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            emptyPaint.setColor(Color.parseColor("#8EABC0"));
            emptyPaint.setTextSize(dpToPx(12.5f));
            emptyPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("Log a mood or import tracks to view breakdown", width / 2f, height / 2f, emptyPaint);
            return;
        }

        int maxCount = 1;
        for (BarEntry e : entries) {
            if (e.count > maxCount) maxCount = e.count;
        }

        int n = entries.size();
        float slotWidth = chartW / n;
        float barWidth = Math.min(dpToPx(44), slotWidth * 0.54f);
        float baseLine = padTop + chartH;
        float radius = dpToPx(10);

        for (int i = 0; i < n; i++) {
            BarEntry entry = entries.get(i);
            float cx = padLeft + slotWidth * i + slotWidth / 2f;
            float left = cx - barWidth / 2f;
            float right = cx + barWidth / 2f;

            RectF bgRect = new RectF(left, padTop, right, baseLine);
            canvas.drawRoundRect(bgRect, radius, radius, trackBgPaint);

            float ratio = (float) entry.count / (float) maxCount;
            float barH = Math.max(entry.count > 0 ? dpToPx(10) : 0f, chartH * ratio * animationProgress);
            float top = baseLine - barH;
            RectF barRect = new RectF(left, top, right, baseLine);

            if (barH > 0) {
                int topColor = entry.color;
                int bottomColor = adjustAlpha(entry.color, 0.35f);
                barPaint.setShader(new LinearGradient(left, top, left, baseLine, topColor, bottomColor, Shader.TileMode.CLAMP));
                canvas.drawRoundRect(barRect, radius, radius, barPaint);
                if (i == selectedIndex) {
                    canvas.drawRoundRect(barRect, radius, radius, barBorderPaint);
                }
            }

            int pct = effectiveTotal > 0 ? Math.round((entry.count * 100f) / effectiveTotal) : 0;
            String valLabel = entry.count + " (" + pct + "%)";
            valuePaint.setColor(i == selectedIndex ? Color.WHITE : Color.parseColor("#C5C8D4"));
            canvas.drawText(valLabel, cx, Math.max(dpToPx(14), top - dpToPx(8)), valuePaint);

            labelPaint.setColor(i == selectedIndex ? entry.color : Color.parseColor("#9AA3B5"));
            labelPaint.setFakeBoldText(i == selectedIndex);
            canvas.drawText(entry.shortLabel, cx, height - dpToPx(10), labelPaint);
        }

        if (selectedIndex >= 0 && selectedIndex < entries.size()) {
            BarEntry sel = entries.get(selectedIndex);
            int pct = effectiveTotal > 0 ? Math.round((sel.count * 100f) / effectiveTotal) : 0;
            String unit = chartMode == MODE_MOODS ? "session" : "track";
            String callout = sel.label + " • " + sel.count + " " + unit + (sel.count == 1 ? " (" : "s (") + pct + "%)";
            float tw = badgeTextPaint.measureText(callout) + dpToPx(24);
            float th = dpToPx(22);
            float cx = width / 2f;
            RectF pill = new RectF(cx - tw / 2f, dpToPx(2), cx + tw / 2f, dpToPx(2) + th);
            badgeTextPaint.setColor(sel.color);
            canvas.drawRoundRect(pill, th / 2f, th / 2f, badgeBgPaint);
            canvas.drawText(callout, cx, dpToPx(17), badgeTextPaint);
        }
    }

    private int adjustAlpha(int color, float factor) {
        int alpha = Math.round(Color.alpha(color) * factor);
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            if (entries.isEmpty()) return false;
            float x = event.getX();
            float slotW = (getWidth() - dpToPx(28)) / (float) entries.size();
            int idx = (int) ((x - dpToPx(14)) / Math.max(1f, slotW));
            idx = Math.max(0, Math.min(entries.size() - 1, idx));
            if (idx != selectedIndex) {
                selectedIndex = idx;
                HapticUtil.performClick(this);
                invalidate();
                performClick();
            }
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private float dpToPx(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }
}
