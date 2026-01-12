package com.yunbao.live.dialog;

import android.os.Bundle;
import android.text.TextUtils;
import android.os.Handler;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.dialog.AbsDialogFragment;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.live.R;
import com.yunbao.live.adapter.DailyTaskAdapter;
import com.yunbao.live.bean.DailyTaskBean;
import com.yunbao.live.http.LiveHttpConsts;
import com.yunbao.live.http.LiveHttpUtil;

import java.util.ArrayList;
import java.util.List;

public class DailyTaskDialogFragment extends AbsDialogFragment {

    private String mLiveUid;
    private TextView mTip;
    private RecyclerView mRecyclerView;
    private DailyTaskAdapter mAdapter;
    private boolean mDone;
    private final Handler mHandler = new Handler();
    private final Runnable mTimeoutRunnable = new Runnable() {
        @Override
        public void run() {
            if (!mDone) {
                showEmpty("加载超时，点击重试");
                if (mTip != null) {
                    mTip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            load();
                        }
                    });
                }
            }
        }
    };

    @Override
    protected int getLayoutId() {
        return R.layout.dialog_daily_task;
    }

    @Override
    protected int getDialogStyle() {
        return R.style.dialog;
    }

    @Override
    protected boolean canCancel() {
        return true;
    }

    @Override
    protected void setWindowAttributes(Window window) {
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.MATCH_PARENT;
        params.horizontalMargin = 0.1f;
        params.verticalMargin = 0.1f;
        window.setAttributes(params);
    }


    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        findViewById(R.id.btn_close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
            }
        });
        View closeIcon = findViewById(R.id.btn_close_icon);
        if (closeIcon != null) {
            closeIcon.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dismiss();
                }
            });
        }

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
        mDone = false;
        mHandler.removeCallbacks(mTimeoutRunnable);
        mHandler.postDelayed(mTimeoutRunnable, 10_000);
        if (mTip != null) {
            mTip.setOnClickListener(null);
            mTip.setText("任务加载中…");
        }
        // 仅主播本人开放：防止观众误打开/误操作
        String myUid = "";
        try {
            myUid = CommonAppConfig.getInstance().getUid();
        } catch (Exception ignore) {
        }
        if (TextUtils.isEmpty(myUid) || TextUtils.isEmpty(mLiveUid) || !TextUtils.equals(myUid, mLiveUid)) {
            mDone = true;
            mHandler.removeCallbacks(mTimeoutRunnable);
            showEmpty("仅主播本人可查看任务（请在自己的直播间打开）");
            return;
        }
        // 使用旧每日任务接口（User.seeDailyTasks）：包含“小惊喜(8~13)”，与老系统一致
        LiveHttpUtil.getDailyTask(mLiveUid, 1, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                mDone = true;
                mHandler.removeCallbacks(mTimeoutRunnable);
                if (code != 0) {
                    ToastUtil.show(msg);
                    showEmpty(TextUtils.isEmpty(msg) ? "任务加载失败，请稍后重试" : msg);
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
                    showEmpty("任务数据解析失败，请稍后重试");
                }
            }

            @Override
            public void onError() {
                mDone = true;
                mHandler.removeCallbacks(mTimeoutRunnable);
                showEmpty("网络异常，任务加载失败");
            }
        });
    }

    private void showEmpty(String tip) {
        if (mTip != null) {
            mTip.setText(tip);
        }
        if (mAdapter != null) {
            mAdapter.refreshData(new ArrayList<>());
        }
    }

    public void setLiveUid(String liveUid) {
        mLiveUid = liveUid;
    }

    @Override
    public void onDestroy() {
        LiveHttpUtil.cancel(LiveHttpConsts.GET_DAILY_TASK);
        LiveHttpUtil.cancel(LiveHttpConsts.DAILY_TASK_REWARD);
        LiveHttpUtil.cancel(LiveHttpConsts.INCOME_TASK_DAILY_STATUS);
        LiveHttpUtil.cancel(LiveHttpConsts.INCOME_TASK_DAILY_CLAIM);
        LiveHttpUtil.cancel(LiveHttpConsts.INCOME_TASK_SIGN_STATUS);
        LiveHttpUtil.cancel(LiveHttpConsts.INCOME_TASK_SIGN_CLAIM);
        mHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
