package com.yunbao.live.views;

import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.yunbao.common.activity.AbsActivity;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.activity.LiveAnchorActivity;

/**
 * Created by cxf on 2018/10/9.
 * 主播直播间逻辑btn_function
 */

public class LiveVoiceAnchorViewHolder extends AbsLiveViewHolder {

    private ImageView mBtnFunction;
    private ImageView mBtnMic;
//    private Drawable mDrawable0;
//    private Drawable mDrawable1;
    private View mApplyUpMicTip;


    public LiveVoiceAnchorViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_live_anchor_voice;
    }

    @Override
    public void init() {
        super.init();
//        mDrawable0 = ContextCompat.getDrawable(mContext, R.mipmap.icon_live_func_0);
//        mDrawable1 = ContextCompat.getDrawable(mContext, R.mipmap.icon_live_func_1);
        mBtnFunction = (ImageView) findViewById(R.id.btn_function);
//        mBtnFunction.setImageDrawable(mDrawable0);
        mBtnFunction.setOnClickListener(this);
        findViewById(R.id.btn_gift).setOnClickListener(this);
        // 背包按钮已删除

        // 主播闭麦按钮（语音聊天室也需要）
        mBtnMic = (ImageView) findViewById(R.id.btn_mic);
        if (mBtnMic != null) {
            mBtnMic.setOnClickListener(this);
            boolean muted = ((LiveAnchorActivity) mContext).isAnchorMicMuted();
            mBtnMic.setImageResource(muted ? R.drawable.ic_live_mic_off : R.drawable.ic_live_mic_on);
        }

        // 语音房主播端：不需要“申请上麦”，直接隐藏
        View btnMicApply = findViewById(R.id.btn_mic_apply);
        if (btnMicApply != null) {
            btnMicApply.setVisibility(View.GONE);
        } else {
            // safety
        }
        if (btnMicApply != null) {
            btnMicApply.setOnClickListener(this);
        }
        findViewById(R.id.btn_mic_control).setOnClickListener(this);
        mApplyUpMicTip = findViewById(R.id.tip_mic_apply);
        if (mApplyUpMicTip != null) {
            mApplyUpMicTip.setVisibility(View.GONE);
        }
    }

    @Override
    public void onClick(View v) {
        if (!canClick()) {
            return;
        }
        super.onClick(v);
        int i = v.getId();
        if (i == R.id.btn_function) {
            if (!((AbsActivity) mContext).checkLogin()) {
                return;
            }
            showFunctionDialog();
        } else if (i == R.id.btn_mic) {
            boolean muted = ((LiveAnchorActivity) mContext).toggleAnchorMicMuted();
            if (mBtnMic != null) {
                mBtnMic.setImageResource(muted ? R.drawable.ic_live_mic_off : R.drawable.ic_live_mic_on);
            }
        } else if (i == R.id.btn_gift) {
            if (!((AbsActivity) mContext).checkLogin()) {
                return;
            }
            ((LiveActivity) mContext).openGiftWindow();
        } else if (i == R.id.btn_mic_apply) {
            if (!((AbsActivity) mContext).checkLogin()) {
                return;
            }
            ((LiveActivity) mContext).voiceApplyUpMic();
            setApplyUpMicTipShow(false);
        } else if (i == R.id.btn_mic_control) {
            if (!((AbsActivity) mContext).checkLogin()) {
                return;
            }
            ((LiveAnchorActivity) mContext).controlMic();
        }


    }


    /**
     * 显示功能弹窗
     */
    private void showFunctionDialog() {
//        if (mBtnFunction != null) {
//            mBtnFunction.setImageDrawable(mDrawable1);
//        }
        ((LiveAnchorActivity) mContext).showFunctionDialog();
    }

    /**
     * 设置功能按钮变暗
     */
    public void setBtnFunctionDark() {
//        if (mBtnFunction != null) {
//            mBtnFunction.setImageDrawable(mDrawable0);
//        }
    }

    /**
     * 显示或隐藏 上麦申请的红点提示
     */
    public void setApplyUpMicTipShow(boolean show) {
        if (mApplyUpMicTip != null) {
            // 语音房主播端已隐藏“申请上麦”，红点也不再展示
            if (mApplyUpMicTip.getVisibility() != View.GONE) {
                mApplyUpMicTip.setVisibility(View.GONE);
            }
        }
    }

}
