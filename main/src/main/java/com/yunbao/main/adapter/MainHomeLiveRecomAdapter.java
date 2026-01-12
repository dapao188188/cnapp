package com.yunbao.main.adapter;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.main.R;
import com.yunbao.main.utils.MainIconUtil;

import java.util.List;

/**
 * Created by cxf on 2018/9/26.
 * 首页 直播 推荐
 */

public class MainHomeLiveRecomAdapter extends RefreshAdapter<LiveBean> {

    private View.OnClickListener mOnClickListener;

    public MainHomeLiveRecomAdapter(Context context, List<LiveBean> list) {
        super(context, list);
        mOnClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int i = v.getId();
                if (!canClick()) {
                    return;
                }
                int position = (int) v.getTag();

                if (i == R.id.follow_button) {
                    CommonHttpUtil.setAttention(mList.get(position).getUid(), new CommonCallback<Integer>() {
                        @Override
                        public void callback(Integer isAttention) {
                            if (isAttention == 1) {
                                v.setVisibility(View.GONE);
                            }
                        }
                    });
                } else {
                    mOnItemClickListener.onItemClick(mList.get(position), position);
                }
            }
        };
    }



    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_main_home_live_recom, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position), position);
    }


    class Vh extends RecyclerView.ViewHolder {

        ImageView mCover;
        ImageView mAvatar;
        TextView mName;
        TextView mNum;
        TextView followNum;
        TextView followBtn;
        View mRecom;
        TextView mTitle;

        public Vh(View itemView) {
            super(itemView);
            mCover = (ImageView) itemView.findViewById(R.id.cover);
            mAvatar = (ImageView) itemView.findViewById(R.id.avatar);
            mName = (TextView) itemView.findViewById(R.id.name);
            mTitle = (TextView) itemView.findViewById(R.id.title);
            mNum = (TextView) itemView.findViewById(R.id.num);
            mRecom = itemView.findViewById(R.id.icon_recom);
            followBtn = (TextView) itemView.findViewById(R.id.follow_button);
            followNum = (TextView) itemView.findViewById(R.id.follow_num);
            itemView.setOnClickListener(mOnClickListener);
            followBtn.setOnClickListener(mOnClickListener);
        }

        void setData(LiveBean bean, int position) {
            itemView.setTag(position);
            followBtn.setTag(position);
            ImgLoader.display(mContext, bean.getThumb(), mCover);
            ImgLoader.display(mContext, bean.getAvatar(), mAvatar);
            mName.setText(bean.getUserNiceName());
            mNum.setText(bean.getNums());
            followNum.setText(String.format("%s  Seguidores", bean.getFollowNum()));
            if (bean.isFollow()) {
                followBtn.setVisibility(View.GONE);
            } else {
                followBtn.setVisibility(View.VISIBLE);
            }
            if (TextUtils.isEmpty(bean.getTitle())) {
                if (mTitle.getVisibility() == View.VISIBLE) {
                    mTitle.setVisibility(View.GONE);
                }
            } else {
                if (mTitle.getVisibility() != View.VISIBLE) {
                    mTitle.setVisibility(View.VISIBLE);
                }
                mTitle.setText(bean.getTitle());
            }
            if (bean.getRecommend() == 1) {
                if (mRecom.getVisibility() != View.VISIBLE) {
                    mRecom.setVisibility(View.VISIBLE);
                }
            } else {
                if (mRecom.getVisibility() == View.VISIBLE) {
                    mRecom.setVisibility(View.INVISIBLE);
                }
            }
        }
    }

}
