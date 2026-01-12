package com.yunbao.live.activity;

import android.Manifest;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.drawable.ColorDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.PagerAdapter;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.opensource.svgaplayer.SVGAImageView;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.bean.GoodsBean;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.custom.MyViewPager;
import com.yunbao.common.dialog.FirstChargeDialogFragment;
import com.yunbao.common.dialog.NotLoginDialogFragment;
import com.yunbao.common.event.LoginInvalidEvent;
import com.yunbao.common.http.CommonHttpConsts;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.PermissionCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.FloatWindowHelper;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.PermissionUtil;
import com.yunbao.common.utils.RandomUtil;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.game.bean.GameParam;
import com.yunbao.game.event.GameWindowChangedEvent;
import com.yunbao.game.event.OpenGameChargeEvent;
import com.yunbao.game.util.GamePresenter;
import com.yunbao.live.R;
import com.yunbao.live.adapter.LiveRoomScrollAdapter;
import com.yunbao.live.bean.LiveAudienceFloatWindowData;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.live.bean.LiveGuardInfo;
import com.yunbao.live.bean.LiveUserGiftBean;
import com.yunbao.live.bean.LocalGiftBean;
import com.yunbao.live.bean.LiveVoiceLinkMicBean;
import com.yunbao.live.bean.VoiceRoomAccPullBean;
import com.yunbao.live.dialog.LiveFunctionDialogFragment;
import com.yunbao.live.dialog.LiveGoodsDialogFragment;
import com.yunbao.live.dialog.OneExchangeGiftConfirmFragment;
import com.yunbao.live.dialog.LiveVoiceFaceFragment;
import com.yunbao.live.event.LiveAudienceChatRoomExitEvent;
import com.yunbao.live.event.LiveRoomChangeEvent;
import com.yunbao.live.floatwindow.FloatWindowUtil;
import com.yunbao.live.http.LiveHttpConsts;
import com.yunbao.live.http.LiveHttpUtil;
import com.yunbao.live.interfaces.LiveFunctionClickListener;
import com.yunbao.live.interfaces.LivePushListener;
import com.yunbao.live.livegame.luckpan.dialog.LiveGameLuckpanDialog;
import com.yunbao.live.livegame.star.dialog.LiveGameStarDialog;
import com.yunbao.live.presenter.LiveLinkMicAnchorPresenter;
import com.yunbao.live.presenter.LiveLinkMicPkPresenter;
import com.yunbao.live.presenter.LiveLinkMicPresenter;
import com.yunbao.live.presenter.LiveRoomCheckLivePresenter;
import com.yunbao.live.presenter.UserHomeCheckLivePresenter;
import com.yunbao.live.socket.SocketChatUtil;
import com.yunbao.live.socket.SocketClient;
import com.yunbao.live.socket.SocketVoiceRoomUtil;
import com.yunbao.live.utils.LiveStorge;
import com.yunbao.live.views.AbsLiveChatRoomPlayViewHolder;
import com.yunbao.live.views.LiveAudienceViewHolder;
import com.yunbao.live.views.LiveChatRoomLinkZegoViewHolder;
import com.yunbao.live.views.LiveChatRoomLinkZegoViewHolder2;
import com.yunbao.live.views.LiveChatRoomPlayZegoViewHolder;
import com.yunbao.live.views.LiveEndViewHolder;
import com.yunbao.live.views.LivePlayZegoViewHolder;
import com.yunbao.live.views.LiveRoomPlayViewHolder;
import com.yunbao.live.views.LiveRoomViewHolder;
import com.yunbao.live.views.LiveVoiceAudienceViewHolder;
import com.yunbao.live.views.LiveChatRoomPlayUtil;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import im.zego.zegoexpress.ZegoExpressEngine;
import im.zego.zegoexpress.callback.IZegoEventHandler;
import im.zego.zegoexpress.constants.ZegoPlayerState;
import im.zego.zegoexpress.constants.ZegoPublisherState;
import im.zego.zegoexpress.constants.ZegoRoomStateChangedReason;
import im.zego.zegoexpress.constants.ZegoScenario;
import im.zego.zegoexpress.constants.ZegoStreamQualityLevel;
import im.zego.zegoexpress.constants.ZegoUpdateType;
import im.zego.zegoexpress.constants.ZegoVideoConfigPreset;
import im.zego.zegoexpress.entity.ZegoEngineProfile;
import im.zego.zegoexpress.entity.ZegoStream;
import im.zego.zegoexpress.entity.ZegoUser;
import im.zego.zegoexpress.entity.ZegoVideoConfig;

/**
 * Created by cxf on 2018/10/10.
 */

public class LiveAudienceActivity extends LiveActivity implements LiveFunctionClickListener, View.OnClickListener {

    private static final String TAG = "LiveAudienceActivity";
    private int shenlongSwitch;
    private int shenlongCurrent;
    private int shenlongTotal;
    private String shenlong_type;
    public ZegoExpressEngine engine;
    public Map<Integer, LocalGiftBean> mapGitfRecord;
    //智勇三张游戏开关
    private int mGameZyszSwitch;
    //幸运转盘游戏开关
    private int mGameZpSwitch;
    private LiveChatRoomLinkZegoViewHolder liveChatRoomLinkMicAgoraVh;

    public static void forward(Context context, LiveBean liveBean, int liveType, int liveTypeVal, String key, int position, int liveSdk, boolean isChatRoom, int chatRoomType) {
        Intent intent = new Intent(context, LiveAudienceActivity.class);
        intent.putExtra(Constants.LIVE_BEAN, liveBean);
        intent.putExtra(Constants.LIVE_TYPE, liveType);
        intent.putExtra(Constants.LIVE_TYPE_VAL, liveTypeVal);
        intent.putExtra(Constants.LIVE_KEY, key);
        intent.putExtra(Constants.LIVE_POSITION, position);
        intent.putExtra(Constants.LIVE_SDK, liveSdk);
        intent.putExtra(Constants.IS_CHAT_ROOM, isChatRoom);
        intent.putExtra(Constants.CHAT_ROOM_TYPE, chatRoomType);
        ((FragmentActivity) context).startActivityForResult(intent, 0);
    }

    private boolean mUseScroll = true;
    private String mKey;
    private int mPosition;
    private RecyclerView mRecyclerView;
    private LiveRoomScrollAdapter mRoomScrollAdapter;
    private View mMainContentView;
    private MyViewPager mViewPager;
    private View mFirstPage;
    private ViewGroup mSecondPage;//默认显示第二页
    private FrameLayout mContainerWrap;
    private LiveRoomPlayViewHolder mLivePlayViewHolder;
    private LiveAudienceViewHolder mLiveAudienceViewHolder;
    private LiveVoiceAudienceViewHolder mLiveVoiceAudienceViewHolder;
    private boolean mEnd;
    private boolean mCoinNotEnough;//余额不足
    private LiveRoomCheckLivePresenter mCheckLivePresenter;
    private boolean mLighted;
    private AbsLiveChatRoomPlayViewHolder mLiveChatRoomPlayViewHolder;
    private TextView mNameFirst;
    private View mBtnFollowFirst;
    private View mGroupFirst;
    private int mLastViewPagerIndex;
    private View mBtnLandscape;
    private Handler mLandscapeHandler;
    private boolean mLuckPanSwitch;
    private boolean mGameStarEnable;//星球探宝游戏开关 0 关  1 开
    private boolean mGameLuckPanEnable;//幸运大转盘游戏开关  0 关  1  开
    private String mAgoraToken;
    public volatile Map<Integer, LocalGiftBean> mapGiftRecord;

    @Override
    protected void getIntentParams() {
        Intent intent = getIntent();
        mIsChatRoom = intent.getBooleanExtra(Constants.IS_CHAT_ROOM, false);
        setChatRoomType(intent.getIntExtra(Constants.CHAT_ROOM_TYPE, Constants.CHAT_ROOM_TYPE_VOICE));
        mLiveSDK = intent.getIntExtra(Constants.LIVE_SDK, Constants.LIVE_SDK_TX);
        mKey = intent.getStringExtra(Constants.LIVE_KEY);
        if (TextUtils.isEmpty(mKey)) {
            mUseScroll = false;
        }
        mPosition = intent.getIntExtra(Constants.LIVE_POSITION, 0);
        mLiveType = intent.getIntExtra(Constants.LIVE_TYPE, Constants.LIVE_TYPE_NORMAL);
        mLiveTypeVal = intent.getIntExtra(Constants.LIVE_TYPE_VAL, 0);
        mLiveBean = intent.getParcelableExtra(Constants.LIVE_BEAN);
    }

    private boolean isUseScroll() {
        return mUseScroll && CommonAppConfig.LIVE_ROOM_SCROLL;
    }

    @Override
    public <T extends View> T findViewById(@IdRes int id) {
        if (isUseScroll()) {
            if (mMainContentView != null) {
                return mMainContentView.findViewById(id);
            }
        }
        return super.findViewById(id);
    }

    @Override
    protected int getLayoutId() {
        if (isUseScroll()) {
            return R.layout.activity_live_audience_2;
        }
        return R.layout.activity_live_audience;
    }

    public void setScrollFrozen(boolean frozen) {
        if (isUseScroll() && mRecyclerView != null) {
            mRecyclerView.setLayoutFrozen(frozen);
        }
    }

