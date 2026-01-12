package com.yunbao.live.activity;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.google.gson.Gson;
import com.yunbao.beauty.interfaces.IBeautyViewHolder;
import com.yunbao.beauty.views.BeautyViewHolder;
import com.yunbao.beauty.views.SimpleBeautyViewHolder;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.GoodsBean;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.dialog.NotCancelableDialog;
import com.yunbao.common.event.LoginInvalidEvent;
import com.yunbao.common.http.CommonHttpConsts;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.DateFormatUtil;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.game.bean.GameParam;
import com.yunbao.game.dialog.GameDialogFragment;
import com.yunbao.game.event.GameWindowChangedEvent;
import com.yunbao.game.util.GamePresenter;
import com.yunbao.im.event.ImUnReadCountEvent;
import com.yunbao.im.bean.ImMessageBean;
import com.yunbao.im.activity.ChatRoomActivity;
import com.yunbao.im.utils.ImMessageUtil;
import com.yunbao.im.utils.ImUnReadCount;
import com.yunbao.live.R;
import com.yunbao.live.bean.BeautyBean;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.live.bean.LiveConfigBean;
import com.yunbao.live.bean.LiveGuardInfo;
import com.yunbao.live.bean.LiveReceiveGiftBean;
import com.yunbao.live.bean.LiveVoiceMixUserBean;
import com.yunbao.live.dialog.LiveFunctionDialogFragment;
import com.yunbao.live.dialog.LiveLinkMicListDialogFragment;
import com.yunbao.live.dialog.LiveShopDialogFragment;
import com.yunbao.live.dialog.LiveVoiceControlFragment;
import com.yunbao.live.dialog.OneExchangeGiftConfirmFragment;
import com.yunbao.live.dialog.SuperAdminTipDialogFragment;
import com.yunbao.live.event.LiveVoiceMicStatusEvent;
import com.yunbao.live.http.LiveHttpConsts;
import com.yunbao.live.http.LiveHttpUtil;
import com.yunbao.live.interfaces.LiveFunctionClickListener;
import com.yunbao.live.interfaces.LivePushListener;
import com.yunbao.live.music.LiveMusicDialogFragment;
import com.yunbao.live.presenter.LiveLinkMicAnchorPresenter;
import com.yunbao.live.presenter.LiveLinkMicPkPresenter;
import com.yunbao.live.presenter.LiveLinkMicPresenter;
import com.yunbao.live.socket.SocketChatUtil;
import com.yunbao.live.socket.SocketClient;
import com.yunbao.live.socket.SocketLinkMicAnchorUtil;
import com.yunbao.live.socket.SocketVoiceRoomUtil;
import com.yunbao.live.views.AbsLiveChatRoomPushViewHolder;
import com.yunbao.live.views.AbsLivePushViewHolder;
import com.yunbao.live.views.LiveAnchorViewHolder;
import com.yunbao.live.views.LiveChatRoomLinkMicZegoViewHolder;
import com.yunbao.live.views.LiveChatRoomPushZegoViewHolder;
import com.yunbao.live.views.LiveEndViewHolder;
import com.yunbao.live.views.LiveGoodsAddViewHolder;
import com.yunbao.live.views.LiveMusicViewHolder;
import com.yunbao.live.views.LivePlatGoodsAddViewHolder;
import com.yunbao.live.views.LivePushZegoViewHolder;
import com.yunbao.live.views.LiveReadyChatRoomViewHolder;
import com.yunbao.live.views.LiveReadyViewHolder;
import com.yunbao.live.views.LiveRoomViewHolder;
import com.yunbao.live.views.LiveVoiceAnchorViewHolder;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.math.BigDecimal;

import im.zego.effectsexample.effectsonly.adapter.ResourceAdapter;
import im.zego.effectsexample.effectsonly.bean.Resource;
import im.zego.effectsexample.effectsonly.util.ZegoUtil;
import im.zego.effectsexample.effectsonly.widgets.CustomMinSeekBar2;
import io.agora.framework.PreprocessorFaceUnity;
import io.agora.profile.CSVUtils;
import io.agora.profile.Constant;

/**
 * Created by cxf on 2018/10/7.
 * 主播直播间
 */
public class LiveAnchorActivity extends LiveActivity implements LiveFunctionClickListener {

    private static final String TAG = "LiveAnchorActivity";
    private static final String EXTRA_PRESET_PWD_ROOM = "extra_preset_pwd_room";
    private LiveGoodsAddViewHolder mLiveGoodsAddViewHolder;
    private LivePlatGoodsAddViewHolder mLivePlatGoodsAddViewHolder;
    private int shenlongSwitch;
    private int shenlongCurrent;
    private int shenlongTotal;
    private String shenlongType;
    private LinearLayout mLlMeiYan;
    private FrameLayout mFlBeautyPanel;
    private boolean mTradeOrderTipShowing;

    public static void forward(Context context, int liveSdk, LiveConfigBean bean, int haveStore, boolean isVoiceChatRoom, String forbidLiveTip, boolean isScreenRecord) {
        Intent intent = new Intent(context, LiveAnchorActivity.class);
        intent.putExtra(Constants.LIVE_SDK, liveSdk);
        if (bean != null) {
            intent.putExtra(Constants.LIVE_CONFIG, bean);
        }
        intent.putExtra(Constants.HAVE_STORE, haveStore);
        intent.putExtra(Constants.TIP, forbidLiveTip);
        intent.putExtra(Constants.IS_CHAT_ROOM, isVoiceChatRoom);
        intent.putExtra(Constants.SCREEN_RECORD, isScreenRecord);
        context.startActivity(intent);
    }

    /**
     * 从入口直接打开“密码房”设置：进入开播页后自动弹出密码输入
     */
    public static void forwardWithPresetPwdRoom(Context context, int liveSdk, LiveConfigBean bean, int haveStore, boolean isVoiceChatRoom, String forbidLiveTip, boolean isScreenRecord) {
        Intent intent = new Intent(context, LiveAnchorActivity.class);
        intent.putExtra(Constants.LIVE_SDK, liveSdk);
        if (bean != null) {
            intent.putExtra(Constants.LIVE_CONFIG, bean);
        }
        intent.putExtra(Constants.HAVE_STORE, haveStore);
        intent.putExtra(Constants.TIP, forbidLiveTip);
        intent.putExtra(Constants.IS_CHAT_ROOM, isVoiceChatRoom);
        intent.putExtra(Constants.SCREEN_RECORD, isScreenRecord);
        intent.putExtra(EXTRA_PRESET_PWD_ROOM, true);
        context.startActivity(intent);
    }

    private CustomMinSeekBar2 mSmooth;
    private CustomMinSeekBar2 mWhitenSkin;
    private CustomMinSeekBar2 mRosy;
    private CustomMinSeekBar2 mSharpen;
    private CustomMinSeekBar2 mWrinklesRemoving;
    private CustomMinSeekBar2 mDarkCirclesRemoving;
    private CustomMinSeekBar2 mFaceLifting;
    private CustomMinSeekBar2 mBigEye;
    private CustomMinSeekBar2 mBrightEye;
    private CustomMinSeekBar2 mLongChin;
    private CustomMinSeekBar2 mSmallMouth;
    private CustomMinSeekBar2 mWhiteTeeth;
    private CustomMinSeekBar2 mNoseNarrowing;
    private CustomMinSeekBar2 mNoseLengthening;
    private CustomMinSeekBar2 mFaceShortening;
    private CustomMinSeekBar2 mMandibleSlimming;
    private CustomMinSeekBar2 mCheekboneSlimming;
    private CustomMinSeekBar2 mForeheadShortening;
    private List<CustomMinSeekBar2> listSeekbars=new ArrayList<>();
    private RecyclerView mRvFilter;
    private TextView mTvPendant;
    private ResourceAdapter mAdapter;
    private Switch mStartCamera;
    private CustomMinSeekBar2 mCMSFilterEffectStrength;
    private ResourceAdapter mMeiyanAdapter;
    private Resource mResource = new Resource(0,"","",0);

    private ViewGroup mRoot;
    private ViewGroup mContainerWrap;
    private AbsLivePushViewHolder mLivePushViewHolder;
    private LiveReadyViewHolder mLiveReadyViewHolder;
    private IBeautyViewHolder mLiveBeautyViewHolder;
    private LiveAnchorViewHolder mLiveAnchorViewHolder;
    private LiveVoiceAnchorViewHolder mLiveVoiceAnchorViewHolder;
    private LiveMusicViewHolder mLiveMusicViewHolder;
    private boolean mStartPreview;//是否开始预览
    private boolean mStartLive;//是否开始了直播
    private boolean mBgmPlaying;//是否在播放背景音乐
    private LiveConfigBean mLiveConfigBean;
    private HttpCallback mCheckLiveCallback;
    private File mLogFile;
    private int mReqCount;
    private boolean mPaused;
    private boolean mNeedCloseLive = true;
    private boolean mSuperCloseLive;//是否是超管关闭直播
    private boolean mLoginInvalid;//登录是否失效
    private boolean mEnd;
    private LiveLinkMicListDialogFragment mLiveLinkMicListDialogFragment;
    private AbsLiveChatRoomPushViewHolder mLiveChatRoomPushViewHolder;
    private boolean mIsScreenRecord;
    private boolean mPresetPwdRoom;
    // 直播间转盘开关（turntable_switch，下发自后端）
    private boolean mLuckPanSwitch;
    //智勇三张游戏开关
    private int mGameZyszSwitch;
    //幸运转盘游戏开关
    private int mGameZpSwitch;
    private HashMap<Resource,Integer> mEffectStrengthMap = new HashMap<>();

