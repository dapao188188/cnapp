package com.yunbao.common.custom;

import android.content.Context;
import android.content.res.TypedArray;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.opensource.svgaplayer.SVGADrawable;
import com.opensource.svgaplayer.SVGAImageView;
import com.opensource.svgaplayer.SVGAVideoEntity;
import com.opensource.svgaplayer.SVGAParser;
import com.yunbao.common.R;

public class TabButton extends FrameLayout {

    private Context mContext;
    private SVGAImageView mSVGAImageView;
    private SVGADrawable mDrawable;
    private boolean mChecked = false;
    private String mSvgaFileName;

    // 新底部导航（非SVGA）
    private LinearLayout mIconTextLayout;
    private FrameLayout mIconBg;
    private View mDotView;
    private View mGlowView;
    private boolean mCenterFab;
    private AnimatorSet mPulseAnim;
    private ImageView mIconView;
    private TextView mTextView;
    private int mIconRes;
    private int mIconResChecked;
    private String mTabText;
    private int mTextColorNormal;
    private int mTextColorChecked;
    private int mIconBgRes;
    private int mIconSizePx;
    private int mIconBgSizePx;

    public TabButton(Context context) {
        this(context, null);
    }

    public TabButton(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public TabButton(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        this.mContext = context;
        initAttrs(attrs);
        initView();
        if (mSvgaFileName != null) {
            loadSVGAFromAssets(mSvgaFileName);
        }
    }

    private void initAttrs(AttributeSet attrs) {
        TypedArray ta = mContext.obtainStyledAttributes(attrs, R.styleable.TabButton);
        mSvgaFileName = ta.getString(R.styleable.TabButton_svga_file);
        mChecked = ta.getBoolean(R.styleable.TabButton_svga_checked, false);
        mIconRes = ta.getResourceId(R.styleable.TabButton_tab_icon, 0);
        mIconResChecked = ta.getResourceId(R.styleable.TabButton_tab_icon_checked, 0);
        mTabText = ta.getString(R.styleable.TabButton_tab_text);
        mTextColorNormal = ta.getColor(R.styleable.TabButton_tab_text_color_normal, 0);
        mTextColorChecked = ta.getColor(R.styleable.TabButton_tab_text_color_checked, 0);
        mIconBgRes = ta.getResourceId(R.styleable.TabButton_tab_icon_bg, 0);
        mIconSizePx = ta.getDimensionPixelSize(R.styleable.TabButton_tab_icon_size, dp2px(26));
        mIconBgSizePx = ta.getDimensionPixelSize(R.styleable.TabButton_tab_icon_bg_size, dp2px(44));
        mCenterFab = ta.getBoolean(R.styleable.TabButton_tab_center_fab, false);
        ta.recycle();
    }

    private void initView() {
        // SVGA层（兼容旧版）
        mSVGAImageView = new SVGAImageView(mContext);
        LayoutParams params = new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.BOTTOM
        );
        mSVGAImageView.setLayoutParams(params);
        mSVGAImageView.setLoops(1);
        addView(mSVGAImageView);

        // 新底部导航：图标 + 文案
        mIconTextLayout = new LinearLayout(mContext);
        mIconTextLayout.setOrientation(LinearLayout.VERTICAL);
        mIconTextLayout.setGravity(Gravity.CENTER);
        LayoutParams itLp = new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
        );
        mIconTextLayout.setLayoutParams(itLp);

        mIconBg = new FrameLayout(mContext);
        LinearLayout.LayoutParams iconBgLp = new LinearLayout.LayoutParams(mIconBgSizePx, mIconBgSizePx);
        iconBgLp.bottomMargin = dp2px(2);
        mIconBg.setLayoutParams(iconBgLp);
        mIconBg.setForegroundGravity(Gravity.CENTER);
        if (mIconBgRes != 0) {
            mIconBg.setBackgroundResource(mIconBgRes);
        }

