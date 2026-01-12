package com.yunbao.main.views;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.main.R;
import com.yunbao.main.bean.MyLevelIndexData;
import com.yunbao.main.utils.MyLevelDataRepo;

public class MyLevelTabViewHolder extends AbsCommonViewHolder {

    private final boolean mAnchor;

    private ImageView mAvatar;
    private TextView mLvChip;
    private TextView mTvTotal;
    private TextView mTvDiff;
    private TextView mTvLeft;
    private TextView mTvRight;
    private ProgressBar mProgress;

    private ImageView mPerk1Icon;
    private TextView mPerk1Text;
    private ImageView mPerk2Icon;
    private TextView mPerk2Text;

    private ImageView mUp1Icon;
    private TextView mUp1Text;
    private ImageView mUp2Icon;
    private TextView mUp2Text;

    private MyLevelIndexData mData;

    public MyLevelTabViewHolder(Context context, ViewGroup parentView, boolean anchor) {
        super(context, parentView, anchor);
        mAnchor = anchor;
    }

    @Override
    protected void processArguments(Object... args) {
        // no-op
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_my_level_tab;
    }

    @Override
    public void init() {
        mAvatar = findViewById(R.id.avatar);
        mLvChip = findViewById(R.id.tv_level);
        mTvTotal = findViewById(R.id.tv_total);
        mTvDiff = findViewById(R.id.tv_diff);
        mTvLeft = findViewById(R.id.tv_left);
        mTvRight = findViewById(R.id.tv_right);
        mProgress = findViewById(R.id.progress);

        mPerk1Icon = findViewById(R.id.perk1_icon);
        mPerk1Text = findViewById(R.id.perk1_text);
        mPerk2Icon = findViewById(R.id.perk2_icon);
        mPerk2Text = findViewById(R.id.perk2_text);

        mUp1Icon = findViewById(R.id.up1_icon);
        mUp1Text = findViewById(R.id.up1_text);
        mUp2Icon = findViewById(R.id.up2_icon);
        mUp2Text = findViewById(R.id.up2_text);

        // 静态文案 & 图标（纯原生，不依赖H5）
        if (mAnchor) {
            mPerk1Icon.setImageResource(R.drawable.ic_level_badge);
            mPerk1Text.setText(R.string.level_perk_anchor_1);
            mPerk2Icon.setImageResource(R.drawable.ic_level_identity);
            mPerk2Text.setText(R.string.level_perk_anchor_2);
            mUp1Icon.setImageResource(R.drawable.ic_level_gift);
            mUp1Text.setText(R.string.level_up_anchor_1);
            mUp2Icon.setImageResource(R.drawable.ic_level_shop);
            mUp2Text.setText(R.string.level_up_anchor_2);
        } else {
            mPerk1Icon.setImageResource(R.drawable.ic_level_trophy);
            mPerk1Text.setText(R.string.level_perk_user_1);
            mPerk2Icon.setImageResource(R.drawable.ic_level_badge);
            mPerk2Text.setText(R.string.level_perk_user_2);
            mUp1Icon.setImageResource(R.drawable.ic_level_gift);
            mUp1Text.setText(R.string.level_up_user_1);
            mUp2Icon.setImageResource(R.drawable.ic_level_shop);
            mUp2Text.setText(R.string.level_up_user_2);
        }
    }

    @Override
    public void loadData() {
        if (!isFirstLoadData()) return;
        MyLevelDataRepo.load(new MyLevelDataRepo.Callback() {
            @Override
            public void onResult(MyLevelIndexData data) {
                mData = data;
                bind();
            }
        });
    }

    private void bind() {
        if (mData == null) return;
        if (!TextUtils.isEmpty(mData.avatar)) {
            ImgLoader.displayAvatar(mContext, mData.avatar, mAvatar);
        }

        if (mAnchor) {
            mLvChip.setText("Lv." + mData.anchorLevelId);
            mTvTotal.setText(mContext.getString(R.string.level_total_format, mData.anchorTotal));
            if (mData.anchorMax) {
                mTvDiff.setText(R.string.level_max_tip);
                mTvRight.setText("Lv.Max");
            } else {
                mTvDiff.setText(mContext.getString(R.string.level_diff_format, mData.anchorDiff));
                mTvRight.setText("Lv." + (mData.anchorLevelId + 1));
            }
            mTvLeft.setText("Lv." + mData.anchorLevelId);
            mProgress.setMax(100);
            mProgress.setProgress(mData.anchorProgress);
        } else {
            mLvChip.setText("Lv." + mData.userLevelId);
            mTvTotal.setText(mContext.getString(R.string.level_total_format, mData.userTotal));
            if (mData.userMax) {
                mTvDiff.setText(R.string.level_max_tip);
                mTvRight.setText("Lv.Max");
            } else {
                mTvDiff.setText(mContext.getString(R.string.level_diff_format, mData.userDiff));
                mTvRight.setText("Lv." + (mData.userLevelId + 1));
            }
            mTvLeft.setText("Lv." + mData.userLevelId);
            mProgress.setMax(100);
            mProgress.setProgress(mData.userProgress);
        }
    }
}


