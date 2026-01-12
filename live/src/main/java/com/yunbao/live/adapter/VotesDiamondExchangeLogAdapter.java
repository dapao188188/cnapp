package com.yunbao.live.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.live.R;
import com.yunbao.live.bean.VotesDiamondExchangeLogBean;

/**
 * 云票 -> 钻石 兑换记录适配器
 */
public class VotesDiamondExchangeLogAdapter extends RefreshAdapter<VotesDiamondExchangeLogBean> {

    public VotesDiamondExchangeLogAdapter(Context context) {
        super(context);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_votes_diamond_exchange_log, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ((Vh) holder).setData(mList.get(position));
    }

    static class Vh extends RecyclerView.ViewHolder {

        private final TextView tvTime;
        private final TextView tvTo;
        private final TextView tvVotes;
        private final TextView tvDiamond;

        public Vh(View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvTo = itemView.findViewById(R.id.tv_to);
            tvVotes = itemView.findViewById(R.id.tv_votes);
            tvDiamond = itemView.findViewById(R.id.tv_diamond);
        }

        @SuppressLint("SetTextI18n")
        void setData(VotesDiamondExchangeLogBean bean) {
            if (bean == null) {
                return;
            }
            tvTime.setText(bean.getAddtime());
            String toName = bean.getTo_name();
            String toUid = bean.getTo_uid();
            if (toName == null) toName = "";
            if (toUid == null) toUid = "";
            tvTo.setText("收款人：" + toName + (toUid.length() > 0 ? ("(ID:" + toUid + ")") : ""));
            tvVotes.setText("云票：" + StringUtil.formatVotes(bean.getVotes_net()));
            tvDiamond.setText("钻石：" + (bean.getDiamond_to_user() == null ? "0" : bean.getDiamond_to_user()));
        }
    }
}


