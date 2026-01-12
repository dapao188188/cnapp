package com.yunbao.live.dialog;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.widget.TextView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.dialog.AbsDialogFragment;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.live.R;
import com.yunbao.live.http.LiveHttpConsts;
import com.yunbao.live.http.LiveHttpUtil;

/**
 * 全站转盘活动（60秒一局，下注：1000/2000/3000/5000/10000/15000）
 */
public class GlobalTurntableDialogFragment extends AbsDialogFragment implements View.OnClickListener {

    private TextView mTvCountdown;
    private TextView mTvPot;
    private TextView mTvMyBet;
    private TextView mTvLastWinners;
    private TextView mTvLastWinnersMarquee;
    private View mBtn1000;
    private View mBtn2000;
    private View mBtn3000;
    private View mBtn5000;
    private View mBtn10000;
    private View mBtn15000;

    private final Handler mHandler = new Handler(Looper.getMainLooper());

    private long mServerOffsetSec; // server_time - local_time
    private long mEndTimeSec;
    private String mRoundId;
    private boolean mRequesting;
    private boolean mStateReady;
    private boolean mBetting;
    private ObjectAnimator mCountdownPulseAnimator;

    private final Runnable mTickRunnable = new Runnable() {
        @Override
        public void run() {
            updateCountdownUI();
            mHandler.postDelayed(this, 1000);
        }
    };

    private final Runnable mRefreshRunnable = new Runnable() {
        @Override
        public void run() {
            requestState();
            mHandler.postDelayed(this, 3000);
        }
    };

