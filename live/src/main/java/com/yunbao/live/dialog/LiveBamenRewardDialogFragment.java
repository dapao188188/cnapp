package com.yunbao.live.dialog;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.dialog.AbsDialogFragment;
import com.yunbao.common.event.CoinChangeEvent;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;
import com.yunbao.live.event.FreshFoodGiftEvent;
import com.yunbao.live.event.FreshFoodHistoryEvent;
import com.yunbao.live.http.LiveHttpUtil;

import org.greenrobot.eventbus.EventBus;

import java.util.ArrayList;
import java.util.List;

/**
 * 押八门中奖领取弹窗：点击坦克后弹出，领取的礼物存入背包
 */
public class LiveBamenRewardDialogFragment extends AbsDialogFragment implements View.OnClickListener {

    private static final String ARG_GIFT_ID = "gift_id";
    private static final String ARG_GIFT_NAME = "gift_name";
    private static final String ARG_LUN = "lun";
    private static final String ARG_STREAM = "stream";

    private int mGiftId;
    private String mGiftNameFromSocket;
    private String mLun;
    private String mStream;
    private ImageView mGiftIcon;
    private TextView mGiftName;
    private TextView mBtnReceive;
    private TextView mTotal;
    private RecyclerView mRecycler;
    private RewardDetailAdapter mAdapter;
    private final List<RewardDetailItem> mItems = new ArrayList<>();
    private boolean mAutoClaimTriggered = false;

    public static LiveBamenRewardDialogFragment newInstance(int giftId, String giftName, String lun, String stream) {
        LiveBamenRewardDialogFragment f = new LiveBamenRewardDialogFragment();
        Bundle b = new Bundle();
        b.putInt(ARG_GIFT_ID, giftId);
        b.putString(ARG_GIFT_NAME, giftName);
        b.putString(ARG_LUN, lun);
        b.putString(ARG_STREAM, stream);
        f.setArguments(b);
        return f;
    }

    @Override
    protected int getLayoutId() {
        return R.layout.dialog_bamen_reward;
    }

    @Override
    protected int getDialogStyle() {
        return R.style.dialog2;
    }

    @Override
    protected boolean canCancel() {
        return true;
    }

    @Override
    protected void setWindowAttributes(Window window) {
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = WindowManager.LayoutParams.WRAP_CONTENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = Gravity.CENTER;
        window.setAttributes(params);
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        Bundle b = getArguments();
        if (b != null) {
            mGiftId = b.getInt(ARG_GIFT_ID, 0);
            mGiftNameFromSocket = b.getString(ARG_GIFT_NAME);
            mLun = b.getString(ARG_LUN);
            mStream = b.getString(ARG_STREAM);
        }
        mGiftIcon = findViewById(R.id.iv_gift_icon);
        mGiftName = findViewById(R.id.tv_gift_name);
        mBtnReceive = findViewById(R.id.btn_receive);
        mTotal = findViewById(R.id.tv_total_value);
        mRecycler = findViewById(R.id.recycler_reward_detail);
        if (mRecycler != null) {
            mRecycler.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
            mRecycler.setNestedScrollingEnabled(false);
            mAdapter = new RewardDetailAdapter();
            mRecycler.setAdapter(mAdapter);
        }

        findViewById(R.id.btn_close).setOnClickListener(this);
        mBtnReceive.setOnClickListener(this);

        bindGiftInfo();
    }

    private void bindGiftInfo() {
        if (mGiftId == 0) {
            return;
        }
        // 领取前明细：优先带 lun 查询；若为空再降级为不带 lun（兼容服务端 lun 不匹配 / 未下发）
        requestRewardDetail(mLun, true);
    }

