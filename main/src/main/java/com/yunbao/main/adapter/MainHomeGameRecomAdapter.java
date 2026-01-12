package com.yunbao.main.adapter;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.Target;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.live.bean.HomeGameBean;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.main.R;
import com.yunbao.main.utils.MainIconUtil;

import java.util.List;

/**
 * Created by cxf on 2018/9/26.
 * 首页 直播 推荐
 */

public class MainHomeGameRecomAdapter extends RefreshAdapter<HomeGameBean> {

    private View.OnClickListener mOnClickListener;

    public MainHomeGameRecomAdapter(Context context, List<HomeGameBean> list) {
        super(context, list);
        mOnClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!canClick()) {
                    return;
                }
                int position = (int) v.getTag();
                mOnItemClickListener.onItemClick(mList.get(position), position);
            }
        };
    }



    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_main_home_game_recom, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position), position);
    }


    class Vh extends RecyclerView.ViewHolder {

        ImageView mCover;
        TextView mName;
        public Vh(View itemView) {
            super(itemView);
            mCover = (ImageView) itemView.findViewById(R.id.cover);
            mName = (TextView) itemView.findViewById(R.id.name);
            itemView.setOnClickListener(mOnClickListener);
        }

        void setData(HomeGameBean bean, int position) {
            itemView.setTag(position);
            mName.setText(bean.getName());
            int resourceId = R.mipmap.game_img_pla1;
            if (bean.getCategory().equals("HOT_PG") || bean.getCategory().equals("PGSOFT")) {
                resourceId = R.mipmap.game_img_pla1;
            } else if (bean.getCategory().equals("PLAYSON") || bean.getCategory().equals("BOOONGO")) {
                resourceId = R.mipmap.game_img_pla3;
            } else {
                resourceId = R.mipmap.game_img_pla2;
            }
            Glide.with(mContext)
                    .load(bean.getIcon())
                    .placeholder(resourceId)
                    .dontAnimate() // 避免过渡动画影响布局
                    .into(mCover);
        }
    }

}
