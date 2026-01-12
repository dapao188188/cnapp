package com.yunbao.live.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.live.R;

import java.util.ArrayList;
import java.util.List;

public class ExchangePackageAdapter extends RecyclerView.Adapter<ExchangePackageAdapter.Vh> {

    public static class ExchangePackage {
        public final int votes;
        public final int diamond;
        public boolean selected;

        public ExchangePackage(int votes, int diamond) {
            this.votes = votes;
            this.diamond = diamond;
        }
    }

    private final LayoutInflater mInflater;
    private final List<ExchangePackage> mList;
    private OnItemClickListener mOnItemClickListener;

    public ExchangePackageAdapter(Context context) {
        mInflater = LayoutInflater.from(context);
        mList = new ArrayList<>();
    }

    public void setList(List<ExchangePackage> list) {
        mList.clear();
        if (list != null) {
            mList.addAll(list);
        }
        notifyDataSetChanged();
    }

    public ExchangePackage getSelected() {
        for (ExchangePackage p : mList) {
            if (p.selected) {
                return p;
            }
        }
        return null;
    }

    public void setOnItemClickListener(OnItemClickListener l) {
        mOnItemClickListener = l;
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = mInflater.inflate(R.layout.item_exchange_package, parent, false);
        return new Vh(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Vh holder, int position) {
        ExchangePackage item = mList.get(position);
        holder.mTv.setSelected(item.selected);
        holder.mTv.setText(item.votes + "云票\n→ " + item.diamond + "钻石");
        holder.itemView.setOnClickListener(v -> {
            for (int i = 0, size = mList.size(); i < size; i++) {
                mList.get(i).selected = (i == position);
            }
            notifyDataSetChanged();
            if (mOnItemClickListener != null) {
                mOnItemClickListener.onItemClick(item, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return mList.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        TextView mTv;

        Vh(@NonNull View itemView) {
            super(itemView);
            mTv = itemView.findViewById(R.id.tv_package);
        }
    }

    public interface OnItemClickListener {
        void onItemClick(ExchangePackage item, int position);
    }
}


