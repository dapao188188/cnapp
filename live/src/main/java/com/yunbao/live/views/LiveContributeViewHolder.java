package com.yunbao.live.views;

import android.annotation.SuppressLint;
import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSON;
import com.makeramen.roundedimageview.RoundedImageView;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.views.AbsLivePageViewHolder;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.activity.LiveAudienceActivity;
import com.yunbao.live.activity.LiveContributeActivity;
import com.yunbao.live.adapter.LiveContributeRankAdapter;
import com.yunbao.live.bean.LiveUserGiftBean;
import com.yunbao.live.http.LiveHttpUtil;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Created by cxf on 2018/10/15.
 * 直播间礼物贡献榜（原生版）
 */

public class LiveContributeViewHolder extends AbsLivePageViewHolder implements View.OnClickListener {

    private ProgressBar mProgressBar;
    private TextView mTabDay;
    private TextView mTabWeek;
    private TextView mTabMonth;
    private TextView mTabTotal;
    private TextView mTotalVotes;

    private RoundedImageView mTop1Avatar;
    private TextView mTop1Name;
    private TextView mTop1Votes;
    private RoundedImageView mTop2Avatar;
    private TextView mTop2Name;
    private TextView mTop2Votes;
    private RoundedImageView mTop3Avatar;
    private TextView mTop3Name;
    private TextView mTop3Votes;

    private RecyclerView mRecyclerView;
    private LiveContributeRankAdapter mAdapter;
    private final List<LiveUserGiftBean> mAllList = new ArrayList<>();

    /**
     * 0日榜 1周榜 2月榜 3总榜（约定值；后端若忽略则返回默认榜单）
     */
    private int mRankType = 0;

