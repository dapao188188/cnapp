package com.yunbao.live.views;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.TimeInterpolator;
import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Handler;
import android.text.TextPaint;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.TextView;

import com.opensource.svgaplayer.SVGACallback;
import com.opensource.svgaplayer.SVGADrawable;
import com.opensource.svgaplayer.SVGADynamicEntity;
import com.opensource.svgaplayer.SVGAImageView;
import com.opensource.svgaplayer.SVGAParser;
import com.opensource.svgaplayer.SVGAVideoEntity;
import com.yunbao.common.Constants;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.views.AbsViewHolder;
import com.yunbao.live.R;
import com.yunbao.live.bean.LiveChatBean;
import com.yunbao.live.bean.LiveGiftPrizePoolWinBean;
import com.yunbao.live.utils.NumberUtil;

import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Created by cxf on 2019/4/29.
 * 幸运礼物  小奖 -》屏幕左下角飘屏
 */

public class LiveGiftLuckTopViewHolder extends AbsViewHolder {

    private View mRoot;
    private TextView mGiftTip;

    private int mParentWidth;
    private int mDp20;
    private boolean mAnimating;
    private String mTipString;
    private ObjectAnimator mContainerAnimtor1;
    private ObjectAnimator mContainerAnimtor2;
    private ConcurrentLinkedQueue<LiveGiftPrizePoolWinBean> mQueue;
    private Handler mHandler = new Handler();

    public LiveGiftLuckTopViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_gift_luck_anim;
    }

    @Override
    public void init() {
        mQueue = new ConcurrentLinkedQueue<>();
        mTipString = WordUtil.getString(R.string.live_gift_lit_bonus_tip);
        mRoot = findViewById(R.id.root);
        mGiftTip = findViewById(R.id.luck_gift_tip);
        mParentWidth = mParentView.getWidth();
        mDp20 = DpUtil.dp2px(20);
        ViewGroup.LayoutParams params = mRoot.getLayoutParams();
        params.width = mParentWidth ;
        mRoot.requestLayout();
        TimeInterpolator interpolator = new LinearInterpolator();
        mContainerAnimtor1 = ObjectAnimator.ofFloat(mRoot, "translationX", -mParentWidth,mDp20, 0);
        mContainerAnimtor1.setDuration(400);
        mContainerAnimtor1.setInterpolator(interpolator);
        mContainerAnimtor1.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                mHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (mContainerAnimtor2!=null){
                            mContainerAnimtor2.start();
                        }
                    }
                },2500);
            }
        });

        mContainerAnimtor2 = ObjectAnimator.ofFloat(mRoot, "translationX", 0, -mParentWidth);
        mContainerAnimtor2.setDuration(400);
        mContainerAnimtor2.setInterpolator(interpolator);
        mContainerAnimtor2.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                mAnimating = false;
                if (mQueue != null) {
                    LiveGiftPrizePoolWinBean bean = mQueue.poll();
                    if (bean != null) {
                        show(bean);
                    }
                }
            }
        });
    }

    public void show(LiveGiftPrizePoolWinBean bean) {
        if (mAnimating) {
            if (mQueue != null) {
                mQueue.offer(bean);
            }
            return;
        }
        mAnimating = true;

        if (bean.getUsertype() == Constants.SHENMIREN && !SpUtil.getInstance().getIsSuper()) {
            bean.setName("神秘人");
        }

        mGiftTip.setText(String.format(mTipString, bean.getName(), bean.getCoin()));
        mGiftTip.measure(0, 0);
        int parentWidth = mParentView.getWidth();
        if (mParentWidth != parentWidth) {
            mParentWidth = parentWidth;
            ViewGroup.LayoutParams params = mRoot.getLayoutParams();
            params.width = mParentWidth + mDp20;
            mRoot.requestLayout();
            mGiftTip.setTranslationX(mParentWidth);
            mContainerAnimtor1.setFloatValues(mParentWidth, -mDp20);
            mContainerAnimtor2.setFloatValues(-mDp20, -mDp20 - mParentWidth);
        }
        mContainerAnimtor1.start();
    }

    public void clearAnim() {
        if (mContainerAnimtor1 != null) {
            mContainerAnimtor1.cancel();
        }
        if (mContainerAnimtor2 != null) {
            mContainerAnimtor2.cancel();
        }

        if (mQueue != null) {
            mQueue.clear();
        }
    }

    @Override
    public void release() {
        if (mContainerAnimtor1 != null) {
            mContainerAnimtor1.cancel();
            mContainerAnimtor1.removeAllListeners();
            mContainerAnimtor1.removeAllUpdateListeners();
        }
        if (mContainerAnimtor2 != null) {
            mContainerAnimtor2.cancel();
            mContainerAnimtor2.removeAllListeners();
            mContainerAnimtor2.removeAllUpdateListeners();
        }

        if (mQueue != null) {
            mQueue.clear();
        }
        mContainerAnimtor1 = null;
        mContainerAnimtor2 = null;
        mQueue = null;
    }
}