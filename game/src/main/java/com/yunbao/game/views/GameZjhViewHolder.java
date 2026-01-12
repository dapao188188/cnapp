package com.yunbao.game.views;

import android.animation.ValueAnimator;
import android.os.Handler;
import android.os.Message;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewStub;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.annotation.OperationType;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.game.GameConsts;
import com.yunbao.game.R;
import com.yunbao.game.bean.GameParam;
import com.yunbao.game.custom.GameBetCoinView;
import com.yunbao.game.custom.PokerView;
import com.yunbao.game.event.GameWindowChangedEvent;
import com.yunbao.game.http.GameHttpConsts;
import com.yunbao.game.http.GameHttpUtil;
import com.yunbao.game.util.GameIconUtil;
import com.yunbao.game.util.GameSoundPool;
import org.greenrobot.eventbus.EventBus;
import java.math.BigDecimal;
import java.util.Random;

/**
 * Created by cxf on 2018/10/31.
 * 智勇三张(炸金花) 游戏
 */

public class GameZjhViewHolder extends AbsGameViewHolder {

    private static final int ZJH_JIANG_LING = 1000;
    private static final int ZJH_TOU_ZHU = 1001;
    private static final int ZJH_KAI = 1002;
    private static final int WHAT_READY_END = 101;//准备倒计时结束
    private static final int WHAT_CARD_ANIM_START = 102;//角色缩小，播放发牌动画
    private static final int WHAT_BET_ANIM_DISMISS = 103;//开始下注横条消失
    private static final int WHAT_BET_COUNT_DOWN = 104;//下注倒计时
    private static final int WHAT_GAME_RESULT = 105;//揭晓游戏结果
    private static final int WHAT_GAME_NEXT = 106;//开始下次游戏
    private static final int MAX_REPEAT_COUNT = 6;
    private static final int TOTAL_TIME = 59;
    private static final int JIANG_LING_TIME = 7;
    private static final int TOU_ZHU_TIME = 43;
    private static final int KAI_TIME = 5;
    private TextView mTip;//提示的横条
    private TextView mReadyCountDown;//准备开始倒计时的TextView
    private View mRoleGroup;
    private int mRepeatCount;
    private Animation mResultAnim;
    //场景高度
    private int mSceneHeight;
    //角色高度
    private int mRoleHeight;
    //显示摆放扑克牌的外框
    private View mPokerGroup;
    private PokerView[] mPokerViews;
    private View[] mRoles;
    private View[] mRoleNames;
    private TextView mBetCountDown;//下注倒计时的TextView
    private TextView mCoinTextView;//显示用户余额的TextView
    private FrameLayout mFlZjhWaiting;
    private GameBetCoinView[] mBetCoinViews;
    private ImageView[] mResults;
    private ImageView mCoverImg;//结束时的遮罩
    private Animation mReadyAnim;//准备开始倒计时的动画
    private Animation mTipHideAnim;//提示横条隐藏的动画
    private Animation mTipShowAnim;//提示横条显示的动画
    private Animation mRoleIdleAnim; //角色待机动画
    private ValueAnimator mRoleScaleAnim;//角色缩小的动画
    private Handler mHandler;
    private int mBetCount;
    //记录开奖位置
    private int mWinIndex;
    //哪个角色获胜了
    private String mWinString;
    //当前游戏阶段
    private int mCurrentStage;
    //随机值数据请求标志
    private @OperationType int mJiaDataRequestType = OperationType.NO_OPERATION;
    //随机值下限
    private int mZjhDataStart = 0;
    //随机值上限
    private int mZjhDataEnd = 0;
    //当前游戏轮数
    private volatile int mRoundCount = 0;