    public LiveContributeViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_live_contribute;
    }

    @Override
    public void init() {
        super.init();
        mProgressBar = (ProgressBar) findViewById(R.id.progressbar);

        View btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(this);
        }

        mTabDay = findViewById(R.id.tab_day);
        mTabWeek = findViewById(R.id.tab_week);
        mTabMonth = findViewById(R.id.tab_month);
        mTabTotal = findViewById(R.id.tab_total);
        if (mTabDay != null) mTabDay.setOnClickListener(this);
        if (mTabWeek != null) mTabWeek.setOnClickListener(this);
        if (mTabMonth != null) mTabMonth.setOnClickListener(this);
        if (mTabTotal != null) mTabTotal.setOnClickListener(this);

        mTotalVotes = findViewById(R.id.tv_total_votes);

        mTop1Avatar = findViewById(R.id.top1_avatar);
        mTop1Name = findViewById(R.id.top1_name);
        mTop1Votes = findViewById(R.id.top1_votes);
        mTop2Avatar = findViewById(R.id.top2_avatar);
        mTop2Name = findViewById(R.id.top2_name);
        mTop2Votes = findViewById(R.id.top2_votes);
        mTop3Avatar = findViewById(R.id.top3_avatar);
        mTop3Name = findViewById(R.id.top3_name);
        mTop3Votes = findViewById(R.id.top3_votes);

        mRecyclerView = findViewById(R.id.rv_list);
        if (mRecyclerView != null) {
            mRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
            LiveContributeRankAdapter adapter = new LiveContributeRankAdapter(mContext);
            adapter.setOnUserClickListener(bean -> {
                if (mContext instanceof LiveActivity) {
                    ((LiveActivity) mContext).showUserDialog(bean.getId());
                }
            });
            mAdapter = adapter;
            mRecyclerView.setAdapter(adapter);
        }

        updateTabUi();
    }

    @Override
    public void loadData() {
        requestRank();
    }

    @SuppressLint("SetTextI18n")
    private void requestRank() {
        String liveUid = null;
        String stream = "";
        if (mContext instanceof LiveActivity) {
            liveUid = ((LiveActivity) mContext).getLiveUid();
            stream = ((LiveActivity) mContext).getStream();
        } else if (mContext instanceof LiveContributeActivity) {
            liveUid = ((LiveContributeActivity) mContext).getLiveUid();
        }
        if (TextUtils.isEmpty(liveUid)) {
            return;
        }
        if (mProgressBar != null) {
            mProgressBar.setVisibility(View.VISIBLE);
        }
        final String finalLiveUid = liveUid;
        final String finalStream = stream;
        LiveHttpUtil.getLiveUserRank(liveUid, stream, mRankType, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    // 先把真实返回打出来，便于你截图发我（用来对齐后端结构）
                    LogUtil.e("LiveContributeRank", "code=" + code
                            + " type=" + mRankType
                            + " liveUid=" + finalLiveUid
                            + " stream=" + finalStream
                            + " msg=" + msg
                            + " info=" + (info == null ? "null" : Arrays.toString(info)));
                    List<LiveUserGiftBean> list = parseRankList(info);
                    if (list == null || list.isEmpty()) {
                        // 用户可见文案：不要暴露调试提示
                        ToastUtil.show("贡献榜暂无数据");
                    }
                    applyRankList(list);
                } else {
                    ToastUtil.show(msg);
                }
            }

            @Override
            public void onFinish() {
                if (mProgressBar != null) {
                    mProgressBar.setVisibility(View.GONE);
                }
            }
        });
    }

    private List<LiveUserGiftBean> parseRankList(String[] info) {
        if (info == null || info.length == 0) {
            return Collections.emptyList();
        }

        // 0) 最强兼容：直接把 info[] 的打印形式当成 JSON 数组解析
        // Kotlin 的 contentToString() / Java 的 Arrays.toString() 在元素为 "{...}" 时会得到 "[{...}, {...}]"，这是有效 JSON 数组
        try {
            String t0 = Arrays.toString(info);
            if (!TextUtils.isEmpty(t0)) {
                String tt = t0.trim();
                if (tt.startsWith("[") && tt.contains("{")) {
                    List<LiveUserGiftBean> list0 = JSON.parseArray(tt, LiveUserGiftBean.class);
                    if (list0 != null && !list0.isEmpty()) {
                        return list0;
                    }
                }
            }
        } catch (Exception ignore) {
        }
        // 1) 常见：info[0] 就是 JSON 数组
        String first = info[0];
        if (!TextUtils.isEmpty(first)) {
            String t = first.trim();
            try {
                if (t.startsWith("[")) {
                    List<LiveUserGiftBean> list = JSON.parseArray(t, LiveUserGiftBean.class);
                    return list != null ? list : Collections.emptyList();
                }
            } catch (Exception ignore) {
            }

            // 2) 兼容：info[0] 是对象，里面包含 list 字段（list 可能是数组或字符串数组）
            try {
                if (t.startsWith("{")) {
                    com.alibaba.fastjson.JSONObject obj = JSON.parseObject(t);
                    if (obj != null) {
                        Object listObj = obj.get("list");
                        if (listObj instanceof com.alibaba.fastjson.JSONArray) {
                            try {
                                List<LiveUserGiftBean> list = JSON.parseArray(listObj.toString(), LiveUserGiftBean.class);
                                return list != null ? list : Collections.emptyList();
                            } catch (Exception ignore) {
                            }
                        }
                        String listStr = obj.getString("list");
                        if (!TextUtils.isEmpty(listStr) && listStr.trim().startsWith("[")) {
                            List<LiveUserGiftBean> list = JSON.parseArray(listStr, LiveUserGiftBean.class);
                            return list != null ? list : Collections.emptyList();
                        }
                    }
                }
            } catch (Exception ignore) {
            }
        }

        // 3) 兼容：后端把每条 item 放在 info[] 的每个元素里（每个元素本身是 JSON 对象字符串）
        // Kotlin 的 contentToString() 会变成 "[{...}, {...}]"（没有引号），我们在 Java 里手动拼
        try {
            StringBuilder sb = new StringBuilder();
            sb.append('[');
            for (int i = 0; i < info.length; i++) {
                String it = info[i];
                if (TextUtils.isEmpty(it)) continue;
                String itTrim = it.trim();
                if (!itTrim.startsWith("{") && !itTrim.startsWith("[")) {
                    // 非 JSON，跳过
                    continue;
                }
                if (sb.length() > 1) sb.append(',');
                sb.append(itTrim);
            }
            sb.append(']');
            String arr = sb.toString();
            if (arr.length() > 2) {
                List<LiveUserGiftBean> list = JSON.parseArray(arr, LiveUserGiftBean.class);
                return list != null ? list : Collections.emptyList();
            }
        } catch (Exception ignore) {
        }

        return Collections.emptyList();
    }

    private void applyRankList(List<LiveUserGiftBean> list) {
        mAllList.clear();
        if (list != null && !list.isEmpty()) {
            mAllList.addAll(list);
        }

        // Top 1~3
        bindTop(0, mTop1Avatar, mTop1Name, mTop1Votes);
        bindTop(1, mTop2Avatar, mTop2Name, mTop2Votes);
        bindTop(2, mTop3Avatar, mTop3Name, mTop3Votes);

        // 其余列表
        if (mAdapter != null) {
            if (mAllList.size() > 3) {
                mAdapter.setList(mAllList.subList(3, mAllList.size()));
            } else {
                mAdapter.setList(Collections.emptyList());
            }
        }

        // 总云票（简单求和）
        long total = 0L;
        for (int i = 0; i < mAllList.size(); i++) {
            LiveUserGiftBean b = mAllList.get(i);
            total += toLongSafe(b != null ? b.getContribution() : null);
        }
        if (mTotalVotes != null) {
            mTotalVotes.setText(total + " " + CommonAppConfig.getInstance().getVotesName());
        }
    }

    private void bindTop(int index, RoundedImageView avatar, TextView name, TextView votes) {
        if (avatar == null || name == null || votes == null) return;
        if (mAllList.size() <= index) {
            name.setText("--");
            votes.setText("0 " + CommonAppConfig.getInstance().getVotesName());
            return;
        }
        LiveUserGiftBean b = mAllList.get(index);
        ImgLoader.displayAvatar(mContext, b.getAvatar(), avatar);
        name.setText(!TextUtils.isEmpty(b.getUserNiceName()) ? b.getUserNiceName() : "--");
        String c = b.getContribution();
        if (TextUtils.isEmpty(c)) c = "0";
        votes.setText(StringUtil.formatVotes(c) + " " + CommonAppConfig.getInstance().getVotesName());
        avatar.setOnClickListener(v -> {
            if (mContext instanceof LiveActivity) {
                ((LiveActivity) mContext).showUserDialog(b.getId());
            }
        });
    }

    private long toLongSafe(String s) {
        if (TextUtils.isEmpty(s)) return 0L;
        try {
            // 可能带小数，直接按 long 截断
            if (s.contains(".")) {
                return (long) Double.parseDouble(s);
            }
            return Long.parseLong(s);
        } catch (Exception e) {
            return 0L;
        }
    }

    private void updateTabUi() {
        setTabSelected(mTabDay, mRankType == 0);
        setTabSelected(mTabWeek, mRankType == 1);
        setTabSelected(mTabMonth, mRankType == 2);
        setTabSelected(mTabTotal, mRankType == 3);
    }

    private void setTabSelected(TextView tv, boolean selected) {
        if (tv == null) return;
        tv.setSelected(selected);
        tv.setBackgroundResource(selected ? R.drawable.bg_cyber_tab_selected : R.drawable.bg_cyber_tab_unselected);
        tv.setTextColor(selected ? 0xFF0B0F1C : 0xB3FFFFFF);
    }

    @Override
    public void onClick(View v) {
        if (v == null) return;
        int id = v.getId();
        if (id == R.id.btn_back) {
            hide();
            return;
        }
        int newType = mRankType;
        if (id == R.id.tab_day) newType = 0;
        else if (id == R.id.tab_week) newType = 1;
        else if (id == R.id.tab_month) newType = 2;
        else if (id == R.id.tab_total) newType = 3;
        if (newType != mRankType) {
            mRankType = newType;
            updateTabUi();
            requestRank();
        }
    }

    @Override
    public void release() {
        super.release();
        mAllList.clear();
    }

    @Override
    public void hide() {
        if (mContext instanceof LiveContributeActivity) {
            ((LiveContributeActivity) mContext).onBackPressed();
        } else {
            super.hide();
        }
    }

    @Override
    public void onHide() {
        if (CommonAppConfig.LIVE_ROOM_SCROLL && mContext != null && mContext instanceof LiveAudienceActivity) {
            ((LiveAudienceActivity) mContext).setScrollFrozen(false);
        }
    }
}
