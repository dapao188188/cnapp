package com.yunbao.main.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.main.R;
import com.yunbao.main.bean.ExchangeRecordBean;

/**
 * 兑换记录适配器
 */
public class ExchangeRecordAdapter extends RefreshAdapter<ExchangeRecordBean> {

    public ExchangeRecordAdapter(Context context) {
        super(context);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.adpter_item_cloud_ticket_income, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ((ExchangeRecordAdapter.Vh) holder).setData(mList.get(position), position);
    }

    class Vh extends RecyclerView.ViewHolder {

        TextView content1;
        TextView content2;
        TextView content3;

        public Vh(View itemView) {
            super(itemView);
            content1 = itemView.findViewById(R.id.content1);
            content2 = itemView.findViewById(R.id.content2);
            content3 = itemView.findViewById(R.id.content3);
        }

        @SuppressLint("SetTextI18n")
        void setData(ExchangeRecordBean bean, int position) {
            content1.setText(bean.getAddtime());
            content2.setText(bean.getVotes());
            content3.setText(bean.getCoin());
        }
    }
}