    @Override
    protected void main() {
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        if (isUseScroll()) {
            mRecyclerView = super.findViewById(R.id.recyclerView);
            mRecyclerView.setHasFixedSize(true);
            mRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
            mMainContentView = LayoutInflater.from(mContext).inflate(R.layout.activity_live_audience, null, false);
        }
        super.main();
        if (isChatRoom()) {
            // 已移除腾讯相关：聊天室统一走 ZEGO
            LiveChatRoomPlayZegoViewHolder liveChatRoomPlayAgoraVh = new LiveChatRoomPlayZegoViewHolder(mContext, findViewById(R.id.play_container));
            liveChatRoomLinkMicAgoraVh = new LiveChatRoomLinkZegoViewHolder(mContext, liveChatRoomPlayAgoraVh.getContainer());
            liveChatRoomPlayAgoraVh.setLiveChatRoomLinkMicAgoraVh(liveChatRoomLinkMicAgoraVh);
            UserBean anchorInfo = new UserBean();
            anchorInfo.setId(mLiveUid);
            anchorInfo.setUserNiceName(mLiveBean.getUserNiceName());
            anchorInfo.setAvatar(mLiveBean.getAvatar());
            liveChatRoomLinkMicAgoraVh.setAnchor(false);
            liveChatRoomLinkMicAgoraVh.setChatRoomType(mChatRoomType, anchorInfo);
            liveChatRoomLinkMicAgoraVh.addToParent();
            liveChatRoomLinkMicAgoraVh.subscribeActivityLifeCycle();
            liveChatRoomLinkMicAgoraVh.setLiveBean(mLiveBean);
            mLiveChatRoomPlayViewHolder = liveChatRoomPlayAgoraVh;
            mLiveChatRoomLinkMicViewHolder = liveChatRoomLinkMicAgoraVh;
            mLivePlayViewHolder = liveChatRoomPlayAgoraVh;
        } else {
            // 已移除腾讯相关：普通直播统一走 ZEGO
            mLivePlayViewHolder = new LivePlayZegoViewHolder(mContext, findViewById(R.id.play_container));
                //声网   mLiveChatRoomLinkMicViewHolder2 = new LiveChatRoomLinkMicAgoraViewHolder2(mContext, (ViewGroup) findViewById(R.id.page_container));
                //声网   UserBean anchorInfo = new UserBean();
                //声网   anchorInfo.setId(mLiveUid);
                //声网   anchorInfo.setUserNiceName(mLiveBean.getUserNiceName());
                //声网   anchorInfo.setAvatar(mLiveBean.getAvatar());
                //声网   mLiveChatRoomLinkMicViewHolder2.setAnchor(false);
                //声网   mLiveChatRoomLinkMicViewHolder2.setChatRoomType(mChatRoomType, anchorInfo);
                //声网   mLiveChatRoomLinkMicViewHolder2.addToParent();
                //声网   mLiveChatRoomLinkMicViewHolder2.subscribeActivityLifeCycle();
                //声网   mLiveChatRoomLinkMicViewHolder2.setLiveBean(mLiveBean);
                ZegoEngineProfile profile = new ZegoEngineProfile();
                // 请通过官网注册获取，格式为：1234567890L
                profile.appID = com.yunbao.common.Constants.ZEGO_ID;
                //请通过官网注册获取，格式为："0123456789012345678901234567890123456789012345678901234567890123"（共64个字符）
                profile.appSign = com.yunbao.common.Constants.ZEGO_SIGN ;
                profile.scenario = ZegoScenario.DEFAULT;  // 通用场景接入
                profile.application = CommonAppContext.getInstance();
                engine = ZegoExpressEngine.createEngine(profile, null);

                ZegoVideoConfig videoConfig = new ZegoVideoConfig(ZegoVideoConfigPreset.PRESET_720P);
                ZegoExpressEngine.getEngine().setVideoConfig(videoConfig);

                engine.setEventHandler(new IZegoEventHandler() {
                    @Override
                    // 房间内其他用户推流/停止推流时，我们会在这里收到相应用户的音视频流增减的通知
                    public void onRoomStreamUpdate(String roomID, ZegoUpdateType updateType, ArrayList<ZegoStream> streamList, org.json.JSONObject extendedData) {
                        super.onRoomStreamUpdate(roomID, updateType, streamList, extendedData);
                        //当 updateType 为 ZegoUpdateType.ADD 时，代表有音视频流新增，此时我们可以调用 startPlayingStream 接口拉取播放该音视频流
                        if (updateType == ZegoUpdateType.ADD) {
                            if (((LivePlayZegoViewHolder)mLivePlayViewHolder).alUserStream == null) {
                                ((LivePlayZegoViewHolder)mLivePlayViewHolder).alUserStream = new ArrayList<>();
                            }
                            String myUid = CommonAppConfig.getInstance().getUserBean().getId();
                            for (int i = 0; i < streamList.size(); i++) {
                                if (!((LivePlayZegoViewHolder)mLivePlayViewHolder).alUserStream.contains(streamList.get(i))) {
                                    //如果不是自己 判断是音频还是视频
                                    String userID = streamList.get(i).user.userID;
                                    if (!userID.equals(myUid + com.yunbao.common.Constants.LIVE_ANCHOR) && !userID.contains(com.yunbao.common.Constants.LIVE_ANCHOR)&&!userID.contains(myUid)) {
                                        ((LivePlayZegoViewHolder)mLivePlayViewHolder).alUserStream.add(streamList.get(i));
                                        //是普通观众申请连麦 加入全部用户列表
                                        ZegoStream stream = streamList.get(i);
                                        String playStreamID = stream.streamID;
                                        // 如下 remoteUserView 为 UI 界面上的 TextureView.这里为了使示例代码更加简洁，我们只拉取新增的音视频流列表中第的第一条流，在实际的业务中，建议开发者循环遍历 streamList ，拉取每一条音视频流

                                        engine.startPlayingStream(playStreamID);
                                    }
                                }
                            }

                            // 开始拉流，设置远端拉流渲染视图，视图模式采用 SDK 默认的模式，等比缩放填充整个 View

                        } else if (updateType == ZegoUpdateType.DELETE) {
                            for (int i = 0; i < ((LivePlayZegoViewHolder)mLivePlayViewHolder).alUserStream.size(); i++) {
                                if (!streamList.contains(((LivePlayZegoViewHolder)mLivePlayViewHolder).alUserStream.get(i))) {

                                    ZegoStream zegoStream = ((LivePlayZegoViewHolder)mLivePlayViewHolder).alUserStream.get(i);
                                    String playStreamID = zegoStream.streamID;
                                    engine.stopPlayingStream(playStreamID);
                                    ((LivePlayZegoViewHolder)mLivePlayViewHolder).alUserStream.remove(i);
                                }
                            }
                        }
                    }

                    //同一房间内的其他用户进出房间时，您可通过此回调收到通知。回调中的参数 ZegoUpdateType 为 ZegoUpdateType.ADD 时，表示有用户进入了房间；ZegoUpdateType 为 ZegoUpdateType.DELETE 时，表示有用户退出了房间。
                    // 只有在登录房间 loginRoom 时传的配置 ZegoRoomConfig 中的 isUserStatusNotify 参数为 true 时，用户才能收到房间内其他用户的回调。
                    // 房间人数大于 500 人的情况下 onRoomUserUpdate 回调不保证有效。若业务场景存在房间人数大于 500 的情况，请联系 ZEGO 技术支持。
                    @Override
                    public void onRoomUserUpdate(String roomID, ZegoUpdateType updateType, ArrayList<ZegoUser> userList) {
                        super.onRoomUserUpdate(roomID, updateType, userList);
                        // 您可以在回调中根据用户的进出/退出情况，处理对应的业务逻辑
                        if (updateType == ZegoUpdateType.ADD) {
                            for (ZegoUser user : userList) {
                                String text = user.userID + "进入了房间";

                            }
                        } else if (updateType == ZegoUpdateType.DELETE) {
                            for (ZegoUser user : userList) {
                                String text = user.userID + "退出了房间";
                            }
                        }
                    }

                    // 房间连接状态改变
                    @Override
                    public void onRoomStateChanged(String roomID, ZegoRoomStateChangedReason reason, int i, org.json.JSONObject jsonObject) {
                        super.onRoomStateChanged(roomID, reason, i, jsonObject);
                        if(reason == ZegoRoomStateChangedReason.LOGINING) {
                            if (((LivePlayZegoViewHolder)mLivePlayViewHolder).alUserStream!=null){
                                ((LivePlayZegoViewHolder)mLivePlayViewHolder).alUserStream.clear();
                            }
                            // 正在登录房间。当调用 [loginRoom] 登录房间或 [switchRoom] 切换到目标房间时，进入该状态，表示正在请求连接服务器。通常通过该状态进行应用界面的展示。
                        } else if(reason == ZegoRoomStateChangedReason.LOGINED) {
                            try {
                                mLivePlayViewHolder.hideCover();
                            } catch (Exception e){
                                LogUtil.e(e.getMessage());
                            }
                            //登录房间成功。当登录房间或切换房间成功后，进入该状态，表示登录房间已经成功，用户可以正常收到房间内的其他用户和所有流信息增删的回调通知。
                            //只有当房间状态是登录成功或重连成功时，推流（startPublishingStream）、拉流（startPlayingStream）才能正常收发音视频
                        } else if(reason == ZegoRoomStateChangedReason.LOGIN_FAILED) {
                            //登录房间失败。当登录房间或切换房间失败后，进入该状态，表示登录房间或切换房间已经失败，例如 AppID 或 Token 不正确等。
                        } else if(reason == ZegoRoomStateChangedReason.RECONNECTING) {
                            //房间连接临时中断。如果因为网络质量不佳产生的中断，SDK 会进行内部重试。
                        } else if(reason == ZegoRoomStateChangedReason.RECONNECTED) {
                            //房间重新连接成功。如果因为网络质量不佳产生的中断，SDK 会进行内部重试，重连成功后进入该状态。
                        } else if(reason == ZegoRoomStateChangedReason.RECONNECT_FAILED) {
                            //房间重新连接失败。如果因为网络质量不佳产生的中断，SDK 会进行内部重试，重连失败后进入该状态。
                        } else if(reason == ZegoRoomStateChangedReason.KICK_OUT) {
                            if ( LiveChatRoomPlayUtil.getInstance().isKeepAlive()) {
                                FloatWindowUtil.getInstance().release();
                            }
                            //被服务器踢出房间。例如有相同用户名在其他地方登录房间导致本端被踢出房间，会进入该状态。
                        } else if(reason == ZegoRoomStateChangedReason.LOGOUT) {
                            if ( LiveChatRoomPlayUtil.getInstance().isKeepAlive()) {
                                FloatWindowUtil.getInstance().release();
                            }
                            //登出房间成功。没有登录房间前默认为该状态，当调用 [logoutRoom] 登出房间成功或 [switchRoom] 内部登出当前房间成功后，进入该状态。
                        } else if(reason == ZegoRoomStateChangedReason.LOGOUT_FAILED) {
                            //登出房间失败。当调用 [logoutRoom] 登出房间失败或 [switchRoom] 内部登出当前房间失败后，进入该状态。
                        }
                    }

                    //用户推送音视频流的状态通知
                    //用户推送音视频流的状态发生变更时，会收到该回调。如果网络中断导致推流异常，SDK 在重试推流的同时也会通知状态变化。
                    @Override
                    public void onPublisherStateUpdate(String streamID, ZegoPublisherState state, int errorCode, org.json.JSONObject extendedData) {
                        super.onPublisherStateUpdate(streamID, state, errorCode, extendedData);
                        if (errorCode != 0) {
                            //推流状态出错
                        }
                        if (state == ZegoPublisherState.PUBLISHING) {
                            //正在推流中
                            if (((LiveChatRoomLinkZegoViewHolder2)mLiveChatRoomLinkMicViewHolder3).mLivePushListener != null) {
                                ((LiveChatRoomLinkZegoViewHolder2)mLiveChatRoomLinkMicViewHolder3).mLivePushListener.onPushStart();
                            }
                        } else if (state == ZegoPublisherState.NO_PUBLISH){
                            //未推流
                        } else if (state == ZegoPublisherState.PUBLISH_REQUESTING){
                            //正在请求推流中
                        }
                    }
                    //用户拉取音视频流的状态通知
                    //用户拉取音视频流的状态发生变更时，会收到该回调。如果网络中断导致拉流异常，SDK 会自动进行重试。
                    @Override
                    public void onPlayerStateUpdate(String streamID, ZegoPlayerState state, int errorCode, org.json.JSONObject extendedData) {
                        super.onPlayerStateUpdate(streamID, state, errorCode, extendedData);
                        if (errorCode != 0) {
                            //拉流状态出错
                        }
                        if (state == ZegoPlayerState.PLAYING) {
                            //正在拉流中
                        } else if (state == ZegoPlayerState.NO_PLAY){
                            //未拉流
                        } else if (state == ZegoPlayerState.PLAY_REQUESTING){
                            //正在请求拉流中
                        }
                    }

                    @Override
                    public void onNetworkQuality(String userID, ZegoStreamQualityLevel zegoStreamQualityLevel, ZegoStreamQualityLevel zegoStreamQualityLevel1) {
                        super.onNetworkQuality(userID, zegoStreamQualityLevel, zegoStreamQualityLevel1);
                        if (userID == null) {
                            // 代表本地用户（我）的网络质量
                            //("我的上行网络质量是 %lu", (unsigned long)upstreamQuality);
                            //("我的下行网络质量是 %lu", (unsigned long)downstreamQuality);
                        } else {
                            //代表房间内其他用户的网络质量
                            //("用户 %s 的上行网络质量是 %lu", userID, (unsigned long)upstreamQuality);
                            //("用户 %s 的下行网络质量是 %lu", userID, (unsigned long)downstreamQuality);
                        }
                    }
                });
            //设置同一个engine
            ((LivePlayZegoViewHolder)mLivePlayViewHolder).setEngine(engine);

            mLiveChatRoomLinkMicViewHolder3 = new LiveChatRoomLinkZegoViewHolder2(mContext, (ViewGroup) findViewById(R.id.page_container));
            ((LiveChatRoomLinkZegoViewHolder2) mLiveChatRoomLinkMicViewHolder3).setEngine(engine);
            UserBean anchorInfo = new UserBean();
            anchorInfo.setId(mLiveUid);
            anchorInfo.setUserNiceName(mLiveBean.getUserNiceName());
            anchorInfo.setAvatar(mLiveBean.getAvatar());
            mLiveChatRoomLinkMicViewHolder3.setAnchor(false);
            mLiveChatRoomLinkMicViewHolder3.setChatRoomType(mChatRoomType, anchorInfo);
            mLiveChatRoomLinkMicViewHolder3.addToParent();
            mLiveChatRoomLinkMicViewHolder3.subscribeActivityLifeCycle();
            mLiveChatRoomLinkMicViewHolder3.setLiveBean(mLiveBean);
        }

        mLivePlayViewHolder.addToParent();
        mLivePlayViewHolder.subscribeActivityLifeCycle();
        mViewPager = findViewById(R.id.viewPager);
        if (isChatRoom()) {
            mFirstPage = new View(mContext);
            mFirstPage.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            mFirstPage = LayoutInflater.from(mContext).inflate(R.layout.view_audience_page_first, mViewPager, false);
            mNameFirst = mFirstPage.findViewById(R.id.name_first);
            mBtnFollowFirst = mFirstPage.findViewById(R.id.btn_follow_first);
            mBtnFollowFirst.setOnClickListener(this);
            mGroupFirst = mFirstPage.findViewById(R.id.group_first);
            mFirstPage.findViewById(R.id.btn_back_first).setOnClickListener(this);
            mFirstPage.findViewById(R.id.root_first_page).setOnClickListener(this);
        }
        mSecondPage = (ViewGroup) LayoutInflater.from(mContext).inflate(R.layout.view_audience_page, mViewPager, false);
        mContainerWrap = mSecondPage.findViewById(R.id.container_wrap);
        mContainer = mSecondPage.findViewById(R.id.container);
        mLiveRoomViewHolder = new LiveRoomViewHolder(
                mContext, mContainer,
                mSecondPage.findViewById(R.id.gift_gif),
                mSecondPage.findViewById(R.id.gift_svga),
                mContainerWrap
        );
        mLiveRoomViewHolder.addToParent();
        mLiveRoomViewHolder.subscribeActivityLifeCycle();
        mBtnLandscape = findViewById(R.id.btn_landscape);
        mBtnLandscape.setOnClickListener(this);

        if (!isChatRoom()) {
            mLiveAudienceViewHolder = new LiveAudienceViewHolder(mContext, mContainer);
            mLiveAudienceViewHolder.addToParent();
//            mLiveAudienceViewHolder.setUnReadCount(getImUnReadCount());
            mLiveBottomViewHolder = mLiveAudienceViewHolder;

            mLiveLinkMicPresenter = new LiveLinkMicPresenter(mContext, mLivePlayViewHolder, false, mLiveSDK, mLiveAudienceViewHolder.getContentView());
            mLiveLinkMicAnchorPresenter = new LiveLinkMicAnchorPresenter(mContext, mLivePlayViewHolder, false, mLiveSDK, findViewById(R.id.root_live_audience));
            mLiveLinkMicPkPresenter = new LiveLinkMicPkPresenter(mContext, mLivePlayViewHolder, false, null);
        } else {
            mViewPager.setCanScroll(false);
            mLiveVoiceAudienceViewHolder = new LiveVoiceAudienceViewHolder(mContext, mContainer);
            mLiveVoiceAudienceViewHolder.addToParent();
//            mLiveVoiceAudienceViewHolder.setUnReadCount(getImUnReadCount());
            mLiveBottomViewHolder = mLiveVoiceAudienceViewHolder;
        }
        mViewPager.setAdapter(new PagerAdapter() {

            @Override
            public int getCount() {
                return 2;
            }

            @Override
            public boolean isViewFromObject(@NonNull View view, @NonNull Object object) {
                return view == object;
            }

            @NonNull
            @Override
            public Object instantiateItem(@NonNull ViewGroup container, int position) {
                if (position == 0) {
                    container.addView(mFirstPage);
                    return mFirstPage;
                } else {
                    container.addView(mSecondPage);
                    return mSecondPage;
                }
            }

            @Override
            public void destroyItem(@NonNull ViewGroup container, int position, @NonNull Object object) {
            }
        });
        mViewPager.setCurrentItem(1);

        if (isUseScroll()) {
            List<LiveBean> list = LiveStorge.getInstance().get(mKey);
            mRoomScrollAdapter = new LiveRoomScrollAdapter(mContext, list, mPosition);
            mRoomScrollAdapter.setActionListener(new LiveRoomScrollAdapter.ActionListener() {
                @Override
                public void onPageSelected(LiveBean liveBean, ViewGroup container, boolean first) {
//                    L.e(TAG, "onPageSelected----->" + liveBean);
                    if (mMainContentView != null && container != null) {
                        ViewParent parent = mMainContentView.getParent();
                        if (parent != null) {
                            ViewGroup viewGroup = (ViewGroup) parent;
                            if (viewGroup != container) {
                                viewGroup.removeView(mMainContentView);
                                container.addView(mMainContentView);
                            }
                        } else {
                            container.addView(mMainContentView);
                        }
                    }
                    if (!first) {
                        checkLive(liveBean);
                    }
                }

                @Override
                public void onPageOutWindow(String liveUid) {
//                    L.e(TAG, "onPageOutWindow----->" + liveUid);
                    if (TextUtils.isEmpty(mLiveUid) || mLiveUid.equals(liveUid)) {
                        LiveHttpUtil.cancel(LiveHttpConsts.CHECK_LIVE);
                        LiveHttpUtil.cancel(LiveHttpConsts.ENTER_ROOM);
                        LiveHttpUtil.cancel(LiveHttpConsts.ROOM_CHARGE);
                        clearRoomData();
                    }
                }

                @Override
                public void onPageInWindow(String liveThumb) {
//                    L.e(TAG, "onPageInWindow----->");
                }
            });
            mRecyclerView.setAdapter(mRoomScrollAdapter);
        }
        setLiveRoomData(mLiveBean);
        enterRoom();
    }


