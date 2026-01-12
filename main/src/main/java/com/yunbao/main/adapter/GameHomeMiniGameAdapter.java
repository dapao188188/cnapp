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
 * 游戏大厅：横向小卡（最近玩/热门推荐）
 */
public class GameHomeMiniGameAdapter extends RefreshAdapter<HomeGameBean> {

    private final View.OnClickListener mOnClick;
    private OnItemClickListener<HomeGameBean> mItemClickListener;

    public GameHomeMiniGameAdapter(Context context, List<HomeGameBean> list) {
        super(context, list);
        mOnClick = v -> {
            if (!canClick()) return;
            int pos = (int) v.getTag();
            if (pos < 0 || pos >= mList.size()) return;
            if (mItemClickListener != null) {
                mItemClickListener.onItemClick(mList.get(pos), pos);
            }
        };
    }

    public void setOnItemClickListener(OnItemClickListener<HomeGameBean> l) {
        mItemClickListener = l;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_game_home_game_mini, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position), position);
    }

    class Vh extends RecyclerView.ViewHolder {
        ImageView mCover;
        TextView mName;

        public Vh(@NonNull View itemView) {
            super(itemView);
            mCover = itemView.findViewById(R.id.img_mini_cover);
            mName = itemView.findViewById(R.id.tv_mini_name);
            itemView.setOnClickListener(mOnClick);
        }

        void setData(HomeGameBean bean, int position) {
            itemView.setTag(position);
            if (bean == null) return;
            mName.setText(bean.getName());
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