    /**
     * 兼容老版本逻辑：如果服务端没有 GetLingquDetail（或一直为空），弹窗打开即自动调用领取接口获取明细并展示。
     * 说明：旧版 FoodsGiftRewardsDialog 就是在 onActivityCreated 里直接 getFoodsRewards()。
     */
    private void autoClaimIfNeeded() {
        if (mAutoClaimTriggered) return;
        mAutoClaimTriggered = true;
        if (mBtnReceive != null) {
            mBtnReceive.setEnabled(false);
            mBtnReceive.setText("领取中...");
        }
        requestClaim(mLun, true, true);
    }

    private JSONArray getDataArrayCompat(JSONObject parse) {
        if (parse == null) return null;
        // 兼容两种返回：data 可能是 JSONArray，也可能是一个“数组字符串”
        JSONArray arr = parse.getJSONArray("data");
        if (arr != null) return arr;
        String dataStr = parse.getString("data");
        if (!TextUtils.isEmpty(dataStr) && dataStr.trim().startsWith("[")) {
            try {
                return JSON.parseArray(dataStr);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private long parseCoinToLong(Object v) {
        if (v == null) return 0L;
        try {
            if (v instanceof Number) {
                return ((Number) v).longValue();
            }
        } catch (Exception ignored) {
        }
        String s = String.valueOf(v);
        if (TextUtils.isEmpty(s)) return 0L;
        try {
            // 兼容 "1000.00" / "1000.5"
            double d = Double.parseDouble(s);
            return (long) d;
        } catch (Exception ignored) {
        }
        // 去掉非数字字符兜底
        try {
            String cleaned = s.replaceAll("[^0-9.]", "");
            if (TextUtils.isEmpty(cleaned)) return 0L;
            double d = Double.parseDouble(cleaned);
            return (long) d;
        } catch (Exception ignored) {
        }
        return 0L;
    }

    private long computeSubtotal(JSONObject it) {
        if (it == null) return 0L;
        // 优先用服务端 sums（旧版可能是字符串/小数）
        Object sumsObj = it.get("sums");
        long sums = parseCoinToLong(sumsObj);
        if (sums > 0) return sums;
        // 回退：needcoin * num
        long needcoin = parseCoinToLong(it.get("needcoin"));
        int num = 0;
        try {
            num = it.getIntValue("num");
        } catch (Exception ignored) {
        }
        if (needcoin > 0 && num > 0) {
            return needcoin * (long) num;
        }
        return 0L;
    }

    private void requestRewardDetail(String lun, boolean allowFallback) {
        final boolean[] calledSuccess = {false};
        LiveHttpUtil.getFoodsRewardsDetail(mGiftId, lun, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                calledSuccess[0] = true;
                if (code == 0 && info != null && info.length > 0) {
                    try {
                        JSONObject parse = JSON.parseObject(info[0]);
                        JSONArray arr = getDataArrayCompat(parse);
                        mItems.clear();
                        long total = 0L;
                        if (arr != null) {
                            for (int i = 0; i < arr.size(); i++) {
                                JSONObject it = arr.getJSONObject(i);
                                if (it == null) continue;
                                RewardDetailItem item = new RewardDetailItem();
                                item.giftId = it.getIntValue("giftid");
                                item.giftName = it.getString("giftname");
                                item.giftIcon = it.getString("gifticon");
                                item.num = it.getIntValue("num");
                                item.sums = computeSubtotal(it);
                                total += item.sums;
                                mItems.add(item);
                            }
                        }

                        // 标题：显示“中奖奖励”
                        if (mGiftName != null) {
                            mGiftName.setText(WordUtil.getString(R.string.bamen_reward_title));
                        }

                        // 大图：用第一条奖励礼物（更直观），没有则用兜底
                        if (mGiftIcon != null) {
                            if (!mItems.isEmpty() && !TextUtils.isEmpty(mItems.get(0).giftIcon)) {
                                ImgLoader.display(mContext, mItems.get(0).giftIcon, mGiftIcon);
                            } else {
                                int fallbackRes = LiveBamenRewardUiMapper.getUnitIconRes(mGiftId);
                                if (fallbackRes != 0) {
                                    mGiftIcon.setImageResource(fallbackRes);
                                }
                            }
                        }

                        if (mAdapter != null) {
                            mAdapter.notifyDataSetChanged();
                        }

                        if (mTotal != null) {
                            String coinName = CommonAppConfig.getInstance().getCoinName();
                            mTotal.setText("总价值: " + total + " " + coinName);
                        }

                        // 旧版逻辑：允许直接领取（不因明细接口为空而禁用），避免“真中奖但明细延迟导致无法点击领取”
                        if (mBtnReceive != null) {
                            mBtnReceive.setEnabled(true);
                        }

                        // 明细为空：降级再查一次（不带 lun）
                        if (allowFallback && (arr == null || arr.size() == 0) && !TextUtils.isEmpty(lun)) {
                            requestRewardDetail(null, false);
                        }
                        // 若明细依旧为空，自动按旧版逻辑领取以拿到明细
                        if ((arr == null || arr.size() == 0) && (TextUtils.isEmpty(lun) || !allowFallback)) {
                            autoClaimIfNeeded();
                        }
                    } catch (Exception ignored) {
                        if (allowFallback && !TextUtils.isEmpty(lun)) {
                            requestRewardDetail(null, false);
                        } else {
                            autoClaimIfNeeded();
                        }
                    }
                } else {
                    if (allowFallback && !TextUtils.isEmpty(lun)) {
                        requestRewardDetail(null, false);
                    } else {
                        autoClaimIfNeeded();
                    }
                }
            }

            @Override
            public void onFinish() {
                super.onFinish();
                // 关键：当前服务器可能未部署 GetLingquDetail（ret!=200 时不会走 onSuccess，只会走 onFinish）
                if (!calledSuccess[0]) {
                    if (allowFallback && !TextUtils.isEmpty(lun)) {
                        requestRewardDetail(null, false);
                        return;
                    }
                    // 明细接口不可用：直接按旧版逻辑自动领取获取明细
                    autoClaimIfNeeded();
                }
            }
        });
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_close) {
            dismiss();
        } else if (id == R.id.btn_receive) {
            receiveReward();
        }
    }

