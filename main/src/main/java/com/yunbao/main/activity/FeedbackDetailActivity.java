package com.yunbao.main.activity;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.alibaba.fastjson.JSON;
import com.google.gson.Gson;
import com.makeramen.roundedimageview.RoundedImageView;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.main.R;
import com.yunbao.main.adapter.FeedBackAdapter;
import com.yunbao.main.bean.FeedBackBean;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.List;

/**
 * Created by cxf on 2018/9/29.
 * 我的粉丝 TA的粉丝
 */

public class FeedbackDetailActivity extends AbsActivity  {

    public static void forward(Context context) {
        Intent intent = new Intent(context, FeedbackDetailActivity.class);
        context.startActivity(intent);
    }
    private SimpleDateFormat format=new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private CommonRefreshView mRefreshView;
    private FeedBackAdapter mAdapter;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_feed_back;
    }

    @Override
    protected void main() {
        setTitle("问题详情");
        // 状态栏字体设置白色
        getWindow().getDecorView().setSystemUiVisibility(View.GONE);
        getWindow().setStatusBarColor(ContextCompat.getColor(mContext, R.color.background_new));
        String beanString = getIntent().getStringExtra("bean");
        FeedBackBean bean=new Gson().fromJson(beanString,FeedBackBean.class);

        ((TextView)findViewById(R.id.tv)).setText(format.format(bean.getAddtime()*1000L));

        ((TextView)findViewById(R.id.tv_content)).setText(bean.getContent());
        if (bean.getStatus()==0){
            ((RoundedImageView)findViewById(R.id.cover)) .setImageResource(R.color.EDF2FF);
            //未处理
        }else {
            //已处理
            findViewById(R.id.ll_recover).setVisibility(View.VISIBLE);
            ((RoundedImageView)findViewById(R.id.cover)) .setImageResource(R.color.E7E9FC);
            ((TextView)findViewById(R.id.tv_time_recover)).setText(format.format(bean.getUptime()*1000L));
            ((TextView)findViewById(R.id.tv_recover)).setText(bean.getRecover());
        }

    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
    }


}
