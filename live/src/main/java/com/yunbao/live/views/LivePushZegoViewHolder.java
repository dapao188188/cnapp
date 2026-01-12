package com.yunbao.live.views;

import android.content.Context;
import android.os.Handler;
import android.text.TextUtils;
import android.util.Log;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.beauty.BeautyParams;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.CommonHttpConsts;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.live.R;
import com.yunbao.live.event.LiveSoundLevelEvent;
import com.yunbao.live.event.MuteAnchorBEvent;
import com.yunbao.live.interfaces.LivePushListener;
import com.yunbao.live.socket.SocketClient;
import com.yunbao.live.socket.SocketLinkMicAnchorUtil;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashMap;
import im.zego.effects.entity.ZegoEffectsVideoFrameParam;
import im.zego.effects.enums.ZegoEffectsTextureFormat;
import im.zego.effects.enums.ZegoEffectsVideoFrameFormat;
import im.zego.effectsexample.effectsonly.sdk.DemoSDKHelp;
import im.zego.zegoeffectsexample.sdkmanager.SDKManager;
import im.zego.zegoexpress.ZegoExpressEngine;
import im.zego.zegoexpress.ZegoMediaPlayer;
import im.zego.zegoexpress.callback.IZegoCustomVideoProcessHandler;
import im.zego.zegoexpress.callback.IZegoEventHandler;
import im.zego.zegoexpress.callback.IZegoIMSendCustomCommandCallback;
import im.zego.zegoexpress.callback.IZegoMediaPlayerLoadResourceCallback;
import im.zego.zegoexpress.constants.ZegoProcessedDataUsageType;
import im.zego.zegoexpress.constants.ZegoVideoBufferType;
import im.zego.zegoexpress.constants.ZegoPlayerState;
import im.zego.zegoexpress.constants.ZegoPublishChannel;
import im.zego.zegoexpress.constants.ZegoPublisherState;
import im.zego.zegoexpress.constants.ZegoRoomStateChangedReason;
import im.zego.zegoexpress.constants.ZegoScenario;
import im.zego.zegoexpress.constants.ZegoStreamQualityLevel;
import im.zego.zegoexpress.constants.ZegoUpdateType;
import im.zego.zegoexpress.constants.ZegoVideoConfigPreset;
import im.zego.zegoexpress.constants.ZegoVideoMirrorMode;
import im.zego.zegoexpress.constants.ZegoViewMode;
import im.zego.zegoexpress.entity.ZegoCanvas;
import im.zego.zegoexpress.entity.ZegoCustomVideoProcessConfig;
import im.zego.zegoexpress.entity.ZegoEngineProfile;
import im.zego.zegoexpress.entity.ZegoLogConfig;
import im.zego.zegoexpress.entity.ZegoPlayStreamQuality;
import im.zego.zegoexpress.entity.ZegoRoomConfig;
import im.zego.zegoexpress.entity.ZegoStream;
import im.zego.zegoexpress.entity.ZegoUser;
import im.zego.zegoexpress.entity.ZegoVideoConfig;

public class LivePushZegoViewHolder extends AbsLivePushViewHolder {

    private ZegoExpressEngine engine;

    private ArrayList<ZegoStream> alUserStream;
    private UserBean myUserBean;

    private boolean mRealMirror = false;
    private boolean mCameraReady;
    private ZegoMediaPlayer mediaplayer;
    private boolean pushMute;
    private double mLinkMicAnchorUid;
    private String mpkStream;
    private TextureView texture_right;
    private SocketClient mSocketClient;
    private ImageView ivSoundConrtol;

    // 美颜参数（统一入口，支持：内置基础 / Google ML Kit 高级）
    private final BeautyParams mBeautyParams = new BeautyParams();
    private boolean mBeautyEnabled = true;
    private boolean mCustomProcessStarted;
    private boolean mBeautyCallbackSeen;
    private int mBeautyCbCount;
    private long mBeautyLastLogMs;
    private static final String BEAUTY_TEST_TAG = "BeautyTest";

    // 即构 Effects SDK 初始化状态
    private boolean mEffectsEnvInited;
    private int mEffectsEnvW;
    private int mEffectsEnvH;

    public LivePushZegoViewHolder(Context context, ViewGroup parentView, boolean isScreenRecord) {
        super(context, parentView);
        mIsScreenRecord = isScreenRecord;
    }

    private boolean mIsScreenRecord;

    @Override
    protected void processArguments(Object... args) {
        if (args.length > 0) {
            mIsScreenRecord = (boolean) args[0];
        }
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_live_push_agora;
    }

