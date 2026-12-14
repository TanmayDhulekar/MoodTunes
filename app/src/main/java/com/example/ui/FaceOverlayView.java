package com.example.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Overlay view that draws live ML Kit face-tracking bounding boxes in cyber-teal over PreviewView.
 */
public class FaceOverlayView extends View {

    private final Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private List<RectF> boxes = new ArrayList<>();

    public FaceOverlayView(Context context) {
        this(context, null);
    }

    public FaceOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        boxPaint.setColor(Color.rgb(43, 227, 194));
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(6f);
        boxPaint.setStrokeCap(Paint.Cap.ROUND);
        boxPaint.setStrokeJoin(Paint.Join.ROUND);

        glowPaint.setColor(Color.argb(65, 43, 227, 194));
        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeWidth(14f);
    }

    public void update(List<RectF> boxes) {
        this.boxes = boxes != null ? new ArrayList<>(boxes) : new ArrayList<>();
        invalidate();
    }

    public void clear() {
        this.boxes.clear();
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        for (RectF box : boxes) {
            canvas.drawRoundRect(box, 24f, 24f, glowPaint);
            canvas.drawRoundRect(box, 24f, 24f, boxPaint);
        }
    }
}
