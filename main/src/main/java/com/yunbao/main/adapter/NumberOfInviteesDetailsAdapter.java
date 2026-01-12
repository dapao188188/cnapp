package com.yunbao.main.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.main.bean.NumberOfInvitees;
import com.yunbao.main.http.MainHttpUtil;
import com.yunbao.main.R;

/**
 * Created by cxf on 2019/8/27.
 * 受邀人数适配器
 */

public class NumberOfInviteesDetailsAdapter extends RefreshAdapter<NumberOfInvitees> {

    public NumberOfInviteesDetailsAdapter(Context context) {
        super(context);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.adapter_item_number_of_invitees_details, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position), position);
    }

    class Vh extends RecyclerView.ViewHolder {

        TextView mTvTime;
        TextView mTvMeta;
        TextView mTvCount;
        TextView mTvStatus;

        public Vh(View itemView) {
            super(itemView);
            mTvTime = itemView.findViewById(R.id.tv_time);
            mTvMeta = itemView.findViewById(R.id.tv_meta);
            mTvCount = itemView.findViewById(R.id.tv_count);
            mTvStatus = itemView.findViewById(R.id.tv_status);
        }

        @SuppressLint("SetTextI18n")
        void setData(NumberOfInvitees bean, int position) {
            String date = bean.getDate();
            if (date == null || date.length() == 0) {
                mTvTime.setVisibility(View.GONE);
            } else {
                mTvTime.setVisibility(View.VISIBLE);
                mTvTime.setText(date);
            }

            mTvCount.setText("+" + bean.getCoin());

            String meta = WordUtil.getString(R.string.register_user) + ": " + bean.getRegister_num()
                    + "  ·  "
                    + WordUtil.getString(R.string.effective_recharge_user) + ": " + bean.getUseless_num();
            mTvMeta.setText(meta);

            if (bean.getStatus() == 0) {
                mTvStatus.setVisibility(View.VISIBLE);
                mTvStatus.setText(WordUtil.getString(R.string.unclaimed));
                mTvStatus.setEnabled(true);
                mTvStatus.setBackgroundResource(com.yunbao.common.R.drawable.bg_cyber_primary_btn);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    mTvStatus.setTextColor(mContext.getColor(com.yunbao.common.R.color.cyber_dialog_text_primary));
                } else {
                    mTvStatus.setTextColor(mContext.getResources().getColor(com.yunbao.common.R.color.cyber_dialog_text_primary));
                }
                mTvStatus.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        MainHttpUtil.lingQuCoin(bean.getId(), new HttpCallback() {
                            @Override
                            public void onSuccess(int code, String msg, String[] info) {
                                ToastUtil.show(msg);
                                if (code == 0) {
                                    bean.setStatus(1);
                                    notifyItemChanged(position);
                                }
                            }
                        });
                    }
                });
            } else {
                mTvStatus.setVisibility(View.VISIBLE);
                mTvStatus.setEnabled(false);
                mTvStatus.setText(WordUtil.getString(R.string.received));
                mTvStatus.setBackgroundResource(com.yunbao.common.R.drawable.bg_cyber_pill_outline);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    mTvStatus.setTextColor(mContext.getColor(com.yunbao.common.R.color.cyber_dialog_text_secondary));
                } else {
                    mTvStatus.setTextColor(mContext.getResources().getColor(com.yunbao.common.R.color.cyber_dialog_text_secondary));
                }
                mTvStatus.setOnClickListener(null);
            }
            //ImgLoader.display(mContext, bean.getThumb(), mIcon);
        }
    }

}