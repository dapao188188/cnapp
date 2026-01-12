package com.yunbao.live.custom;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 语音聊天室背景：默认干净轻动效；有人说话时出现对应颜色的波浪（不同人不同颜色）
 */
public class VoiceWaveBackgroundView extends View {

    private static class Wave {
        final long startMs;
        final int color;
        final float strength;

        Wave(long startMs, int color, float strength) {
            this.startMs = startMs;
            this.color = color;
            this.strength = strength;
        }
    }

    private final Paint mBasePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mWavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Wave> mWaves = new ArrayList<>();

    private float mPhase;
    private ValueAnimator mAnim;

    public VoiceWaveBackgroundView(Context context) {
        super(context);
        init();
    }

    public VoiceWaveBackgroundView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public VoiceWaveBackgroundView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setWillNotDraw(false);
        mWavePaint.setStyle(Paint.Style.STROKE);
        mWavePaint.setStrokeWidth(dp(1.2f));
        mWavePaint.setStrokeCap(Paint.Cap.ROUND);
        startAnim();
    }

    private void startAnim() {
        if (mAnim != null) return;
        mAnim = ValueAnimator.ofFloat(0f, 1f);
        mAnim.setDuration(1200);
        mAnim.setRepeatCount(ValueAnimator.INFINITE);
        mAnim.setInterpolator(new LinearInterpolator());
        mAnim.addUpdateListener(a -> {
            // 轻微的基础流动
            mPhase += 0.22f;
            invalidate();
        });
        mAnim.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (mAnim != null) {
            mAnim.cancel();
            mAnim = null;
        }
    }

    public void pulse(int color, float strength01) {
        mWaves.add(new Wave(SystemClock.uptimeMillis(), color, clamp01(strength01)));
        // 避免堆积过多
        if (mWaves.size() > 12) {
            mWaves.remove(0);
        }
        postInvalidateOnAnimation();
    }

    public int colorForKey(String key) {
        if (key == null) key = "";
        int h = key.hashCode();
        // 霓虹色系但不刺眼：固定饱和度/亮度
        float hue = (h & 0x7fffffff) % 360f;
        float[] hsv = new float[]{hue, 0.78f, 0.95f};
        return Color.HSVToColor(hsv);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // 默认底色：干净、偏深蓝黑，轻微渐变
        LinearGradient grad = new LinearGradient(
                0, 0, 0, h,
                new int[]{0xFF070B14, 0xFF0A1020, 0xFF050814},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        );
        mBasePaint.setShader(grad);
        canvas.drawRect(0, 0, w, h, mBasePaint);
        mBasePaint.setShader(null);

        // 轻微底部细线波动（很淡）
        drawWave(canvas, w, h, 0x26FFFFFF, 0.10f, 0.60f, 0.70f);

        // 说话波浪（颜色鲜明一些，但控制 alpha）
        long now = SystemClock.uptimeMillis();
        Iterator<Wave> it = mWaves.iterator();
        while (it.hasNext()) {
            Wave wave = it.next();
            long dt = now - wave.startMs;
            if (dt > 1400) {
                it.remove();
                continue;
            }
            float t = dt / 1400f;              // 0..1
            float ease = (float) Math.sin(Math.min(1f, t) * Math.PI); // 0->1->0
            float alpha = 0.42f * ease * wave.strength;
            int a = (int) (alpha * 255);
            int c = (wave.color & 0x00FFFFFF) | (a << 24);

            // 两层波浪：更有“舞台感”，但不花
            drawWave(canvas, w, h, c, 0.28f + 0.08f * wave.strength, 0.78f, 0.55f + 0.35f * t);
            drawWave(canvas, w, h, c, 0.18f + 0.06f * wave.strength, 0.60f, 0.68f + 0.25f * t);
        }
    }

    private void drawWave(Canvas canvas, int w, int h, int color, float amp01, float y01, float freq01) {
        mWavePaint.setColor(color);
        float midY = h * y01;
        float amp = h * amp01 * 0.10f;
        float freq = (float) (Math.PI * 2f / Math.max(1f, w) * (0.6f + 2.2f * freq01));

        float lastX = 0;
        float lastY = midY;
        for (int x = 0; x <= w; x += Math.max(6, w / 90)) {
            float y = (float) (midY + Math.sin(x * freq + mPhase) * amp);
            canvas.drawLine(lastX, lastY, x, y, mWavePaint);
            lastX = x;
            lastY = y;
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private float clamp01(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }
}


