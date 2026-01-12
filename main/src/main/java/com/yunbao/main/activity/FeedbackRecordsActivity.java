package com.yunbao.main.activity;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.view.View;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.alibaba.fastjson.JSON;
import com.google.gson.Gson;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.event.FollowEvent;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.bean.SearchUserBean;
import com.yunbao.main.R;
import com.yunbao.main.adapter.FeedBackAdapter;
import com.yunbao.main.bean.FeedBackBean;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.Arrays;
import java.util.List;

/**
 * Created by cxf on 2018/9/29.
 * 我的粉丝 TA的粉丝
 */

public class FeedbackRecordsActivity extends AbsActivity implements OnItemClickListener<FeedBackBean> {

    public static void forward(Context context) {
        Intent intent = new Intent(context, FeedbackRecordsActivity.class);
        context.startActivity(intent);
    }

    private CommonRefreshView mRefreshView;
    private FeedBackAdapter mAdapter;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_fans;
    }

    @Override
    protected void main() {
        setTitle(WordUtil.getString(R.string.feedback_record));
        // 状态栏字体设置白色
        getWindow().getDecorView().setSystemUiVisibility(View.GONE);
        getWindow().setStatusBarColor(ContextCompat.getColor(mContext, R.color.background_new));
        mRefreshView = findViewById(R.id.refreshView);
        mRefreshView.setEmptyLayoutId(R.layout.view_no_data_feedback);
        mRefreshView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<FeedBackBean>() {
            @Override
            public RefreshAdapter<FeedBackBean> getAdapter() {
                if (mAdapter == null) {
                    mAdapter = new FeedBackAdapter(mContext);
                    mAdapter.setOnItemClickListener(FeedbackRecordsActivity.this);
                }
                return mAdapter;
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                MainHttpUtil.getFeedbackRecords(p, callback);
            }

            @Override
            public List<FeedBackBean> processData(String[] info) {
                return JSON.parseArray(Arrays.toString(info), FeedBackBean.class);
            }

            @Override
            public void onRefreshSuccess(List<FeedBackBean> list, int listCount) {

            }

            @Override
            public void onRefreshFailure() {

            }

            @Override
            public void onLoadMoreSuccess(List<FeedBackBean> loadItemList, int loadItemCount) {

            }

            @Override
            public void onLoadMoreFailure() {

            }
        });
        mRefreshView.initData();
    }


    @Override
    protected void onDestroy() {
        MainHttpUtil.cancel(MainHttpConsts.GET_FEEDBACK);
        super.onDestroy();
    }

    @Override
    public void onItemClick(FeedBackBean bean, int position) {

                Intent i=new Intent(mContext,FeedbackDetailActivity.class);
                i.putExtra("bean",new Gson().toJson(bean));
                mContext.startActivity(i );
    }
}
