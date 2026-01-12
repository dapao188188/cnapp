package com.yunbao.live.views;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Message;
import android.text.TextUtils;
import android.util.Log;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.makeramen.roundedimageview.RoundedImageView;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.custom.ItemDecoration;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.FileDownloadCallback;
import com.yunbao.common.utils.DownloadUtil;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.MD5Util;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.activity.LiveAudienceActivity;
import com.yunbao.live.adapter.LiveVideoLinkMicAdapter;
import com.yunbao.live.adapter.LiveVoiceLinkMicAdapter;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.live.bean.LiveVoiceGiftBean;
import com.yunbao.live.bean.LiveVoiceLinkMicBean;
import com.yunbao.live.bean.LiveVoiceMixUserBean;
import com.yunbao.live.floatwindow.FloatWindowUtil;
import com.yunbao.live.interfaces.LivePushListener;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import im.zego.zegoexpress.ZegoExpressEngine;
import im.zego.zegoexpress.ZegoMediaPlayer;
import im.zego.zegoexpress.callback.IZegoEventHandler;
import im.zego.zegoexpress.callback.IZegoMediaPlayerLoadResourceCallback;
import im.zego.zegoexpress.constants.ZegoPublisherState;
import im.zego.zegoexpress.constants.ZegoRoomStateChangedReason;
import im.zego.zegoexpress.constants.ZegoScenario;
import im.zego.zegoexpress.constants.ZegoUpdateType;
import im.zego.zegoexpress.constants.ZegoVideoConfigPreset;
import im.zego.zegoexpress.entity.ZegoEngineProfile;
import im.zego.zegoexpress.entity.ZegoRoomConfig;
import im.zego.zegoexpress.entity.ZegoStream;
import im.zego.zegoexpress.entity.ZegoUser;
import im.zego.zegoexpress.entity.ZegoVideoConfig;

public class LiveChatRoomLinkZegoViewHolder extends AbsLiveChatRoomLinkMicViewHolder {

    private static final String TAG = "LiveChatRoomLinkMicAgoraViewHolder";
    private int mUserCount = 8;
    private List<LiveVoiceLinkMicBean> mList;
    private RefreshAdapter mAdapter;
    private LivePushListener mLivePushListener;
    private Handler mHandler;
    private boolean mPushMute;
    private boolean mPaused;
    private boolean mCameraReady;
    private boolean mPushSucceed;//是否推流成功
    private TextureView[] mTextureViewArr;
    private ImageView[] mCoverArr;
    private Drawable mBgDrawable;
    private View mRootContainer;
    private boolean mChatRoomTypeVideo;
    private int mLiveUid;
    private int mUid;
    private boolean mIsAnchor = false;
    private RoundedImageView ivAvatar;
    private TextView tvOnline;
    public ZegoExpressEngine engine;
    public ArrayList<ZegoStream> alUserStream;
    private UserBean myUserBean;
    private ZegoMediaPlayer mediaplayer;
    private TextureView textureView;
    private boolean mVideoPaused;
    private MediaPlayer mMediaPlayer;
    private ImageView bgImage;
    private com.yunbao.live.custom.VoiceWaveBackgroundView mWaveBgView;
    private long mLastWaveTs;
    private final java.util.HashMap<String, Long> mUserWaveTs = new java.util.HashMap<>();



    public LiveChatRoomLinkZegoViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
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

    @Override
    public Boolean getAnchor() {
        return mIsAnchor;
    }

    @Override
    public void setAnchor(Boolean anchor) {
        mIsAnchor = anchor;
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_live_chatroom_link_mic_agora;
    }

    @Override
    public void setLiveBean(LiveBean liveBean) {
        if (liveBean != null) {
            ImgLoader.display(mContext, liveBean.getAvatar(), ivAvatar);
        }
    }

