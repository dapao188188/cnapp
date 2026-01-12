package com.yunbao.main.adapter;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.main.R;
import com.yunbao.main.bean.FamilyRecommendBean;

public class FamilyRecommendAdapter extends RefreshAdapter<FamilyRecommendBean> {

    public interface ActionListener {
        void onJoinClick(FamilyRecommendBean bean);

        void onItemClick(FamilyRecommendBean bean);
    }

    private ActionListener mActionListener;

    public FamilyRecommendAdapter(Context context) {
        super(context);
    }

    public void setActionListener(ActionListener actionListener) {
        mActionListener = actionListener;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_family_recommend, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position));
    }

    class Vh extends RecyclerView.ViewHolder {

        ImageView mBadge;
        TextView mName;
        TextView mDesc;
        TextView mMeta;
        TextView mBtnJoin;
        FamilyRecommendBean mBean;

        Vh(View itemView) {
            super(itemView);
            mBadge = itemView.findViewById(R.id.badge);
            mName = itemView.findViewById(R.id.name);
            mDesc = itemView.findViewById(R.id.desc);
            mMeta = itemView.findViewById(R.id.meta);
            mBtnJoin = itemView.findViewById(R.id.btn_join);

            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mActionListener != null && mBean != null) {
                        mActionListener.onItemClick(mBean);
                    }
                }
            });
            mBtnJoin.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mActionListener != null && mBean != null) {
                        mActionListener.onJoinClick(mBean);
                    }
                }
            });
        }

        void setData(FamilyRecommendBean bean) {
            mBean = bean;
            mName.setText(bean.getName());
            mDesc.setText(bean.getBriefing());
            mMeta.setText(itemView.getContext().getString(R.string.family_recommend_meta, bean.getCount(), bean.getId()));
            if (!TextUtils.isEmpty(bean.getBadge())) {
                ImgLoader.display(mContext, bean.getBadge(), mBadge);
            } else {
                mBadge.setImageDrawable(null);
            }

            int status = bean.getIsstatus();
            if (status == 0) {
                mBtnJoin.setEnabled(false);
                mBtnJoin.setSelected(true);
                mBtnJoin.setText(R.string.family_join_pending);
            } else if (status == 2) {
                mBtnJoin.setEnabled(false);
                mBtnJoin.setSelected(true);
                mBtnJoin.setText(R.string.family_joined);
            } else {
                mBtnJoin.setEnabled(true);
                mBtnJoin.setSelected(false);
                mBtnJoin.setText(R.string.family_join);
            }
        }
    }
}