    public void scrollNextPosition() {
        if (mRoomScrollAdapter != null) {
            mRoomScrollAdapter.scrollNextPosition();
        }
    }


    private void setLiveRoomData(LiveBean liveBean) {
        mLiveBean = liveBean;
        mLiveUid = liveBean.getUid();
        mStream = liveBean.getStream();
        // 记录直播间上下文：用于打开独立游戏系统/H5时自动带 roomId/anchorUid 做归因
        CommonAppConfig.getInstance().setLiveContext(mLiveUid, mStream);
        mLiveRoomViewHolder.setAvatar(liveBean.getAvatar());
        mLiveRoomViewHolder.setAnchorLevel(liveBean.getLevelAnchor());
        mLiveRoomViewHolder.setName(liveBean.getUserNiceName());
        if (mNameFirst != null) {
            mNameFirst.setText(liveBean.getUserNiceName());
        }
        mLiveRoomViewHolder.setRoomNum(liveBean.getLiangNameTip());
        mLiveRoomViewHolder.setTitle(liveBean.getTitle());
        if (!isChatRoom()) {
            mLivePlayViewHolder.setCover(liveBean.getThumb());
            if (mLiveLinkMicPkPresenter != null) {
                mLiveLinkMicPkPresenter.setLiveUid(mLiveUid);
            }
            if (mLiveLinkMicPresenter != null) {
                mLiveLinkMicPresenter.setLiveUid(mLiveUid);
            }
            mLiveAudienceViewHolder.setLiveInfo(mLiveUid, mStream);
            mLiveAudienceViewHolder.setShopOpen(liveBean.getIsshop() == 1);
        }
    }

    private void clearRoomData() {
        if (mSocketClient != null) {
            mSocketClient.disConnect();
        }
        mSocketClient = null;
        // 清理直播间上下文
        CommonAppConfig.getInstance().clearLiveContext();
        if (mLivePlayViewHolder != null) {
            mLivePlayViewHolder.stopPlay();
        }
        if (mLiveRoomViewHolder != null) {
            mLiveRoomViewHolder.clearData();
        }
        if (mGamePresenter != null) {
            mGamePresenter.clearGame();
        }
        if (mLiveEndViewHolder != null) {
            mLiveEndViewHolder.removeFromParent();
        }
        if (mLiveLinkMicPresenter != null) {
            mLiveLinkMicPresenter.clearData();
        }
        if (mLiveLinkMicAnchorPresenter != null) {
            mLiveLinkMicAnchorPresenter.clearData();
        }
        if (mLiveLinkMicPkPresenter != null) {
            mLiveLinkMicPkPresenter.clearData();
        }
        setPkBgVisible(false);
        mLighted = false;
        if (mLandscapeHandler != null) {
            mLandscapeHandler.removeCallbacksAndMessages(null);
        }
        if (mBtnLandscape != null && mBtnLandscape.getVisibility() == View.VISIBLE) {
            mBtnLandscape.setVisibility(View.INVISIBLE);
        }
    }

