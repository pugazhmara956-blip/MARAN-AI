package com.marantech.maranai.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

/**
 * Custom animated futuristic neural orb with blue/cyan/purple glow rings.
 * Responds visually to IDLE, LISTENING, THINKING, SPEAKING, and STOPPED states.
 */
public class OrbVisualizerView extends View {

    public enum State {
        IDLE, LISTENING, THINKING, SPEAKING, STOPPED
    }

    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private State state = State.IDLE;
    private float phase = 0f;
    private float amplitudeBoost = 0f;
    private ValueAnimator animator;

    public OrbVisualizerView(Context context) {
        super(context);
        init();
    }

    public OrbVisualizerView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public OrbVisualizerView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(3f);
        dotPaint.setStyle(Paint.Style.FILL);
        animator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
        animator.setDuration(3600);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(anim -> {
            phase = (float) anim.getAnimatedValue();
            amplitudeBoost *= 0.90f;
            invalidate();
        });
    }

    public void setState(State newState) {
        this.state = newState;
        if (animator != null) {
            if (newState == State.LISTENING || newState == State.THINKING) {
                animator.setDuration(1500);
            } else if (newState == State.SPEAKING) {
                animator.setDuration(1800);
            } else {
                animator.setDuration(3600);
            }
        }
        invalidate();
    }

    public void setAmplitude(float rmsDb) {
        float norm = Math.max(0f, Math.min(1f, (rmsDb + 2f) / 12f));
        amplitudeBoost = Math.max(amplitudeBoost, norm);
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (animator != null && !animator.isRunning()) {
            animator.start();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float minDim = Math.min(getWidth(), getHeight());
        if (minDim <= 0) return;

        int primary;
        int secondary;
        switch (state) {
            case LISTENING:
                primary = Color.parseColor("#22D3EE");
                secondary = Color.parseColor("#3B82F6");
                break;
            case THINKING:
                primary = Color.parseColor("#8B5CF6");
                secondary = Color.parseColor("#22D3EE");
                break;
            case SPEAKING:
                primary = Color.parseColor("#6366F1");
                secondary = Color.parseColor("#22D3EE");
                break;
            case STOPPED:
                primary = Color.parseColor("#EF4444");
                secondary = Color.parseColor("#7F1D1D");
                break;
            case IDLE:
            default:
                primary = Color.parseColor("#3B82F6");
                secondary = Color.parseColor("#8B5CF6");
                break;
        }

        float pulse = (float) Math.sin(phase) * 0.045f + amplitudeBoost * 0.09f;
        float outerR = minDim * (0.44f + pulse);
        float coreR = minDim * (0.24f + pulse * 0.6f);

        // Ambient halo
        RadialGradient halo = new RadialGradient(
                cx, cy, outerR,
                new int[]{withAlpha(primary, 130), withAlpha(secondary, 45), Color.TRANSPARENT},
                new float[]{0.2f, 0.65f, 1f},
                Shader.TileMode.CLAMP);
        glowPaint.setShader(halo);
        canvas.drawCircle(cx, cy, outerR, glowPaint);

        // Outer glass rings
        ringPaint.setColor(withAlpha(primary, 110));
        ringPaint.setStrokeWidth(2.5f);
        canvas.drawCircle(cx, cy, minDim * (0.37f + pulse * 0.5f), ringPaint);

        ringPaint.setColor(withAlpha(secondary, 150));
        ringPaint.setStrokeWidth(2f);
        canvas.drawCircle(cx, cy, minDim * (0.31f - pulse * 0.3f), ringPaint);

        // Orbiting neural nodes
        dotPaint.setColor(withAlpha(Color.WHITE, 215));
        for (int i = 0; i < 3; i++) {
            float angle = phase * (i % 2 == 0 ? 1f : -1.2f) + (i * 2.1f);
            float orbit = minDim * (i == 0 ? 0.37f : (i == 1 ? 0.31f : 0.41f));
            float dx = cx + (float) Math.cos(angle) * orbit;
            float dy = cy + (float) Math.sin(angle) * orbit;
            canvas.drawCircle(dx, dy, i == 0 ? 5.5f : 4f, dotPaint);
        }

        // Core glowing sphere
        RadialGradient coreGrad = new RadialGradient(
                cx - coreR * 0.28f, cy - coreR * 0.28f, coreR * 1.25f,
                new int[]{Color.WHITE, primary, secondary},
                new float[]{0.0f, 0.48f, 1.0f},
                Shader.TileMode.CLAMP);
        corePaint.setShader(coreGrad);
        canvas.drawCircle(cx, cy, coreR, corePaint);
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)),
                Color.red(color), Color.green(color), Color.blue(color));
    }
}
