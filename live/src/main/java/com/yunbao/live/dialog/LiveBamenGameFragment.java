package com.yunbao.live.dialog;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.animation.Animator;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.text.TextUtils;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.net.Uri;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.view.animation.AccelerateDecelerateInterpolator;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.LiveGiftBean;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.dialog.AbsDialogFragment;
import com.yunbao.common.event.CoinChangeEvent;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.bean.LiveAnimalWinBean;
import com.yunbao.live.bean.LiveReceiveGiftBean;
import com.yunbao.live.http.LiveHttpUtil;
import com.yunbao.live.event.FreshFoodHistoryEvent;
import com.yunbao.live.event.FreshFoodGiftEvent;
import com.yunbao.live.event.MeishiKaiEvent;
import com.yunbao.live.livegame.luckpan.bean.FoodsGiftRewardsBean;
import com.yunbao.live.utils.SoundPoolManager;
import com.yunbao.common.utils.SpUtil;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/**
 * 押八门游戏对话框
 */
public class LiveBamenGameFragment extends AbsDialogFragment implements View.OnClickListener {

    private String mLiveUid;
    private String mStream;
    
    private TextView mGameStage;
    private TextView mGameTime;
    private ImageView mCommanderIcon;
    private View mCommanderShine;
    private View mStageShine;
    private TextView mCoin;
    private View mMarqueeOverlay;
    private FrameLayout mMarqueeParent;
    private RecyclerView mRecordsRecycler;
    private ImageView mWinAnimal;
    private BamenRecordAdapter mRecordAdapter;
    
    private View[] mUnitButtons = new View[8]; // 8个兵种按钮
    private ImageView[] mUnitOverlays = new ImageView[8]; // 8个选中覆盖层
    private ImageView[] mUnitIcons = new ImageView[8]; // 8个格子的主图标（士兵/坦克）
    private TextView[] mUnitPriceText = new TextView[8]; // 8个格子的下注钻石
    private TextView[] mChipButtons = new TextView[5]; // 5个筹码按钮
    private TextView mSendButton;
    
    private int mCurrentStatus = -1; // 0:准备战斗 1:开始战斗 2:战斗揭晓
    private int mLastStatus = -1;
    private int mLastMeishiGiftType = 0;
    private int mSelectedUnit = -1; // 当前选中的兵种 (0-7)
    private int mSelectedChip = 1; // 当前选中的筹码数量
    // 本局累计下注（客户端侧仅做体验拦截；最终以服务端校验为准）
    private static final int MAX_BET_PER_ROUND = 520;
    private int mBetSumThisRound = 0;

    private CountDownTimer mCountDownTimer;
    /**
     * 人性化倒计时展示：客户端不再显示整轮 60s，而只显示“准备战斗→开始战斗”的倒计时（默认 30s）。
     * 由于 socket 目前只下发 lasttime(剩余秒)，这里用阶段变化 + lasttime 做推断（无需改协议）。
     */
    private int mRoundSecGuess = 60;
    private int mLockSecGuess = 30;
    private Animator mGameTimeAnim;
    private Handler mUiHandler = new Handler(Looper.getMainLooper());
    private Runnable mMarqueeRunnable;
    private int mMarqueeIndex = 0;
    private boolean mMarqueeSoundReady = false;
    private int mTickSoundIndex = 0;
    private long mLastTickPlayMs = 0L;
    private String mWinSoundPlayedLun = null; // 防止同一期重复播放中奖音效
    private static final int DETAIL_VERIFY_MAX_RETRY = 12;
    private static final long DETAIL_VERIFY_RETRY_DELAY_MS = 450L;

    private int mCurrentWinGiftId = 0;
    private int mCurrentWinIndex = -1;
    private AnimatorSet mTankAnim;
    private Runnable mShowTankTask;

    private static final long REVEAL_TANK_DELAY_MS = 260L;

    /**
     * 开奖记录（12期）自动刷新兜底：
     * - 正常情况下由 socket 开奖事件触发 FreshFoodHistoryEvent -> loadRecords()
     * - 但在部分场景（聊天室/网络抖动/事件丢失）会导致不触发，从而“记录不动”
     * 这里在弹窗可见期间每 10 秒刷新一次。
     */
    private Runnable mRecordsAutoRefreshTask;
    private static final long RECORDS_AUTO_REFRESH_MS = 10_000L;

    /**
     * 坦克(宝箱)入口展示规则：
     * 以 Delicacy.GetDelicacy 返回的 giftlist[].baoxian == 1 为准（服务器存在未领取 start=0 记录才算“个人中奖”）。
     * 注意：meishijingsai_kai_yu / MEISHI_OPEN_YU 是全员广播的预开奖信息，不能当作个人中奖。
     */
    private int mUserWinGiftId = 0;
    private String mUserWinGiftName = null;
    private String mUserWinLun = null;
    private int mKaiGiftId = 0;
    private String mKaiGiftName = null;
    private String mKaiLun = null;
    private boolean mCheckedBaoxianThisRound = false;

    private String getLegacyPendingKey() {
        // 旧版本只按 stream 存，存在“切换账号互相污染”的风险
        return "bamen_pending_" + (TextUtils.isEmpty(mStream) ? "0" : mStream);
    }

    private String getPendingKey() {
        // 按 uid + stream 维度保存待领取，避免同设备切换账号互相污染
        String uid = CommonAppConfig.getInstance().getUid();
        if (TextUtils.isEmpty(uid)) uid = "0";
        return "bamen_pending_" + uid + "_" + (TextUtils.isEmpty(mStream) ? "0" : mStream);
    }

    private String getLegacyClaimedKey(String lun) {
        return "bamen_claimed_" + (TextUtils.isEmpty(mStream) ? "0" : mStream) + "_" + (TextUtils.isEmpty(lun) ? "0" : lun);
    }

    private String getClaimedKey(String lun) {
        String uid = CommonAppConfig.getInstance().getUid();
        if (TextUtils.isEmpty(uid)) uid = "0";
        return "bamen_claimed_" + uid + "_" + (TextUtils.isEmpty(mStream) ? "0" : mStream) + "_" + (TextUtils.isEmpty(lun) ? "0" : lun);
    }

    private boolean isClaimed(String lun) {
        if (TextUtils.isEmpty(lun)) return false;
        boolean claimed = SpUtil.getInstance().getBooleanValue(getClaimedKey(lun), false);
        if (!claimed) {
            // 兼容旧 key：若旧 key 已领取，迁移到新 key
            boolean legacy = SpUtil.getInstance().getBooleanValue(getLegacyClaimedKey(lun), false);
            if (legacy) {
                SpUtil.getInstance().setBooleanValue(getClaimedKey(lun), true);
                return true;
            }
        }
        return claimed;
    }

