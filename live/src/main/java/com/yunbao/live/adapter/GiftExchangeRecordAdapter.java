package com.yunbao.live.adapter;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.utils.DateFormatUtil;
import com.yunbao.live.R;
import com.yunbao.live.bean.GiftExchangeBean;

/**
 * Created by cxf on 2019/8/27.
 */

public class GiftExchangeRecordAdapter extends RefreshAdapter<GiftExchangeBean> {

    public GiftExchangeRecordAdapter(Context context) {
        super(context);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_gift_exchange_list_record, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position), position);
    }

    class Vh extends RecyclerView.ViewHolder {

        TextView mTime;
        ImageView mIcon;
        TextView mCount;

        public Vh(View itemView) {
            super(itemView);
            mTime = itemView.findViewById(R.id.time);
            mIcon = itemView.findViewById(R.id.icon);
            mCount = itemView.findViewById(R.id.count);
        }

        void setData(GiftExchangeBean bean, int position) {
            mTime.setText(DateFormatUtil.timestampToString(bean.getAddtime() * 1000));
            mCount.setText("x" + bean.getCoin());
            //ImgLoader.display(mContext, bean.getThumb(), mIcon);
        }

    }
}
