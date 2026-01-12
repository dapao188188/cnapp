package com.yunbao.live.views;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import com.opensource.svgaplayer.SVGACallback;
import com.opensource.svgaplayer.SVGADrawable;
import com.opensource.svgaplayer.SVGADynamicEntity;
import com.opensource.svgaplayer.SVGAImageView;
import com.opensource.svgaplayer.SVGAParser;
import com.opensource.svgaplayer.SVGAVideoEntity;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.views.AbsViewHolder;
import com.yunbao.live.R;
import com.yunbao.live.bean.LiveChatBean;
import com.yunbao.live.bean.LiveGiftPrizePoolWinBean;
import com.yunbao.live.utils.NumberUtil;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Created by cxf on 2019/4/30.
 * 直播间幸运礼物中小奖动画
 */

public class LiveGiftSmallPrizeViewHolder extends AbsViewHolder {

    private ImageView mAvatar;
    private TextView mName;
    private TextView mCoin;
    private View mWinView;
    private SVGAImageView mSVGABonus;

    private SVGADrawable mSVGADrawable;
    private ConcurrentLinkedQueue<LiveGiftPrizePoolWinBean> mQueue;

    public LiveGiftSmallPrizeViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_gift_small_prize;
    }

    @Override
    public void init() {
        mAvatar = findViewById(R.id.avatar);
        mName = findViewById(R.id.name);
        mCoin = findViewById(R.id.coin);
        mWinView = findViewById(R.id.win_view);
        mSVGABonus = findViewById(R.id.svga_bonus);
        mQueue = new ConcurrentLinkedQueue<>();
    }

    public void show(LiveGiftPrizePoolWinBean bean) {
        if (mWinView == null) {
            return;
        }

        if (mSVGABonus != null && mSVGABonus.isAnimating()) {
            if (mQueue != null) {
                mQueue.offer(bean);
            }
            return;
        }
        if (mAvatar != null) {
            ImgLoader.display(mContext, bean.getAvatar(), mAvatar);
        }
        if (mName != null) {
            mName.setText(bean.getName());
        }
        if (mCoin != null) {
            mCoin.setText(bean.getCoin());
        }
        if (mWinView.getVisibility() != View.VISIBLE) {
            mWinView.setVisibility(View.VISIBLE);
        }
        if (mSVGADrawable == null) {
            SVGAParser.Companion.shareParser().decodeFromAssets("", new SVGAParser.ParseCompletion() {
                @Override
                public void onComplete(SVGAVideoEntity svgaVideoEntity) {
                    SVGADynamicEntity dynamicEntity = new SVGADynamicEntity();
                    mSVGADrawable = new SVGADrawable(svgaVideoEntity, dynamicEntity);

                    TextPaint textPaint = new TextPaint();
                    textPaint.setTypeface(Typeface.DEFAULT_BOLD);
                    textPaint.setTextScaleX(1.1f);

                    textPaint.setColor(mContext.getResources().getColor(R.color.yellow));
                    textPaint.setStyle(Paint.Style.FILL);
                    textPaint.setTextAlign(Paint.Align.CENTER);
                    textPaint.setTextSize(40);
                    if (bean.getUsertype() == LiveChatBean.SHENMIREN70 && !SpUtil.getInstance().getIsSuper()) {
                        dynamicEntity.setDynamicText(mContext.getResources().getString(R.string.mysterious_man) +" 喜获"+ NumberUtil.formatNumber1(bean.getCoin())+"钻石！" , textPaint, "content");
                    }else {
                        dynamicEntity.setDynamicText(bean.getName() + " 喜获" + NumberUtil.formatNumber1(bean.getCoin()) + "钻石！", textPaint, "content");
                    }

                    startSVGAAnimation();
                }

                @Override
                public void onError() {

                }
            }, null);
            mSVGABonus.setCallback(new SVGACallback() {
                @Override
                public void onPause() {

                }

                @Override
                public void onFinished() {
                    stopSVGAAnimation();
                    if (mQueue == null) {
                        return;
                    }
                    LiveGiftPrizePoolWinBean bean = mQueue.poll();
                    if (bean != null) {
                        show(bean);
                    } else {
                        if (mWinView != null && mWinView.getVisibility() == View.VISIBLE) {
                            mWinView.setVisibility(View.INVISIBLE);
                        }
                    }
                }

                @Override
                public void onRepeat() {

                }

                @Override
                public void onStep(int i, double v) {

                }
            });
        } else {
            startSVGAAnimation();
        }
    }

    private void startSVGAAnimation() {
        if (mSVGADrawable != null) {
            mSVGABonus.setImageDrawable(mSVGADrawable);
            mSVGABonus.setLoops(1);
            mSVGABonus.startAnimation();
        }
    }

    private void stopSVGAAnimation() {
        if (mSVGADrawable != null) {
            mSVGABonus.stopAnimation();
            mSVGABonus.clearAnimation();
        }
    }

    public void clearAnim() {
        if (mQueue != null) {
            mQueue.clear();
        }
        if (mWinView != null) {
            mWinView.clearAnimation();
            if (mWinView.getVisibility() == View.VISIBLE) {
                mWinView.setVisibility(View.INVISIBLE);
            }
        }
    }

    public void release() {
        if (mQueue != null) {
            mQueue.clear();
            mQueue = null;
        }
        if (mWinView != null) {
            mWinView.clearAnimation();
        }
        stopSVGAAnimation();
        mSVGADrawable = null;
    }
}
