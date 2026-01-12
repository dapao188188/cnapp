package com.yunbao.live.adapter;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.makeramen.roundedimageview.RoundedImageView;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.live.R;
import com.yunbao.live.bean.LiveUserGiftBean;

import java.util.ArrayList;
import java.util.List;

/**
 * 原生礼物贡献榜列表（Top3 之外的排名）
 */
public class LiveContributeRankAdapter extends RecyclerView.Adapter<LiveContributeRankAdapter.Vh> {

    public interface OnUserClickListener {
        void onClick(LiveUserGiftBean bean);
    }

    private final LayoutInflater mInflater;
    private final String mVotesName;
    private final List<LiveUserGiftBean> mList = new ArrayList<>();
    private OnUserClickListener mListener;

    public LiveContributeRankAdapter(Context context) {
        mInflater = LayoutInflater.from(context);
        mVotesName = CommonAppConfig.getInstance().getVotesName();
    }

    public void setOnUserClickListener(OnUserClickListener l) {
        mListener = l;
    }

    public void setList(List<LiveUserGiftBean> list) {
        mList.clear();
        if (list != null && !list.isEmpty()) {
            mList.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_live_contribute_row, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        h.bind(mList.get(position), position);
    }

    @Override
    public int getItemCount() {
        return mList.size();
    }

    class Vh extends RecyclerView.ViewHolder {
        TextView mRank;
        RoundedImageView mAvatar;
        TextView mName;
        TextView mUid;
        TextView mVotes;

        Vh(@NonNull View itemView) {
            super(itemView);
            mRank = itemView.findViewById(R.id.tv_rank);
            mAvatar = itemView.findViewById(R.id.iv_avatar);
            mName = itemView.findViewById(R.id.tv_name);
            mUid = itemView.findViewById(R.id.tv_uid);
            mVotes = itemView.findViewById(R.id.tv_votes);
        }

        void bind(final LiveUserGiftBean bean, int position) {
            final int rank = position + 4; // Top3 之外
            mRank.setText(String.valueOf(rank));
            ImgLoader.displayAvatar(itemView.getContext(), bean.getAvatar(), mAvatar);
            mName.setText(!TextUtils.isEmpty(bean.getUserNiceName()) ? bean.getUserNiceName() : "--");
            mUid.setText("ID: " + (bean.getId() == null ? "--" : bean.getId()));
            String c = bean.getContribution();
            if (TextUtils.isEmpty(c)) c = "0";
            mVotes.setText(StringUtil.formatVotes(c) + " " + mVotesName);

            itemView.setOnClickListener(v -> {
                if (mListener != null) {
                    mListener.onClick(bean);
                }
            });
        }
    }
}


