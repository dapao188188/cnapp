package com.yunbao.main.activity;

import android.content.Context;
import android.content.Intent;

import androidx.recyclerview.widget.LinearLayoutManager;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.main.R;
import com.yunbao.main.adapter.DiamondRecordAdapter;
import com.yunbao.main.bean.DiamondRecordBean;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;

import java.util.List;

/**
 * 原生“钻石记录”（替代 H5 /appapi/Detail/index2）
 */
public class DiamondRecordActivity extends AbsActivity {

    public static void forward(Context context) {
        Intent intent = new Intent(context, DiamondRecordActivity.class);
        context.startActivity(intent);
    }

    private CommonRefreshView mRefreshView;
    private DiamondRecordAdapter mAdapter;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_diamond_record;
    }

    @Override
    protected boolean isStatusBarWhite() {
        return true;
    }

    @Override
    protected void main() {
        setTitle(WordUtil.getString(com.yunbao.common.R.string.diamond_record_title));
        mRefreshView = findViewById(R.id.refreshView);
        mRefreshView.setEmptyLayoutId(R.layout.view_no_data_diamond_record);
        mRefreshView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<DiamondRecordBean>() {
            @Override
            public RefreshAdapter<DiamondRecordBean> getAdapter() {
                if (mAdapter == null) {
                    mAdapter = new DiamondRecordAdapter(mContext);
                }
                return mAdapter;
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                MainHttpUtil.getDiamondRecordList(p, 20, callback);
            }

            @Override
            public List<DiamondRecordBean> processData(String[] info) {
                if (info != null && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    return JSON.parseArray(obj.getString("list"), DiamondRecordBean.class);
                }
                return null;
            }

            @Override
            public void onRefreshSuccess(List<DiamondRecordBean> list, int listCount) {
            }

            @Override
            public void onRefreshFailure() {
            }

            @Override
            public void onLoadMoreSuccess(List<DiamondRecordBean> loadItemList, int loadItemCount) {
            }

            @Override
            public void onLoadMoreFailure() {
            }
        });
        mRefreshView.initData();
    }

    @Override
    protected void onDestroy() {
        MainHttpUtil.cancel(MainHttpConsts.DIAMOND_RECORD_LIST);
        super.onDestroy();
    }
}