    public GameZjhViewHolder(GameParam param, GameSoundPool gameSoundPool) {
        super(param, gameSoundPool);
        if (mAnchor) {
            mGameViewHeight = DpUtil.dp2px(150);
        } else {
            mGameViewHeight = DpUtil.dp2px(180);
            ViewStub viewStub = findViewById(R.id.view_stub);
            View view = viewStub.inflate();
            view.findViewById(R.id.btn_bet_shi).setOnClickListener(this);
            view.findViewById(R.id.btn_bet_bai).setOnClickListener(this);
            view.findViewById(R.id.btn_bet_qian).setOnClickListener(this);
            view.findViewById(R.id.btn_bet_wan).setOnClickListener(this);
            view.findViewById(R.id.btn_bet_ten_wan).setOnClickListener(this);
            view.findViewById(R.id.btn_bet_hundred_wan).setOnClickListener(this);
            mCoinTextView = view.findViewById(R.id.coin);
            mCoinTextView.setOnClickListener(this);
            GameHttpUtil.getCoin(new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (code == 0 && info.length > 0) {
                        setLastCoin(JSONObject.parseObject(info[0]).getString("coin"));
                    }
                }
            });
        }
        /*GameHttpUtil.getJinhuaIntroduction(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    ToastUtil.show(JSONObject.parseObject(info[0]).getString("zysz"));
                }
            }
        });*/
    }

    @Override
    protected int getLayoutId() {
        /*if (mAnchor) {
            return R.layout.activity_empty;
        } else {
            return R.layout.game_view_zjh;
        }*/
        return R.layout.game_view_zjh;
    }

    @Override
    public void init() {
        //if (!mAnchor) {
            mTip = findViewById(R.id.tip);
            mReadyCountDown = findViewById(R.id.count_down_1);
            mRoleGroup = findViewById(R.id.role_group);
            mSceneHeight = DpUtil.dp2px(150);
            mRoleHeight = DpUtil.dp2px(90);
            mPokerGroup = findViewById(R.id.pokers_group);
            mPokerViews = new PokerView[3];
            mPokerViews[0] = findViewById(R.id.pokers_1);
            mPokerViews[1] = findViewById(R.id.pokers_2);
            mPokerViews[2] = findViewById(R.id.pokers_3);
            mFlZjhWaiting = findViewById(R.id.fl_zjh_waiting);
            mRoles = new View[3];
            mRoles[0] = findViewById(R.id.role_1);
            mRoles[1] = findViewById(R.id.role_2);
            mRoles[2] = findViewById(R.id.role_3);
            mRoleNames = new View[3];
            mRoleNames[0] = findViewById(R.id.name_1);
            mRoleNames[1] = findViewById(R.id.name_2);
            mRoleNames[2] = findViewById(R.id.name_3);
            mBetCountDown = findViewById(R.id.count_down_2);
            mBetCoinViews = new GameBetCoinView[3];
            mBetCoinViews[0] = findViewById(R.id.score_1);
            mBetCoinViews[1] = findViewById(R.id.score_2);
            mBetCoinViews[2] = findViewById(R.id.score_3);
            mResults = new ImageView[3];
            mResults[0] = findViewById(R.id.result_1);
            mResults[1] = findViewById(R.id.result_2);
            mResults[2] = findViewById(R.id.result_3);
            mCoverImg = findViewById(R.id.cover);
            //角色缩小的动画
            mRoleScaleAnim = ValueAnimator.ofFloat(mSceneHeight, mRoleHeight);
            mRoleScaleAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    float v = (float) animation.getAnimatedValue();
                    changeRoleHeight((int) v);
                }
            });
            mRoleScaleAnim.setDuration(1000);
            mResultAnim = new ScaleAnimation(0.2f, 1, 0.2f, 1, Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
            mResultAnim.setDuration(300);

            mRoleIdleAnim = new ScaleAnimation(0.95f, 1f, 0.95f, 1f, Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 1f);
            mRoleIdleAnim.setRepeatCount(-1);
            mRoleIdleAnim.setRepeatMode(Animation.REVERSE);
            mRoleIdleAnim.setDuration(800);

            mReadyAnim = new ScaleAnimation(4, 1, 4, 1, Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
            mReadyAnim.setDuration(1000);
            mReadyAnim.setRepeatMode(Animation.RESTART);
            mReadyAnim.setInterpolator(new AccelerateInterpolator());
            mReadyAnim.setAnimationListener(new Animation.AnimationListener() {
                @Override
                public void onAnimationStart(Animation animation) {

                }

                @Override
                public void onAnimationEnd(Animation animation) {
                    //隐藏准备倒计时
                    if (mReadyCountDown != null && mReadyCountDown.getVisibility() == View.VISIBLE) {
                        mReadyCountDown.setVisibility(View.INVISIBLE);
                    }
                }

                @Override
                public void onAnimationRepeat(Animation animation) {
                    mRepeatCount--;
                    mReadyCountDown.setText(String.valueOf(mRepeatCount));
                }
            });

            mTipShowAnim = new ScaleAnimation(0.2f, 1, 0.2f, 1, Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
            mTipShowAnim.setDuration(500);
            mTipHideAnim = new ScaleAnimation(1, 0.2f, 1, 0.2f, Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
            mTipHideAnim.setDuration(500);
            mTipHideAnim.setAnimationListener(new Animation.AnimationListener() {
                @Override
                public void onAnimationStart(Animation animation) {

                }

                @Override
                public void onAnimationEnd(Animation animation) {
                    if (mTip != null && mTip.getVisibility() == View.VISIBLE) {
                        mTip.setVisibility(View.INVISIBLE);
                    }
                }

                @Override
                public void onAnimationRepeat(Animation animation) {

                }
            });
            mWinString = WordUtil.getString(R.string.game_win);
        //}

        mHandler = new Handler() {
            @Override
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case WHAT_READY_END:
                        //准备倒计时结束
                        anchorCreateGame();
                        break;
                    case WHAT_CARD_ANIM_START:
                        //角色缩小，播放发牌动画
                        playCardAnim();
                        break;
                    case WHAT_BET_ANIM_DISMISS:
                        if (mTip != null) {
                            mTip.startAnimation(mTipHideAnim);
                        }
                        break;
                    case WHAT_BET_COUNT_DOWN:
                        //下注倒计时
                        betCountDown();
                        break;
                    case WHAT_GAME_RESULT:
                        //揭晓游戏结果
                        showGameResult(msg.arg1, (String[]) msg.obj);
                        break;
                    case WHAT_GAME_NEXT:
                        nextGame();
                        break;
                }
            }
        };
    }

    /**
     * 改变角色的高度
     */
    private void changeRoleHeight(int height) {
        //if (!mAnchor) {
            ViewGroup.LayoutParams params = mRoleGroup.getLayoutParams();
            params.height = height;
            mRoleGroup.setLayoutParams(params);
        //}
    }

    /**
     * 显示观众的余额
     */
    @Override
    public void setLastCoin(String coin) {
        if (mCoinTextView != null) {
            mCoinTextView.setText(StringUtil.contact(mChargeString, " ", coin, "  "));
        }
    }

    /**
     * 处理socket回调的数据
     */
    public void handleSocket(int action, JSONObject obj) {
        if (mEnd) {
            return;
        }
        LogUtil.e(mTag, "-----handleSocket--------->" + obj.toJSONString());
        switch (action) {
            case GameConsts.GAME_ACTION_OPEN_WINDOW://打开游戏窗口
                //onGameWindowShow();
                break;
            case GameConsts.GAME_ACTION_CREATE://游戏被创建
                //onGameCreate();
                break;
            case GameConsts.GAME_ACTION_CLOSE://主播关闭游戏
                //onGameClose();
                break;
            case GameConsts.GAME_ACTION_NOTIFY_BET://开始下注
                //onGameBetStart(obj);
                break;
            case GameConsts.GAME_ACTION_BROADCAST_BET://收到下注消息
                //onGameBetChanged(obj);
                break;
            case GameConsts.GAME_ACTION_RESULT://收到游戏结果揭晓的的消息
                //onGameResult(obj);
                break;
        }
    }

    /**
     * 更新炸金花降临UI
     */
    public void onUpdateZjhJiangLingUI(JSONObject obj) {
        int countDownTime = 0;
        if (obj.containsKey("time")) {
            countDownTime = obj.getIntValue("time");
        }
        if (!mShowed) {
            showGameWindow();
        }
        //新的一局游戏开始，隐藏等待下一局UI遮罩
        if (mFlZjhWaiting.getVisibility() == View.VISIBLE) {
            mFlZjhWaiting.setVisibility(View.GONE);
        }
        if (mCurrentStage != ZJH_JIANG_LING) {
            mCurrentStage = ZJH_JIANG_LING;
            int limitTime = TOTAL_TIME - JIANG_LING_TIME;
            if (countDownTime >= limitTime) {
                //隐藏 摆放扑克牌的外框UI
                if (mPokerGroup != null && mPokerGroup.getVisibility() == View.VISIBLE) {
                    mPokerGroup.setVisibility(View.INVISIBLE);
                }

                //隐藏 开奖结果UI
                if (mResults != null) {
                    for (ImageView imageView : mResults) {
                        if (imageView != null && imageView.getVisibility() == View.VISIBLE) {
                            imageView.setVisibility(View.INVISIBLE);
                        }
                    }
                }

                //隐藏 下注UI
                if (mBetCoinViews != null) {
                    for (GameBetCoinView coinView : mBetCoinViews) {
                        if (coinView != null) {
                            coinView.reset();
                            coinView.setVisibility(View.INVISIBLE);
                        }
                    }
                }

                //隐藏 结束时中奖的遮罩
                if (mCoverImg != null && mCoverImg.getVisibility() == View.VISIBLE) {
                    mCoverImg.setVisibility(View.INVISIBLE);
                }

                //显示 即将开始游戏提示UI
                if (mTip != null) {
                    if (mTip.getVisibility() != View.VISIBLE) {
                        mTip.setVisibility(View.VISIBLE);
                    }
                    mTip.setText(R.string.game_wait_start);
                }

                //显示 即将开始倒计时UI
                mRepeatCount = countDownTime - limitTime;
                if (mReadyCountDown != null && mReadyCountDown.getVisibility() != View.VISIBLE) {
                    mReadyCountDown.setVisibility(View.VISIBLE);
                    mReadyCountDown.setText(String.valueOf(mRepeatCount));
                    mReadyAnim.setRepeatCount(mRepeatCount - 1);
                    mReadyCountDown.clearAnimation();
                    mReadyCountDown.startAnimation(mReadyAnim);
                }

                //执行人物角色待机动画
                if (mRoles != null) {
                    for (View view : mRoles) {
                        if (view != null) {
                            view.startAnimation(mRoleIdleAnim);
                        }
                    }
                }

                //显示 人物角色名称UI
                if (mRoleNames != null) {
                    for (View name : mRoleNames) {
                        if (name != null && name.getVisibility() != View.VISIBLE) {
                            name.setVisibility(View.VISIBLE);
                        }
                    }
                }

                //更改人物角色高度
                changeRoleHeight(mSceneHeight);
            }
        }
    }

    /**
     * 更新炸金花投注UI
     */
    public void onUpdateZjhTouZhuUI(JSONObject jsonObject) {
        int countDownTime = 0;
        if (jsonObject.containsKey("time")) {
            countDownTime = jsonObject.getIntValue("time");
        }
        if (!mShowed) {
            showGameWindow();
        }
        if (mCurrentStage != ZJH_TOU_ZHU) {
            mCurrentStage = ZJH_TOU_ZHU;
            if (mHandler != null) {
                //执行发牌动作
                mHandler.removeMessages(WHAT_CARD_ANIM_START);
                mHandler.sendEmptyMessage(WHAT_CARD_ANIM_START);
                //下注倒计时
                mHandler.removeMessages(WHAT_BET_COUNT_DOWN);
                mHandler.sendEmptyMessage(WHAT_BET_COUNT_DOWN);
                //开始下注横条消失
                mHandler.removeMessages(WHAT_BET_ANIM_DISMISS);
                mHandler.sendEmptyMessageDelayed(WHAT_BET_ANIM_DISMISS, 1500);
            }

            //隐藏 人物角色名字UI
            if (mRoleNames != null) {
                for (View name : mRoleNames) {
                    if (name != null && name.getVisibility() == View.VISIBLE) {
                        name.setVisibility(View.INVISIBLE);
                    }
                }
            }

            //隐藏 开奖结果UI
            if (mResults != null) {
                for (ImageView imageView : mResults) {
                    if (imageView != null && imageView.getVisibility() == View.VISIBLE) {
                        imageView.setVisibility(View.INVISIBLE);
                    }
                }
            }

            //显示 下注UI
            if (mBetCoinViews != null) {
                for (GameBetCoinView coinView : mBetCoinViews) {
                    if (coinView != null) {
                        if (coinView.getVisibility() != View.VISIBLE) {
                            coinView.setVisibility(View.VISIBLE);
                        }
                        coinView.setOnClickListener(this);
                    }
                }
            }

            //执行 角色缩小动画
            if (mRoleScaleAnim != null) {
                mRoleScaleAnim.start();
            }

            //执行人物角色待机动画
            if (mRoles != null) {
                for (View view : mRoles) {
                    if (view != null) {
                        view.startAnimation(mRoleIdleAnim);
                    }
                }
            }

            int limitTime = TOTAL_TIME - JIANG_LING_TIME - TOU_ZHU_TIME;
            if (countDownTime >= limitTime) {
                //显示 倒计时UI
                mBetCount = countDownTime - limitTime;
                if (mBetCountDown != null) {
                    if (mBetCountDown.getVisibility() != View.VISIBLE) {
                        mBetCountDown.setVisibility(View.VISIBLE);
                    }
                    mBetCountDown.setText(String.valueOf(mBetCount));
                }

                //显示 开始支持提示UI
                if (mTip != null) {
                    if (mTip.getVisibility() != View.VISIBLE) {
                        mTip.setVisibility(View.VISIBLE);
                    }
                    mTip.setText(R.string.game_start_support);
                    mTip.startAnimation(mTipShowAnim);
                }

                //显示 下注牌UI
                if (mBetCoinViews != null) {
                    for (View v : mBetCoinViews) {
                        if (v != null && v.getVisibility() != View.VISIBLE) {
                            v.setVisibility(View.VISIBLE);
                        }
                    }
                }
                playGameSound(GameSoundPool.GAME_SOUND_BET_START);
            }
            updateJiaData();
        } else {
            if (countDownTime % 3 == 0) {
                getData();
            }
        }
    }

    /**
     * 更新炸金花开奖UI
     */
    public void onUpdateZjhKaiUI(JSONObject obj) {
        int countDownTime = 0;
        if (obj.containsKey("time")) {
            countDownTime = obj.getIntValue("time");
        }
        if (!mShowed) {
            showGameWindow();
            if (mHandler != null) {
                //执行发牌动作
                mHandler.removeMessages(WHAT_CARD_ANIM_START);
                mHandler.sendEmptyMessage(WHAT_CARD_ANIM_START);
            }
        }
        mJiaDataRequestType = OperationType.NO_OPERATION;
        if (mCurrentStage != ZJH_KAI && obj.containsKey("card") && !obj.getString("card").equals("undefined")) {
            int firstEnterFuncStage = mCurrentStage;
            mCurrentStage = ZJH_KAI;
            mWinIndex = obj.getIntValue("pos") - 1;;

            if (firstEnterFuncStage != ZJH_TOU_ZHU) {
                //若已经到了开奖阶段，但是首次进入该方法标记却不是投注阶段，说明是本局游戏过了投注阶段才进的直播间
                if (mFlZjhWaiting.getVisibility() == View.GONE) {
                    mFlZjhWaiting.setVisibility(View.VISIBLE);
                }
            }

            //隐藏 人物角色名字UI
            if (mRoleNames != null) {
                for (View name : mRoleNames) {
                    if (name != null && name.getVisibility() == View.VISIBLE) {
                        name.setVisibility(View.INVISIBLE);
                    }
                }
            }

            //执行 角色缩小动画
            if (mRoleScaleAnim != null) {
                mRoleScaleAnim.cancel();
                mRoleScaleAnim.start();
            }

            //执行人物角色待机动画
            if (mRoles != null) {
                for (View view : mRoles) {
                    if (view != null) {
                        view.startAnimation(mRoleIdleAnim);
                    }
                }
            }

            //显示 下注UI
            if (mBetCoinViews != null) {
                for (GameBetCoinView coinView : mBetCoinViews) {
                    if (coinView != null) {
                        if (coinView.getVisibility() != View.VISIBLE) {
                            coinView.setVisibility(View.VISIBLE);
                        }
                        coinView.setOnClickListener(null);
                    }
                }
            }

            //显示 揭晓结果提示UI
            if (mTip != null) {
                if (mTip.getVisibility() != View.VISIBLE) {
                    mTip.setVisibility(View.VISIBLE);
                }
                mTip.setText(R.string.game_show_result);
                mTip.startAnimation(mTipShowAnim);
                if (mHandler != null) {
                    mHandler.sendEmptyMessageDelayed(WHAT_BET_ANIM_DISMISS, 1500);
                }
            }

            if (mHandler != null) {
                //执行 开奖动画
                String[][] result = JSON.parseObject(obj.getString("card"), String[][].class);
                for (int i = 0, length = result.length; i < length; i++) {
                    Message msg = Message.obtain();
                    msg.what = WHAT_GAME_RESULT;
                    msg.arg1 = i;
                    msg.obj = result[i];
                    mHandler.sendMessageDelayed(msg, i * 2000L);
                }
            }
        }

        if (countDownTime == 0) {
            //倒计时最后一秒 请求开奖结果接口
            String round = obj.getString("lun");
            GameHttpUtil.gameSettle(round, new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (code == 0) {
                        JSONObject obj = JSON.parseObject(info[0]);
                        setLastCoin(obj.getString("coin"));
                        int winCoin = obj.getIntValue("gamecoin");
                        if (winCoin > 0) {
                            DialogUitl.showSimpleTipDialog(mContext, mWinString, "+" + winCoin + mCoinName);
                        } else {
                            ToastUtil.show(R.string.game_lose_tip);
                        }
                    } else {
                        ToastUtil.show(msg);
                    }
                }
            });
        }
    }

    /**
     * 更新随机值、下注信息
     */
    private void updateJiaData() {
        if (
            mJiaDataRequestType == OperationType.NO_OPERATION ||
            mJiaDataRequestType == OperationType.OPERATION_FAILED
        ) {
            mJiaDataRequestType = OperationType.OPERATING;
            GameHttpUtil.getJiaData(mLiveUid, mStream, new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (code == 0 && info.length > 0) {
                        JSONObject jsonObject = JSONObject.parseObject(info[0]);
                        int roundCount = jsonObject.getInteger("lun");
                        if (mRoundCount != roundCount) {
                            //随机值上限和下限。每轮游戏仅更新一次
                            mRoundCount = roundCount;
                            mZjhDataStart = jsonObject.getIntValue("zysz_data_start");
                            mZjhDataEnd = jsonObject.getIntValue("zysz_data_end");
                            //用户总下注信息首次进入游戏仅更新一次
                            updateUserTotalBetCoin(false, jsonObject);
                            updateTotalBetCoin(false, false, jsonObject);
                        }
                    }
                    mJiaDataRequestType = OperationType.OPERATION_SUCCEED;
                }

                @Override
                public void onError() {
                    mJiaDataRequestType = OperationType.OPERATION_FAILED;
                }
            });
        }
    }

    private void getData() {
        GameHttpUtil.getData(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    JSONObject jsonObject = JSONObject.parseObject(info[0]);
                    updateTotalBetCoin(false, true, jsonObject);
                }
            }
        });
    }

    /**
     * 更新总投注值
     */
    private void updateTotalBetCoin(boolean isUserBet, boolean isUseRandomValue, JSONObject obj) {
        int sumtotal1 = obj.getIntValue("sumtotal1");
        int sumtotal2 = obj.getIntValue("sumtotal2");
        int sumtotal3 = obj.getIntValue("sumtotal3");
        if (isUserBet) {
            //String uid = obj.getString("uid");
            int money = obj.getIntValue("money");
            int pos = obj.getIntValue("pos") - 1;
            if (mBetCoinViews != null) {
                if (isUseRandomValue) {
                    if (pos == 0) {
                        sumtotal1 = money + getRandomValue(pos) * 10;
                    } else if (pos == 1) {
                        sumtotal2 = money + getRandomValue(pos) * 10;
                    } else {
                        sumtotal3 = money + getRandomValue(pos) * 10;
                    }
                }
                mBetCoinViews[pos].updateTotalBetVal(money);
                GameHttpUtil.updateJiaData(sumtotal1, sumtotal2, sumtotal3, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {

                    }
                });
            }
        } else {
            if (isUseRandomValue) {
                int randomValue1 = 0;
                int randomValue2 = 0;
                int randomValue3 = 0;
                if (mBetCoinViews != null) {
                    if (mBetCoinViews[0] != null) {
                        randomValue1 = getRandomValue(0) * 10;
                        mBetCoinViews[0].updateTotalBetVal(randomValue1);
                    }
                    if (mBetCoinViews[1] != null) {
                        randomValue2 = getRandomValue(1) * 10;
                        mBetCoinViews[1].updateTotalBetVal(randomValue2);
                    }
                    if (mBetCoinViews[2] != null) {
                        randomValue3 = getRandomValue(2) * 10;
                        mBetCoinViews[2].updateTotalBetVal(randomValue3);
                    }
                }
                sumtotal1 += randomValue1;
                sumtotal2 += randomValue2;
                sumtotal3 += randomValue3;
                GameHttpUtil.updateJiaData(sumtotal1, sumtotal2, sumtotal3, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {

                    }
                });
            } else {
                if (mBetCoinViews != null) {
                    if (mBetCoinViews[0] != null) {
                        mBetCoinViews[0].updateTotalBetVal(sumtotal1);
                    }
                    if (mBetCoinViews[1] != null) {
                        mBetCoinViews[1].updateTotalBetVal(sumtotal2);
                    }
                    if (mBetCoinViews[2] != null) {
                        mBetCoinViews[2].updateTotalBetVal(sumtotal3);
                    }
                }
            }
        }
    }

    /**
     * 更新用户总投注值
     */
    private void updateUserTotalBetCoin(boolean isUserBet, JSONObject obj) {
        if (isUserBet) {
            String uid = obj.getString("uid");
            boolean isSelf = uid.equals(CommonAppConfig.getInstance().getUid());
            if (isSelf) {
                //自己下的注
                int pos = obj.getIntValue("pos") - 1;
                int money = obj.getIntValue("money");
                if (mBetCoinViews != null) {
                    if (pos >= 0 && pos < 3) {
                        if (mBetCoinViews[pos] != null) {
                            mBetCoinViews[pos].updateUserBetVal(money);
                        }
                    }
                }
                playGameSound(GameSoundPool.GAME_SOUND_BET_SUCCESS);
            }
        } else {
            int sumtotaluser1 = obj.getIntValue("sumtotaluser1");
            int sumtotaluser2 = obj.getIntValue("sumtotaluser2");
            int sumtotaluser3 = obj.getIntValue("sumtotaluser3");
            if (mBetCoinViews != null) {
                if (mBetCoinViews[0] != null) {
                    mBetCoinViews[0].updateUserBetVal(sumtotaluser1);
                }
                if (mBetCoinViews[1] != null) {
                    mBetCoinViews[1].updateUserBetVal(sumtotaluser2);
                }
                if (mBetCoinViews[2] != null) {
                    mBetCoinViews[2].updateUserBetVal(sumtotaluser3);
                }
            }
        }
    }

    /**
     * 角色缩小后，播放发牌动画
     */
    private void playCardAnim() {
        //角色靠右
        if (mBetCoinViews != null) {
            for (View v : mBetCoinViews) {
                if (v != null && v.getVisibility() == View.INVISIBLE) {
                    v.setVisibility(View.INVISIBLE);
                }
            }
        }

        //显示摆放扑克牌的外框UI
        if (mPokerGroup != null && mPokerGroup.getVisibility() != View.VISIBLE) {
            mPokerGroup.setVisibility(View.VISIBLE);
        }

        //执行发牌动画
        if (mPokerViews != null) {
            for (PokerView pv : mPokerViews) {
                if (pv != null) {
                    pv.sendCard();
                }
            }
        }
    }

    /**
     * 下注倒计时
     */
    private void betCountDown() {
        mBetCount--;
        if (mBetCount > 0) {
            if (mBetCountDown != null) {
                mBetCountDown.setText(String.valueOf(mBetCount));
            }
            if (mHandler != null) {
                mHandler.sendEmptyMessageDelayed(WHAT_BET_COUNT_DOWN, 1000);
            }
        } else {
            if (mBetCountDown != null) {
                mBetCountDown.setVisibility(View.INVISIBLE);
            }
        }
    }

    /**
     * 观众下注
     */
    private void audienceBetGame(final int index) {
        if (mAnchor || mBetCount <= 0) {
            return;
        }
        GameHttpUtil.gameJinhuaBetForGlobal(mLiveUid, mStream, mBetMoney, index, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    JSONObject jsonObject = JSON.parseObject(info[0]);
                    UserBean userBean = CommonAppConfig.getInstance().getUserBean();
                    if (userBean != null) {
                        userBean.setLevel(jsonObject.getIntValue("level"));
                    }
                    String coin = jsonObject.getString("coin");
                    BigDecimal coinBd = new BigDecimal(coin);
                    if (coinBd.compareTo(BigDecimal.ZERO) <= 0) {
                        ToastUtil.show(WordUtil.getString(R.string.live_coin_not_enough2));
                    }
                    updateUserTotalBetCoin(true, jsonObject);
                    updateTotalBetCoin(true, true, jsonObject);
                    setLastCoin(coin);
                } else {
                    ToastUtil.show(msg);
                }
            }
        });
    }

    /**
     * 揭晓游戏结果
     */
    private void showGameResult(int i, String[] result) {
        if (mPokerViews[i] != null) {
            mPokerViews[i].showResult(GameIconUtil.getPoker(result[0]), GameIconUtil.getPoker(result[1]), GameIconUtil.getPoker(result[2]));
        }
        if (mResults[i] != null) {
            mResults[i].setVisibility(View.VISIBLE);
            mResults[i].setImageResource(GameIconUtil.getJinHuaResult(result[6]));
            mResults[i].startAnimation(mResultAnim);
        }
        if (i == 2) {
            if (mCoverImg != null && mWinIndex >= 0) {
                int coverRes = 0;
                switch (mWinIndex) {
                    case 0:
                        coverRes = R.mipmap.bg_game_win_left;
                        break;
                    case 1:
                        coverRes = R.mipmap.bg_game_win_middle;
                        break;
                    case 2:
                        coverRes = R.mipmap.bg_game_win_right;
                        break;
                }
                mCoverImg.setVisibility(View.VISIBLE);
                mCoverImg.setImageResource(coverRes);
            }
            playGameSound(GameSoundPool.GAME_SOUND_RESULT);
        }
    }

    /**
     * 主播在8秒准备时间结束后，请求接口，创建游戏
     */
    @Override
    public void anchorCreateGame() {

    }

    @Override
    protected void getGameResult() {

    }

    /**
     * 游戏中途进入直播间的打开游戏窗口
     */
    @Override
    public void enterRoomOpenGameWindow() {

    }

    /**
     * 开始下次游戏
     */
    @Override
    protected void nextGame() {

    }

    @Override
    public void anchorCloseGame() {
        if (mBetStarted) {
            ToastUtil.show(R.string.game_wait_end);
            return;
        }
        if (mGameActionListener != null) {
            mGameActionListener.zjhAnchorCloseGame();
        }

        EventBus.getDefault().post(new GameWindowChangedEvent(false, 0));
    }

    private int getRandomValue(int index) {
        /*long seed;
        switch (index) {
            case 0:
                seed = 222222L;
                break;
            case 1:
                seed = 444444L;
                break;
            default:
                seed = 666666L;
                break;
        }
        return new Random(seed).nextInt(mZjhDataEnd - mZjhDataStart + 1) + mZjhDataStart;*/
        return new Random().nextInt(mZjhDataEnd - mZjhDataStart + 1) + mZjhDataStart;
    }

    /**
     * 主播关闭游戏的回调
     */
    private void onGameClose() {
        LogUtil.e(mTag, "---------onGameClose----------->");
        hideGameWindow();
        release();
    }

    @Override
    public void release() {
        mEnd = true;
        GameHttpUtil.cancel(GameHttpConsts.GET_COIN);
        GameHttpUtil.cancel(GameHttpConsts.GAME_JINHUA_CREATE);
        GameHttpUtil.cancel(GameHttpConsts.GAME_JINHUA_BET);
        GameHttpUtil.cancel(GameHttpConsts.GAME_SETTLE);
        GameHttpUtil.cancel(GameHttpConsts.GET_GAME_INTRO);
        GameHttpUtil.cancel(GameHttpConsts.GAME_GET_JIA_DATA);
        GameHttpUtil.cancel(GameHttpConsts.GAME_JIN_HUA_BET_FOR_GLOBAL);
        GameHttpUtil.cancel(GameHttpConsts.GAME_GET_DATA);
        GameHttpUtil.cancel(GameHttpConsts.GAME_UPDATE_JIA_DATA);
        super.release();
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
            mHandler = null;
        }

        if (mRoleScaleAnim != null) {
            mRoleScaleAnim.cancel();
            mRoleScaleAnim = null;
        }
        if (mReadyCountDown != null) {
            mReadyCountDown.clearAnimation();
            mReadyCountDown = null;
        }
        if (mTip != null) {
            mTip.clearAnimation();
            mTip = null;
        }
        if (mRoles != null) {
            for (View v : mRoles) {
                if (v != null) {
                    v.clearAnimation();
                }
            }
            mRoles = null;
        }
        if (mResults != null) {
            for (View v : mResults) {
                if (v != null) {
                    v.clearAnimation();
                }
            }
            mResults = null;
        }
        if (mPokerViews != null) {
            for (PokerView pokerView : mPokerViews) {
                if (pokerView != null) {
                    pokerView.recycleBitmap();
                }
            }
            mPokerViews = null;
        }
        LogUtil.e(mTag, "---------release----------->");
    }

    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.score_1) {
            audienceBetGame(1);
        } else if (i == R.id.score_2) {
            audienceBetGame(2);
        } else if (i == R.id.score_3) {
            audienceBetGame(3);
        } else if (i == R.id.btn_bet_shi) {
            mBetMoney = 10;
            playGameSound(GameSoundPool.GAME_SOUND_BET_CHOOSE);
        } else if (i == R.id.btn_bet_bai) {
            mBetMoney = 100;
            playGameSound(GameSoundPool.GAME_SOUND_BET_CHOOSE);
        } else if (i == R.id.btn_bet_qian) {
            mBetMoney = 1000;
            playGameSound(GameSoundPool.GAME_SOUND_BET_CHOOSE);
        } else if (i == R.id.btn_bet_wan) {
            mBetMoney = 10000;
            playGameSound(GameSoundPool.GAME_SOUND_BET_CHOOSE);
        } else if (i == R.id.btn_bet_ten_wan) {
            mBetMoney = 100000;
            playGameSound(GameSoundPool.GAME_SOUND_BET_CHOOSE);
        } else if (i == R.id.btn_bet_hundred_wan) {
            mBetMoney = 1000000;
            playGameSound(GameSoundPool.GAME_SOUND_BET_CHOOSE);
        } else if (i == R.id.coin) {
            forwardCharge();
        }
    }

}
