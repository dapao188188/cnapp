package com.yunbao.live.views;

import android.os.Bundle;
import android.text.TextUtils;

import com.yunbao.common.CommonAppContext;
import com.yunbao.common.interfaces.AppLifecycleUtil;
import com.yunbao.live.floatwindow.FloatWindowUtil;

import im.zego.zegoexpress.ZegoExpressEngine;
import io.agora.rtc2.RtcEngine;
import io.agora.rtc2.RtcEngineEx;

public class LiveChatRoomPlayUtil implements AppLifecycleUtil.LifecycleCallback {

    private static LiveChatRoomPlayUtil sInstance;
    private boolean mKeepAlive;
    private RtcEngineEx mEngine;
    private ZegoExpressEngine zEngine;

    private LiveChatRoomPlayUtil() {
        AppLifecycleUtil.addLifecycleCallback(this);
    }

    public void setKeepAlive(boolean keepAlive) {
        mKeepAlive = keepAlive;
    }

    public boolean isKeepAlive() {
        return mKeepAlive;
    }

    public static LiveChatRoomPlayUtil getInstance() {
        if (sInstance == null) {
            synchronized (LiveChatRoomPlayUtil.class) {
                if (sInstance == null) {
                    sInstance = new LiveChatRoomPlayUtil();
                }
            }
        }
        return sInstance;
    }

    /**
     * 开始播放
     *
     * @param url 要播放的流地址
     */
    public void startPlay(String url) {
        if (mKeepAlive) {
            mKeepAlive = false;
            return;
        }
        // 已移除腾讯播放器：聊天室保活播放逻辑降级为无播放
        // 如需恢复可替换为 ZEGO/声网对应播放实现
    }


    public void stopPlay() {
        if (mKeepAlive) {
            return;
        }
        // no-op

    }

    public void release() {
        if (mKeepAlive) {
            return;
        }
        if (mEngine != null) {
            mEngine.leaveChannel();
            mEngine.stopPreview();
            CommonAppContext.post(RtcEngine::destroy);
        }
        mEngine = null;
        if (zEngine!=null){
            zEngine.setEventHandler(null);

            zEngine.logoutRoom();
            zEngine=null;
        }
        mKeepAlive = false;
    }

    public void setAgoraEngine(RtcEngineEx engine) {
        mEngine = engine;
    }

    public void setZegoEngine(ZegoExpressEngine engine) {
        zEngine = engine;
    }

    private void setMute(boolean mute) {
        // 已移除腾讯播放器，聊天室保活播放逻辑已降级为无播放，这里不需要处理静音
        // 如未来恢复 ZEGO/声网播放，可在此处做对应的音量控制

    }

    @Override
    public void onAppFrontGround() {
        setMute(false);
    }

    @Override
    public void onAppBackGround() {
        setMute(true);
    }
}