    private void savePendingWin(int giftId, String giftName, String lun) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("giftId", giftId);
            obj.put("giftName", giftName);
            obj.put("lun", lun);
            obj.put("uid", CommonAppConfig.getInstance().getUid());
            SpUtil.getInstance().setStringValue(getPendingKey(), obj.toJSONString());
        } catch (Exception ignored) {
        }
    }

    private JSONObject loadPendingWin() {
        try {
            String s = SpUtil.getInstance().getStringValue(getPendingKey());
            if (!TextUtils.isEmpty(s)) {
                JSONObject obj = JSON.parseObject(s);
                // 校验 uid，避免跨账号污染
                String uid = obj != null ? obj.getString("uid") : null;
                if (!TextUtils.isEmpty(uid) && uid.equals(CommonAppConfig.getInstance().getUid())) {
                    return obj;
                }
                // 无 uid 或 uid 不匹配：视为脏数据，清理
                clearPendingWin();
                return null;
            }
            // 新 key 没有时，清理旧 key（旧 key 没有 uid，无法安全迁移）
            String legacy = SpUtil.getInstance().getStringValue(getLegacyPendingKey());
            if (!TextUtils.isEmpty(legacy)) {
                SpUtil.getInstance().removeValue(getLegacyPendingKey());
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void clearPendingWin() {
        SpUtil.getInstance().removeValue(getPendingKey());
        // 同时清理旧 key，避免切换账号后遗留
        SpUtil.getInstance().removeValue(getLegacyPendingKey());
    }

    /**
     * 是否存在未领取的 pending（跨局/重进面板也应保留）
     */
    private boolean restorePendingUnclaimedIfNeeded() {
        if (mUserWinGiftId > 0 && !TextUtils.isEmpty(mUserWinLun)
                && !isClaimed(mUserWinLun)) {
            // 若 giftId 不属于八门格子，避免“锁住但不显示坦克”的死局：直接清理
            if (giftIdToIndex(mUserWinGiftId) < 0) {
                clearTankIfAny(true);
                return false;
            }
            return true;
        }
        JSONObject pending = loadPendingWin();
        if (pending == null) {
            return false;
        }
        int gid = pending.getIntValue("giftId");
        String lun = pending.getString("lun");
        if (gid <= 0 || TextUtils.isEmpty(lun)) {
            clearPendingWin();
            return false;
        }
        // 若 giftId 不属于八门格子，避免“锁住但不显示坦克”的死局：直接清理
        if (giftIdToIndex(gid) < 0) {
            clearPendingWin();
            return false;
        }
        if (isClaimed(lun)) {
            clearPendingWin();
            return false;
        }
        mUserWinGiftId = gid;
        mUserWinGiftName = pending.getString("giftName");
        mUserWinLun = lun;
        return true;
    }

    private boolean hasUnclaimedPending() {
        return restorePendingUnclaimedIfNeeded();
    }

    /**
     * 未领取时：禁止继续押注（所有士兵不可押），只能点击坦克领取
     */
    private void applyPendingLockUiIfNeeded(boolean respectRevealDelay) {
        if (!hasUnclaimedPending()) {
            return;
        }
        // 再兜底一次：异常 giftId 直接解锁，避免卡死
        if (mUserWinGiftId <= 0 || giftIdToIndex(mUserWinGiftId) < 0) {
            clearTankIfAny(true);
            enableBetting(mCurrentStatus == 0);
            return;
        }
        // 未领取时，不允许继续下注/选择
        clearSelectedUnitUI();
        enableBetting(false);
        if (mSendButton != null) {
            mSendButton.setEnabled(false);
        }
        // 揭晓阶段若是“本局揭晓”则由 scheduleShowTank 衔接动画（延迟出现坦克）
        if (respectRevealDelay && mCurrentStatus == 2
                && mUserWinGiftId > 0
                && mUserWinGiftId == mLastMeishiGiftType
                && !TextUtils.isEmpty(mKaiLun)
                && TextUtils.equals(mKaiLun, mUserWinLun)) {
            return;
        }
        // 其他情况：校验是否真的有可领取明细，避免“没押也出坦克”；若网络异常则仍展示坦克让用户点击领取兜底
        verifyRewardDetailThenShowTank(mUserWinGiftId, mUserWinLun, 0, false, false);
    }

    /**
     * 校验 GetLingquDetail 是否有明细后再展示坦克。
     * - 确认有明细：展示坦克
     * - 确认无明细：清理 pending 并解锁
     * - 请求异常：不清理（避免误杀真中奖），直接展示坦克（领取弹窗会兜底处理“暂无可领取奖励”）
     */
    private void verifyRewardDetailThenShowTank(int giftId, String lun, int attempt, boolean tryPlayWinSound, boolean strictNoRewardClear) {
        // giftId 异常：不锁死用户，直接清理 pending 让其可下注（领奖可从礼物面板入口尝试）
        if (giftId <= 0 || giftIdToIndex(giftId) < 0) {
            clearTankIfAny(true);
            enableBetting(mCurrentStatus == 0);
            return;
        }
        if (TextUtils.isEmpty(lun)) {
            setTankAtWin(giftId, tryPlayWinSound);
            return;
        }
        LiveHttpUtil.getFoodsRewardsDetail(giftId, lun, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                boolean confirmedEmpty = false;
                boolean confirmedHas = false;
                boolean requestOk = (code == 0);
                if (code == 0 && info != null && info.length > 0) {
                    try {
                        JSONObject parse = JSON.parseObject(info[0]);
                        JSONArray arr = parse.getJSONArray("data");
                        if (arr != null && !arr.isEmpty()) {
                            confirmedHas = true;
                        } else {
                            confirmedEmpty = true;
                        }
                    } catch (Exception ignored) {
                        // 解析失败按非严格处理
                    }
                }

                if (confirmedHas) {
                    setTankAtWin(giftId, tryPlayWinSound);
                    return;
                }

                if (confirmedEmpty && requestOk) {
                    // 揭晓瞬间可能存在日志落库延迟：允许重试几次
                    boolean canRetry = mCurrentStatus == 2
                            && giftId == mLastMeishiGiftType
                            && attempt < DETAIL_VERIFY_MAX_RETRY;
                    if (canRetry) {
                        if (mUiHandler != null) {
                            mUiHandler.postDelayed(() ->
                                    verifyRewardDetailThenShowTank(giftId, lun, attempt + 1, tryPlayWinSound, strictNoRewardClear),
                                    DETAIL_VERIFY_RETRY_DELAY_MS);
                        }
                        return;
                    }
                    // 仍为空：再拉一次 baoxian 复核（避免“真实中奖但明细落库更慢”导致不出坦克）
                    recheckBaoxianThenDecide(giftId, lun, tryPlayWinSound);
                    return;
                }

                // 请求失败/非严格：不清理，直接展示坦克（让用户点领取兜底）
                setTankAtWin(giftId, tryPlayWinSound);
            }
        });
    }

    private void recheckBaoxianThenDecide(int giftId, String lun, boolean tryPlayWinSound) {
        int liveType = 0;
        try {
            if (getActivity() instanceof LiveActivity) {
                liveType = ((LiveActivity) getActivity()).isChatRoom() ? 1 : 0;
            }
        } catch (Exception ignored) {
        }
        final int finalLiveType = liveType;
        LiveHttpUtil.getFoodsBackpack(finalLiveType, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                boolean hasBaoxian = false;
                if (code == 0 && info != null && info.length > 0) {
                    try {
                        JSONObject obj = JSON.parseObject(info[0]);
                        JSONArray giftList = obj.getJSONArray("giftlist");
                        if (giftList != null) {
                            for (int i = 0; i < giftList.size(); i++) {
                                JSONObject it = giftList.getJSONObject(i);
                                if (it == null) continue;
                                int gid = it.getIntValue("giftid");
                                int bx = it.getIntValue("baoxian");
                                if (gid == giftId && bx == 1) {
                                    hasBaoxian = true;
                                    break;
                                }
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
                if (hasBaoxian) {
                    // baoxian 仍为 1：认为真实中奖，直接出坦克（领奖弹窗会再次拉明细）
                    setTankAtWin(giftId, tryPlayWinSound);
                } else {
                    // baoxian 已为 0：清理 pending，避免假坦克/卡死
                    if (mUserWinGiftId == giftId && TextUtils.equals(mUserWinLun, lun)) {
                        clearTankIfAny(true);
                        enableBetting(mCurrentStatus == 0);
                    }
                }
            }
        });
    }

    private boolean shouldPlayWinSoundForReveal(int giftId) {
        if (!mMarqueeSoundReady) return false;
        if (mCurrentStatus != 2) return false;
        if (giftId <= 0) return false;
        if (giftId != mLastMeishiGiftType) return false;
        if (giftId != mUserWinGiftId) return false;
        if (TextUtils.isEmpty(mUserWinLun) || TextUtils.isEmpty(mKaiLun)) return false;
        if (!TextUtils.equals(mUserWinLun, mKaiLun)) return false;
        if (TextUtils.equals(mWinSoundPlayedLun, mUserWinLun)) return false;
        mWinSoundPlayedLun = mUserWinLun;
        return true;
    }

    /**
     * 8个格子真实 giftid 映射（来自 LiveRoomViewHolder 的开奖 giftid 判断）
     * 顺序与 dialog_live_bamen_game.xml 的按钮顺序一致：
     * qie, ciwei, xiaogou, huanxiong, laohu, shizi, daxiang, konglong
     */
    private static final int[] UNIT_GIFT_IDS = {127, 120, 121, 122, 123, 124, 126, 125};
    private static final int[] UNIT_ICON_RES = {
            R.drawable.bamen_infantry,   // 127
            R.drawable.bamen_scout,      // 120
            R.drawable.bamen_machinegun, // 121
            R.drawable.bamen_sniper,     // 122
            R.drawable.bamen_armor,      // 123
            R.drawable.bamen_cavalry,    // 124
            R.drawable.bamen_special,    // 126
            R.drawable.bamen_heavy       // 125
    };

    /**
     * 旧版逻辑：坦克(宝箱)是否出现，以 Delicacy.GetDelicacy(giftlist.baoxian==1) 为准
     */
    private final List<LiveGiftBean> mFoodsGiftList = new ArrayList<>();
    /**
     * 领取后服务端 baoxian 状态可能存在短暂延迟回传；这里做一个短窗口忽略，避免下一局误弹领奖弹窗
     */
    private final HashMap<Integer, Long> mRecentlyClaimedAt = new HashMap<>();
    private static final long RECENT_CLAIM_IGNORE_MS = 4000L;

    private boolean hasBaoxianForGiftId(int giftId) {
        if (giftId <= 0 || mFoodsGiftList.isEmpty()) return false;
        Long ts = mRecentlyClaimedAt.get(giftId);
        if (ts != null) {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - ts < RECENT_CLAIM_IGNORE_MS) {
                return false;
            } else {
                mRecentlyClaimedAt.remove(giftId);
            }
        }
        for (int i = 0; i < mFoodsGiftList.size(); i++) {
            LiveGiftBean g = mFoodsGiftList.get(i);
            if (g != null && g.getId() == giftId) {
                return g.getBaoxian() == 1;
            }
        }
        return false;
    }

    private void applyBaoxianOverlays() {
        // 需求变更：不再展示右上角角标坦克（overlay_*），只用“格子主图”做士兵->坦克变形。
        // 因此 overlay 永远隐藏，避免残留/误导。
        for (int i = 0; i < mUnitOverlays.length; i++) {
            ImageView overlay = mUnitOverlays[i];
            if (overlay != null) {
                overlay.setVisibility(View.GONE);
                overlay.setClickable(false);
                overlay.setOnClickListener(null);
            }
        }

        // 按 baoxian 状态同步格子主图：baoxian==1 -> 坦克；否则还原士兵
        boolean anyTank = false;
        for (int i = 0; i < UNIT_GIFT_IDS.length && i < mUnitIcons.length; i++) {
            int gid = UNIT_GIFT_IDS[i];
            boolean has = hasBaoxianForGiftId(gid);
            if (has) {
                anyTank = true;
                // 揭晓阶段且是本期中奖：使用更强的高亮+动效
                if (mCurrentStatus == 2 && gid == mLastMeishiGiftType) {
                    setTankAtWin(gid, true);
                } else {
                    // 非本期揭晓：仅替换主图为坦克（不抢占全局动效）
                    ImageView iv = mUnitIcons[i];
                    if (iv != null) {
                        iv.setImageResource(R.drawable.bamen_tank);
                        iv.setRotation(0f);
                        iv.setAlpha(1f);
                        iv.setScaleX(1f);
                        iv.setScaleY(1f);
                    }
                    View btn = mUnitButtons[i];
                    if (btn != null) {
                        btn.setBackgroundResource(R.drawable.bg_bamen_tile_selected);
                        btn.setEnabled(true);
                        btn.setClickable(true);
                        btn.setAlpha(1f);
                    }
                }
            } else {
                // 该格子不再有宝箱：还原士兵
                if (mCurrentWinGiftId == gid) {
                    clearWinState();
                    stopTankAnim();
                }
                resetUnitIconAtIndex(i);
            }
        }

        // 若存在未领取坦克：保证格子可点（selectUnit 已拦截并打开领奖）
        if (anyTank && mCurrentStatus == 0) {
            // 不强制锁下注（沿用当前“旧版行为”）；仅保证 UI 可见/可点
        }
    }

    private void resetUnitIconAtIndex(int index) {
        if (index < 0 || index >= mUnitIcons.length) return;
        ImageView iv = mUnitIcons[index];
        if (iv != null) {
            iv.setImageResource(UNIT_ICON_RES[index]);
            // 如果用户当前正在下注阶段且该格子被选中，保留选中态缩放，避免 refreshCoin/applyBaoxianOverlays 把选中态“冲掉”
            if (!(mCurrentStatus == 0 && mSelectedUnit == index)) {
                iv.setScaleX(1f);
                iv.setScaleY(1f);
            }
            iv.setRotation(0f);
            iv.setAlpha(1f);
        }
        View btn = (index >= 0 && index < mUnitButtons.length) ? mUnitButtons[index] : null;
        if (btn != null) {
            if (mCurrentStatus == 0 && mSelectedUnit == index) {
                btn.setBackgroundResource(R.drawable.bg_bamen_tile_selected);
                btn.setScaleX(1.03f);
                btn.setScaleY(1.03f);
            } else {
                btn.setBackgroundResource(R.drawable.bg_bamen_tile);
                btn.setScaleX(1f);
                btn.setScaleY(1f);
            }
            // 关键：若曾在 setTankAtWin 覆盖过点击事件，这里必须还原为“选择/下注”逻辑
            final int fixedIndex = index;
            btn.setOnClickListener(v -> selectUnit(fixedIndex));
        }
    }

    @Override
    protected int getLayoutId() {
        return R.layout.dialog_live_bamen_game;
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
        
        Bundle bundle = getArguments();
        if (bundle != null) {
            mLiveUid = bundle.getString(Constants.LIVE_UID);
            mStream = bundle.getString(Constants.LIVE_STREAM);
            // 期号 lun（来自 meishijingsai_kai），用于防重复领取
            String lun = bundle.getString("meishi_lun");
            if (!TextUtils.isEmpty(lun)) {
                mUserWinLun = lun;
                mKaiLun = lun;
            }
        }
        
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        
        initView();
        // 打开弹窗时主动同步一次钻石余额（避免出现一直为0）
        refreshCoin();

        // 弹窗打开立即同步一次当前状态（由 LiveActivity 传入）
        if (bundle != null) {
            int status = bundle.getInt("meishi_status", -1);
            int giftType = bundle.getInt("meishi_gift_type", 0);
            int lastTime = bundle.getInt("meishi_last_time", 0);
            if (status >= 0) {
                updateGameStatus(status, giftType, lastTime);
            } else {
                /**
                 * 兜底：部分场景下（例如 socket 状态还没来/Activity 尚未缓存）status 可能为 -1，
                 * 导致面板一直无法选兵/下注（selectUnit 会直接 return）。
                 * 这里先按“准备战斗”展示并允许下注，最终是否可押仍由服务端校验；一旦 socket 状态到达会立即覆盖。
                 */
                updateGameStatus(0, 0, 0);
            }
        }
        // 旧版逻辑：坦克(宝箱)完全以 Delicacy.GetDelicacy(giftlist.baoxian==1) 为准，不做本地 pending 锁死
    }
    
    private void initView() {
        // 基础控件
        mGameStage = findViewById(R.id.game_stage);
        mGameTime = findViewById(R.id.game_time);
        mCommanderIcon = findViewById(R.id.iv_commander);
        mCommanderShine = findViewById(R.id.v_commander_shine);
        mStageShine = findViewById(R.id.v_stage_shine);
        mCoin = findViewById(R.id.coin);
        mMarqueeOverlay = findViewById(R.id.svgaOverlay);
        mMarqueeParent = findViewById(R.id.animal_btn_list);
        mRecordsRecycler = findViewById(R.id.recycler_view_animals);
        mWinAnimal = findViewById(R.id.win_animal);
        if (mMarqueeOverlay != null) {
            mMarqueeOverlay.setBackgroundResource(R.drawable.bg_bamen_marquee_highlight);
            mMarqueeOverlay.setVisibility(View.GONE);
            mMarqueeOverlay.setClickable(false);
            mMarqueeOverlay.setEnabled(false);
        }

        if (mRecordsRecycler != null) {
            LinearLayoutManager lm = new LinearLayoutManager(mContext, LinearLayoutManager.HORIZONTAL, false);
            lm.setReverseLayout(false);
            lm.setStackFromEnd(false);
            mRecordsRecycler.setLayoutManager(lm);
            mRecordsRecycler.setNestedScrollingEnabled(false);
            mRecordsRecycler.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            mRecordAdapter = new BamenRecordAdapter();
            mRecordsRecycler.setAdapter(mRecordAdapter);
        }
        
        // 关闭按钮
        findViewById(R.id.btn_close_2).setOnClickListener(this);
        View closeBtn = findViewById(R.id.btn_close);
        if (closeBtn != null) {
            closeBtn.setOnClickListener(this);
        }
        
        // 8个兵种按钮
        int[] unitIds = {
            R.id.btn_qie, R.id.btn_ciwei, R.id.btn_xiaogou, R.id.btn_huanxiong,
            R.id.btn_laohu, R.id.btn_shizi, R.id.btn_daxiang, R.id.btn_konglong
        };
        int[] overlayIds = {
            R.id.overlay_qie, R.id.overlay_ciwei, R.id.overlay_xiaogou, R.id.overlay_huanxiong,
            R.id.overlay_laohu, R.id.overlay_shizi, R.id.overlay_daxiang, R.id.overlay_konglong
        };
        int[] iconIds = {
                R.id.btn_qie_unselected, R.id.btn_ciwei_unselected, R.id.btn_xiaogou_unselected, R.id.btn_huanxiong_unselected,
                R.id.btn_laohu_unselected, R.id.btn_shizi_unselected, R.id.btn_daxiang_unselected, R.id.btn_konglong_unselected
        };
        int[] priceIds = {
                R.id.tv_qie_price, R.id.tv_ciwei_price, R.id.tv_xiaogou_price, R.id.tv_huanxiong_price,
                R.id.tv_laohu_price, R.id.tv_shizi_price, R.id.tv_daxiang_price, R.id.tv_konglong_price
        };
        
        for (int i = 0; i < 8; i++) {
            mUnitButtons[i] = findViewById(unitIds[i]);
            mUnitOverlays[i] = findViewById(overlayIds[i]);
            mUnitIcons[i] = findViewById(iconIds[i]);
            mUnitPriceText[i] = findViewById(priceIds[i]);
            final int index = i;
            mUnitButtons[i].setOnClickListener(v -> {
                selectUnit(index);
            });
            if (mUnitOverlays[i] != null) {
                // overlay_* 代表“宝箱/坦克”效果，只在开奖后显示；不要作为选中态
                mUnitOverlays[i].setVisibility(View.GONE);
            }
        }
        
        // 5个筹码按钮
        int[] chipIds = {
            R.id.zengsong_num_1, R.id.zengsong_num_10, R.id.zengsong_num_99,
            R.id.zengsong_num_252, R.id.zengsong_num_520
        };
        int[] chipValues = {1, 10, 52, 99, 520};
        
        for (int i = 0; i < 5; i++) {
            mChipButtons[i] = findViewById(chipIds[i]);
            final int value = chipValues[i];
            mChipButtons[i].setOnClickListener(v -> selectChip(value));
        }
        
        // 派兵按钮
        mSendButton = findViewById(R.id.zengsong_send);
        mSendButton.setOnClickListener(this);
        
        // 充值按钮
        findViewById(R.id.btn_charge).setOnClickListener(this);
        
        // 默认选中第一个筹码
        selectChip(1);
        
        // 初始化钻石数量
        UserBean u = CommonAppConfig.getInstance().getUserBean();
        if (u != null) {
            mCoin.setText(u.getCoin());
        }

        // 进入弹窗先拉一次开奖记录
        loadRecords();
        // 兜底：定时刷新开奖记录，避免“12期不动”
        startRecordsAutoRefresh();

        initMarqueeSounds();
    }

    private void playShine(View shineView, int travelDp, long durationMs) {
        if (shineView == null) {
            return;
        }
        try {
            float travel = com.yunbao.common.utils.DpUtil.dp2px(travelDp);
            shineView.setVisibility(View.VISIBLE);
            shineView.setAlpha(0f);
            shineView.setTranslationX(-travel);
            ObjectAnimator alpha = ObjectAnimator.ofFloat(shineView, View.ALPHA, 0f, 0.55f, 0f);
            ObjectAnimator tx = ObjectAnimator.ofFloat(shineView, View.TRANSLATION_X, -travel, travel);
            AnimatorSet set = new AnimatorSet();
            set.setDuration(durationMs);
            set.playTogether(alpha, tx);
            set.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    try {
                        shineView.setAlpha(0f);
                        shineView.setTranslationX(0f);
                    } catch (Exception ignored) {
                    }
                }
            });
            set.start();
        } catch (Exception ignored) {
        }
    }

    private void cancelShowTankTask() {
        if (mUiHandler != null && mShowTankTask != null) {
            mUiHandler.removeCallbacks(mShowTankTask);
        }
        mShowTankTask = null;
    }

    private void scheduleShowTank(int giftId) {
        cancelShowTankTask();
        mShowTankTask = () -> {
            if (mCurrentStatus != 2) return;
            if (mLastMeishiGiftType != giftId) return;
            if (mUserWinGiftId != giftId) return;
            if (isClaimed(mUserWinLun)) return;
            if (isClaimed(mUserWinLun)) return;
            // 揭晓阶段：先校验领奖明细（允许重试），避免“没押也出坦克”也避免真中奖因延迟不出坦克
            verifyRewardDetailThenShowTank(giftId, mUserWinLun, 0, true, true);
        };
        if (mUiHandler != null) {
            mUiHandler.postDelayed(mShowTankTask, REVEAL_TANK_DELAY_MS);
        }
    }

    private void clearTankVisualsOnly() {
        hideAllTankOverlays();
        resetAllUnitIcons();
        clearWinState();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onCoinChangeEvent(CoinChangeEvent event) {
        if (event == null || mCoin == null) {
            return;
        }
        String coin = event.getCoin();
        if (!TextUtils.isEmpty(coin)) {
            mCoin.setText(coin);
        }
    }

    private void refreshCoin() {
        int liveType = 0;
        try {
            if (getActivity() instanceof LiveActivity) {
                liveType = ((LiveActivity) getActivity()).isChatRoom() ? 1 : 0;
            }
        } catch (Exception ignored) {
        }
        LiveHttpUtil.getFoodsBackpack(liveType, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info != null && info.length > 0) {
                    try {
                        JSONObject obj = JSON.parseObject(info[0]);
                        String coin = obj.getString("coin");
                        if (!TextUtils.isEmpty(coin)) {
                            UserBean u = CommonAppConfig.getInstance().getUserBean();
                            if (u != null) {
                                u.setCoin(coin);
                            }
                            if (mCoin != null) {
                                mCoin.setText(coin);
                            }
                            EventBus.getDefault().post(new CoinChangeEvent(coin));
                        }

                        // 同步 8 个下注礼物的钻石价格 & 宝箱(坦克)状态（以 giftlist.baoxian 为准）
                        try {
                            String giftJson = obj.getString("giftlist");
                            List<LiveGiftBean> gifts = JSON.parseArray(giftJson, LiveGiftBean.class);
                            if (gifts != null) {
                                mFoodsGiftList.clear();
                                mFoodsGiftList.addAll(gifts);
                                applyBaoxianOverlays();
                                for (int i = 0; i < UNIT_GIFT_IDS.length && i < mUnitPriceText.length; i++) {
                                    TextView tv = mUnitPriceText[i];
                                    if (tv == null) {
                                        continue;
                                    }
                                    int gid = UNIT_GIFT_IDS[i];
                                    String text = null;
                                    for (int j = 0; j < gifts.size(); j++) {
                                        LiveGiftBean g = gifts.get(j);
                                        if (g != null && g.getId() == gid) {
                                            // 新版展示（士兵倍率固定）：5 5 5 5 10 15 25 38
                                            // 以礼物ID映射为准，避免被后端 cmf_delicacy_gift.gift_num 影响
                                            int mult = getBamenGiftMultiplier(gid);
                                            if (mult > 0) {
                                                text = mult + "倍";
                                            } else {
                                                text = g.getPrice();
                                            }
                                            break;
                                        }
                                    }
                                    if (!TextUtils.isEmpty(text)) {
                                        tv.setText(text);
                                    }
                                }
                            }
                        } catch (Exception ignored2) {
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        });
    }

    private void initMarqueeSounds() {
        if (mMarqueeSoundReady || mContext == null) {
            return;
        }
        try {
            SoundPoolManager.getInstance().init(mContext);
            // tick1~tick8 + win
            for (int i = 1; i <= 8; i++) {
                SoundPoolManager.getInstance().load("tick" + i);
            }
            SoundPoolManager.getInstance().load("win");
            mMarqueeSoundReady = true;
        } catch (Exception ignored) {
            mMarqueeSoundReady = false;
        }
    }

    private void playMarqueeTick() {
        if (!mMarqueeSoundReady) {
            return;
        }
        long now = android.os.SystemClock.uptimeMillis();
        // 防止120ms过快导致音效叠加过密
        if (now - mLastTickPlayMs < 90) {
            return;
        }
        mLastTickPlayMs = now;
        // 轮播 tick1~tick8
        String name = "tick" + ((mTickSoundIndex++ % 8) + 1);
        SoundPoolManager.getInstance().play(name);
    }

    private void playWinSound() {
        if (!mMarqueeSoundReady) {
            return;
        }
        SoundPoolManager.getInstance().play("win");
    }
    
    /**
     * 选择兵种
     */
    private void selectUnit(int index) {
        // 旧版逻辑：若该格子存在宝箱(坦克)，点击即领奖，不进入下注选择态
        if (index >= 0 && index < UNIT_GIFT_IDS.length) {
            int gid = UNIT_GIFT_IDS[index];
            if (hasBaoxianForGiftId(gid)) {
                openRewardDialog(gid);
                return;
            }
        }
        // 如果不是准备战斗状态，不能选择
        if (mCurrentStatus != 0) {
            return;
        }

        // 清除之前的选择（恢复默认背景）
        if (mSelectedUnit >= 0 && mSelectedUnit < 8) {
            View old = mUnitButtons[mSelectedUnit];
            if (old != null) {
                old.setBackgroundResource(R.drawable.bg_bamen_tile);
                old.setScaleX(1f);
                old.setScaleY(1f);
            }
        }

        // 选中新的（高亮描边 + 轻微缩放）
        mSelectedUnit = index;
        View cur = mUnitButtons[index];
        if (cur != null) {
            cur.setBackgroundResource(R.drawable.bg_bamen_tile_selected);
            cur.setScaleX(1.03f);
            cur.setScaleY(1.03f);
        }
        if (mSendButton != null) {
            mSendButton.setEnabled(true);
        }
        
        // 播放选择声音（tick1~tick8对应8个门）
        if (mMarqueeSoundReady && index >= 0 && index < 8) {
            String soundName = "tick" + (index + 1);
            SoundPoolManager.getInstance().play(soundName);
        }
    }

    /**
     * 清理用户选择态（开始战斗后不应保留选中高亮，避免影响跑马灯视觉）
     */
    private void clearSelectedUnitUI() {
        if (mSelectedUnit >= 0 && mSelectedUnit < mUnitButtons.length) {
            View old = mUnitButtons[mSelectedUnit];
            if (old != null) {
                old.setBackgroundResource(R.drawable.bg_bamen_tile);
                old.setScaleX(1f);
                old.setScaleY(1f);
            }
        }
        mSelectedUnit = -1;
        if (mSendButton != null) {
            mSendButton.setEnabled(false);
        }
    }
    
    /**
     * 选择筹码
     */
    private void selectChip(int value) {
        mSelectedChip = value;
        
        // 更新按钮选中状态
        for (TextView chip : mChipButtons) {
            chip.setSelected(chip.getText().toString().equals(String.valueOf(value)));
        }
    }
    
    /**
     * 处理游戏状态更新
     * @param status 0:准备战斗 1:开始战斗 2:战斗揭晓
     * @param giftId 中奖兵种ID（status=2时有效）
     * @param lastTime 倒计时秒数（status=0时有效）
     */
    public void onBamenStatus(int status, int giftId, int lastTime) {
        updateGameStatus(status, giftId, lastTime);
    }

    /**
     * 预开奖消息：用于提前启动跑马灯（旧版逻辑）
     */
    public void onBamenGameYuWin(LiveAnimalWinBean bean) {
        if (bean == null) return;
        // 仅做“开始跑马灯”的驱动，但必须在“开始战斗”阶段才允许启动；
        // 否则倒计时阶段会因服务器频繁推送预开奖而导致跑马灯一直跑不停。
        if (mCurrentStatus == 1) {
            startMarquee();
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onGameStatusUpdate(BamenGameStatusEvent event) {
        updateGameStatus(event.status, event.giftId, event.lastTime);
    }
    
    private void updateGameStatus(int status, int giftId, int lastTime) {
        // 旧版逻辑：同一阶段重复推送不重复处理（以 status 为准）
        if (status == mLastStatus) {
            // 但倒计时阶段需要允许刷新 lastTime（否则退出再进会出现倒计时/阶段不同步）
            if (status == 0) {
                // lastTime 是“整轮剩余秒”，这里展示“距开始战斗剩余秒”
                int prepareSec = lastTime - mLockSecGuess;
                if (prepareSec < 0) {
                    prepareSec = 0;
                }
                startCountdown(prepareSec + 1);
            }
            return;
        }
        mLastStatus = status;
        mLastMeishiGiftType = giftId;

        mCurrentStatus = status;
        // 用收到的 lastTime 兜底推断 roundSec（避免后台改 roundSec 后客户端展示不一致）
        if (lastTime > mRoundSecGuess && lastTime <= 3600) {
            mRoundSecGuess = lastTime;
        }
        
        switch (status) {
            case 0: // 准备战斗
                mGameStage.setText(WordUtil.getString(R.string.bamen_stage_prepare));
                // 人性化展示：准备战斗只倒计时“距开始战斗”
                int prepareSec = lastTime - mLockSecGuess;
                if (prepareSec < 0) {
                    prepareSec = 0;
                }
                cancelGameTimeAnim();
                startCountdown(prepareSec + 1);
                // 新一局开始：重置本地下注累计（服务端也按“每局”限制）
                mBetSumThisRound = 0;
                
                // 恢复指挥官图标
                mCommanderIcon.setImageResource(R.drawable.bamen_commander);
                
                stopMarquee();
                cancelShowTankTask();
                resetAllUnitIcons();
                clearWinState();
                mCheckedBaoxianThisRound = false;
                // 启用下注
                enableBetting(true);
                // 同步一次宝箱(坦克)状态
                applyBaoxianOverlays();
                break;
                
            case 1: // 开始战斗
                mGameStage.setText(WordUtil.getString(R.string.bamen_stage_fight));
                stopCountdown();
                // 推断 lockSec：进入“开始战斗”时，lastTime 已经 < lockSec，通常是 lockSec-1
                if (lastTime > 0 && lastTime <= mRoundSecGuess) {
                    int guess = lastTime + 1;
                    if (guess > 0 && guess <= mRoundSecGuess) {
                        mLockSecGuess = guess;
                    }
                }
                setGameTimeTip(WordUtil.getString(R.string.bamen_time_all_attack), false);
                
                resetAllUnitIcons();
                clearWinState();
                clearSelectedUnitUI();
                mCheckedBaoxianThisRound = false;
                cancelShowTankTask();
                startMarquee();
                // 禁用下注
                enableBetting(false);
                break;
                
            case 2: // 战斗揭晓
                mGameStage.setText(WordUtil.getString(R.string.bamen_stage_report));
                stopCountdown();
                // 揭晓：把 00:00 替换为开奖士兵名称，并给一个很轻微的动效
                // 重要：status 推送与 meishijingsai_kai(开奖事件)是两路消息，giftname 可能延迟/串期
                // 因此这里以 giftId 映射的名称为准，确保“文字”和“开奖结果(停位/图标)”永远一致。
                String winName = getBamenUnitName(giftId);
                if (TextUtils.isEmpty(winName) && !TextUtils.isEmpty(mKaiGiftName)) {
                    winName = mKaiGiftName;
                }
                if (TextUtils.isEmpty(winName)) {
                    winName = WordUtil.getString(R.string.bamen_stage_report);
                }
                setGameTimeTip(winName, true);
                
                // 显示中奖兵种图标
                setCommanderWinIcon(giftId);
                stopMarqueeAtWin(giftId);
                setWinAnimalIcon(giftId);
                playShine(mCommanderShine, 40, 520);
                playShine(mStageShine, 36, 460);
                // 开奖后刷新开奖记录
                loadRecords();
                
                // 禁用下注
                enableBetting(false);

                // 旧版逻辑：宝箱(坦克)入口不靠本地判定，直接在揭晓后刷新 Delicacy.GetDelicacy，
                // 由 giftlist.baoxian==1 决定是否显示（可能存在落库延迟，因此做两次轻量刷新）
                mCheckedBaoxianThisRound = false;
                if (mUiHandler != null) {
                    // 先立即刷新一次，尽快把“中奖格子变坦克”
                    refreshCoin();
                    mUiHandler.postDelayed(this::refreshCoin, 600);
                    mUiHandler.postDelayed(this::refreshCoin, 1600);
                } else {
                    refreshCoin();
                }
                break;
        }
    }

    private String getBamenUnitName(int giftType) {
        switch (giftType) {
            case 127:
                return WordUtil.getString(R.string.bamen_unit_name_infantry);
            case 120:
                return WordUtil.getString(R.string.bamen_unit_name_scout);
            case 121:
                return WordUtil.getString(R.string.bamen_unit_name_machinegun);
            case 122:
                return WordUtil.getString(R.string.bamen_unit_name_sniper);
            case 123:
                return WordUtil.getString(R.string.bamen_unit_name_armor);
            case 124:
                return WordUtil.getString(R.string.bamen_unit_name_cavalry);
            case 126:
                return WordUtil.getString(R.string.bamen_unit_name_special);
            case 125:
                return WordUtil.getString(R.string.bamen_unit_name_heavy);
            default:
                return null;
        }
    }

    private void cancelGameTimeAnim() {
        if (mGameTimeAnim != null) {
            try {
                mGameTimeAnim.cancel();
            } catch (Exception ignored) {
            }
            mGameTimeAnim = null;
        }
        if (mGameTime != null) {
            mGameTime.setAlpha(1f);
            mGameTime.setScaleX(1f);
            mGameTime.setScaleY(1f);
        }
    }

    private void setGameTimeTip(String text, boolean animate) {
        if (mGameTime == null) return;
        cancelGameTimeAnim();
        mGameTime.setText(text);
        if (!animate) return;
        try {
            mGameTime.setAlpha(0.78f);
            mGameTime.setScaleX(0.96f);
            mGameTime.setScaleY(0.96f);
            ObjectAnimator a1 = ObjectAnimator.ofFloat(mGameTime, "alpha", 0.78f, 1f);
            ObjectAnimator s1 = ObjectAnimator.ofFloat(mGameTime, "scaleX", 0.96f, 1f);
            ObjectAnimator s2 = ObjectAnimator.ofFloat(mGameTime, "scaleY", 0.96f, 1f);
            AnimatorSet set = new AnimatorSet();
            set.setDuration(260);
            set.setInterpolator(new AccelerateDecelerateInterpolator());
            set.playTogether(a1, s1, s2);
            mGameTimeAnim = set;
            set.start();
        } catch (Exception ignored) {
        }
    }

    /**
     * 个人中奖事件：只在自己中奖时才出现坦克并可领取
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onUserWinEvent(BamenUserWinEvent event) {
        // 兼容旧逻辑：不再使用该事件判定个人中奖（改为 Delicacy.GetDelicacy -> baoxian=1）
    }

    private void resetAllUnitIcons() {
        for (int i = 0; i < mUnitIcons.length; i++) {
            ImageView iv = mUnitIcons[i];
            if (iv != null) {
                iv.setImageResource(UNIT_ICON_RES[i]);
                iv.setScaleX(1f);
                iv.setScaleY(1f);
                iv.setRotation(0f);
            }
        }
        stopTankAnim();
    }

    private void clearWinState() {
        mCurrentWinGiftId = 0;
        mCurrentWinIndex = -1;
    }

    private void setTankAtWin(int giftId, boolean tryPlayWinSound) {
        clearWinState();
        int winIndex = giftIdToIndex(giftId);
        if (winIndex < 0 || winIndex >= mUnitIcons.length) {
            return;
        }
        mCurrentWinGiftId = giftId;
        mCurrentWinIndex = winIndex;

        // 格子高亮（中奖宝箱入口）
        View winBtn = mUnitButtons[winIndex];
        if (winBtn != null) {
            winBtn.setBackgroundResource(R.drawable.bg_bamen_tile_selected);
            winBtn.setScaleX(1.05f);
            winBtn.setScaleY(1.05f);
            // 关键：揭晓阶段默认会禁用所有格子（禁止下注），但个人中奖需要可点击领取
            winBtn.setEnabled(true);
            winBtn.setClickable(true);
            winBtn.setAlpha(1f);
            // 不要覆盖按钮点击事件：保持走 selectUnit()，由 selectUnit 内部根据 baoxian 决定“打开领奖/下注选择”
        }

        // 揭晓阶段：个人中奖需要可点击领取，隐藏跑马灯高亮层以避免拦截点击
        if (mCurrentStatus == 2 && mMarqueeOverlay != null) {
            mMarqueeOverlay.setVisibility(View.GONE);
        }

        ImageView iv = mUnitIcons[winIndex];
        if (iv != null) {
            iv.setImageResource(R.drawable.bamen_tank);
            startTankAnim(iv);
        }
        // 右上角角标坦克保持由 applyBaoxianOverlays() 控制（可能存在多个未领取）

        // 中奖音效：绑定“坦克出现”的时刻（避免跑马灯停下时还未判定个人中奖导致漏播）
        if (tryPlayWinSound && shouldPlayWinSoundForReveal(giftId)) {
            playWinSound();
        }
    }

    private void startTankAnim(View target) {
        stopTankAnim();
        if (target == null) {
            return;
        }
        // 更明显的动效：缩放 + 摆动 + 轻微闪烁
        AccelerateDecelerateInterpolator interpolator = new AccelerateDecelerateInterpolator();
        ObjectAnimator sx = ObjectAnimator.ofFloat(target, View.SCALE_X, 1f, 1.22f, 1f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(target, View.SCALE_Y, 1f, 1.22f, 1f);
        ObjectAnimator rot = ObjectAnimator.ofFloat(target, View.ROTATION, 0f, -9f, 9f, 0f);
        ObjectAnimator alpha = ObjectAnimator.ofFloat(target, View.ALPHA, 1f, 0.78f, 1f);
        sx.setDuration(720);
        sy.setDuration(720);
        rot.setDuration(720);
        alpha.setDuration(720);
        sx.setInterpolator(interpolator);
        sy.setInterpolator(interpolator);
        rot.setInterpolator(interpolator);
        alpha.setInterpolator(interpolator);
        sx.setRepeatCount(ObjectAnimator.INFINITE);
        sy.setRepeatCount(ObjectAnimator.INFINITE);
        rot.setRepeatCount(ObjectAnimator.INFINITE);
        alpha.setRepeatCount(ObjectAnimator.INFINITE);
        sx.setRepeatMode(ObjectAnimator.RESTART);
        sy.setRepeatMode(ObjectAnimator.RESTART);
        rot.setRepeatMode(ObjectAnimator.RESTART);
        alpha.setRepeatMode(ObjectAnimator.RESTART);

        mTankAnim = new AnimatorSet();
        mTankAnim.playTogether(sx, sy, rot, alpha);
        mTankAnim.start();
    }

    private void stopTankAnim() {
        if (mTankAnim != null) {
            try {
                mTankAnim.cancel();
            } catch (Exception ignored) {
            }
            mTankAnim = null;
        }
    }

    private void openRewardDialog(int giftId) {
        String giftName = null;
        if (!mFoodsGiftList.isEmpty()) {
            for (int i = 0; i < mFoodsGiftList.size(); i++) {
                LiveGiftBean g = mFoodsGiftList.get(i);
                if (g != null && g.getId() == giftId) {
                    giftName = g.getName();
                    break;
                }
            }
        }
        // 用当前期号 lun 优先拉“领取明细”；若服务端出现 lun 不匹配，领取时会自动降级重试（不带 lun）
        LiveBamenRewardDialogFragment dialog = LiveBamenRewardDialogFragment.newInstance(giftId, giftName, mKaiLun, mStream);
        // 用父 FragmentManager 弹窗，避免 childFragmentManager 在部分机型/场景下不弹窗
        dialog.show(getParentFragmentManager(), "LiveBamenRewardDialogFragment");
    }

    private void setWinAnimalIcon(int giftId) {
        if (mWinAnimal == null) {
            return;
        }
        int resId = getBamenUnitIconRes(giftId);
        if (resId != 0) {
            mWinAnimal.setImageResource(resId);
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onFreshFoodHistoryEvent(FreshFoodHistoryEvent event) {
        // socket 开奖后会发该事件，刷新开奖记录
        loadRecords();
    }

    /**
     * meishijingsai_kai 下发 lun(期号)，用于去重领取与跨重启 pending
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onMeishiKaiEvent(MeishiKaiEvent event) {
        if (event == null || TextUtils.isEmpty(event.lun)) {
            return;
        }
        // 记录当前期号与开奖信息（lun 只在 meishijingsai_kai 下发）
        mKaiLun = event.lun;
        mKaiGiftId = event.giftId;
        mKaiGiftName = event.giftName;
        // 兜底：开奖事件到达时立刻刷新 12 期开奖记录，避免“记录不动”
        loadRecords();
        // 旧版逻辑：宝箱(坦克)展示与可领取状态以 Delicacy.GetDelicacy(giftlist.baoxian) 为准
        refreshCoin();
    }

    private void startRecordsAutoRefresh() {
        stopRecordsAutoRefresh();
        mRecordsAutoRefreshTask = new Runnable() {
            @Override
            public void run() {
                try {
                    loadRecords();
                } catch (Exception ignored) {
                }
                if (mUiHandler != null) {
                    mUiHandler.postDelayed(this, RECORDS_AUTO_REFRESH_MS);
                }
            }
        };
        if (mUiHandler != null) {
            mUiHandler.postDelayed(mRecordsAutoRefreshTask, RECORDS_AUTO_REFRESH_MS);
        }
    }

    private void stopRecordsAutoRefresh() {
        if (mUiHandler != null && mRecordsAutoRefreshTask != null) {
            mUiHandler.removeCallbacks(mRecordsAutoRefreshTask);
        }
        mRecordsAutoRefreshTask = null;
    }

    private void refreshBaoxianAndMaybeShowTank(int winGiftId, boolean force) {
        if (winGiftId <= 0 || mContext == null) {
            return;
        }
        // 若已有未领取 pending，禁止产生新的 pending（必须先领取）
        if (hasUnclaimedPending() && mUserWinGiftId > 0 && mUserWinGiftId != winGiftId) {
            return;
        }
        if (!force && mCheckedBaoxianThisRound) {
            return;
        }
        // 没有 lun 时先不展示，等 onMeishiKaiEvent 补齐（避免“没押也出坦克”）
        if (TextUtils.isEmpty(mKaiLun)) {
            return;
        }
        mCheckedBaoxianThisRound = true;

        int liveType = 0;
        try {
            if (getActivity() instanceof com.yunbao.live.activity.LiveActivity) {
                liveType = ((com.yunbao.live.activity.LiveActivity) getActivity()).isChatRoom() ? 1 : 0;
            }
        } catch (Exception ignored) {
        }

        LiveHttpUtil.getFoodsBackpack(liveType, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code != 0 || info == null || info.length == 0) {
                    // 仅清理“本次 winGiftId”的状态；不要误清历史 pending
                    if (mUserWinGiftId == winGiftId) {
                        clearTankIfAny(true);
                    }
                    return;
                }
                try {
                    JSONObject obj = JSON.parseObject(info[0]);
                    JSONArray giftList = obj.getJSONArray("giftlist");
                    boolean hasBaoxian = false;
                    if (giftList != null) {
                        for (int i = 0; i < giftList.size(); i++) {
                            JSONObject it = giftList.getJSONObject(i);
                            if (it == null) continue;
                            int gid = it.getIntValue("giftid");
                            int bx = it.getIntValue("baoxian");
                            if (gid == winGiftId && bx == 1) {
                                hasBaoxian = true;
                                break;
                            }
                        }
                    }

                    if (!hasBaoxian) {
                        // 没有宝箱：仅清理本次 giftId 对应的状态；不要误清历史 pending
                        if (mUserWinGiftId == winGiftId) {
                            clearTankIfAny(true);
                        }
                        return;
                    }

                    // 已领取过同一期号，不再展示坦克
                    if (isClaimed(mKaiLun)) {
                        // 仅清理本期对应的 pending
                        if (TextUtils.equals(mUserWinLun, mKaiLun) && mUserWinGiftId == winGiftId) {
                            clearTankIfAny(true);
                        }
                        return;
                    }
                    // baoxian==1：落盘 pending；是否真正展示坦克由“揭晓阶段明细校验+重试”来决定
                    mUserWinGiftId = winGiftId;
                    mUserWinGiftName = !TextUtils.isEmpty(mKaiGiftName) ? mKaiGiftName : mUserWinGiftName;
                    mUserWinLun = mKaiLun;
                    savePendingWin(mUserWinGiftId, mUserWinGiftName, mUserWinLun);

                    if (mCurrentStatus == 2 && mLastMeishiGiftType == winGiftId) {
                        // 与开奖动画衔接：跑马灯停下后再出现坦克入口（内部会做明细校验+重试）
                        scheduleShowTank(winGiftId);
                    } else {
                        // 非揭晓阶段：保持“未领取锁定”规则
                        applyPendingLockUiIfNeeded(false);
                    }
                } catch (Exception e) {
                    if (mUserWinGiftId == winGiftId) {
                        clearTankIfAny(true);
                    }
                }
            }
        });
    }

    private void clearTankIfAny(boolean clearPending) {
        mUserWinGiftId = 0;
        mUserWinGiftName = null;
        mUserWinLun = null;
        mWinSoundPlayedLun = null;
        hideAllTankOverlays();
        resetAllUnitIcons();
        clearWinState();
        if (clearPending) {
            clearPendingWin();
        }
    }

    private void loadRecords() {
        if (mRecordAdapter == null) {
            return;
        }
        LiveHttpUtil.getFoodsRecords(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info != null && info.length > 0) {
                    JSONObject parse = JSON.parseObject(info[0]);
                    List<FoodsGiftRewardsBean> list = JSON.parseArray(parse.getString("data"), FoodsGiftRewardsBean.class);
                    if (list == null) {
                        mRecordAdapter.setItems(Collections.emptyList());
                        return;
                    }
                    // 开奖记录：最新在最左（从左到右依次是：本期、上一期、上上期...）
                    // 服务端默认是 lun DESC，这里额外兜底排序，避免接口顺序变动导致展示颠倒
                    list = new ArrayList<>(list);
                    try {
                        Collections.sort(list, (a, b) -> {
                            if (a == null && b == null) return 0;
                            if (a == null) return 1;
                            if (b == null) return -1;
                            return Long.compare(b.getId(), a.getId());
                        });
                    } catch (Exception ignored) {
                    }
                    // 只取最近12期（新->旧）
                    if (list.size() > 12) {
                        list = new ArrayList<>(list.subList(0, 12));
                    }
                    mRecordAdapter.setItems(list);
                }
            }
        });
    }

    /**
     * 开奖记录 adapter：从左到右显示 12 期的中奖兵种图标
     */
    private class BamenRecordAdapter extends RecyclerView.Adapter<BamenRecordAdapter.Vh> {
        private final List<FoodsGiftRewardsBean> mItems = new ArrayList<>();

        void setItems(List<FoodsGiftRewardsBean> items) {
            mItems.clear();
            if (items != null) {
                mItems.addAll(items);
            }
            notifyDataSetChanged();
        }

        @Override
        public Vh onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = android.view.LayoutInflater.from(parent.getContext()).inflate(R.layout.item_animal_record, parent, false);
            return new Vh(v);
        }

        @Override
        public void onBindViewHolder(Vh holder, int position) {
            FoodsGiftRewardsBean bean = mItems.get(position);
            int giftId = bean != null ? bean.getGiftid() : 0;
            int resId = getBamenUnitIconRes(giftId);
            holder.iv.setImageResource(resId != 0 ? resId : R.drawable.bamen_commander);
        }

        @Override
        public int getItemCount() {
            return mItems.size();
        }

        class Vh extends RecyclerView.ViewHolder {
            ImageView iv;

            Vh(View itemView) {
                super(itemView);
                iv = itemView.findViewById(R.id.iv_record_icon);
            }
        }
    }
    
    /**
     * 启用/禁用下注功能
     */
    private void enableBetting(boolean enable) {
        for (View button : mUnitButtons) {
            button.setEnabled(enable);
            button.setAlpha(enable ? 1.0f : 0.6f);
        }
        if (mSendButton != null) {
            mSendButton.setEnabled(enable && mSelectedUnit >= 0);
        }
    }

    private void hideAllTankOverlays() {
        for (ImageView iv : mUnitOverlays) {
            if (iv != null) {
                iv.setVisibility(View.GONE);
            }
        }
    }

    private int giftIdToIndex(int giftId) {
        for (int i = 0; i < UNIT_GIFT_IDS.length; i++) {
            if (UNIT_GIFT_IDS[i] == giftId) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 跑马灯：开始滚动高亮（用于“开始战斗”阶段）
     */
    private void startMarquee() {
        if (mMarqueeOverlay == null || mMarqueeParent == null) {
            return;
        }
        stopMarquee();
        mMarqueeIndex = 0;
        mMarqueeOverlay.setVisibility(View.VISIBLE);
        mMarqueeRunnable = new Runnable() {
            @Override
            public void run() {
                View target = mUnitButtons[mMarqueeIndex % mUnitButtons.length];
                moveMarqueeTo(target);
                playMarqueeTick();
                mMarqueeIndex++;
                mUiHandler.postDelayed(this, 120L);
            }
        };
        // 等待布局完成再启动，避免 width/height=0
        mMarqueeParent.post(() -> {
            if (mMarqueeRunnable != null) {
                mUiHandler.post(mMarqueeRunnable);
            }
        });
    }

    private void stopMarquee() {
        if (mMarqueeRunnable != null) {
            mUiHandler.removeCallbacks(mMarqueeRunnable);
            mMarqueeRunnable = null;
        }
        if (mMarqueeOverlay != null) {
            mMarqueeOverlay.setVisibility(View.GONE);
        }
    }

    private void stopMarqueeAtWin(int giftId) {
        if (mMarqueeOverlay == null) {
            return;
        }
        int winIndex = giftIdToIndex(giftId);
        stopMarquee();
        if (winIndex >= 0 && winIndex < mUnitButtons.length) {
            View target = mUnitButtons[winIndex];
            if (target != null) {
                mMarqueeOverlay.setVisibility(View.VISIBLE);
                moveMarqueeTo(target);
            }
        }
    }

    private void showTankOverlayAtWin(int giftId) {
        hideAllTankOverlays();
        int winIndex = giftIdToIndex(giftId);
        if (winIndex >= 0 && winIndex < mUnitOverlays.length) {
            ImageView iv = mUnitOverlays[winIndex];
            if (iv != null) {
                iv.setVisibility(View.VISIBLE);
            }
        }
    }

    private void moveMarqueeTo(View target) {
        if (target == null || mMarqueeOverlay == null || mMarqueeParent == null) {
            return;
        }
        if (target.getWidth() <= 0 || target.getHeight() <= 0) {
            return;
        }
        int[] parentLoc = new int[2];
        int[] targetLoc = new int[2];
        mMarqueeParent.getLocationOnScreen(parentLoc);
        target.getLocationOnScreen(targetLoc);
        int left = targetLoc[0] - parentLoc[0];
        int top = targetLoc[1] - parentLoc[1];
        FrameLayout.LayoutParams lp;
        if (mMarqueeOverlay.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            lp = (FrameLayout.LayoutParams) mMarqueeOverlay.getLayoutParams();
        } else {
            lp = new FrameLayout.LayoutParams(target.getWidth(), target.getHeight());
        }
        lp.width = target.getWidth();
        lp.height = target.getHeight();
        lp.leftMargin = left;
        lp.topMargin = top;
        mMarqueeOverlay.setLayoutParams(lp);
    }
    
    /**
     * 开始倒计时
     */
    private void startCountdown(int seconds) {
        stopCountdown();
        if (seconds < 0) {
            seconds = 0;
        }
        // 倒计时阶段不应残留“揭晓文字动效”
        cancelGameTimeAnim();
        final long total = seconds * 1000L;
        mCountDownTimer = new CountDownTimer(total, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                long s = Math.max(0, millisUntilFinished / 1000L);
                mGameTime.setText(String.format("00:%02d", s));
            }

            @Override
            public void onFinish() {
                // 倒计时结束后很快会收到“开始战斗”阶段，不要在这里先闪成 00:00
            }
        };
        mCountDownTimer.start();
    }
    
    /**
     * 停止倒计时
     */
    private void stopCountdown() {
        if (mCountDownTimer != null) {
            mCountDownTimer.cancel();
            mCountDownTimer = null;
        }
    }

    private void setCommanderWinIcon(int giftType) {
        if (mCommanderIcon == null) {
            return;
        }
        int resId = getBamenUnitIconRes(giftType);
        if (resId != 0) {
            mCommanderIcon.setImageResource(resId);
        } else {
            mCommanderIcon.setImageResource(R.drawable.bamen_commander);
        }
    }

    private int getBamenUnitIconRes(int giftType) {
        switch (giftType) {
            case 127:
                return R.drawable.bamen_infantry;      // 步兵
            case 120:
                return R.drawable.bamen_scout;         // 侦察兵
            case 121:
                return R.drawable.bamen_machinegun;    // 机枪兵
            case 122:
                return R.drawable.bamen_sniper;        // 狙击兵
            case 123:
                return R.drawable.bamen_armor;         // 装甲兵
            case 124:
                return R.drawable.bamen_cavalry;       // 骑兵
            case 126:
                return R.drawable.bamen_special;       // 特战兵
            case 125:
                return R.drawable.bamen_heavy;         // 重装兵
            default:
                return 0;
        }
    }

    /**
     * 新版押8门士兵倍率（固定映射）
     * UNIT_GIFT_IDS = {127,120,121,122,123,124,126,125}
     * => 5,5,5,5,10,15,25,38
     */
    private int getBamenGiftMultiplier(int giftId) {
        switch (giftId) {
            case 127:
            case 120:
            case 121:
            case 122:
                return 5;
            case 123:
                return 10;
            case 124:
                return 15;
            case 126:
                return 25;
            case 125:
                return 38;
            default:
                return 0;
        }
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_close_2 || id == R.id.btn_close) {
            dismiss();
        } else if (id == R.id.zengsong_send) {
            sendBet();
        } else if (id == R.id.btn_charge) {
            // 打开充值界面
            if (mContext instanceof LiveActivity) {
                ((LiveActivity) mContext).openChargeWindow();
            }
        }
    }
    
    /**
     * 发送下注
     */
    private void sendBet() {
        if (mSelectedUnit < 0) {
            // 提示选择兵种
            ToastUtil.show(WordUtil.getString(R.string.bamen_select_unit_hint));
            return;
        }
        
        if (mCurrentStatus != 0) {
            // 不在下注时间
            ToastUtil.show(WordUtil.getString(R.string.bamen_not_betting_time));
            return;
        }

        if (mSelectedUnit >= UNIT_GIFT_IDS.length) {
            return;
        }
        final int giftId = UNIT_GIFT_IDS[mSelectedUnit];
        // 若该格子已出现宝箱(坦克)，旧版逻辑是"直接领奖"，不允许继续下注
        if (hasBaoxianForGiftId(giftId)) {
            openRewardDialog(giftId);
            return;
        }
        final int betChip = mSelectedChip;
        // 体验拦截：本局每人最多押 520 个
        if (mBetSumThisRound + betChip > MAX_BET_PER_ROUND) {
            ToastUtil.show("本局最多押" + MAX_BET_PER_ROUND + "个");
            return;
        }
        final String count = String.valueOf(betChip);

        if (TextUtils.isEmpty(mLiveUid) || TextUtils.isEmpty(mStream)) {
            return;
        }

        // 点击派兵时立即播放音效（使用对应门的tick声音作为确认音效）
        if (mMarqueeSoundReady && mSelectedUnit >= 0 && mSelectedUnit < 8) {
            String soundName = "tick" + (mSelectedUnit + 1);
            SoundPoolManager.getInstance().play(soundName);
        }

        LiveHttpUtil.sendGift(mLiveUid, mStream, mLiveUid, giftId, count, 0, 0, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info != null && info.length > 0) {
                    // 下注成功：累加本局本地计数
                    mBetSumThisRound += betChip;
                    JSONObject obj = JSON.parseObject(info[0]);
                    String coin = obj.getString("coin");
                    final String giftToken = obj.getString("gifttoken");
                    boolean socketOk = false;
                    try {
                        if (mContext instanceof LiveActivity) {
                            com.yunbao.live.socket.SocketClient sc = ((LiveActivity) mContext).getSocketClient();
                            socketOk = sc != null && sc.isConnected();
                        }
                    } catch (Exception ignored) {
                    }
                    com.yunbao.common.utils.LogUtil.e("bamen", "bet ok giftId=" + giftId + " count=" + count + " socketOk=" + socketOk + " giftTokenEmpty=" + TextUtils.isEmpty(giftToken));

                    UserBean u = CommonAppConfig.getInstance().getUserBean();
                    // 兼容：有些后端返回不包含 coin（或为空），此时不能把余额清空；改为保留原值并主动刷新一次
                    if (!TextUtils.isEmpty(coin)) {
                        if (u != null) {
                            u.setCoin(coin);
                        }
                        if (mCoin != null) {
                            mCoin.setText(coin);
                        }
                        EventBus.getDefault().post(new CoinChangeEvent(coin));
                    } else {
                        refreshCoin();
                    }
                    if (mContext instanceof LiveActivity) {
                        if (!TextUtils.isEmpty(coin)) {
                            ((LiveActivity) mContext).onCoinChanged(coin);
                        }
                        // 发送socket礼物消息（与原礼物面板一致）
                        LiveGiftBean giftBean = new LiveGiftBean();
                        giftBean.setId(giftId);
                        giftBean.setType(LiveGiftBean.TYPE_NORMAL);
                        giftBean.setFood(true);
                        ((LiveActivity) mContext).sendGiftMessage(giftBean, giftToken, null, 0, 0, mSelectedChip);

                        // 兜底：仅在 Socket 未连接 / giftToken 为空时本地先飘一次，避免“押了没反应”
                        if (!socketOk || TextUtils.isEmpty(giftToken)) {
                            try {
                                LiveReceiveGiftBean rb = new LiveReceiveGiftBean();
                                UserBean me = CommonAppConfig.getInstance().getUserBean();
                                if (me != null) {
                                    rb.setUid(me.getId());
                                    rb.setUserNiceName(me.getUserNiceName());
                                    rb.setAvatar(me.getAvatar());
                                    rb.setLevel(me.getLevel());
                                } else {
                                    rb.setUid(CommonAppConfig.getInstance().getUid());
                                }
                                rb.setToUid(mLiveUid);
                                rb.setToName(null);
                                rb.setGiftId(String.valueOf(giftId));
                                rb.setGiftCount(betChip);
                                rb.setGiftName(getBamenUnitName(giftId));
                                int iconRes = getBamenUnitIconRes(giftId);
                                if (iconRes != 0) {
                                    String pkg = CommonAppContext.getInstance().getPackageName();
                                    Uri uri = Uri.parse("android.resource://" + pkg + "/" + iconRes);
                                    rb.setGiftIcon(uri.toString());
                                }
                                ((LiveActivity) mContext).onSendGift(rb, null);
                            } catch (Exception ignored) {
                            }
                        }
                    }
                } else {
                    ToastUtil.show(msg);
                }
            }

            @Override
            public void onFinish() {
                if (mSendButton != null) {
                    mSendButton.setEnabled(mCurrentStatus == 0 && mSelectedUnit >= 0);
                }
            }
        });
    }
    
    @Override
    public void onDestroy() {
        super.onDestroy();
        stopCountdown();
        stopMarquee();
        stopTankAnim();
        stopRecordsAutoRefresh();
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
    }
    
    /**
     * 游戏状态更新事件
     */
    public static class BamenGameStatusEvent {
        public int status;
        public int giftId;
        public int lastTime;
        
        public BamenGameStatusEvent(int status, int giftId, int lastTime) {
            this.status = status;
            this.giftId = giftId;
            this.lastTime = lastTime;
        }
    }

    /**
     * 个人中奖事件（meishijingsai_kai_yu）
     */
    public static class BamenUserWinEvent {
        public final int giftId;
        public final String giftName;
        public final String lun;

        public BamenUserWinEvent(int giftId, String giftName, String lun) {
            this.giftId = giftId;
            this.giftName = giftName;
            this.lun = lun;
        }
    }

    /**
     * 领取成功事件：用于立即还原坦克为士兵并防止重复领取
     */
    public static class BamenRewardClaimedEvent {
        public final int giftId;
        public final String lun;
        public final String stream;

        public BamenRewardClaimedEvent(int giftId, String lun, String stream) {
            this.giftId = giftId;
            this.lun = lun;
            this.stream = stream;
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onRewardClaimedEvent(BamenRewardClaimedEvent event) {
        if (event == null) {
            return;
        }
        // 只处理当前直播间的领取
        if (!TextUtils.isEmpty(mStream) && !TextUtils.isEmpty(event.stream) && !mStream.equals(event.stream)) {
            return;
        }
        // 领取后：本地先立即消除宝箱状态，避免“下一局点击同一格又弹领奖弹窗”
        if (event.giftId > 0) {
            mRecentlyClaimedAt.put(event.giftId, android.os.SystemClock.uptimeMillis());
            // 本地 giftlist 先置0，立即还原 UI
            if (!mFoodsGiftList.isEmpty()) {
                for (int i = 0; i < mFoodsGiftList.size(); i++) {
                    LiveGiftBean g = mFoodsGiftList.get(i);
                    if (g != null && g.getId() == event.giftId) {
                        g.setBaoxian(0);
                        break;
                    }
                }
            }
            int idx = giftIdToIndex(event.giftId);
            if (idx >= 0) {
                resetUnitIconAtIndex(idx);
            }
            applyBaoxianOverlays();
        }

        // 再刷新 Delicacy.GetDelicacy，最终以服务端状态为准
        refreshCoin();
        loadRecords();
        enableBetting(mCurrentStatus == 0);
    }
}