    private void receiveReward() {
        if (mGiftId == 0) {
            return;
        }
        if (mBtnReceive != null) {
            mBtnReceive.setEnabled(false);
        }
        requestClaim(mLun, true, false);
    }

    private void requestClaim(String lun, boolean allowFallback, boolean silent) {
        LiveHttpUtil.getFoodsRewards(mGiftId, lun, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    // 尝试同步 coin（如果接口返回）
                    try {
                        if (info != null && info.length > 0) {
                            JSONObject obj = JSON.parseObject(info[0]);
                            String coin = obj.getString("coin");
                            if (coin != null) {
                                if (CommonAppConfig.getInstance().getUserBean() != null) {
                                    CommonAppConfig.getInstance().getUserBean().setCoin(coin);
                                }
                                EventBus.getDefault().post(new CoinChangeEvent(coin));
                            }
                        }
                    } catch (Exception ignored) {
                    }

                    if (!silent) {
                        ToastUtil.show(msg != null && msg.length() > 0 ? msg : WordUtil.getString(R.string.bamen_reward_receive_success));
                    }
                    // 刷新背包与开奖记录
                    EventBus.getDefault().post(new FreshFoodGiftEvent());
                    EventBus.getDefault().post(new FreshFoodHistoryEvent());
                    // 通知押八门弹窗：领取成功，立即还原坦克并防止重复领取
                    EventBus.getDefault().post(new LiveBamenGameFragment.BamenRewardClaimedEvent(mGiftId, lun, mStream));

                    // 兼容旧版：领取接口本身返回 data 明细，直接渲染出来（不再秒关闭弹窗）
                    try {
                        if (info != null && info.length > 0) {
                            JSONObject parse = JSON.parseObject(info[0]);
                            JSONArray arr = getDataArrayCompat(parse);
                            if (arr != null) {
                                mItems.clear();
                                long total = 0L;
                                for (int i = 0; i < arr.size(); i++) {
                                    JSONObject it = arr.getJSONObject(i);
                                    if (it == null) continue;
                                    RewardDetailItem item = new RewardDetailItem();
                                    item.giftId = it.getIntValue("giftid");
                                    item.giftName = it.getString("giftname");
                                    item.giftIcon = it.getString("gifticon");
                                    item.num = it.getIntValue("num");
                                    item.sums = computeSubtotal(it);
                                    total += item.sums;
                                    mItems.add(item);
                                }
                                if (mAdapter != null) {
                                    mAdapter.notifyDataSetChanged();
                                }
                                if (mTotal != null) {
                                    String coinName = CommonAppConfig.getInstance().getCoinName();
                                    mTotal.setText("总价值: " + total + " " + coinName);
                                }
                            }
                        }
                    } catch (Exception ignored) {
                    }

                    if (mBtnReceive != null) {
                        mBtnReceive.setEnabled(false);
                        mBtnReceive.setText("已领取");
                    }
                } else {
                    // lun 不匹配：自动降级重试一次（不带 lun）
                    if (allowFallback && !TextUtils.isEmpty(lun) && !TextUtils.isEmpty(msg) && msg.contains("暂无可领取")) {
                        requestClaim(null, false, silent);
                        return;
                    }
                    if (!silent) {
                        ToastUtil.show(msg);
                    }
                    // 兜底：若服务端返回“暂无可领取奖励”，说明客户端误判出了坦克（或奖励已被领走/异常），
                    // 必须清理坦克与 pending，否则会一直卡住无法下注。
                    if (!TextUtils.isEmpty(msg) && msg.contains("暂无可领取")) {
                        // 同步刷新礼物列表，避免宝箱状态不一致
                        EventBus.getDefault().post(new FreshFoodGiftEvent());
                        EventBus.getDefault().post(new FreshFoodHistoryEvent());
                        EventBus.getDefault().post(new LiveBamenGameFragment.BamenRewardClaimedEvent(mGiftId, lun, mStream));
                        dismiss();
                    }
                }
            }