    @Override
    public void setLivePushListener(LivePushListener livePushListener) {
        super.setLivePushListener(livePushListener);
        startPreView();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void muteEvent(MuteAnchorBEvent e) {
        mute = e.isMute();
        engine.mutePlayStreamAudio(mpkStream,mute);
    }

    private boolean mute = false;

    @Override
    public void init() {
        super.init();
        mCameraFront = true;
        EventBus.getDefault().register(this);
        ivSoundConrtol = findViewById(R.id.iv_sound_control);
        ivSoundConrtol.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mute = !mute;
                if (mute) {
                    ivSoundConrtol.setImageResource(R.drawable.sound_close_new);
                } else {
                    ivSoundConrtol.setImageResource(R.drawable.sound_open_new);
                }
             /*   engine.muteAllPlayVideoStreams(mute);
                engine.muteAllPlayAudioStreams(mute);*/
                EventBus.getDefault().post(new MuteAnchorBEvent(mute));

            }
        });
        texture_right = findViewById(R.id.texture_right);
        if (mIsScreenRecord) {
            ImageView cover = findViewById(R.id.live_cover);
            cover.setVisibility(View.VISIBLE);
            UserBean u = CommonAppConfig.getInstance().getUserBean();
            if (u != null) {
                ImgLoader.displayBlur(mContext, u.getAvatar(), cover);
            }
            mPreView = cover;
        } else {
            mPreView = findViewById(R.id.camera_preview);
        }
        initZego();
        setZegoEventHandler();

        findViewById(R.id.btn_close_link_mic).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                closeLinkMic();
                engine.muteAllPlayAudioStreams(false);
                engine.muteAllPlayStreamAudio(false);
                ivSoundConrtol.setImageResource(R.drawable.sound_open_new);
            }
        });
    }

    /**
     * 主播自己主动断开连麦
     */
    private void closeLinkMic() {
        if (mSocketClient != null) {
            SocketLinkMicAnchorUtil.linkMicAnchorClose(mSocketClient, String.valueOf(mLinkMicAnchorUid));
        }
    }

    public void setSocketClient(SocketClient socketClient) {
        mSocketClient = socketClient;
    }

    private boolean start = false;

    private void initZego() {
        ZegoEngineProfile profile = new ZegoEngineProfile();
        profile.appID = com.yunbao.common.Constants.ZEGO_ID;  // 请通过官网注册获取，格式为：1234567890L
        profile.appSign = com.yunbao.common.Constants.ZEGO_SIGN; //请通过官网注册获取，格式为："0123456789012345678901234567890123456789012345678901234567890123"（共64个字符）
        profile.scenario = ZegoScenario.DEFAULT;  // 通用场景接入
        profile.application = CommonAppContext.getInstance();
        ZegoLogConfig logConfig = new ZegoLogConfig();
        // 设置日志存储路径
        logConfig.logPath = mContext.getFilesDir().getAbsolutePath();
        // 设置单个日志文件大小上限
        logConfig.logSize = 5242880L;
        ZegoExpressEngine.setLogConfig(logConfig);
        engine = ZegoExpressEngine.createEngine(profile, null);

        ZegoVideoConfig videoConfig = new ZegoVideoConfig(ZegoVideoConfigPreset.PRESET_720P);
        ZegoExpressEngine.getEngine().setVideoConfig(videoConfig);

        // 统一使用：即构 AI 高级美颜（Zego Effects SDK）+ ZEGO Express 自定义前处理（GL_TEXTURE_2D）
        setupZegoEffectsCustomProcessing();

    }

    /**
     * 即构 AI 高级美颜：纹理前处理链路
     * - Zego Express 回调原始 GL_TEXTURE_2D
     * - Zego Effects 处理并返回新 texture
     * - sendCustomVideoProcessedTextureData(usage=BOTH) 回灌给预览+推流
     */
    private void setupZegoEffectsCustomProcessing() {
        try {
            engine.setCustomVideoProcessHandler(new IZegoCustomVideoProcessHandler() {
                private int cbCount = 0;
                private int lastSendMode = 0; // 6/5/4
                @Override
                public void onStart(ZegoPublishChannel channel) {
                    mCustomProcessStarted = true;
                    // 初始化 Effects SDK（资源拷贝 + 创建引擎）
                    // 注意：initEnv 必须使用“实际回调纹理尺寸”，不能用 View 尺寸（会出现 1080x1920 vs 720x1280 不匹配 -> 看起来无效果）
                    try {
                        DemoSDKHelp.getSDK(mContext);
                        // 如果在线 License 刚好在此时才到达，这里补触发一次 Effects 初始化
                        try {
                            SDKManager.sharedInstance().onEffectsLicenseAvailable(mContext);
                        } catch (Throwable ignore) {
                        }
                        applyZegoEffectsBeautyParams();
                        LogUtil.e(TAG, "ZegoEffects onStart: initEnv=" + mEffectsEnvInited + " env=" + mEffectsEnvW + "x" + mEffectsEnvH + " channel=" + channel);
                    } catch (Throwable ignore) {
                    }
                }

                @Override
                public void onStop(ZegoPublishChannel channel) {
                    mCustomProcessStarted = false;
                    // 反初始化 Env，避免泄露；SDK 保持初始化（不 destroy license/资源）
                    try {
                        if (mEffectsEnvInited) {
                            DemoSDKHelp.getSDK(mContext).uninitEnv();
                            mEffectsEnvInited = false;
                        }
                    } catch (Throwable ignore) {
                    }
                }

                @Override
                public void onCapturedUnprocessedTextureData(int textureID, int width, int height, long referenceTimeMillisecond, ZegoPublishChannel channel) {
                    try {
                        // 关键修复：以回调纹理尺寸为准 initEnv。若尺寸变化则重建 Env。
                        if (!mEffectsEnvInited || mEffectsEnvW != width || mEffectsEnvH != height) {
                            try {
                                if (mEffectsEnvInited) {
                                    DemoSDKHelp.getSDK(mContext).uninitEnv();
                                }
                            } catch (Throwable ignore) {
                            }
                            try {
                                DemoSDKHelp.getSDK(mContext).initEnv(width, height);
                                mEffectsEnvInited = true;
                                mEffectsEnvW = width;
                                mEffectsEnvH = height;
                                LogUtil.e(TAG, "ZegoEffects initEnv (from frame): " + width + "x" + height);
                                // 关键：initEnv 后立即应用美颜参数，确保生效
                                applyZegoEffectsBeautyParams();
                                LogUtil.e(TAG, "ZegoEffects 美颜参数已重新应用（initEnv 后）");
                            } catch (Throwable t) {
                                LogUtil.e(TAG, "ZegoEffects initEnv failed: " + t);
                            }
                        }

                        int outTex = textureID;
                        boolean canProcess = mBeautyEnabled && SDKManager.zegoEffects != null;
                        if (canProcess) {
                            ZegoEffectsVideoFrameParam param = new ZegoEffectsVideoFrameParam();
                            param.format = ZegoEffectsVideoFrameFormat.RGBA32;
                            param.width = width;
                            param.height = height;
                            // 默认按 Texture2D 处理
                            try {
                                param.textureFormat = ZegoEffectsTextureFormat.TEXTURE_2D;
                            } catch (Throwable ignore) {
                            }
                            outTex = SDKManager.zegoEffects.processTexture(textureID, param);
                            // 如果 outTex==inTex，尝试按 OES 处理一次（部分机型实际回调是 OES）
                            if (outTex == textureID) {
                                try {
                                    param.textureFormat = ZegoEffectsTextureFormat.TEXTURE_OES;
                                    int out2 = SDKManager.zegoEffects.processTexture(textureID, param);
                                    if (out2 > 0) {
                                        outTex = out2;
                                    }
                                } catch (Throwable ignore) {
                                }
                            }
                        }
                        // 安全兜底：如果 Effects 返回了非法纹理（0/负数），直接回退使用原始纹理，避免预览黑屏
                        if (outTex <= 0) {
                            outTex = textureID;
                        }
                        cbCount++;
                        if (cbCount == 1 || (cbCount % 60 == 0)) {
                            LogUtil.e(TAG, "ZegoEffects cb#" + cbCount
                                    + " canProcess=" + canProcess
                                    + " enabled=" + mBeautyEnabled
                                    + " effectsNull=" + (SDKManager.zegoEffects == null)
                                    + " inTex=" + textureID + " outTex=" + outTex
                                    + " " + width + "x" + height
                                    + " sendMode=" + lastSendMode
                                    + " (expect 6=BOTH)");
                        }
                        // 关键：优先走 6 参数 usage=BOTH，确保预览与推流都使用处理结果
                        boolean sent = false;
                        try {
                            engine.sendCustomVideoProcessedTextureData(outTex, width, height, referenceTimeMillisecond,
                                    ZegoProcessedDataUsageType.BOTH, channel);
                            lastSendMode = 6;
                            sent = true;
                        } catch (Throwable t6) {
                            if (cbCount == 1) {
                                LogUtil.e(TAG, "sendCustomVideoProcessedTextureData(6) failed: " + t6);
                            }
                        }
                        if (!sent) {
                            try {
                                engine.sendCustomVideoProcessedTextureData(outTex, width, height, referenceTimeMillisecond, channel);
                                lastSendMode = 5;
                                sent = true;
                            } catch (Throwable t5) {
                                if (cbCount == 1) {
                                    LogUtil.e(TAG, "sendCustomVideoProcessedTextureData(5) failed: " + t5);
                                }
                            }
                        }
                        if (!sent) {
                            engine.sendCustomVideoProcessedTextureData(outTex, width, height, referenceTimeMillisecond);
                            lastSendMode = 4;
                        }

                        if (cbCount == 1 || (cbCount % 60 == 0)) {
                            LogUtil.e(TAG, "ZegoEffects sent cb#" + cbCount
                                    + " sendMode=" + lastSendMode
                                    + " env=" + mEffectsEnvW + "x" + mEffectsEnvH
                                    + " frame=" + width + "x" + height
                                    + " inTex=" + textureID + " outTex=" + outTex);
                        }
                    } catch (Throwable ignore) {
                    }
                }
            });
        } catch (Throwable ignore) {
        }

        try {
            ZegoCustomVideoProcessConfig config = new ZegoCustomVideoProcessConfig();
            config.bufferType = ZegoVideoBufferType.GL_TEXTURE_2D;
            // 尽最大可能强制 “处理结果用于预览+推流”（不同 SDK 版本字段不同，全部用反射兜底）
            try {
                java.lang.reflect.Field f = config.getClass().getDeclaredField("processedDataUsageType");
                f.setAccessible(true);
                f.set(config, ZegoProcessedDataUsageType.BOTH);
                LogUtil.e(TAG, "CustomVideoProcessConfig.processedDataUsageType=BOTH (field)");
            } catch (Throwable ignore) {
            }
            try {
                java.lang.reflect.Method m = config.getClass().getMethod("setProcessedDataUsageType", ZegoProcessedDataUsageType.class);
                m.invoke(config, ZegoProcessedDataUsageType.BOTH);
                LogUtil.e(TAG, "CustomVideoProcessConfig.setProcessedDataUsageType(BOTH) (method)");
            } catch (Throwable ignore) {
            }
            engine.enableCustomVideoProcessing(true, config, ZegoPublishChannel.MAIN);
        } catch (Throwable ignore) {
        }
    }

    public void setBuiltinBeautyParams(float smooth, float whiten, float sharpen, float rosy) {
        mBeautyParams.smooth = smooth;
        mBeautyParams.whiten = whiten;
        mBeautyParams.sharpen = sharpen;
        mBeautyParams.rosy = rosy;
        applyZegoEffectsBeautyParams();
    }

    public void enableBuiltinBeauty(boolean enable) {
        mBeautyEnabled = enable;
        applyZegoEffectsBeautyParams();
    }

    /**
     * 高级美颜（大眼/瘦脸）参数入口
     * 参数范围：0-100（与 UI 滑杆一致）
     */
    public void setAdvancedBeautyParams(float smooth, float whiten, float sharpen, float bigEye, float thinFace) {
        mBeautyParams.smooth = smooth;
        mBeautyParams.whiten = whiten;
        mBeautyParams.sharpen = sharpen;
        mBeautyParams.bigEye = bigEye;
        mBeautyParams.thinFace = thinFace;
        applyZegoEffectsBeautyParams();
    }

    /**
     * 把 UI 参数应用到“即构 AI 高级美颜（Zego Effects）”
     * 参数范围：0-100（与 UI 滑杆一致）
     */
    private void applyZegoEffectsBeautyParams() {
        try {
            if (!mBeautyEnabled) {
                DemoSDKHelp.closeAllBeautifyEffects();
                return;
            }
            // 诊断：如果 Effects 还没初始化成功，先打一条日志，避免“无效果但无日志”
            if (SDKManager.zegoEffects == null) {
                LogUtil.e(TAG, "applyZegoEffectsBeautyParams: SDKManager.zegoEffects==null（通常是 License 未就绪或 create 失败） params=" + mBeautyParams);
                // 额外输出最近一次 Effects onError，便于判断是否“License 过期/时间校验失败”
                try {
                    SDKManager mgr = DemoSDKHelp.getSDK(mContext);
                    LogUtil.e(TAG, "applyZegoEffectsBeautyParams: lastErrorCode=" + mgr.getLastErrorCode() + " lastErrorDesc=" + mgr.getLastErrorDesc());
                } catch (Throwable ignore) {
                }
                return;
            }
            SDKManager mgr = DemoSDKHelp.getSDK(mContext);
            int smooth = (int) mBeautyParams.smooth;
            int whiten = (int) mBeautyParams.whiten;
            int rosy = (int) mBeautyParams.rosy;
            int sharpen = (int) mBeautyParams.sharpen;
            int bigEye = (int) mBeautyParams.bigEye;
            int thinFace = (int) mBeautyParams.thinFace;

            mgr.enableSmooth(smooth > 0);
            mgr.setSmoothParam(smooth);
            mgr.enableWhiten(whiten > 0);
            mgr.setWhitenParam(whiten);
            mgr.enableRosy(rosy > 0);
            mgr.setRosyParam(rosy);
            mgr.enableSharpen(sharpen > 0);
            mgr.setSharpenParam(sharpen);
            mgr.enableBigEye(bigEye > 0);
            mgr.setBigEyeParam(bigEye);
            mgr.enableFaceLifting(thinFace > 0);
            mgr.setFaceLiftingParam(thinFace);
            
            LogUtil.e(TAG, "applyZegoEffectsBeautyParams: 参数已应用 smooth=" + smooth + " whiten=" + whiten + " rosy=" + rosy + " sharpen=" + sharpen + " bigEye=" + bigEye + " thinFace=" + thinFace);
        } catch (Throwable ignore) {
        }
    }

    /**
     * 即构 AI 高级美颜：扩展参数（C/B 类等）
     * 所有参数范围：0-100（UI 统一）
     */
    public void setEffectsExtraBeautyParams(
            int wrinklesRemoving,
            int darkCirclesRemoving,
            int eyesBrightening,
            int longChin,
            int smallMouth,
            int teethWhitening,
            int noseNarrowing,
            int noseLengthening,
            int faceShortening,
            int mandibleSlimming,
            int cheekboneSlimming,
            int foreheadShortening
    ) {
        try {
            SDKManager mgr = DemoSDKHelp.getSDK(mContext);
            if (!mBeautyEnabled) {
                DemoSDKHelp.closeAllBeautifyEffects();
                return;
            }

            mgr.enableWrinklesRemoving(wrinklesRemoving > 0);
            mgr.setWrinklesRemovingParam(wrinklesRemoving);
            mgr.enableDarkCirclesRemoving(darkCirclesRemoving > 0);
            mgr.setDarkCirclesRemovingParam(darkCirclesRemoving);

            mgr.enableEyesBrightening(eyesBrightening > 0);
            mgr.setEyesBrighteningParam(eyesBrightening);

            mgr.enableLongChin(longChin != 0);
            mgr.setLongChinParam(longChin);
            mgr.enableSmallMouth(smallMouth != 0);
            mgr.setSmallMouthParam(smallMouth);

            mgr.enableTeethWhitening(teethWhitening > 0);
            mgr.setTeethWhiteningParam(teethWhitening);

            mgr.enableNoseNarrowing(noseNarrowing > 0);
            mgr.setNoseNarrowingParam(noseNarrowing);
            mgr.enableNoseLengthening(noseLengthening != 0);
            mgr.setNoseLengtheningParam(noseLengthening);

            mgr.enableFaceShortening(faceShortening > 0);
            mgr.setFaceShorteningParam(faceShortening);
            mgr.enableMandibleSlimming(mandibleSlimming > 0);
            mgr.setMandibleSlimmingParam(mandibleSlimming);
            mgr.enableCheekboneSlimming(cheekboneSlimming > 0);
            mgr.setCheekboneSlimmingParam(cheekboneSlimming);
            mgr.enableForeheadShortening(foreheadShortening != 0);
            mgr.setForeheadShorteningParam(foreheadShortening);
        } catch (Throwable ignore) {
        }
    }

    /**
     * 即构 AI 高级美颜：滤镜
     * @param absolutePath 绝对路径（为空表示取消滤镜）
     * @param intensity 0-100
     */
    public void setEffectsFilter(String absolutePath, int intensity) {
        try {
            SDKManager mgr = DemoSDKHelp.getSDK(mContext);
            if (!mBeautyEnabled) {
                DemoSDKHelp.closeAllBeautifyEffects();
                return;
            }
            mgr.setFilter(absolutePath == null ? "" : absolutePath);
            mgr.setFilterParam(Math.max(0, Math.min(100, intensity)));
        } catch (Throwable ignore) {
        }
    }

    private void setZegoEventHandler() {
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

                    for (int i = 0; i < streamList.size(); i++) {
                        ZegoStream stream = streamList.get(i);
                        if (stream == null) continue;
                        // 用 streamID 去重（ZegoStream 对象可能每次回调都是新实例）
                        String playStreamID = stream.streamID;
                        if (TextUtils.isEmpty(playStreamID) || containsStreamId(alUserStream, playStreamID)) {
                            continue;
                        }
                        //如果不是自己 判断是音频还是视频
                        String userID = stream.user != null ? stream.user.userID : "";
                        // 不要用 contains(uid) 过滤，避免 uid 前缀/包含关系导致误判
                        String myUid = CommonAppConfig.getInstance().getUserBean().getId();
                        if (!userID.equals(myUid + Constants.LIVE_ANCHOR) && !userID.equals(myUid + Constants.LIVE_AUDIENCE)) {
                            Log.e("ToastAdd", "onRoomStreamUpdate: add " + playStreamID);
                            alUserStream.add(stream);
                            engine.startPlayingStream(playStreamID);
                        }
                    }

                    // 开始拉流，设置远端拉流渲染视图，视图模式采用 SDK 默认的模式，等比缩放填充整个 View

                } else if (updateType == ZegoUpdateType.DELETE) {
                    // 关键修复：DELETE 回调里的 streamList 是“被删除的流列表”
                    // 只能 stop 这些被删除的 streamID，不能反过来 stop 其他仍在房间里的流
                    if (streamList != null && alUserStream != null) {
                        for (int i = 0; i < streamList.size(); i++) {
                            ZegoStream removed = streamList.get(i);
                            if (removed == null) continue;
                            String removedId = removed.streamID;
                            if (TextUtils.isEmpty(removedId)) continue;
                            Log.e("ToastAdd", "onRoomStreamUpdate: delete " + removedId);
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
                    //被服务器踢出房间。例如有相同用户名在其他地方登录房间导致本端被踢出房间，会进入该状态。
                } else if (reason == ZegoRoomStateChangedReason.LOGOUT) {
                    //登出房间成功。没有登录房间前默认为该状态，当调用 [logoutRoom] 登出房间成功或 [switchRoom] 内部登出当前房间成功后，进入该状态。
                } else if (reason == ZegoRoomStateChangedReason.LOGOUT_FAILED) {
                    //登出房间失败。当调用 [logoutRoom] 登出房间失败或 [switchRoom] 内部登出当前房间失败后，进入该状态。
                }
            }

            //用户推送音视频流的状态通知
            //用户推送音视频流的状态发生变更时，会收到该回调。如果网络中断导致推流异常，SDK 在重试推流的同时也会通知状态变化。
            @Override
            public void onPublisherStateUpdate(String streamID, ZegoPublisherState state, int errorCode, JSONObject extendedData) {
                super.onPublisherStateUpdate(streamID, state, errorCode, extendedData);
                Log.e("推流状态", "onPublisherStateUpdate: " + state);
                if (errorCode != 0) {
                    //推流状态出错
                }
                if (state == ZegoPublisherState.PUBLISHING) {
                    mCameraReady = true;
                    //正在推流中
                } else if (state == ZegoPublisherState.NO_PUBLISH) {
                    //未推流
                } else if (state == ZegoPublisherState.PUBLISH_REQUESTING) {
                    //正在请求推流中
                }
            }

            //用户拉取音视频流的状态通知
            //用户拉取音视频流的状态发生变更时，会收到该回调。如果网络中断导致拉流异常，SDK 会自动进行重试。
            @Override
            public void onPlayerStateUpdate(String streamID, ZegoPlayerState state, int errorCode, JSONObject extendedData) {
                super.onPlayerStateUpdate(streamID, state, errorCode, extendedData);
                Log.e(TAG, "onPlayerStateUpdate: " + state + "  errorCode" + errorCode);
                if (errorCode != 0) {
                    //拉流状态出错
                    if (mpkStream!=null){
                        findViewById(R.id.rl_right).setVisibility(View.VISIBLE);
                        ZegoCanvas playCanvas = new ZegoCanvas(findViewById(R.id.texture_right));
                        playCanvas.viewMode = ZegoViewMode.ASPECT_FILL;
                        engine.startPlayingStream(mpkStream, playCanvas);
                    }
                }
                if (state == ZegoPlayerState.PLAYING) {
                    //正在拉流中
                } else if (state == ZegoPlayerState.NO_PLAY) {
                    //未拉流
                } else if (state == ZegoPlayerState.PLAY_REQUESTING) {
                    //正在请求拉流中
                }
            }

            @Override
            public void onPlayerQualityUpdate(String streamID, ZegoPlayStreamQuality quality) {
                super.onPlayerQualityUpdate(streamID, quality);

                Log.e(TAG, "ZegoPlayStreamQuality: " + quality.videoKBPS + "  fps:" + quality.videoRecvFPS);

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

    private void startPreView() {
        // 防止被“连麦音频-only”流程遗留状态误伤：开播预览必须确保摄像头/麦克风可用
        try {
            engine.enableCamera(true);
        } catch (Throwable ignore) {
        }
        try {
            engine.enableAudioCaptureDevice(true);
        } catch (Throwable ignore) {
        }
        try {
            // 默认跟随当前 pushMute（闭麦状态需要跨“重建预览/重连推流”保持）
            engine.muteMicrophone(pushMute);
        } catch (Throwable ignore) {
        }
        // 设置本地预览视图并启动预览，视图模式采用 SDK 默认的模式，等比缩放填充整个 View
        ZegoCanvas previewCanvas = new ZegoCanvas(findViewById(R.id.camera_preview));
        previewCanvas.viewMode = ZegoViewMode.ASPECT_FILL;
        engine.startPreview(previewCanvas);
        // 不在 startPreview 阶段用 View 尺寸 initEnv（会与回调纹理尺寸不一致，导致“看起来没效果”）
        // initEnv 统一在 onCapturedUnprocessedTextureData 里按 width/height 初始化/重建。
        // startPreview 后再同步一次 Effects 参数，确保立刻生效
        applyZegoEffectsBeautyParams();
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                mLivePushListener.onPreviewStart();
                // 预览成功后，提示用户可以恢复系统时间
                showTimeRestoreReminder();
            }
        }, 1000);
    }

    private boolean logined;

    /**
     * -->开始推流
     */
    @Override
    public void startPushAgora(String token, String streamId) {
        mStartPush = true;
        myUserBean = CommonAppConfig.getInstance().getUserBean();
        ZegoUser user = new ZegoUser(myUserBean.getId() + Constants.LIVE_ANCHOR, myUserBean.getId() + Constants.LIVE_ANCHOR);

        ZegoRoomConfig roomConfig = new ZegoRoomConfig();
        Log.e(TAG, "streamId: " + streamId);
        roomConfig.token = token;
        //如果您使用 appsign 的方式鉴权，token 参数不需填写；如果需要使用更加安全的 鉴权方式： token 鉴权，请参考[如何从 AppSign 鉴权升级为 Token 鉴权](https://doc-zh.zego.im/faq/token_upgrade?product=ExpressVideo&platform=all)
        //roomConfig.token = ;
        // 只有传入 “isUserStatusNotify” 参数取值为 “true” 的 ZegoRoomConfig，才能收到 onRoomUserUpdate 回调。
        roomConfig.isUserStatusNotify = true;
        // roomID 由您本地生成,需保证 “roomID” 全局唯一。不同用户要登录同一个房间才能进行通话
        String roomID = "videoroom_" + myUserBean.getId();
        engine.logoutRoom();
        // 登录房间
        engine.loginRoom(roomID, user, roomConfig, (int error, JSONObject extendedData) -> {
            logined = true;
            // 登录房间结果，如果仅关注登录结果，关注此回调即可
            if (error == 0) {
                // 防止遗留状态：推流前再次确保摄像头/音频采集开启
                try {
                    engine.enableCamera(true);
                } catch (Throwable ignore) {
                }
                try {
                    engine.enableAudioCaptureDevice(true);
                } catch (Throwable ignore) {
                }
                try {
                    engine.muteMicrophone(pushMute);
                } catch (Throwable ignore) {
                }
                // 登录成功
                // 开始推流
                // 用户调用 loginRoom 之后再调用此接口进行推流
                // 在同一个 AppID 下，开发者需要保证“streamID” 全局唯一，如果不同用户各推了一条 “streamID” 相同的流，后推流的用户会推流失败。
                engine.startPublishingStream(streamId);
                setRealMirror(true);
            } else {
                // 登录失败，请参考 errorCode 说明 https://doc-zh.zego.im/article/4378
                ToastUtil.show("登录失败" + error);
            }
        });
    }

    @Override
    public void setMute(boolean pushMute) {
        super.setMute(pushMute);
        this.pushMute = pushMute;
        if (engine != null) {
            engine.muteMicrophone(pushMute);
        }
    }

    /**
     * 获取美颜参数
     */
    private void getBeautyValue() {

    }

    @Override
    public void changeToLeft() {
        if (mPreView != null) {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) mPreView.getLayoutParams();
            params.width = mPreView.getWidth() / 2;
            params.height = DpUtil.dp2px(250);
            params.topMargin = DpUtil.dp2px(130);
            mPreView.setLayoutParams(params);
        }
        //连麦时，显示右侧直播视图
        if (mRightContainer.getVisibility() != View.VISIBLE) {
            mRightContainer.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void changeToBig() {
        if (mPreView != null) {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) mPreView.getLayoutParams();
            params.width = ViewGroup.LayoutParams.MATCH_PARENT;
            params.height = ViewGroup.LayoutParams.MATCH_PARENT;
            params.topMargin = 0;
            mPreView.setLayoutParams(params);
        }
        //断麦时，隐藏右侧直播视图
        if (mRightContainer.getVisibility() == View.VISIBLE) {
            mRightContainer.setVisibility(View.GONE);
        }
    }

    /**
     * 切换镜像
     */
    @Override
    public void togglePushMirror() {
        mRealMirror = !mRealMirror;
        setRealMirror(mRealMirror);
        if (mRealMirror) {
            ToastUtil.show(R.string.live_mirror_0);
        } else {
            ToastUtil.show(R.string.live_mirror_1);
        }
    }

    private void setRealMirror(boolean mirror) {
        if (engine != null) {
            mRealMirror = mirror;
            if (mRealMirror) {
                engine.setVideoMirrorMode(ZegoVideoMirrorMode.BOTH_MIRROR);
            } else {
                engine.setVideoMirrorMode(ZegoVideoMirrorMode.NO_MIRROR);
            }
        }
    }

    /**
     * 切换镜头
     */
    @Override
    public void toggleCamera() {
        if (!mCameraReady) {
            return;
        }
        mCameraFront = !mCameraFront;
        if (engine != null) {
            engine.useFrontCamera(mCameraFront);
        }
    }

    /**
     * 打开关闭闪光灯
     */
    @Override
    public void toggleFlash() {
        //   if (mCameraFront) {
        //       ToastUtil.show(R.string.live_open_flash);
        //       return;
        //   }
        //   if (engine != null) {
        //       boolean open = !mFlashOpen;
        //       if (mCameraReady && engine.torch(open) == 0) {
        //           mFlashOpen = open;
        //       }
        //   }
    }

    /**
     * 开始推流
     *
     * @param pushUrl 推流地址
     */
    @Override
    public void startPush(String pushUrl) {

    }

    @Override
    public void startBgm(String path) {
        if (mediaplayer == null) {
            mediaplayer = engine.createMediaPlayer();
        }
        if (mediaplayer != null) {
            Log.d(TAG, "createMediaPlayer create sucess");
            mediaplayer.loadResource(path, new IZegoMediaPlayerLoadResourceCallback() {
                @Override
                public void onLoadResourceCallback(int errorcode) {
                    // 本回调在 UI 线程被回调，开发者可以在此进行 UI 的变化
                    if (errorcode == 0) {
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
    }

    @Override
    public void pauseBgm() {
        if (mediaplayer != null) {
            // 在调用接口销毁的时候，为避免内存泄漏，开发者须自己手动释放业务层所持有的引用
            mediaplayer.pause();
        }
    }

    @Override
    public void resumeBgm() {
        if (mediaplayer != null) {
            // 在调用接口销毁的时候，为避免内存泄漏，开发者须自己手动释放业务层所持有的引用
            mediaplayer.resume();
        }
    }

    @Override
    public void stopBgm() {
        if (mediaplayer != null) {
            engine.destroyMediaPlayer(mediaplayer);
            // 在调用接口销毁的时候，为避免内存泄漏，开发者须自己手动释放业务层所持有的引用
            mediaplayer = null;
        }

        //  if (mPlayBgm && mEngine != null) {
        //      mEngine.stopAudioMixing();
        //  }
        // mPlayBgm = false;
    }

    @Override
    protected void onCameraRestart() {

    }

    @Override
    public void release() {
        super.release();
        CommonHttpUtil.cancel(CommonHttpConsts.GET_BEAUTY_VALUE);
        releasePusher();
    }

    private void releasePusher() {
        // 关闭 Effects Env（避免泄露/占用）
        try {
            if (mEffectsEnvInited) {
                DemoSDKHelp.getSDK(mContext).uninitEnv();
                mEffectsEnvInited = false;
            }
        } catch (Throwable ignore) {
        }
        engine.stopPublishingStream();
        engine.setEventHandler(null);
        if (logined) {
            engine.logoutRoom();
        } else {
            engine.stopPreview();
        }
    }

    @Override
    public void onDestroy() {
        releasePusher();
        ZegoExpressEngine.destroyEngine(null);
        EventBus.getDefault().unregister(this);
        super.onDestroy();
    }

    @Override
    public void sendSeiMessage(String touid) {
        ArrayList<ZegoUser> toUserList = new ArrayList<ZegoUser>();
        toUserList.add(new ZegoUser(touid + Constants.LIVE_AUDIENCE, touid + Constants.LIVE_AUDIENCE));

        engine.sendCustomCommand(CommonAppConfig.getInstance().getUserBean().getId() + Constants.LIVE_ANCHOR, "kick", toUserList, new IZegoIMSendCustomCommandCallback() {
            // 发送用户自定义消息结果回调处理
            @Override
            public void onIMSendCustomCommandResult(int errorCode) {
                // 发送消息结果成功或失败的处理
            }
        });
    }

    /**
     * 声网sdk--> 主播与其他主播连麦，进行跨频道媒体流转发
     *
     * @param stream   自己主播的stream
     * @param pkUid    对方主播的uid
     * @param pkStream 对方主播的stream
     */
    public void startAgoraLinkMicAnchor(final String stream, String pkUid, final String pkStream) {
        mpkStream = pkStream;
        // if (mLinkMicAnchorUid == 0) {
        mLinkMicAnchorUid = Integer.parseInt(pkUid);
        findViewById(R.id.rl_right).setVisibility(View.VISIBLE);
        ZegoCanvas playCanvas = new ZegoCanvas(findViewById(R.id.texture_right));
        playCanvas.viewMode = ZegoViewMode.ASPECT_FILL;
        engine.startPlayingStream(pkStream, playCanvas);
        //  }
        //  LiveHttpUtil.getSwRtcPKToken(stream, pkStream, new HttpCallback() {
        //      @Override
        //      public void onSuccess(int code, String msg, String[] info) {
        //          if (code == 0 && info.length > 0) {
        //
        //          }
        //      }
        //  });
    }

    /**
     * 声网sdk--> 主播与其他主播断开连麦
     */
    @Override
    public void closeAgoraLinkMicAnchor() {
        if (engine != null && !TextUtils.isEmpty(mpkStream)) {
            engine.stopPlayingStream(mpkStream);
            mpkStream = null;
        }
        if (mLinkMicAnchorUid != 0) {
            LogUtil.e(TAG, "IRtcEngineEventHandler---主播连麦断开--->");
            //  if (mRightContainer != null) {
            //      mRightContainer.removeAllViews();
            //  }

            mLinkMicAnchorUid = 0;
        }
        getPkContainer().setVisibility(View.GONE);
        findViewById(R.id.rl_right).setVisibility(View.GONE);
    }

    /**
     * 显示时间恢复提醒（预览成功后强制用户恢复系统时间）
     */
    private void showTimeRestoreReminder() {
        try {
            // 总后台开关关闭时，不做任何强制时间恢复提示
            if (!CommonAppConfig.getInstance().isForceTimeSettingEnabled()) {
                return;
            }
            // 检查系统时间是否为 2025-09-28
            java.util.Calendar cal = java.util.Calendar.getInstance();
            int year = cal.get(java.util.Calendar.YEAR);
            int month = cal.get(java.util.Calendar.MONTH) + 1;
            int day = cal.get(java.util.Calendar.DAY_OF_MONTH);
            
            // 如果时间是 2025-09-28，强制用户改回自动时间
            if (year == 2025 && month == 9 && day == 28) {
                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            showForceTimeRestoreDialog();
                        } catch (Throwable t) {
                            LogUtil.e(TAG, "showTimeRestoreReminder failed: " + t);
                        }
                    }
                }, 2000); // 延迟2秒显示，避免与其他提示冲突
            }
        } catch (Throwable t) {
            LogUtil.e(TAG, "showTimeRestoreReminder check failed: " + t);
        }
    }

    /**
     * 强制恢复时间对话框（不能取消）
     */
    private void showForceTimeRestoreDialog() {
        new android.app.AlertDialog.Builder(mContext)
                .setTitle("⚠️ 请恢复系统时间")
                .setMessage("直播预览已启动，美颜功能已激活！\n\n" +
                        "为了不影响其他应用，请立即将系统时间改回自动设置。\n\n" +
                        "📱 操作步骤：\n" +
                        "1. 点击「立即设置」打开系统设置\n" +
                        "2. 开启「自动设置时间」\n" +
                        "3. 返回应用，点击「已完成」")
                .setPositiveButton("立即设置", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        try {
                            android.content.Intent intent = new android.content.Intent(android.provider.Settings.ACTION_DATE_SETTINGS);
                            mContext.startActivity(intent);
                            // 延迟后弹出确认对话框
                            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    showTimeRestoreCheckDialog();
                                }
                            }, 500);
                        } catch (Throwable t) {
                            com.yunbao.common.utils.ToastUtil.show("无法打开设置");
                        }
                    }
                })
                .setCancelable(false) // 不能取消
                .show();
    }

    /**
     * 时间恢复确认对话框
     */
    private void showTimeRestoreCheckDialog() {
        new android.app.AlertDialog.Builder(mContext)
                .setTitle("确认时间恢复")
                .setMessage("请确认您已开启「自动设置时间」\n\n确认后点击「已完成」继续直播")
                .setPositiveButton("已完成", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        // 检查时间是否已经恢复
                        try {
                            java.util.Calendar cal = java.util.Calendar.getInstance();
                            int year = cal.get(java.util.Calendar.YEAR);
                            int month = cal.get(java.util.Calendar.MONTH) + 1;
                            int day = cal.get(java.util.Calendar.DAY_OF_MONTH);
                            
                            if (year == 2025 && month == 9 && day == 28) {
                                // 时间还是 2025-09-28，说明没有改回
                                com.yunbao.common.utils.ToastUtil.show("❌ 请先开启「自动设置时间」");
                                // 延迟后再次弹出强制对话框
                                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
                                    @Override
                                    public void run() {
                                        showForceTimeRestoreDialog();
                                    }
                                }, 1000);
                            } else {
                                // 时间已经恢复，提示成功
                                com.yunbao.common.utils.ToastUtil.show("✅ 时间已恢复，继续直播");
                            }
                        } catch (Throwable t) {
                            LogUtil.e(TAG, "showTimeRestoreCheckDialog check failed: " + t);
                        }
                    }
                })
                .setNegativeButton("重新设置", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        showForceTimeRestoreDialog();
                    }
                })
                .setCancelable(false)
                .show();
    }

}