    @Override
    public void setIsOnline(boolean isOnline) {
        if (isOnline) {
            tvOnline.setVisibility(View.GONE);
        } else {
            tvOnline.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void init() {
        LogUtil.e("liveChatRoomLinkss", "init: ");
        mUid = Integer.parseInt(CommonAppConfig.getInstance().getUid());

        textureView = findViewById(R.id.bg_video_view);
        mWaveBgView = findViewById(R.id.voice_wave_bg);
        tvOnline = findViewById(R.id.tv_online);
        tvOnline.setVisibility(View.GONE);
        ivAvatar = findViewById(R.id.avatar);
        /*if (liveBean!=null) {
            ImgLoader.display(mContext, liveBean.getAvatar(), ivAvatar);
        }*/
        bgImage = findViewById(R.id.bg_image);
        // 不设置任何默认背景图：只显示后台下发的 bg_pic/bg_video；拉取失败保持空白
        bgImage.setImageDrawable(null);
        bgImage.setVisibility(View.INVISIBLE);
        mBgDrawable = new ColorDrawable(Color.TRANSPARENT);
        mList = new ArrayList<>();
        mRootContainer = findViewById(R.id.voice_link_mic_container);
        if (mIsAnchor) {
            mLiveUid = mUid;
        } else {
            mRootContainer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mContext instanceof LiveAudienceActivity) {
                        ((LiveAudienceActivity) mContext).light();
                    }
                }
            });
        }
        mHandler = new Handler();


        ZegoEngineProfile profile = new ZegoEngineProfile();
        profile.appID = com.yunbao.common.Constants.ZEGO_ID;  // 请通过官网注册获取，格式为：1234567890L
        profile.appSign =com.yunbao.common.Constants.ZEGO_SIGN ; //请通过官网注册获取，格式为："0123456789012345678901234567890123456789012345678901234567890123"（共64个字符）
        profile.scenario = ZegoScenario.DEFAULT;  // 通用场景接入
        profile.application = CommonAppContext.getInstance();
        engine = ZegoExpressEngine.createEngine(profile, null);

        ZegoVideoConfig videoConfig = new ZegoVideoConfig(ZegoVideoConfigPreset.PRESET_360P);
        ZegoExpressEngine.getEngine().setVideoConfig(videoConfig);

        engine.setEventHandler(new IZegoEventHandler() {
            @Override
            public void onCapturedSoundLevelUpdate(float soundLevel) {
                super.onCapturedSoundLevelUpdate(soundLevel);
                if (!mChatRoomTypeVideo) {
                    triggerWaveForLocal(soundLevel);
                }
            }

            @Override
            public void onRemoteSoundLevelUpdate(java.util.HashMap<String, Float> soundLevels) {
                super.onRemoteSoundLevelUpdate(soundLevels);
                if (soundLevels == null || soundLevels.isEmpty()) {
                    return;
                }
                if (!mChatRoomTypeVideo) {
                    triggerWaveForRemote(soundLevels);
                }
            }

            @Override
            // 房间内其他用户推流/停止推流时，我们会在这里收到相应用户的音视频流增减的通知
            public void onRoomStreamUpdate(String roomID, ZegoUpdateType updateType, ArrayList<ZegoStream> streamList, org.json.JSONObject extendedData) {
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
                        // 修复：不要用 contains(myUid) 过滤，避免 uid 前缀/包含关系导致误判
                        if (!userID.equals(myUid + Constants.LIVE_ANCHOR) && !userID.equals(myUid + Constants.LIVE_AUDIENCE)) {
                            alUserStream.add(stream);
                            if (engine != null) {
                                engine.startPlayingStream(playStreamID);
                            }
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
                            if (engine != null) {
                                engine.stopPlayingStream(removedId);
                            }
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
            public void onRoomStateChanged(String roomID, ZegoRoomStateChangedReason reason, int i, org.json.JSONObject jsonObject) {
                super.onRoomStateChanged(roomID, reason, i, jsonObject);
                if (reason == ZegoRoomStateChangedReason.LOGINING) {
                    // 正在登录房间。当调用 [loginRoom] 登录房间或 [switchRoom] 切换到目标房间时，进入该状态，表示正在请求连接服务器。通常通过该状态进行应用界面的展示。
                } else if (reason == ZegoRoomStateChangedReason.LOGINED) {
                    //登录房间成功。当登录房间或切换房间成功后，进入该状态，表示登录房间已经成功，用户可以正常收到房间内的其他用户和所有流信息增删的回调通知。
                    //只有当房间状态是登录成功或重连成功时，推流（startPublishingStream）、拉流（startPlayingStream）才能正常收发音视频
                } else if (reason == ZegoRoomStateChangedReason.LOGIN_FAILED) {
                    //登录房间失败。当登录房间或切换房间失败后，进入该状态，表示登录房间或切换房间已经失败，例如 AppID 或 Token 不正确等。
                } else if (reason == ZegoRoomStateChangedReason.RECONNECTING) {
                    //房间连接临时中断。如果因为网络质量不佳产生的中断，SDK 会进行内部重试。
                } else if (reason == ZegoRoomStateChangedReason.RECONNECTED) {
                    //房间重新连接成功。如果因为网络质量不佳产生的中断，SDK 会进行内部重试，重连成功后进入该状态。
                } else if (reason == ZegoRoomStateChangedReason.RECONNECT_FAILED) {
                    //房间重新连接失败。如果因为网络质量不佳产生的中断，SDK 会进行内部重试，重连失败后进入该状态。
                } else if (reason == ZegoRoomStateChangedReason.KICK_OUT) {
                    if (LiveChatRoomPlayUtil.getInstance().isKeepAlive()) {
                        FloatWindowUtil.getInstance().release();
                    }
                    //被服务器踢出房间。例如有相同用户名在其他地方登录房间导致本端被踢出房间，会进入该状态。
                } else if (reason == ZegoRoomStateChangedReason.LOGOUT) {
                    if (LiveChatRoomPlayUtil.getInstance().isKeepAlive()) {
                        FloatWindowUtil.getInstance().release();
                    }
                    //登出房间成功。没有登录房间前默认为该状态，当调用 [logoutRoom] 登出房间成功或 [switchRoom] 内部登出当前房间成功后，进入该状态。
                } else if (reason == ZegoRoomStateChangedReason.LOGOUT_FAILED) {
                    //登出房间失败。当调用 [logoutRoom] 登出房间失败或 [switchRoom] 内部登出当前房间失败后，进入该状态。
                }
            }

            //用户推送音视频流的状态通知
            //用户推送音视频流的状态发生变更时，会收到该回调。如果网络中断导致推流异常，SDK 在重试推流的同时也会通知状态变化。
            @Override
            public void onPublisherStateUpdate(String streamID, ZegoPublisherState state, int errorCode, org.json.JSONObject extendedData) {
                super.onPublisherStateUpdate(streamID, state, errorCode, extendedData);
                Log.e(TAG, "onPublisherStateUpdate: state" + state + "  errorCode:" + errorCode);
                if (errorCode != 0) {
                    //推流状态出错
                }
                if (state == ZegoPublisherState.PUBLISHING) {
                    //正在推流中
                    if (!mPushSucceed) {
                        mPushSucceed = true;
                        if (mLivePushListener != null) {
                            mLivePushListener.onPushStart();
                        }
                        LogUtil.e(TAG, "IRtcEngineEventHandler--->推流成功");
                    }
                } else if (state == ZegoPublisherState.NO_PUBLISH) {
                    //未推流
                } else if (state == ZegoPublisherState.PUBLISH_REQUESTING) {
                    //正在请求推流中
                }
            }

        });
        // 开启音量监听（用于语音聊天室“说话波浪”）
        try {
            engine.startSoundLevelMonitor(200);
        } catch (Throwable ignore) {
        }
        //设置同一个engine
    }

    private void triggerWaveForLocal(float soundLevel) {
        if (mWaveBgView == null) return;
        if (soundLevel < 8f) return;
        long now = android.os.SystemClock.uptimeMillis();
        if (now - mLastWaveTs < 180) return;
        mLastWaveTs = now;
        int color = mWaveBgView.colorForKey(CommonAppConfig.getInstance().getUid());
        mWaveBgView.pulse(color, 0.55f);
    }

    private void triggerWaveForRemote(java.util.HashMap<String, Float> soundLevels) {
        if (mWaveBgView == null) return;
        long now = android.os.SystemClock.uptimeMillis();
        for (java.util.Map.Entry<String, Float> e : soundLevels.entrySet()) {
            String key = e.getKey();
            Float lv = e.getValue();
            if (key == null || lv == null) continue;
            if (lv < 10f) continue;
            Long last = mUserWaveTs.get(key);
            if (last != null && now - last < 220) continue;
            mUserWaveTs.put(key, now);
            String uid = key.replaceAll("[^0-9].*$", "");
            if (TextUtils.isEmpty(uid)) {
                uid = key;
            }
            int color = mWaveBgView.colorForKey(uid);
            mWaveBgView.pulse(color, 0.70f);
        }
    }

    public void playBG(boolean isImage, String url) {
        // 语音聊天室：默认保持干净（使用 VoiceWaveBackgroundView 的轻动效+说话波浪），不显示服务端背景图/视频
        if (!mChatRoomTypeVideo) {
            if (textureView != null) {
                textureView.setVisibility(View.INVISIBLE);
            }
            if (bgImage != null) {
                bgImage.setImageDrawable(null);
                bgImage.setVisibility(View.INVISIBLE);
            }
            return;
        }
        if (TextUtils.isEmpty(url)) {
            return;
        }
        if (isImage) {
            if (textureView != null && textureView.getVisibility() == View.VISIBLE) {
                textureView.setVisibility(View.INVISIBLE);
            }
            if (bgImage != null && bgImage.getVisibility() == View.INVISIBLE) {
                bgImage.setVisibility(View.VISIBLE);
            }
            if (bgImage != null) {
                // 清理旧图，避免加载失败时仍显示旧背景/默认图
                bgImage.setImageDrawable(null);
            }
            ImgLoader.displayDrawable(mContext, url, new ImgLoader.DrawableCallback() {
                @Override
                public void onLoadSuccess(Drawable drawable) {
                    bgImage.setImageDrawable(drawable);
                }

                @Override
                public void onLoadFailed() {
                    if (bgImage != null) {
                        bgImage.setImageDrawable(null);
                        bgImage.setVisibility(View.INVISIBLE);
                    }
                }
            });
        } else {
            if (textureView != null && textureView.getVisibility() == View.INVISIBLE) {
                textureView.setVisibility(View.VISIBLE);
            }
            if (bgImage != null && bgImage.getVisibility() == View.VISIBLE) {
                bgImage.setVisibility(View.INVISIBLE);
            }
            String videoFileName = MD5Util.getMD5(url);
            if (TextUtils.isEmpty(videoFileName)) {
                return;
            }
            File file = new File(mContext.getCacheDir(), videoFileName);
            if (file.exists()) {
                playBGVideo(file);
            } else {
                downloadAdFile(url, videoFileName);
            }
        }
    }

    /**
     * 播放视频
     */
    private void playBGVideo(File videoFile) {
        if (textureView == null || !videoFile.exists()) {
            return;
        }
        releaseVideo();

        if (textureView.isAvailable()) {
            playWithMediaPlayer(Uri.fromFile(videoFile), new Surface(textureView.getSurfaceTexture()));
        } else {
            textureView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
                @Override
                public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
                    playWithMediaPlayer(Uri.fromFile(videoFile), new Surface(surface));
                }

                @Override public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int width, int height) {}
                @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) { return true; }
                @Override public void onSurfaceTextureUpdated(SurfaceTexture surface) {}
            });
        }
    }

    /**
     * 使用 MediaPlayer 播放视频
     */
    private void playWithMediaPlayer(Uri uri, Surface surface) {
        try {
            mMediaPlayer = new MediaPlayer();
            mMediaPlayer.setDataSource(mContext, uri);
            mMediaPlayer.setSurface(surface);
            mMediaPlayer.setLooping(true);
            mMediaPlayer.setVolume(1f, 1f); // 设置静音为 0f
            mMediaPlayer.setOnPreparedListener(mp -> {
                mp.start();
                adjustTextureViewSize(mp.getVideoWidth(), mp.getVideoHeight());
            });
            mMediaPlayer.prepareAsync();
        } catch (IOException e) {
            e.printStackTrace();
            ToastUtil.show(WordUtil.getString(R.string.live_play_error));
        }
    }

    /**
     * 调整 TextureView 等比裁剪铺满
     */
    private void adjustTextureViewSize(int videoWidth, int videoHeight) {
        if (textureView == null || videoWidth == 0 || videoHeight == 0) return;

        int viewWidth = textureView.getWidth();
        int viewHeight = textureView.getHeight();

        float scaleX = 1f;
        float scaleY = 1f;

        float videoRatio = (float) videoWidth / videoHeight;
        float viewRatio = (float) viewWidth / viewHeight;

        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio;
        } else {
            scaleY = viewRatio / videoRatio;
        }

        Matrix matrix = new Matrix();
        matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f);
        textureView.setTransform(matrix);
        textureView.invalidate();
    }

    /**
     * 下载视频
     */
    private void downloadAdFile(String url, String fileName) {
        new DownloadUtil("bg_video").download(mContext.getCacheDir(), fileName, url, new FileDownloadCallback() {
            @Override
            public void onSuccess(File file) {
                playBGVideo(file);
            }

            @Override
            public void onError(Throwable e) {
            }
        });
    }

    /**
     * 释放播放器
     */
    private void releaseVideo() {
        if (mMediaPlayer != null) {
            try {
                mMediaPlayer.stop();
            } catch (Exception ignored) {}
            mMediaPlayer.release();
            mMediaPlayer = null;
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        releaseVideo();
    }

    public void setChatRoomType(int chatRoomType, UserBean anchorInfo) {

        Log.e("liveChatRoomLinkss", "setChatRoomType: ");

        mChatRoomTypeVideo = chatRoomType == Constants.CHAT_ROOM_TYPE_VIDEO;


        if (chatRoomType == Constants.CHAT_ROOM_TYPE_VOICE) {
            mUserCount = 8;
            for (int i = 0; i < mUserCount; i++) {
                mList.add(new LiveVoiceLinkMicBean());
            }
            RecyclerView recyclerView = findViewById(R.id.recyclerView);
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) recyclerView.getLayoutParams();
            lp.topMargin = DpUtil.dp2px(220);
            lp.leftMargin = DpUtil.dp2px(20);
            lp.rightMargin = DpUtil.dp2px(95);
            recyclerView.setLayoutParams(lp);
            // 8麦位：一排4个，共2排
            recyclerView.setLayoutManager(new GridLayoutManager(mContext, 4, GridLayoutManager.VERTICAL, false));
            mAdapter = new LiveVoiceLinkMicAdapter(mContext, mList, mIsAnchor);
            recyclerView.setAdapter(mAdapter);
        } else {
            mUserCount = 6;
            for (int i = 0; i < mUserCount; i++) {
                mList.add(new LiveVoiceLinkMicBean());
            }
            mTextureViewArr = new TextureView[mUserCount];
            mTextureViewArr[0] = findViewById(R.id.camera_preview_0);
            mTextureViewArr[1] = findViewById(R.id.camera_preview_1);
            mTextureViewArr[2] = findViewById(R.id.camera_preview_2);
            mTextureViewArr[3] = findViewById(R.id.camera_preview_3);
            mTextureViewArr[4] = findViewById(R.id.camera_preview_4);
            mTextureViewArr[5] = findViewById(R.id.camera_preview_5);
            mCoverArr = new ImageView[mUserCount];
            mCoverArr[1] = findViewById(R.id.cover_1);
            mCoverArr[2] = findViewById(R.id.cover_2);
            mCoverArr[3] = findViewById(R.id.cover_3);
            mCoverArr[4] = findViewById(R.id.cover_4);
            mCoverArr[5] = findViewById(R.id.cover_5);
            if (mRootContainer != null) {
                mRootContainer.post(new Runnable() {
                    @Override
                    public void run() {
                        int w = mRootContainer.getWidth();
                        int h = mRootContainer.getHeight();
                        int[] location = new int[2];
                        for (int i = 0; i < mUserCount; i++) {
                            if (mCoverArr[i] != null) {
                                mCoverArr[i].getLocationInWindow(location);
                                ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) mCoverArr[i].getLayoutParams();
                                lp.width = w;
                                lp.height = h;
                                lp.leftMargin = -location[0];
                                lp.topMargin = -location[1];
                                mCoverArr[i].requestLayout();
                                mCoverArr[i].setImageDrawable(mBgDrawable);
                            }
                        }
                    }
                });
            }

            LiveVoiceLinkMicBean anchorBean = mList.get(0);
            if (anchorBean != null) {
                anchorBean.setUid(anchorInfo.getId());
                anchorBean.setAvatar(anchorInfo.getAvatar());
                anchorBean.setUserName(anchorInfo.getUserNiceName());
                anchorBean.setStatus(Constants.VOICE_CTRL_OPEN);
            }
            RecyclerView recyclerView = findViewById(R.id.recyclerView);
            recyclerView.setLayoutManager(new GridLayoutManager(mContext, 3, GridLayoutManager.VERTICAL, false));
            ItemDecoration decoration = new ItemDecoration(mContext, 0x00000000, 1, 1);
            decoration.setOnlySetItemOffsetsButNoDraw(true);
            recyclerView.addItemDecoration(decoration);
            mAdapter = new LiveVideoLinkMicAdapter(mContext, mList);
            recyclerView.setAdapter(mAdapter);
            findViewById(R.id.group_preview).setVisibility(View.VISIBLE);
            findViewById(R.id.rl_ava_container).setVisibility(View.GONE);
        }
    }


    public void setVideoCoversVisible() {

        Log.e("liveChatRoomLinkss", "setVideoCoversVisible: ");

        if ((((LiveActivity) mContext).isChatRoomTypeVideo()) && mCoverArr != null && mList != null) {
            for (int i = 0; i < mCoverArr.length; i++) {
                if (mCoverArr[i] != null) {
                    LiveVoiceLinkMicBean bean = mList.get(i);
                    if (bean != null) {
                        if (bean.getStatus() == Constants.VOICE_CTRL_CLOSE || bean.getStatus() == Constants.VOICE_CTRL_OPEN) {
                            if (mCoverArr[i].getVisibility() != View.INVISIBLE) {
                                mCoverArr[i].setVisibility(View.INVISIBLE);
                            }
                        } else {
                            if (mCoverArr[i].getVisibility() != View.VISIBLE) {
                                mCoverArr[i].setVisibility(View.VISIBLE);
                            }
                        }
                    }
                }
            }
        }
    }


    public TextureView getFirstPreview() {
        Log.e("liveChatRoomLinkss", "getFirstPreview: ");

        return mTextureViewArr[0];
    }


    /**
     * 用户上麦
     *
     * @param toUid    上麦人员的uid
     * @param toName   上麦人员的name
     * @param toAvatar 上麦人员的头像
     * @param position 上麦人员的位置
     */
    public void onUserUpMic(String toUid, String toName, String toAvatar, int position, int usertype) {
        Log.e("liveChatRoomLinkss", "onUserUpMic: ");

        if (TextUtils.isEmpty(toUid)) {
            return;
        }
        LiveVoiceLinkMicBean bean = mList.get(position);
        bean.setUid(toUid);
        bean.setUsertype(usertype);
        bean.setUserName(toName);
        bean.setAvatar(toAvatar);
        bean.setStatus(Constants.VOICE_CTRL_OPEN);
        bean.setFaceIndex(-1);
        bean.setUserStream(null);
        if (mAdapter != null) {
            mAdapter.notifyItemChanged(position);
        }
        if (mHandler != null) {
            mHandler.removeMessages(position);
        }
        setVideoCoversVisible();
    }


    /**
     * 用户下麦
     *
     * @param uid 下麦人员的uid
     */
    public void onUserDownMic(String uid) {
        Log.e("liveChatRoomLinkss", "onUserDownMic: ");

        onUserDownMic(getUserPosition(uid));
    }

    /**
     * 用户下麦
     *
     * @param position 下麦人员的position
     */
    public void onUserDownMic(int position) {
        Log.e("liveChatRoomLinkss", "onUserDownMic: ");

        if (position >= 0 && position < mUserCount) {
            LiveVoiceLinkMicBean bean = mList.get(position);
            bean.setUid(null);
            bean.setUserName(null);
            bean.setAvatar(null);
            bean.setStatus(Constants.VOICE_CTRL_EMPTY);
            bean.setFaceIndex(-1);
            bean.setUserStream(null);
            if (mAdapter != null) {
                mAdapter.notifyItemChanged(position);
            }
            if (mHandler != null) {
                mHandler.removeMessages(position);
            }
            setVideoCoversVisible();
        }
    }


    /**
     * 语音聊天室--主播控制麦位 闭麦开麦禁麦等
     *
     * @param position 麦位
     * @param status   麦位的状态 -1 关麦；  0无人； 1开麦 ； 2 禁麦；
     */
    public void onControlMicPosition(int position, int status) {
        Log.e("liveChatRoomLinkss", "onControlMicPosition: ");

        LiveVoiceLinkMicBean bean = mList.get(position);
        bean.setStatus(status);
        if (mAdapter != null) {
            mAdapter.notifyItemChanged(position, Constants.PAYLOAD);
        }
    }

    /**
     * 语音聊天室--收到上麦观众发送表情的消息
     *
     * @param uid       上麦观众的uid
     * @param faceIndex 表情标识
     */
    public void onVoiceRoomFace(String uid, int faceIndex) {
        Log.e("liveChatRoomLinkss", "onVoiceRoomFace: ");

        int position = getUserPosition(uid);
        if (position >= 0 && position < mUserCount) {
            LiveVoiceLinkMicBean bean = mList.get(position);
            bean.setFaceIndex(faceIndex);
            if (mAdapter != null) {
                mAdapter.notifyItemChanged(position, Constants.VOICE_FACE);
            }
            if (mHandler == null) {
                mHandler = new Handler() {
                    @Override
                    public void handleMessage(Message msg) {
                        int pos = msg.what;
                        LiveVoiceLinkMicBean bean0 = mList.get(pos);
                        bean0.setFaceIndex(-1);
                        if (mAdapter != null) {
                            mAdapter.notifyItemChanged(pos, Constants.VOICE_FACE);
                        }
                    }
                };
            } else {
                mHandler.removeMessages(position);
            }
            mHandler.sendEmptyMessageDelayed(position, 5000);
        }
    }

    /**
     * 设置静音
     */
    public void setPushMute(boolean pushMute) {
        Log.e("liveChatRoomLinkss", "setPushMute: ");

        if (mPushMute != pushMute) {
            mPushMute = pushMute;
            setMute(pushMute);
        }
    }

    /**
     * 设置推流静音
     */
    private void setMute(boolean pushMute) {
        Log.e("liveChatRoomLinkss", "setMute: ");

        if (engine != null) {
            engine.muteMicrophone(pushMute);
        }
    }


    /**
     * 开始推流
     */
    public void startPush(String pushUrl, LivePushListener pushListener) {
        Log.e("liveChatRoomLinkss", "startPush: ");

        mLivePushListener = pushListener;
        mPushSucceed = false;
        if (engine != null) {
            if (mChatRoomTypeVideo) {

            }

            mPushMute = false;
            setMute(false);
            engine.startPublishingStream(CommonAppConfig.getInstance().getUid());
        }


    }


    /**
     * 停止推流
     */
    public void stopPush() {
        Log.e("liveChatRoomLinkss", "stopPush: ");
        if (engine != null) {
            engine.stopPublishingStream();
        }
    }

    /**
     * 语音聊天室--观众下麦
     *
     * @param uid 下麦观众的uid
     */
    @Override
    public void stopPlay(String uid) {
        Log.e("liveChatRoomLinkss", "stopPlay: ");

        if (engine != null) {
            engine.stopPlayingStream(uid);
        }
    }

    @Override
    public void stopPlay(int position) {

    }

    /**
     * 语音聊天室--观众上麦
     *
     * @param uid 上麦观众的uid
     */
    public void playAccStream(String uid, String pull, String userStream) {
        /*if (mEngine != null) {
            TextureView textureView = getPlayView(uid);
            if (textureView != null) {
                VideoCanvas remote = new VideoCanvas(textureView, RENDER_MODE_HIDDEN, Integer.parseInt(uid));
                mEngine.setupRemoteVideo(remote);
            }
        }*/
    }


    /**
     * 获取用户在麦上的位置
     */
    public int getUserPosition(String uid) {
        Log.e("liveChatRoomLinkss", "getUserPosition: ");

        if (!TextUtils.isEmpty(uid)) {
            for (int i = 0; i < mUserCount; i++) {
                LiveVoiceLinkMicBean bean = mList.get(i);
                if (uid.equals(bean.getUid())) {
                    return i;
                }
            }
        }
        return -1;
    }


    /**
     * 获取用户
     */
    public LiveVoiceLinkMicBean getUserBean(int position) {
        Log.e("liveChatRoomLinkss", "getUserBean: ");

        if (position >= 0 && position < mUserCount) {
            return mList.get(position);
        }
        return null;
    }


    /**
     * 获取用户
     */
    public LiveVoiceLinkMicBean getUserBean(String toUid) {
        Log.e("liveChatRoomLinkss", "getUserBean: ");

        return getUserBean(getUserPosition(toUid));
    }


    /**
     * 主播混流时候获取上麦用户的Stream
     */
    public List<LiveVoiceMixUserBean> getUserStreamForMix() {
        Log.e("liveChatRoomLinkss", "getUserStreamForMix: ");

        return null;
    }

    /**
     * 显示房间用户数据
     */
    public void showUserList(JSONArray arr) {
        Log.e("liveChatRoomLinkss", "showUserList");

        for (int i = 0; i < mUserCount; i++) {
            LiveVoiceLinkMicBean bean = mList.get(i);
            JSONObject obj = arr.getJSONObject(i);
            bean.setUid(obj.getString("id"));
            bean.setUserName(obj.getString("user_nickname"));
            bean.setAvatar(obj.getString("avatar"));
            bean.setStatus(obj.getIntValue("mic_status"));
            if (("1").equals(obj.get("mystery"))) {
                bean.setUsertype(70);
            } else {
                bean.setUsertype(30);
            }

        }
        if (mAdapter != null) {
            mAdapter.notifyDataSetChanged();
        }
        setVideoCoversVisible();
    }


    public List<LiveVoiceGiftBean> getVoiceGiftUserList() {
        Log.e("liveChatRoomLinkss", "getVoiceGiftUserList: ");

        List<LiveVoiceGiftBean> list = null;
        int startIndex = ((LiveActivity) mContext).isChatRoomTypeVideo() ? 1 : 0;
        for (int i = startIndex; i < mUserCount; i++) {
            LiveVoiceLinkMicBean bean = mList.get(i);
            if (!bean.isEmpty()) {
                LiveVoiceGiftBean giftUserBean = new LiveVoiceGiftBean();
                giftUserBean.setUid(bean.getUid());
                giftUserBean.setAvatar(bean.getAvatar());
                giftUserBean.setType(i);
                if (list == null) {
                    list = new ArrayList<>();
                }
                list.add(giftUserBean);
            }
        }
        return list;
    }


    @Override
    public void release() {
        mLivePushListener = null;
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
        }
        if (!mIsAnchor) {
            if (engine != null) {
                engine.setEventHandler(null);
                engine.logoutRoom();
            }
            engine = null;
        }
        mHandler = null;
        super.release();
    }

    @Override
    public void onPause() {
        if (!mPushMute) {
            setMute(true);
        }
        if (engine != null) {
            engine.muteAllPlayAudioStreams(true);
        }
        mPaused = true;

        mVideoPaused = true;
        if (mMediaPlayer != null && mMediaPlayer.isPlaying()) {
            mMediaPlayer.setVolume(0f, 0f); // 静音
            mMediaPlayer.pause();
        }
    }

    @Override
    public void onResume() {
        if (mPaused) {
            if (!mPushMute) {
                setMute(false);
            }
        }
        if (engine != null) {
            engine.muteAllPlayAudioStreams(false);
        }
        mPaused = false;

        if (mVideoPaused) {
            if (mMediaPlayer != null && mMediaPlayer.isPlaying()) {
                mMediaPlayer.setVolume(1f, 1f); // 取消静音
                mMediaPlayer.start();
            }
        }
        mVideoPaused = false;
    }

    private TextureView getPlayView(String uid) {
        int index = getUserPosition(uid);
        if (index >= 0 && index < mTextureViewArr.length) {
            return mTextureViewArr[index];
        }
        return null;
    }

    public void leaveChannel() {
        if (!mIsAnchor && LiveChatRoomPlayUtil.getInstance().isKeepAlive()) {
            return;
        }
        if (engine != null) {
            engine.setEventHandler(null);
            engine.logoutRoom();

        }
    }

    public void audienceJoinChannel(String agoraToken, String channelId, int liveUid) {
        Log.e("liveChatRoomLinkss", "audienceJoinChannel: ");

        if (!mIsAnchor && LiveChatRoomPlayUtil.getInstance().isKeepAlive()) {
            return;
        }
        mLiveUid = liveUid;
        if (engine != null) {
            myUserBean = CommonAppConfig.getInstance().getUserBean();
            ZegoUser user = new ZegoUser(myUserBean.getId() + com.yunbao.common.Constants.LIVE_AUDIENCE, myUserBean.getId() + com.yunbao.common.Constants.LIVE_AUDIENCE);

            ZegoRoomConfig roomConfig = new ZegoRoomConfig();
            roomConfig.token = agoraToken;
            //如果您使用 appsign 的方式鉴权，token 参数不需填写；如果需要使用更加安全的 鉴权方式： token 鉴权，请参考[如何从 AppSign 鉴权升级为 Token 鉴权](https://doc-zh.zego.im/faq/token_upgrade?product=ExpressVideo&platform=all)
            //roomConfig.token = ;
            // 只有传入 “isUserStatusNotify” 参数取值为 “true” 的 ZegoRoomConfig，才能收到 onRoomUserUpdate 回调。
            roomConfig.isUserStatusNotify = true;
            // roomID 由您本地生成,需保证 “roomID” 全局唯一。不同用户要登录同一个房间才能进行通话
            String roomID = "voiceroom_" + liveUid;
            engine.logoutRoom();
            // 登录房间
            engine.loginRoom(roomID, user, roomConfig, (int error, org.json.JSONObject extendedData)->{
                // 登录房间结果，如果仅关注登录结果，关注此回调即可
                if (error == 0) {
                    // 登录成功
                    // 开始推流
                    // 用户调用 loginRoom 之后再调用此接口进行推流
                    // 在同一个 AppID 下，开发者需要保证“streamID” 全局唯一，如果不同用户各推了一条 “streamID” 相同的流，后推流的用户会推流失败。
                } else {
                    // 登录失败，请参考 errorCode 说明 https://doc-zh.zego.im/article/4378
                    ToastUtil.show("登录失败"+error);

                }
            });
        }
    }

    public void startPreview(TextureView textureView) {
        //视频聊天室暂时没用
    }

    public void anchorJoinChannel(String agoraToken, String channelId) {
        Log.e("liveChatRoomLinkss", "anchorJoinChannel: ");


        if (mIsAnchor && engine != null) {
            myUserBean = CommonAppConfig.getInstance().getUserBean();
            ZegoUser user = new ZegoUser(myUserBean.getId() + Constants.LIVE_ANCHOR, myUserBean.getId() + com.yunbao.common.Constants.LIVE_ANCHOR);

            ZegoRoomConfig roomConfig = new ZegoRoomConfig();
            roomConfig.token = agoraToken;
            //如果您使用 appsign 的方式鉴权，token 参数不需填写；如果需要使用更加安全的 鉴权方式： token 鉴权，请参考[如何从 AppSign 鉴权升级为 Token 鉴权](https://doc-zh.zego.im/faq/token_upgrade?product=ExpressVideo&platform=all)
            //roomConfig.token = ;
            // 只有传入 “isUserStatusNotify” 参数取值为 “true” 的 ZegoRoomConfig，才能收到 onRoomUserUpdate 回调。
            roomConfig.isUserStatusNotify = true;
            // roomID 由您本地生成,需保证 “roomID” 全局唯一。不同用户要登录同一个房间才能进行通话
            String roomID = "voiceroom_" + myUserBean.getId();
            engine.logoutRoom();
            // 登录房间
            engine.loginRoom(roomID, user, roomConfig, (int error, org.json.JSONObject extendedData)->{
                // 登录房间结果，如果仅关注登录结果，关注此回调即可
                if (error == 0) {
                    // 登录成功
                    // 开始推流
                    // 用户调用 loginRoom 之后再调用此接口进行推流
                    // 在同一个 AppID 下，开发者需要保证“streamID” 全局唯一，如果不同用户各推了一条 “streamID” 相同的流，后推流的用户会推流失败。
                    engine.startPublishingStream(myUserBean.getId());
                } else {
                    // 登录失败，请参考 errorCode 说明 https://doc-zh.zego.im/article/4378
                    ToastUtil.show("登录失败"+error);

                }
            });
        }


    }

    public boolean startBgm(String path) {
        if (mediaplayer==null) {
            mediaplayer = engine.createMediaPlayer();

        }
        if (mediaplayer != null) {
            Log.d(TAG, "createMediaPlayer create sucess");

            mediaplayer.loadResource(path, new IZegoMediaPlayerLoadResourceCallback() {
                @Override
                public void onLoadResourceCallback(int errorcode) {
                    // 本回调在 UI 线程被回调，开发者可以在此进行 UI 的变化
                    if(errorcode == 0){

                        int playVolume = mediaplayer.getPlayVolume();
                        mediaplayer.setPlayVolume(playVolume / 2);
                        int publishVolume = mediaplayer.getPublishVolume();
                        mediaplayer.setPublishVolume(publishVolume);
                        mediaplayer.muteLocal(false);
                        mediaplayer.enableAux(true);
                        mediaplayer.start();

                    } else {
                        Log.d(TAG, "onLoadResourceCallback: errorcode = " + errorcode);
                    }
                }
            });

        } else {
            Log.d(TAG, "createMediaPlayer create fail");
        }
        return true;
    }

    public void stopBgm() {
        if (mediaplayer!=null) {
            engine.destroyMediaPlayer(mediaplayer);
// 在调用接口销毁的时候，为避免内存泄漏，开发者须自己手动释放业务层所持有的引用
            mediaplayer = null;
        }
    }

    public void anchorRelease() {
        if (mIsAnchor && engine != null) {
            engine.setEventHandler(null);

            engine.logoutRoom();
            engine = null;
        }
    }

    public void setLivePushListener(LivePushListener livePushListener) {
        Log.e("liveChatRoomLinkss", "setLivePushListener: ");

        mLivePushListener = livePushListener;
    }
}