        mIconView = new ImageView(mContext);
        FrameLayout.LayoutParams ivLp = new FrameLayout.LayoutParams(mIconSizePx, mIconSizePx, Gravity.CENTER);
        mIconView.setLayoutParams(ivLp);
        mIconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        // 柔光层（选中态显示 + 呼吸）
        mGlowView = new View(mContext);
        FrameLayout.LayoutParams glowLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
        );
        mGlowView.setLayoutParams(glowLp);
        int glowRes = getResId("bg_nav_glow", "drawable");
        if (glowRes != 0) {
            mGlowView.setBackgroundResource(glowRes);
        }
        mGlowView.setAlpha(0f);
        mIconBg.addView(mGlowView);
        mIconBg.addView(mIconView);

        // 选中态小圆点（更高级、更克制）
        mDotView = new View(mContext);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp2px(4), dp2px(4));
        dotLp.topMargin = dp2px(2);
        dotLp.bottomMargin = dp2px(2);
        dotLp.gravity = Gravity.CENTER_HORIZONTAL;
        mDotView.setLayoutParams(dotLp);
        int dotRes = getResId("nav_text_checked", "color");
        if (dotRes != 0) {
            mDotView.setBackgroundColor(mContext.getResources().getColor(dotRes));
        } else {
            mDotView.setBackgroundColor(0xFF20E3B2);
        }
        mDotView.setAlpha(0f);

        mTextView = new TextView(mContext);
        LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        mTextView.setLayoutParams(tvLp);
        mTextView.setTextSize(10);
        mTextView.setLetterSpacing(0.02f);
        mTextView.setIncludeFontPadding(false);

        mIconTextLayout.addView(mIconBg);
        mIconTextLayout.addView(mDotView);
        mIconTextLayout.addView(mTextView);
        addView(mIconTextLayout);

        // 默认：如果没有svga_file，则走新样式；否则走旧SVGA
        boolean useSvga = !TextUtils.isEmpty(mSvgaFileName);
        mSVGAImageView.setVisibility(useSvga ? VISIBLE : GONE);
        mIconTextLayout.setVisibility(useSvga ? GONE : VISIBLE);

        if (!useSvga) {
            if (!TextUtils.isEmpty(mTabText)) {
                mTextView.setText(mTabText);
            }
            // 兜底颜色
            if (mTextColorNormal == 0) {
                mTextColorNormal = 0xFF9AA0A6;
            }
            if (mTextColorChecked == 0) {
                mTextColorChecked = 0xFF35C6FF;
            }
            if (mIconResChecked == 0) {
                mIconResChecked = mIconRes;
            }
            // 初始化状态
            applyCheckedState(mChecked, false);
            if (mCenterFab) {
                startCenterPulse();
            }
        }
    }

    private void loadSVGAFromAssets(String fileName) {
        SVGAParser parser = new SVGAParser(mContext);
        parser.decodeFromAssets(fileName, new SVGAParser.ParseCompletion() {
            @Override
            public void onComplete(@NonNull SVGAVideoEntity videoItem) {
                mDrawable = new SVGADrawable(videoItem);
                mSVGAImageView.setImageDrawable(mDrawable);
                mSVGAImageView.startAnimation();
                if (!mChecked) {
                    mSVGAImageView.stepToFrame(0, false);
                }
            }

            @Override
            public void onError() {
                Log.e("TabButton", "Load SVGA failed: " + fileName);
            }
        }, null);
    }

    public void setChecked(boolean checked) {
        this.mChecked = checked;
        setSelected(checked);

        boolean useSvga = !TextUtils.isEmpty(mSvgaFileName);
        if (useSvga) {
            if (mDrawable == null) {
                return;
            }
            mSVGAImageView.setImageDrawable(mDrawable);
            if (checked) {
                mSVGAImageView.startAnimation();
            } else {
                mSVGAImageView.stopAnimation(false);
                mSVGAImageView.stepToFrame(0, false);
            }
        } else {
            applyCheckedState(checked, true);
        }
    }

    public boolean isChecked() {
        return mChecked;
    }

    public void cancelAnim() {
        if (mSVGAImageView != null) {
            mSVGAImageView.stopAnimation(true);
        }
    }

    private void applyCheckedState(boolean checked, boolean animate) {
        if (mIconTextLayout == null) {
            return;
        }
        boolean isCenterFab = mCenterFab;
        if (mIconView != null) {
            if (checked) {
                if (mIconResChecked != 0) {
                    mIconView.setImageResource(mIconResChecked);
                } else if (mIconRes != 0) {
                    mIconView.setImageResource(mIconRes);
                }
                try {
                    // 中间FAB图标保持高对比（白色），避免“灰/不完整”的观感
                    int tint = isCenterFab ? 0xFFFFFFFF : (mTextColorChecked != 0 ? mTextColorChecked : 0xFF00E5FF);
                    mIconView.setColorFilter(tint);
                } catch (Exception ignored) {
                }
                mIconView.setAlpha(1f);
            } else {
                if (mIconRes != 0) {
                    mIconView.setImageResource(mIconRes);
                }
                try {
                    int tint = isCenterFab ? 0xFFFFFFFF : (mTextColorNormal != 0 ? mTextColorNormal : 0xFF8B93A7);
                    mIconView.setColorFilter(tint);
                } catch (Exception ignored) {
                }
                mIconView.setAlpha(isCenterFab ? 1f : 0.78f);
            }
        }
        if (mTextView != null) {
            mTextView.setTextColor(checked ? mTextColorChecked : mTextColorNormal);
        }
        if (mIconBg != null) {
            mIconBg.setSelected(checked);
        }
        if (animate && mIconBg != null) {
            mIconBg.animate().cancel();
            if (checked) {
                mIconBg.setScaleX(0.96f);
                mIconBg.setScaleY(0.96f);
                mIconBg.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
            } else {
                mIconBg.setScaleX(1f);
                mIconBg.setScaleY(1f);
            }
        }
        // 动效：选中扫光 + 图标轻微弹跳
        if (mDotView != null) {
            mDotView.animate().cancel();
            if (!isCenterFab && checked) {
                mDotView.setScaleX(0.6f);
                mDotView.setScaleY(0.6f);
                mDotView.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).start();
            } else {
                mDotView.animate().alpha(0f).setDuration(120).start();
            }
        }
        // 柔光呼吸（仅选中时）
        if (mGlowView != null) {
            mGlowView.animate().cancel();
            if (checked && !isCenterFab) {
                mGlowView.setScaleX(0.92f);
                mGlowView.setScaleY(0.92f);
                mGlowView.animate().alpha(0.9f).scaleX(1f).scaleY(1f).setDuration(220).start();
                if (animate) {
                    mGlowView.animate().alpha(0.65f).setDuration(900).setStartDelay(260).start();
                }
            } else {
                if (!isCenterFab) {
                    mGlowView.animate().alpha(0f).setDuration(160).start();
                }
            }
        }
        if (animate && mIconView != null) {
            mIconView.animate().cancel();
            if (checked) {
                mIconView.setScaleX(0.92f);
                mIconView.setScaleY(0.92f);
                mIconView.animate().scaleX(1f).scaleY(1f).setDuration(200).start();
            } else {
                mIconView.setScaleX(1f);
                mIconView.setScaleY(1f);
            }
        }
    }

    private int dp2px(float dp) {
        return (int) (dp * mContext.getResources().getDisplayMetrics().density + 0.5f);
    }

    private int getResId(String name, String defType) {
        try {
            return mContext.getResources().getIdentifier(name, defType, mContext.getPackageName());
        } catch (Exception e) {
            return 0;
        }
    }

    private void startCenterPulse() {
        if (!mCenterFab || mGlowView == null || mIconBg == null || mIconView == null) {
            return;
        }
        if (mPulseAnim != null) {
            mPulseAnim.cancel();
        }
        // Glow 呼吸
        int dur = 1200;
        ObjectAnimator glowA = ObjectAnimator.ofFloat(mGlowView, View.ALPHA, 0.18f, 0.55f);
        glowA.setRepeatCount(ObjectAnimator.INFINITE);
        glowA.setRepeatMode(ObjectAnimator.REVERSE);
        glowA.setDuration(dur);

        ObjectAnimator glowSx = ObjectAnimator.ofFloat(mGlowView, View.SCALE_X, 0.92f, 1.08f);
        glowSx.setRepeatCount(ObjectAnimator.INFINITE);
        glowSx.setRepeatMode(ObjectAnimator.REVERSE);
        glowSx.setDuration(dur);

        ObjectAnimator glowSy = ObjectAnimator.ofFloat(mGlowView, View.SCALE_Y, 0.92f, 1.08f);
        glowSy.setRepeatCount(ObjectAnimator.INFINITE);
        glowSy.setRepeatMode(ObjectAnimator.REVERSE);
        glowSy.setDuration(dur);

        // Icon 轻微呼吸（更像“开播灯”）
        ObjectAnimator iconSx = ObjectAnimator.ofFloat(mIconView, View.SCALE_X, 0.98f, 1.03f);
        iconSx.setRepeatCount(ObjectAnimator.INFINITE);
        iconSx.setRepeatMode(ObjectAnimator.REVERSE);
        iconSx.setDuration(dur);

        ObjectAnimator iconSy = ObjectAnimator.ofFloat(mIconView, View.SCALE_Y, 0.98f, 1.03f);
        iconSy.setRepeatCount(ObjectAnimator.INFINITE);
        iconSy.setRepeatMode(ObjectAnimator.REVERSE);
        iconSy.setDuration(dur);

        mGlowView.setAlpha(0.22f);
        mPulseAnim = new AnimatorSet();
        mPulseAnim.playTogether(glowA, glowSx, glowSy, iconSx, iconSy);
        mPulseAnim.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (mPulseAnim != null) {
            mPulseAnim.cancel();
            mPulseAnim = null;
        }
    }
}