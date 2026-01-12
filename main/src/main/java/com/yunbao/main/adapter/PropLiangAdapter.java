package com.yunbao.main.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.main.R;
import com.yunbao.main.bean.PropLiangItemBean;

import java.util.ArrayList;
import java.util.List;

public class PropLiangAdapter extends RecyclerView.Adapter<PropLiangAdapter.Vh> {

    public interface OnItemClickListener {
        void onClick(PropLiangItemBean bean);
    }

    private final LayoutInflater mInflater;
    private final List<PropLiangItemBean> mList = new ArrayList<>();
    private String mNameCoin;
    private String mNameScore;
    private OnItemClickListener mListener;

    public PropLiangAdapter(LayoutInflater inflater) {
        mInflater = inflater;
    }

    public void setNames(String nameCoin, String nameScore) {
        mNameCoin = nameCoin;
        mNameScore = nameScore;
        notifyDataSetChanged();
    }

    public void setList(List<PropLiangItemBean> list) {
        mList.clear();
        if (list != null) {
            mList.addAll(list);
        }
        notifyDataSetChanged();
    }

    public void append(List<PropLiangItemBean> list) {
        if (list == null || list.isEmpty()) return;
        int start = mList.size();
        mList.addAll(list);
        notifyItemRangeInserted(start, list.size());
    }

    public void setOnItemClickListener(OnItemClickListener l) {
        mListener = l;
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_prop_liang, parent, false));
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
        LinearLayout root;
        TextView number;
        TextView price;

        public Vh(@NonNull View itemView) {
            super(itemView);
            root = (LinearLayout) itemView;
            number = itemView.findViewById(R.id.tv_number);
            price = itemView.findViewById(R.id.tv_price);
        }

        void setData(final PropLiangItemBean bean) {
            String show = bean.getLiang();
            if (show == null || show.length() == 0) {
                show = bean.getName();
            }
            if (show == null || show.length() == 0) {
                show = String.valueOf(bean.getId());
            }
            number.setText(show);

            String coinName = mNameCoin == null ? "" : mNameCoin;
            String scoreName = mNameScore == null ? "" : mNameScore;
            if (bean.getCoin_date() != null && bean.getScore_date() != null) {
                price.setText(bean.getCoin_date() + " / " + bean.getScore_date());
            } else {
                price.setText(bean.getCoin() + coinName + " / " + bean.getScore() + scoreName);
            }

            root.setSelected(false);
            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mListener != null) {
                        mListener.onClick(bean);
                    }
                }
            });
        }
    }
}


