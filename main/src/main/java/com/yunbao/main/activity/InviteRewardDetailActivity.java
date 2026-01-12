package com.yunbao.main.activity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.recyclerview.widget.LinearLayoutManager;

import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.JsonUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.main.R;
import com.yunbao.main.adapter.NumberOfInviteesDetailsAdapter;
import com.yunbao.main.bean.NumberOfInvitees;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;

import java.util.Arrays;
import java.util.List;

/**
 * 邀请奖励明细（原生化：替代 H5 /appapi/Agent/index 的明细入口）
 */
public class InviteRewardDetailActivity extends AbsActivity {

    public static void forward(Context context) {
        Intent intent = new Intent(context, InviteRewardDetailActivity.class);
        context.startActivity(intent);
    }

    private CommonRefreshView mRefreshView;
    private NumberOfInviteesDetailsAdapter mAdapter;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_invite_reward_detail;
    }

    @Override
    protected void main(Bundle savedInstanceState) {
        setTitle(WordUtil.getString(R.string.invite_reward_detail_title));
        mRefreshView = findViewById(R.id.refreshView);
        mRefreshView.setEmptyLayoutId(R.layout.view_no_data_invitation_records);
        mRefreshView.setLayoutManager(new LinearLayoutManager(mContext));
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<NumberOfInvitees>() {
            @Override
            public RefreshAdapter<NumberOfInvitees> getAdapter() {
                if (mAdapter == null) {
                    mAdapter = new NumberOfInviteesDetailsAdapter(mContext);
                }
                return mAdapter;
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                MainHttpUtil.getAgentDataList(callback);
            }

            @Override
            public List<NumberOfInvitees> processData(String[] info) {
                return JsonUtil.getJsonToList(Arrays.toString(info), NumberOfInvitees.class);
            }

            @Override
            public void onRefreshSuccess(List<NumberOfInvitees> list, int listCount) {
            }

            @Override
            public void onRefreshFailure() {
            }

            @Override
            public void onLoadMoreSuccess(List<NumberOfInvitees> loadItemList, int loadItemCount) {
            }

            @Override
            public void onLoadMoreFailure() {
            }
        });
        mRefreshView.initData();
    }

    @Override
    protected boolean isStatusBarWhite() {
        return true;
    }

    @Override
    protected void onDestroy() {
        MainHttpUtil.cancel(MainHttpConsts.GET_AGENT_DATA_LIST);
        super.onDestroy();
    }
}


