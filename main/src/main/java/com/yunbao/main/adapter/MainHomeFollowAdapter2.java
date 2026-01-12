package com.yunbao.main.adapter;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ImageView;
import android.widget.TextView;

import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.main.R;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.main.utils.MainIconUtil;

/**
 * Created by cxf on 2018/9/26.
 */

public class MainHomeFollowAdapter2 extends RefreshAdapter<LiveBean> {


    private View.OnClickListener mOnClickListener;

    public MainHomeFollowAdapter2(Context context) {
        super(context);
        mOnClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!canClick()) {
                    return;
                }

                Object tag = v.getTag(v.getId());
                if (tag != null) {
                    int position = (int) tag;
                    if (mOnItemClickListener != null) {
                        mOnItemClickListener.onItemClick(mList.get(position), position);
                    }
                }
            }
        };
    }


    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_main_home_follow2, parent, false), mOnClickListener);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position), position);
    }

    class Vh extends RecyclerView.ViewHolder {

        ImageView mCover;
        TextView mName;
        TextView mTitle;
        TextView mNum;
        ImageView mType;
        ImageView mImgGoodsIcon;
        TextView followNum;
        TextView enterBtn;

        //聊天室Item点击事件
        private View.OnClickListener mOnEnterChatRoomClickListener;

        public Vh(View itemView, View.OnClickListener onClickListener) {
            super(itemView);
            mOnEnterChatRoomClickListener = onClickListener;

            mCover = (ImageView) itemView.findViewById(R.id.cover);
            mName = (TextView) itemView.findViewById(R.id.name);
            mTitle = (TextView) itemView.findViewById(R.id.title);
            mNum = (TextView) itemView.findViewById(R.id.num);
            mType = (ImageView) itemView.findViewById(R.id.type);
            mImgGoodsIcon = (ImageView) itemView.findViewById(R.id.img_goods_icon);
            enterBtn = (TextView) itemView.findViewById(R.id.tv_enter);
            followNum = (TextView) itemView.findViewById(R.id.follow_num);
        }

        void setData(LiveBean bean, int position) {
            ImgLoader.display(mContext, bean.getThumb(), mCover);
            mName.setText(bean.getUserNiceName());
            followNum.setText(String.format("%s  Seguidores", bean.getFollowNum()));
            if (TextUtils.isEmpty(bean.getTitle())) {
                if (mTitle.getVisibility() == View.VISIBLE) {
                    mTitle.setVisibility(View.GONE);
                }
            } else {
                if (mTitle.getVisibility() != View.VISIBLE) {
                    mTitle.setVisibility(View.GONE);
                }
                mTitle.setText(bean.getTitle());
            }
            if (mImgGoodsIcon != null) {
                if (bean.getIsshop() == 1) {
                    if (mImgGoodsIcon.getVisibility() != View.VISIBLE) {
                        mImgGoodsIcon.setVisibility(View.VISIBLE);
                    }
                } else {
                    if (mImgGoodsIcon.getVisibility() == View.VISIBLE) {
                        mImgGoodsIcon.setVisibility(View.INVISIBLE);
                    }
                }
            }
            mNum.setText(bean.getNums());
            mType.setImageResource(MainIconUtil.getLiveTypeIcon(bean.getType()));

            enterBtn.setTag(enterBtn.getId(), position);
            enterBtn.setOnClickListener(mOnEnterChatRoomClickListener);

            itemView.setTag(itemView.getId(), position);
            itemView.setOnClickListener(mOnEnterChatRoomClickListener);
        }
    }

}
