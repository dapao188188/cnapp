package com.yunbao.live.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.live.R;
import com.yunbao.live.bean.VotesDiamondExchangeReceiveLogBean;

/**
 * 普通用户：收到的云票 -> 钻石 兑换记录适配器
 */
public class VotesDiamondExchangeReceiveLogAdapter extends RefreshAdapter<VotesDiamondExchangeReceiveLogBean> {

    public VotesDiamondExchangeReceiveLogAdapter(Context context) {
        super(context);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_votes_diamond_exchange_receive_log, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ((Vh) holder).setData(mList.get(position));
    }

    static class Vh extends RecyclerView.ViewHolder {

        private final TextView tvTime;
        private final TextView tvAnchor;
        private final TextView tvDiamond;

        public Vh(View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvAnchor = itemView.findViewById(R.id.tv_anchor);
            tvDiamond = itemView.findViewById(R.id.tv_diamond);
        }

        @SuppressLint("SetTextI18n")
        void setData(VotesDiamondExchangeReceiveLogBean bean) {
            if (bean == null) {
                return;
            }
            tvTime.setText(bean.getAddtime());
            String name = bean.getAnchor_name();
            String uid = bean.getAnchor_uid();
            if (name == null) name = "";
            if (uid == null) uid = "";
            tvAnchor.setText("主播：" + name + (uid.length() > 0 ? ("(ID:" + uid + ")") : ""));
            tvDiamond.setText("钻石：" + (bean.getDiamond_to_user() == null ? "0" : bean.getDiamond_to_user()));
        }
    }
}



