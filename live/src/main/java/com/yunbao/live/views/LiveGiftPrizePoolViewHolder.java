package com.yunbao.live.views;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.media.MediaPlayer;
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
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.views.AbsViewHolder;
import com.yunbao.im.utils.VoiceMediaPlayerUtil;
import com.yunbao.live.R;
import com.yunbao.live.bean.LiveChatBean;
import com.yunbao.live.bean.LiveLuckGiftWinBean;
import com.yunbao.live.utils.NumberUtil;
import java.io.IOException;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Created by cxf on 2019/4/30.
 * 直播间奖池子动画
 */

public class LiveGiftPrizePoolViewHolder extends AbsViewHolder {

    private View mMeteor;//流星
    private ImageView mAvatar;
    private TextView mName;
    private TextView mCoin;
    private View mWinView;
    private View mGuang;
    private SVGAImageView mSvgaBonus;
    private MediaPlayer mediaPlayer2;

    private int mDp120;
    private ConcurrentLinkedQueue<LiveLuckGiftWinBean> mQueue;
    private VoiceMediaPlayerUtil mVoiceMediaPlayerUtil;

    public LiveGiftPrizePoolViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_gift_prize_pool_1;
    }

    @Override
    public void init() {
        mDp120 = DpUtil.dp2px(120);
        mMeteor = findViewById(R.id.meteor);
        mAvatar = (ImageView) findViewById(R.id.avatar);
        mName = (TextView) findViewById(R.id.name);
        mCoin = (TextView) findViewById(R.id.coin);
        mGuang = findViewById(R.id.guang);
        mWinView = findViewById(R.id.win_view);
        mSvgaBonus = findViewById(R.id.svga_bonus);
        mQueue = new ConcurrentLinkedQueue<>();
    }

    public static String formatNumber1( String num ){
        num = num.replaceAll(",", ""); // 去掉所有逗号
        java.text.DecimalFormat df = new java.text.DecimalFormat("###,###,###,###");
        return df.format( num );
    }

    public void show(LiveLuckGiftWinBean bean) {
        if (mWinView == null) {
            return;
        }

        if (mSvgaBonus != null && mSvgaBonus.isAnimating()) {
            if (mQueue != null) {
                mQueue.offer(bean);
            }
            return;
        }
        if (mAvatar != null) {
            ImgLoader.display(mContext, bean.getAvatar(), mAvatar);
        }
        if (mName != null) {
            mName.setText(bean.getUserNiceName());
        }
        if (mCoin != null) {
            mCoin.setText(bean.getLuckcoin());
        }
        if (mWinView.getVisibility() != View.VISIBLE) {
            mWinView.setVisibility(View.VISIBLE);
        }

        SVGAParser.Companion.shareParser().decodeFromAssets("bonus_final.svga", new SVGAParser.ParseCompletion() {
            @Override
            public void onComplete(SVGAVideoEntity mSVGAVideoEntity) {
                try {
                    if (SpUtil.getInstance().isImMsgRingOpen()){
                        AssetFileDescriptor fd = null;
                        fd = mContext.getAssets().openFd("hali.mp3");
                        if (mediaPlayer2 != null) {
                            mediaPlayer2.release();
                            mediaPlayer2 = null;
                        }
                        mediaPlayer2 = new MediaPlayer();
                        mediaPlayer2.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
                        mediaPlayer2.prepare();
                        mediaPlayer2.start();
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }

                SVGADynamicEntity dynamicEntity = new SVGADynamicEntity();
                TextPaint textPaint = new TextPaint();
                textPaint.setTypeface(Typeface.DEFAULT_BOLD);
                textPaint.setTextScaleX(1.1f);

                textPaint.setColor(mContext.getResources().getColor(R.color.yellow));
                textPaint.setStyle(Paint.Style.FILL);
                textPaint.setTextAlign(Paint.Align.CENTER);
                textPaint.setTextSize(40);
                if (bean.getUsertype() == LiveChatBean.SHENMIREN70 && !SpUtil.getInstance().getIsSuper()) {
                    dynamicEntity.setDynamicText(mContext.getResources().getString(R.string.mysterious_man) +" 喜获"+ NumberUtil.formatNumber1(bean.getLuckcoin())+"钻石！" , textPaint, "content");
                }else {
                    dynamicEntity.setDynamicText(bean.getUserNiceName() + " 喜获" + NumberUtil.formatNumber1(bean.getLuckcoin()) + "钻石！", textPaint, "content");
                }

                SVGADrawable drawable = new SVGADrawable(mSVGAVideoEntity, dynamicEntity);
                mSvgaBonus.stopAnimation();
                mSvgaBonus.clearAnimation();
                mSvgaBonus.setImageDrawable(drawable);
                mSvgaBonus.setLoops(1);
                mSvgaBonus.startAnimation();
            }

            @Override
            public void onError() {
                //ToastUtil.show("哈利路亚播放失败");
            }
        }, null);

        mSvgaBonus.setCallback(new SVGACallback() {
            @Override
            public void onPause() {

            }

            @Override
            public void onFinished() {
                mSvgaBonus.clear();
                mSvgaBonus.stopAnimation();
                mSvgaBonus.clearAnimation();
                if (mQueue == null) {
                    return;
                }
                LiveLuckGiftWinBean bean = mQueue.poll();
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
    }

    public void clearAnim() {
        if (mQueue != null) {
            mQueue.clear();
        }

        if (mGuang != null) {
            mGuang.clearAnimation();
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
        if (mGuang != null) {
            mGuang.clearAnimation();
        }
        if (mWinView != null) {
            mWinView.clearAnimation();
        }
    }
}
