package com.yunbao.main.activity;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.text.TextUtils;
import android.widget.TextView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONArray;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.http.LiveHttpConsts;
import com.yunbao.live.http.LiveHttpUtil;
import com.yunbao.main.R;
import com.yunbao.live.adapter.DailyTaskAdapter;
import com.yunbao.live.bean.DailyTaskBean;

import java.util.ArrayList;
import java.util.List;

public class DailyTaskActivity extends AbsActivity {

    private TextView mTip;
    private RecyclerView mRecyclerView;
    private DailyTaskAdapter mAdapter;

    @Override
    protected boolean isStatusBarWhite() {
        return true;
    }

    @Override
    protected int getLayoutId() {
        return R.layout.activity_daily_task;
    }

    @Override
    protected void main() {
        setTitle(WordUtil.getString(R.string.daily_task));
        mTip = findViewById(R.id.tip);
        mRecyclerView = findViewById(R.id.recyclerView);
        if (mRecyclerView != null) {
            mRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        }
        mAdapter = new DailyTaskAdapter(mContext, new ArrayList<>());
        mAdapter.setOnRewardSuccessListener(bean -> load());
        if (mRecyclerView != null) {
            mRecyclerView.setAdapter(mAdapter);
        }
        load();
    }

    private void load() {
        if (mTip != null) {
            mTip.setOnClickListener(null);
            mTip.setText("任务加载中…");
        }
        // 使用旧每日任务接口（User.seeDailyTasks）：包含“小惊喜(8~13)”，与老系统一致
        LiveHttpUtil.getDailyTask(CommonAppConfig.getInstance().getUid(), 0, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code != 0) {
                    ToastUtil.show(msg);
                    showEmpty(TextUtils.isEmpty(msg) ? "任务加载失败，点击重试" : (msg + "（点击重试）"));
                    return;
                }
                if (info == null || info.length == 0 || TextUtils.isEmpty(info[0])) {
                    showEmpty("暂无任务数据（可能是后台未开启每日任务）");
                    return;
                }
                try {
                    JSONObject obj = JSON.parseObject(info[0]);
                    final String tip = obj != null ? obj.getString("tip_m") : "";
                    JSONArray arr = obj != null ? obj.getJSONArray("list") : null;
                    final List<DailyTaskBean> list = arr == null ? new ArrayList<>() : JSON.parseArray(arr.toJSONString(), DailyTaskBean.class);
                    if (mTip != null) {
                        mTip.setText(TextUtils.isEmpty(tip) ? "每日任务（24:00 前领取，跨天作废）" : tip);
                    }
                    if (mAdapter != null) {
                        mAdapter.refreshData(list);
                    }
                } catch (Exception e) {
                    showEmpty("任务数据解析失败，点击重试");
                }
            }

            @Override
            public void onError() {
                showEmpty("网络异常，任务加载失败（点击重试）");
            }
        });
    }

    private void showEmpty(String tip) {
        if (mTip != null) {
            mTip.setText(tip);
            mTip.setOnClickListener(v -> load());
        }
        if (mAdapter != null) {
            mAdapter.refreshData(new ArrayList<>());
        }
    }

    @Override
    protected void onDestroy() {
        LiveHttpUtil.cancel(LiveHttpConsts.GET_DAILY_TASK);
        LiveHttpUtil.cancel(LiveHttpConsts.DAILY_TASK_REWARD);
        LiveHttpUtil.cancel(LiveHttpConsts.INCOME_TASK_DAILY_STATUS);
        LiveHttpUtil.cancel(LiveHttpConsts.INCOME_TASK_DAILY_CLAIM);
        LiveHttpUtil.cancel(LiveHttpConsts.INCOME_TASK_SIGN_STATUS);
        LiveHttpUtil.cancel(LiveHttpConsts.INCOME_TASK_SIGN_CLAIM);
        super.onDestroy();
    }
}