    public void goNewLiveAudience(String uid) {
        if (uid.equals(mLiveUid)){
            return;
        }
        DialogUitl.showSimpleDialogDark(false, mContext, "是否进入该主播直播间?", new DialogUitl.SimpleCallback2() {
            @Override
            public void onCancelClick() {

            }

            @Override
            public void onConfirmClick(Dialog dialog, String content) {
                LiveHttpUtil.getLiveInfo(uid, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0 && info.length > 0) {
                            LiveBean liveBean = JSON.parseObject(info[0], LiveBean.class);

                            UserHomeCheckLivePresenter mCheckLivePresenter = new UserHomeCheckLivePresenter(mContext, new UserHomeCheckLivePresenter.ActionListener() {
                                @Override
                                public void onLiveRoomChanged(LiveBean liveBean, int liveType, int liveTypeVal, int liveSdk, boolean isChatRoom, int chatRoomType) {
                                    if (liveBean == null) {
                                        return;
                                    }
                                    if (!FloatWindowHelper.checkVoice(true)) {
                                        return;
                                    }
                                    clearRoomData();
                                    endPlay();
                                    // EventBus.getDefault().post(new LiveRoomChangeEvent(liveBean, liveType, liveTypeVal));
                                    LiveAudienceActivity.forward(LiveAudienceActivity.this, liveBean, liveType, liveTypeVal, "", 0, liveSdk, isChatRoom, chatRoomType);
                                    new Handler().postDelayed(new Runnable() {
                                        @Override
                                        public void run() {
                                            finish();
                                        }
                                    },500);

                                }
                            });
                            mCheckLivePresenter.checkLive(liveBean);
                        }
                    }
                });
            }
        });
    }

    @Override
    public void goNewLiveAudienceSameAnthor(String uid) {

    }

    @Override
    public void onlinkMicRandomWaitSuccess() {

    }

    @Override
    public void hideMicRandomWait() {

    }

    private void checkLive(LiveBean bean) {
        if (mCheckLivePresenter == null) {
            mCheckLivePresenter = new LiveRoomCheckLivePresenter(mContext, new LiveRoomCheckLivePresenter.ActionListener() {
                @Override
                public void onLiveRoomChanged(LiveBean liveBean, int liveType, int liveTypeVal, int liveSdk) {
                    if (liveBean == null) {
                        return;
                    }
                    setLiveRoomData(liveBean);
                    mLiveType = liveType;
                    mLiveTypeVal = liveTypeVal;
                    if (mRoomScrollAdapter != null) {
                        mRoomScrollAdapter.hideCover();
                    }
                    enterRoom();
                }
            });
        }
        mCheckLivePresenter.checkLive(bean);
    }


    private void enterRoom() {
        LiveHttpUtil.enterRoom(mLiveUid, mStream, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    String pull = obj.getString("pull");
                    if (mLiveBean != null) {
                        mLiveBean.setPull(pull);
                    }
                    if (liveChatRoomLinkMicAgoraVh != null) {
                        int bg_show_type = obj.getInteger("bg_show_type");
                        if (bg_show_type == 0) {
                            String bg_pic = obj.getString("bg_pic");
                            liveChatRoomLinkMicAgoraVh.playBG(true, bg_pic);
                        } else {
                            String bg_video = obj.getString("bg_video");
                            liveChatRoomLinkMicAgoraVh.playBG(false, bg_video);
                        }
                    }
                    mDanmuPrice = obj.getString("barrage_fee");
                    mSocketUserType = obj.getIntValue("usertype");
                    mChatLevel = obj.getIntValue("speak_limit");
                    mDanMuLevel = obj.getIntValue("barrage_limit");
                    if (mLiveRoomViewHolder != null) {
                        mLiveRoomViewHolder.setLiveInfo(mLiveUid, mStream, obj.getIntValue("userlist_time") * 1000);
                        // 左上角展示：今日云票（北京时间00:00起）
                        mLiveRoomViewHolder.setTodayVotes(obj.getString("today_votes"), obj.getString("votestotal"));
                        showFollow(obj.getIntValue("isattention"));
                        List<LiveUserGiftBean> list = JSON.parseArray(obj.getString("userlists"), LiveUserGiftBean.class);
                        mLiveRoomViewHolder.setUserList(list);
                        mLiveRoomViewHolder.setUserNum(obj.getIntValue("nums"));
                        mLiveRoomViewHolder.startRefreshUserList();
                        if (mLiveType == Constants.LIVE_TYPE_TIME) {//计时收费
                            mLiveRoomViewHolder.startRequestTimeCharge();
                        }
                        //神龙显示隐藏
                        shenlongSwitch = obj.getIntValue("shenlong_switch");
                        shenlongCurrent = obj.getIntValue("shenlong_present");
                        shenlongTotal = obj.getIntValue("shenlong_running");
                        shenlong_type = obj.getString("shenlong_type");
                        mLiveRoomViewHolder.showShenLong(shenlongSwitch, shenlongCurrent, shenlongTotal, 0, shenlong_type);
                    }
                    //连接socket
                    mSocketClient = new SocketClient(obj.getString("chatserver"), LiveAudienceActivity.this);
                    mSocketClient.connect(mLiveUid, mStream);
                    //守护相关
                    mLiveGuardInfo = new LiveGuardInfo();
                    int guardNum = obj.getIntValue("guard_nums");
                    mLiveGuardInfo.setGuardNum(guardNum);
                    JSONObject guardObj = obj.getJSONObject("guard");
                    if (guardObj != null) {
                        mLiveGuardInfo.setMyGuardType(guardObj.getIntValue("type"));
                        mLiveGuardInfo.setMyGuardEndTime(guardObj.getString("endtime"));
                    }
                    if (mLiveRoomViewHolder != null) {
                        mLiveRoomViewHolder.setGuardNum(guardNum);
                        //红包相关
                        mLiveRoomViewHolder.setRedPackBtnVisible(obj.getIntValue("isred") == 1);
                    }
                    int dailytask_switch = obj.getIntValue("dailytask_switch");
                    mTaskSwitch = dailytask_switch == 1;
                    //是否显示转盘
                    boolean showPan = obj.getIntValue("turntable_switch") == 1;
                    mLuckPanSwitch = showPan;
                    mGameStarEnable = obj.getIntValue("game_xqtb_switch") == 1;//星球探宝游戏开关 0 关  1 开;
                    mGameLuckPanEnable = obj.getIntValue("game_xydzp_switch") == 1;//幸运大转盘游戏开关  0 关  1  开
                    if (isChatRoom()) {
                        if (mLiveVoiceAudienceViewHolder != null) {
                            // 星球探宝 / 幸运转盘：任一开启就显示入口
                            mLiveVoiceAudienceViewHolder.setBtnGameVisible(mGameStarEnable || mGameLuckPanEnable);
                        }
                        if (mLiveChatRoomLinkMicViewHolder != null) {
                            mLiveChatRoomLinkMicViewHolder.showUserList(obj.getJSONArray("mic_list"));
                        }
                    } else {
                        if (mLiveAudienceViewHolder != null) {
                            // 星球探宝 / 幸运转盘：任一开启就显示入口
                            mLiveAudienceViewHolder.setBtnGameVisible(mGameStarEnable || mGameLuckPanEnable);
                        }
                        if (mLiveLinkMicPresenter != null) {
                            mLiveLinkMicPresenter.setSocketClient(mSocketClient);
                        }
                        //判断是否有连麦，要显示连麦窗口
                        String linkMicUid = obj.getString("linkmic_uid");
                        if (!TextUtils.isEmpty(linkMicUid) && !"0".equals(linkMicUid)) {
                            if (mLiveLinkMicPresenter != null) {
                                mLiveLinkMicPresenter.onLinkMicPlay(linkMicUid);
                            }
                        }
                        //判断是否有主播连麦
                        JSONObject pkInfo = JSON.parseObject(obj.getString("pkinfo"));
                        if (pkInfo != null) {
                            String pkUid = pkInfo.getString("pkuid");
                            if (!TextUtils.isEmpty(pkUid) && !"0".equals(pkUid)) {
                                mLivePlayViewHolder.setAnchorLinkMic(true, 0);
                                if (mLiveLinkMicAnchorPresenter != null) {
                                    mLiveLinkMicAnchorPresenter.setPkUid(pkUid);
                                    mLiveLinkMicAnchorPresenter.setPkStream(pkInfo.getString("pkstream"));
                                    mLiveLinkMicAnchorPresenter.showPkUidFollow(pkUid);
                                    onLinkMicAnchorPlayUrl(pkUid,pkInfo.getString("pkstream"),null);
                                }
                                setPkBgVisible(true);
                            } else {
                                if (mLiveLinkMicAnchorPresenter != null) {
                                    mLiveLinkMicAnchorPresenter.hidePkUidFollow();
                                }
                            }
                            if (pkInfo.getIntValue("ifpk") == 1 && mLiveLinkMicPkPresenter != null) {//pk开始了
                                mLiveLinkMicPkPresenter.onEnterRoomPkStart(pkUid, pkInfo.getLongValue("pk_gift_liveuid"), pkInfo.getLongValue("pk_gift_pkuid"), pkInfo.getIntValue("pk_time"));
                            }
                        }

                        //奖池等级
                        int giftPrizePoolLevel = obj.getIntValue("jackpot_level");

                        if (mLiveRoomViewHolder != null) {
                            mLiveRoomViewHolder.showBtn(showPan, giftPrizePoolLevel, dailytask_switch);
                        }

                        //直播间商品
                        JSONObject showGoodsInfo = obj.getJSONObject("show_goods");
                        String goodsId = showGoodsInfo.getString("goodsid");
                        if (!"0".equals(goodsId)) {
                            GoodsBean goodsBean = new GoodsBean();
                            goodsBean.setId(goodsId);
                            goodsBean.setThumb(showGoodsInfo.getString("goods_thumb"));
                            goodsBean.setName(showGoodsInfo.getString("goods_name"));
                            goodsBean.setPriceNow(showGoodsInfo.getString("goods_price"));
                            goodsBean.setType(showGoodsInfo.getIntValue("goods_type"));
                            if (mLiveRoomViewHolder != null) {
                                mLiveRoomViewHolder.setShowGoodsBean(goodsBean);
                            }
                        }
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
                        //param.setGameActionListener(new GameActionListenerImpl(LiveAudienceActivity.this, mSocketClient));
                        param.setLiveUid(mLiveUid);
                        param.setStream(mStream);
                        param.setAnchor(false);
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
                        }
                    }
                    if (mLivePlayViewHolder != null) {
                        if (isTxSdK()) {
                            mLivePlayViewHolder.play(pull);
                        } else {
                            mAgoraToken = obj.getString("user_sw_token");
                            mLivePlayViewHolder.playAgora(
                                    pull,
                                    !isChatRoom(),
                                    mAgoraToken, mStream,
                                    Integer.parseInt(mLiveUid)
                            );
                            //关键
                            if (mLiveChatRoomLinkMicViewHolder3 != null) {
                                ((LiveChatRoomLinkZegoViewHolder2) mLiveChatRoomLinkMicViewHolder3).audienceJoinChannel(mAgoraToken, mStream, Integer.parseInt(mLiveUid));
                            }
                        }
                    }
                }
            }
        });
    }

    /**
     * 结束观看
     */
    private void endPlay() {
        if (mEnd) {
            return;
        }
        mEnd = true;
        //断开socket
        if (mSocketClient != null) {
            mSocketClient.disConnect();
        }
        mSocketClient = null;
        //结束播放
        if (mLivePlayViewHolder != null) {
            mLivePlayViewHolder.release();
        }
        mLivePlayViewHolder = null;
        release();
    }

    @Override
    protected void release() {
        if (mSocketClient != null) {
            mSocketClient.disConnect();
        }
        LiveHttpUtil.cancel(LiveHttpConsts.CHECK_LIVE);
        LiveHttpUtil.cancel(LiveHttpConsts.ENTER_ROOM);
        LiveHttpUtil.cancel(LiveHttpConsts.ROOM_CHARGE);
        CommonHttpUtil.cancel(CommonHttpConsts.GET_BALANCE);
        super.release();
        if (mRoomScrollAdapter != null) {
            mRoomScrollAdapter.release();
        }
        mRoomScrollAdapter = null;
        if (mLandscapeHandler != null) {
            mLandscapeHandler.removeCallbacksAndMessages(null);
        }
        mLandscapeHandler = null;
    }

    /**
     * 观众收到直播结束消息
     */
    @Override
    public void onLiveEnd() {
        super.onLiveEnd();
        endPlay();
        if (isLandscape()) {
            setPortrait();
        }
        if (mBtnLandscape != null && mBtnLandscape.getVisibility() == View.VISIBLE) {
            mBtnLandscape.setVisibility(View.INVISIBLE);
        }
        if (mViewPager != null) {
            if (mViewPager.getCurrentItem() != 1) {
                mViewPager.setCurrentItem(1, false);
            }
            mViewPager.setCanScroll(false);
        }
        if (mLiveEndViewHolder == null) {
            mLiveEndViewHolder = new LiveEndViewHolder(mContext, mSecondPage);
            mLiveEndViewHolder.subscribeActivityLifeCycle();
            mLiveEndViewHolder.addToParent();
        }
        mLiveEndViewHolder.showData(mLiveBean, mStream);
        setScrollFrozen(true);

    }


    /**
     * 观众收到踢人消息
     */
    @Override
    public void onKick(String touid) {
        if (!TextUtils.isEmpty(touid) && touid.equals(CommonAppConfig.getInstance().getUid())) {//被踢的是自己
            exitLiveRoom();
            ToastUtil.show(WordUtil.getString(R.string.live_kicked_2));
        }
    }

    /**
     * 观众收到禁言消息
     */
    @Override
    public void onShutUp(String touid, String content) {
        if (!TextUtils.isEmpty(touid) && touid.equals(CommonAppConfig.getInstance().getUid())) {
            DialogUitl.showSimpleTipDialog(mContext, content);
        }
    }

    @Override
    public void onBackPressed() {
        if (isLandscape()) {
            setPortrait();
            return;
        }
        if (!mEnd && !canBackPressed()) {
            return;
        }
        if (isChatRoom() && !mEnd) {
            Integer[][] arr = null;
            if (isChatRoomTypeVideo() || isSelfChatRoomUpMic()) {
                arr = new Integer[][]{
                        {R.string.a_057, ContextCompat.getColor(mContext, R.color.red)}};
            } else {
                arr = new Integer[][]{
                        {R.string.a_058, ContextCompat.getColor(mContext, R.color.textColor)},
                        {R.string.a_057, ContextCompat.getColor(mContext, R.color.red)}};
            }
            DialogUitl.showStringArrayDialog(mContext, arr, new DialogUitl.StringArrayDialogCallback() {
                @Override
                public void onItemClick(String text, int tag) {
                    if (tag == R.string.a_058) {
                        if (mEnd) {
                            LiveChatRoomPlayUtil.getInstance().setKeepAlive(false);
                            exitLiveRoom();
                        } else {
                            LiveChatRoomPlayUtil.getInstance().setKeepAlive(true);
                            exitLiveRoom();
                            EventBus.getDefault().post(new LiveAudienceChatRoomExitEvent(mLiveBean, null));
                        }
                    } else if (tag == R.string.a_057) {
                        LiveChatRoomPlayUtil.getInstance().setKeepAlive(false);
                        exitLiveRoom();
                    }
                }
            });
        } else {
            LiveAudienceFloatWindowData floatWindowData = getFloatWindowData();
            exitLiveRoom();
            if (CommonAppConfig.getInstance().isShowLiveFloatWindow() && mLiveType != Constants.LIVE_TYPE_TIME) {
                EventBus.getDefault().post(new LiveAudienceChatRoomExitEvent(mLiveBean, floatWindowData));
            }
        }
    }

    private LiveAudienceFloatWindowData getFloatWindowData() {
        LiveAudienceFloatWindowData floatWindowData = new LiveAudienceFloatWindowData();
        floatWindowData.setTxSDK(isTxSdK());
        floatWindowData.setAgoraToken(mAgoraToken);
        floatWindowData.setLiveUid(Integer.parseInt(mLiveUid));
        floatWindowData.setStream(mStream);
        floatWindowData.setLinkMicAudienceUid(getLinkMicUid());
        floatWindowData.setPkUid(getLinkMicAnchorUid());
        return floatWindowData;
    }

    /**
     * 退出直播间
     */
    public void exitLiveRoom() {
        // 离开直播间前：如果在语音聊天室且自己在麦上，尽量先下麦，避免“占座”
        try {
            if (isChatRoom() && isSelfChatRoomUpMic()) {
                LiveHttpUtil.userDownVoiceMic(mStream, null);
                SocketVoiceRoomUtil.userDownMic(mSocketClient, CommonAppConfig.getInstance().getUid(), 0);
            }
        } catch (Exception ignore) {
        }
        endPlay();
        finish();
    }


    @Override
    protected void onDestroy() {
        // 兜底：Activity 销毁时也尝试下麦
        try {
            if (isChatRoom() && isSelfChatRoomUpMic()) {
                LiveHttpUtil.userDownVoiceMic(mStream, null);
                SocketVoiceRoomUtil.userDownMic(mSocketClient, CommonAppConfig.getInstance().getUid(), 0);
            }
        } catch (Exception ignore) {
        }
        if (mLiveAudienceViewHolder != null) {
            mLiveAudienceViewHolder.clearAnim();
        }
        super.onDestroy();
        LogUtil.e("LiveAudienceActivity-------onDestroy------->");
    }

    /**
     * 点亮
     */
    public void light() {
        if (!mLighted) {
            mLighted = true;
            int guardType = mLiveGuardInfo != null ? mLiveGuardInfo.getMyGuardType() : Constants.GUARD_TYPE_NONE;
            SocketChatUtil.sendLightMessage(mSocketClient, 1 + RandomUtil.nextInt(6), guardType);
        }
        if (mLiveRoomViewHolder != null) {
            mLiveRoomViewHolder.playLightAnim();
        }
    }


    /**
     * 计时收费更新主播映票数
     */
    public void roomChargeUpdateVotes() {
        sendUpdateVotesMessage(mLiveTypeVal);
    }

    /**
     * 暂停播放
     */
    public void pausePlay() {
        if (mLivePlayViewHolder != null) {
            mLivePlayViewHolder.pausePlay();
        }
    }

    /**
     * 恢复播放
     */
    public void resumePlay() {
        if (mLivePlayViewHolder != null) {
            mLivePlayViewHolder.resumePlay();
        }
    }

    /**
     * 充值成功
     */
    public void onChargeSuccess() {
        if (mLiveType == Constants.LIVE_TYPE_TIME) {
            if (mCoinNotEnough) {
                mCoinNotEnough = false;
                LiveHttpUtil.roomCharge(mLiveUid, mStream, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0) {
                            roomChargeUpdateVotes();
                            if (mLiveRoomViewHolder != null) {
                                resumePlay();
                                mLiveRoomViewHolder.startRequestTimeCharge();
                            }
                        } else {
                            if (code == 1008) {//余额不足
                                mCoinNotEnough = true;
                                DialogUitl.showSimpleDialog(mContext, WordUtil.getString(R.string.live_coin_not_enough), false,
                                        new DialogUitl.SimpleCallback2() {
                                            @Override
                                            public void onConfirmClick(Dialog dialog, String content) {
                                                RouteUtil.forwardMyCoin(mContext);
                                            }

                                            @Override
                                            public void onCancelClick() {
                                                exitLiveRoom();
                                            }
                                        });
                            }
                        }
                    }
                });
            }
        }
    }

    public void setCoinNotEnough(boolean coinNotEnough) {
        mCoinNotEnough = coinNotEnough;
    }

    /**
     * 游戏窗口变化事件
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onGameWindowChangedEvent(GameWindowChangedEvent e) {
        if (mLiveRoomViewHolder != null) {
            mLiveRoomViewHolder.setOffsetY(e.getGameViewHeight());
        }
    }

    /**
     * 游戏充值页面
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onOpenGameChargeEvent(OpenGameChargeEvent e) {
        openChargeWindow();
    }

    /**
     * 腾讯sdk时候主播连麦回调
     *
     * @param linkMic true开始连麦 false断开连麦
     */
    public void onLinkMicTxAnchor(boolean linkMic) {
        if (mLivePlayViewHolder != null) {
            mLivePlayViewHolder.setAnchorLinkMic(linkMic, 2000);
        }
    }


    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onLiveRoomChangeEvent(LiveRoomChangeEvent e) {
        LiveBean liveBean = e.getLiveBean();
        if (liveBean != null) {
            String liveUid = liveBean.getUid();
            if (!TextUtils.isEmpty(liveUid) && !liveUid.equals(mLiveUid)) {
                LiveHttpUtil.cancel(LiveHttpConsts.CHECK_LIVE);
                LiveHttpUtil.cancel(LiveHttpConsts.ENTER_ROOM);
                LiveHttpUtil.cancel(LiveHttpConsts.ROOM_CHARGE);
                clearRoomData();

                setLiveRoomData(liveBean);
                mLiveType = e.getLiveType();
                mLiveTypeVal = e.getLiveTypeVal();
                enterRoom();
            }
        }
    }

    /**
     * 打开商品窗口
     */
    public void openGoodsWindow() {
        SocketChatUtil.liveGoodsFloat(mSocketClient);
        LiveGoodsDialogFragment fragment = new LiveGoodsDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putString(Constants.LIVE_UID, mLiveUid);
        fragment.setArguments(bundle);
        fragment.show(getSupportFragmentManager(), "LiveGoodsDialogFragment");
    }

    /**
     * 打开首冲礼包窗口
     */
    public void openFirstCharge() {
        FirstChargeDialogFragment fragment = new FirstChargeDialogFragment();
        fragment.show(getSupportFragmentManager(), "FirstChargeDialogFragment");
    }

    public void liveGoodsFloat() {
        SocketChatUtil.liveGoodsFloat(mSocketClient);
    }


    /**
     * 打开功能弹窗
     */
    public void showFunctionDialogVoice(boolean hasFace) {
        LiveFunctionDialogFragment fragment = new LiveFunctionDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putBoolean(Constants.HAS_GAME, false);
        bundle.putBoolean(Constants.OPEN_FLASH, false);
        bundle.putBoolean("TASK", mTaskSwitch);
        bundle.putBoolean("LUCK_PAN", mLuckPanSwitch);
        bundle.putBoolean("HAS_FACE", hasFace);
        bundle.putBoolean("HAS_MSG", true);
        boolean isLinkMic = false;
        if (mLiveLinkMicPresenter != null) {
            isLinkMic = mLiveLinkMicPresenter.isLinkMic();
        }
        bundle.putBoolean(Constants.LINK_MIC, isLinkMic);
        fragment.setArguments(bundle);
        fragment.setFunctionClickListener(this);
        fragment.show(getSupportFragmentManager(), "LiveFunctionDialogFragment");
    }

    /**
     * 打开功能弹窗
     */
    public void showFunctionDialog() {
        LiveFunctionDialogFragment fragment = new LiveFunctionDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putBoolean("HAS_MSG", true);
        boolean isLinkMic = false;
        if (mLiveLinkMicPresenter != null) {
            isLinkMic = mLiveLinkMicPresenter.isLinkMic();
        }
        bundle.putBoolean(Constants.LINK_MIC, isLinkMic);
        fragment.setArguments(bundle);
        fragment.setFunctionClickListener(this);
        fragment.show(getSupportFragmentManager(), "LiveFunctionDialogFragment");
    }

    @Override
    public void onClick(int functionID) {
        switch (functionID) {
            case Constants.LIVE_FUNC_RED_PACK://红包
                openRedPackSendWindow();
                break;
            case Constants.LIVE_FUNC_TASK://每日任务
                openDailyTaskWindow();
                break;
            case Constants.LIVE_FUNC_LUCK://幸运奖池
                openPrizePoolWindow();
                break;
            case Constants.LIVE_FUNC_PAN://幸运转盘
                openLuckPanWindow();
                break;
            case Constants.LIVE_FUNC_SHARE://分享
                openShareWindow();
                break;
            case Constants.LIVE_FUNC_MSG://私信
                openChatListWindow();
                break;
            case Constants.LIVE_FUNC_FACE://表情
                openVoiceRoomFace();
                break;
            case Constants.LIVE_FUNC_LINK_MIC_AUD:
                if (mLiveLinkMicPresenter != null) {
                    mLiveLinkMicPresenter.onLinkMicBtnClick();
                }
                break;
            case Constants.LIVE_FUNC_EXCHANGE:
                openOneExchangeFromFunction();
                break;
        }
    }

    /**
     * 右下角“三个点”功能面板：快捷打开“兑换”（背包礼物一键兑换）
     * - 仅对“已审核主播”开放（即使当前在别人的直播间，身份是观众）
     */
    private void openOneExchangeFromFunction() {
        if (!checkLogin()) {
            return;
        }
        if (!isApprovedAnchorUser()) {
            ToastUtil.show("该功能仅对已审核主播开放");
            return;
        }
        LiveHttpUtil.hasOneExchangeStatus(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    try {
                        com.alibaba.fastjson.JSONObject obj = com.alibaba.fastjson.JSON.parseObject(info[0]);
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
                }
            }
        });
    }

    private boolean isApprovedAnchorUser() {
        String userInfoJson = SpUtil.getInstance().getStringValue(SpUtil.USER_INFO);
        if (TextUtils.isEmpty(userInfoJson)) {
            return false;
        }
        com.alibaba.fastjson.JSONObject obj;
        try {
            obj = com.alibaba.fastjson.JSON.parseObject(userInfoJson);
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
                }
            }
        }
        final String[] boolKeys = new String[]{"anchor", "is_anchor_user", "isAnchorUser"};
        for (String k : boolKeys) {
            if (obj.containsKey(k)) {
                try {
                    return obj.getBooleanValue(k);
                } catch (Exception ignore) {
                }
            }
        }
        return false;
    }


    /**
     * 语音聊天室表情
     */
    public void openVoiceRoomFace() {
        LiveVoiceFaceFragment fragment = new LiveVoiceFaceFragment();
        fragment.show(getSupportFragmentManager(), "LiveVoiceFaceFragment");
    }

    /**
     * 点击上麦下麦按钮
     */
    public void clickVoiceUpMic() {
        if (isSelfChatRoomUpMic()) {
            LiveHttpUtil.userDownVoiceMic(mStream, new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (code == 0) {
                        SocketVoiceRoomUtil.userDownMic(mSocketClient, CommonAppConfig.getInstance().getUid(), 0);
                    }
                    ToastUtil.show(msg);
                }
            });
        } else {
            if (mSocketClient == null) {
                ToastUtil.show("聊天室连接中，请稍后再试");
                return;
            }
            if (!mSocketClient.isConnected()) {
                // 不阻塞：socket 可能刚进房间还在握手，或临时断线重连中
                // socket.io-client 会缓存 emit，连接成功后会自动发送
                ToastUtil.show("聊天室连接中，已重试");
                try {
                    mSocketClient.connect(mLiveUid, mStream);
                } catch (Exception ignore) {
                }
            }
            PermissionCallback cb = new PermissionCallback() {
                @Override
                public void onAllGranted() {
                    // 一键上麦：找一个空麦位直接上麦（不走“申请等待”）
                    int pos = getFirstAvailableVoiceSeat();
                    if (pos < 0) {
                        ToastUtil.show("暂无空麦位");
                        return;
                    }
                    SocketVoiceRoomUtil.applyMicUpForChatRoom(mSocketClient, pos);
                }

                @Override
                public void onResult(HashMap<String, Boolean> resultMap) {
                    if (resultMap == null) return;
                    Boolean mic = resultMap.get(Manifest.permission.RECORD_AUDIO);
                    if (mic != null && !mic) {
                        ToastUtil.show("请开启麦克风权限后再上麦");
                    }
                }
            };
            if (isChatRoomTypeVideo()) {
                PermissionUtil.request(this, cb, Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA);
            } else {
                // 语音聊天室：只需要录音权限（相机权限可能被用户拒绝，导致无法上麦）
                PermissionUtil.request(this, cb, Manifest.permission.RECORD_AUDIO);
            }
        }
    }

    /**
     * 点击麦位：空位一键上麦；自己麦位再点一键下麦
     */
    public void clickVoiceSeat(final int position) {
        if (position < 0) return;
        if (isSelfChatRoomUpMic()) {
            // 已上麦：允许再点下麦（不强绑定 position）
            clickVoiceUpMic();
            return;
        }
        if (mSocketClient == null) {
            ToastUtil.show("聊天室连接中，请稍后再试");
            return;
        }
        if (!mSocketClient.isConnected()) {
            ToastUtil.show("聊天室连接中，已重试");
            try {
                mSocketClient.connect(mLiveUid, mStream);
            } catch (Exception ignore) {
            }
        }
        PermissionCallback cb = new PermissionCallback() {
            @Override
            public void onAllGranted() {
                SocketVoiceRoomUtil.applyMicUpForChatRoom(mSocketClient, position);
            }

            @Override
            public void onResult(HashMap<String, Boolean> resultMap) {
                if (resultMap == null) return;
                Boolean mic = resultMap.get(Manifest.permission.RECORD_AUDIO);
                if (mic != null && !mic) {
                    ToastUtil.show("请开启麦克风权限后再上麦");
                }
            }
        };
        if (isChatRoomTypeVideo()) {
            PermissionUtil.request(this, cb, Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA);
        } else {
            PermissionUtil.request(this, cb, Manifest.permission.RECORD_AUDIO);
        }
    }

    private int getFirstAvailableVoiceSeat() {
        if (mLiveChatRoomLinkMicViewHolder == null) {
            return -1;
        }
        for (int i = 0; i < 8; i++) {
            LiveVoiceLinkMicBean bean = mLiveChatRoomLinkMicViewHolder.getUserBean(i);
            if (bean == null) continue;
            if (bean.isEmpty() && bean.getStatus() != Constants.VOICE_CTRL_BAN) {
                return i;
            }
        }
        return -1;
    }


    /**
     * 语音聊天室--用户发起上麦申请
     */
    public void applyMicUp() {
        SocketVoiceRoomUtil.applyMicUp(mSocketClient);
    }

    public void applyMicUp2() {
        SocketVoiceRoomUtil.applyMicUp2(mSocketClient);
    }

    /**
     * 语音聊天室--观众收到主播同意或拒绝上麦的消息
     *
     * @param toUid    上麦的人的uid
     * @param toName   上麦的人的name
     * @param toAvatar 上麦的人的头像
     * @param position 上麦的人的麦位，从0开始 -1表示拒绝上麦
     */
    @Override
    public void onVoiceRoomHandleApply2(String toUid, String toName, String toAvatar, int position, int usertype) {
        super.onVoiceRoomHandleApply2(toUid, toName, toAvatar, position, usertype);
        if (!TextUtils.isEmpty(toUid) && toUid.equals(CommonAppConfig.getInstance().getUid())) {////上麦的是自己
            boolean isUpMic = position >= 0;
            if (mLiveVoiceAudienceViewHolder != null) {
                mLiveVoiceAudienceViewHolder.changeMicUp(isUpMic);
            }
            ToastUtil.show(isUpMic ? R.string.a_046 : R.string.a_047);
            if (isUpMic) {
                if (isTxSdK()) {
                    //获取自己的推拉流地址开始推流
                    LiveHttpUtil.getVoiceMicStream(mStream, new HttpCallback() {
                        @Override
                        public void onSuccess(int code, String msg, String[] info) {
                            if (code == 0 && info.length > 0) {
                                JSONObject obj = JSON.parseObject(info[0]);
                                String push = obj.getString("push");
//                            final String pull = obj.getString("pull");
                                final String userStream = obj.getString("user_stream");
                                //L.e("语音聊天室----push----> " + push);
                                //L.e("语音聊天室----pull---> " + pull);
                                if (mLiveChatRoomLinkMicViewHolder != null) {
                                    mLiveChatRoomLinkMicViewHolder.startPush(push, new LivePushListener() {
                                        @Override
                                        public void onPreviewStart() {

                                        }

                                        @Override
                                        public void onPushStart() {
                                            SocketVoiceRoomUtil.userPushSuccess(mSocketClient, "", userStream);
                                        }

                                        @Override
                                        public void onPushFailed() {

                                        }
                                    });
                                }
                            }
                        }
                    });

                    //获取主播和麦上其他用户的低延时流地址，开始播流
                    LiveHttpUtil.getVoiceLivePullStreams(mStream, new HttpCallback() {
                        @Override
                        public void onSuccess(int code, String msg, String[] info) {
                            if (code == 0) {
                                List<VoiceRoomAccPullBean> list = JSON.parseArray(Arrays.toString(info), VoiceRoomAccPullBean.class);
                                for (VoiceRoomAccPullBean bean : list) {
                                    if (bean.getIsAnchor() == 1) {//主播
                                        if (mLiveChatRoomPlayViewHolder != null) {
                                            mLiveChatRoomPlayViewHolder.changeAccStream(bean.getPull());
                                        }
                                    } else {
                                        if (mLiveChatRoomLinkMicViewHolder != null) {
                                            mLiveChatRoomLinkMicViewHolder.playAccStream(bean.getUid(), bean.getPull(), null);
                                        }
                                    }
                                }
                            }
                        }
                    });
                } else {
                    if (mLiveChatRoomLinkMicViewHolder3 != null) {
                        ((LiveChatRoomLinkZegoViewHolder2) mLiveChatRoomLinkMicViewHolder3).setBtnMic(mLiveAudienceViewHolder.getBtnMic());
                        mLiveChatRoomLinkMicViewHolder3.startPush("", new LivePushListener() {
                            @Override
                            public void onPreviewStart() {
                                LogUtil.e("onVoiceRoomHandleApply2", "onPreviewStart: ");
                            }

                            @Override
                            public void onPushStart() {
                                LogUtil.e("onVoiceRoomHandleApply2", "onPushStart: ");
                                SocketVoiceRoomUtil.userPushSuccess(mSocketClient, "", "");
                            }

                            @Override
                            public void onPushFailed() {
                                LogUtil.e("onVoiceRoomHandleApply2", "onPushFailed: ");
                            }
                        });
                    }
                }
            }
        }
    }

    /**
     * 语音聊天室--观众收到主播同意或拒绝上麦的消息
     * @param toUid    上麦的人的uid
     * @param toName   上麦的人的name
     * @param toAvatar 上麦的人的头像
     * @param position 上麦的人的麦位，从0开始 -1表示拒绝上麦
     */
    @Override
    public void onVoiceRoomHandleApply(String toUid, String toName, String toAvatar, int position, int usertype) {
        super.onVoiceRoomHandleApply(toUid, toName, toAvatar, position, usertype);
        LogUtil.e("processVoiceRoom", "toUid: " + toUid + "  getUid:" + CommonAppConfig.getInstance().getUid());

        if (!TextUtils.isEmpty(toUid) && toUid.equals(CommonAppConfig.getInstance().getUid())) {////上麦的是自己
            boolean isUpMic = position >= 0;
            LogUtil.e(TAG, "processVoiceRoom: " + isUpMic);
            if (mLiveVoiceAudienceViewHolder != null) {
                mLiveVoiceAudienceViewHolder.changeMicUp(isUpMic);
            }
            ToastUtil.show(isUpMic ? R.string.a_046 : R.string.a_047);
            if (isUpMic) {
                if (isTxSdK()) {
                    //获取自己的推拉流地址开始推流
                    LiveHttpUtil.getVoiceMicStream(mStream, new HttpCallback() {
                        @Override
                        public void onSuccess(int code, String msg, String[] info) {
                            if (code == 0 && info.length > 0) {
                                JSONObject obj = JSON.parseObject(info[0]);
                                String push = obj.getString("push");
                                //String pull = obj.getString("pull");
                                String userStream = obj.getString("user_stream");
                                //L.e("语音聊天室----push----> " + push);
                                //L.e("语音聊天室----pull---> " + pull);
                                if (mLiveChatRoomLinkMicViewHolder != null) {
                                    mLiveChatRoomLinkMicViewHolder.startPush(push, new LivePushListener() {
                                        @Override
                                        public void onPreviewStart() {

                                        }

                                        @Override
                                        public void onPushStart() {
                                            SocketVoiceRoomUtil.userPushSuccess(mSocketClient, "", userStream);
                                        }

                                        @Override
                                        public void onPushFailed() {

                                        }
                                    });
                                }
                            }
                        }
                    });

                    //获取主播和麦上其他用户的低延时流地址，开始播流
                    LiveHttpUtil.getVoiceLivePullStreams(mStream, new HttpCallback() {
                        @Override
                        public void onSuccess(int code, String msg, String[] info) {
                            if (code == 0) {
                                List<VoiceRoomAccPullBean> list = JSON.parseArray(Arrays.toString(info), VoiceRoomAccPullBean.class);
                                for (VoiceRoomAccPullBean bean : list) {
                                    if (bean.getIsAnchor() == 1) {//主播
                                        if (mLiveChatRoomPlayViewHolder != null) {
                                            mLiveChatRoomPlayViewHolder.changeAccStream(bean.getPull());
                                        }
                                    } else {
                                        if (mLiveChatRoomLinkMicViewHolder != null) {
                                            mLiveChatRoomLinkMicViewHolder.playAccStream(bean.getUid(), bean.getPull(), null);
                                        }
                                    }
                                }
                            }
                        }
                    });
                } else {
                    if (mLiveChatRoomLinkMicViewHolder != null) {
                        mLiveChatRoomLinkMicViewHolder.startPush("", new LivePushListener() {
                            @Override
                            public void onPreviewStart() {

                            }

                            @Override
                            public void onPushStart() {
                                SocketVoiceRoomUtil.userPushSuccess(mSocketClient, "", "");
                            }

                            @Override
                            public void onPushFailed() {
                                LogUtil.e("onVoiceRoomHandleApply", "onPushFailed: ");
                            }
                        });
                    }
                }
            }
        }

    }

    /**
     * 语音聊天室--所有人收到某人下麦的消息
     *
     * @param uid 下麦的人的uid
     */
    @Override
    public void onVoiceRoomDownMic(String uid, int type) {
        if (!TextUtils.isEmpty(uid) && uid.equals(CommonAppConfig.getInstance().getUid())) {//被下麦的是自己
            if (mLiveVoiceAudienceViewHolder != null) {
                mLiveVoiceAudienceViewHolder.changeMicUp(false);
            }
            if (mLiveChatRoomLinkMicViewHolder != null) {
                mLiveChatRoomLinkMicViewHolder.stopPush();//停止推流
                if (isTxSdK()) {
                    mLiveChatRoomLinkMicViewHolder.stopAllPlay();//停止所有播放
                }
                mLiveChatRoomLinkMicViewHolder.onUserDownMic(uid);
            }
            if (mLiveChatRoomLinkMicViewHolder3 != null) {
                mLiveChatRoomLinkMicViewHolder3.stopPush();//停止推流
                mLiveChatRoomLinkMicViewHolder3.onUserDownMic(uid);
            }
            if (mLiveChatRoomPlayViewHolder != null) {
                if (isTxSdK()) {
                    mLiveChatRoomPlayViewHolder.changeAccStream(null);//切回到普通流播放
                }
            }
            if (type == 1 || type == 2) {//1被主播下麦  2被管理员下麦
                ToastUtil.show(R.string.a_054);
            }
        } else {
            if (mLiveChatRoomLinkMicViewHolder != null) {
                int position = mLiveChatRoomLinkMicViewHolder.getUserPosition(uid);
                if (position != -1) {
                    if (isTxSdK()) {
                        mLiveChatRoomLinkMicViewHolder.stopPlay(position);//停止播放被下麦的人的流
                    } else {
                        mLiveChatRoomLinkMicViewHolder.stopPlay(uid);//停止播放被下麦的人的流
                    }
                    mLiveChatRoomLinkMicViewHolder.onUserDownMic(position);

                    if (mLiveChatRoomLinkMicViewHolder3 != null) {
                        mLiveChatRoomLinkMicViewHolder3.stopPlay(uid);
                        mLiveChatRoomLinkMicViewHolder3.onUserDownMic(uid);
                    }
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
        if (!TextUtils.isEmpty(uid) && uid.equals(CommonAppConfig.getInstance().getUid())) {//被操作人是自己
            if (status == Constants.VOICE_CTRL_OPEN) {
                ToastUtil.show(R.string.a_056);
                if (mLiveVoiceAudienceViewHolder != null) {
                    mLiveVoiceAudienceViewHolder.setVoiceMicClose(false);
                }
                if (mLiveChatRoomLinkMicViewHolder != null) {
                    mLiveChatRoomLinkMicViewHolder.setPushMute(false);
                }

                if (mLiveChatRoomLinkMicViewHolder3 != null) {
                    mLiveChatRoomLinkMicViewHolder3.setPushMute(false);
                }
            } else if (status == Constants.VOICE_CTRL_CLOSE) {
                ToastUtil.show(R.string.a_055);
                if (mLiveVoiceAudienceViewHolder != null) {
                    mLiveVoiceAudienceViewHolder.setVoiceMicClose(true);
                }
                if (mLiveChatRoomLinkMicViewHolder != null) {
                    mLiveChatRoomLinkMicViewHolder.setPushMute(true);
                }
                if (mLiveChatRoomLinkMicViewHolder3 != null) {
                    mLiveChatRoomLinkMicViewHolder3.setPushMute(true);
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
        if (!TextUtils.isEmpty(uid) && !uid.equals(CommonAppConfig.getInstance().getUid())) {
            if (mLiveChatRoomLinkMicViewHolder != null) {
                mLiveChatRoomLinkMicViewHolder.playAccStream(uid, pull, userStream);
            }
        }
    }

    @Override
    public void setIsAnchorOnline(boolean b) {
        mLiveChatRoomLinkMicViewHolder.setIsOnline(b);
    }

    /**
     * 语音聊天室--发送表情
     */
    public void voiceRoomSendFace(int index) {
        SocketVoiceRoomUtil.voiceRoomSendFace(mSocketClient, index);
    }

    /**
     * 聊天室 判断自己是否上麦了
     */
    private boolean isSelfChatRoomUpMic() {
        if (mLiveChatRoomLinkMicViewHolder != null) {
            return mLiveChatRoomLinkMicViewHolder.getUserPosition(CommonAppConfig.getInstance().getUid()) >= 0;
        }
        return false;
    }

    /**
     * 未登录的弹窗
     */
    @Override
    public void showNotLoginDialog() {
        NotLoginDialogFragment fragment = new NotLoginDialogFragment();
        fragment.setActionListener(new NotLoginDialogFragment.ActionListener() {
            @Override
            public void beforeForwardLogin() {
                exitLiveRoom();
            }
        });
        fragment.show(getSupportFragmentManager(), "NotLoginDialogFragment");
    }

    /**
     * 设为横屏
     */
    public void setLandscape() {
        if (mViewPager != null) {
            mLastViewPagerIndex = mViewPager.getCurrentItem();
            if (mLastViewPagerIndex != 0) {
                mViewPager.setCurrentItem(0, false);
            }
            mViewPager.setCanScroll(false);
        }
        setScrollFrozen(true);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);

    }

    /**
     * 设为竖屏
     */
    public void setPortrait() {
        if (mViewPager != null) {
            if (mLastViewPagerIndex != 0) {
                mViewPager.setCurrentItem(mLastViewPagerIndex, false);
            }
            mViewPager.setCanScroll(true);
        }
        setScrollFrozen(false);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
    }

    /**
     * 是否横屏
     */
    public boolean isLandscape() {
        return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        boolean landscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE;
        if (landscape) {
            //L.e("onConfigurationChanged-------->横屏");
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            /* | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR*/
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            );
            if (mLandscapeHandler == null) {
                mLandscapeHandler = new Handler();
            } else {
                mLandscapeHandler.removeCallbacksAndMessages(null);
            }
            if (mGroupFirst != null && mGroupFirst.getVisibility() != View.VISIBLE) {
                mGroupFirst.setVisibility(View.VISIBLE);
            }
            mLandscapeHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (mGroupFirst != null && mGroupFirst.getVisibility() == View.VISIBLE) {
                        mGroupFirst.setVisibility(View.INVISIBLE);
                    }
                }
            }, 5000);
        } else {
            //L.e("onConfigurationChanged-------->竖屏");
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            );
            if (mLandscapeHandler != null) {
                mLandscapeHandler.removeCallbacksAndMessages(null);
            }
            if (mGroupFirst != null && mGroupFirst.getVisibility() == View.VISIBLE) {
                mGroupFirst.setVisibility(View.INVISIBLE);
            }
        }
        if (mLivePlayViewHolder != null) {
            mLivePlayViewHolder.changeSize(landscape);
        }
    }

    public void showFollow(int isAttention) {
        super.showFollow(isAttention);
        if (mBtnFollowFirst != null) {
            if (isAttention == 0) {
                if (mBtnFollowFirst.getVisibility() != View.VISIBLE) {
                    mBtnFollowFirst.setVisibility(View.VISIBLE);
                }
            } else {
                if (mBtnFollowFirst.getVisibility() == View.VISIBLE) {
                    mBtnFollowFirst.setVisibility(View.GONE);
                }
            }
        }
    }

    public void onVideoHeightChanged(int videoHeight, int parentHeight) {
        if (mEnd) {
            return;
        }
        if (mLiveBean != null && mLiveBean.getAnyway() == 0) {
            return;
        }
        if (videoHeight > 0) {
            if (mBtnLandscape != null) {
                if (mBtnLandscape.getVisibility() != View.VISIBLE) {
                    mBtnLandscape.setVisibility(View.VISIBLE);
                }
                int y = (parentHeight - videoHeight) / 2 + videoHeight - DpUtil.dp2px(35);
                mBtnLandscape.setY(y);
            }
        } else {
            if (mBtnLandscape != null && mBtnLandscape.getVisibility() == View.VISIBLE) {
                mBtnLandscape.setVisibility(View.INVISIBLE);
            }
        }
    }

    @Override
    public void onClick(View v) {
        if (!canClick()) {
            return;
        }
        int id = v.getId();
        if (id == R.id.btn_landscape) {
            if (checkLogin()) {
                setLandscape();
            }
        } else if (id == R.id.btn_back_first) {
            setPortrait();
        } else if (id == R.id.btn_follow_first) {
            if (mLiveRoomViewHolder != null) {
                mLiveRoomViewHolder.follow();
            }
        } else if (id == R.id.root_first_page) {
            clickFirstPage();
        }
    }

    private void clickFirstPage() {
        if (mGroupFirst != null && mGroupFirst.getVisibility() != View.VISIBLE) {
            if (mLandscapeHandler == null) {
                mLandscapeHandler = new Handler();
            } else {
                mLandscapeHandler.removeCallbacksAndMessages(null);
            }
            mGroupFirst.setVisibility(View.VISIBLE);
            mLandscapeHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (mGroupFirst != null && mGroupFirst.getVisibility() == View.VISIBLE) {
                        mGroupFirst.setVisibility(View.INVISIBLE);
                    }
                }
            }, 5000);
        }
    }

    public void openGame(View btnGame) {
        if (!checkLogin() || btnGame == null) {
            return;
        }
        // 星球探宝 / 幸运转盘：都关闭则提示
        if (!mGameStarEnable && !mGameLuckPanEnable) {
            ToastUtil.show("暂未开放");
            return;
        }
        View v = LayoutInflater.from(mContext).inflate(R.layout.view_live_choose_game, null);
        if (v == null) {
            return;
        }
        View btnStar = v.findViewById(R.id.btn_live_game_star);
        View btnLuckpan = v.findViewById(R.id.btn_live_game_luckpan);
        if (btnStar == null || btnLuckpan == null) {
            return;
        }
        // 按开关动态显示
        btnStar.setVisibility(mGameStarEnable ? View.VISIBLE : View.GONE);
        btnLuckpan.setVisibility(mGameLuckPanEnable ? View.VISIBLE : View.GONE);

        // 计算弹窗尺寸
        v.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        int vw = v.getMeasuredWidth();
        int vh = v.getMeasuredHeight();

        final PopupWindow popupWindow = new PopupWindow(v, vw, vh, true);
        popupWindow.setBackgroundDrawable(new ColorDrawable(0x00000000));
        popupWindow.setOutsideTouchable(true);

        btnStar.setOnClickListener(view -> {
            popupWindow.dismiss();
            openStarGame();
        });

        btnLuckpan.setOnClickListener(view -> {
            popupWindow.dismiss();
            openLuckPanGame();
        });

        // 以按钮为锚点：尽量出现在按钮上方，且不超出屏幕
        int[] loc = new int[2];
        btnGame.getLocationInWindow(loc);
        int btnCenterX = loc[0] + btnGame.getWidth() / 2;
        int x = btnCenterX - vw / 2;
        int y = loc[1] - vh - DpUtil.dp2px(8);

        int screenW = mContext.getResources().getDisplayMetrics().widthPixels;
        int screenH = mContext.getResources().getDisplayMetrics().heightPixels;
        int pad = DpUtil.dp2px(8);
        if (x < pad) {
            x = pad;
        } else if (x + vw > screenW - pad) {
            x = screenW - pad - vw;
        }
        if (y < pad) {
            y = pad;
        } else if (y + vh > screenH - pad) {
            y = screenH - pad - vh;
        }
        popupWindow.showAtLocation(btnGame, Gravity.LEFT | Gravity.TOP, x, y);
    }


    /**
     * 星球探宝
     */
    protected void openStarGame() {
        LiveGameStarDialog dialog = new LiveGameStarDialog();
        Bundle bundle = new Bundle();
        bundle.putString(Constants.LIVE_UID, mLiveUid);
        bundle.putString(Constants.STREAM, mStream);
        dialog.setArguments(bundle);
        dialog.setActionListener(new LiveGameStarDialog.ActionListener() {
            @Override
            public void onClose() {
                mLiveGameStarDialog = null;
            }

            @Override
            public void sendWinSocket(String json) {
                //发送星球探宝中奖消息
                SocketChatUtil.gameXqtbWin(mSocketClient, json);
            }

            @Override
            public void onPackClick() {
                openGiftWindow(true, false, false);
            }

            @Override
            public void onChargeClick() {
                openChargeWindow();
            }
        });
        dialog.show(((AbsActivity) mContext).getSupportFragmentManager(), "LiveGameStarDialog");
        mLiveGameStarDialog = dialog;
    }

    /**
     * 幸运转盘
     */
    protected void openLuckPanGame() {
        LiveGameLuckpanDialog dialog = new LiveGameLuckpanDialog();
        Bundle bundle = new Bundle();
        bundle.putString(Constants.LIVE_UID, mLiveUid);
        bundle.putString(Constants.STREAM, mStream);
        dialog.setArguments(bundle);
        dialog.setActionListener(new LiveGameLuckpanDialog.ActionListener() {
            @Override
            public void onClose() {
                mLiveGameLuckpanDialog = null;
            }

            @Override
            public void sendWinSocket(String json) {
                //发送幸运大转盘中奖消息
                SocketChatUtil.gameLuckpanWin(mSocketClient, json);
            }

            @Override
            public void onPackClick() {
                openGiftWindow(true, false, false);
            }

            @Override
            public void onChargeClick() {
                openChargeWindow();
            }
        });
        dialog.show(((AbsActivity) mContext).getSupportFragmentManager(), "LiveGameLuckPanDialog");
        mLiveGameLuckpanDialog = dialog;
    }

    /**
     * 声网sdk--> 开始/关闭 观众连麦推流
     *
     * @param isPush true开始推流 ，false结束推流
     */
    public void toggleLinkMicPushAgora(boolean isPush) {
        if (mLivePlayViewHolder != null) {
            mLivePlayViewHolder.toggleLinkMicPushAgora(isPush);
        }
    }

    /**
     * 声网sdk--> 主播与其他主播开始连麦
     */
    public void startAgoraLinkMicAnchor(int pkUid,String mStream) {
        if (mLivePlayViewHolder != null && mLivePlayViewHolder instanceof LivePlayZegoViewHolder) {
           // ((LivePlayAgoraViewHolder) mLivePlayViewHolder).onAnchorLinkMicStart(pkUid);
            ((LivePlayZegoViewHolder) mLivePlayViewHolder).onAnchorLinkMicStart(pkUid,mStream);

        }
    }

    /**
     * 声网sdk--> 主播与其他主播断开连麦
     */
    public void closeAgoraLinkMicAnchor() {
        if (mLivePlayViewHolder != null && mLivePlayViewHolder instanceof LivePlayZegoViewHolder) {
            ((LivePlayZegoViewHolder) mLivePlayViewHolder).onAnchorLinkMicClose();
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onLoginInvalidEvent(LoginInvalidEvent e) {
        hideDialogs();
        exitLiveRoom();
    }

    public Map<Integer, LocalGiftBean> getMapGiftRecord() {
        if (mapGiftRecord == null) {
            synchronized (LiveAudienceActivity.class) {
                if (mapGiftRecord == null) {
                    mapGiftRecord = new HashMap<>();
                }
            }
        }
        return mapGiftRecord;
    }

}
