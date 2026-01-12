package com.yunbao.live.views;

import android.content.Context;
import android.os.Handler;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.ImageView;

// 已移除腾讯播放器依赖，使用系统 TextureView 承载渲染
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.ScreenDimenUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveAudienceActivity;
import com.yunbao.live.event.LiveSoundLevelEvent;
import com.yunbao.live.event.MuteAnchorBEvent;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;

import im.zego.zegoexpress.ZegoExpressEngine;
import im.zego.zegoexpress.callback.IZegoEventHandler;
import im.zego.zegoexpress.constants.ZegoPlayerState;
import im.zego.zegoexpress.constants.ZegoPublisherState;
import im.zego.zegoexpress.constants.ZegoRoomStateChangedReason;
import im.zego.zegoexpress.constants.ZegoScenario;
import im.zego.zegoexpress.constants.ZegoStreamQualityLevel;
import im.zego.zegoexpress.constants.ZegoUpdateType;
import im.zego.zegoexpress.constants.ZegoVideoConfigPreset;
import im.zego.zegoexpress.constants.ZegoViewMode;
import im.zego.zegoexpress.entity.ZegoCanvas;
import im.zego.zegoexpress.entity.ZegoEngineProfile;
import im.zego.zegoexpress.entity.ZegoRoomConfig;
import im.zego.zegoexpress.entity.ZegoStream;
import im.zego.zegoexpress.entity.ZegoUser;
import im.zego.zegoexpress.entity.ZegoVideoConfig;
import io.agora.rtc2.IRtcEngineEventHandler;

/**
 * Created by cxf on 2018/10/10.
 * 直播间  声网播放
 */

public class LivePlayZegoViewHolder extends LiveRoomPlayViewHolder {

   public static final String TAG = "LiveTxPlayViewHolder";
   public ViewGroup mRoot;
   public ViewGroup mSmallContainer;
   public ViewGroup mLeftContainer;
   public ViewGroup mRightContainer;
   public ViewGroup mPkContainer;
   public TextureView mLiveView;
   public TextureView mVideoView;
   public View mLoading;
   public ImageView mCover;
   public boolean mPaused;//是否切后台了
   public boolean mPausedPlay;//是否被动暂停了播放
   public boolean mChangeToLeft;
   public boolean mChangeToAnchorLinkMic;
   public String mUrl;
   public Handler mVideoHandler;
   public Handler mLiveHandler;
   public  int mVideoLastProgress;
   public float mVideoWidth;
   public float mVideoHeight;
   public int mRootHeight;
   public Boolean mIsLive;
   public boolean mShowVideoFirstFrame = false;
   public Runnable mVideoFirstFrameRunnable;
   public int mLiveUid;
   public int mUid;
   public int mLinkMicAudienceUid;//观众连麦，连麦观众的uid
   public int mLinkMicAnchorUid;//主播连麦，对方主播的uid
   public IRtcEngineEventHandler mIRtcEngineEventHandler;
   public ZegoExpressEngine engine;
   public UserBean myUserBean;
    //    private RtcConnection mOtherAnchorRtcConnection;//主播连麦，对方主播的RtcConnection

    public LivePlayZegoViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    public void setEngine(ZegoExpressEngine eng){
        engine = eng;
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_live_play_tx;
    }

    private boolean mute = true;

    @Override
    public void init() {

        EventBus.getDefault().register(this);

        mUid = Integer.parseInt(CommonAppConfig.getInstance().getUid());
        mRoot = (ViewGroup) findViewById(R.id.root);
        mRoot.post(new Runnable() {
            @Override
            public void run() {
                mRootHeight = mRoot.getHeight();
            }
        });
        mSmallContainer = (ViewGroup) findViewById(R.id.small_container);
        mLeftContainer = (ViewGroup) findViewById(R.id.left_container);
        mRightContainer = (ViewGroup) findViewById(R.id.right_container);
        mPkContainer = (ViewGroup) findViewById(R.id.pk_container);
        mLoading = findViewById(R.id.loading);
        mCover = (ImageView) findViewById(R.id.cover);
        mLiveView = (TextureView) findViewById(R.id.live_view);
        mVideoView = (TextureView) findViewById(R.id.video_view);
        mLiveHandler = new Handler();

      //  initZego();


    }
    public ArrayList<ZegoStream> alUserStream;

