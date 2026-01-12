package com.yunbao.live.activity;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.view.View;
import android.widget.DatePicker;
import android.widget.TextView;

import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.JsonUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;
import com.yunbao.live.adapter.VotesDiamondExchangeReceiveLogAdapter;
import com.yunbao.live.bean.SearchUserBean;
import com.yunbao.live.bean.VotesDiamondExchangeReceiveLogBean;
import com.yunbao.live.dialog.FollowUserSelectDialogFragment;
import com.yunbao.live.http.LiveHttpConsts;
import com.yunbao.live.http.LiveHttpUtil;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 普通用户：收到的“云票 -> 钻石”兑换记录
 * - 默认今天全部 + 合计
 * - 支持日期与已关注主播过滤（anchor_uid）
 */
public class VotesDiamondExchangeReceiveRecordActivity extends AbsActivity implements View.OnClickListener {

    public static void forward(Context context) {
        if (context == null) {
            return;
        }
        context.startActivity(new Intent(context, VotesDiamondExchangeReceiveRecordActivity.class));
    }

    private CommonRefreshView mRefreshView;
    private VotesDiamondExchangeReceiveLogAdapter mAdapter;
    private TextView mBtnPickDate;
    private TextView mBtnPickAnchor;
    private TextView mBtnReset;
    private TextView mTvSum;

    private String mDate;       // YYYY-MM-DD
    private String mAnchorUid;  // 0/空=全部
    private String mAnchorName; // 展示用

    @Override
    protected boolean isStatusBarWhite() {
        return true;
    }

    @Override
    protected int getLayoutId() {
        return R.layout.activity_votes_diamond_exchange_receive_record;
    }

