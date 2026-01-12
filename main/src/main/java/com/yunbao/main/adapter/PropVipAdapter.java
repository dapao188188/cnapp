package com.yunbao.main.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.main.R;
import com.yunbao.main.bean.PropVipItemBean;

import java.util.ArrayList;
import java.util.List;

public class PropVipAdapter extends RecyclerView.Adapter<PropVipAdapter.Vh> {

    public interface OnSelectListener {
        void onSelected(PropVipItemBean bean);
    }

    private final Context mContext;
    private final LayoutInflater mInflater;
    private final List<PropVipItemBean> mList = new ArrayList<>();
    private int mSelectedId;
    private String mNameCoin;
    private String mNameScore;
    private OnSelectListener mOnSelectListener;

    public PropVipAdapter(Context context) {
        mContext = context;
        mInflater = LayoutInflater.from(context);
    }

    public void setNames(String nameCoin, String nameScore) {
        mNameCoin = nameCoin;
        mNameScore = nameScore;
        notifyDataSetChanged();
    }

    public void setList(List<PropVipItemBean> list) {
        mList.clear();
        if (list != null) {
            mList.addAll(list);
        }
        if (!mList.isEmpty() && mSelectedId == 0) {
            mSelectedId = mList.get(0).getId();
        }
        notifyDataSetChanged();
    }

    public void setOnSelectListener(OnSelectListener l) {
        mOnSelectListener = l;
    }

    public PropVipItemBean getSelected() {
        for (PropVipItemBean b : mList) {
            if (b.getId() == mSelectedId) return b;
        }
        return mList.isEmpty() ? null : mList.get(0);
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_prop_vip_package, parent, false));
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

        LinearLayout mRoot;
        TextView mTitle;
        TextView mPrice;

        public Vh(@NonNull View itemView) {
            super(itemView);
            mRoot = (LinearLayout) itemView;
            mTitle = itemView.findViewById(R.id.tv_title);
            mPrice = itemView.findViewById(R.id.tv_price);
        }

        void setData(final PropVipItemBean bean) {
            mRoot.setSelected(bean.getId() == mSelectedId);
            mTitle.setText(bean.getLength() + "个月");
            String coinName = mNameCoin == null ? "" : mNameCoin;
            String scoreName = mNameScore == null ? "" : mNameScore;
            mPrice.setText(bean.getCoin() + coinName + " / " + bean.getScore() + scoreName);
            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mSelectedId != bean.getId()) {
                        mSelectedId = bean.getId();
                        notifyDataSetChanged();
                    }
                    if (mOnSelectListener != null) {
                        mOnSelectListener.onSelected(bean);
                    }
                }
            });
        }
    }
}


