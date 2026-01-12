package com.yunbao.live.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.common.glide.ImgLoader;
import com.yunbao.live.R;
import com.yunbao.live.bean.SearchUserBean;

import java.util.ArrayList;
import java.util.List;

public class FollowUserSelectAdapter extends RecyclerView.Adapter<FollowUserSelectAdapter.Vh> {

    private final LayoutInflater mInflater;
    private final List<SearchUserBean> mList;
    private OnItemClickListener mOnItemClickListener;

    public FollowUserSelectAdapter(Context context) {
        mInflater = LayoutInflater.from(context);
        mList = new ArrayList<>();
    }

    public void setList(List<SearchUserBean> list) {
        mList.clear();
        if (list != null) {
            mList.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_follow_user_select, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh holder, int position) {
        SearchUserBean bean = mList.get(position);
        ImgLoader.display(holder.itemView.getContext(), bean.getAvatar(), holder.mAvatar);
        holder.mName.setText(bean.getUserNiceName());
        holder.mUid.setText("ID: " + bean.getId());
        holder.itemView.setOnClickListener(v -> {
            if (mOnItemClickListener != null) {
                mOnItemClickListener.onItemClick(bean, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return mList.size();
    }

    public void setOnItemClickListener(OnItemClickListener l) {
        mOnItemClickListener = l;
    }

    static class Vh extends RecyclerView.ViewHolder {
        com.makeramen.roundedimageview.RoundedImageView mAvatar;
        TextView mName;
        TextView mUid;

        Vh(@NonNull View itemView) {
            super(itemView);
            mAvatar = itemView.findViewById(R.id.avatar);
            mName = itemView.findViewById(R.id.name);
            mUid = itemView.findViewById(R.id.uid);
        }
    }

    public interface OnItemClickListener {
        void onItemClick(SearchUserBean bean, int position);
    }
}


