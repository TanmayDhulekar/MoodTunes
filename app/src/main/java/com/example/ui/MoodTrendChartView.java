package com.example.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;

import com.example.model.EmotionType;
import com.example.model.MoodRecord;
import com.example.util.HapticUtil;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Interactive cubic Bezier chart displaying mood timeline and scrubber tooltip.
 */
public class MoodTrendChartView extends View {

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisEmojiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hairlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint tooltipBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipTitlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipSubPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path curvePath = new Path();
    private final Path fillPath = new Path();
    private final List<PointF> plottedPoints = new ArrayList<>();
    private final List<MoodRecord> displayRecords = new ArrayList<>();

    private int selectedPointIndex = -1;
    private float animationProgress = 0f;
    private final SimpleDateFormat dayFormat = new SimpleDateFormat("EEE", Locale.getDefault());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());

    public MoodTrendChartView(Context context) {
        super(context);
        init();
    }

    public MoodTrendChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public MoodTrendChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        linePaint.setColor(Color.parseColor("#2BE3C2"));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dpToPx(3.5f));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);

        gridPaint.setColor(Color.parseColor("#18FFFFFF"));
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(dpToPx(1f));
        gridPaint.setPathEffect(new DashPathEffect(new float[]{dpToPx(4), dpToPx(4)}, 0));

        hairlinePaint.setColor(Color.parseColor("#662BE3C2"));
        hairlinePaint.setStyle(Paint.Style.STROKE);
        hairlinePaint.setStrokeWidth(dpToPx(1.5f));
        hairlinePaint.setPathEffect(new DashPathEffect(new float[]{dpToPx(5), dpToPx(4)}, 0));

        textPaint.setColor(Color.parseColor("#8E93A6"));
        textPaint.setTextSize(dpToPx(10.5f));
        textPaint.setTextAlign(Paint.Align.CENTER);

        axisEmojiPaint.setTextSize(dpToPx(11f));
        axisEmojiPaint.setTextAlign(Paint.Align.CENTER);

        pointOuterPaint.setStyle(Paint.Style.FILL);
        pointOuterPaint.setColor(Color.parseColor("#502BE3C2"));

        pointInnerPaint.setStyle(Paint.Style.FILL);
        pointInnerPaint.setColor(Color.WHITE);

        tooltipBgPaint.setColor(Color.parseColor("#F212171E"));
        tooltipBgPaint.setStyle(Paint.Style.FILL);

        tooltipBorderPaint.setColor(Color.parseColor("#662BE3C2"));
        tooltipBorderPaint.setStyle(Paint.Style.STROKE);
        tooltipBorderPaint.setStrokeWidth(dpToPx(1f));

        tooltipTitlePaint.setColor(Color.WHITE);
        tooltipTitlePaint.setTextSize(dpToPx(12f));
        tooltipTitlePaint.setTextAlign(Paint.Align.CENTER);
        tooltipTitlePaint.setFakeBoldText(true);

        tooltipSubPaint.setColor(Color.parseColor("#B5C2D4"));
        tooltipSubPaint.setTextSize(dpToPx(10f));
        tooltipSubPaint.setTextAlign(Paint.Align.CENTER);

        startRevealAnimation();
    }

    public void setMoodRecords(List<MoodRecord> records, int maxPoints) {
        displayRecords.clear();
        if (records != null) {
            int count = Math.min(records.size(), maxPoints);
            for (int i = count - 1; i >= 0; i--) {
                displayRecords.add(records.get(i));
            }
        }
        selectedPointIndex = displayRecords.size() - 1;
        startRevealAnimation();
    }

    private void startRevealAnimation() {
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(750);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            animationProgress = (float) animation.getAnimatedValue();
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

        float paddingLeft = dpToPx(36);
        float paddingRight = dpToPx(24);
        float paddingTop = dpToPx(58);
        float paddingBottom = dpToPx(42);

        float chartWidth = width - paddingLeft - paddingRight;
        float chartHeight = height - paddingTop - paddingBottom;
        if (chartWidth <= 0 || chartHeight <= 0) return;

        String[] axisMoodIcons = new String[]{"😄", "😐", "😡", "😢"};
        for (int i = 0; i < 4; i++) {
            float y = paddingTop + (chartHeight / 3f) * i;
            canvas.drawLine(paddingLeft - dpToPx(6), y, width - paddingRight + dpToPx(8), y, gridPaint);
            canvas.drawText(axisMoodIcons[i], dpToPx(16), y + dpToPx(4), axisEmojiPaint);
        }

        if (displayRecords.isEmpty()) {
            Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            emptyPaint.setColor(Color.parseColor("#8EABC0"));
            emptyPaint.setTextSize(dpToPx(12.5f));
            emptyPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("No mood entries yet • Scan your face or log a mood", width / 2f, height / 2f, emptyPaint);
            return;
        }

        plottedPoints.clear();
        int n = displayRecords.size();
        float stepX = (n > 1) ? chartWidth / (n - 1) : chartWidth;
        float baselineY = paddingTop + chartHeight;

        for (int i = 0; i < n; i++) {
            MoodRecord r = displayRecords.get(i);
            float score = getEmotionScore(r.getEmotion());
            float normY = (score - 1.0f) / 4.0f;
            float x = (n == 1) ? paddingLeft + chartWidth / 2f : paddingLeft + (i * stepX);
            float targetY = paddingTop + chartHeight * (1.0f - normY);
            float animatedY = baselineY - (baselineY - targetY) * animationProgress;
            plottedPoints.add(new PointF(x, animatedY));
        }

        curvePath.reset();
        fillPath.reset();

        if (plottedPoints.size() >= 2) {
            curvePath.moveTo(plottedPoints.get(0).x, plottedPoints.get(0).y);
            fillPath.moveTo(plottedPoints.get(0).x, baselineY);
            fillPath.lineTo(plottedPoints.get(0).x, plottedPoints.get(0).y);

            for (int i = 0; i < plottedPoints.size() - 1; i++) {
                PointF p0 = plottedPoints.get(i);
                PointF p1 = plottedPoints.get(i + 1);
                float cx = p0.x + (p1.x - p0.x) / 2.0f;
                curvePath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y);
                fillPath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y);
            }

            PointF lastPoint = plottedPoints.get(plottedPoints.size() - 1);
            fillPath.lineTo(lastPoint.x, baselineY);
            fillPath.close();

            LinearGradient fillGradient = new LinearGradient(
                    0, paddingTop, 0, baselineY,
                    new int[]{Color.parseColor("#552BE3C2"), Color.parseColor("#182BE3C2"), Color.TRANSPARENT},
                    new float[]{0f, 0.65f, 1f},
                    Shader.TileMode.CLAMP
            );
            fillPaint.setShader(fillGradient);
            canvas.drawPath(fillPath, fillPaint);
            canvas.drawPath(curvePath, linePaint);
        } else if (plottedPoints.size() == 1) {
            PointF p = plottedPoints.get(0);
            Paint singleLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            singleLinePaint.setColor(Color.parseColor("#442BE3C2"));
            singleLinePaint.setStyle(Paint.Style.STROKE);
            singleLinePaint.setStrokeWidth(dpToPx(2f));
            singleLinePaint.setPathEffect(new DashPathEffect(new float[]{dpToPx(6), dpToPx(4)}, 0));
            canvas.drawLine(paddingLeft, p.y, width - paddingRight, p.y, singleLinePaint);
        }

        if (selectedPointIndex >= 0 && selectedPointIndex < plottedPoints.size()) {
            PointF sp = plottedPoints.get(selectedPointIndex);
            canvas.drawLine(sp.x, paddingTop - dpToPx(8), sp.x, baselineY + dpToPx(6), hairlinePaint);
        }

        int labelStep = plottedPoints.size() > 8 ? Math.max(2, plottedPoints.size() / 5) : 1;
        for (int i = 0; i < plottedPoints.size(); i++) {
            PointF p = plottedPoints.get(i);
            MoodRecord record = displayRecords.get(i);

            if (plottedPoints.size() == 1 || i == 0 || i == plottedPoints.size() - 1 || i % labelStep == 0) {
                String dayLabel = plottedPoints.size() == 1
                        ? "Latest"
                        : ((i == plottedPoints.size() - 1) ? "Now" : dayFormat.format(new Date(record.getTimestamp())));
                canvas.drawText(dayLabel, p.x, height - dpToPx(12), textPaint);
            }

            int moodColor = Color.parseColor("#2BE3C2");
            try {
                moodColor = Color.parseColor(record.getEmotion().getHexColor());
            } catch (Exception ignored) {}

            boolean isSelected = (i == selectedPointIndex);
            float outerR = isSelected ? dpToPx(10.5f) : dpToPx(6f);
            float innerR = isSelected ? dpToPx(5.5f) : dpToPx(3.5f);

            pointOuterPaint.setColor(isSelected
                    ? Color.argb(128, Color.red(moodColor), Color.green(moodColor), Color.blue(moodColor))
                    : Color.parseColor("#402BE3C2"));
            canvas.drawCircle(p.x, p.y, outerR, pointOuterPaint);

            pointInnerPaint.setColor(isSelected ? moodColor : Color.WHITE);
            canvas.drawCircle(p.x, p.y, innerR, pointInnerPaint);
        }

        if (selectedPointIndex >= 0 && selectedPointIndex < plottedPoints.size()) {
            PointF sp = plottedPoints.get(selectedPointIndex);
            MoodRecord sr = displayRecords.get(selectedPointIndex);

            String titleText = sr.getEmotion().getEmoji() + "  " + sr.getEmotion().getLabel() + " • " + sr.getSource();
            String timeStr = timeFormat.format(new Date(sr.getTimestamp()));
            String songName = sr.getSongTitle() != null && !sr.getSongTitle().isEmpty()
                    ? sr.getSongTitle()
                    : "Mood Logged";
            if (songName.length() > 22) songName = songName.substring(0, 20) + "…";
            String subText = songName + " • " + timeStr;

            float titleWidth = tooltipTitlePaint.measureText(titleText);
            float subWidth = tooltipSubPaint.measureText(subText);
            float contentWidth = Math.max(titleWidth, subWidth);

            float tipWidth = Math.min(width - dpToPx(16), contentWidth + dpToPx(26));
            float tipHeight = dpToPx(44);
            float tipX = Math.max(tipWidth / 2f + dpToPx(8), Math.min(width - tipWidth / 2f - dpToPx(8), sp.x));
            float tipY = sp.y - dpToPx(38);
            if (tipY - tipHeight / 2f < dpToPx(4)) {
                tipY = Math.min(baselineY - tipHeight / 2f, sp.y + dpToPx(38));
            }

            RectF tipRect = new RectF(tipX - (tipWidth / 2f), tipY - (tipHeight / 2f), tipX + (tipWidth / 2f), tipY + (tipHeight / 2f));
            canvas.drawRoundRect(tipRect, dpToPx(14), dpToPx(14), tooltipBgPaint);
            canvas.drawRoundRect(tipRect, dpToPx(14), dpToPx(14), tooltipBorderPaint);

            canvas.drawText(titleText, tipX, tipY - dpToPx(3), tooltipTitlePaint);
            canvas.drawText(subText, tipX, tipY + dpToPx(13), tooltipSubPaint);
        }
    }

    private float getEmotionScore(EmotionType type) {
        if (type == null) return 3.0f;
        switch (type) {
            case SAD: return 1.2f;
            case ANGRY: return 2.1f;
            case NATURAL: return 4.0f;
            case HAPPY:
            default: return 5.0f;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            float touchX = event.getX();
            int closest = -1;
            float minDist = Float.MAX_VALUE;
            for (int i = 0; i < plottedPoints.size(); i++) {
                float dist = Math.abs(plottedPoints.get(i).x - touchX);
                if (dist < minDist) {
                    minDist = dist;
                    closest = i;
                }
            }
            if (closest != -1 && closest != selectedPointIndex) {
                selectedPointIndex = closest;
                HapticUtil.performClick(this);
                invalidate();
                performClick();
            }
            return true;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(false);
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
