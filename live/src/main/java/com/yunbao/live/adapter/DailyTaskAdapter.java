package com.yunbao.live.adapter;

import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.yunbao.common.Constants;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;
import com.yunbao.live.bean.DailyTaskBean;
import com.yunbao.live.http.LiveHttpUtil;

import java.util.List;

public class DailyTaskAdapter extends RefreshAdapter<DailyTaskBean> {

    private View.OnClickListener mOnClickListener;
    private OnRewardSuccessListener mOnRewardSuccessListener;
    private String mStatus0;
    private String mStatus1;
    private String mStatus2;
    private int mColorMuted;
    private int mColorPrimary;
    private int mColorSecondary;
    private Drawable mBgOutline;
    private Drawable mBgPrimary;
    private Drawable mBgDone;

    public DailyTaskAdapter(Context context, List<DailyTaskBean> list) {
        super(context, list);
        mOnClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int position = (int) v.getTag();
                DailyTaskBean bean = mList.get(position);
                if (bean.getStatus() == 1) {//可领取
                    final int finalPosition = position;
                    final DailyTaskBean finalBean = bean;
                    int actionType = bean.getActionType();
                    HttpCallback cb = new HttpCallback() {
                        @Override
                        public void onSuccess(int code, String msg, String[] info) {
                            if (code == 0) {
                                finalBean.setStatus(2);
                                notifyItemChanged(finalPosition, Constants.PAYLOAD);
                                if (mOnRewardSuccessListener != null) {
                                    mOnRewardSuccessListener.onRewardSuccess(finalBean);
                                }
                            }
                            ToastUtil.show(msg);
                        }
                    };
                    if (actionType == 1) {
                        LiveHttpUtil.incomeTaskClaimDailyTier(bean.getTier(), "", cb);
                    } else if (actionType == 2) {
                        LiveHttpUtil.incomeTaskClaimSignReward("", cb);
                    } else {
                        LiveHttpUtil.dailyTaskReward(bean.getId(), cb);
                    }
                }
            }
        };
        mStatus0 = WordUtil.getString(R.string.daily_task_0);
        mStatus1 = WordUtil.getString(R.string.daily_task_1);
        mStatus2 = WordUtil.getString(R.string.daily_task_2);
        mColorMuted = ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_text_muted);
        mColorPrimary = ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_text_primary);
        mColorSecondary = ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_text_secondary);
        mBgOutline = ContextCompat.getDrawable(mContext, R.drawable.bg_daily_task_btn_outline_cyber);
        mBgPrimary = ContextCompat.getDrawable(mContext, R.drawable.bg_daily_task_btn_primary_cyber);
        mBgDone = ContextCompat.getDrawable(mContext, R.drawable.bg_daily_task_btn_done_cyber);
    }

    public interface OnRewardSuccessListener {
        void onRewardSuccess(DailyTaskBean bean);
    }

    public void setOnRewardSuccessListener(OnRewardSuccessListener listener) {
        mOnRewardSuccessListener = listener;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup viewGroup, int i) {
        return new Vh(mInflater.inflate(R.layout.item_daily_task, viewGroup, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int i) {

    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int i, @NonNull List payloads) {
        Object payload = payloads.size() > 0 ? payloads.get(0) : null;
        ((Vh) vh).setData(mList.get(i), i, payload);
    }

    class Vh extends RecyclerView.ViewHolder {

        TextView mTitle;
        TextView mTip;
        TextView mStatus;

        public Vh(@NonNull View itemView) {
            super(itemView);
            mTitle = itemView.findViewById(R.id.title);
            mTip = itemView.findViewById(R.id.tip);
            mStatus = itemView.findViewById(R.id.btn_status);
            mStatus.setOnClickListener(mOnClickListener);
        }

        void setData(DailyTaskBean bean, int position, Object payload) {
            if (payload == null) {
                mTitle.setText(bean.getTitle());
                mTip.setText(bean.getTip());
                mStatus.setTag(position);
            }
            int status = bean.getStatus();
            if (status == 0) {
                mStatus.setText(mStatus0);
                mStatus.setBackground(mBgOutline);
                mStatus.setTextColor(mColorMuted);
                mStatus.setEnabled(false);
            } else {
                if (status == 1) {
                    mStatus.setText(mStatus1);
                    mStatus.setBackground(mBgPrimary);
                    mStatus.setTextColor(mColorPrimary);
                    mStatus.setEnabled(true);
                } else {
                    mStatus.setText(mStatus2);
                    mStatus.setBackground(mBgDone);
                    mStatus.setTextColor(mColorSecondary);
                    mStatus.setEnabled(false);
                }
            }
        }
    }
}
