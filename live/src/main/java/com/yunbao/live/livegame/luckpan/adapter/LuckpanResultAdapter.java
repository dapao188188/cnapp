package com.yunbao.live.livegame.luckpan.adapter;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.live.R;
import com.yunbao.live.livegame.luckpan.bean.LuckpanResultBean;

import java.util.List;

/**
 * Created by http://www.yunbaokj.com on 2023/3/4.
 */
public class LuckpanResultAdapter extends RefreshAdapter<LuckpanResultBean> {
    public LuckpanResultAdapter(Context context, List<LuckpanResultBean> list) {
        super(context, list);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup viewGroup, int i) {
        return new Vh(mInflater.inflate(R.layout.game_luckpan_result, viewGroup, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int i) {
        ((Vh) vh).setData(mList.get(i));
    }

    private class Vh extends RecyclerView.ViewHolder {

        ImageView mGiftIcon;
        TextView mCount;
        TextView mGiftName;
        TextView mTotal;

        public Vh(@NonNull View itemView) {
            super(itemView);
            mGiftIcon = itemView.findViewById(R.id.gift_icon);
            mCount = itemView.findViewById(R.id.count);
            mGiftName = itemView.findViewById(R.id.gift_name);
            mTotal = itemView.findViewById(R.id.total);
        }

        void setData(LuckpanResultBean bean) {
            String type = bean != null ? bean.getType() : null;
            String icon = bean != null ? bean.getGiftIcon() : null;
            String name = bean != null ? bean.getGiftNameTrans() : null;
            String count = bean != null ? bean.getCount() : null;
            String total = bean != null ? bean.getTotalCoin() : null;

            // icon 兜底：coin 奖项或后端返回空时，使用本地钻石图标，避免出现“空礼物”
            if (!TextUtils.isEmpty(icon)) {
                ImgLoader.display(mContext, icon, mGiftIcon);
            } else {
                mGiftIcon.setImageResource(R.mipmap.icon_live_gift_zs);
            }

            // 数量兜底
            if (!TextUtils.isEmpty(count) && !count.startsWith("x")) {
                count = "x" + count;
            }
            mCount.setText(TextUtils.isEmpty(count) ? "x1" : count);

            // 名称兜底：coin 奖项缺 name 时，用“钻石/钻石名”
            if (TextUtils.isEmpty(name)) {
                if ("coin".equals(type)) {
                    name = CommonAppConfig.getInstance().getCoinName();
                } else {
                    name = "礼物";
                }
            }
            mGiftName.setText(name);

            // 价值兜底
            mTotal.setText(TextUtils.isEmpty(total) ? "0" : total);
        }
    }
}
