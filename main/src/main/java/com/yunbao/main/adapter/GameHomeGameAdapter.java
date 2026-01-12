package com.yunbao.main.adapter;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.live.bean.HomeGameBean;
import com.yunbao.main.R;

import java.util.List;

/**
 * 游戏大厅：网格卡片（NG）
 * - 不再依赖旧 OneAPI 的 categoryCode 逻辑，仅按后端返回的 icon/name/category(platType)/code 渲染
 */
public class GameHomeGameAdapter extends RefreshAdapter<HomeGameBean> {

    private final View.OnClickListener mOnClickListener;
    private OnItemClickListener<HomeGameBean> mItemClickListener;

    public GameHomeGameAdapter(Context context, List<HomeGameBean> list) {
        super(context, list);
        mOnClickListener = v -> {
            if (!canClick()) return;
            int position = (int) v.getTag();
            if (position < 0 || position >= mList.size()) return;
            if (mItemClickListener != null) {
                mItemClickListener.onItemClick(mList.get(position), position);
            }
        };
    }

    public void setOnItemClickListener(OnItemClickListener<HomeGameBean> l) {
        mItemClickListener = l;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_game_home_game, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position), position);
    }

    class Vh extends RecyclerView.ViewHolder {
        ImageView mCover;
        TextView mName;
        TextView mVendorTag;

        public Vh(@NonNull View itemView) {
            super(itemView);
            mCover = itemView.findViewById(R.id.img_cover);
            mName = itemView.findViewById(R.id.tv_name);
            mVendorTag = itemView.findViewById(R.id.tv_vendor_tag);
            itemView.setOnClickListener(mOnClickListener);
        }

        void setData(HomeGameBean bean, int position) {
            itemView.setTag(position);
            if (bean == null) return;
            mName.setText(bean.getName());

            String vendor = bean.getCategory();
            if (TextUtils.isEmpty(vendor)) vendor = "";
            mVendorTag.setText(vendor.toUpperCase());

            String icon = bean.getIcon();
            Glide.with(mContext)
                    .load(icon)
                    .placeholder(R.mipmap.game_img_pla1)
                    .error(R.mipmap.game_img_pla1)
                    .dontAnimate()
                    .into(mCover);
        }
    }
}


