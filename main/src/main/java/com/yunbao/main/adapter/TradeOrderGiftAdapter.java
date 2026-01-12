package com.yunbao.main.adapter;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.yunbao.main.R;
import com.yunbao.main.bean.TradeGiftItemBean;

import java.util.ArrayList;
import java.util.List;

/**
 * 订单详情：礼物明细列表
 */
public class TradeOrderGiftAdapter extends RecyclerView.Adapter<TradeOrderGiftAdapter.Vh> {

    private final LayoutInflater mInflater;
    private final List<TradeGiftItemBean> mList = new ArrayList<>();

    public TradeOrderGiftAdapter(Context context) {
        mInflater = LayoutInflater.from(context);
    }

    public void setList(List<TradeGiftItemBean> list) {
        mList.clear();
        if (list != null) {
            mList.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_trade_order_gift, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh holder, int position) {
        holder.setData(mList.get(position));
    }

    @Override
    public int getItemCount() {
        return mList.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        TextView mName;
        TextView mNums;

        public Vh(@NonNull View itemView) {
            super(itemView);
            mName = itemView.findViewById(R.id.name);
            mNums = itemView.findViewById(R.id.nums);
        }

        void setData(TradeGiftItemBean b) {
            if (b == null) return;
            if (mName != null) mName.setText(b.getGiftname());
            if (mNums != null) mNums.setText("x" + b.getNums());
        }
    }
}


