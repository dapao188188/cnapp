package com.yunbao.main.adapter;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.yunbao.main.R;
import com.yunbao.main.bean.TradeGiftSelectItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 礼物多选（加减数量）
 */
public class TradeGiftSelectAdapter extends RecyclerView.Adapter<TradeGiftSelectAdapter.Vh> {

    private final Context mContext;
    private final List<TradeGiftSelectItem> mList = new ArrayList<>();

    public TradeGiftSelectAdapter(Context context) {
        mContext = context;
    }

    public void setList(List<TradeGiftSelectItem> list) {
        mList.clear();
        if (list != null) {
            mList.addAll(list);
        }
        notifyDataSetChanged();
    }

    public List<TradeGiftSelectItem> getList() {
        return mList;
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(android.view.LayoutInflater.from(mContext).inflate(R.layout.item_trade_gift_select, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh holder, int position) {
        holder.setData(mList.get(position));
    }

    @Override
    public int getItemCount() {
        return mList.size();
    }

    class Vh extends RecyclerView.ViewHolder {
        TextView mName;
        TextView mStock;
        TextView mMinus;
        TextView mPlus;
        TextView mCount;

        TradeGiftSelectItem mItem;

        public Vh(@NonNull View itemView) {
            super(itemView);
            mName = itemView.findViewById(R.id.name);
            mStock = itemView.findViewById(R.id.stock);
            mMinus = itemView.findViewById(R.id.btn_minus);
            mPlus = itemView.findViewById(R.id.btn_plus);
            mCount = itemView.findViewById(R.id.count);
            if (mMinus != null) {
                mMinus.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (mItem == null) return;
                        int cur = mItem.getSelected();
                        if (cur > 0) {
                            mItem.setSelected(cur - 1);
                            updateCount();
                        }
                    }
                });
            }
            if (mPlus != null) {
                mPlus.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (mItem == null) return;
                        int stock = mItem.getStock();
                        int cur = mItem.getSelected();
                        if (cur < stock) {
                            mItem.setSelected(cur + 1);
                            updateCount();
                        }
                    }
                });
            }
        }

        void setData(TradeGiftSelectItem item) {
            mItem = item;
            String name = item != null && item.getGift() != null ? item.getGift().getNameTrans() : "";
            if (mName != null) mName.setText(name);
            if (mStock != null) mStock.setText("可用：" + (item != null ? item.getStock() : 0));
            updateCount();
        }

        void updateCount() {
            if (mCount != null) {
                mCount.setText(String.valueOf(mItem != null ? mItem.getSelected() : 0));
            }
        }
    }
}