    @Override
    protected void main() {
        setTitle("兑换记录");

        mBtnPickDate = findViewById(R.id.btn_pick_date);
        mBtnPickAnchor = findViewById(R.id.btn_pick_user);
        mBtnReset = findViewById(R.id.btn_reset);
        mTvSum = findViewById(R.id.tv_sum);

        if (mBtnPickDate != null) mBtnPickDate.setOnClickListener(this);
        if (mBtnPickAnchor != null) mBtnPickAnchor.setOnClickListener(this);
        if (mBtnReset != null) mBtnReset.setOnClickListener(this);

        mDate = today();
        mAnchorUid = "0";
        mAnchorName = "";
        updateFilterUi();

        mRefreshView = findViewById(R.id.refreshView);
        mRefreshView.setBackgroundColor(0x00000000);
        mRefreshView.setClipToPadding(false);
        int pad = DpUtil.dp2px(14);
        mRefreshView.setPadding(pad, DpUtil.dp2px(10), pad, pad);
        mRefreshView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<VotesDiamondExchangeReceiveLogBean>() {
            @Override
            public RefreshAdapter<VotesDiamondExchangeReceiveLogBean> getAdapter() {
                if (mAdapter == null) {
                    mAdapter = new VotesDiamondExchangeReceiveLogAdapter(mContext);
                }
                return mAdapter;
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                LiveHttpUtil.getVotesDiamondExchangeReceiveLog(mDate, mAnchorUid, p, 20, callback);
            }

            @Override
            public List<VotesDiamondExchangeReceiveLogBean> processData(String[] info) {
                if (info == null || info.length == 0) {
                    return null;
                }
                try {
                    JSONObject obj = JSON.parseObject(info[0]);
                    updateSumUi(obj);
                    return JsonUtil.getJsonToList(obj.getString("list"), VotesDiamondExchangeReceiveLogBean.class);
                } catch (Exception e) {
                    return JsonUtil.getJsonToList(Arrays.toString(info), VotesDiamondExchangeReceiveLogBean.class);
                }
            }

            @Override
            public void onRefreshSuccess(List<VotesDiamondExchangeReceiveLogBean> list, int listCount) {
            }

            @Override
            public void onRefreshFailure() {
            }

            @Override
            public void onLoadMoreSuccess(List<VotesDiamondExchangeReceiveLogBean> loadItemList, int loadItemCount) {
            }

            @Override
            public void onLoadMoreFailure() {
            }
        });
        mRefreshView.initData();
    }

    @Override
    protected void onDestroy() {
        LiveHttpUtil.cancel(LiveHttpConsts.GET_VOTES_DIAMOND_EXCHANGE_RECEIVE_LOG);
        super.onDestroy();
    }

    @Override
    public void onClick(View v) {
        if (v == null) return;
        int id = v.getId();
        if (id == R.id.btn_pick_date) {
            openDatePicker();
        } else if (id == R.id.btn_pick_user) {
            openFollowAnchorPicker();
        } else if (id == R.id.btn_reset) {
            mDate = today();
            mAnchorUid = "0";
            mAnchorName = "";
            updateFilterUi();
            if (mRefreshView != null) {
                mRefreshView.initData();
            }
        }
    }

    private void openDatePicker() {
        Calendar c = Calendar.getInstance();
        try {
            if (!TextUtils.isEmpty(mDate)) {
                String[] parts = mDate.split("-");
                if (parts.length == 3) {
                    c.set(Calendar.YEAR, Integer.parseInt(parts[0]));
                    c.set(Calendar.MONTH, Integer.parseInt(parts[1]) - 1);
                    c.set(Calendar.DAY_OF_MONTH, Integer.parseInt(parts[2]));
                }
            }
        } catch (Exception ignore) {
        }
        DatePickerDialog dlg = new DatePickerDialog(mContext, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                mDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                updateFilterUi();
                if (mRefreshView != null) {
                    mRefreshView.initData();
                }
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dlg.show();
    }

    private void openFollowAnchorPicker() {
        FollowUserSelectDialogFragment f = new FollowUserSelectDialogFragment();
        f.setOnSelectListener(new FollowUserSelectDialogFragment.OnSelectListener() {
            @Override
            public void onSelect(SearchUserBean user) {
                if (user == null) {
                    return;
                }
                mAnchorUid = user.getId();
                mAnchorName = user.getUserNiceName();
                if (TextUtils.isEmpty(mAnchorUid) || "0".equals(mAnchorUid)) {
                    mAnchorUid = "0";
                    mAnchorName = "";
                }
                updateFilterUi();
                if (mRefreshView != null) {
                    mRefreshView.initData();
                }
            }
        });
        try {
            f.show(getSupportFragmentManager(), FollowUserSelectDialogFragment.class.getSimpleName());
        } catch (Exception e) {
            ToastUtil.show(WordUtil.getString(com.yunbao.common.R.string.a_003));
        }
    }

    private void updateFilterUi() {
        if (mBtnPickDate != null) {
            String label = "日期：" + (TextUtils.isEmpty(mDate) ? "今天" : mDate);
            mBtnPickDate.setText(label);
        }
        if (mBtnPickAnchor != null) {
            String label = "主播：" + (TextUtils.isEmpty(mAnchorUid) || "0".equals(mAnchorUid) ? "全部" : (TextUtils.isEmpty(mAnchorName) ? ("ID:" + mAnchorUid) : mAnchorName));
            mBtnPickAnchor.setText(label);
        }
        if (mTvSum != null) {
            mTvSum.setText("合计：钻石 0");
        }
    }

    private void updateSumUi(JSONObject obj) {
        if (obj == null || mTvSum == null) {
            return;
        }
        String sumDiamond = obj.getString("sum_diamond");
        if (sumDiamond == null) sumDiamond = "0";
        String title = "合计：钻石 " + sumDiamond;
        if (!TextUtils.isEmpty(mAnchorUid) && !"0".equals(mAnchorUid)) {
            String who = TextUtils.isEmpty(mAnchorName) ? ("ID:" + mAnchorUid) : mAnchorName;
            title = who + " " + title;
        }
        mTvSum.setText(title);
    }

    private String today() {
        try {
            return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        } catch (Exception e) {
            return "";
        }
    }
}



