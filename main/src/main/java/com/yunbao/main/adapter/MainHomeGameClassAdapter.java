package com.yunbao.main.adapter;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import android.content.res.Resources;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.live.bean.HomeGameBean;
import com.yunbao.main.R;

import java.util.List;

/**
 * Created by cxf on 2018/9/26.
 * 首页 直播 推荐
 */

public class MainHomeGameClassAdapter extends RefreshAdapter<HomeGameBean> {

    private View.OnClickListener mOnClickListener;
    public int selectedPosition = 0; // 默认选中第一个

    public MainHomeGameClassAdapter(Context context, List<HomeGameBean> list) {
        super(context, list);
        mOnClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!canClick()) {
                    return;
                }
                int position = (int) v.getTag();
                if (selectedPosition != position) {
                    int oldPos = selectedPosition;
                    selectedPosition = position;
                    notifyItemChanged(oldPos);
                    notifyItemChanged(selectedPosition);
                }
                mOnItemClickListener.onItemClick(mList.get(position), position);
            }
        };
    }



    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_main_home_game_class, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        mContext.getResources();
        int screenWidth = Resources.getSystem().getDisplayMetrics().widthPixels;
        int itemWidth = (screenWidth - DpUtil.dp2px(50)) / 5;
        ViewGroup.LayoutParams params = vh.itemView.getLayoutParams();
        params.width = itemWidth;
        vh.itemView.setLayoutParams(params);
        ((Vh) vh).setData(mList.get(position), position);
    }


    class Vh extends RecyclerView.ViewHolder {

        ImageView mCover;
        TextView mName;
        public Vh(View itemView) {
            super(itemView);
            mCover = (ImageView) itemView.findViewById(R.id.img);
            mName = (TextView) itemView.findViewById(R.id.name);
            itemView.setOnClickListener(mOnClickListener);
        }

        void setData(HomeGameBean bean, int position) {
            itemView.setTag(position);

            boolean isSelected = position == selectedPosition;
            mName.setText(bean.getCategory());
            mName.setTextColor(ContextCompat.getColor(mContext, isSelected ? R.color.blue4 : R.color.detail_text));

            ImgLoader.display(mContext, bean.getIcon(), mCover);
        }
    }

}
