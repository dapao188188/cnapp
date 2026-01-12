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
import com.yunbao.main.adapter.VotesRecordAdapter;
import com.yunbao.main.bean.VotesRecordBean;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import java.util.List;

/**
 * 云票明细页
 */
public class VotesRecordViewHolder extends AbsCommonViewHolder {

    private CommonRefreshView mRefreshView;
    private VotesRecordAdapter mAdapter;

    public VotesRecordViewHolder(Context context, android.view.ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_record_list;
    }

    @Override
    public void init() {
        mRefreshView = findViewById(R.id.refreshView);
        mRefreshView.setEmptyLayoutId(R.layout.view_no_data_votes_record);
        mRefreshView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<VotesRecordBean>() {
            @Override
            public RefreshAdapter<VotesRecordBean> getAdapter() {
                if (mAdapter == null) {
                    mAdapter = new VotesRecordAdapter(mContext);
                }
                return mAdapter;
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                MainHttpUtil.getVotesRecordList(p, 20, callback);
            }

            @Override
            public List<VotesRecordBean> processData(String[] info) {
                if (info != null && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    return JSON.parseArray(obj.getString("list"), VotesRecordBean.class);
                }
                return null;
            }

            @Override
            public void onRefreshSuccess(List<VotesRecordBean> list, int listCount) {
            }

            @Override
            public void onRefreshFailure() {
            }

            @Override
            public void onLoadMoreSuccess(List<VotesRecordBean> loadItemList, int loadItemCount) {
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
        MainHttpUtil.cancel(MainHttpConsts.VOTES_RECORD_LIST);
    }
}


