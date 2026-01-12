package com.yunbao.im.utils;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.im.bean.ImConversationBean;
import com.yunbao.im.bean.ImMessageBean;
import com.yunbao.im.interfaces.ImClient;

import java.io.File;
import java.util.Collections;
import java.util.List;

/**
 * 已移除腾讯 IM SDK 后的占位实现：
 * - 保证工程可编译、调用方不崩溃
 * - IM 功能全部降级为不可用
 */
public class NoopImClient implements ImClient {

    @Override
    public void init() {
        // no-op
    }

    @Override
    public void loginImClient(String uid) {
        // no-op
    }

    @Override
    public void logoutImClient() {
        // no-op
    }

    @Override
    public void getConversationList(CommonCallback<List<ImConversationBean>> callback) {
        if (callback != null) {
            callback.callback(Collections.emptyList());
        }
    }

    @Override
    public void getMessageList(String toUid, CommonCallback<List<ImMessageBean>> callback) {
        if (callback != null) {
            callback.callback(Collections.emptyList());
        }
    }

    @Override
    public ImUnReadCount getUnReadMsgCount() {
        return new ImUnReadCount();
    }

    @Override
    public void markConversationAsRead(String toUid) {
        // no-op
    }

    @Override
    public void markAllConversationAsRead() {
        // no-op
    }

    @Override
    public void getImageFile(ImMessageBean bean, boolean thumbnail, CommonCallback<File> commonCallback) {
        if (commonCallback != null) {
            commonCallback.callback(null);
        }
    }

    @Override
    public void getSoundFile(ImMessageBean bean, CommonCallback<File> commonCallback) {
        if (commonCallback != null) {
            commonCallback.callback(null);
        }
    }

    @Override
    public void sendC2CTextMessage(String text, String toUid, ImMessageUtil.SendMsgCallback callback) {
        ImMessageBean msg = buildTextMsg(text);
        if (callback != null) {
            callback.onStart(msg);
            callback.onEnd(msg, false);
        }
    }

    @Override
    public void sendC2CImageMessage(String filePath, String toUid, ImMessageUtil.SendMsgCallback callback) {
        ImMessageBean msg = buildStubMsg(ImMessageBean.TYPE_IMAGE);
        if (callback != null) {
            callback.onStart(msg);
            callback.onEnd(msg, false);
        }
    }

    @Override
    public void sendC2CTradeImageMessage(String filePath, String toUid, com.alibaba.fastjson.JSONObject trade, ImMessageUtil.SendMsgCallback callback) {
        ImMessageBean msg = buildStubMsg(ImMessageBean.TYPE_IMAGE);
        if (callback != null) {
            callback.onStart(msg);
            callback.onEnd(msg, false);
        }
    }

    @Override
    public void sendC2CSoundMessage(String filePath, int duration, String toUid, ImMessageUtil.SendMsgCallback callback) {
        ImMessageBean msg = buildStubMsg(ImMessageBean.TYPE_SOUND);
        if (callback != null) {
            callback.onStart(msg);
            callback.onEnd(msg, false);
        }
    }

    @Override
    public void sendC2CLocationMessage(String address, double lng, double lat, String toUid, ImMessageUtil.SendMsgCallback callback) {
        ImMessageBean msg = buildStubMsg(ImMessageBean.TYPE_LOCATION);
        if (callback != null) {
            callback.onStart(msg);
            callback.onEnd(msg, false);
        }
    }

    @Override
    public void sendC2CVideoMessage(String filePath, int duration, String toUid, ImMessageUtil.SendMsgCallback callback) {
        ImMessageBean msg = buildStubMsg(ImMessageBean.TYPE_VIDEO);
        if (callback != null) {
            callback.onStart(msg);
            callback.onEnd(msg, false);
        }
    }

    @Override
    public void removeConversation(String uid) {
        // no-op
    }

    @Override
    public void revokeMessage(String toUid, String v2MsgId) {
        // no-op
    }

    @Override
    public void sendGoodsMessage(List<String> toUids, String goodsJson, Runnable allComplete) {
        if (allComplete != null) {
            allComplete.run();
        }
    }

    @Override
    public void setOpenChatActivity(boolean openChatActivity) {
        // no-op
    }

    @Override
    public void playRing() {
        // no-op
    }

    @Override
    public void changeString() {
        // no-op
    }

    private ImMessageBean buildTextMsg(String text) {
        ImMessageBean.TextMsgBean entry = new ImMessageBean.TextMsgBean(
                "local_" + System.currentTimeMillis(),
                CommonAppConfig.getInstance().getUid(),
                "",
                System.currentTimeMillis() / 1000,
                true
        );
        entry.setText(text);
        return new ImMessageBean(entry, ImMessageBean.TYPE_TEXT, ImMessageBean.STATUS_SEND_FAIL);
    }

    private ImMessageBean buildStubMsg(int type) {
        ImMessageBean.EntryMsgBean entry = new ImMessageBean.TextMsgBean(
                "local_" + System.currentTimeMillis(),
                CommonAppConfig.getInstance().getUid(),
                "",
                System.currentTimeMillis() / 1000,
                true
        );
        return new ImMessageBean(entry, type, ImMessageBean.STATUS_SEND_FAIL);
    }
}


