package com.yunbao.main.adapter;

import android.content.Context;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.makeramen.roundedimageview.RoundedImageView;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.live.bean.SearchUserBean;
import com.yunbao.main.R;

import java.util.HashMap;
import java.util.Map;

/**
 * 我的关注：九宫格（圆形头像 + 昵称），根据是否在直播进行彩色/灰色显示
 */
public class FollowGridAdapter extends RefreshAdapter<SearchUserBean> {

    private final View.OnClickListener mOnClickListener;
    private Map<String, LiveBean> mLiveMap;

    private static final ColorMatrixColorFilter GRAY_FILTER;

    static {
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0f);
        GRAY_FILTER = new ColorMatrixColorFilter(cm);
    }

    public FollowGridAdapter(Context context) {
        super(context);
        mOnClickListener = v -> {
            if (!canClick()) {
                return;
            }
            Object tag = v.getTag();
            if (tag instanceof Integer && mOnItemClickListener != null) {
                int position = (Integer) tag;
                if (position >= 0 && position < mList.size()) {
                    mOnItemClickListener.onItemClick(mList.get(position), position);
                }
            }
        };
        mLiveMap = new HashMap<>();
    }

    public void setLiveMap(Map<String, LiveBean> liveMap) {
        mLiveMap = (liveMap != null) ? liveMap : new HashMap<>();
        notifyDataSetChanged();
    }

    public boolean isLive(SearchUserBean bean) {
        if (bean == null) {
            return false;
        }
        String uid = bean.getId();
        return !TextUtils.isEmpty(uid) && mLiveMap != null && mLiveMap.containsKey(uid);
    }

    public LiveBean getLiveBean(String uid) {
        if (TextUtils.isEmpty(uid) || mLiveMap == null) {
            return null;
        }
        return mLiveMap.get(uid);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_follow_grid_anchor, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ((Vh) holder).setData(mList.get(position), position);
    }

    class Vh extends RecyclerView.ViewHolder {

        RoundedImageView mAvatar;
        android.widget.TextView mName;

        Vh(View itemView) {
            super(itemView);
            mAvatar = itemView.findViewById(R.id.avatar);
            mName = itemView.findViewById(R.id.name);
            itemView.setOnClickListener(mOnClickListener);
        }

        void setData(SearchUserBean bean, int position) {
            itemView.setTag(position);
            if (bean != null) {
                ImgLoader.displayAvatar(mContext, bean.getAvatar(), mAvatar);
                mName.setText(bean.getUserNiceName());
                boolean live = isLive(bean);
                // 直播：彩色；未直播：灰色
                mAvatar.setColorFilter(live ? null : GRAY_FILTER);
                mAvatar.setAlpha(live ? 1f : 0.6f);
            } else {
                mName.setText("");
                mAvatar.setColorFilter(GRAY_FILTER);
                mAvatar.setAlpha(0.6f);
            }
        }
    }
}