    void setEventHandler() {
        engine.setEventHandler(new IZegoEventHandler() {
            private float mCapturedLevel = 0f;

            @Override
            public void onCapturedSoundLevelUpdate(float soundLevel) {
                super.onCapturedSoundLevelUpdate(soundLevel);
                mCapturedLevel = soundLevel;
            }

            @Override
            public void onRemoteSoundLevelUpdate(HashMap<String, Float> soundLevels) {
                super.onRemoteSoundLevelUpdate(soundLevels);
                if (soundLevels == null || soundLevels.isEmpty()) {
                    return;
                }
                EventBus.getDefault().post(new LiveSoundLevelEvent(soundLevels, mCapturedLevel));
            }

            @Override
            // 房间内其他用户推流/停止推流时，我们会在这里收到相应用户的音视频流增减的通知
            public void onRoomStreamUpdate(String roomID, ZegoUpdateType updateType, ArrayList<ZegoStream> streamList, JSONObject extendedData) {
                super.onRoomStreamUpdate(roomID, updateType, streamList, extendedData);
                //当 updateType 为 ZegoUpdateType.ADD 时，代表有音视频流新增，此时我们可以调用 startPlayingStream 接口拉取播放该音视频流
                if (updateType == ZegoUpdateType.ADD) {
                    if (alUserStream == null) {
                        alUserStream = new ArrayList<>();
                    }
                    String myUid = CommonAppConfig.getInstance().getUserBean().getId();
                    for (int i = 0; i < streamList.size(); i++) {
                        ZegoStream stream = streamList.get(i);
                        if (stream == null) continue;
                        String playStreamID = stream.streamID;
                        if (TextUtils.isEmpty(playStreamID) || containsStreamId(alUserStream, playStreamID)) {
                            continue;
                        }
                        //如果不是自己 判断是音频还是视频
                        String userID = stream.user != null ? stream.user.userID : "";
                            // NOTE: 这里不能用 contains(myUid)，会导致例如 uid=25000253、对方 uid=250002531 被误判成“自己”
                            // 只排除本端 userID（LIVE_AUDIENCE / LIVE_ANCHOR）
                            if (!userID.equals(myUid + com.yunbao.common.Constants.LIVE_AUDIENCE)
                                    && !userID.equals(myUid + com.yunbao.common.Constants.LIVE_ANCHOR)) {
                            alUserStream.add(stream);
                                //是普通观众申请连麦 加入全部用户列表
                                // 如下 remoteUserView 为 UI 界面上的 TextureView.这里为了使示例代码更加简洁，我们只拉取新增的音视频流列表中第的第一条流，在实际的业务中，建议开发者循环遍历 streamList ，拉取每一条音视频流

                                engine.startPlayingStream(playStreamID);
                            }
                    }

                    // 开始拉流，设置远端拉流渲染视图，视图模式采用 SDK 默认的模式，等比缩放填充整个 View

                } else if (updateType == ZegoUpdateType.DELETE) {
                    if (streamList != null && alUserStream != null) {
                        for (int i = 0; i < streamList.size(); i++) {
                            ZegoStream removed = streamList.get(i);
                            if (removed == null) continue;
                            String removedId = removed.streamID;
                            if (TextUtils.isEmpty(removedId)) continue;
                            engine.stopPlayingStream(removedId);
                            removeStreamId(alUserStream, removedId);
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
            public void onRoomStateChanged(String roomID, ZegoRoomStateChangedReason reason, int i, JSONObject jsonObject) {
                super.onRoomStateChanged(roomID, reason, i, jsonObject);
                if(reason == ZegoRoomStateChangedReason.LOGINING) {
                    // 正在登录房间。当调用 [loginRoom] 登录房间或 [switchRoom] 切换到目标房间时，进入该状态，表示正在请求连接服务器。通常通过该状态进行应用界面的展示。
                } else if(reason == ZegoRoomStateChangedReason.LOGINED) {
                    hideCover();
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
                    //被服务器踢出房间。例如有相同用户名在其他地方登录房间导致本端被踢出房间，会进入该状态。
                } else if(reason == ZegoRoomStateChangedReason.LOGOUT) {
                    //登出房间成功。没有登录房间前默认为该状态，当调用 [logoutRoom] 登出房间成功或 [switchRoom] 内部登出当前房间成功后，进入该状态。
                } else if(reason == ZegoRoomStateChangedReason.LOGOUT_FAILED) {
                    //登出房间失败。当调用 [logoutRoom] 登出房间失败或 [switchRoom] 内部登出当前房间失败后，进入该状态。
                }
            }

            //用户推送音视频流的状态通知
            //用户推送音视频流的状态发生变更时，会收到该回调。如果网络中断导致推流异常，SDK 在重试推流的同时也会通知状态变化。
            @Override
            public void onPublisherStateUpdate(String streamID, ZegoPublisherState state, int errorCode, JSONObject extendedData) {
                super.onPublisherStateUpdate(streamID, state, errorCode, extendedData);
                Log.e(TAG, "onPublisherStateUpdate: state"+state  +"  errorCode:"+errorCode );
                if (errorCode != 0) {
                    //推流状态出错
                }
                if (state == ZegoPublisherState.PUBLISHING) {
                    //正在推流中
                } else if (state == ZegoPublisherState.NO_PUBLISH){
                    //未推流
                } else if (state == ZegoPublisherState.PUBLISH_REQUESTING){
                    //正在请求推流中
                }
            }
            //用户拉取音视频流的状态通知
            //用户拉取音视频流的状态发生变更时，会收到该回调。如果网络中断导致拉流异常，SDK 会自动进行重试。
            @Override
            public void onPlayerStateUpdate(String streamID, ZegoPlayerState state, int errorCode, JSONObject extendedData) {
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

                /*
                ZegoStreamQualityLevel.EXCELLENT, 网络质量极好
                ZegoStreamQualityLevel.GOOD, 网络质量好
                ZegoStreamQualityLevel.MEDIUM, 网络质量正常
                ZegoStreamQualityLevel.BAD, 网络质量差
                ZegoStreamQualityLevel.DIE, 网络异常
                ZegoStreamQualityLevel.UNKNOWN, 网络质量未知
                */
            }
        });

        // 开启音量监听（用于直播间“说话音波”）
        try {
            engine.startSoundLevelMonitor(200);
        } catch (Throwable ignore) {
        }
    }

    private boolean containsStreamId(ArrayList<ZegoStream> list, String streamId) {
        if (list == null || TextUtils.isEmpty(streamId)) return false;
        for (int i = 0; i < list.size(); i++) {
            ZegoStream s = list.get(i);
            if (s != null && streamId.equals(s.streamID)) {
                return true;
            }
        }
        return false;
    }

    private void removeStreamId(ArrayList<ZegoStream> list, String streamId) {
        if (list == null || TextUtils.isEmpty(streamId)) return;
        for (int i = list.size() - 1; i >= 0; i--) {
            ZegoStream s = list.get(i);
            if (s != null && streamId.equals(s.streamID)) {
                list.remove(i);
                return;
            }
        }
    }

    private void initZego() {
        ZegoEngineProfile profile = new ZegoEngineProfile();
        profile.appID = com.yunbao.common.Constants.ZEGO_ID;  // 请通过官网注册获取，格式为：1234567890L
        profile.appSign =com.yunbao.common.Constants.ZEGO_SIGN ; //请通过官网注册获取，格式为："0123456789012345678901234567890123456789012345678901234567890123"（共64个字符）
        profile.scenario = ZegoScenario.DEFAULT;  // 通用场景接入
        profile.application = CommonAppContext.getInstance();
        engine = ZegoExpressEngine.createEngine(profile, null);

        ZegoVideoConfig videoConfig = new ZegoVideoConfig(ZegoVideoConfigPreset.PRESET_360P);
        ZegoExpressEngine.getEngine().setVideoConfig(videoConfig);
    }

    /**
     * 声网sdk--> 开始/关闭 观众连麦推流
     *
     * @param isPush true开始推流 ，false结束推流
     */
    @Override
    public void toggleLinkMicPushAgora(boolean isPush) {
       if (engine != null) {
           if (isPush) {
               // 连麦只做音频：关闭摄像头，打开音频采集并确保麦克风未静音
               try {
                   engine.enableCamera(false);
               } catch (Throwable ignore) {
               }
               try {
                   engine.enableAudioCaptureDevice(true);
               } catch (Throwable ignore) {
               }
               try {
                   engine.muteMicrophone(false);
               } catch (Throwable ignore) {
               }
               // streamID 全局唯一，避免与主流/其他逻辑冲突
               String uid = CommonAppConfig.getInstance().getUid();
               engine.startPublishingStream("mic_" + uid);
           } else {
               engine.stopPublishingStream();
               try {
                   engine.muteMicrophone(true);
               } catch (Throwable ignore) {
               }
               // 还原摄像头状态，避免影响后续切换为主播开播（ZEGO 引擎状态会保留）
               try {
                   engine.enableCamera(true);
               } catch (Throwable ignore) {
               }
           }
       }
    }





    public void play(String url) {

    }

    /**
     * 开始播放
     *
     * @param url 流地址
     */
    @Override
    public void playAgora(String url, boolean isVideo, String zegoToken, String mStream, int liveUid) {
        mIsLive = !isVideo;
        mLiveUid = -1;

        myUserBean = CommonAppConfig.getInstance().getUserBean();
        ZegoUser user = new ZegoUser(myUserBean.getId()+ com.yunbao.common.Constants.LIVE_AUDIENCE, myUserBean.getId()+ com.yunbao.common.Constants.LIVE_AUDIENCE);
        ZegoRoomConfig roomConfig = new ZegoRoomConfig();
        roomConfig.token=zegoToken;
        //如果您使用 appsign 的方式鉴权，token 参数不需填写；如果需要使用更加安全的 鉴权方式： token 鉴权，请参考[如何从 AppSign 鉴权升级为 Token 鉴权](https://doc-zh.zego.im/faq/token_upgrade?product=ExpressVideo&platform=all)
        //roomConfig.token = ;
        // 只有传入 “isUserStatusNotify” 参数取值为 “true” 的 ZegoRoomConfig，才能收到 onRoomUserUpdate 回调。
        roomConfig.isUserStatusNotify = true;
        // roomID 由您本地生成,需保证 “roomID” 全局唯一。不同用户要登录同一个房间才能进行通话
        String roomID = "videoroom_"+ liveUid;
        engine.logoutRoom();
        // 登录房间
        engine.loginRoom(roomID, user, roomConfig, (int error, JSONObject extendedData)->{
            // 登录房间结果，如果仅关注登录结果，关注此回调即可
            if (error == 0) {
                // 登录成功
                // 开始推流
                // 用户调用 loginRoom 之后再调用此接口进行推流
                // 在同一个 AppID 下，开发者需要保证“streamID” 全局唯一，如果不同用户各推了一条 “streamID” 相同的流，后推流的用户会推流失败。
                if (mVideoView != null) {
                    mVideoView.setTranslationX(100000);
                }
                if (isVideo) {
                    Log.e("ToastAdd", "onRoomStreamUpdate: isVideo");

                    mShowVideoFirstFrame = false;
                    ZegoCanvas playCanvas = new ZegoCanvas(findViewById(R.id.live_view));
                    playCanvas.viewMode = ZegoViewMode.ASPECT_FILL;
                    engine.startPlayingStream(mStream, playCanvas);

                }else {
                    mLiveUid = liveUid;
                    engine.startPlayingStream(mStream);

                    Log.e("ToastAdd", "onRoomStreamUpdate: notVideo");

                }
            } else {
                // 登录失败，请参考 errorCode 说明 https://doc-zh.zego.im/article/4378
                ToastUtil.show("登录失败"+error);

            }
        });
    }


    /**
     * 调整视频播放画面宽高
     */
    private void changeVideoSize(boolean landscape) {
        if (mVideoWidth > 0 && mVideoHeight > 0) {
            float videoRatio = mVideoWidth / mVideoHeight;
            float p1 = mParentView.getWidth();
            float p2 = mParentView.getHeight();
            float parentWidth = p1;
            float parentHeight = p2;
            if (landscape) {
                parentWidth = Math.max(p1, p2);
                parentHeight = Math.min(p1, p2);
            } else {
                parentWidth = Math.min(p1, p2);
                parentHeight = Math.max(p1, p2);
            }
//            L.e("changeVideoSize", "mVideoWidth----->" + mVideoWidth + "  mVideoHeight------>" + mVideoHeight);
//            L.e("changeVideoSize", "parentWidth----->" + parentWidth + "  parentHeight------>" + parentHeight);
            float parentRatio = parentWidth / parentHeight;
            if (videoRatio != parentRatio) {
                FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) mVideoView.getLayoutParams();
                if (videoRatio > 10f / 16f && videoRatio > parentRatio) {
                    p.width = ViewGroup.LayoutParams.MATCH_PARENT;
                    p.height = (int) (parentWidth / videoRatio);
                    p.gravity = Gravity.CENTER;
                } else {
                    p.width = (int) (parentHeight * videoRatio);
                    p.height = ViewGroup.LayoutParams.MATCH_PARENT;
                    p.gravity = Gravity.CENTER;
                }
                mVideoView.requestLayout();
//                View innerView = mVideoView.getVideoView();
//                if (innerView != null) {
//                    ViewGroup.LayoutParams innerLp = innerView.getLayoutParams();
//                    innerLp.width = ViewGroup.LayoutParams.MATCH_PARENT;
//                    innerLp.height = ViewGroup.LayoutParams.MATCH_PARENT;
//                    innerView.setLayoutParams(innerLp);
//                }
                ((LiveAudienceActivity) mContext).onVideoHeightChanged(p.height, mRootHeight);
            }
        }
    }

    /**
     * 调整直播播放画面宽高
     */
    private void changeLiveSize(boolean landscape) {
        if (mChangeToLeft || mChangeToAnchorLinkMic) {
            return;
        }
        if (mVideoWidth > 0 && mVideoHeight > 0) {
            float videoRatio = mVideoWidth / mVideoHeight;
            float p1 = mParentView.getWidth();
            float p2 = mParentView.getHeight();
            float parentWidth = p1;
            float parentHeight = p2;
            if (landscape) {
                parentWidth = Math.max(p1, p2);
                parentHeight = Math.min(p1, p2);
            } else {
                parentWidth = Math.min(p1, p2);
                parentHeight = Math.max(p1, p2);
            }
//            L.e("changeVideoSize", "mVideoWidth----->" + mVideoWidth + "  mVideoHeight------>" + mVideoHeight);
//            L.e("changeVideoSize", "parentWidth----->" + parentWidth + "  parentHeight------>" + parentHeight);
            float parentRatio = parentWidth / parentHeight;
            if (videoRatio != parentRatio) {
                FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) mLiveView.getLayoutParams();
                if (videoRatio > 10f / 16f && videoRatio > parentRatio) {
                    p.width = ViewGroup.LayoutParams.MATCH_PARENT;
                    p.height = (int) (parentWidth / videoRatio);
                    p.gravity = Gravity.CENTER;
                } else {
                    p.width = (int) (parentHeight * videoRatio);
//                    p.width = ViewGroup.LayoutParams.MATCH_PARENT;
                    p.height = ViewGroup.LayoutParams.MATCH_PARENT;
                    p.gravity = Gravity.CENTER;
                }
                mLiveView.requestLayout();
                if (!mChangeToAnchorLinkMic) {
                    ((LiveAudienceActivity) mContext).onVideoHeightChanged(p.height, mRootHeight);
                }
            }
        }
    }

    @Override
    public void changeSize(boolean landscape) {
        if (mIsLive) {
            changeLiveSize(landscape);
        } else {
            changeVideoSize(landscape);
        }
    }

    @Override
    public void hideCover() {
        if (mCover != null && mCover.getAlpha() != 0f) {
            LogUtil.e(TAG, "隐藏封面---hideCover--->");
            mCover.animate().alpha(0).setDuration(500).start();
        }
    }

    @Override
    public void setCover(String coverUrl) {
        if (mCover != null) {
            ImgLoader.displayBlur(mContext, coverUrl, mCover);
        }
    }

    /**
     * 循环播放
     */
    private void replay() {
//        if (mVodPlayer != null) {
//            mVodPlayer.seek(0);
//            mVodPlayer.resume();
//        }
    }


    /**
     * 暂停播放
     */
    @Override
    public void pausePlay() {
        if (!mPausedPlay) {
            mPausedPlay = true;
            if (!mPaused) {
//                if (mLivePlayer != null) {
//                    mLivePlayer.setPlayoutVolume(0);
//                }
               engine.muteAllPlayAudioStreams(true);

            }
            if (mCover != null) {
                mCover.setAlpha(1f);
                if (mCover.getVisibility() != View.VISIBLE) {
                    mCover.setVisibility(View.VISIBLE);
                }
            }
        }
    }

    /**
     * 暂停播放后恢复
     */
    @Override
    public void resumePlay() {
        if (mPausedPlay) {
            mPausedPlay = false;
            if (!mPaused) {
//                if (mLivePlayer != null) {
//                    mLivePlayer.setPlayoutVolume(100);
//                }
                engine.muteAllPlayAudioStreams(false);
            }
            hideCover();
        }
    }


    @Override
    public void stopPlay() {
        mChangeToLeft = false;
        mChangeToAnchorLinkMic = false;
        mLinkMicAudienceUid = 0;
        mLinkMicAnchorUid = 0;
        if (mVideoHandler != null) {
            mVideoHandler.removeCallbacksAndMessages(null);
        }
        if (mCover != null) {
            mCover.setAlpha(1f);
            if (mCover.getVisibility() != View.VISIBLE) {
                mCover.setVisibility(View.VISIBLE);
            }
        }
        LogUtil.e(TAG, "stopPlay-------->");
        if (engine != null) {
            engine.logoutRoom();
            /*if (mOtherAnchorRtcConnection != null) {
                mEngine.leaveChannelEx(mOtherAnchorRtcConnection);
                mOtherAnchorRtcConnection = null;
            }*/
            engine.stopPreview();
        }


        if (mVideoView != null) {
            mVideoView.setTranslationX(100000);
        }
        mShowVideoFirstFrame = false;
    }

    @Override
    public void release() {
        if (engine != null) {
            engine.setEventHandler(null);

            engine.logoutRoom();
            /*if (mOtherAnchorRtcConnection != null) {
                mEngine.leaveChannelEx(mOtherAnchorRtcConnection);
                mOtherAnchorRtcConnection = null;
            }*/
            engine.stopPreview();
         //   mLiveHandler.post(RtcEngine::destroy);
        }
        engine = null;
        if (mVideoHandler != null) {
            mVideoHandler.removeCallbacksAndMessages(null);
        }
        mVideoHandler = null;

        LogUtil.e(TAG, "release------->");
    }


    @Override
    public ViewGroup getSmallContainer() {
        return mSmallContainer;
    }


    @Override
    public ViewGroup getRightContainer() {
        return mRightContainer;
    }

    @Override
    public ViewGroup getPkContainer() {
        return mPkContainer;
    }

    @Override
    public void changeToLeft() {
        mChangeToLeft = true;
        if (mLiveView != null) {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) mLiveView.getLayoutParams();
            params.width = ScreenDimenUtil.getInstance().getScreenWidth() / 2;
            params.height = DpUtil.dp2px(250);
            params.topMargin = DpUtil.dp2px(130);
            params.gravity = Gravity.TOP;
            mLiveView.setLayoutParams(params);
        }
        if (mLoading != null && mLeftContainer != null) {
            ViewParent viewParent = mLoading.getParent();
            if (viewParent != null) {
                ((ViewGroup) viewParent).removeView(mLoading);
            }
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(DpUtil.dp2px(24), DpUtil.dp2px(24));
            params.gravity = Gravity.CENTER;
            mLoading.setLayoutParams(params);
            mLeftContainer.addView(mLoading);
        }
        //连麦时，显示右侧直播视图
        if (mRightContainer.getVisibility() != View.VISIBLE) {
            mRightContainer.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void changeToBig() {
        mChangeToLeft = false;
        if (mLiveView != null) {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) mLiveView.getLayoutParams();
            params.width = ViewGroup.LayoutParams.MATCH_PARENT;
            params.height = ViewGroup.LayoutParams.MATCH_PARENT;
            params.topMargin = 0;
            mLiveView.setLayoutParams(params);
        }
        if (mLoading != null && mRoot != null) {
            ViewParent viewParent = mLoading.getParent();
            if (viewParent != null) {
                ((ViewGroup) viewParent).removeView(mLoading);
            }
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(DpUtil.dp2px(24), DpUtil.dp2px(24));
            params.gravity = Gravity.CENTER;
            mLoading.setLayoutParams(params);
            mRoot.addView(mLoading);
        }
        //断麦时，隐藏右侧直播视图
        if (mRightContainer.getVisibility() == View.VISIBLE) {
            mRightContainer.setVisibility(View.GONE);
        }
    }

    @Override
    public void onResume() {
        if (!mPausedPlay && mPaused) {
//            if (mLivePlayer != null) {
//                mLivePlayer.setPlayoutVolume(100);
//            }
            if (engine != null) {
                engine.muteAllPlayAudioStreams(false);
            }
        }
        mPaused = false;
    }

    @Override
    public void onPause() {
        if (!mPausedPlay) {
//            if (mLivePlayer != null) {
//                mLivePlayer.setPlayoutVolume(0);
//            }
            if (engine != null) {
                engine.muteAllPlayAudioStreams(true);
            }
        }
        mPaused = true;
    }

    @Override
    public void onDestroy() {
        if (engine!=null) {
            engine.setEventHandler(null);
            engine.logoutRoom();
        }
        EventBus.getDefault().unregister(this);
        release();
        super.onDestroy();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void muteEvent(MuteAnchorBEvent e) {
        mute=e.isMute();
        Log.e("mute", "muteEvent: "+mute+pkStream );
        engine.mutePlayStreamAudio(pkStream,mute);

    }

    /**
     * 设置主播连麦模式
     *
     * @param anchorLinkMic
     */
    @Override
    public void setAnchorLinkMic(final boolean anchorLinkMic, int delayTime) {
        if (mLiveView == null) {
            return;
        }
        if (delayTime < 0) {
            delayTime = 0;
        }
        if (delayTime > 0) {
            if (mVideoHandler == null) {
                mVideoHandler = new Handler();
            }
            mVideoHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    mChangeToAnchorLinkMic = anchorLinkMic;
                    FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) mLiveView.getLayoutParams();
                    if (anchorLinkMic) {
                        params.width = ScreenDimenUtil.getInstance().getScreenWidth() / 2;
                        params.height = DpUtil.dp2px(250);
                        params.topMargin = DpUtil.dp2px(130);
                        params.gravity = Gravity.TOP;
                    } else {
                        params.width = ViewGroup.LayoutParams.MATCH_PARENT;
                        params.height = ViewGroup.LayoutParams.MATCH_PARENT;
                        params.topMargin = 0;
                        params.gravity = Gravity.CENTER;
                    }
                    mLiveView.setLayoutParams(params);
                }
            }, delayTime);
        } else {
            mChangeToAnchorLinkMic = anchorLinkMic;
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) mLiveView.getLayoutParams();
            if (anchorLinkMic) {
                params.width = ScreenDimenUtil.getInstance().getScreenWidth() / 2;
                params.height = DpUtil.dp2px(250);
                params.topMargin = DpUtil.dp2px(130);
                params.gravity = Gravity.TOP;
            } else {
                params.width = ViewGroup.LayoutParams.MATCH_PARENT;
                params.height = ViewGroup.LayoutParams.MATCH_PARENT;
                params.topMargin = 0;
                params.gravity = Gravity.CENTER;
            }
            mLiveView.setLayoutParams(params);
        }
    }

    /**
     * 主播连麦断开
     */
    public void onAnchorLinkMicClose() {
        if (mLinkMicAnchorUid != 0) {
            LogUtil.e(TAG, "IRtcEngineEventHandler---主播连麦断开--->" + mLinkMicAnchorUid);
            if (mRightContainer != null) {
                mRightContainer.removeAllViews();
            }
            mLinkMicAnchorUid = 0;
            findViewById(R.id.rl_right).setVisibility(View.GONE);
             /*   engine.muteAllPlayVideoStreams(mute);
                engine.muteAllPlayAudioStreams(mute);*/
            engine.mutePlayStreamAudio(pkStream,false);

        }
    }

    /**
     * 主播连麦开始
     */
    public void onAnchorLinkMicStart(int pkUid,String stream) {
        onAnchorLinkMic(pkUid,stream, false);
    }


    private String pkStream;

    /**
     * 声网sdk--> 主播与其他主播连麦
     *
     * @param pkUid 对方主播的uid
     */
    private void onAnchorLinkMic(int pkUid,String  stream, boolean fromAgoraHandler) {


        if (mLinkMicAnchorUid == 0) {
            if (fromAgoraHandler) {
                LogUtil.e(TAG, "IRtcEngineEventHandler---主播连麦--声网OnUserJoined--->" + pkUid);
            } else {
                LogUtil.e(TAG, "IRtcEngineEventHandler---主播连麦---socket--->" + pkUid);
            }
            pkStream=stream;
            mLinkMicAnchorUid = pkUid;
            if (mLiveHandler != null) {
                mLiveHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (engine != null) {

                            ZegoCanvas playCanvas = new ZegoCanvas(findViewById(R.id.texture_right));
                            findViewById(R.id.rl_right).setVisibility(View.VISIBLE);
                            playCanvas.viewMode = ZegoViewMode.ASPECT_FILL;
                            engine.startPlayingStream(stream, playCanvas);

                      //    TextureView textureView = new TextureView(mContext);
                      //    mRightContainer.removeAllViews();
                      //    mRightContainer.addView(textureView, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                      //    ZegoCanvas playCanvas = new ZegoCanvas(textureView);
                      //    playCanvas.viewMode=ZegoViewMode.ASPECT_FILL;
                      //  engine.startPlayingStream(stream, playCanvas);
                        }
                    }
                });
            }
        }
    }


}
