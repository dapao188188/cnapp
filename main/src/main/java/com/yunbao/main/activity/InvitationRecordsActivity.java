package com.yunbao.main.activity;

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
import com.yunbao.main.http.MainHttpUtil;
import java.util.Arrays;
import java.util.List;

/**
 * 受邀用户记录
 */
public class InvitationRecordsActivity extends AbsActivity {

    private CommonRefreshView mRefreshView;
    private NumberOfInviteesDetailsAdapter mInviteesDetailsAdapter;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_invitation_records;
    }

    @Override
    protected void main(Bundle savedInstanceState) {
        setTitle(WordUtil.getString(R.string.invitation_records));

        mRefreshView = findViewById(R.id.refreshView);
        mRefreshView.setEmptyLayoutId(R.layout.view_no_data_invitation_records);
        mRefreshView.setLayoutManager(new LinearLayoutManager(mContext));

        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<NumberOfInvitees>() {
            @Override
            public RefreshAdapter<NumberOfInvitees> getAdapter() {
                if (mInviteesDetailsAdapter == null) {
                    mInviteesDetailsAdapter = new NumberOfInviteesDetailsAdapter(mContext);
                }
                return mInviteesDetailsAdapter;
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

}
