package com.yunbao.main.adapter;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.makeramen.roundedimageview.RoundedImageView;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.bean.LevelBean;
import com.yunbao.common.custom.MyRadioButton;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.CommonIconUtil;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.WordUtil;

import com.yunbao.main.R;
import com.yunbao.main.activity.FeedbackDetailActivity;
import com.yunbao.main.bean.FeedBackBean;

import java.text.SimpleDateFormat;
import java.util.List;

/**
 * Created by cxf on 2018/9/29.
 */

public class FeedBackAdapter extends RefreshAdapter<FeedBackBean> {


    private View.OnClickListener mClickListener;

    private SimpleDateFormat format=new SimpleDateFormat("yyyy-MM-dd HH:mm");
    public FeedBackAdapter(Context context) {
        super(context);


        mClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!canClick()) {
                    return;
                }
                Object tag = v.getTag();
                if (tag == null) {
                    return;
                }
                FeedBackBean bean = (FeedBackBean) tag;
                if (mOnItemClickListener != null) {
                    mOnItemClickListener.onItemClick(bean, 0);
                }
            }
        };

    }



    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_feed_back, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {

    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position, @NonNull List payloads) {
        Object payload = payloads.size() > 0 ? payloads.get(0) : null;
        ((Vh) vh).setData(mList.get(position), position, payload);
    }




    class Vh extends RecyclerView.ViewHolder {

        TextView mName;
        TextView tv_deal;
        TextView tv_content;

        RoundedImageView cover;

        public Vh(View itemView) {
            super(itemView);
            mName = (TextView) itemView.findViewById(R.id.tv);
            tv_deal = (TextView) itemView.findViewById(R.id.tv_deal);
            tv_content = (TextView) itemView.findViewById(R.id.tv_content);
            cover= itemView.findViewById(R.id.cover);
            itemView.setOnClickListener(mClickListener);

        }

        void setData(FeedBackBean bean, int position, Object payload) {
            itemView.setTag(bean);

            mName.setText(format.format(bean.getAddtime()*1000));

            tv_content.setText(bean.getContent());
            if (bean.getStatus()==0){
                tv_deal.setText("Pendente");
                cover.setImageResource(R.color.EDF2FF);
                //未处理
            }else {
                //已处理
                tv_deal.setText("Resolvido");
                cover.setImageResource(R.color.E7E9FC);
            }

        }

    }
}
