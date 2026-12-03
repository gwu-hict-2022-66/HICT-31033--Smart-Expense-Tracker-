package com.example.smartexpensetracker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

public class ExpensePieChartView extends View {

    Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF chartBounds = new RectF();

    float[] amounts = new float[6];

    int[] colors = {
            Color.rgb(52, 152, 219),
            Color.rgb(46, 204, 113),
            Color.rgb(231, 76, 60),
            Color.rgb(241, 196, 15),
            Color.rgb(155, 89, 182),
            Color.rgb(127, 140, 141)
    };

    public ExpensePieChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setAmounts(float[] newAmounts) {
        amounts = newAmounts;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float total = 0;

        for (float amount : amounts) {
            total += amount;
        }

        if (total <= 0) {
            return;
        }

        float size = Math.min(getWidth(), getHeight()) - 30;
        float left = (getWidth() - size) / 2;
        float top = (getHeight() - size) / 2;

        chartBounds.set(left, top, left + size, top + size);

        float startAngle = -90;

        paint.setStyle(Paint.Style.FILL);

        for (int i = 0; i < amounts.length; i++) {

            if (amounts[i] <= 0) {
                continue;
            }

            float sweepAngle = (amounts[i] / total) * 360;

            paint.setColor(colors[i]);

            canvas.drawArc(
                    chartBounds,
                    startAngle,
                    sweepAngle,
                    true,
                    paint
            );

            startAngle += sweepAngle;
        }
    }
}