            @Override
            public void onFinish() {
                if (mBtnReceive != null) {
                    // 自动领取模式下，成功会被置为“已领取”，这里不再强行打开
                    if (!mAutoClaimTriggered) {
                        mBtnReceive.setEnabled(true);
                    }
                }
            }
        });
    }

    private static class RewardDetailItem {
        int giftId;
        String giftName;
        String giftIcon;
        int num;
        long sums;
    }

    private class RewardDetailAdapter extends RecyclerView.Adapter<RewardDetailAdapter.Vh> {
        @Override
        public Vh onCreateViewHolder(android.view.ViewGroup parent, int viewType) {
            View v = android.view.LayoutInflater.from(parent.getContext()).inflate(R.layout.item_bamen_reward_detail, parent, false);
            return new Vh(v);
        }

        @Override
        public void onBindViewHolder(Vh holder, int position) {
            RewardDetailItem item = mItems.get(position);
            if (!TextUtils.isEmpty(item.giftIcon)) {
                ImgLoader.display(mContext, item.giftIcon, holder.iv);
            }
            holder.tvName.setText(!TextUtils.isEmpty(item.giftName) ? item.giftName : String.valueOf(item.giftId));
            holder.tvCount.setText("x" + item.num);
            holder.tvSubtotal.setText(String.valueOf(item.sums));
        }

        @Override
        public int getItemCount() {
            return mItems.size();
        }

        class Vh extends RecyclerView.ViewHolder {
            ImageView iv;
            TextView tvName;
            TextView tvCount;
            TextView tvSubtotal;

            Vh(View itemView) {
                super(itemView);
                iv = itemView.findViewById(R.id.iv_icon);
                tvName = itemView.findViewById(R.id.tv_name);
                tvCount = itemView.findViewById(R.id.tv_count);
                tvSubtotal = itemView.findViewById(R.id.tv_subtotal);
            }
        }
    }
}


