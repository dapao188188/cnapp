package com.yunbao.main.views;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.GridLayoutManager;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.main.R;
import com.yunbao.main.adapter.ExchangeRecordAdapter;
import com.yunbao.main.bean.ExchangeRecordBean;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import java.util.List;

/**
 * 兑换记录
 */
public class ExchangeRecordViewHolder extends AbsCommonViewHolder implements View.OnClickListener {

    private CommonRefreshView mRefreshView;
    private ExchangeRecordAdapter mExchangeRecordAdapter;

    public ExchangeRecordViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
        secondInit();
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_exchange_record;
    }

    @Override
    public void init() {

    }

    private void secondInit() {
        mRefreshView = findViewById(R.id.refreshView);
        GridLayoutManager gridLayoutManager = new GridLayoutManager(
                mContext,
                1,
                GridLayoutManager.VERTICAL,
                false
        );
        mRefreshView.setLayoutManager(gridLayoutManager);
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<ExchangeRecordBean>() {
            @Override
            public RefreshAdapter<ExchangeRecordBean> getAdapter() {
                if (mExchangeRecordAdapter == null) {
                    mExchangeRecordAdapter = new ExchangeRecordAdapter(mContext);
                }
                return mExchangeRecordAdapter;
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                MainHttpUtil.appUserCoinChangeVotesList(p, 20, callback);
            }

            @Override
            public List<ExchangeRecordBean> processData(String[] info) {
                if (info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    return JSON.parseArray(obj.getString("list"), ExchangeRecordBean.class);
                }
                return null;
            }

            @Override
            public void onRefreshSuccess(List<ExchangeRecordBean> list, int listCount) {

            }

            @Override
            public void onRefreshFailure() {

            }

            @Override
            public void onLoadMoreSuccess(List<ExchangeRecordBean> loadItemList, int loadItemCount) {

            }

            @Override
            public void onLoadMoreFailure() {

            }
        });
    }

    public void loadData() {
        mRefreshView.initData();
    }

    @Override
    public void onClick(View v) {

    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        MainHttpUtil.cancel(MainHttpConsts.APP_USER_COINCHANGVOTESLIST);
    }

}