    // 相芯美颜
    private static final int ENCODE_FRAME_WIDTH = 640;
    private static final int ENCODE_FRAME_HEIGHT = 360;
    private static final int ENCODE_FRAME_BITRATE = 1000;
    private static final int ENCODE_FRAME_FPS = 24;
    private static final int CAPTURE_WIDTH = 1280;
    private static final int CAPTURE_HEIGHT = 720;
    private static final int CAPTURE_FRAME_RATE = 30;
    private PreprocessorFaceUnity preprocessor;
    private CSVUtils mCSVUtils;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_live_anchor;
    }

    @Override
    protected void main() {
        super.main();
        mLlMeiYan = findViewById(R.id.ll_meiyan);
        mFlBeautyPanel = findViewById(R.id.fl_beauty_panel);
        initBeauty();
        Intent intent = getIntent();
        mLiveSDK = intent.getIntExtra(Constants.LIVE_SDK, Constants.LIVE_SDK_TX);
        mPresetPwdRoom = intent.getBooleanExtra(EXTRA_PRESET_PWD_ROOM, false);
        mLiveConfigBean = intent.getParcelableExtra(Constants.LIVE_CONFIG);
        int haveStore = intent.getIntExtra(Constants.HAVE_STORE, 0);
        String forbidLiveTip = intent.getStringExtra(Constants.TIP);
        mIsChatRoom = intent.getBooleanExtra(Constants.IS_CHAT_ROOM, false);
        mIsScreenRecord = intent.getBooleanExtra(Constants.SCREEN_RECORD, false);
        mRoot = findViewById(R.id.root);
        mSocketUserType = Constants.SOCKET_USER_TYPE_ANCHOR;
        UserBean u = CommonAppConfig.getInstance().getUserBean();
        mLiveUid = u.getId();
        mLiveBean = new LiveBean();
        mLiveBean.setUid(mLiveUid);
        mLiveBean.setUserNiceName(u.getUserNiceName());
        mLiveBean.setAvatar(u.getAvatar());
        mLiveBean.setAvatarThumb(u.getAvatarThumb());
        mLiveBean.setLevelAnchor(u.getLevelAnchor());
        mLiveBean.setGoodNum(u.getGoodName());
        mLiveBean.setCity(u.getCity());

        if (isChatRoom()) {
            // 已移除腾讯相关：聊天室统一走 ZEGO
            LiveChatRoomPushZegoViewHolder liveChatRoomPushAgoraVh = new LiveChatRoomPushZegoViewHolder(mContext, findViewById(R.id.preview_container));
            LiveChatRoomLinkMicZegoViewHolder liveChatRoomLinkMicAgoraVh = new LiveChatRoomLinkMicZegoViewHolder(mContext, liveChatRoomPushAgoraVh.getContainer());
            liveChatRoomLinkMicAgoraVh.setLivePushListener(new LivePushListener() {
                @Override
                public void onPreviewStart() {
                    //开始预览回调
                    mStartPreview = true;
                }

                @Override
                public void onPushStart() {
                    //开始推流回调
                    LiveHttpUtil.changeLive(mStream);
                }

                @Override
                public void onPushFailed() {
                    //推流失败回调
                    ToastUtil.show(R.string.live_push_failed);
                }
            });
            liveChatRoomPushAgoraVh.setLiveChatRoomLinkMicAgoraVh(liveChatRoomLinkMicAgoraVh);
            liveChatRoomLinkMicAgoraVh.addToParent();
            liveChatRoomLinkMicAgoraVh.subscribeActivityLifeCycle();
            liveChatRoomLinkMicAgoraVh.setAnchor(true);
            liveChatRoomLinkMicAgoraVh.setLiveBean(mLiveBean);
            mLiveChatRoomPushViewHolder = liveChatRoomPushAgoraVh;
            mLiveChatRoomLinkMicViewHolder = liveChatRoomLinkMicAgoraVh;
            mLivePushViewHolder = liveChatRoomPushAgoraVh;
        } else {
            // 已移除腾讯相关：普通直播统一走 ZEGO
            initFUModule();
            mLivePushViewHolder = new LivePushZegoViewHolder(mContext, findViewById(R.id.preview_container), mIsScreenRecord);
        }

        mLivePushViewHolder.setLivePushListener(new LivePushListener() {
            @Override
            public void onPreviewStart() {
                //开始预览回调
                mStartPreview = true;
            }

            @Override
            public void onPushStart() {
                //开始推流回调
                LiveHttpUtil.changeLive(mStream);
            }

            @Override
            public void onPushFailed() {
                //推流失败回调
                ToastUtil.show(R.string.live_push_failed);
            }
        });
        mLivePushViewHolder.addToParent();
        mLivePushViewHolder.subscribeActivityLifeCycle();
        // 同步一次 UI 上的基础美颜值到 ZEGO 内置美颜
        applyZegoBuiltinBeautyFromUi();
        mContainerWrap = (ViewGroup) findViewById(R.id.container_wrap);
        mContainer = (ViewGroup) findViewById(R.id.container);
        //添加开播前设置控件
        if (!isChatRoom()) {
            mLiveReadyViewHolder = new LiveReadyViewHolder(mContext, mContainer, mLiveSDK, haveStore, forbidLiveTip, mIsScreenRecord);
            mLiveReadyViewHolder.addToParent();
            mLiveReadyViewHolder.subscribeActivityLifeCycle();
            if (mPresetPwdRoom) {
                mLiveReadyViewHolder.presetPwdRoomFromEntry();
            }
            mLiveLinkMicPresenter = new LiveLinkMicPresenter(mContext, mLivePushViewHolder, true, mLiveSDK, mContainer);
            mLiveLinkMicPresenter.setLiveUid(mLiveUid);
            mLiveLinkMicAnchorPresenter = new LiveLinkMicAnchorPresenter(mContext, mLivePushViewHolder, true, mLiveSDK, mRoot);
            mLiveLinkMicPkPresenter = new LiveLinkMicPkPresenter(mContext, mLivePushViewHolder, true, mContainer);
        } else {
            mLiveReadyViewHolder = new LiveReadyChatRoomViewHolder(mContext, mContainer, mLiveSDK, haveStore, forbidLiveTip);
            mLiveReadyViewHolder.addToParent();
            mLiveReadyViewHolder.subscribeActivityLifeCycle();
            if (mPresetPwdRoom) {
                mLiveReadyViewHolder.presetPwdRoomFromEntry();
            }
        }
    }

    private CustomMinSeekBar2.OnSeekBarChangeListener listener = new CustomMinSeekBar2.OnSeekBarChangeListener(){

        @Override
        public void onStopTrackingTouch(View view, int progress) {

        }

        @Override
        public void onProgressChanged(View view, int progress, boolean fromUser) {
            int id = view.getId();
            // 即构 AI 高级美颜：任何滑杆变化都同步（含祛皱/黑眼圈/亮眼/五官等）
            if (id == R.id.smooth || id == R.id.whiten_skin || id == R.id.rosy || id == R.id.sharpen
                    || id == R.id.big_eye || id == R.id.face_lifting
                    || id == R.id.wrinkles_removing || id == R.id.darkCircles_removing
                    || id == R.id.bright_eye || id == R.id.long_chin || id == R.id.small_mouth
                    || id == R.id.white_teeth || id == R.id.nose_narrowing || id == R.id.nose_lengthening
                    || id == R.id.face_shortening || id == R.id.mandible_slimming
                    || id == R.id.cheekbone_slimming || id == R.id.forehead_shortening) {
                applyZegoBuiltinBeautyFromUi();
            }
        }

        @Override
        public void onCheckedChanged(View view, boolean isChecked) {
            int id = view.getId();
            if (id == R.id.smooth || id == R.id.whiten_skin || id == R.id.rosy || id == R.id.sharpen
                    || id == R.id.big_eye || id == R.id.face_lifting
                    || id == R.id.wrinkles_removing || id == R.id.darkCircles_removing
                    || id == R.id.bright_eye || id == R.id.long_chin || id == R.id.small_mouth
                    || id == R.id.white_teeth || id == R.id.nose_narrowing || id == R.id.nose_lengthening
                    || id == R.id.face_shortening || id == R.id.mandible_slimming
                    || id == R.id.cheekbone_slimming || id == R.id.forehead_shortening) {
                applyZegoBuiltinBeautyFromUi();
            }
        }

    };
    private Gson mGson;

    private void setBeautyValue(String name,boolean check,int value) {

    }

    private void initBeauty() {
        View btnHide = findViewById(R.id.btn_hide);
        if (btnHide != null) {
            btnHide.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    beauty();
                }
            });
        }

        View btnBeauty = findViewById(R.id.btn_beauty);
        if (btnBeauty != null) {
            btnBeauty.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    View gb = findViewById(R.id.group_beauty);
                    if (gb != null) gb.setVisibility(View.VISIBLE);
                    View lv = findViewById(R.id.ll_lvjing);
                    if (lv != null) lv.setVisibility(View.GONE);
                }
            });
        }
        mGson=new Gson();
        String beautyBeanString = SpUtil.getInstance().getStringValue("beautyBean");
        List<BeautyBean.BeautyInnerBean> beautyList=new ArrayList<>();
        if (TextUtils.isEmpty(beautyBeanString)){
            BeautyBean beautyBean=new BeautyBean();
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.smooth,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.whiten_skin,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.rosy,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.sharpen,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.wrinkles_removing,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.darkCircles_removing,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.face_lifting,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.big_eye,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.bright_eye,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.long_chin,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.small_mouth,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.white_teeth,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.nose_narrowing,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.nose_lengthening,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.face_shortening,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.mandible_slimming,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.cheekbone_slimming,false,50));
            beautyList.add(new BeautyBean.BeautyInnerBean(R.id.forehead_shortening,false,50));
            beautyBean.setBeans(beautyList);
            SpUtil.getInstance().setStringValue("beautyBean", mGson.toJson(beautyBean));
        }

        View btnFilter = findViewById(R.id.btn_filter);
        if (btnFilter != null) {
            btnFilter.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    View gb = findViewById(R.id.group_beauty);
                    if (gb != null) gb.setVisibility(View.GONE);
                    View lv = findViewById(R.id.ll_lvjing);
                    if (lv != null) lv.setVisibility(View.VISIBLE);
                }
            });
        }

        // 这里统一使用 live 模块的 R.id（避免 module R 不一致导致 findViewById 返回 null -> NPE）
        mSmooth = findViewById(R.id.smooth);
        mWhitenSkin = findViewById(R.id.whiten_skin);
        mRosy = findViewById(R.id.rosy);
        mSharpen = findViewById(R.id.sharpen);
        mWrinklesRemoving = findViewById(R.id.wrinkles_removing);
        mDarkCirclesRemoving = findViewById(R.id.darkCircles_removing);
        mFaceLifting = findViewById(R.id.face_lifting);
        mBigEye = findViewById(R.id.big_eye);
        mBrightEye = findViewById(R.id.bright_eye);
        mLongChin = findViewById(R.id.long_chin);
        mSmallMouth = findViewById(R.id.small_mouth);
        mWhiteTeeth = findViewById(R.id.white_teeth);
        mNoseNarrowing = findViewById(R.id.nose_narrowing);
        mNoseLengthening = findViewById(R.id.nose_lengthening);
        mFaceShortening = findViewById(R.id.face_shortening);
        mMandibleSlimming = findViewById(R.id.mandible_slimming);
        mCheekboneSlimming = findViewById(R.id.cheekbone_slimming);
        mForeheadShortening = findViewById(R.id.forehead_shortening);

        listSeekbars.clear();
        if (mSmooth != null) listSeekbars.add(mSmooth);
        if (mWhitenSkin != null) listSeekbars.add(mWhitenSkin);
        if (mRosy != null) listSeekbars.add(mRosy);
        if (mSharpen != null) listSeekbars.add(mSharpen);
        if (mWrinklesRemoving != null) listSeekbars.add(mWrinklesRemoving);
        if (mDarkCirclesRemoving != null) listSeekbars.add(mDarkCirclesRemoving);
        if (mFaceLifting != null) listSeekbars.add(mFaceLifting);
        if (mBigEye != null) listSeekbars.add(mBigEye);
        if (mBrightEye != null) listSeekbars.add(mBrightEye);
        if (mLongChin != null) listSeekbars.add(mLongChin);
        if (mSmallMouth != null) listSeekbars.add(mSmallMouth);
        if (mWhiteTeeth != null) listSeekbars.add(mWhiteTeeth);
        if (mNoseNarrowing != null) listSeekbars.add(mNoseNarrowing);
        if (mNoseLengthening != null) listSeekbars.add(mNoseLengthening);
        if (mFaceShortening != null) listSeekbars.add(mFaceShortening);
        if (mMandibleSlimming != null) listSeekbars.add(mMandibleSlimming);
        if (mCheekboneSlimming != null) listSeekbars.add(mCheekboneSlimming);
        if (mForeheadShortening != null) listSeekbars.add(mForeheadShortening);

        mRvFilter = findViewById(R.id.rv_filter);
        mTvPendant = findViewById(R.id.tv_filter);
        mStartCamera = findViewById(R.id.start_camera);
        mCMSFilterEffectStrength = findViewById(R.id.cmsFilterEffectStrength);

        // 防止资源不匹配时空指针闪退
        if (mSmooth != null) mSmooth.setOnSeekBarChangeListener(listener);
        if (mWhitenSkin != null) mWhitenSkin.setOnSeekBarChangeListener(listener);
        if (mRosy != null) mRosy.setOnSeekBarChangeListener(listener);
        if (mSharpen != null) mSharpen.setOnSeekBarChangeListener(listener);
        if (mWrinklesRemoving != null) mWrinklesRemoving.setOnSeekBarChangeListener(listener);
        if (mDarkCirclesRemoving != null) mDarkCirclesRemoving.setOnSeekBarChangeListener(listener);
        if (mFaceLifting != null) mFaceLifting.setOnSeekBarChangeListener(listener);
        if (mBigEye != null) mBigEye.setOnSeekBarChangeListener(listener);
        if (mBrightEye != null) mBrightEye.setOnSeekBarChangeListener(listener);
        if (mLongChin != null) mLongChin.setOnSeekBarChangeListener(listener);
        if (mSmallMouth != null) mSmallMouth.setOnSeekBarChangeListener(listener);
        if (mWhiteTeeth != null) mWhiteTeeth.setOnSeekBarChangeListener(listener);
        if (mNoseNarrowing != null) mNoseNarrowing.setOnSeekBarChangeListener(listener);
        if (mNoseLengthening != null) mNoseLengthening.setOnSeekBarChangeListener(listener);
        if (mFaceShortening != null) mFaceShortening.setOnSeekBarChangeListener(listener);
        if (mMandibleSlimming != null) mMandibleSlimming.setOnSeekBarChangeListener(listener);
        if (mCheekboneSlimming != null) mCheekboneSlimming.setOnSeekBarChangeListener(listener);
        if (mForeheadShortening != null) mForeheadShortening.setOnSeekBarChangeListener(listener);

        String beautyBeanString2 = SpUtil.getInstance().getStringValue("beautyBean");
        BeautyBean beautyBean = mGson.fromJson(beautyBeanString2, BeautyBean.class);
        beautyList=beautyBean.getBeans();

        for (int i=0;i<beautyList.size();i++){
            try {
                CustomMinSeekBar2  seekBar2= findViewById(beautyList.get(i).getName());
                seekBar2.setCurrentValue(beautyList.get(i).getValue());
                seekBar2.setSwitch(beautyList.get(i).isChecked());
            } catch (Exception e) {
                LogUtil.e(e.getMessage());
            }
        }

        mRvFilter.setLayoutManager(new GridLayoutManager(this, 5));
        mAdapter = new ResourceAdapter();
        mRvFilter.setAdapter(mAdapter);

        List<Resource> resourceList = new ArrayList<>();
        resourceList.add(new Resource(com.midsizemango.effectsonly.R.mipmap.icon_no_effect,getResources().getString(com.yunbao.common.R.string.cancel),"",0));
        resourceList.add(new Resource(com.midsizemango.effectsonly.R.mipmap.icon_nature_cream,getResources().getString(com.yunbao.common.R.string.filter_cream),"Resources/ColorfulStyleResources/Creamy.bundle",70));
        resourceList.add(new Resource(com.midsizemango.effectsonly.R.mipmap.icon_nature_youth,getResources().getString(com.yunbao.common.R.string.filter_youth),"Resources/ColorfulStyleResources/Brighten.bundle",70));
        resourceList.add(new Resource(com.midsizemango.effectsonly.R.mipmap.icon_nature_fresh,getResources().getString(com.yunbao.common.R.string.filter_fresh),"Resources/ColorfulStyleResources/Fresh.bundle",80));
        resourceList.add(new Resource(com.midsizemango.effectsonly.R.mipmap.icon_nature_akita,getResources().getString(com.yunbao.common.R.string.filter_autumn),"Resources/ColorfulStyleResources/Autumn.bundle",60));
        resourceList.add(new Resource(com.midsizemango.effectsonly.R.mipmap.icon_gray_monet,getResources().getString(com.yunbao.common.R.string.filter_monet),"Resources/ColorfulStyleResources/Cool.bundle",80));
        resourceList.add(new Resource(com.midsizemango.effectsonly.R.mipmap.icon_gray_night,getResources().getString(com.yunbao.common.R.string.filter_dark_night),"Resources/ColorfulStyleResources/Night.bundle",70));
        resourceList.add(new Resource(com.midsizemango.effectsonly.R.mipmap.icon_gray_film,getResources().getString(com.yunbao.common.R.string.filter_film),"Resources/ColorfulStyleResources/Film-like.bundle",65));
        resourceList.add(new Resource(com.midsizemango.effectsonly.R.mipmap.icon_dream_sunset,getResources().getString(com.yunbao.common.R.string.filter_sunset),"Resources/ColorfulStyleResources/Sunset.bundle",70));
        resourceList.add(new Resource(com.midsizemango.effectsonly.R.mipmap.icon_dream_glaze,getResources().getString(com.yunbao.common.R.string.filter_glass),"Resources/ColorfulStyleResources/Cozily.bundle",70));
        resourceList.add(new Resource(com.midsizemango.effectsonly.R.mipmap.icon_dream_nebula,getResources().getString(com.yunbao.common.R.string.filter_nebula),"Resources/ColorfulStyleResources/Sweet.bundle",70));

        mAdapter.setData(resourceList);

        for(Resource res : resourceList) {
            mEffectStrengthMap.put(res,res.getEffectStrength());
        }

        mAdapter.setOnItemClickListener(new ResourceAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(View view, Resource resource) {
                String path = LiveAnchorActivity.this.getExternalCacheDir().getPath();
                ZegoUtil.copyFileFromAssets(LiveAnchorActivity.this,resource.getPath(),path + File.separator + resource.getPath());

                mResource = resource;
                mTvPendant.setText(getResources().getString(R.string.current_filter) + resource.getName());
                mCMSFilterEffectStrength.setCurrentValue(mEffectStrengthMap.get(resource));
                // 即构 AI 高级美颜：应用滤镜（为空表示取消）
                try {
                    if (mLivePushViewHolder instanceof LivePushZegoViewHolder) {
                        LivePushZegoViewHolder vh = (LivePushZegoViewHolder) mLivePushViewHolder;
                        String abs = "";
                        if (resource != null && !TextUtils.isEmpty(resource.getPath())) {
                            abs = path + File.separator + resource.getPath();
                        }
                        vh.setEffectsFilter(abs, mEffectStrengthMap.get(resource));
                    }
                } catch (Throwable ignore) {
                }
            }
        });

        mCMSFilterEffectStrength.setOnSeekBarChangeListener(new CustomMinSeekBar2.OnSeekBarChangeListener(){

            @Override
            public void onStopTrackingTouch(View view, int progress) {
                mEffectStrengthMap.put(mResource,progress);
                // 即构 AI 高级美颜：同步滤镜强度
                try {
                    if (mLivePushViewHolder instanceof LivePushZegoViewHolder) {
                        LivePushZegoViewHolder vh = (LivePushZegoViewHolder) mLivePushViewHolder;
                        String path = LiveAnchorActivity.this.getExternalCacheDir().getPath();
                        String abs = "";
                        if (mResource != null && !TextUtils.isEmpty(mResource.getPath())) {
                            abs = path + File.separator + mResource.getPath();
                        }
                        vh.setEffectsFilter(abs, progress);
                    }
                } catch (Throwable ignore) {
                }
            }

        });

    }

    /**
     * 将“美颜滑杆”同步到【即构 AI 高级美颜（Zego Effects）】
     * - 预览阶段即可生效（通过 ZEGO 自定义前处理 + Effects.processTexture）
     */
    private void applyZegoBuiltinBeautyFromUi() {
        if (!(mLivePushViewHolder instanceof LivePushZegoViewHolder)) return;
        LivePushZegoViewHolder vh = (LivePushZegoViewHolder) mLivePushViewHolder;

        int smooth = mSmooth != null ? mSmooth.getCurrentValue() : 0;
        int whiten = mWhitenSkin != null ? mWhitenSkin.getCurrentValue() : 0;
        int rosy = mRosy != null ? mRosy.getCurrentValue() : 0;
        int sharpen = mSharpen != null ? mSharpen.getCurrentValue() : 0;
        int bigEye = mBigEye != null ? mBigEye.getCurrentValue() : 0;
        int thinFace = mFaceLifting != null ? mFaceLifting.getCurrentValue() : 0;
        int wrinklesRemoving = mWrinklesRemoving != null ? mWrinklesRemoving.getCurrentValue() : 0;
        int darkCirclesRemoving = mDarkCirclesRemoving != null ? mDarkCirclesRemoving.getCurrentValue() : 0;
        int eyesBrightening = mBrightEye != null ? mBrightEye.getCurrentValue() : 0;
        int longChin = mLongChin != null ? mLongChin.getCurrentValue() : 0;
        int smallMouth = mSmallMouth != null ? mSmallMouth.getCurrentValue() : 0;
        int teethWhitening = mWhiteTeeth != null ? mWhiteTeeth.getCurrentValue() : 0;
        int noseNarrowing = mNoseNarrowing != null ? mNoseNarrowing.getCurrentValue() : 0;
        int noseLengthening = mNoseLengthening != null ? mNoseLengthening.getCurrentValue() : 0;
        int faceShortening = mFaceShortening != null ? mFaceShortening.getCurrentValue() : 0;
        int mandibleSlimming = mMandibleSlimming != null ? mMandibleSlimming.getCurrentValue() : 0;
        int cheekboneSlimming = mCheekboneSlimming != null ? mCheekboneSlimming.getCurrentValue() : 0;
        int foreheadShortening = mForeheadShortening != null ? mForeheadShortening.getCurrentValue() : 0;
        // 即构 AI 高级美颜：滑杆即生效
        vh.enableBuiltinBeauty(true);
        vh.setBuiltinBeautyParams(smooth, whiten, sharpen, rosy);
        vh.setAdvancedBeautyParams(smooth, whiten, sharpen, bigEye, thinFace);
        vh.setEffectsExtraBeautyParams(
                wrinklesRemoving,
                darkCirclesRemoving,
                eyesBrightening,
                longChin,
                smallMouth,
                teethWhitening,
                noseNarrowing,
                noseLengthening,
                faceShortening,
                mandibleSlimming,
                cheekboneSlimming,
                foreheadShortening
        );
    }

    public boolean isStartPreview() {
        return mStartPreview || mIsScreenRecord;
    }

    /**
     * 主播直播间功能按钮点击事件
     *
     * @param functionID
     */
    @Override
    public void onClick(int functionID) {
        switch (functionID) {
            case Constants.LIVE_FUNC_BEAUTY://美颜
                beauty();
                break;
            case Constants.LIVE_FUNC_CAMERA://切换镜头
                toggleCamera();
                break;
            case Constants.LIVE_FUNC_FLASH://切换闪光灯
                toggleFlash();
                break;
            case Constants.LIVE_FUNC_MUSIC://伴奏
                openMusicWindow();
                break;
            case Constants.LIVE_FUNC_SHARE://分享
                openShareWindow();
                break;
            case Constants.LIVE_FUNC_GAME://游戏
                //openGameWindow();
                break;
            case Constants.LIVE_FUNC_RED_PACK://红包
                openRedPackSendWindow();
                break;
            case Constants.LIVE_FUNC_LINK_MIC://连麦
                openLinkMicAnchorWindow();
                break;
            case Constants.LIVE_FUNC_MIRROR://镜像
                togglePushMirror();
                break;
            case Constants.LIVE_FUNC_TASK://每日任务
                openDailyTaskWindow();
                break;
            case Constants.LIVE_FUNC_LUCK://幸运奖池
                openPrizePoolWindow();
                break;
            case Constants.LIVE_FUNC_LINK_MIC_AUD:
                if (mLiveAnchorViewHolder != null) {
                    mLiveAnchorViewHolder.changeLinkMicEnable();
                }
                break;
            case Constants.LIVE_FUNC_EXCHANGE://兑换（背包礼物一键兑换）
                openOneExchangeFromFunction();
                break;
        }
    }

    /**
     * 右下角“三个点”功能面板：快捷打开“兑换”（背包礼物一键兑换）
     */
    private void openOneExchangeFromFunction() {
        if (!checkLogin()) {
            return;
        }
        // 仅对“已审核主播”开放（与背包面板一致）
        if (!isApprovedAnchorUser()) {
            ToastUtil.show("该功能仅对已审核主播开放");
            return;
        }
        // 先走后端开关（背包也依赖此开关）
        LiveHttpUtil.hasOneExchangeStatus(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    try {
                        JSONObject obj = JSON.parseObject(info[0]);
                        int hasOneExchangeStatus = obj.getIntValue("hasOneExchangeStatus");
                        if (hasOneExchangeStatus != 1) {
                            ToastUtil.show("暂未开放兑换");
                            return;
                        }
                    } catch (Exception ignore) {
                    }
                }
                showOneExchangeDialog();
            }
        });
    }

    private void showOneExchangeDialog() {
        // 直播中主播云票余额(votes)会实时变化，但本地缓存 UserBean 不一定会自动刷新；
        // 打开兑换弹窗前先刷新一次 baseInfo，避免“当前云票显示0 / 需要下播才更新”的错觉。
        LiveHttpUtil.refreshBaseInfo(new com.yunbao.common.interfaces.CommonCallback<com.yunbao.common.bean.UserBean>() {
            @Override
            public void callback(com.yunbao.common.bean.UserBean bean) {
            OneExchangeGiftConfirmFragment fragment = new OneExchangeGiftConfirmFragment();
            fragment.show(getSupportFragmentManager(), OneExchangeGiftConfirmFragment.class.getSimpleName());
            fragment.setOnClickListener(new OneExchangeGiftConfirmFragment.OnClickListener() {
            @Override
            public void onCancel(DialogFragment dialogFragment) {
                dialogFragment.dismiss();
            }

            @Override
            public void onConfirm(DialogFragment dialogFragment) {
                if (dialogFragment instanceof OneExchangeGiftConfirmFragment) {
                    OneExchangeGiftConfirmFragment f = (OneExchangeGiftConfirmFragment) dialogFragment;
                    boolean proxy = f.isProxyMode();
                    String toUid = proxy ? f.getTargetUid() : "";
                    // 允许为空（默认给自己）；非空时必须全为数字
                    if (!TextUtils.isEmpty(toUid)) {
                        toUid = toUid.replaceAll("\\s+", "");
                    }
                    if (!TextUtils.isEmpty(toUid) && !android.text.TextUtils.isDigitsOnly(toUid)) {
                        ToastUtil.show("请输入正确的用户ID");
                        return;
                    }
                    com.yunbao.live.adapter.ExchangePackageAdapter.ExchangePackage pkg = f.getSelectedPackage();
                    if (pkg == null) {
                        ToastUtil.show("请选择兑换套餐");
                        return;
                    }
                    // 云票余额校验（客户端先挡一下，最终以服务端为准）
                    try {
                        String votesStr = CommonAppConfig.getInstance().getUserBean() != null ? CommonAppConfig.getInstance().getUserBean().getVotes() : "0";
                        BigDecimal curVotes = new BigDecimal(votesStr);
                        if (curVotes.compareTo(new BigDecimal(pkg.votes)) < 0) {
                            ToastUtil.show("云票不足");
                            return;
                        }
                    } catch (Exception ignore) {
                    }
                    final String finalStream = getStream();
                    final int finalLiveType = isChatRoom() ? 1 : 0;
                    final String finalToUid = toUid;
                    final String diamond = String.valueOf(pkg.diamond);
                    LiveHttpUtil.votesToDiamondExchange(finalStream, finalLiveType, finalToUid, diamond, new HttpCallback() {
                        @Override
                        public void onSuccess(int code, String msg, String[] info) {
                            ToastUtil.show(msg);
                            if (code == 0) {
                                // 兑换成功后刷新用户云票余额，避免需要重登才更新
                                LiveHttpUtil.refreshBaseInfo(null);
                                dialogFragment.dismiss();
                            }
                        }
                    });
                    return;
                }
            }
            });
            }
        });
    }

    /**
     * 一键兑换仅对“已审核主播”开放
     * 兼容多个字段；无法判断时默认 false。
     */
    private boolean isApprovedAnchorUser() {
        String userInfoJson = SpUtil.getInstance().getStringValue(SpUtil.USER_INFO);
        if (TextUtils.isEmpty(userInfoJson)) {
            return false;
        }
        JSONObject obj;
        try {
            obj = JSON.parseObject(userInfoJson);
        } catch (Exception e) {
            return false;
        }
        if (obj == null) {
            return false;
        }
        final String[] intKeys = new String[]{
                "is_anchor", "isanchor", "isAnchor",
                "is_zhubo", "iszhibo", "is_zhibo", "iszb",
                "isauth", "is_auth", "auth", "auth_status", "authStatus",
                "anchor", "anchor_status", "anchorStatus",
                "live_auth", "liveAuth", "live_apply_status", "apply_live_status",
                "is_live_auth", "isLiveAuth"
        };
        for (String k : intKeys) {
            if (obj.containsKey(k)) {
                try {
                    return obj.getIntValue(k) == 1;
                } catch (Exception ignore) {
                    // continue
                }
            }
        }
        final String[] boolKeys = new String[]{"anchor", "is_anchor_user", "isAnchorUser"};
        for (String k : boolKeys) {
            if (obj.containsKey(k)) {
                try {
                    return obj.getBooleanValue(k);
                } catch (Exception ignore) {
                    // continue
                }
            }
        }
        return false;
    }

    /**
     * 切换镜像
     */
    private void togglePushMirror() {
        if (mLivePushViewHolder != null) {
            mLivePushViewHolder.togglePushMirror();
        }
    }


    public void openShop(boolean isOpen) {
        if (mLiveAnchorViewHolder != null) {
            mLiveAnchorViewHolder.setShopBtnVisible(isOpen);
        }
    }


    //打开相机前执行
    public void beforeCamera() {
        if (mLivePushViewHolder != null) {
            mLivePushViewHolder.setOpenCamera(true);
        }
    }


    /**
     * 切换镜头
     */
    public void toggleCamera() {
        if (mLivePushViewHolder != null) {
            mLivePushViewHolder.toggleCamera();
        }
    }

    /**
     * 切换闪光灯
     */
    public void toggleFlash() {
        if (mLivePushViewHolder != null) {
            mLivePushViewHolder.toggleFlash();
        }
    }

    /**
     * 设置美颜
     */

    public void beauty() {
        /*if (mLiveBeautyViewHolder == null) {
            if (CommonAppConfig.getInstance().isMhBeautyEnable()) {
                mLiveBeautyViewHolder = new BeautyViewHolder(mContext, mRoot);
            } else {
                mLiveBeautyViewHolder = new SimpleBeautyViewHolder(mContext, mRoot, isTxSdK());
            }
            mLiveBeautyViewHolder.setVisibleListener(new IBeautyViewHolder.VisibleListener() {
                @Override
                public void onVisibleChanged(boolean visible) {
                    if (mLiveReadyViewHolder != null) {
                        if (visible) {
                            mLiveReadyViewHolder.hide();
                        } else {
                            mLiveReadyViewHolder.show();
                        }
                    }
                }
            });
        }
        mLiveBeautyViewHolder.show();*/

        if (mLlMeiYan.getVisibility() == View.GONE) {
            mLlMeiYan.setVisibility(View.VISIBLE);
        } else {
            mLlMeiYan.setVisibility(View.GONE);
            saveBeautyValues();
        }

    //    if (faceUnityView.getVisibility() == View.GONE) {
    //        faceUnityView.setVisibility(View.VISIBLE);
    //        faceUnityView.showDefault();
    //    } else {
    //        faceUnityView.setVisibility(View.GONE);
    //    }
    }

    private void initFUModule() {
        preprocessor = new PreprocessorFaceUnity();
       // initCsvUtil(this);
        preprocessor.setCSVUtils(mCSVUtils);
    }

    private void initCsvUtil(Context context) {
        mCSVUtils = new CSVUtils(context);
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault());
        String dateStrDir = format.format(new Date(System.currentTimeMillis()));
        dateStrDir = dateStrDir.replaceAll("-", "").replaceAll("_", "");
        SimpleDateFormat df = new SimpleDateFormat("yyyyMMddHHmmssSSS", Locale.getDefault());
        String dateStrFile = df.format(new Date());
        String filePath = Constant.filePath + dateStrDir + File.separator + "excel-" + dateStrFile + ".csv";
        LogUtil.e(TAG, "initLog: CSV file path:" + filePath);
        StringBuilder headerInfo = new StringBuilder();
        headerInfo
                .append("机型：").append(android.os.Build.MANUFACTURER).append(android.os.Build.MODEL).append(CSVUtils.COMMA)
                .append("处理方式：双输入纹理输出").append(CSVUtils.COMMA)
                .append("编码方式：硬件编码").append(CSVUtils.COMMA)
                .append("编码分辨率：").append(ENCODE_FRAME_WIDTH).append("x").append(ENCODE_FRAME_HEIGHT).append(CSVUtils.COMMA)
                .append("编码帧率：").append(ENCODE_FRAME_FPS).append(CSVUtils.COMMA)
                .append("编码码率：").append(ENCODE_FRAME_BITRATE).append(CSVUtils.COMMA)
                .append("预览分辨率：").append(CAPTURE_WIDTH).append("x").append(CAPTURE_HEIGHT).append(CSVUtils.COMMA)
                .append("预览帧率：").append(CAPTURE_FRAME_RATE).append(CSVUtils.COMMA);
        mCSVUtils.initHeader(filePath, headerInfo);
        mCSVUtils.setRtcEngineEventHandler(((CommonAppContext) getApplication()).getRtcEventHandler());
    }

    /**
     * 打开音乐窗口
     */
    private void openMusicWindow() {
        if (isLinkMic() || isLinkMicAnchor()) {
            ToastUtil.show(R.string.link_mic_not_bgm);
            return;
        }
        LiveMusicDialogFragment fragment = new LiveMusicDialogFragment();
        fragment.setActionListener(new LiveMusicDialogFragment.ActionListener() {
            @Override
            public void onChoose(String musicId) {
                if (mLivePushViewHolder != null) {
                    if (mLiveMusicViewHolder == null) {
                        mLiveMusicViewHolder = new LiveMusicViewHolder(mContext, mContainer, mLivePushViewHolder);
                        mLiveMusicViewHolder.subscribeActivityLifeCycle();
                        mLiveMusicViewHolder.addToParent();
                    }
                    mLiveMusicViewHolder.play(musicId);
                    mBgmPlaying = true;
                }
            }
        });
        fragment.show(getSupportFragmentManager(), "LiveMusicDialogFragment");
    }

    /**
     * 关闭背景音乐
     */
    public void stopBgm() {
        if (mLiveMusicViewHolder != null) {
            mLiveMusicViewHolder.release();
        }
        mLiveMusicViewHolder = null;
        mBgmPlaying = false;
    }

    public boolean isBgmPlaying() {
        return mBgmPlaying;
    }

    /**
     * 打开功能弹窗
     */
    public void showFunctionDialog() {
        LiveFunctionDialogFragment fragment = new LiveFunctionDialogFragment();
        Bundle bundle = new Bundle();
        boolean hasGame = false;
        //主播端 强制不展示游戏项
        /*if (CommonAppConfig.GAME_ENABLE && mGameList != null) {
            hasGame = mGameList.size() > 0;
        }*/
        bundle.putBoolean(Constants.HAS_GAME, hasGame);
        bundle.putBoolean(Constants.OPEN_FLASH, mLivePushViewHolder != null && mLivePushViewHolder.isFlashOpen());
        bundle.putBoolean("TASK", mTaskSwitch);
        // 语音聊天室里：转盘入口在“功能面板(…)"，需要透传开关
        bundle.putBoolean("LUCK_PAN", mLuckPanSwitch);
        bundle.putBoolean("screenRecord", mIsScreenRecord);
        boolean isLinkMic = false;
        if (mLiveAnchorViewHolder != null) {
            isLinkMic = mLiveAnchorViewHolder.isLinkMicEnable();
        }
        bundle.putBoolean(Constants.LINK_MIC, isLinkMic);
        fragment.setArguments(bundle);
        fragment.setFunctionClickListener(this);
        fragment.show(getSupportFragmentManager(), "LiveFunctionDialogFragment");
    }

    public void hideLinkMicAnchorWindow() {
        if (mLiveLinkMicListDialogFragment != null) {
            mLiveLinkMicListDialogFragment.dismissAllowingStateLoss();
        }
        mLiveLinkMicListDialogFragment = null;
    }

    public void hideLinkMicAnchorWindow2() {
        mLiveLinkMicListDialogFragment = null;
    }

    /**
     * 打开主播连麦窗口
     */
    private void linkMicRandom() {
        //   if (mLiveLinkMicAnchorPresenter != null && !mLiveLinkMicAnchorPresenter.canOpenLinkMicAnchor()) {
            //       return;
            //   }
        //   LiveLinkMicListDialogFragment fragment = new LiveLinkMicListDialogFragment();
        //   mLiveLinkMicListDialogFragment = fragment;
        //   fragment.show(getSupportFragmentManager(), "LiveLinkMicListDialogFragment");
        //随机连麦
        SocketLinkMicAnchorUtil.randomPk(mSocketClient);
    }

    /**
     * 打开主播连麦窗口
     */
    private void openLinkMicAnchorWindow() {
       if (mLiveLinkMicAnchorPresenter != null && !mLiveLinkMicAnchorPresenter.canOpenLinkMicAnchor()) {
           return;
       }
       LiveLinkMicListDialogFragment fragment = new LiveLinkMicListDialogFragment();
       mLiveLinkMicListDialogFragment = fragment;
       fragment.show(getSupportFragmentManager(), "LiveLinkMicListDialogFragment");
    }

    /**
     * 打开选择游戏窗口
     */
    public void openGameWindow() {
        if (isLinkMic() || isLinkMicAnchor()) {
            ToastUtil.show(R.string.live_link_mic_cannot_game);
            return;
        }
        if (mGamePresenter != null) {
            GameDialogFragment fragment = new GameDialogFragment();
            fragment.setGamePresenter(mGamePresenter);
            fragment.show(getSupportFragmentManager(), "GameDialogFragment");
        }
    }

    /**
     * 关闭游戏
     */
    public void closeGame() {
        if (mGamePresenter != null) {
            mGamePresenter.closeGame();
        }
    }

    // 主播闭麦：true=闭麦，观众听不到主播声音
    private boolean mAnchorMicMuted = false;

    /**
     * 主播切换闭麦/开麦
     * @return 当前是否闭麦
     */
    public boolean toggleAnchorMicMuted() {
        setAnchorMicMuted(!mAnchorMicMuted);
        return mAnchorMicMuted;
    }

    public boolean isAnchorMicMuted() {
        return mAnchorMicMuted;
    }

    /**
     * 设置主播闭麦状态（影响推流音频采集）
     */
    public void setAnchorMicMuted(boolean muted) {
        mAnchorMicMuted = muted;
        try {
            if (isChatRoom()) {
                if (mLiveChatRoomPushViewHolder != null) {
                    mLiveChatRoomPushViewHolder.setPushMute(muted);
                }
            } else {
                if (mLivePushViewHolder != null) {
                    mLivePushViewHolder.setMute(muted);
                }
            }
        } catch (Throwable ignore) {
        }
    }

    private void saveBeautyValues(){
        BeautyBean beautyBean=new BeautyBean();
        List<BeautyBean.BeautyInnerBean> list=new ArrayList<>();
        for (int i=0;i<listSeekbars.size();i++){
            list.add(new BeautyBean.BeautyInnerBean(listSeekbars.get(i).getId(),listSeekbars.get(i).getsSwitch(),listSeekbars.get(i).getCurrentValue()));
        }
        beautyBean.setBeans(list);
        SpUtil.getInstance().setStringValue("beautyBean", mGson.toJson(beautyBean));
    }

    /**
     * 开播成功
     *
     * @param data createRoom返回的数据
     */
    public void startLiveSuccess(String data, int liveType, int liveTypeVal, String title) {
        if (isChatRoom()) {
            if (mLiveChatRoomLinkMicViewHolder != null) {
                mLiveChatRoomLinkMicViewHolder.setAnchor(true);
                mLiveChatRoomLinkMicViewHolder.setChatRoomType(mChatRoomType, CommonAppConfig.getInstance().getUserBean());
                if (mLiveChatRoomPushViewHolder != null) {
                    if (isChatRoomTypeVideo()) {
                        mLiveChatRoomPushViewHolder.startPreview(mLiveConfigBean, mLiveChatRoomLinkMicViewHolder.getFirstPreview());
                    } else {
                        mLiveChatRoomPushViewHolder.startMicrophone();
                    }
                }
            }
        }
        mLiveType = liveType;
        mLiveTypeVal = liveTypeVal;
        if (mLiveBean != null) {
            mLiveBean.setTitle(title);
        }
        //处理createRoom返回的数据
        JSONObject obj = JSON.parseObject(data);
        mStream = obj.getString("stream");
        // 记录直播间上下文：用于打开独立游戏系统/H5时自动带 roomId/anchorUid 做归因
        CommonAppConfig.getInstance().setLiveContext(mLiveUid, mStream);
        mDanmuPrice = obj.getString("barrage_fee");
        String playUrl = obj.getString("pull");
        LogUtil.e("createRoom----播放地址--->" + playUrl);
        mLiveBean.setPull(playUrl);
        mTxAppId = obj.getString("tx_appid");
        //移除开播前的设置控件，添加直播间控件
        if (mLiveReadyViewHolder != null) {
            mLiveReadyViewHolder.removeFromParent();
            mLiveReadyViewHolder.release();
        }
        mLiveReadyViewHolder = null;
        if (mLiveRoomViewHolder == null) {
            mLiveRoomViewHolder = new LiveRoomViewHolder(
                    mContext,
                    mContainer,
                    findViewById(R.id.gift_gif),
                    findViewById(R.id.gift_svga),
                    mContainerWrap
            );
            mLiveRoomViewHolder.addToParent();
            mLiveRoomViewHolder.subscribeActivityLifeCycle();
            mLiveRoomViewHolder.setLiveInfo(mLiveUid, mStream, obj.getIntValue("userlist_time") * 1000);
            // 左上角展示：今日云票（北京时间00:00起）
            String todayVotes = obj.getString("today_votes");
            String cumulativeVotes = obj.getString("votestotal");
            // createRoom 通常不返回 today_votes；此时用 votestotal 作为“今日云票”直接展示（服务端已统一为北京时间 + action=101 口径）
            if (TextUtils.isEmpty(todayVotes) && !TextUtils.isEmpty(cumulativeVotes)) {
                todayVotes = cumulativeVotes;
            }
            mLiveRoomViewHolder.setTodayVotes(todayVotes, cumulativeVotes);
            // 主播端 createRoom 返回可能不包含 today_votes / votestotal，导致主播侧“今日云票”初始化为 0
            // 这里在开播成功后立即用 Live.getUserLists 拉取一次权威值进行兜底刷新
            if (TextUtils.isEmpty(cumulativeVotes)
                    || TextUtils.isEmpty(todayVotes)
                    || "0".equals(todayVotes)
                    || "0.0".equals(todayVotes)
                    || "0.00".equals(todayVotes)) {
                LiveHttpUtil.getUserList(mLiveUid, mStream, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0 && info != null && info.length > 0 && mLiveRoomViewHolder != null) {
                            try {
                                JSONObject o = JSON.parseObject(info[0]);
                                String v = o.getString("votestotal");
                                // getUserLists 返回的 votestotal 在服务端已按“今日云票口径”统一（北京时间 + action=101）
                                if (!TextUtils.isEmpty(v)) {
                                    mLiveRoomViewHolder.setTodayVotes(v, v);
                                }
                            } catch (Exception ignore) {
                            }
                        }
                    }
                });
            }
            mLiveRoomViewHolder.setUserNum(0);
            UserBean u = CommonAppConfig.getInstance().getUserBean();
            if (u != null) {
                mLiveRoomViewHolder.setRoomNum(u.getLiangNameTip());
                mLiveRoomViewHolder.setName(u.getUserNiceName());
                mLiveRoomViewHolder.setAvatar(u.getAvatar());
                mLiveRoomViewHolder.setAnchorLevel(u.getLevelAnchor());
            }
            mLiveRoomViewHolder.startAnchorLight();

            //神龙显示隐藏
            shenlongSwitch = obj.getIntValue("shenlong_switch");
            shenlongCurrent = obj.getIntValue("shenlong_present");
            shenlongTotal = obj.getIntValue("shenlong_running");
            shenlongType = obj.getString("shenlong_type");
            mLiveRoomViewHolder.showShenLong(shenlongSwitch, shenlongCurrent, shenlongTotal, 0, shenlongType);
        }

        //开始推流
        if (mLivePushViewHolder != null) {
            if (isTxSdK()) {
                if (mIsScreenRecord) {
                    startService(new Intent(this, ScreenRecordService.class));
                }
                mLivePushViewHolder.startPush(obj.getString("push"));
            } else {
                mLivePushViewHolder.startPushAgora(obj.getString("user_sw_token"), mStream);
                if (isChatRoom()) {
                    mLiveChatRoomLinkMicViewHolder.startPush("", new LivePushListener() {
                        @Override
                        public void onPreviewStart() {

                        }

                        @Override
                        public void onPushStart() {
                        }

                        @Override
                        public void onPushFailed() {

                        }
                    });
                }
            }
        }
        //开始显示直播时长
        if (mLiveRoomViewHolder != null) {
            mLiveRoomViewHolder.startAnchorLiveTime();
            mLiveRoomViewHolder.startAnchorCheckLive();
        }
        mStartLive = true;
        mLiveRoomViewHolder.startRefreshUserList();

        //守护相关
        mLiveGuardInfo = new LiveGuardInfo();
        int guardNum = obj.getIntValue("guard_nums");
        mLiveGuardInfo.setGuardNum(guardNum);
        if (mLiveRoomViewHolder != null) {
            mLiveRoomViewHolder.setGuardNum(guardNum);
        }

        //连接socket
        if (mSocketClient == null) {
            mSocketClient = new SocketClient(obj.getString("chatserver"), this);
        }
        mSocketClient.connect(mLiveUid, mStream);
        if (mLivePushViewHolder instanceof LivePushZegoViewHolder) {
            ((LivePushZegoViewHolder) mLivePushViewHolder).setSocketClient(mSocketClient);
        }

        int dailytask_switch = obj.getIntValue("dailytask_switch");
        mTaskSwitch = dailytask_switch == 1;
        // 转盘开关（用于：视频直播间左上角入口；语音聊天室功能面板入口）
        mLuckPanSwitch = obj.getIntValue("turntable_switch") == 1;
        if (!isChatRoom()) {
            if (mLiveAnchorViewHolder == null) {
                mLiveAnchorViewHolder = new LiveAnchorViewHolder(mContext, mContainer);
                mLiveAnchorViewHolder.addToParent();
                mLiveAnchorViewHolder.setUnReadCount(((LiveActivity) mContext).getImUnReadCount());
                mLiveAnchorViewHolder.setIsLinkMicEnable(obj.getIntValue("ismic") == 1);
            }
            mLiveBottomViewHolder = mLiveAnchorViewHolder;

            if (mLiveLinkMicPresenter != null) {
                mLiveLinkMicPresenter.setSocketClient(mSocketClient);
            }
            if (mLiveLinkMicAnchorPresenter != null) {
                mLiveLinkMicAnchorPresenter.setSocketClient(mSocketClient);
                mLiveLinkMicAnchorPresenter.setPlayUrl(playUrl);
                mLiveLinkMicAnchorPresenter.setSelfStream(mStream);
            }
            if (mLiveLinkMicPkPresenter != null) {
                mLiveLinkMicPkPresenter.setSocketClient(mSocketClient);
                mLiveLinkMicPkPresenter.setLiveUid(mLiveUid);
                mLiveLinkMicPkPresenter.setSelfStream(mStream);
            }

            //奖池等级
            int giftPrizePoolLevel = obj.getIntValue("jackpot_level");
            // 是否显示直播间转盘（与观众端口径保持一致）
            boolean showPan = mLuckPanSwitch;

            if (mLiveRoomViewHolder != null) {
                mLiveRoomViewHolder.showBtn(showPan, giftPrizePoolLevel, dailytask_switch);
            }
        } else {
            if (mLiveVoiceAnchorViewHolder == null) {
                mLiveVoiceAnchorViewHolder = new LiveVoiceAnchorViewHolder(mContext, mContainer);
                mLiveVoiceAnchorViewHolder.addToParent();
                mLiveVoiceAnchorViewHolder.setUnReadCount(((LiveActivity) mContext).getImUnReadCount());
            }
            mLiveBottomViewHolder = mLiveVoiceAnchorViewHolder;
        }
        //游戏相关
        if (CommonAppConfig.GAME_ENABLE && mLiveRoomViewHolder != null) {
            //游戏列表
            //List<Integer> gameList = JSON.parseArray(obj.getString("game_switch"), Integer.class);
            GameParam param = new GameParam();
            param.setContext(mContext);
            param.setParentView(mContainerWrap);
            param.setTopView(mContainer);
            param.setInnerContainer(mLiveRoomViewHolder.getInnerContainer());
            //改成和美食一样，后端控制
            //param.setGameActionListener(new GameActionListenerImpl(LiveAnchorActivity.this, mSocketClient));
            param.setLiveUid(mLiveUid);
            param.setStream(mStream);
            param.setAnchor(true);
            param.setCoinName(CommonAppConfig.getInstance().getCoinName());
            param.setObj(obj);
            mGamePresenter = new GamePresenter();
            mGamePresenter.setGameParam(param);
            mGameZyszSwitch = obj.getIntValue("game_zysz_switch");
            // 临时下线：智勇三张不对用户开放（忽略后端开关）
            mGameZyszSwitch = 0;
            //mGameZyszId = obj.getIntValue("game_zysz_id");
            mGameZpSwitch = obj.getIntValue("game_zp_switch");
            //mGameZpId = obj.getIntValue("game_zp_id");
            if (mGameZyszSwitch == 1) {
                mLiveRoomViewHolder.showFootBallSvga();
//                ImageView btnMic = findViewById(R.id.btn_mic);
//                btnMic.setOnClickListener(new View.OnClickListener() {
//                    @Override
//                    public void onClick(View view) {
//                        mute = !mute;
//                        if (isChatRoom()) {
//                            mLiveChatRoomPushViewHolder.setPushMute(mute);
//                        } else {
//                            mLivePushViewHolder.setMute(mute);
//                        }
//
//                        if (mute) {
//                            btnMic.setImageResource(R.mipmap.icon_live_mic_close);
//                        } else {
//                            btnMic.setImageResource(R.mipmap.icon_live_mic_open);
//                        }
//                    }
//                });
                if (!isChatRoom()) {
                    SocketChatUtil.startLive(mSocketClient, mLiveUid, mStream);
                }
            }
        }
    }

    /**
     * 关闭直播
     */
    public void closeLive() {
        if (isChatRoom()) {
            DialogUitl.showStringArrayDialog(mContext,
                    new Integer[][]{
                            {R.string.a_057, ContextCompat.getColor(mContext, R.color.red)}},
                    new DialogUitl.StringArrayDialogCallback() {
                        @Override
                        public void onItemClick(String text, int tag) {
                            if (tag == R.string.a_057) {
                                endLive();
                            }
                        }
                    });
        } else {
            DialogUitl.showSimpleDialog(mContext, WordUtil.getString(R.string.live_end_live), new DialogUitl.SimpleCallback() {
                @Override
                public void onConfirmClick(Dialog dialog, String content) {
                    endLive();
                }
            });
        }
    }


    /**
     * 结束直播
     */
    public void endLive() {
        if (mEnd) {
            return;
        }
        if (isChatRoom()) {
            if (mSocketClient != null) {
                mSocketClient.disConnect();
                mSocketClient = null;
            }
            release();
            mStartLive = false;
            finish();
            return;
        }
        //请求关播的接口
        LiveHttpUtil.stopLive(mStream, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    mEnd = true;
                    //断开socket
                    if (mSocketClient != null) {
                        mSocketClient.disConnect();
                        mSocketClient = null;
                    }

                    if (mLiveEndViewHolder == null) {
                        mLiveEndViewHolder = new LiveEndViewHolder(mContext, mRoot);
                        mLiveEndViewHolder.subscribeActivityLifeCycle();
                        mLiveEndViewHolder.addToParent();
                        mLiveEndViewHolder.showData(mLiveBean, mStream);
                    }
                    release();
                    mStartLive = false;
                    if (mSuperCloseLive) {

                        LiveHttpUtil.getLiveBanInfo(new HttpCallback() {
                            @Override
                            public void onSuccess(int code, String msg, String[] info) {
                                if (code == 0 && info.length > 0) {
                                    JSONObject obj = JSON.parseObject(info[0]);
                                    String banMsg = obj.getString("ban_msg");
                                    String banNum = obj.getString("ban_num");
                                    CharSequence tip = banMsg;
                                    int startIndex = banMsg.indexOf(banNum);
                                    if (startIndex >= 0) {
                                        SpannableString spannableString = new SpannableString(banMsg);
                                        spannableString.setSpan(new ForegroundColorSpan(0xffff0000), startIndex, startIndex + banNum.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                                        tip = spannableString;
                                    }
                                    showSuperAdminTipDialog(tip);

                                }
                            }
                        });


                    }
                } else {
                    ToastUtil.show(msg);
                }
            }

            @Override
            public boolean showLoadingDialog() {
                return true;
            }

            @Override
            public Dialog createLoadingDialog() {
                return DialogUitl.loadingDialog(mContext, WordUtil.getString(R.string.live_end_ing));
            }

            @Override
            public void onLoginInvalid() {
                mStartLive = false;
                release();
                finish();
                CommonAppConfig.getInstance().clearLoginInfo();
                //退出IM
                ImMessageUtil.getInstance().logoutImClient();
                if (mSuperCloseLive) {
                    RouteUtil.forwardLogin(mContext, WordUtil.getString(R.string.live_illegal));
                } else if (mLoginInvalid) {
                    RouteUtil.forwardLogin(mContext, WordUtil.getString(R.string.login_tip_0));
                } else {
                    RouteUtil.forwardLogin(mContext);
                }
            }

            @Override
            public boolean isUseLoginInvalid() {
                return true;
            }
        });
    }

    @Override
    public void onBackPressed() {
        if (mLiveBeautyViewHolder != null && mLiveBeautyViewHolder.isShowed()) {
            mLiveBeautyViewHolder.hide();
            return;
        }
        if (mStartLive) {
            if (!canBackPressed()) {
                return;
            }
            closeLive();
        } else {
            if (mLivePushViewHolder != null) {
                mLivePushViewHolder.release();
                mLivePushViewHolder = null;
            }
            if (mLiveLinkMicPresenter != null) {
                mLiveLinkMicPresenter.release();
                mLiveLinkMicPresenter = null;
            }
            superBackPressed();
        }
    }


    public void superBackPressed() {
        super.onBackPressed();
    }

    public void release() {
        if (mSocketClient != null) {
            mSocketClient.disConnect();
            mSocketClient = null;
        }
        LiveHttpUtil.cancel(LiveHttpConsts.CHANGE_LIVE);
        LiveHttpUtil.cancel(LiveHttpConsts.STOP_LIVE);
        LiveHttpUtil.cancel(LiveHttpConsts.LIVE_PK_CHECK_LIVE);
        LiveHttpUtil.cancel(LiveHttpConsts.SET_LINK_MIC_ENABLE);
        CommonHttpUtil.cancel(CommonHttpConsts.CHECK_TOKEN_INVALID);
        if (mLiveReadyViewHolder != null) {
            mLiveReadyViewHolder.release();
        }
        if (mLiveMusicViewHolder != null) {
            mLiveMusicViewHolder.release();
        }
        if (mLivePushViewHolder != null) {
            mLivePushViewHolder.release();
        }
        if (mLiveLinkMicPresenter != null) {
            mLiveLinkMicPresenter.release();
            mLiveLinkMicPresenter = null;
        }
        if (mGamePresenter != null) {
            mGamePresenter.release();
        }
        mLiveMusicViewHolder = null;
        mLiveReadyViewHolder = null;
        mLivePushViewHolder = null;
        mLiveBeautyViewHolder = null;
        super.release();
    }

    @Override
    protected void onDestroy() {
        LiveHttpUtil.cancel(LiveHttpConsts.ANCHOR_CHECK_LIVE);
        LiveHttpUtil.cancel(LiveHttpConsts.GET_LIVE_BAN_INFO);
        try {
            preprocessor.setRenderEnable(false);

        } catch (Exception e) {
        }

        try {
            preprocessor.releaseFURender();
        } catch (Exception e) {
        }
        super.onDestroy();
        LogUtil.e("LiveAnchorActivity-------onDestroy------->");
    }

    /**
     * 交易大厅：主播直播中收到买家下单提示（通过 IM 文本）时弹窗提醒
     * - 文案由后端 /v1/trade/buy 触发发送：以“【交易大厅】”开头
     * - 点击后直接进入与买家 IM 沟通，方便发收款二维码
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onImMessage(ImMessageBean msg) {
        if (msg == null) {
            return;
        }
        // 只在主播端生效
        if (!mIsAnchor) {
            return;
        }
        // 只处理对方发来的文本
        if (msg.isSelf() || msg.getType() != ImMessageBean.TYPE_TEXT) {
            return;
        }
        String text = msg.getTextMsgContent();
        if (TextUtils.isEmpty(text)) {
            return;
        }
        if (!text.startsWith("【交易大厅】")) {
            return;
        }
        final String buyerUid = msg.getSenderId();
        if (TextUtils.isEmpty(buyerUid) || "0".equals(buyerUid)) {
            return;
        }
        // 避免频繁弹窗
        if (mTradeOrderTipShowing) {
            return;
        }
        mTradeOrderTipShowing = true;

        DialogUitl.showSimpleDialogDark(true, this, "有人在交易大厅下单了，点击去和买家沟通收款二维码", new DialogUitl.SimpleCallback() {
            @Override
            public void onConfirmClick(Dialog dialog, String content) {
                try {
                    dialog.dismiss();
                } catch (Exception ignore) {
                }
                mTradeOrderTipShowing = false;
                UserBean u = new UserBean();
                u.setId(buyerUid);
                u.setUserNiceName("买家" + buyerUid);
                ChatRoomActivity.forward(LiveAnchorActivity.this, u, false, false);
            }
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (!isChatRoom() && !mIsScreenRecord) {
            if (mNeedCloseLive && mLiveRoomViewHolder != null) {
                mLiveRoomViewHolder.anchorPause();
            }
            sendSystemMessage("主播离开一下，精彩不中断，不要走开哦",
                    "The anchor leaves for a while, the excitement will not be interrupted, don't go away");
        }
        mPaused = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isChatRoom() && !mIsScreenRecord && mPaused) {
            if (mLiveRoomViewHolder != null) {
                mLiveRoomViewHolder.anchorResume();
            }
            sendSystemMessage("主播回来了！", "The host is back!");
            CommonHttpUtil.checkTokenInvalid();
        }
        mPaused = false;
        mNeedCloseLive = true;
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onLoginInvalidEvent(LoginInvalidEvent e) {
        onAnchorInvalid();
    }

    /**
     * 直播间  主播登录失效
     */
    @Override
    public void onAnchorInvalid() {
        mLoginInvalid = true;
        super.onAnchorInvalid();
        endLive();
    }

    /**
     * 超管关闭直播间
     */
    @Override
    public void onSuperCloseLive() {
        mSuperCloseLive = true;
        super.onAnchorInvalid();
        endLive();
    }


    /**
     * 超管给直播间发过来的提示信息
     *
     * @param tip
     */
    private void showSuperAdminTipDialog(CharSequence tip) {
        SuperAdminTipDialogFragment fragment = new SuperAdminTipDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putCharSequence(Constants.TIP, tip);
        fragment.setArguments(bundle);
        fragment.show(getSupportFragmentManager(), "SuperAdminTipDialogFragment");
    }

    /**
     * 踢人
     */
    @Override
    public void onKick(String touid) {
        if (mLivePushViewHolder != null) {
            JSONObject obj = new JSONObject();
            obj.put("method", "kick");
            obj.put("touid", touid);
            mLivePushViewHolder.sendSeiMessage(obj.toJSONString());
        }
    }

    @Override
    public void goNewLiveAudience(String uid) {

    }

    @Override
    public void goNewLiveAudienceSameAnthor(String uid) {

    }

    /**
     * 直播间警告
     *
     * @param warningTip 警告提示语
     */
    @Override
    public void onLiveRoomWarning(String warningTip) {
        showSuperAdminTipDialog(warningTip);
    }

    @Override
    public void setIsAnchorOnline(boolean b) {
        mLiveChatRoomLinkMicViewHolder.setIsOnline(b);
    }

    @Override
    public void onVoiceRoomHandleApply2(String toUid, String toName, String toAvatar, int position, int usertype) {
        super.onVoiceRoomHandleApply2(toUid, toName, toAvatar, position, usertype);
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onGameWindowChangedEvent(GameWindowChangedEvent e) {
        if (mLiveRoomViewHolder != null) {
            mLiveRoomViewHolder.setOffsetY(e.getGameViewHeight());
        }
        if (mLiveAnchorViewHolder != null) {
            //mLiveAnchorViewHolder.setGameBtnVisible(e.isOpen());
        }
    }

    /**
     * 主播与主播连麦  主播收到其他主播发过来的连麦申请
     */
    @Override
    public void onLinkMicAnchorApply(UserBean u, String stream) {
        if (mLiveLinkMicAnchorPresenter != null) {
            mLiveLinkMicAnchorPresenter.onLinkMicAnchorApply(u, stream);
        }
    }

    /**
     * 主播与主播连麦  对方主播拒绝连麦的回调
     */
    @Override
    public void onLinkMicAnchorRefuse() {
        if (mLiveLinkMicAnchorPresenter != null) {
            mLiveLinkMicAnchorPresenter.onLinkMicAnchorRefuse();
        }
    }

    /**
     * 主播与主播连麦  对方主播无响应的回调
     */
    @Override
    public void onLinkMicAnchorNotResponse() {
        if (mLiveLinkMicAnchorPresenter != null) {
            mLiveLinkMicAnchorPresenter.onLinkMicNotResponse();
        }
    }

    /**
     * 主播与主播连麦  对方主播正在游戏
     */
    @Override
    public void onlinkMicPlayGaming() {
        if (mLiveLinkMicAnchorPresenter != null) {
            mLiveLinkMicAnchorPresenter.onlinkMicPlayGaming();
        }
    }


    /**
     * 主播与主播连麦  对方主播正在忙的回调
     */
    @Override
    public void onLinkMicAnchorBusy() {
        if (mLiveLinkMicAnchorPresenter != null) {
            mLiveLinkMicAnchorPresenter.onLinkMicAnchorBusy();
        }
    }

    /**
     * 发起主播连麦申请
     *
     * @param pkUid  对方主播的uid
     * @param stream 对方主播的stream
     */
    public void linkMicAnchorApply(final String pkUid, final String stream) {
        if (isBgmPlaying()) {
            DialogUitl.showSimpleDialog(mContext, WordUtil.getString(R.string.link_mic_close_bgm), new DialogUitl.SimpleCallback() {
                @Override
                public void onConfirmClick(Dialog dialog, String content) {
                    stopBgm();
                    checkLiveAnchorMic(pkUid, stream);
                }
            });
        } else {
            checkLiveAnchorMic(pkUid, stream);
        }
    }

    /**
     * 发起主播连麦申请
     *
     * @param pkUid  对方主播的uid
     * @param stream 对方主播的stream
     */
    private void checkLiveAnchorMic(final String pkUid, String stream) {
        LiveHttpUtil.livePkCheckLive(pkUid, stream, mStream, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    if (isTxSdK()) {
                        String playUrl = null;
                        JSONObject obj = JSON.parseObject(info[0]);
                        if (obj != null) {
                            String accUrl = obj.getString("pull");//自己主播的低延时流
                            if (!TextUtils.isEmpty(accUrl)) {
                                playUrl = accUrl;
                            }
                        }
                        if (mLiveLinkMicAnchorPresenter != null) {
                            mLiveLinkMicAnchorPresenter.applyLinkMicAnchor(pkUid, playUrl, mStream);
                        }
                    } else {
                        if (mLiveLinkMicAnchorPresenter != null) {
                            mLiveLinkMicAnchorPresenter.applyLinkMicAnchor(pkUid, null, mStream);
                        }
                    }
                } else {
                    ToastUtil.show(msg);
                }
            }
        });
    }

    /**
     * 设置连麦pk按钮是否可见
     */
    public void setPkBtnVisible(boolean visible) {
        if (mLiveAnchorViewHolder != null) {
            if (visible) {
                if (mLiveLinkMicAnchorPresenter.isLinkMic()) {
                    mLiveAnchorViewHolder.setPkBtnVisible(true);
                }
            } else {
                mLiveAnchorViewHolder.setPkBtnVisible(false);
            }
        }
    }

    /**
     * 发起主播连麦pk
     */
    public void applyLinkMicPk() {
        String pkUid = null;
        if (mLiveLinkMicAnchorPresenter != null) {
            pkUid = mLiveLinkMicAnchorPresenter.getPkUid();
        }
        if (!TextUtils.isEmpty(pkUid) && mLiveLinkMicPkPresenter != null) {
            mLiveLinkMicPkPresenter.applyLinkMicPk(pkUid, mStream);
        }
    }

    /**
     * 主播与主播PK  主播收到对方主播发过来的PK申请的回调
     *
     * @param u      对方主播的信息
     * @param stream 对方主播的stream
     */
    @Override
    public void onLinkMicPkApply(UserBean u, String stream) {
        if (mLiveLinkMicPkPresenter != null) {
            mLiveLinkMicPkPresenter.onLinkMicPkApply(u, stream);
        }
    }

    /**
     * 主播与主播PK  对方主播拒绝pk的回调
     */
    @Override
    public void onLinkMicPkRefuse() {
        if (mLiveLinkMicPkPresenter != null) {
            mLiveLinkMicPkPresenter.onLinkMicPkRefuse();
        }
    }

    /**
     * 主播与主播PK   对方主播正在忙的回调
     */
    @Override
    public void onLinkMicPkBusy() {
        if (mLiveLinkMicPkPresenter != null) {
            mLiveLinkMicPkPresenter.onLinkMicPkBusy();
        }
    }

    /**
     * 主播与主播PK   对方主播无响应的回调
     */
    @Override
    public void onLinkMicPkNotResponse() {
        if (mLiveLinkMicPkPresenter != null) {
            mLiveLinkMicPkPresenter.onLinkMicPkNotResponse();
        }
    }

    /**
     * 主播checkLive
     */
    public void checkLive() {
        if (mCheckLiveCallback == null) {
            mCheckLiveCallback = new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (code == 0 && info.length > 0) {
                        int status = JSON.parseObject(info[0]).getIntValue("status");
                        printLog(DateFormatUtil.getCurTimeString2() + " <=== " + mReqCount + "----status=" + status + "\n");
                        if (status == 0) {
                            NotCancelableDialog dialog = new NotCancelableDialog();
                            dialog.setContent(WordUtil.getString(R.string.live_anchor_error));
                            dialog.setActionListener(new NotCancelableDialog.ActionListener() {
                                @Override
                                public void onConfirmClick(Context context, DialogFragment dialog) {
                                    dialog.dismiss();
                                    release();
                                    superBackPressed();
                                }
                            });
                            dialog.show(getSupportFragmentManager(), "VersionUpdateDialog");
                        }
                    }
                }

            };
        }
        mReqCount++;
        printLog(DateFormatUtil.getCurTimeString2() + " ===> " + mReqCount + "\n");
        LiveHttpUtil.anchorCheckLive(mLiveUid, mStream, mCheckLiveCallback);
    }


    private void printLog(String content) {
        if (mLogFile == null) {
            File dir = new File(CommonAppConfig.LOG_PATH);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            mLogFile = new File(dir, DateFormatUtil.getCurTimeString2() + "_" + mLiveUid + "_" + mStream + ".txt");
        }
        LogUtil.print(mLogFile, content);
    }

    /**
     * 打开商品窗口
     */
    public void openGoodsWindow() {
        LiveShopDialogFragment fragment = new LiveShopDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putString(Constants.LIVE_UID, mLiveUid);
        fragment.setArguments(bundle);
        fragment.show(getSupportFragmentManager(), "LiveShopDialogFragment");
    }


    public void forwardAddGoods() {
        if (mLiveGoodsAddViewHolder == null) {
            mLiveGoodsAddViewHolder = new LiveGoodsAddViewHolder(mContext, mPageContainer);
            mLiveGoodsAddViewHolder.subscribeActivityLifeCycle();
            mLiveGoodsAddViewHolder.addToParent();
        }
        mLiveGoodsAddViewHolder.show();
    }

    /**
     * 添加代卖的平台商品
     */
    public void forwardAddPlatGoods() {
        if (mLivePlatGoodsAddViewHolder == null) {
            mLivePlatGoodsAddViewHolder = new LivePlatGoodsAddViewHolder(mContext, mPageContainer);
            mLivePlatGoodsAddViewHolder.subscribeActivityLifeCycle();
            mLivePlatGoodsAddViewHolder.addToParent();
        }
        mLivePlatGoodsAddViewHolder.show();
    }


    @Override
    protected boolean canBackPressed() {
        if (mLiveGoodsAddViewHolder != null && mLiveGoodsAddViewHolder.isShowed()) {
            mLiveGoodsAddViewHolder.hide();
            return false;
        }
        if (mLivePlatGoodsAddViewHolder != null && mLivePlatGoodsAddViewHolder.isShowed()) {
            mLivePlatGoodsAddViewHolder.hide();
            return false;
        }
        return super.canBackPressed();
    }

    /**
     * 显示道具礼物
     */
    public void showStickerGift(LiveReceiveGiftBean bean) {
        if (CommonAppConfig.getInstance().isMhBeautyEnable() && mLivePushViewHolder != null) {
            String stickerGiftId = bean.getStickerId();
            float playTime = bean.getPlayTime();
            if (!TextUtils.isEmpty(stickerGiftId) && playTime > 0) {
                mLivePushViewHolder.setLiveStickerGift(stickerGiftId, (long) (playTime * 1000));
            }
        }
    }


    /**
     * 发送展示直播间商品的消息
     */
    public void sendLiveGoodsShow(GoodsBean goodsBean) {
        SocketChatUtil.sendLiveGoodsShow(mSocketClient, goodsBean);
    }


    /**
     * 语音聊天室--主播打开控麦窗口
     */
    public void controlMic() {
        LiveVoiceControlFragment fragment = new LiveVoiceControlFragment();
        Bundle bundle = new Bundle();
        bundle.putString(Constants.LIVE_STREAM, mStream);
        fragment.setArguments(bundle);
        fragment.show(getSupportFragmentManager(), "LiveVoiceControlFragment");
    }


    /**
     * 语音聊天室--主播收到观众申请上麦
     */
    @Override
    public void onVoiceRoomApplyUpMic() {
        if (mLiveVoiceAnchorViewHolder != null) {
            mLiveVoiceAnchorViewHolder.setApplyUpMicTipShow(true);
        }
    }


    /**
     * 语音聊天室--主播同意或拒绝用户的上麦申请
     *
     * @param position 上麦的位置 从0开始 -1表示拒绝
     */
    public void handleMicUpApply(UserBean bean, int position) {
        SocketVoiceRoomUtil.handleMicUpApply(mSocketClient, bean, position);
    }

    public void handleMicUpApply2(UserBean bean, int position) {
        SocketVoiceRoomUtil.handleMicUpApply2(mSocketClient, bean, position);
    }

    /**
     * 语音聊天室--所有人收到某人下麦的消息
     *
     * @param uid 下麦的人的uid
     */
    @Override
    public void onVoiceRoomDownMic(String uid, int type) {
        if (mLiveChatRoomLinkMicViewHolder != null) {
            int position = mLiveChatRoomLinkMicViewHolder.getUserPosition(uid);
            if (position != -1) {
                mLiveChatRoomLinkMicViewHolder.onUserDownMic(position);
                if (isTxSdK()) {
                    mLiveChatRoomLinkMicViewHolder.stopPlay(position);//停止播放被下麦的人的流
                } else {
                    mLiveChatRoomLinkMicViewHolder.stopPlay(uid);//停止播放被下麦的人的流
                }
                EventBus.getDefault().post(new LiveVoiceMicStatusEvent(position, Constants.VOICE_CTRL_EMPTY));
                if (isTxSdK()) {
                    liveChatRoomAnchorMix();//重新混流
                }
            }
        }
        // 普通直播间左下角头像席位同步更新
        if (mLiveRoomViewHolder != null) {
            mLiveRoomViewHolder.onVoiceMicDown(uid);
        }
    }


    /**
     * 语音聊天室--主播控制麦位 闭麦开麦禁麦等
     *
     * @param uid      被操作人的uid
     * @param position 麦位
     * @param status   麦位的状态 -1 关麦；  0无人； 1开麦 ； 2 禁麦；
     */
    @Override
    public void onControlMicPosition(String uid, int position, int status) {
        super.onControlMicPosition(uid, position, status);
        EventBus.getDefault().post(new LiveVoiceMicStatusEvent(position, status));
        if (isChatRoomTypeVideo() && !TextUtils.isEmpty(uid) && uid.equals(CommonAppConfig.getInstance().getUid())) {//被操作人是自己
            if (status == Constants.VOICE_CTRL_OPEN) {
//                ToastUtil.show(R.string.a_056);
                if (mLiveChatRoomPushViewHolder != null) {
                    mLiveChatRoomPushViewHolder.setPushMute(false);
                }
            } else if (status == Constants.VOICE_CTRL_CLOSE) {
//                ToastUtil.show(R.string.a_055);
                if (mLiveChatRoomPushViewHolder != null) {
                    mLiveChatRoomPushViewHolder.setPushMute(true);
                }
            }
        }
    }


    /**
     * 语音聊天室--观众上麦后推流成功，把自己的播放地址广播给所有人
     *
     * @param uid        上麦观众的uid
     * @param pull       上麦观众的播流地址
     * @param userStream 上麦观众的流名，主播混流用
     */
    @Override
    public void onVoiceRoomPushSuccess(final String uid, String pull, final String userStream) {
        if (mLiveChatRoomLinkMicViewHolder != null) {
            // ZEGO 语音聊天室：麦上用户流由 LinkMicViewHolder 自己管理
            mLiveChatRoomLinkMicViewHolder.playAccStream(uid, "", userStream);
        }
    }

    /**
     * 语音直播间主播混流
     */
    private void liveChatRoomAnchorMix() {
        if (mLiveChatRoomLinkMicViewHolder != null) {
            List<LiveVoiceMixUserBean> userStreamList = mLiveChatRoomLinkMicViewHolder.getUserStreamForMix();
            if (mLiveChatRoomPushViewHolder != null) {
                if (isChatRoomTypeVideo()) {
                    mLiveChatRoomPushViewHolder.voiceRoomAnchorMixVideo(userStreamList);
                } else {
                    mLiveChatRoomPushViewHolder.voiceRoomAnchorMix(userStreamList);
                }
            }
        }
    }

    /**
     * 监听私信未读消息数变化事件
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onImUnReadCountEvent(ImUnReadCountEvent e) {
        ImUnReadCount unReadCount = ImMessageUtil.getInstance().getUnReadMsgCount();
        if (unReadCount != null) {
            String count = unReadCount.getLiveRoomUnReadCount();
            if (!TextUtils.isEmpty(count) && mLiveBottomViewHolder != null) {
                mLiveBottomViewHolder.setUnReadCount(count);
            }
        }
    }

    /**
     * 声网sdk--> 主播与其他主播开始连麦
     */
    public void startAgoraLinkMicAnchor(String pkUid, String pkStream) {
        if (mLivePushViewHolder != null) {
            mLivePushViewHolder.startAgoraLinkMicAnchor(mStream, pkUid, pkStream);
            JSONObject obj = new JSONObject();
            obj.put("method", "LiveConnect");
            obj.put("pkuid", pkUid);
            mLivePushViewHolder.sendSeiMessage(obj.toJSONString());
        }
    }

    /**
     * 声网sdk--> 主播与其他主播断开连麦
     */
    public void closeAgoraLinkMicAnchor() {
        if (mLivePushViewHolder != null) {
            mLivePushViewHolder.closeAgoraLinkMicAnchor();
            JSONObject obj = new JSONObject();
            obj.put("method", "LiveConnect");
            obj.put("pkuid", 0);
            mLivePushViewHolder.sendSeiMessage(obj.toJSONString());
        }
    }

    @Override
    public void onlinkMicRandomWaitSuccess() {
        if (mLiveRoomViewHolder != null) {
//            mLiveRoomViewHolder.showWaitRandomPk();
//            mLiveRoomViewHolder.setOnCancelPk(new View.OnClickListener() {
//                @Override
//                public void onClick(View view) {
//                    SocketLinkMicAnchorUtil.cancelRandomPk(mSocketClient);
//                }
//            });
        }
    }

    @Override
    public void hideMicRandomWait() {
        if (mLiveRoomViewHolder != null) {
//            mLiveRoomViewHolder.hideWaitRandomPk();
        }
    }

}
