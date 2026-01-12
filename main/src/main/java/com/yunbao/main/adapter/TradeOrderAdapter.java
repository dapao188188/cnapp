package com.yunbao.main.adapter;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.main.R;
import com.yunbao.main.bean.TradeOrderBean;

/**
 * 交易大厅：订单列表（我的订单）
 */
public class TradeOrderAdapter extends RefreshAdapter<TradeOrderBean> {

    private View.OnClickListener mOnClickListener;

    public TradeOrderAdapter(Context context) {
        super(context);
        mOnClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!canClick()) {
                    return;
                }
                Object tag = v.getTag();
                if (tag instanceof TradeOrderBean && mOnItemClickListener != null) {
                    mOnItemClickListener.onItemClick((TradeOrderBean) tag, 0);
                }
            }
        };
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_trade_order, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position));
    }

    class Vh extends RecyclerView.ViewHolder {
        TextView mTitle;
        TextView mSub;
        TextView mStatus;

        public Vh(View itemView) {
            super(itemView);
            mTitle = itemView.findViewById(R.id.title);
            mSub = itemView.findViewById(R.id.sub);
            mStatus = itemView.findViewById(R.id.status);
            itemView.setOnClickListener(mOnClickListener);
        }

        void setData(TradeOrderBean b) {
            itemView.setTag(b);
            if (b == null) return;
            String type = b.getType();
            String title = "订单#" + safe(b.getId());
            if ("votes".equals(type)) {
                title = "云票订单#" + safe(b.getId());
            } else if ("gift".equals(type)) {
                title = "礼物订单#" + safe(b.getId());
            }
            mTitle.setText(title);
            String status = safe(b.getStatus());
            if (TextUtils.isEmpty(status)) status = "-";

            // 状态展示 + 倒计时（WAIT_SELLER_CONFIRM）
            long now = System.currentTimeMillis() / 1000;
            long reservedUntil = b.getReserved_until();
            long leftSec = reservedUntil > 0 ? (reservedUntil - now) : 0;
            if (leftSec < 0) leftSec = 0;
            String left = leftSec > 0 ? formatLeft(leftSec) : "00:00";

            boolean isWait = "WAIT_SELLER_CONFIRM".equals(status);
            boolean isDispute = "DISPUTE".equals(status);

            String statusLabel = mapStatus(status);
            if (isWait) {
                mSub.setText("￥" + b.getPrice() + "  ·  剩余 " + left);
            } else {
                mSub.setText("￥" + b.getPrice() + "  ·  " + statusLabel);
            }

            if (mStatus != null) {
                String pill = statusLabel;
                if (isWait) {
                    pill = statusLabel + " " + left;
                }
                mStatus.setText(pill);
                int color = androidx.core.content.ContextCompat.getColor(
                        mContext,
                        (isWait || isDispute) ? com.yunbao.common.R.color.cyber_dialog_accent : com.yunbao.common.R.color.cyber_dialog_text_secondary
                );
                mStatus.setTextColor(color);
            }
        }

        private String safe(String s) {
            return s == null ? "" : s;
        }

        private String mapStatus(String st) {
            if ("WAIT_SELLER_CONFIRM".equals(st)) return "待确认";
            if ("SUCCESS".equals(st)) return "已成交";
            if ("CANCELLED".equals(st)) return "已取消";
            if ("EXPIRED".equals(st)) return "已超时";
            if ("DISPUTE".equals(st)) return "纠纷中";
            return st;
        }

        private String formatLeft(long sec) {
            long m = sec / 60;
            long s = sec % 60;
            return String.format("%02d:%02d", m, s);
        }
    }
}


