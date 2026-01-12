package com.yunbao.main.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.common.glide.ImgLoader;
import com.yunbao.main.R;
import com.yunbao.main.bean.PropCarItemBean;
import com.yunbao.common.custom.RatioImageView;

import java.util.ArrayList;
import java.util.List;

public class PropCarAdapter extends RecyclerView.Adapter<PropCarAdapter.Vh> {

    public interface OnItemClickListener {
        void onClick(PropCarItemBean bean);
    }

    private final LayoutInflater mInflater;
    private final List<PropCarItemBean> mList = new ArrayList<>();
    private String mNameCoin;
    private String mNameScore;
    private OnItemClickListener mListener;

    public PropCarAdapter(LayoutInflater inflater) {
        mInflater = inflater;
    }

    public void setNames(String nameCoin, String nameScore) {
        mNameCoin = nameCoin;
        mNameScore = nameScore;
        notifyDataSetChanged();
    }

    public void setList(List<PropCarItemBean> list) {
        mList.clear();
        if (list != null) {
            mList.addAll(list);
        }
        notifyDataSetChanged();
    }

    public void setOnItemClickListener(OnItemClickListener l) {
        mListener = l;
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_prop_car, parent, false));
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

        RatioImageView thumb;
        TextView name;
        TextView price;

        public Vh(@NonNull View itemView) {
            super(itemView);
            thumb = itemView.findViewById(R.id.img_thumb);
            name = itemView.findViewById(R.id.tv_name);
            price = itemView.findViewById(R.id.tv_price);
        }

        void setData(final PropCarItemBean bean) {
            ImgLoader.display(mInflater.getContext(), bean.getThumb(), thumb);
            name.setText(bean.getName());

            String coinName = mNameCoin == null ? "" : mNameCoin;
            String scoreName = mNameScore == null ? "" : mNameScore;
            price.setText(bean.getNeedcoin() + coinName + " / " + bean.getScore() + scoreName);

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


