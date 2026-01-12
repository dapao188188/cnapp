package com.yunbao.live.views;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.os.CountDownTimer;
import android.os.Handler;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.opensource.svgaplayer.SVGACallback;
import com.opensource.svgaplayer.SVGADrawable;
import com.opensource.svgaplayer.SVGADynamicEntity;
import com.opensource.svgaplayer.SVGAImageView;
import com.opensource.svgaplayer.SVGAParser;
import com.opensource.svgaplayer.SVGAVideoEntity;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.bean.GoodsBean;
import com.yunbao.common.bean.LevelBean;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.CommonHttpConsts;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.BitmapUtil;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.LanguageUtil;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.ScreenDimenUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.TaskScheduler;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.views.AbsViewHolder;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.activity.LiveAnchorActivity;
import com.yunbao.live.activity.LiveAudienceActivity;
import com.yunbao.live.adapter.LiveChatAdapter;
import com.yunbao.live.adapter.LiveMicAvatarAdapter;
import com.yunbao.live.adapter.LiveUserAdapter;
import com.yunbao.live.bean.GlobalGiftBean;
import com.yunbao.live.bean.LiveAnimalWinBean;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.live.bean.LiveBuyGuardMsgBean;
import com.yunbao.live.bean.LiveChatBean;
import com.yunbao.live.bean.LiveDanMuBean;
import com.yunbao.live.bean.LiveEnterRoomBean;
import com.yunbao.live.bean.LiveGiftPrizePoolWinBean;
import com.yunbao.live.bean.LiveLuckGiftWinBean;
import com.yunbao.live.bean.LiveReceiveGiftBean;
import com.yunbao.live.bean.LiveUserGiftBean;
import com.yunbao.live.custom.LiveLightView;
import com.yunbao.live.custom.TopGradual;
import com.yunbao.live.dialog.LiveUserDialogFragment;
import com.yunbao.live.event.LiveMicSeatEvent;
import com.yunbao.live.event.LiveSoundLevelEvent;
import com.yunbao.live.event.ReceiveCoinEvent;
import com.yunbao.live.http.LiveHttpConsts;
import com.yunbao.live.http.LiveHttpUtil;
import com.yunbao.live.presenter.LiveDanmuPresenter;
import com.yunbao.live.presenter.LiveEnterRoomAnimPresenter;
import com.yunbao.live.presenter.LiveGiftAnimPresenter;
import com.yunbao.live.presenter.LiveLightAnimPresenter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import pl.droidsonroids.gif.GifImageView;

/**
 * Created by cxf on 2018/10/9.
 * 直播间公共逻辑
 */

public class LiveRoomViewHolder extends AbsViewHolder implements View.OnClickListener {

    private static final String TASK_REFRESH_USER_LIST = "refreshUserList";
    private static final String TASK_TIME_CHARGE = "timeCharge";//计时收费房间定时请求接口扣费
    private static final String TASK_ANCHOR_PAUSE = "anchorPause";//主播切后台
    private static final String TASK_ANCHOR_LIGHT = "anchorLight";//主播飘心
    private static final String TASK_ANCHOR_LIVE_TIME = "anchorLiveTime";//主播直播时长
    private static final String TASK_ANCHOR_CHECK_LIVE = "anchorCheckLive";//主播checkLive

    private int mOffsetY;
    private ViewGroup mRoot;
    private ImageView mAvatar;
    private ImageView mLevelAnchor;
    private TextView mName;
    private TextView mID;
    private View mBtnFollow;
    private TextView mVotesName;//映票名称
    private TextView mVotes;
    private TextView mGuardNum;//守护人数
    private TextView mTvUserNum;//直播间人数
    private ImageView mBtnMic;//主播闭麦/开麦
    private boolean mAnchorMicMuted;
    private RecyclerView mUserRecyclerView;
    private RecyclerView mChatRecyclerView;
    private LiveUserAdapter mLiveUserAdapter;
    private LiveChatAdapter mLiveChatAdapter;
    private View mBtnRedPack;
    private String mLiveUid;
    private String mStream;
    // 今日云票：北京时间00:00起累计（客户端侧增量更新）
    private double mTodayVotesValue = 0d;
    // 累计云票（votestotal）：用于从“累计值”推算今日增量
    private double mLastCumulativeVotes = -1d;
    private LiveLightAnimPresenter mLightAnimPresenter;
    private LiveEnterRoomAnimPresenter mLiveEnterRoomAnimPresenter;
    private LiveDanmuPresenter mLiveDanmuPresenter;
    private LiveGiftAnimPresenter mLiveGiftAnimPresenter;
    private HttpCallback mRefreshUserListCallback;
    private HttpCallback mTimeChargeCallback;
    protected int mUserListInterval;//用户列表刷新时间的间隔
    private GifImageView mGifImageView;
    private SVGAImageView mSVGAImageView;
    private ViewGroup mLiveGiftPrizePoolContainer;
    private TextView mLiveTimeTextView;//主播的直播时长
    private int mAnchorLiveTime;//主播直播时间
    private View mGroupGoods;
    private ImageView mGoodsThumb;
    private TextView mGoodsName;
    private TextView mGoodsPrice;
    private GoodsBean mShowGoodsBean;//直播间当前展示的商品
    private LiveRoomBtnViewHolder mBtnViewHolder;
    private int mUserNumValue;
    private StringBuilder mStringBuilder;
    private TaskScheduler mTaskScheduler;
    private TextView tvShenlong;
    private SVGAImageView shenlongSvge;
    private SVGAImageView svgaFood;
    private SVGAImageView mSvgaFootball;
    // 全站转盘入口（旋转图标）
    private ImageView mGlobalTurntableIcon;
    private ObjectAnimator mGlobalTurntableRotateAnim;
    private ImageView ivFood;
    private ImageView iv_longzhu_text;
    private ImageView ivTvHuodong;
    private Handler mHandler;
    private int laststatus = -1;
    private int mLastMeishiGiftType = -1;
    private String currentShenlongSvgurl = "";
    private TextView animalGameTime;
    private TextView animalGameStage;
    private TextView harryGameTime;  // 暂时不需要
    private TextView footBallGameTime;  // 暂时不需要
    private FrameLayout harryGameBtn;

    // 左下角：连麦头像条（8席，音频-only）
    private RecyclerView mMicAvatarRv;
    private LiveMicAvatarAdapter mMicAvatarAdapter;
    private List<com.yunbao.live.bean.LiveVoiceLinkMicBean> mMicSeatList;

    // 右侧入口：指挥官图标动效（呼吸 + 扫光）
    private ImageView mFoodCommanderIcon;
    private View mFoodCommanderShine;
    private ObjectAnimator mFoodCommanderPulseAnim;
    private ObjectAnimator mFoodCommanderShineAnim;
    private float mFoodCommanderShineFromX;

    private ImageView mHarryCommanderIcon;
    private View mHarryCommanderShine;
    private ObjectAnimator mHarryCommanderPulseAnim;
    private ObjectAnimator mHarryCommanderShineAnim;
    private float mHarryCommanderShineFromX;
    
    // 幸运哈利新UI组件
    private ImageView mHarryIcon;  // 主图标（3/5/7星）
    private View mHarryShine;  // 光效
    private ProgressBar mHarryProgressBar;  // 进度条
    private TextView mHarryStageText;  // 阶段文字（3星轻机枪/5星能量机枪/7星核心重炮）
    
    // 倒计时
    private CountDownTimer animalTimer;
    private CountDownTimer harryTimer; // 暂时不需要
    private CountDownTimer footBallTimer; // 暂时不需要
    private static final long INTERVAL = 1000;   // 每秒更新一次

