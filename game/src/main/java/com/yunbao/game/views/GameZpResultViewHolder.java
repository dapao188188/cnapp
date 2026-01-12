package com.yunbao.game.views;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Animation;
import android.view.animation.Interpolator;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;

import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.views.AbsViewHolder;
import com.yunbao.game.R;
import com.yunbao.game.util.GameIconUtil;
import android.app.ActivityManager;

/**
 * Created by cxf on 2018/11/4.
 * 转盘游戏 显示游戏结果的弹窗
 */

public class GameZpResultViewHolder extends AbsViewHolder {

    private ImageView mImg;
    private View mFlash;
    private ObjectAnimator mShowAnim;
    private ObjectAnimator mHideAnim;
    private ObjectAnimator mFlashRotateAnim;
    private boolean mLowEndDevice;

    public GameZpResultViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.game_view_zp_result;
    }

    @Override
    public void init() {
        mImg = (ImageView) findViewById(R.id.img);
        mFlash = findViewById(R.id.flash);
        mLowEndDevice = isLowEndDevice(mContext);
        mFlashRotateAnim = ObjectAnimator.ofFloat(mFlash, "rotation", 0f, 359f);
        mFlashRotateAnim.setDuration(mLowEndDevice ? 8000 : 5000);
        mFlashRotateAnim.setRepeatCount(-1);
        mFlashRotateAnim.setInterpolator(new LinearInterpolator());
        int y = mParentView.getHeight() / 2 + DpUtil.dp2px(100);
        mContentView.setTranslationY(y);
        Interpolator interpolator = new AccelerateDecelerateInterpolator();
        mShowAnim = ObjectAnimator.ofFloat(mContentView, "translationY", y, 0);
        mShowAnim.setDuration(500);
        mShowAnim.setInterpolator(interpolator);
        mShowAnim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (mFlash != null) {
                    // 低端机降级：不做闪光旋转（减少持续动画）
                    if (!mLowEndDevice && mFlashRotateAnim != null) {
                        mFlash.setLayerType(View.LAYER_TYPE_HARDWARE, null);
                        mFlashRotateAnim.start();
                    }
                }
            }
        });
        mHideAnim = ObjectAnimator.ofFloat(mContentView, "translationY", 0, y);
        mHideAnim.setDuration(500);
        mHideAnim.setInterpolator(interpolator);
    }

    public void show() {
        if (mShowAnim != null) {
            mShowAnim.start();
        }
    }

    public void hide() {
        if (mFlash != null) {
            if (mFlashRotateAnim != null) {
                mFlashRotateAnim.cancel();
            }
            mFlash.setRotation(0f);
            mFlash.setLayerType(View.LAYER_TYPE_NONE, null);
        }
        if (mHideAnim != null) {
            mHideAnim.start();
        }
    }

    public void setData(int index) {
        mImg.setImageResource(GameIconUtil.getLuckPanResult(index));
    }

    public void release() {
        if (mFlash != null) {
            if (mFlashRotateAnim != null) {
                mFlashRotateAnim.cancel();
            }
            mFlash.setLayerType(View.LAYER_TYPE_NONE, null);
        }
        if (mShowAnim != null) {
            mShowAnim.cancel();
        }
        if (mHideAnim != null) {
            mHideAnim.cancel();
        }
    }

    private static boolean isLowEndDevice(Context context) {
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null && am.isLowRamDevice()) {
                return true;
            }
        } catch (Throwable ignore) {
        }
        return false;
    }
}
