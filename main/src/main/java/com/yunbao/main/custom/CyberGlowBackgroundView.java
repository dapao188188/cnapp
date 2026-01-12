package com.yunbao.main.custom;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.yunbao.main.R;

/**
 * 登录页动态背景：暗色底 + 多层霓虹光晕（呼吸 + 漂移）
 * - 不依赖 SVGA/Lottie
 * - 轻量绘制：2-3层 radial glow + 一层线性渐变底
 */
public class CyberGlowBackgroundView extends View {

    private final Paint mBasePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int mBgTop;
    private int mBgBottom;
    private int mCyan;
    private int mPurple;

    private float mT; // 0..1
    private ValueAnimator mAnimator;

    public CyberGlowBackgroundView(Context context) {
        super(context);
        init();
    }

    public CyberGlowBackgroundView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CyberGlowBackgroundView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setWillNotDraw(false);
        mBgTop = ContextCompat.getColor(getContext(), R.color.home_bg_top);
        mBgBottom = ContextCompat.getColor(getContext(), R.color.home_bg_bottom);
        mCyan = ContextCompat.getColor(getContext(), R.color.nav_text_checked);
        mPurple = ContextCompat.getColor(getContext(), R.color.nav_neon_purple);
        mGlowPaint.setDither(true);
        mBasePaint.setDither(true);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startAnim();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnim();
        super.onDetachedFromWindow();
    }

    private void startAnim() {
        if (mAnimator != null) {
            return;
        }
        mAnimator = ValueAnimator.ofFloat(0f, 1f);
        mAnimator.setDuration(4200);
        mAnimator.setRepeatCount(ValueAnimator.INFINITE);
        mAnimator.setRepeatMode(ValueAnimator.REVERSE);
        mAnimator.setInterpolator(new LinearInterpolator());
        mAnimator.addUpdateListener(animation -> {
            mT = (float) animation.getAnimatedValue();
            invalidate();
        });
        mAnimator.start();
    }

    private void stopAnim() {
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) {
            mBasePaint.setShader(new LinearGradient(
                    0, 0, 0, h,
                    mBgTop, mBgBottom,
                    Shader.TileMode.CLAMP
            ));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        // 底色
        canvas.drawRect(0, 0, w, h, mBasePaint);

        // 呼吸参数
        float breathe = (float) (0.60 + 0.40 * Math.sin(mT * Math.PI));
        float driftX = (float) (Math.sin(mT * Math.PI * 0.9) * 0.08f);
        float driftY = (float) (Math.cos(mT * Math.PI * 0.7) * 0.10f);

        // Glow 1：青色主光
        drawGlow(canvas,
                w * (0.25f + driftX),
                h * (0.28f + driftY),
                Math.max(w, h) * (0.55f + 0.08f * breathe),
                mCyan,
                0.28f * breathe
        );

        // Glow 2：紫色副光
        drawGlow(canvas,
                w * (0.78f - driftX * 0.8f),
                h * (0.42f + driftY * 0.6f),
                Math.max(w, h) * (0.62f + 0.10f * (1f - breathe)),
                mPurple,
                0.22f * (1f - 0.3f * breathe)
        );

        // Glow 3：底部轻微光带
        drawGlow(canvas,
                w * 0.52f,
                h * 0.88f,
                Math.max(w, h) * 0.75f,
                mCyan,
                0.12f * breathe
        );
    }

    private void drawGlow(Canvas canvas, float cx, float cy, float radius, int color, float alpha) {
        // alpha 0..1 -> 0..255
        int a = Math.min(255, Math.max(0, (int) (alpha * 255f)));
        int glowColor = (color & 0x00FFFFFF) | (a << 24);
        mGlowPaint.setShader(new RadialGradient(
                cx, cy, Math.max(1f, radius),
                glowColor, 0x00000000,
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0, 0, getWidth(), getHeight(), mGlowPaint);
        mGlowPaint.setShader(null);
    }
}


