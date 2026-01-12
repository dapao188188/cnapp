package com.yunbao.main.views;

import android.content.Context;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.main.R;
import com.yunbao.main.adapter.DiamondRecordAdapter;
import com.yunbao.main.bean.DiamondRecordBean;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import java.util.List;

/**
 * 钻石明细页
 */
public class DiamondRecordViewHolder extends AbsCommonViewHolder {

    private CommonRefreshView mRefreshView;
    private DiamondRecordAdapter mAdapter;

    public DiamondRecordViewHolder(Context context, android.view.ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_record_list;
    }

    @Override
    public void init() {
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
    public void loadData() {
        if (mRefreshView != null) {
            mRefreshView.initData();
        }
    }

    @Override
    public void release() {
        MainHttpUtil.cancel(MainHttpConsts.DIAMOND_RECORD_LIST);
    }
}


