package com.yunbao.main.views;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.Constants;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.main.R;
import com.yunbao.main.adapter.IncomeSummaryAdapter;
import com.yunbao.main.adapter.NumberOfInviteesAdapter;
import com.yunbao.main.bean.IncomeSummaryBean;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import java.util.ArrayList;
import java.util.List;

/**
 * 受邀用户汇总
 */
public class NumberOfInviteesSummaryViewHolder extends AbsCommonViewHolder implements View.OnClickListener {

    // type：0所有 1昨日 2近一周 3近半个月 4近1个月
    private int mType = -1;
    private CommonRefreshView mRefreshView;
    private IncomeSummaryAdapter mIncomeSummaryAdapter;

    public NumberOfInviteesSummaryViewHolder(Context context, ViewGroup parentView, int type) {
        super(context, parentView);
        mType = type;
        secondInit();
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_number_of_invitees_income;
    }

    @Override
    public void init() {

    }

    private void secondInit() {
        mRefreshView = findViewById(R.id.refreshView);
        mRefreshView.setLayoutManager(new GridLayoutManager(mContext, 3, LinearLayoutManager.VERTICAL, false));
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<IncomeSummaryBean>() {
            @Override
            public RefreshAdapter<IncomeSummaryBean> getAdapter() {
                if (mIncomeSummaryAdapter == null) {
                    mIncomeSummaryAdapter = new IncomeSummaryAdapter(mContext);
                }
                return mIncomeSummaryAdapter;
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                MainHttpUtil.getAgentData(mType, callback);
            }

            @Override
            public List<IncomeSummaryBean> processData(String[] info) {
                if (info.length > 0) {
                    JSONObject jsonObject = JSON.parseObject(info[0]);
                    if (!jsonObject.isEmpty()) {
                        List<IncomeSummaryBean> incomeSummaryBeanList = new ArrayList<>(jsonObject.size());
                        for (int i = 0; i < jsonObject.size(); i++) {
                            IncomeSummaryBean incomeSummaryBean = new IncomeSummaryBean();
                            incomeSummaryBean.setType(Constants.INCOME_NUMBER_OF_INVITEES);
                            switch (i) {
                                case 0:
                                    incomeSummaryBean.setTotalCoin(jsonObject.getString("total_coin"));
                                    break;
                                case 1:
                                    incomeSummaryBean.setTotalRegisterNumber(jsonObject.getString("total_register_num"));
                                    break;
                                case 2:
                                    incomeSummaryBean.setTotalUselessNumber(jsonObject.getString("total_useless_num"));
                                    break;
                                default:
                                    break;
                            }
                            incomeSummaryBeanList.add(incomeSummaryBean);
                        }
                        return incomeSummaryBeanList;
                    }
                    return null;
                }
                return null;
            }

            @Override
            public void onRefreshSuccess(List<IncomeSummaryBean> list, int listCount) {

            }

            @Override
            public void onRefreshFailure() {

            }

            @Override
            public void onLoadMoreSuccess(List<IncomeSummaryBean> loadItemList, int loadItemCount) {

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
        MainHttpUtil.cancel(MainHttpConsts.GET_AGENT_DATA);
        super.onDestroy();
    }

}