    public LiveRoomViewHolder(Context context, ViewGroup parentView, GifImageView gifImageView, SVGAImageView svgaImageView, ViewGroup liveGiftPrizePoolContainer) {
        super(context, parentView);
        mGifImageView = gifImageView;
        mSVGAImageView = svgaImageView;
        mLiveGiftPrizePoolContainer = liveGiftPrizePoolContainer;
        View group_1 = findViewById(R.id.group_1);
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) group_1.getLayoutParams();
        params.topMargin = ScreenDimenUtil.getInstance().getStatusBarHeight() + DpUtil.dp2px(5);
        group_1.requestLayout();
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_live_room;
    }

    @Override
    public void init() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        SVGAParser.Companion.shareParser().init(mContext);
        ivTvHuodong = findViewById(R.id.tv_huodong);
        ivTvHuodong.setOnClickListener(this);
        shenlongSvge = findViewById(R.id.shenlong_svga);
        shenlongSvge.setOnClickListener(this);
        ivFood = findViewById(R.id.iv_food);
        iv_longzhu_text = findViewById(R.id.iv_longzhu_text);
        mRoot = findViewById(R.id.root);
        tvShenlong = findViewById(R.id.tv_shenlong);
        mAvatar = findViewById(R.id.avatar);
        mLevelAnchor = findViewById(R.id.level_anchor);
        mName = findViewById(R.id.name);
        mID = findViewById(R.id.id_val);
        mBtnFollow = findViewById(R.id.btn_follow);
        mVotesName = findViewById(R.id.votes_name);
        mVotes = findViewById(R.id.votes);
        mGuardNum = findViewById(R.id.guard_num);
        mTvUserNum = findViewById(R.id.tv_user_num);
        mTvUserNum.setOnClickListener(this);
        //用户头像列表
        mUserRecyclerView = findViewById(R.id.user_recyclerView);
        mUserRecyclerView.setHasFixedSize(true);

        // 左下角：8人上麦头像条（默认隐藏）
        mMicAvatarRv = findViewById(R.id.rv_mic_avatar_bar);
        if (mMicAvatarRv != null) {
            final boolean isAnchor = (mContext instanceof LiveAnchorActivity);
            mMicSeatList = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                mMicSeatList.add(new com.yunbao.live.bean.LiveVoiceLinkMicBean());
            }
            // 右侧窄栏：2列 * 最多4行，避免挡住聊天
            mMicAvatarRv.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(mContext, 2));
            mMicAvatarAdapter = new LiveMicAvatarAdapter(mContext, mMicSeatList, isAnchor, uid -> {
                if (!isAnchor || TextUtils.isEmpty(uid)) {
                    return;
                }
                DialogUitl.showSimpleDialog(mContext, "断开该用户连麦？", new DialogUitl.SimpleCallback() {
                    @Override
                    public void onConfirmClick(Dialog dialog, String content) {
                        if (!(mContext instanceof LiveActivity)) {
                            return;
                        }
                        com.yunbao.live.socket.SocketClient client = ((LiveActivity) mContext).getSocketClient();
                        // uname 传 "undefined" 避免房间里弹空昵称提示
                        com.yunbao.live.socket.SocketLinkMicUtil.anchorCloseLinkMic(client, uid, "undefined");
                    }
                });
            });
            mMicAvatarRv.setAdapter(mMicAvatarAdapter);
            mMicAvatarRv.setVisibility(View.GONE);
        }
        mUserRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.HORIZONTAL, false));
        mLiveUserAdapter = new LiveUserAdapter(mContext);
        mLiveUserAdapter.setOnItemClickListener(new OnItemClickListener<UserBean>() {
            @Override
            public void onItemClick(UserBean bean, int position) {
                showUserDialog(bean.getId());
            }
        });
        mUserRecyclerView.setAdapter(mLiveUserAdapter);
        //聊天栏
        mChatRecyclerView = (RecyclerView) findViewById(R.id.chat_recyclerView);
        mChatRecyclerView.setHasFixedSize(true);
        mChatRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        mChatRecyclerView.addItemDecoration(new TopGradual());
        mLiveChatAdapter = new LiveChatAdapter(mContext);
        mLiveChatAdapter.setOnItemClickListener(new OnItemClickListener<LiveChatBean>() {
            @Override
            public void onItemClick(LiveChatBean bean, int position) {
                showUserDialog(bean.getId());
            }
        });
        mChatRecyclerView.setAdapter(mLiveChatAdapter);
        // 左上角：今日云票（北京时间00:00起）
        if (LanguageUtil.isZh()) {
            mVotesName.setText(StringUtil.contact("今日", CommonAppConfig.getInstance().getVotesName()));
        } else {
            mVotesName.setText(CommonAppConfig.getInstance().getVotesName());
        }

        mGroupGoods = findViewById(R.id.group_goods);
        mGoodsThumb = findViewById(R.id.goods_thumb);
        mGoodsName = findViewById(R.id.goods_name);
        mGoodsPrice = findViewById(R.id.goods_price);
        findViewById(R.id.btn_goods_detail).setOnClickListener(this);
        findViewById(R.id.btn_close_live).setOnClickListener(this);
        mBtnMic = findViewById(R.id.btn_mic);
        if (mBtnMic != null) {
            // 闭麦按钮已迁移到底部栏（view_live_anchor.xml：btn_msg 与 btn_function 中间）
            mBtnMic.setVisibility(View.GONE);
        }
        findViewById(R.id.ll_food).setOnClickListener(this);
        harryGameBtn = findViewById(R.id.harry_game);
        harryGameBtn.setOnClickListener(this);
        findViewById(R.id.football_game).setOnClickListener(this);
        mGlobalTurntableIcon = findViewById(R.id.iv_global_turntable);
        if (mGlobalTurntableIcon != null) {
            mGlobalTurntableIcon.setOnClickListener(this);
            mGlobalTurntableIcon.setVisibility(View.GONE);
        }
        animalGameTime = findViewById(R.id.animal_game_time);
        animalGameStage = findViewById(R.id.animal_game_stage);
        harryGameTime = findViewById(R.id.harry_game_time);
        footBallGameTime = findViewById(R.id.football_game_time);
        svgaFood = findViewById(R.id.svga_food);

        // 指挥官图标（对应右侧 Sorteio/Mario 两个入口）
        mFoodCommanderIcon = findViewById(R.id.iv_food_commander_icon);
        mFoodCommanderShine = findViewById(R.id.v_food_commander_shine);
        mHarryCommanderIcon = findViewById(R.id.iv_harry_commander_icon);
        mHarryCommanderShine = findViewById(R.id.v_harry_commander_shine);
        
        // 幸运哈利新UI组件
        mHarryIcon = findViewById(R.id.iv_harry_icon);
        mHarryShine = findViewById(R.id.v_harry_shine);
        mHarryProgressBar = findViewById(R.id.harry_progress_bar);
        mHarryStageText = findViewById(R.id.harry_game_stage);
        
        setupCommanderEntryAnimators();
        mBtnFollow.setOnClickListener(this);
        mAvatar.setOnClickListener(this);
        View btnVotes = findViewById(R.id.btn_votes);
        View btnGuard = findViewById(R.id.btn_guard);
        //if (CommonAppConfig.getInstance().isTeenagerType()) {
            //btnVotes.setVisibility(View.GONE);
            //btnGuard.setVisibility(View.GONE);
        //} else {
            btnVotes.setOnClickListener(this);
            btnGuard.setOnClickListener(this);
        //}

        mBtnRedPack = findViewById(R.id.btn_red_pack);
        mBtnRedPack.setOnClickListener(this);
        if (mContext instanceof LiveAudienceActivity) {
            if (!((LiveActivity) mContext).isChatRoom()) {
                mRoot.setOnClickListener(this);
            }
        } else {
            mLiveTimeTextView = findViewById(R.id.live_time);
            mLiveTimeTextView.setVisibility(View.VISIBLE);
        }
        mLightAnimPresenter = new LiveLightAnimPresenter(mContext, mParentView);
        mLiveEnterRoomAnimPresenter = new LiveEnterRoomAnimPresenter(mContext, mContentView);
        mTaskScheduler = new TaskScheduler();
    }

    private void setupCommanderEntryAnimators() {
        setupOneCommanderEntryAnimators(true);
        setupOneCommanderEntryAnimators(false);
    }

    private void setupOneCommanderEntryAnimators(boolean isFood) {
        final ImageView icon = isFood ? mFoodCommanderIcon : mHarryCommanderIcon;
        final View shine = isFood ? mFoodCommanderShine : mHarryCommanderShine;
        if (icon == null) {
            return;
        }

        ObjectAnimator pulse = ObjectAnimator.ofPropertyValuesHolder(
                icon,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.06f, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.06f, 1f)
        );
        pulse.setDuration(900);
        pulse.setRepeatCount(ObjectAnimator.INFINITE);
        pulse.start();

        if (isFood) {
            mFoodCommanderPulseAnim = pulse;
        } else {
            mHarryCommanderPulseAnim = pulse;
        }

        if (shine == null) {
            return;
        }

        shine.post(() -> {
            View parent = (View) shine.getParent();
            int parentW = parent != null ? parent.getWidth() : 0;
            int shineW = shine.getWidth();
            if (parentW <= 0) parentW = 60;
            if (shineW <= 0) shineW = 26;
            float fromX = -(parentW / 2f + shineW);
            float toX = (parentW / 2f + shineW);

            PropertyValuesHolder alpha = PropertyValuesHolder.ofFloat(View.ALPHA, 0f, 0.65f, 0f);
            PropertyValuesHolder tx = PropertyValuesHolder.ofFloat(View.TRANSLATION_X, fromX, toX);

            ObjectAnimator anim = ObjectAnimator.ofPropertyValuesHolder(shine, alpha, tx);
            anim.setDuration(1300);
            anim.setRepeatCount(ObjectAnimator.INFINITE);
            anim.setInterpolator(new LinearInterpolator());

            shine.setTranslationX(fromX);
            shine.setAlpha(0f);
            anim.start();

            if (isFood) {
                mFoodCommanderShineFromX = fromX;
                if (mFoodCommanderShineAnim != null) {
                    mFoodCommanderShineAnim.cancel();
                }
                mFoodCommanderShineAnim = anim;
            } else {
                mHarryCommanderShineFromX = fromX;
                if (mHarryCommanderShineAnim != null) {
                    mHarryCommanderShineAnim.cancel();
                }
                mHarryCommanderShineAnim = anim;
            }
        });
    }

    private void cancelCommanderEntryAnimators() {
        if (mFoodCommanderPulseAnim != null) {
            mFoodCommanderPulseAnim.cancel();
            mFoodCommanderPulseAnim = null;
        }
        if (mFoodCommanderShineAnim != null) {
            mFoodCommanderShineAnim.cancel();
            mFoodCommanderShineAnim = null;
        }
        if (mFoodCommanderShine != null) {
            mFoodCommanderShine.setAlpha(0f);
            mFoodCommanderShine.setTranslationX(mFoodCommanderShineFromX);
        }

        if (mHarryCommanderPulseAnim != null) {
            mHarryCommanderPulseAnim.cancel();
            mHarryCommanderPulseAnim = null;
        }
        if (mHarryCommanderShineAnim != null) {
            mHarryCommanderShineAnim.cancel();
            mHarryCommanderShineAnim = null;
        }
        if (mHarryCommanderShine != null) {
            mHarryCommanderShine.setAlpha(0f);
            mHarryCommanderShine.setTranslationX(mHarryCommanderShineFromX);
        }
    }

    public void showShenLong(int shenlongSwitch, int current, int total, int isShenlongWin, String shenlongType) {
        if (isShenlongWin == 1) {
            harryGameBtn.setVisibility(View.VISIBLE);
            //播放礼物特效
            tvShenlong.setVisibility(View.GONE);
            iv_longzhu_text.setVisibility(View.GONE);
            shenlongSvge.setVisibility(View.GONE);
            
            // 更新幸运哈利UI - 爆奖状态
            updateHarryUI(100, shenlongType);
            
            showShenlongAnimation(shenlongType);
            ((LiveActivity) mContext).showHarry(-1, shenlongType);
        } else {
            if (shenlongSwitch == 1) {
                harryGameBtn.setVisibility(View.VISIBLE);
                iv_longzhu_text.setVisibility(View.GONE);
                tvShenlong.setVisibility(View.GONE);
                shenlongSvge.setVisibility(View.GONE);
                
                // 计算进度百分比
                int progressPercent = 0;
                if (total > 0) {
                    progressPercent = (int) ((float) current / total * 100);
                    if (progressPercent > 100) progressPercent = 100;
                }
                
                // 更新幸运哈利UI
                updateHarryUI(progressPercent, shenlongType);
                
                showShenlongProgressAnimation(progressPercent, shenlongType);
                ((LiveActivity) mContext).showHarry(progressPercent, shenlongType);
            } else {
                harryGameBtn.setVisibility(View.GONE);
                shenlongSvge.setVisibility(View.GONE);
                tvShenlong.setVisibility(View.GONE);
                iv_longzhu_text.setVisibility(View.GONE);
            }
        }
    }
    
    /**
     * 更新幸运哈利UI（图标、进度条、阶段文字）
     * @param progressPercent 进度百分比 0-100
     * @param shenlongType 神龙类型 "3"/"5"/"7"（每次随机，不是顺序升级）
     * 
     * 逻辑说明：
     * - 3星火箭：目标1.2亿钻，奖励30万钻，显示轻机枪图标
     * - 5星火箭：目标2.8亿钻，奖励70万钻，显示能量机枪图标
     * - 7星火箭：目标4亿钻，奖励100万钻，显示核心重炮图标
     * - 每局进度从0-100%，达到100%爆奖后，下一局随机选择3/5/7星之一
     */
    private void updateHarryUI(int progressPercent, String shenlongType) {
        if (mHarryIcon == null || mHarryProgressBar == null || mHarryStageText == null) {
            return;
        }
        
        // 更新进度条（每局独立从0-100%）
        mHarryProgressBar.setProgress(progressPercent);
        
        // 根据当前局的类型（随机）更新图标和文字
        if ("3".equals(shenlongType)) {
            mHarryIcon.setImageResource(R.drawable.harry_light_gun);
            mHarryStageText.setText(WordUtil.getString(R.string.harry_stage_3star));
        } else if ("5".equals(shenlongType)) {
            mHarryIcon.setImageResource(R.drawable.harry_energy_gun);
            mHarryStageText.setText(WordUtil.getString(R.string.harry_stage_5star));
        } else if ("7".equals(shenlongType)) {
            mHarryIcon.setImageResource(R.drawable.harry_heavy_cannon);
            mHarryStageText.setText(WordUtil.getString(R.string.harry_stage_7star));
        }
        
        // 根据进度添加动画效果（进度越高越刺激）
        if (mHarryShine != null) {
            if (progressPercent >= 80) {
                // 80%以上：快速闪烁（即将爆奖）
                startHarryShineAnimation(300);
            } else if (progressPercent >= 50) {
                // 50-80%：中速闪烁
                startHarryShineAnimation(600);
            } else if (progressPercent >= 20) {
                // 20-50%：慢速闪烁
                startHarryShineAnimation(1000);
            } else {
                // 20%以下：无闪烁（刚开始）
                stopHarryShineAnimation();
            }
        }
    }
    
    /**
     * 启动幸运哈利光效动画
     */
    private void startHarryShineAnimation(long duration) {
        if (mHarryShine == null) return;
        
        ObjectAnimator shineAnim = ObjectAnimator.ofFloat(mHarryShine, "alpha", 0f, 0.8f, 0f);
        shineAnim.setDuration(duration);
        shineAnim.setRepeatCount(ObjectAnimator.INFINITE);
        shineAnim.start();
    }
    
    /**
     * 停止幸运哈利光效动画
     */
    private void stopHarryShineAnimation() {
        if (mHarryShine != null) {
            mHarryShine.animate().cancel();
            mHarryShine.setAlpha(0f);
        }
    }

    public void showShenlongProgressAnimation(int progress, String shenlongType) {
        // 旧的神龙SVGA动画已废弃，现在使用新的UI（进度条+武器图标）
        // 这个方法保留空实现以兼容旧代码调用
        /*
        if (shenlongType.equals("3")){
            iv_longzhu_text.setImageResource(R.mipmap.ic_three_star_rocket);
        }else if (shenlongType.equals("5")){
            iv_longzhu_text.setImageResource(R.mipmap.ic_five_star_rocket);
        }else if (shenlongType.equals("7")){
            iv_longzhu_text.setImageResource(R.mipmap.ic_seven_star_rocket);
        }
        */

        String fileurl = "";
        if (progress >= 0 && progress < 10) {
            fileurl = "dragon_10.svga";
        } else if (progress >= 10 && progress < 20) {
            fileurl = "dragon_20.svga";
        } else if (progress >= 20 && progress < 30) {
            fileurl = "dragon_30.svga";
        } else if (progress >= 30 && progress < 40) {
            fileurl = "dragon_40.svga";
        } else if (progress >= 40 && progress < 50) {
            fileurl = "dragon_50.svga";
        } else if (progress >= 50 && progress < 60) {
            fileurl = "dragon_60.svga";
        } else if (progress >= 60 && progress < 70) {
            fileurl = "dragon_70.svga";
        } else if (progress >= 70 && progress < 80) {
            fileurl = "dragon_80.svga";
        } else if (progress >= 80 && progress < 90) {
            fileurl = "dragon_90.svga";
        } else if (progress >= 90 && progress < 95) {
            fileurl = "dragon_95.svga";
        }else if (progress>=95 && progress<100){
            fileurl = "dragon_95.svga";
        }

        if (currentShenlongSvgurl.equals(fileurl)){
            return;
        }
        currentShenlongSvgurl = fileurl;

        Bitmap bitmap = getShenlongStarsMap(shenlongType);

        SVGAParser.Companion.shareParser().decodeFromAssets(currentShenlongSvgurl, new SVGAParser.ParseCompletion() {
            @Override
            public void onComplete(SVGAVideoEntity mSVGAVideoEntity) {
                if (LiveRoomViewHolder.this == null){
                    return;
                }
                SVGADynamicEntity dynamicEntity = new SVGADynamicEntity();
                dynamicEntity.setDynamicImage(bitmap, "content");
//                                dynamicEntity.setDynamicText("x" + multiple, textPaint, "psd_6504");
//                                dynamicEntity.setDynamicText("x" + multiple, textPaint, "psd_8758");
                SVGADrawable drawable = new SVGADrawable(mSVGAVideoEntity, dynamicEntity);
                shenlongSvge.stopAnimation();
                shenlongSvge.clearAnimation();
                shenlongSvge.setImageDrawable(drawable);
                shenlongSvge.setLoops(-1);
                shenlongSvge.startAnimation();
            }

            @Override
            public void onError() {

            }
        }, null);

        shenlongSvge.setCallback(new SVGACallback() {
            @Override
            public void onPause() {

            }

            @Override
            public void onFinished() {
                shenlongSvge.clear();
                shenlongSvge.stopAnimation();
                shenlongSvge.clearAnimation();
            }

            @Override
            public void onRepeat() {

            }

            @Override
            public void onStep(int i, double v) {

            }
        });
    }

    private Bitmap getShenlongStarsMap(String shenlongType) {
        Bitmap  bitmap ;
        if (shenlongType.equals("7")){
            bitmap = BitmapUtil.getInstance().decodeBitmap(R.mipmap.star7);
        }else  if (shenlongType.equals("5")){
            bitmap = BitmapUtil.getInstance().decodeBitmap(R.mipmap.star5);
        }else{
            bitmap = BitmapUtil.getInstance().decodeBitmap(R.mipmap.star3);
        }
        return bitmap;
    }

    public void showShenlongAnimation(String shenlongType) {
        // 旧的神龙爆奖SVGA动画已废弃，整个方法已注释
        // 这个方法保留空实现以兼容旧代码调用
    }

    public void onMeiShiStatus(int status,int gifttype, int lastTime){
        // status=2 时，同一阶段可能会多次推送不同中奖 giftid，需要允许刷新图标
        if (status == laststatus && (status != 2 || gifttype == mLastMeishiGiftType)) {
            return;
        }
        laststatus=status;
        mLastMeishiGiftType = gifttype;
        ivFood.setVisibility(View.GONE);
        if (status==0){
            if (animalGameStage != null) {
                animalGameStage.setText(WordUtil.getString(R.string.bamen_stage_prepare));
            }
            if (animalGameTime != null) {
                animalGameTime.setVisibility(View.VISIBLE);
            }
            setFoodCommanderIconDefault();
            startAnimalCountdown(lastTime+1);
            ivFood.setImageResource(R.mipmap.xuan_ping);
            SVGAParser.Companion.shareParser().decodeFromAssets("zoon_wait.svga", new SVGAParser.ParseCompletion() {
                @Override
                public void onComplete(SVGAVideoEntity mSVGAVideoEntity) {
                    if (LiveRoomViewHolder.this==null){
                        return;
                    }

                    SVGADynamicEntity dynamicEntity = new SVGADynamicEntity();
                    SVGADrawable drawable = new SVGADrawable(mSVGAVideoEntity, dynamicEntity);
                    svgaFood.clear();
                    svgaFood.stopAnimation();
                    svgaFood.clearAnimation();
                    svgaFood.setImageDrawable(drawable);
                    svgaFood.setLoops(-1);
                    svgaFood.startAnimation();
                }

                @Override
                public void onError() {

                }
            }, null);
            svgaFood.setCallback(new SVGACallback() {
                @Override
                public void onPause() {

                }

                @Override
                public void onFinished() {

                }

                @Override
                public void onRepeat() {}

                @Override
                public void onStep(int i, double v) {

                }
            });
        }else if (status==1){
            if (animalGameStage != null) {
                animalGameStage.setText(WordUtil.getString(R.string.bamen_stage_fight));
            }
            if (animalGameTime != null) {
                animalGameTime.setVisibility(View.GONE);
            }
            if (animalTimer != null) {
                animalTimer.cancel();
                animalTimer = null;
            }
            setFoodCommanderIconDefault();
            ivFood.setImageResource(R.mipmap.pengren);
            SVGAParser.Companion.shareParser().decodeFromAssets("zoon_rolling.svga", new SVGAParser.ParseCompletion() {
                @Override
                public void onComplete(SVGAVideoEntity mSVGAVideoEntity) {

                    if (LiveRoomViewHolder.this==null||status!=1){
                        return;
                    }
                    SVGADynamicEntity dynamicEntity = new SVGADynamicEntity();
                    SVGADrawable drawable = new SVGADrawable(mSVGAVideoEntity, dynamicEntity);
                    svgaFood.stopAnimation();
                    svgaFood.clearAnimation();
                    svgaFood.clear();

                    svgaFood.setImageDrawable(drawable);
                    svgaFood.setLoops(-1);
                    svgaFood.startAnimation();
                }

                @Override
                public void onError() {

                }
            }, null);
            svgaFood.setCallback(new SVGACallback() {
                @Override
                public void onPause() {

                }

                @Override
                public void onFinished() {

                }

                @Override
                public void onRepeat() {

                }

                @Override
                public void onStep(int i, double v) {

                }
            });
        }else if (status==2){
            if (animalGameStage != null) {
                animalGameStage.setText(WordUtil.getString(R.string.bamen_stage_report));
            }
            if (animalGameTime != null) {
                animalGameTime.setVisibility(View.GONE);
            }
            if (animalTimer != null) {
                animalTimer.cancel();
                animalTimer = null;
            }
            setFoodCommanderIconWin(gifttype);
            String meishiUrl="";
            // int mipmapId=0; // 旧的food图标已删除，不再需要
            switch (gifttype){
                case 127:
                    //企鹅
                    meishiUrl="zoon_final_qie.svga";
                    // mipmapId=R.mipmap.food_127_new;
                    break;
                case 120:
                    //刺猬
                    meishiUrl="zoon_final_ciwei.svga";
                    // mipmapId=R.mipmap.food_120_new;

                    break;
                case 121:
                    //小狗
                    meishiUrl="zoon_final_gou.svga";
                    // mipmapId=R.mipmap.food_121_new;

                    break;
                case 122:
                    //浣熊
                    meishiUrl="zoon_final_huanxiong.svga";
                    // mipmapId=R.mipmap.food_122_new;

                    break;
                case 123:
                    //老虎
                    meishiUrl="zoon_final_laohu.svga";
                    // mipmapId=R.mipmap.food_123_new;

                    break;
                case 124:
                    //狮子
                    meishiUrl="zoon_final_shizi.svga";
                    // mipmapId=R.mipmap.food_124_new;

                    break;
                case 126:
                    //大象
                    meishiUrl="zoon_final_daxiang.svga";
                    // mipmapId=R.mipmap.food_126_new;

                    break;
                case 125:
                    //恐龙
                    meishiUrl="zoon_final_konglong.svga";
                    // mipmapId=R.mipmap.food_125_new;

                    break;
            }

            // int finalMipmapId = mipmapId; // 已废弃
            if (mHandler==null) {
                mHandler = new Handler();
            }
            // ivFood.setImageResource(finalMipmapId); // 旧food图标已删除
            SVGAParser.Companion.shareParser().decodeFromAssets(meishiUrl, new SVGAParser.ParseCompletion() {
                @Override
                public void onComplete(SVGAVideoEntity mSVGAVideoEntity) {

                    if (LiveRoomViewHolder.this==null||status!=2){
                        return;
                    }
                    SVGADynamicEntity dynamicEntity = new SVGADynamicEntity();
                    SVGADrawable drawable = new SVGADrawable(mSVGAVideoEntity, dynamicEntity);
                    svgaFood.stopAnimation();
                    svgaFood.clearAnimation();
                    svgaFood.clear();
                    svgaFood.setCallback(new SVGACallback() {
                        @Override
                        public void onPause() {

                        }

                        @Override
                        public void onFinished() {

                        }

                        @Override
                        public void onRepeat() {

                        }

                        @Override
                        public void onStep(int i, double v) {

                        }
                    });

                    svgaFood.setImageDrawable(drawable);
                    svgaFood.setLoops(-1);
                    svgaFood.startAnimation();
                }

                @Override
                public void onError() {

                }
            }, null);
        }
    }

    private void setFoodCommanderIconDefault() {
        if (mFoodCommanderIcon != null) {
            mFoodCommanderIcon.setImageResource(R.drawable.bamen_commander);
        }
    }

    private void setFoodCommanderIconWin(int giftType) {
        if (mFoodCommanderIcon == null) {
            return;
        }
        int resId = getBamenUnitIconRes(giftType);
        if (resId != 0) {
            mFoodCommanderIcon.setImageResource(resId);
        } else {
            mFoodCommanderIcon.setImageResource(R.drawable.bamen_commander);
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
     * 显示智勇三张的svga动画
     */
    public void showFootBallSvga() {
        mSvgaFootball = findViewById(R.id.svga_football);
        // 临时下线：智勇三张不对用户开放（先隐藏入口、不可点击）
        if (mSvgaFootball != null) {
            try {
                mSvgaFootball.stopAnimation();
                mSvgaFootball.clearAnimation();
                mSvgaFootball.clear();
            } catch (Exception ignore) {
            }
            mSvgaFootball.setOnClickListener(null);
            mSvgaFootball.setVisibility(View.GONE);
        }
        return;
    }

    /**
     * 显示直播间左上角按钮
     *
     * @param showPan        是否显示转盘
     * @param prizePoolLevel 奖池等级
     */
    public void showBtn(boolean showPan, int prizePoolLevel, int dailyTaskSwitch) {
        /*if (CommonAppConfig.getInstance().isTeenagerType()) {
            return;
        }*/
        // 全站转盘入口：用房间内旋转图标展示，不在左上角按钮栏里展示
        setGlobalTurntableEntryVisible(showPan);

        // 左上角按钮栏只保留：每日任务 / 奖池（不再塞转盘）
        if (prizePoolLevel < 0 && dailyTaskSwitch != 1) {
            return;
        }
        if (mBtnViewHolder == null) {
            mBtnViewHolder = new LiveRoomBtnViewHolder(mContext, (ViewGroup) findViewById(R.id.btn_container), false, prizePoolLevel, dailyTaskSwitch);
            mBtnViewHolder.addToParent();
            mBtnViewHolder.subscribeActivityLifeCycle();
//            mPrizePoolLevel = mBtnViewHolder.getPrizePoolLevel();
//            mPrizePoolGuang = mBtnViewHolder.getPrizePoolGuang();
//            if (mLiveGiftAnimPresenter != null) {
//                mLiveGiftAnimPresenter.setPrizePoolView(mPrizePoolLevel, mPrizePoolGuang);
//            }
        }
        mBtnViewHolder.showPrizeLevel(prizePoolLevel);
    }

    /**
     * 显示/隐藏全站转盘入口（旋转图标）
     */
    private void setGlobalTurntableEntryVisible(boolean visible) {
        if (mGlobalTurntableIcon == null) return;
        if (visible) {
            mGlobalTurntableIcon.setVisibility(View.VISIBLE);
            if (mGlobalTurntableRotateAnim == null) {
                mGlobalTurntableRotateAnim = ObjectAnimator.ofFloat(mGlobalTurntableIcon, "rotation", 0f, 360f);
                mGlobalTurntableRotateAnim.setDuration(1200);
                mGlobalTurntableRotateAnim.setInterpolator(new LinearInterpolator());
                mGlobalTurntableRotateAnim.setRepeatCount(ObjectAnimator.INFINITE);
                mGlobalTurntableRotateAnim.setRepeatMode(ObjectAnimator.RESTART);
            }
            try {
                mGlobalTurntableRotateAnim.start();
            } catch (Exception ignore) {
            }
        } else {
            mGlobalTurntableIcon.setVisibility(View.GONE);
            if (mGlobalTurntableRotateAnim != null) {
                try {
                    mGlobalTurntableRotateAnim.cancel();
                } catch (Exception ignore) {
                }
            }
        }
    }


    /**
     * 显示主播头像
     */
    public void setAvatar(String url) {
        if (mAvatar != null) {
            ImgLoader.displayAvatar(mContext, url, mAvatar);
        }
    }

    /**
     * 显示主播等级
     */
    public void setAnchorLevel(int anchorLevel) {
        if (mLevelAnchor != null) {
            LevelBean levelBean = CommonAppConfig.getInstance().getAnchorLevel(anchorLevel);
            if (levelBean != null) {
                ImgLoader.display(mContext, levelBean.getThumbIcon(), mLevelAnchor);
            }
        }
    }

    /**
     * 显示用户名
     */
    public void setName(String name) {
        if (mName != null) {
            mName.setText(name);
        }
    }

    /**
     * 显示房间号
     */
    public void setRoomNum(String roomNum) {
        if (mID != null) {
            mID.setText(roomNum);
        }
    }

    /**
     * 显示直播标题
     */
    public void setTitle(String title) {
        if (!TextUtils.isEmpty(title)) {
            if (mLiveGiftAnimPresenter == null) {
                mLiveGiftAnimPresenter = new LiveGiftAnimPresenter(
                        mContext,
                        mContentView,
                        mGifImageView,
                        mSVGAImageView,
                        mLiveGiftPrizePoolContainer
                );
            }
            mLiveGiftAnimPresenter.showLiveTitleAnim(title);
        }
    }


    /**
     * 显示是否关注
     */
    public void setAttention(int attention) {
        if (mBtnFollow != null) {
            if (attention == 0) {
                if (mBtnFollow.getVisibility() != View.VISIBLE) {
                    mBtnFollow.setVisibility(View.VISIBLE);
                }
            } else {
                if (mBtnFollow.getVisibility() == View.VISIBLE) {
                    mBtnFollow.setVisibility(View.GONE);
                }
            }
        }
    }

    /**
     * 显示刷新直播间用户列表
     */
    public void setUserList(List<LiveUserGiftBean> list) {
        if (mLiveUserAdapter != null) {
            mLiveUserAdapter.refreshList(list);
        }
    }

    /**
     * 初始化“今日云票”
     * @param todayVotes 今天入账云票（北京时间00:00起）
     * @param cumulativeVotes 累计云票（votestotal，用于后续通过累计值差值推算增量）
     */
    public void setTodayVotes(String todayVotes, String cumulativeVotes) {
        mTodayVotesValue = toDoubleSafe(todayVotes);
        mLastCumulativeVotes = toDoubleSafe(cumulativeVotes);
        renderTodayVotes();
    }

    /**
     * 兼容旧调用：历史代码把“累计云票(votestotal)”当成直接展示值。
     * 现在左上角展示“今日云票”，因此把该值当成“累计云票”输入，用差值推算今日增量。
     */
    public void setVotes(String cumulativeVotes) {
        updateTodayVotesFromCumulative(cumulativeVotes);
    }

    /**
     * 兼容：后端仍可能推送累计云票(votestotal)。这里用累计值差，实时增加“今日云票”。
     */
    private void updateTodayVotesFromCumulative(String newCumulativeVotes) {
        double cur = toDoubleSafe(newCumulativeVotes);
        if (cur < 0) {
            return;
        }
        if (mLastCumulativeVotes >= 0) {
            double delta = cur - mLastCumulativeVotes;
            if (delta > 0) {
                mTodayVotesValue += delta;
            }
        }
        mLastCumulativeVotes = cur;
        renderTodayVotes();
    }

    private void renderTodayVotes() {
        if (mVotes != null) {
            // 服务器可能返回带小数，显示时尽量保持整数样式
            mVotes.setText(StringUtil.formatVotes(mTodayVotesValue));
        }
    }

    private double toDoubleSafe(String s) {
        if (TextUtils.isEmpty(s)) return 0d;
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return 0d;
        }
    }

    /**
     * 显示主播守护人数
     */
    public void setGuardNum(int guardNum) {
        if (mGuardNum != null) {
            if (guardNum > 0) {
                mGuardNum.setText(String.format(WordUtil.getString(R.string.ren), guardNum));
            } else {
                mGuardNum.setText(R.string.main_list_no_data);
            }
        }
    }

    private void showUserNum() {
        if (mTvUserNum != null) {
            String num = "";
            if (mUserNumValue > 99) {
                num = "99+";
            } else {
                if (mUserNumValue < 0) {
                    mUserNumValue = 0;
                }
                num = String.valueOf(mUserNumValue);
            }
            mTvUserNum.setText(num);
        }
    }

    public void setUserNum(int userNum) {
        mUserNumValue = userNum;
        showUserNum();
    }

    public void increaseUserNum(int num) {
//        mUserNumValue += num;
//        showUserNum();
        refreshUserList();
    }


    public void decreaseUserNum(int num) {
//        mUserNumValue -= num;
//        if (mUserNumValue < 0) {
//            mUserNumValue = 0;
//        }
//        showUserNum();
        refreshUserList();
    }

    public void setLiveInfo(String liveUid, String stream, int userListInterval) {
        mLiveUid = liveUid;
        mStream = stream;
        mUserListInterval = userListInterval;
    }

    /**
     * 守护信息发生变化
     */
    public void onGuardInfoChanged(LiveBuyGuardMsgBean bean) {
        setGuardNum(bean.getGuardNum());
        // bean.getVotes() 为累计云票(votestotal)
        updateTodayVotesFromCumulative(bean.getVotes());
        if (mLiveUserAdapter != null) {
            mLiveUserAdapter.onGuardChanged(bean.getUid(), bean.getGuardType());
        }
    }

    /**
     * 设置红包按钮是否可见
     */
    public void setRedPackBtnVisible(boolean visible) {
        /*if (CommonAppConfig.getInstance().isTeenagerType()) {
            return;
        }*/
        if (mBtnRedPack != null) {
            if (visible) {
                if (mBtnRedPack.getVisibility() != View.VISIBLE) {
                    mBtnRedPack.setVisibility(View.VISIBLE);
                }
            } else {
                if (mBtnRedPack.getVisibility() == View.VISIBLE) {
                    mBtnRedPack.setVisibility(View.INVISIBLE);
                }
            }
        }
    }

    @Override
    public void onClick(View v) {
        if (!canClick()) {
            return;
        }
        int id = v.getId();
        if (id == R.id.root) {
            light();
        } else if (id == R.id.ll_food) {
            ((LiveActivity) mContext).openGiftFoodWindow();
        } else if (id == R.id.harry_game) {
            // 幸运哈利：直接打开神龙礼物面板，不再使用独立游戏界面
            ((LiveActivity) mContext).openGiftHarryWindow();
        } else if (id == R.id.avatar) {
            showAnchorUserDialog();
        } else if (id == R.id.btn_follow) {
            follow();
        } else if (id == R.id.btn_votes) {
            if (!((AbsActivity) mContext).checkLogin()) {
                return;
            }
            openContributeWindow();
        } else if (id == R.id.btn_guard) {
            if (!((AbsActivity) mContext).checkLogin()) {
                return;
            }
            ((LiveActivity) mContext).openGuardListWindow();
        } else if (id == R.id.btn_red_pack) {
            if (!((AbsActivity) mContext).checkLogin()) {
                return;
            }
            ((LiveActivity) mContext).openRedPackListWindow();
        } else if (id == R.id.btn_goods_detail) {
            forwardGoods();
        } else if (id == R.id.btn_close_live) {
            if (mContext instanceof LiveAnchorActivity) {
                ((LiveAnchorActivity) mContext).closeLive();
            } else if (mContext instanceof LiveAudienceActivity) {
                ((LiveAudienceActivity) mContext).onBackPressed();
            }
        } else if (id == R.id.tv_user_num) {
            ((LiveActivity) mContext).showUserListDialog();
        } else if (id == R.id.football_game || id == R.id.svga_football) {
            // 临时下线：智勇三张不对用户开放
            return;
        } else if (id == R.id.iv_global_turntable) {
            // 全站转盘入口（旋转图标）
            ((LiveActivity) mContext).openLuckPanWindow();
        }
    }

    /**
     * 查看直播间当前商品
     */
    private void forwardGoods() {
        if (mContext != null && mContext instanceof LiveAudienceActivity) {
            ((LiveAudienceActivity) mContext).liveGoodsFloat();
        }
        LiveBean liveBean = ((LiveActivity) mContext).getLiveBean();
        if (mShowGoodsBean != null) {
            if (mShowGoodsBean.getType() == 1) {
                RouteUtil.forwardGoodsDetailOutSide(mContext, mShowGoodsBean.getId(), false, liveBean);
            } else {
                RouteUtil.forwardGoodsDetail(mContext, mShowGoodsBean.getId(), false, mLiveUid, null, liveBean);
            }
        }
    }

    /**
     * 关注主播
     */
    public void follow() {
        if (!((AbsActivity) mContext).checkLogin()) {
            return;
        }
        if (TextUtils.isEmpty(mLiveUid)) {
            return;
        }
        CommonHttpUtil.setAttention(mLiveUid, new CommonCallback<Integer>() {
            @Override
            public void callback(Integer isAttention) {
                if (isAttention == 1) {
                    String userName = CommonAppConfig.getInstance().getUserBean().getUserNiceName();
                    ((LiveActivity) mContext).sendSystemMessage(
                            StringUtil.contact(userName, "关注了主播"),
                            StringUtil.contact(userName, " followed the anchor"));
                }
            }
        });
    }

    /**
     * 用户进入房间，用户列表添加该用户
     */
    public void insertUser(LiveUserGiftBean bean) {
        if (mLiveUserAdapter != null) {
            mLiveUserAdapter.insertItem(bean);
        }
    }

    /**
     * 用户进入房间，添加僵尸粉
     */
    public void insertUser(List<LiveUserGiftBean> list) {
        if (mLiveUserAdapter != null) {
            mLiveUserAdapter.insertList(list);
        }
    }

    /**
     * 用户离开房间，用户列表删除该用户
     */
    public void removeUser(String uid) {
        if (mLiveUserAdapter != null) {
            mLiveUserAdapter.removeItem(uid);
        }
    }

    /**
     * 刷新用户列表
     */
    private void refreshUserList() {
        if (mRefreshUserListCallback == null) {
            mRefreshUserListCallback = new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (code == 0 && info.length > 0) {
                        JSONObject obj = JSON.parseObject(info[0]);
                        // 定时同步“今日云票”（服务端 getUserLists.votestotal 已统一为：北京时间00:00起 + action=101 口径）
                        // 这样即使某些 socket 消息未携带最新 votestotal，也能在间隔内自动刷新到最新值
                        try {
                            String today = obj.getString("votestotal");
                            if (!TextUtils.isEmpty(today)) {
                                setTodayVotes(today, today);
                            }
                        } catch (Exception ignore) {
                        }
                        if (mLiveUserAdapter != null) {
                            List<LiveUserGiftBean> list = JSON.parseArray(obj.getString("userlist"), LiveUserGiftBean.class);
                            mLiveUserAdapter.refreshList(list);
                        }
                        setUserNum(obj.getIntValue("nums"));
                    }
                }
            };
        }
        LiveHttpUtil.getUserList(mLiveUid, mStream, mRefreshUserListCallback);
    }

    /**
     * 开始刷新用户列表
     */
    public void startRefreshUserList() {
        if (mTaskScheduler != null) {
            int interval = mUserListInterval > 0 ? mUserListInterval : 60000;
            mTaskScheduler.startTask(TASK_REFRESH_USER_LIST, interval, interval, new Runnable() {
                @Override
                public void run() {
                    refreshUserList();
                }
            });
        }
    }

    /**
     * 请求计时收费的扣费接口
     */
    private void requestTimeCharge() {
        if (mTimeChargeCallback == null) {
            mTimeChargeCallback = new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (mContext instanceof LiveAudienceActivity) {
                        final LiveAudienceActivity liveAudienceActivity = (LiveAudienceActivity) mContext;
                        if (code == 0) {
                            liveAudienceActivity.roomChargeUpdateVotes();
                        } else {
                            if (mTaskScheduler != null) {
                                mTaskScheduler.cancelTask(TASK_TIME_CHARGE);
                            }
                            liveAudienceActivity.pausePlay();
                            if (code == 1008) {//余额不足
                                liveAudienceActivity.setCoinNotEnough(true);
                                DialogUitl.showSimpleDialog(mContext, WordUtil.getString(R.string.live_coin_not_enough), false,
                                        new DialogUitl.SimpleCallback2() {
                                            @Override
                                            public void onConfirmClick(Dialog dialog, String content) {
                                                RouteUtil.forwardMyCoin(mContext);
                                            }

                                            @Override
                                            public void onCancelClick() {
                                                liveAudienceActivity.exitLiveRoom();
                                            }
                                        });
                            }
                        }
                    }
                }
            };
        }
        LiveHttpUtil.timeCharge(mLiveUid, mStream, mTimeChargeCallback);
    }

    /**
     * 开始请求计时收费的扣费接口
     */
    public void startRequestTimeCharge() {
        if (mTaskScheduler != null) {
            mTaskScheduler.startTask(TASK_TIME_CHARGE, 60000, 60000, new Runnable() {
                @Override
                public void run() {
                    requestTimeCharge();
                }
            });
        }
    }


    /**
     * 添加聊天消息到聊天栏
     */
    public void insertChat(LiveChatBean bean) {
        if (mLiveChatAdapter != null) {
            mLiveChatAdapter.insertItem(bean);
        }
    }

    /**
     * 添加聊天消息到聊天栏
     */
    public void insertChatList(List<LiveChatBean> list) {
        if (mLiveChatAdapter != null) {
            mLiveChatAdapter.insertList(list);
        }
    }

    /**
     * 播放飘心动画
     */
    public void playLightAnim() {
        if (mLightAnimPresenter != null) {
            mLightAnimPresenter.play();
        }
    }

    /**
     * 点亮
     */
    private void light() {
        ((LiveAudienceActivity) mContext).light();
    }

    public void setOffsetY(int offsetY) {
        LiveLightView.sOffsetY = offsetY;
        mOffsetY = offsetY;
    }

    /**
     * 键盘高度变化
     */
    public void onKeyBoardChanged(int keyBoardHeight) {
        if (mRoot != null) {
            if (keyBoardHeight == 0 || keyBoardHeight < 200) {
                mRoot.setTranslationY(0);
                return;
            }
            if (mOffsetY == 0) {
                mRoot.setTranslationY(-keyBoardHeight);
                return;
            }
            if (mOffsetY > 0 && mOffsetY < keyBoardHeight) {
                mRoot.setTranslationY(mOffsetY - keyBoardHeight);
            }
        }
    }

    /**
     * 聊天栏滚到最底部
     */
    public void chatScrollToBottom() {
        if (mLiveChatAdapter != null) {
            mLiveChatAdapter.scrollToBottom();
        }
    }

    /**
     * 用户进入房间 金光一闪,坐骑动画
     */
    public void onEnterRoom(LiveEnterRoomBean bean) {
        if (bean == null) {
            return;
        }
        if (mLiveEnterRoomAnimPresenter != null) {
            mLiveEnterRoomAnimPresenter.enterRoom(bean);
        }
    }

    /**
     * 显示弹幕
     */
    public void showDanmu(LiveDanMuBean bean) {
        // 弹幕消息里携带的 votes 为累计云票(votestotal)
        updateTodayVotesFromCumulative(bean.getVotes());
        if (mLiveDanmuPresenter == null) {
            mLiveDanmuPresenter = new LiveDanmuPresenter(mContext, mParentView);
        }
        mLiveDanmuPresenter.showDanmu(bean);
    }

    /**
     * 显示主播的个人资料弹窗
     */
    private void showAnchorUserDialog() {
        if (TextUtils.isEmpty(mLiveUid)) {
            return;
        }
        showUserDialog(mLiveUid);
    }

    /**
     * 显示个人资料弹窗
     */
    public void showUserDialog(String toUid) {
        if (!TextUtils.isEmpty(mLiveUid) && !TextUtils.isEmpty(toUid)) {
            LiveUserDialogFragment fragment = new LiveUserDialogFragment();
            Bundle bundle = new Bundle();
            bundle.putString(Constants.LIVE_UID, mLiveUid);
            bundle.putString(Constants.STREAM, mStream);
            bundle.putString(Constants.TO_UID, toUid);
            fragment.setArguments(bundle);
            fragment.show(((LiveActivity) mContext).getSupportFragmentManager(), "LiveUserDialogFragment");
        }
    }

    /**
     * 直播间贡献榜窗口
     */
    private void openContributeWindow() {
        ((LiveActivity) mContext).openContributeWindow();
    }


    /**
     * 显示礼物动画
     */
    public void showGiftMessage(LiveReceiveGiftBean bean) {
        // 送礼消息里的 votes 映射的是 votestotal（累计云票）
        updateTodayVotesFromCumulative(bean.getVotes());
        if (mLiveGiftAnimPresenter == null) {
            mLiveGiftAnimPresenter = new LiveGiftAnimPresenter(
                    mContext,
                    mContentView,
                    mGifImageView,
                    mSVGAImageView,
                    mLiveGiftPrizePoolContainer
            );
        }
        mLiveGiftAnimPresenter.showGiftAnim(bean);
    }

    /**
     * 增加主播映票数
     *
     * @param deltaVal 增加的映票数量
     */
    public void updateVotes(String deltaVal) {
        try {
            double addVotes = Double.parseDouble(deltaVal);
            if (addVotes > 0) {
                mTodayVotesValue += addVotes;
            }
            // 同步维护累计基线，避免后续累计值差计算出现“重复加”
            if (mLastCumulativeVotes >= 0) {
                mLastCumulativeVotes += addVotes;
            }
            renderTodayVotes();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public ViewGroup getInnerContainer() {
        return (ViewGroup) findViewById(R.id.inner_container);
    }


    /**
     * 主播显示直播时间
     */
    public void startAnchorLiveTime() {
        if (mTaskScheduler != null) {
            mTaskScheduler.startTask(TASK_ANCHOR_LIVE_TIME, 0, 1000, new Runnable() {
                @Override
                public void run() {
                    if (mLiveTimeTextView != null) {
                        if (mStringBuilder == null) {
                            mStringBuilder = new StringBuilder();
                        }
                        mLiveTimeTextView.setText(StringUtil.getDurationText2(mAnchorLiveTime, mStringBuilder));
                    }
                    mAnchorLiveTime += 1;
                }
            });
        }
    }

    /**
     * 主播开始飘心
     */
    public void startAnchorLight() {
        if (mTaskScheduler != null) {
            mTaskScheduler.startTask(TASK_ANCHOR_LIGHT, 0, 500, new Runnable() {
                @Override
                public void run() {
                    playLightAnim();
                }
            });
        }
    }

    /**
     * 主播checkLive
     */
    public void startAnchorCheckLive() {
        if (mTaskScheduler != null) {
            mTaskScheduler.startTask(TASK_ANCHOR_CHECK_LIVE, 30000, 30000, new Runnable() {
                @Override
                public void run() {
                    if (mContext instanceof LiveAnchorActivity) {
                        ((LiveAnchorActivity) mContext).checkLive();
                    }
                }
            });
        }
    }

    /**
     * 主播切后台，50秒后关闭直播
     */
    public void anchorPause() {
        if (mTaskScheduler != null) {
            mTaskScheduler.startTask(TASK_ANCHOR_PAUSE, 50000, 0, new Runnable() {
                @Override
                public void run() {
                    anchorEndLive();
                }
            });
        }
    }

    /**
     * 主播切后台后又回到前台
     */
    public void anchorResume() {
        if (mTaskScheduler != null) {
            mTaskScheduler.cancelTask(TASK_ANCHOR_PAUSE);
        }
    }

    /**
     * 主播结束直播
     */
    private void anchorEndLive() {
        if (mContext != null && mContext instanceof LiveAnchorActivity) {
            ((LiveAnchorActivity) mContext).endLive();
        }
    }

    /**
     * 奖池中奖、幸运礼物中小奖
     */
    public void onLuckGiftWin(LiveGiftPrizePoolWinBean bean) {
        // 是本人中奖显示动画
        if (bean != null && bean.getUid().equals(CommonAppConfig.getInstance().getUid())) {
            if (mLiveGiftAnimPresenter == null) {
                mLiveGiftAnimPresenter = new LiveGiftAnimPresenter(
                        mContext,
                        mContentView,
                        mGifImageView,
                        mSVGAImageView,
                        mLiveGiftPrizePoolContainer
                );
            }
            mLiveGiftAnimPresenter.showLuckGiftWinAnim(bean);
        }
    }

    /**
     * 奖池中奖、幸运礼物中大奖
     */
    public void onPrizePoolWin(LiveLuckGiftWinBean bean) {
        if (mLiveGiftAnimPresenter == null) {
            mLiveGiftAnimPresenter = new LiveGiftAnimPresenter(
                    mContext,
                    mContentView,
                    mGifImageView,
                    mSVGAImageView,
                    mLiveGiftPrizePoolContainer
            );
        }
        mLiveGiftAnimPresenter.showPrizePoolWinAnim(bean);
        if (bean.getUid().equals(CommonAppConfig.getInstance().getUid())){
            EventBus.getDefault().post(new ReceiveCoinEvent(bean.getLuckcoin()));
        }
    }

    /**
     * 奖池升级
     */
    public void onPrizePoolUp(String level) {
        /*if (mLiveGiftAnimPresenter == null) {
            mLiveGiftAnimPresenter = new LiveGiftAnimPresenter(mContext, mContentView, mGifImageView, mSVGAImageView, mLiveGiftPrizePoolContainer);
        }
        mLiveGiftAnimPresenter.showPrizePoolUp(level);*/
    }

    /**
     * 全站礼物
     */
    public void onGlobalGift(GlobalGiftBean bean) {
        if (mLiveGiftAnimPresenter == null) {
            mLiveGiftAnimPresenter = new LiveGiftAnimPresenter(
                    mContext,
                    mContentView,
                    mGifImageView,
                    mSVGAImageView,
                    mLiveGiftPrizePoolContainer
            );
        }
        mLiveGiftAnimPresenter.showGlobalGift(bean);
    }

    /**
     * 全站-动物中奖
     */
    public void showWinAnimalGift(LiveAnimalWinBean bean) {
        if (mLiveGiftAnimPresenter == null) {
            mLiveGiftAnimPresenter = new LiveGiftAnimPresenter(
                    mContext,
                    mContentView,
                    mGifImageView,
                    mSVGAImageView,
                    mLiveGiftPrizePoolContainer
            );
        }
        mLiveGiftAnimPresenter.showWinAnimalGift(bean);
    }

    /**
     * 设置当前显示的直播间商品
     */
    public void setShowGoodsBean(GoodsBean bean) {
        /*if (CommonAppConfig.getInstance().isTeenagerType()) {
            return;
        }*/
        mShowGoodsBean = bean;
        if (bean == null) {
            if (mGoodsThumb != null) {
                mGoodsThumb.setImageDrawable(null);
            }
            if (mGoodsName != null) {
                mGoodsName.setText(null);
            }
            if (mGoodsPrice != null) {
                mGoodsPrice.setText(null);
            }
            if (mGroupGoods != null && mGroupGoods.getVisibility() != View.GONE) {
                mGroupGoods.setVisibility(View.GONE);
            }
        } else {
            if (mGroupGoods != null && mGroupGoods.getVisibility() != View.VISIBLE) {
                mGroupGoods.setVisibility(View.VISIBLE);
            }
            if (mGoodsThumb != null) {
                ImgLoader.display(mContext, bean.getThumb(), mGoodsThumb);
            }
            if (mGoodsName != null) {
                mGoodsName.setText(bean.getName());
            }
            if (mGoodsPrice != null) {
                mGoodsPrice.setText(bean.getPriceNow());
            }
        }
    }

    /**
     * 直播间购物飘屏
     */
    public void onLiveGoodsFloat(String userName) {
        /*if (CommonAppConfig.getInstance().isTeenagerType()) {
            return;
        }*/
        if (mLiveGiftAnimPresenter == null) {
            mLiveGiftAnimPresenter = new LiveGiftAnimPresenter(
                    mContext,
                    mContentView,
                    mGifImageView,
                    mSVGAImageView,
                    mLiveGiftPrizePoolContainer
            );
        }
        mLiveGiftAnimPresenter.onLiveGoodsFloat(userName);
    }

    private void startAnimalCountdown(long tatalTime) {
        if (animalTimer != null) {
            animalTimer.cancel();
        }
        animalTimer = new CountDownTimer(tatalTime * 1000, INTERVAL) {
            @Override
            public void onTick(long millisUntilFinished) {
                int seconds = (int) (millisUntilFinished / 1000);
                if (animalGameTime != null) {
                    animalGameTime.setText(String.format("00:%02d", seconds));
                }
            }

            @Override
            public void onFinish() {}
        }.start();
    }

    private void startHarryCountdown(long tatalTime) {
        if (harryTimer != null) {
            harryTimer.cancel();
        }
        harryTimer = new CountDownTimer(tatalTime * 1000, INTERVAL) {
            @Override
            public void onTick(long millisUntilFinished) {
                int seconds = (int) (millisUntilFinished / 1000);
                harryGameTime.setText(String.format("00:%02d", seconds));
            }

            @Override
            public void onFinish() {
                harryGameTime.setText("00:00"); // 倒计时结束，显示 00:00
            }
        }.start();
    }

    private void startFootBallCountdown(long tatalTime) {
        if (footBallTimer != null) {
            footBallTimer.cancel();
        }
        footBallTimer = new CountDownTimer(tatalTime * 1000, INTERVAL) {
            @Override
            public void onTick(long millisUntilFinished) {
                int seconds = (int) (millisUntilFinished / 1000);
                footBallGameTime.setText(String.format("00:%02d", seconds));
            }

            @Override
            public void onFinish() {
                footBallGameTime.setText("00:00"); // 倒计时结束，显示 00:00
            }
        }.start();
    }

    public void release() {
        LiveHttpUtil.cancel(LiveHttpConsts.GET_USER_LIST);
        LiveHttpUtil.cancel(LiveHttpConsts.TIME_CHARGE);
        CommonHttpUtil.cancel(CommonHttpConsts.SET_ATTENTION);
        if (mTaskScheduler != null) {
            mTaskScheduler.cancelAllTasks();
            mTaskScheduler = null;
        }
        if (mLightAnimPresenter != null) {
            mLightAnimPresenter.release();
        }
        if (mLiveEnterRoomAnimPresenter != null) {
            mLiveEnterRoomAnimPresenter.release();
        }
        if (mLiveGiftAnimPresenter != null) {
            mLiveGiftAnimPresenter.release();
        }
        mRefreshUserListCallback = null;
        mTimeChargeCallback = null;
        if (svgaFood != null) {
            svgaFood.clear();
            svgaFood.stopAnimation();
            svgaFood.clearAnimation();
        }
        if (shenlongSvge != null) {
            shenlongSvge.clear();
            shenlongSvge.stopAnimation();
            shenlongSvge.clearAnimation();
        }
        if (svgaFood != null) {
            svgaFood.clear();
            svgaFood.stopAnimation();
            svgaFood.clearAnimation();
        }
        if (mBtnViewHolder != null) {
            mBtnViewHolder.release();
            mBtnViewHolder = null;
        }
        cancelCommanderEntryAnimators();
    }

    public void clearData() {
        LiveHttpUtil.cancel(LiveHttpConsts.GET_USER_LIST);
        LiveHttpUtil.cancel(LiveHttpConsts.TIME_CHARGE);
        CommonHttpUtil.cancel(CommonHttpConsts.SET_ATTENTION);
        if (mTaskScheduler != null) {
            mTaskScheduler.cancelAllTasks();
        }
        if (mAvatar != null) {
            mAvatar.setImageDrawable(null);
        }
        if (mLevelAnchor != null) {
            mLevelAnchor.setImageDrawable(null);
        }
        if (mName != null) {
            mName.setText("");
        }
        if (mID != null) {
            mID.setText("");
        }
        if (mVotes != null) {
            mVotes.setText("");
        }
        if (mGuardNum != null) {
            mGuardNum.setText("");
        }
        if (mLiveUserAdapter != null) {
            mLiveUserAdapter.clear();
        }
        if (mLiveChatAdapter != null) {
            mLiveChatAdapter.clear();
        }
        if (mLiveEnterRoomAnimPresenter != null) {
            mLiveEnterRoomAnimPresenter.cancelAnim();
            mLiveEnterRoomAnimPresenter.resetAnimView();
        }
        if (mLiveDanmuPresenter != null) {
            mLiveDanmuPresenter.release();
            mLiveDanmuPresenter.reset();
        }
        if (mLiveGiftAnimPresenter != null) {
            mLiveGiftAnimPresenter.cancelAllAnim();
        }
        setShowGoodsBean(null);
    }

    public ImageView getIvTvHuodong() {
        return ivTvHuodong;
    }

    /**
     * 普通直播间：语音上麦用户入席（position 0~7）
     */
    public void onVoiceMicUp(String uid, String avatar, int position) {
        if (mMicSeatList == null || position < 0 || position >= mMicSeatList.size()) {
            return;
        }
        com.yunbao.live.bean.LiveVoiceLinkMicBean bean = mMicSeatList.get(position);
        if (bean != null) {
            bean.setUid(uid);
            bean.setAvatar(avatar);
            bean.setStatus(Constants.VOICE_CTRL_OPEN);
        }
        if (mMicAvatarAdapter != null) {
            mMicAvatarAdapter.notifyItemChanged(position);
        }
        updateMicBarVisible();
    }

    /**
     * 普通直播间：语音下麦
     */
    public void onVoiceMicDown(String uid) {
        if (mMicSeatList == null || TextUtils.isEmpty(uid)) {
            return;
        }
        for (int i = 0; i < mMicSeatList.size(); i++) {
            com.yunbao.live.bean.LiveVoiceLinkMicBean bean = mMicSeatList.get(i);
            if (bean != null && uid.equals(bean.getUid())) {
                bean.setUid(null);
                bean.setAvatar(null);
                bean.setStatus(Constants.VOICE_CTRL_EMPTY);
                if (mMicAvatarAdapter != null) {
                    mMicAvatarAdapter.notifyItemChanged(i);
                }
                break;
            }
        }
        updateMicBarVisible();
    }

    private void updateMicBarVisible() {
        if (mMicAvatarRv == null || mMicSeatList == null) {
            return;
        }
        boolean has = false;
        for (com.yunbao.live.bean.LiveVoiceLinkMicBean b : mMicSeatList) {
            if (b != null && !b.isEmpty()) {
                has = true;
                break;
            }
        }
        mMicAvatarRv.setVisibility(has ? View.VISIBLE : View.GONE);
    }

    /**
     * ZEGO 音量回调：驱动“说话音波”动效
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onLiveSoundLevelEvent(LiveSoundLevelEvent e) {
        if (e == null || mMicAvatarAdapter == null) {
            return;
        }
        Map<String, Float> map = e.getRemoteLevels();
        if (map == null || map.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Float> it : map.entrySet()) {
            String streamId = it.getKey();
            Float level = it.getValue();
            if (!TextUtils.isEmpty(streamId) && level != null) {
                String uid = streamId;
                // 兼容音频连麦 streamID：mic_{uid}
                if (uid.startsWith("mic_") && uid.length() > 4) {
                    uid = uid.substring(4);
                }
                mMicAvatarAdapter.updateSpeakLevel(uid, level);
            }
        }
    }

    /**
     * 普通直播间 linkMic：在 SocketClient 中统一抛事件，这里统一入席/离席
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onLiveMicSeatEvent(LiveMicSeatEvent e) {
        if (e == null || !e.isValid() || mMicSeatList == null) {
            return;
        }
        String uid = e.getUid();
        if (e.getAction() == LiveMicSeatEvent.ACTION_LEAVE) {
            onVoiceMicDown(uid);
            return;
        }
        // join：优先更新已有席位；没有就找空位
        int emptyIndex = -1;
        for (int i = 0; i < mMicSeatList.size(); i++) {
            com.yunbao.live.bean.LiveVoiceLinkMicBean b = mMicSeatList.get(i);
            if (b == null) continue;
            if (uid.equals(b.getUid())) {
                if (!TextUtils.isEmpty(e.getAvatar())) {
                    b.setAvatar(e.getAvatar());
                }
                b.setStatus(Constants.VOICE_CTRL_OPEN);
                if (mMicAvatarAdapter != null) {
                    mMicAvatarAdapter.notifyItemChanged(i);
                }
                updateMicBarVisible();
                return;
            }
            if (emptyIndex == -1 && b.isEmpty()) {
                emptyIndex = i;
            }
        }
        if (emptyIndex != -1) {
            onVoiceMicUp(uid, e.getAvatar(), emptyIndex);
        } else {
            // 已满：不再追加
            updateMicBarVisible();
        }
    }

    @Override
    public void onDestroy() {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
            mHandler = null;
        }
        cancelCommanderEntryAnimators();
        super.onDestroy();
    }

}