    @Override
    protected int getLayoutId() {
        return R.layout.dialog_global_turntable;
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
        window.setWindowAnimations(R.style.bottomToTopAnim);
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = Gravity.BOTTOM;
        window.setAttributes(params);
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mTvCountdown = findViewById(R.id.tv_countdown);
        mTvPot = findViewById(R.id.tv_pot);
        mTvMyBet = findViewById(R.id.tv_my_bet);
        mTvLastWinners = findViewById(R.id.tv_last_winners);
        mTvLastWinnersMarquee = findViewById(R.id.tv_last_winners_marquee);
        mBtn1000 = findViewById(R.id.btn_bet_1000);
        mBtn2000 = findViewById(R.id.btn_bet_2000);
        mBtn3000 = findViewById(R.id.btn_bet_3000);
        mBtn5000 = findViewById(R.id.btn_bet_5000);
        mBtn10000 = findViewById(R.id.btn_bet_10000);
        mBtn15000 = findViewById(R.id.btn_bet_15000);

        if (mBtn1000 != null) mBtn1000.setOnClickListener(this);
        if (mBtn2000 != null) mBtn2000.setOnClickListener(this);
        if (mBtn3000 != null) mBtn3000.setOnClickListener(this);
        if (mBtn5000 != null) mBtn5000.setOnClickListener(this);
        if (mBtn10000 != null) mBtn10000.setOnClickListener(this);
        if (mBtn15000 != null) mBtn15000.setOnClickListener(this);
        View btnClose = findViewById(R.id.btn_close);
        if (btnClose != null) btnClose.setOnClickListener(this);

        // 初始状态：加载中，按钮禁用
        mStateReady = false;
        mBetting = false;
        if (mTvCountdown != null) {
            mTvCountdown.setText("倒计时：--");
            mTvCountdown.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    requestState();
                }
            });
        }
        if (mTvPot != null) {
            mTvPot.setText("本局奖池：加载中...");
            mTvPot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    requestState();
                }
            });
        }
        if (mTvMyBet != null) {
            mTvMyBet.setText("我的下注：--");
        }
        if (mTvLastWinnersMarquee != null) {
            mTvLastWinnersMarquee.setText(" ");
            mTvLastWinnersMarquee.setSelected(true); // marquee 需要 selected=true
        }
        setBetButtonsEnabled(false);
        requestState();
        mHandler.removeCallbacks(mTickRunnable);
        mHandler.post(mTickRunnable);
        mHandler.removeCallbacks(mRefreshRunnable);
        mHandler.postDelayed(mRefreshRunnable, 1500);
    }

    @Override
    public void onDestroy() {
        LiveHttpUtil.cancel(LiveHttpConsts.GLOBAL_TURNTABLE_STATE);
        LiveHttpUtil.cancel(LiveHttpConsts.GLOBAL_TURNTABLE_BET);
        mHandler.removeCallbacksAndMessages(null);
        stopCountdownPulse();
        super.onDestroy();
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_close) {
            dismiss();
            return;
        }
        if (!CommonAppConfig.getInstance().isLogin()) {
            ToastUtil.show("请先登录");
            return;
        }
        if (!mStateReady) {
            ToastUtil.show("活动加载中，请稍后");
            requestState();
            return;
        }
        if (getLeftSeconds() <= 0) {
            ToastUtil.show("本局已结束，请稍后");
            requestState();
            return;
        }
        if (id == R.id.btn_bet_1000) {
            bet(1000);
        } else if (id == R.id.btn_bet_2000) {
            bet(2000);
        } else if (id == R.id.btn_bet_3000) {
            bet(3000);
        } else if (id == R.id.btn_bet_5000) {
            bet(5000);
        } else if (id == R.id.btn_bet_10000) {
            bet(10000);
        } else if (id == R.id.btn_bet_15000) {
            bet(15000);
        }
    }

    private void requestState() {
        if (mRequesting) return;
        mRequesting = true;
        LiveHttpUtil.globalTurntableState(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                mRequesting = false;
                if (code != 0) {
                    if (!TextUtils.isEmpty(msg)) {
                        ToastUtil.show(msg);
                    } else {
                        ToastUtil.show("活动暂不可用");
                    }
                    mStateReady = false;
                    setBetButtonsEnabled(false);
                    if (mTvPot != null) {
                        mTvPot.setText("本局奖池：加载失败（点击重试）");
                    }
                    return;
                }
                if (info == null || info.length == 0 || TextUtils.isEmpty(info[0])) {
                    mStateReady = false;
                    setBetButtonsEnabled(false);
                    if (mTvPot != null) {
                        mTvPot.setText("本局奖池：加载失败（点击重试）");
                    }
                    return;
                }
                JSONObject obj = null;
                try {
                    obj = JSON.parseObject(info[0]);
                } catch (Exception e) {
                    LogUtil.e("GlobalTurntableDialogFragment", "parse globalState failed: " + e.getMessage());
                }
                if (obj == null) return;

                mRoundId = obj.getString("round_id");
                // 兼容不同字段命名：server_time / serverTime；end_time / endTime / endtime
                long serverTime = getLong(obj, "server_time", "serverTime", "servertime");
                mEndTimeSec = getLong(obj, "end_time", "endTime", "endtime");
                long localNow = System.currentTimeMillis() / 1000L;
                if (serverTime > 0) {
                    mServerOffsetSec = serverTime - localNow;
                }

                String pot = obj.getString("pot_coin");
                String myBet = obj.getString("my_total_bet");
                String participants = obj.getString("participants");

                if (mTvPot != null) {
                    mTvPot.setText("本局奖池：" + pot + " 钻石（参与人数" + participants + "）");
                }
                if (mTvMyBet != null) {
                    mTvMyBet.setText("我的参与：" + myBet + " 钻石");
                }

                mStateReady = mEndTimeSec > 0;
                setBetButtonsEnabled(mStateReady && !mBetting && getLeftSeconds() > 0);
                updateCountdownUI();
                updateLastWinnersUI(obj);
            }

            @Override
            public void onError() {
                mRequesting = false;
                mStateReady = false;
                setBetButtonsEnabled(false);
                ToastUtil.show("网络错误，活动暂不可用");
                if (mTvPot != null) {
                    mTvPot.setText("本局奖池：网络错误（点击重试）");
                }
            }

            @Override
            public void onFinish() {
                // 关键兜底：FuelRequest 在 ret!=200 / data解析失败 时不会回调 onSuccess/onError
                // 这里确保不“卡死请求中”，并给出可见提示。
                if (mRequesting) {
                    mRequesting = false;
                    mStateReady = false;
                    setBetButtonsEnabled(false);
                    if (mTvPot != null) {
                        mTvPot.setText("本局奖池：接口未返回有效数据（点击重试）");
                    }
                }
                super.onFinish();
            }
        });
    }

    private void updateLastWinnersUI(JSONObject obj) {
        if (mTvLastWinners == null || obj == null) return;
        String lastRoundId = obj.getString("last_round_id");
        JSONArray arr = obj.getJSONArray("last_winners");
        if (TextUtils.isEmpty(lastRoundId) || arr == null || arr.size() == 0) {
            mTvLastWinners.setText("上局入选：暂无");
            if (mTvLastWinnersMarquee != null) {
                mTvLastWinnersMarquee.setText(" ");
                mTvLastWinnersMarquee.setSelected(false);
            }
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("上局入选（回合 ").append(lastRoundId).append("）：");
        int size = Math.min(arr.size(), 10);
        for (int i = 0; i < size; i++) {
            JSONObject w = arr.getJSONObject(i);
            if (w == null) continue;
            sb.append("\nUID ").append(w.getString("uid")).append(" +").append(w.getString("prize"));
        }
        if (arr.size() > size) {
            sb.append("\n... 还有").append(arr.size() - size).append("人");
        }
        mTvLastWinners.setText(sb.toString());

        // 跑马灯：一行摘要，增强“酷炫感”
        if (mTvLastWinnersMarquee != null) {
            StringBuilder marquee = new StringBuilder();
            marquee.append("上局入选 回合 ").append(lastRoundId).append("  ");
            int size2 = Math.min(arr.size(), 20);
            for (int i = 0; i < size2; i++) {
                JSONObject w = arr.getJSONObject(i);
                if (w == null) continue;
                if (i > 0) marquee.append("  |  ");
                marquee.append("UID ").append(w.getString("uid")).append(" +").append(w.getString("prize"));
            }
            if (arr.size() > size2) {
                marquee.append("  |  ... +").append(arr.size() - size2).append("人");
            }
            mTvLastWinnersMarquee.setText(marquee.toString());
            mTvLastWinnersMarquee.setSelected(true);
        }
    }

    private void updateCountdownUI() {
        if (mTvCountdown == null) return;
        long left = getLeftSeconds();
        if (!mStateReady) {
            mTvCountdown.setText("倒计时：--");
            stopCountdownPulse();
            return;
        }
        if (left < 0) left = 0;
        mTvCountdown.setText("倒计时：" + left + " 秒");
        updateCountdownPulse(left);
        if (left <= 0) {
            setBetButtonsEnabled(false);
        }
    }

    private void bet(final int coin) {
        if (mBetting) return;
        mBetting = true;
        setBetButtonsEnabled(false);
        LiveHttpUtil.globalTurntableBet(coin, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                ToastUtil.show(msg);
                mBetting = false;
                if (code == 0) {
                    // 下注成功后立即刷新
                    requestState();
                } else {
                    setBetButtonsEnabled(mStateReady && getLeftSeconds() > 0);
                }
            }

            @Override
            public void onError() {
                mBetting = false;
                ToastUtil.show("网络错误，请稍后重试");
                setBetButtonsEnabled(mStateReady && getLeftSeconds() > 0);
            }

            @Override
            public void onFinish() {
                // 同 requestState：兜底防止“下注中”卡死
                if (mBetting) {
                    mBetting = false;
                    setBetButtonsEnabled(mStateReady && getLeftSeconds() > 0);
                }
                super.onFinish();
            }
        });
    }

    private void setBetButtonsEnabled(boolean enabled) {
        if (mBtn1000 != null) mBtn1000.setEnabled(enabled);
        if (mBtn2000 != null) mBtn2000.setEnabled(enabled);
        if (mBtn3000 != null) mBtn3000.setEnabled(enabled);
        if (mBtn5000 != null) mBtn5000.setEnabled(enabled);
        if (mBtn10000 != null) mBtn10000.setEnabled(enabled);
        if (mBtn15000 != null) mBtn15000.setEnabled(enabled);
    }

    private long getLeftSeconds() {
        if (mEndTimeSec <= 0) return 0;
        long localNow = System.currentTimeMillis() / 1000L;
        long now = localNow + mServerOffsetSec;
        return mEndTimeSec - now;
    }

    private long getLong(JSONObject obj, String... keys) {
        if (obj == null || keys == null) return 0;
        for (String k : keys) {
            if (TextUtils.isEmpty(k)) continue;
            try {
                long v = obj.getLongValue(k);
                if (v > 0) return v;
                String s = obj.getString(k);
                if (!TextUtils.isEmpty(s)) {
                    try {
                        v = Long.parseLong(s);
                        if (v > 0) return v;
                    } catch (Exception ignore) {
                    }
                }
            } catch (Exception ignore) {
            }
        }
        return 0;
    }

    private void updateCountdownPulse(long leftSeconds) {
        if (mTvCountdown == null) return;
        if (leftSeconds <= 0) {
            stopCountdownPulse();
            mTvCountdown.setAlpha(1f);
            return;
        }
        // <=10 秒开始霓虹呼吸；<=3 秒加速
        if (leftSeconds <= 10) {
            startCountdownPulse(leftSeconds <= 3 ? 420 : 800);
        } else {
            stopCountdownPulse();
            mTvCountdown.setAlpha(1f);
        }
    }

    private void startCountdownPulse(long durationMs) {
        if (mTvCountdown == null) return;
        if (mCountdownPulseAnimator != null) {
            // 需要变更频率
            if (mCountdownPulseAnimator.getDuration() == durationMs && mCountdownPulseAnimator.isRunning()) {
                return;
            }
            stopCountdownPulse();
        }
        mCountdownPulseAnimator = ObjectAnimator.ofFloat(mTvCountdown, "alpha", 1f, 0.35f, 1f);
        mCountdownPulseAnimator.setDuration(durationMs);
        mCountdownPulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        mCountdownPulseAnimator.setInterpolator(new LinearInterpolator());
        mCountdownPulseAnimator.start();
    }

    private void stopCountdownPulse() {
        try {
            if (mCountdownPulseAnimator != null) {
                mCountdownPulseAnimator.cancel();
                mCountdownPulseAnimator = null;
            }
        } catch (Exception ignore) {
        }
    }
}


