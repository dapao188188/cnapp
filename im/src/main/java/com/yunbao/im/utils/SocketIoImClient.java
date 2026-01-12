package com.yunbao.im.utils;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.upload.UploadBean;
import com.yunbao.common.upload.UploadCallback;
import com.yunbao.common.upload.UploadStrategy;
import com.yunbao.common.upload.UploadUtil;
import com.yunbao.common.upload.UploadFailImpl;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.DateFormatUtil;
import com.yunbao.common.utils.DownloadUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.im.bean.ImConversationBean;
import com.yunbao.im.bean.ImMessageBean;
import com.yunbao.im.activity.ChatRoomActivity;
import com.yunbao.im.interfaces.ImClient;

import org.greenrobot.eventbus.EventBus;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.socket.client.Ack;
import io.socket.client.IO;
import io.socket.client.Socket;
import io.socket.emitter.Emitter;

/**
 * 自研 IM：Socket.IO v2（/socket.io2/）+ 服务端落库
 * - 目前主要用于“客服在线聊天”（单客服、同机）
 */
public class SocketIoImClient implements ImClient {

    private static final String SOCKET_PATH = "/socket.io2/";

    private Socket mSocket;
    private String mUid;
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final Map<String, String> mSoundUrlMap = new ConcurrentHashMap<>(); // msgId -> url
    private final Map<String, String> mImageOriginUrlMap = new ConcurrentHashMap<>(); // msgId -> origin url
    private final Map<String, Long> mLastReadIdMap = new ConcurrentHashMap<>(); // toUid -> last msg id
    private boolean mOpenChatActivity;
    private long mLastTradePopupMs;
    private volatile String mLastConnectError;
    /**
     * Socket baseUrl 兜底策略：
     * - 优先从 SERVER_HOST 推导出的 https://domain（需要 Nginx 443 反代 /socket.io2/）
     * - 若连接失败，再尝试 https://domain:8801（直连端口）
     * - 最后尝试 http://domain:8801（仅当服务端没配 TLS 且客户端允许明文流量）
     *
     * 注意：如果 Manifest 配了 IM_SOCKET_HOST，则只使用强制值，不做兜底切换。
     */
    private List<String> mBaseUrlCandidates;
    private int mBaseUrlIndex;
    private long mLastSwitchBaseUrlMs;

    private void runOnMainThread(Runnable r) {
        if (r == null) return;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            r.run();
        } else {
            mMainHandler.post(r);
        }
    }

    @Override
    public void init() {
        // no-op（延迟到 login 时连接）
    }

    @Override
    public void loginImClient(String uid) {
        // 账号切换：必须断开旧连接，否则会继续用旧 socket 身份拉到旧会话列表
        if (TextUtils.isEmpty(uid) || "0".equals(uid)) {
            logoutImClient();
            return;
        }
        if (mUid != null && !TextUtils.equals(mUid, uid)) {
            try {
                mSoundUrlMap.clear();
                mImageOriginUrlMap.clear();
                mLastReadIdMap.clear();
            } catch (Exception ignore) {
            }
            disconnect();
        }
        mUid = uid;
        connectIfNeed();
    }

    @Override
    public void logoutImClient() {
        mUid = null;
        mSoundUrlMap.clear();
        mImageOriginUrlMap.clear();
        mLastReadIdMap.clear();
        disconnect();
    }

    @Override
    public void getConversationList(CommonCallback<List<ImConversationBean>> callback) {
        if (callback == null) return;
        if (!connectIfNeed()) {
            runOnMainThread(new Runnable() {
                @Override
                public void run() {
                    callback.callback(Collections.<ImConversationBean>emptyList());
                }
            });
            return;
        }
        org.json.JSONObject payload = new org.json.JSONObject();
        try {
            payload.put("limit", 50);
        } catch (Exception ignore) {
        }
        mSocket.emit("im:sessions", payload, new Ack() {
            @Override
            public void call(Object... args) {
                final List<ImConversationBean> out = new ArrayList<>();
                try {
                    if (args != null && args.length > 0 && args[0] != null) {
                        JSONObject resp = parseToFastJson(args[0]);
                        if (resp != null && resp.getBooleanValue("ok")) {
                            JSONArray list = resp.getJSONArray("list");
                            if (list != null && list.size() > 0) {
                                for (int i = 0; i < list.size(); i++) {
                                    JSONObject o = list.getJSONObject(i);
                                    if (o == null) continue;
                                    String peerUid = o.getString("peer_uid");
                                    if (TextUtils.isEmpty(peerUid) || "0".equals(peerUid)) continue;
                                    ImConversationBean b = new ImConversationBean();
                                    b.setConversationID(o.getString("session_id"));
                                    b.setUserID(peerUid);
                                    b.setLastMsgId(o.getString("last_msg_id"));
                                    b.setLastMsgString(o.getString("last_preview"));
                                    b.setUnReadCount(o.getIntValue("unread"));
                                    b.setPeerName(o.getString("peer_name"));
                                    b.setPeerAvatar(o.getString("peer_avatar"));
                                    // server 返回 unix seconds；ImConversationBean.setLastMsgTime 会乘 1000
                                    b.setLastMsgTime(o.getLongValue("last_at"));
                                    // 兜底过滤：对方资料缺失（昵称+头像都为空）则不展示该会话，避免消息列表出现空白项
                                    if (!TextUtils.isEmpty(b.getPeerName()) || !TextUtils.isEmpty(b.getPeerAvatar())) {
                                        out.add(b);
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception ignore) {
                }
                runOnMainThread(new Runnable() {
                    @Override
                    public void run() {
                        callback.callback(out);
                    }
                });
            }
        });
    }

    @Override
    public void getMessageList(final String toUid, final CommonCallback<List<ImMessageBean>> callback) {
        if (TextUtils.isEmpty(toUid)) {
            if (callback != null) {
                runOnMainThread(new Runnable() {
                    @Override
                    public void run() {
                        callback.callback(Collections.<ImMessageBean>emptyList());
                    }
                });
            }
            return;
        }
        if (!connectIfNeed()) {
            if (callback != null) {
                runOnMainThread(new Runnable() {
                    @Override
                    public void run() {
                        callback.callback(Collections.<ImMessageBean>emptyList());
                    }
                });
            }
            return;
        }
        org.json.JSONObject payload = new org.json.JSONObject();
        try {
            payload.put("to_uid", toUid);
            payload.put("limit", 50);
        } catch (Exception ignore) {
        }
        mSocket.emit("im:list", payload, new Ack() {
            @Override
            public void call(Object... args) {
                List<ImMessageBean> out = new ArrayList<>();
                try {
                    if (args != null && args.length > 0 && args[0] != null) {
                        JSONObject resp = parseToFastJson(args[0]);
                        if (resp != null && resp.getBooleanValue("ok")) {
                            JSONArray list = resp.getJSONArray("list");
                            if (list != null && list.size() > 0) {
                                for (int i = 0; i < list.size(); i++) {
                                    JSONObject o = list.getJSONObject(i);
                                    ImMessageBean bean = parseImMessage(o);
                                    if (bean != null) {
                                        out.add(bean);
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception ignore) {
                }
                // 记录 lastReadId（用于 markConversationAsRead）
                long lastId = 0;
                if (!out.isEmpty()) {
                    try {
                        lastId = Long.parseLong(out.get(out.size() - 1).getMsgId());
                    } catch (Exception ignore) {
                    }
                }
                if (lastId > 0) {
                    mLastReadIdMap.put(toUid, lastId);
                }
                if (callback != null) {
                    final List<ImMessageBean> deliver = out;
                    runOnMainThread(new Runnable() {
                        @Override
                        public void run() {
                            callback.callback(deliver);
                        }
                    });
                }
            }
        });
    }

    @Override
    public ImUnReadCount getUnReadMsgCount() {
        return new ImUnReadCount();
    }

    @Override
    public void markConversationAsRead(String toUid) {
        if (TextUtils.isEmpty(toUid)) return;
        if (!connectIfNeed()) return;
        long lastId = 0;
        Long v = mLastReadIdMap.get(toUid);
        if (v != null) lastId = v;
        org.json.JSONObject payload = new org.json.JSONObject();
        try {
            payload.put("to_uid", toUid);
            payload.put("last_read_id", String.valueOf(lastId));
        } catch (Exception ignore) {
        }
        mSocket.emit("im:read", payload);
    }

    @Override
    public void markAllConversationAsRead() {
        // no-op（暂不支持会话列表）
    }

    @Override
    public void getImageFile(ImMessageBean bean, boolean thumbnail, final CommonCallback<File> commonCallback) {
        if (bean == null || bean.getImageBean() == null) {
            if (commonCallback != null) commonCallback.callback(null);
            return;
        }
        ImMessageBean.ImageMsgBean imageBean = bean.getImageBean();
        String localPath = imageBean.getLocalPath();
        if (!TextUtils.isEmpty(localPath)) {
            File f = new File(localPath);
            if (commonCallback != null) commonCallback.callback(f.exists() ? f : null);
            return;
        }
        String url = thumbnail ? imageBean.getThumbImageUrl() : imageBean.getOriginImageUrl();
        if (TextUtils.isEmpty(url)) {
            // 兜底：用 map 里的 origin
            url = mImageOriginUrlMap.get(bean.getMsgId());
        }
        if (TextUtils.isEmpty(url)) {
            if (commonCallback != null) commonCallback.callback(null);
            return;
        }
        String fileName = bean.getMsgId() + ".jpg";
        new DownloadUtil("im_img_" + bean.getMsgId()).download(CommonAppConfig.IMAGE_DOWNLOAD_PATH, fileName, url,
                new com.yunbao.common.http.FileDownloadCallback() {
                    @Override
                    public void onSuccess(File file) {
                        if (commonCallback != null) commonCallback.callback(file);
                    }

                    @Override
                    public void onError(Throwable e) {
                        if (commonCallback != null) commonCallback.callback(null);
                    }
                });
    }

    @Override
    public void getSoundFile(ImMessageBean bean, final CommonCallback<File> commonCallback) {
        if (bean == null || bean.getSoundBean() == null) {
            if (commonCallback != null) commonCallback.callback(null);
            return;
        }
        final File f = bean.getSoundBean().getSoundFile();
        if (f.exists()) {
            if (commonCallback != null) commonCallback.callback(f);
            return;
        }
        final String url = mSoundUrlMap.get(bean.getMsgId());
        if (TextUtils.isEmpty(url)) {
            if (commonCallback != null) commonCallback.callback(null);
            return;
        }
        new DownloadUtil("im_voice_" + bean.getMsgId()).download(f.getParentFile(), f.getName(), url,
                new com.yunbao.common.http.FileDownloadCallback() {
                    @Override
                    public void onSuccess(File file) {
                        if (commonCallback != null) commonCallback.callback(file);
                    }

                    @Override
                    public void onError(Throwable e) {
                        if (commonCallback != null) commonCallback.callback(null);
                    }
                });
    }

    @Override
    public void sendC2CTextMessage(String text, String toUid, final ImMessageUtil.SendMsgCallback callback) {
        if (TextUtils.isEmpty(text) || TextUtils.isEmpty(toUid)) {
            if (callback != null) callback.onEnd(buildLocalStub(ImMessageBean.TYPE_TEXT), false);
            return;
        }
        if (!connectIfNeed()) {
            final ImMessageBean imMsgBean = buildLocalText(text);
            imMsgBean.setStatus(ImMessageBean.STATUS_SEND_FAIL);
            if (callback != null) {
                callback.onStart(imMsgBean);
                callback.onEnd(imMsgBean, false);
            }
            return;
        }
        final String clientMsgId = genClientMsgId();
        final ImMessageBean imMsgBean = buildLocalText(text);
        imMsgBean.setMsgId("local_" + clientMsgId);
        imMsgBean.setStatus(ImMessageBean.STATUS_SEND_ING);
        if (callback != null) {
            callback.onStart(imMsgBean);
        }
        org.json.JSONObject content = new org.json.JSONObject();
        try {
            content.put("text", text);
        } catch (Exception ignore) {
        }
        emitSend(toUid, ImMessageBean.TYPE_TEXT, clientMsgId, content, imMsgBean, callback);
    }

    @Override
    public void sendC2CImageMessage(final String filePath, final String toUid, final ImMessageUtil.SendMsgCallback callback) {
        if (TextUtils.isEmpty(filePath) || TextUtils.isEmpty(toUid)) {
            if (callback != null) {
                callback.onEnd(buildLocalStub(ImMessageBean.TYPE_IMAGE), false);
            }
            return;
        }
        final File file = new File(filePath);
        if (!file.exists()) {
            if (callback != null) {
                callback.onEnd(buildLocalStub(ImMessageBean.TYPE_IMAGE), false);
            }
            return;
        }
        final String clientMsgId = genClientMsgId();
        final ImMessageBean imMsgBean = buildLocalImage(filePath);
        imMsgBean.setMsgId("local_" + clientMsgId);
        imMsgBean.setStatus(ImMessageBean.STATUS_SEND_ING);
        if (callback != null) {
            callback.onStart(imMsgBean);
        }
        // 上传后发送 remoteKey
        UploadUtil.startUpload(new CommonCallback<UploadStrategy>() {
            @Override
            public void callback(UploadStrategy strategy) {
                if (strategy instanceof UploadFailImpl) {
                    if (callback != null) {
                        runOnMainThread(new Runnable() {
                            @Override
                            public void run() {
                                callback.onEnd(imMsgBean, false);
                            }
                        });
                    }
                    return;
                }
                List<UploadBean> list = new ArrayList<>();
                list.add(new UploadBean(file, UploadBean.IMG));
                strategy.upload(list, true, new UploadCallback() {
                    @Override
                    public void onFinish(List<UploadBean> list, boolean success) {
                        if (!success || list == null || list.isEmpty()) {
                            if (callback != null) callback.onEnd(imMsgBean, false);
                            return;
                        }
                        String remoteKey = list.get(0).getRemoteFileName();
                        if (TextUtils.isEmpty(remoteKey)) {
                            if (callback != null) callback.onEnd(imMsgBean, false);
                            return;
                        }
                        org.json.JSONObject content = new org.json.JSONObject();
                        try {
                            content.put("origin", remoteKey);
                            content.put("thumb", remoteKey);
                        } catch (Exception ignore) {
                        }
                        emitSend(toUid, ImMessageBean.TYPE_IMAGE, clientMsgId, content, imMsgBean, callback);
                    }
                });
            }
        });
    }

    @Override
    public void sendC2CTradeImageMessage(final String filePath, final String toUid, final com.alibaba.fastjson.JSONObject trade, final ImMessageUtil.SendMsgCallback callback) {
        if (TextUtils.isEmpty(filePath) || TextUtils.isEmpty(toUid)) {
            if (callback != null) {
                callback.onEnd(buildLocalStub(ImMessageBean.TYPE_IMAGE), false);
            }
            return;
        }
        final File file = new File(filePath);
        if (!file.exists()) {
            if (callback != null) {
                callback.onEnd(buildLocalStub(ImMessageBean.TYPE_IMAGE), false);
            }
            return;
        }
        final String clientMsgId = genClientMsgId();
        final ImMessageBean imMsgBean = buildLocalImage(filePath);
        try {
            if (trade != null && imMsgBean.getImageBean() != null) {
                imMsgBean.getImageBean().setExtraJson(trade.toJSONString());
            }
        } catch (Exception ignore) {
        }
        imMsgBean.setMsgId("local_" + clientMsgId);
        imMsgBean.setStatus(ImMessageBean.STATUS_SEND_ING);
        if (callback != null) {
            callback.onStart(imMsgBean);
        }
        // 上传后发送 remoteKey，并携带 trade 元数据（content.trade）
        UploadUtil.startUpload(new CommonCallback<UploadStrategy>() {
            @Override
            public void callback(UploadStrategy strategy) {
                if (strategy instanceof UploadFailImpl) {
                    if (callback != null) {
                        runOnMainThread(new Runnable() {
                            @Override
                            public void run() {
                                callback.onEnd(imMsgBean, false);
                            }
                        });
                    }
                    return;
                }
                List<UploadBean> list = new ArrayList<>();
                list.add(new UploadBean(file, UploadBean.IMG));
                strategy.upload(list, true, new UploadCallback() {
                    @Override
                    public void onFinish(List<UploadBean> list, boolean success) {
                        if (!success || list == null || list.isEmpty()) {
                            if (callback != null) callback.onEnd(imMsgBean, false);
                            return;
                        }
                        String remoteKey = list.get(0).getRemoteFileName();
                        if (TextUtils.isEmpty(remoteKey)) {
                            if (callback != null) callback.onEnd(imMsgBean, false);
                            return;
                        }
                        org.json.JSONObject content = new org.json.JSONObject();
                        try {
                            content.put("origin", remoteKey);
                            content.put("thumb", remoteKey);
                            if (trade != null) {
                                content.put("trade", new org.json.JSONObject(trade.toJSONString()));
                            }
                        } catch (Exception ignore) {
                        }
                        emitSend(toUid, ImMessageBean.TYPE_IMAGE, clientMsgId, content, imMsgBean, callback);
                    }
                });
            }
        });
    }

    @Override
    public void sendC2CSoundMessage(final String filePath, final int duration, final String toUid, final ImMessageUtil.SendMsgCallback callback) {
        if (TextUtils.isEmpty(filePath) || TextUtils.isEmpty(toUid)) {
            if (callback != null) callback.onEnd(buildLocalStub(ImMessageBean.TYPE_SOUND), false);
            return;
        }
        final File file = new File(filePath);
        if (!file.exists()) {
            if (callback != null) callback.onEnd(buildLocalStub(ImMessageBean.TYPE_SOUND), false);
            return;
        }
        final String clientMsgId = genClientMsgId();
        final ImMessageBean imMsgBean = buildLocalSound(filePath, duration);
        imMsgBean.setMsgId("local_" + clientMsgId);
        imMsgBean.setStatus(ImMessageBean.STATUS_SEND_ING);
        if (callback != null) callback.onStart(imMsgBean);

        UploadUtil.startUpload(new CommonCallback<UploadStrategy>() {
            @Override
            public void callback(UploadStrategy strategy) {
                if (strategy instanceof UploadFailImpl) {
                    if (callback != null) {
                        runOnMainThread(new Runnable() {
                            @Override
                            public void run() {
                                callback.onEnd(imMsgBean, false);
                            }
                        });
                    }
                    return;
                }
                List<UploadBean> list = new ArrayList<>();
                list.add(new UploadBean(file, UploadBean.VOICE));
                strategy.upload(list, false, new UploadCallback() {
                    @Override
                    public void onFinish(List<UploadBean> list, boolean success) {
                        if (!success || list == null || list.isEmpty()) {
                            if (callback != null) callback.onEnd(imMsgBean, false);
                            return;
                        }
                        String remoteKey = list.get(0).getRemoteFileName();
                        if (TextUtils.isEmpty(remoteKey)) {
                            if (callback != null) callback.onEnd(imMsgBean, false);
                            return;
                        }
                        org.json.JSONObject content = new org.json.JSONObject();
                        try {
                            content.put("url", remoteKey);
                            content.put("duration", duration);
                        } catch (Exception ignore) {
                        }
                        emitSend(toUid, ImMessageBean.TYPE_SOUND, clientMsgId, content, imMsgBean, callback);
                    }
                });
            }
        });
    }

    @Override
    public void sendC2CLocationMessage(String address, double lng, double lat, String toUid, ImMessageUtil.SendMsgCallback callback) {
        if (TextUtils.isEmpty(toUid)) {
            if (callback != null) callback.onEnd(buildLocalStub(ImMessageBean.TYPE_LOCATION), false);
            return;
        }
        if (!connectIfNeed()) {
            if (callback != null) callback.onEnd(buildLocalStub(ImMessageBean.TYPE_LOCATION), false);
            return;
        }
        final String clientMsgId = genClientMsgId();
        final ImMessageBean imMsgBean = buildLocalLocation(address, lng, lat);
        imMsgBean.setMsgId("local_" + clientMsgId);
        imMsgBean.setStatus(ImMessageBean.STATUS_SEND_ING);
        if (callback != null) callback.onStart(imMsgBean);

        org.json.JSONObject content = new org.json.JSONObject();
        try {
            content.put("address", address);
            content.put("lng", lng);
            content.put("lat", lat);
        } catch (Exception ignore) {
        }
        emitSend(toUid, ImMessageBean.TYPE_LOCATION, clientMsgId, content, imMsgBean, callback);
    }

    @Override
    public void sendC2CVideoMessage(final String filePath, final int duration, final String toUid, final ImMessageUtil.SendMsgCallback callback) {
        if (TextUtils.isEmpty(filePath) || TextUtils.isEmpty(toUid)) {
            if (callback != null) callback.onEnd(buildLocalStub(ImMessageBean.TYPE_VIDEO), false);
            return;
        }
        final File videoFile = new File(filePath);
        if (!videoFile.exists()) {
            if (callback != null) callback.onEnd(buildLocalStub(ImMessageBean.TYPE_VIDEO), false);
            return;
        }
        if (!connectIfNeed()) {
            if (callback != null) callback.onEnd(buildLocalStub(ImMessageBean.TYPE_VIDEO), false);
            return;
        }

        final String clientMsgId = genClientMsgId();
        final File thumbFile = buildVideoThumbFile(filePath);
        final ImMessageBean imMsgBean = buildLocalVideo(filePath, thumbFile != null ? thumbFile.getAbsolutePath() : "", duration);
        imMsgBean.setMsgId("local_" + clientMsgId);
        imMsgBean.setStatus(ImMessageBean.STATUS_SEND_ING);
        if (callback != null) {
            callback.onStart(imMsgBean);
        }

        UploadUtil.startUpload(new CommonCallback<UploadStrategy>() {
            @Override
            public void callback(UploadStrategy strategy) {
                if (strategy instanceof UploadFailImpl) {
                    if (callback != null) {
                        runOnMainThread(new Runnable() {
                            @Override
                            public void run() {
                                callback.onEnd(imMsgBean, false);
                            }
                        });
                    }
                    return;
                }

                List<UploadBean> list = new ArrayList<>();
                if (thumbFile != null && thumbFile.exists()) {
                    list.add(new UploadBean(thumbFile, UploadBean.IMG));
                }
                list.add(new UploadBean(videoFile, UploadBean.VIDEO));

                // needCompress 只会作用在 IMG 类型，VIDEO 不受影响
                strategy.upload(list, true, new UploadCallback() {
                    @Override
                    public void onFinish(List<UploadBean> list, boolean success) {
                        if (!success || list == null || list.isEmpty()) {
                            if (callback != null) callback.onEnd(imMsgBean, false);
                            return;
                        }
                        String videoKey = null;
                        String thumbKey = null;
                        for (UploadBean b : list) {
                            if (b == null) continue;
                            if (b.getType() == UploadBean.VIDEO) {
                                videoKey = b.getRemoteFileName();
                            } else if (b.getType() == UploadBean.IMG) {
                                thumbKey = b.getRemoteFileName();
                            }
                        }
                        if (TextUtils.isEmpty(videoKey)) {
                            if (callback != null) callback.onEnd(imMsgBean, false);
                            return;
                        }
                        org.json.JSONObject content = new org.json.JSONObject();
                        try {
                            content.put("url", videoKey);
                            if (!TextUtils.isEmpty(thumbKey)) {
                                content.put("thumb", thumbKey);
                            }
                            content.put("duration", duration);
                        } catch (Exception ignore) {
                        }
                        emitSend(toUid, ImMessageBean.TYPE_VIDEO, clientMsgId, content, imMsgBean, callback);
                    }
                });
            }
        });
    }

    @Override
    public void removeConversation(String uid) {
        // 暂不支持
    }

    @Override
    public void revokeMessage(String toUid, String v2MsgId) {
        // 暂不支持
    }

    @Override
    public void sendGoodsMessage(List<String> toUids, String goodsJson, Runnable allComplete) {
        if (allComplete != null) allComplete.run();
    }

    @Override
    public void setOpenChatActivity(boolean openChatActivity) {
        mOpenChatActivity = openChatActivity;
    }

    @Override
    public void playRing() {
        // 暂不处理
    }

    @Override
    public void changeString() {
        // no-op
    }

    private boolean connectIfNeed() {
        if (TextUtils.isEmpty(CommonAppConfig.getInstance().getUid()) || TextUtils.isEmpty(CommonAppConfig.getInstance().getToken())) {
            return false;
        }
        if (mSocket != null && mSocket.connected()) {
            return true;
        }

        // 如果当前 baseUrl 连接报错，尝试切换到下一个候选
        if (mSocket != null && !mSocket.connected() && !TextUtils.isEmpty(mLastConnectError)) {
            ensureBaseUrlCandidates();
            if (mBaseUrlCandidates != null && mBaseUrlCandidates.size() > 1) {
                long now = System.currentTimeMillis();
                if (now - mLastSwitchBaseUrlMs > 3000) {
                    mLastSwitchBaseUrlMs = now;
                    mBaseUrlIndex = (mBaseUrlIndex + 1) % mBaseUrlCandidates.size();
                    disconnect();
                }
            }
        }
        if (mSocket == null) {
            try {
                ensureBaseUrlCandidates();
                String baseUrl = pickBaseUrl();
                if (TextUtils.isEmpty(baseUrl)) {
                    return false;
                }
                IO.Options opt = new IO.Options();
                opt.forceNew = true;
                opt.reconnection = true;
                opt.reconnectionDelay = 2000;
                opt.path = SOCKET_PATH;
                // 兼容不同 Nginx/运营商环境：优先 websocket，失败可退回 polling
                opt.transports = new String[]{"websocket", "polling"};
                // 连接超时（ms）
                opt.timeout = 8000;
                String uid = CommonAppConfig.getInstance().getUid();
                String token = CommonAppConfig.getInstance().getToken();
                opt.query = "uid=" + uid + "&token=" + token + "&gameCode=im";
                mSocket = IO.socket(baseUrl, opt);
                bindSocketEvents(mSocket);
            } catch (Exception e) {
                mSocket = null;
                return false;
            }
        }
        try {
            mLastConnectError = null;
            mSocket.connect();
        } catch (Exception ignore) {
        }
        return mSocket != null;
    }

    private void ensureBaseUrlCandidates() {
        if (mBaseUrlCandidates != null && !mBaseUrlCandidates.isEmpty()) {
            return;
        }
        // 如果 Manifest 强制指定了 IM_SOCKET_HOST，则只用它（不切换）
        String forced = null;
        try {
            forced = CommonAppConfig.getMetaDataString("IM_SOCKET_HOST");
        } catch (Throwable ignore) {
        }
        if (!TextUtils.isEmpty(forced)) {
            mBaseUrlCandidates = new ArrayList<>();
            mBaseUrlCandidates.add(trimSlash(forced));
            mBaseUrlIndex = 0;
            return;
        }
        String base = ImSocketUrlUtil.getSocketBaseUrl();
        if (TextUtils.isEmpty(base)) {
            mBaseUrlCandidates = Collections.emptyList();
            return;
        }
        base = trimSlash(base);
        ArrayList<String> out = new ArrayList<>();
        out.add(base);
        try {
            Uri u = Uri.parse(base);
            String scheme = u.getScheme();
            String host = u.getHost();
            int port = u.getPort();
            if (!TextUtils.isEmpty(scheme) && !TextUtils.isEmpty(host) && port <= 0) {
                String withPort = scheme + "://" + host + ":8801";
                if (!out.contains(withPort)) {
                    out.add(withPort);
                }
                if ("https".equalsIgnoreCase(scheme)) {
                    String httpPort = "http://" + host + ":8801";
                    if (!out.contains(httpPort)) {
                        out.add(httpPort);
                    }
                }
            }
        } catch (Throwable ignore) {
        }
        mBaseUrlCandidates = out;
        mBaseUrlIndex = 0;
    }

    private String pickBaseUrl() {
        if (mBaseUrlCandidates == null || mBaseUrlCandidates.isEmpty()) {
            return "";
        }
        if (mBaseUrlIndex < 0 || mBaseUrlIndex >= mBaseUrlCandidates.size()) {
            mBaseUrlIndex = 0;
        }
        return mBaseUrlCandidates.get(mBaseUrlIndex);
    }

    private static String trimSlash(String s) {
        if (TextUtils.isEmpty(s)) return s;
        String v = s.trim();
        while (v.endsWith("/")) {
            v = v.substring(0, v.length() - 1);
        }
        return v;
    }

    private void disconnect() {
        try {
            if (mSocket != null) {
                mSocket.off();
                mSocket.close();
            }
        } catch (Exception ignore) {
        }
        mSocket = null;
    }

    private void bindSocketEvents(Socket socket) {
        socket.on(Socket.EVENT_CONNECT, new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                // connected
                mLastConnectError = null;
            }
        });
        socket.on(Socket.EVENT_DISCONNECT, new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                // disconnected
            }
        });
        socket.on(Socket.EVENT_CONNECT_ERROR, new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                String err = null;
                try {
                    if (args != null && args.length > 0 && args[0] != null) {
                        err = String.valueOf(args[0]);
                    }
                } catch (Exception ignore) {
                }
                mLastConnectError = err;
            }
        });
        // 部分版本会用字符串事件名
        socket.on("connect_error", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                String err = null;
                try {
                    if (args != null && args.length > 0 && args[0] != null) {
                        err = String.valueOf(args[0]);
                    }
                } catch (Exception ignore) {
                }
                mLastConnectError = err;
            }
        });
        socket.on("im:msg", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                try {
                    if (args == null || args.length == 0 || args[0] == null) return;
                    JSONObject root = parseToFastJson(args[0]);
                    if (root == null) return;
                    if (!root.getBooleanValue("ok")) return;
                    JSONObject msg = root.getJSONObject("msg");
                    ImMessageBean bean = parseImMessage(msg);
                    if (bean != null) {
                        // 记录 lastReadId（用于 markConversationAsRead）
                        try {
                            long id = Long.parseLong(bean.getMsgId());
                            String sender = bean.getSenderId();
                            String myUid = CommonAppConfig.getInstance().getUid();
                            // 对方发来的消息：对话对象是 sender；自己发的消息：对话对象是 msg.to_uid（这里拿不到，先跳过）
                            if (!TextUtils.isEmpty(sender) && !sender.equals(myUid)) {
                                mLastReadIdMap.put(sender, id);
                            }
                        } catch (Exception ignore) {
                        }
                        final ImMessageBean deliver = bean;
                        runOnMainThread(new Runnable() {
                            @Override
                            public void run() {
                                EventBus.getDefault().post(deliver);
                                // 前台/后台提示：只对“对方发来的消息”生效；在聊天页时不打扰
                                if (!deliver.isSelf() && !mOpenChatActivity) {
                                    try {
                                        String fromUid = deliver.getSenderId();
                                        if (!TextUtils.isEmpty(fromUid) && !fromUid.equals(CommonAppConfig.getInstance().getUid())) {
                                            String title = "新消息";
                                            if ("10000".equals(fromUid)) {
                                                title = "客服消息";
                                            }
                                            String content;
                                            int type = deliver.getType();
                                            if (type == ImMessageBean.TYPE_TEXT) {
                                                content = deliver.getTextMsgContent();
                                                if (TextUtils.isEmpty(content)) content = "[文本消息]";
                                            } else if (type == ImMessageBean.TYPE_IMAGE) {
                                                content = "[图片]";
                                            } else if (type == ImMessageBean.TYPE_SOUND) {
                                                content = "[语音]";
                                            } else if (type == ImMessageBean.TYPE_LOCATION) {
                                                content = "[位置]";
                                            } else if (type == ImMessageBean.TYPE_VIDEO) {
                                                content = "[视频]";
                                            } else {
                                                content = "[消息]";
                                            }

                                            // 点击通知直达聊天（没有昵称则用兜底文案）
                                            UserBean u = new UserBean();
                                            u.setId(fromUid);
                                            u.setUserNiceName("10000".equals(fromUid) ? "客服" : ("用户" + fromUid));
                                            Intent intent = new Intent(CommonAppContext.getInstance(), ChatRoomActivity.class);
                                            intent.putExtra(Constants.USER_BEAN, u);
                                            intent.putExtra(Constants.FOLLOW, true);
                                            intent.putExtra(Constants.IM_FROM_HOME, false);
                                            int notifyId;
                                            try {
                                                notifyId = 100000 + Math.abs(Integer.parseInt(fromUid) % 50000);
                                            } catch (Exception e) {
                                                notifyId = 100001;
                                            }
                                            NotificationUtil.sendImNotification(title, content, intent, notifyId);
                                        }
                                    } catch (Exception ignore) {
                                    }
                                }

                                // 交易大厅：联系/下单消息，前台弹窗提示“进入聊天”
                                try {
                                    if (!deliver.isSelf()
                                            && !mOpenChatActivity
                                            && CommonAppConfig.getInstance().isFrontGround()
                                            && deliver.getType() == ImMessageBean.TYPE_TEXT) {
                                        String txt = deliver.getTextMsgContent();
                                        if (!TextUtils.isEmpty(txt) && txt.startsWith("【交易大厅】")) {
                                            // 记录到本地“交易提醒”（消息列表入口 + 60s 提示）
                                            TradeReminderManager.onTradeTextReceived(txt);
                                            long now = System.currentTimeMillis();
                                            // 简单防抖：避免短时间多条消息导致弹窗连发
                                            if (now - mLastTradePopupMs > 1500) {
                                                mLastTradePopupMs = now;
                                                final String fromUid = deliver.getSenderId();
                                                Activity top = CommonAppContext.getTopActivity();
                                                if (top != null && !top.isFinishing()) {
                                                    new DialogUitl.Builder(top)
                                                            .setTitle("交易大厅")
                                                            .setContent(txt)
                                                            .setCancelString("忽略")
                                                            .setConfrimString("进入聊天")
                                                            .setCancelable(true)
                                                            .setClickCallback(new DialogUitl.SimpleCallback2() {
                                                                @Override
                                                                public void onConfirmClick(android.app.Dialog dialog, String content) {
                                                                    try {
                                                                        dialog.dismiss();
                                                                        if (TextUtils.isEmpty(fromUid)) return;
                                                                        UserBean u = new UserBean();
                                                                        u.setId(fromUid);
                                                                        u.setUserNiceName("用户" + fromUid);
                                                                        ChatRoomActivity.forward(top, u, true, false);
                                                                    } catch (Exception ignore) {
                                                                    }
                                                                }

                                                                @Override
                                                                public void onCancelClick() {
                                                                    // ignore
                                                                }
                                                            })
                                                            .build()
                                                            .show();
                                                }
                                            }
                                        }
                                    }
                                } catch (Exception ignore) {
                                }
                            }
                        });
                    }
                } catch (Exception ignore) {
                }
            }
        });
    }

    private void emitSend(final String toUid, final int type, final String clientMsgId, final org.json.JSONObject content,
                          final ImMessageBean imMsgBean, final ImMessageUtil.SendMsgCallback callback) {
        org.json.JSONObject payload = new org.json.JSONObject();
        try {
            payload.put("to_uid", toUid);
            payload.put("type", type);
            payload.put("client_msg_id", clientMsgId);
            payload.put("content", content);
        } catch (Exception ignore) {
        }
        final boolean[] done = new boolean[]{false};
        // ack 超时兜底：避免连接失败时 UI 一直“发送中”
        final Runnable timeoutTask = new Runnable() {
            @Override
            public void run() {
                if (done[0]) return;
                done[0] = true;
                imMsgBean.setStatus(ImMessageBean.STATUS_SEND_FAIL);
                if (callback != null) {
                    callback.onEnd(imMsgBean, false);
                }
                // 仅在聊天页给用户一个明确提示
                runOnMainThread(new Runnable() {
                    @Override
                    public void run() {
                        String tip = "聊天服务连接失败，请稍后再试";
                        if (!TextUtils.isEmpty(mLastConnectError)) {
                            tip = tip + "（" + mLastConnectError + "）";
                        }
                        ToastUtil.show(tip);
                    }
                });
            }
        };
        mMainHandler.postDelayed(timeoutTask, 8000);
        mSocket.emit("im:send", payload, new Ack() {
            @Override
            public void call(Object... args) {
                if (done[0]) return;
                done[0] = true;
                try {
                    mMainHandler.removeCallbacks(timeoutTask);
                } catch (Exception ignore) {
                }
                boolean ok = false;
                String idStr = null;
                try {
                    if (args != null && args.length > 0 && args[0] != null) {
                        JSONObject resp = parseToFastJson(args[0]);
                        if (resp != null && resp.getBooleanValue("ok")) {
                            ok = true;
                            idStr = resp.getString("id");
                        }
                    }
                } catch (Exception ignore) {
                }
                if (ok && !TextUtils.isEmpty(idStr)) {
                    imMsgBean.setMsgId(idStr);
                    imMsgBean.setStatus(ImMessageBean.STATUS_SEND_SUCC);
                    if (callback != null) {
                        runOnMainThread(new Runnable() {
                            @Override
                            public void run() {
                                callback.onEnd(imMsgBean, true);
                            }
                        });
                    }
                } else {
                    imMsgBean.setStatus(ImMessageBean.STATUS_SEND_FAIL);
                    if (callback != null) {
                        runOnMainThread(new Runnable() {
                            @Override
                            public void run() {
                                callback.onEnd(imMsgBean, false);
                            }
                        });
                    }
                }
            }
        });
    }

    private String genClientMsgId() {
        return "c_" + DateFormatUtil.getVideoCurTimeString() + "_" + System.currentTimeMillis();
    }

    private ImMessageBean buildLocalText(String text) {
        ImMessageBean.TextMsgBean entry = new ImMessageBean.TextMsgBean(
                "local_" + System.currentTimeMillis(),
                CommonAppConfig.getInstance().getUid(),
                "",
                System.currentTimeMillis() / 1000,
                true
        );
        entry.setText(text);
        return new ImMessageBean(entry, ImMessageBean.TYPE_TEXT, ImMessageBean.STATUS_SEND_ING);
    }

    private ImMessageBean buildLocalImage(String localPath) {
        ImMessageBean.ImageMsgBean entry = new ImMessageBean.ImageMsgBean(
                "local_" + System.currentTimeMillis(),
                CommonAppConfig.getInstance().getUid(),
                "",
                System.currentTimeMillis() / 1000,
                true
        );
        entry.setLocalPath(localPath);
        return new ImMessageBean(entry, ImMessageBean.TYPE_IMAGE, ImMessageBean.STATUS_SEND_ING);
    }

    private ImMessageBean buildLocalSound(String localPath, int duration) {
        ImMessageBean.SoundMsgBean entry = new ImMessageBean.SoundMsgBean(
                "local_" + System.currentTimeMillis(),
                CommonAppConfig.getInstance().getUid(),
                "",
                System.currentTimeMillis() / 1000,
                true
        );
        entry.setDuration(duration);
        if (!TextUtils.isEmpty(localPath)) {
            try {
                entry.setSoundFile(new File(localPath));
            } catch (Exception ignore) {
            }
        }
        return new ImMessageBean(entry, ImMessageBean.TYPE_SOUND, ImMessageBean.STATUS_SEND_ING);
    }

    private ImMessageBean buildLocalLocation(String address, double lng, double lat) {
        ImMessageBean.LocationMsgBean entry = new ImMessageBean.LocationMsgBean(
                "local_" + System.currentTimeMillis(),
                CommonAppConfig.getInstance().getUid(),
                "",
                System.currentTimeMillis() / 1000,
                true
        );
        entry.setAddress(address);
        entry.setLng(lng);
        entry.setLat(lat);
        return new ImMessageBean(entry, ImMessageBean.TYPE_LOCATION, ImMessageBean.STATUS_SEND_ING);
    }

    private ImMessageBean buildLocalStub(int type) {
        ImMessageBean.TextMsgBean entry = new ImMessageBean.TextMsgBean(
                "local_" + System.currentTimeMillis(),
                CommonAppConfig.getInstance().getUid(),
                "",
                System.currentTimeMillis() / 1000,
                true
        );
        return new ImMessageBean(entry, type, ImMessageBean.STATUS_SEND_FAIL);
    }

    private ImMessageBean parseImMessage(JSONObject o) {
        if (o == null) return null;
        int type = o.getIntValue("type");
        String msgId = o.getString("id");
        String fromUid = o.getString("from_uid");
        long ts = o.getLongValue("ts");
        boolean self = o.getBooleanValue("self");
        if (TextUtils.isEmpty(msgId) || TextUtils.isEmpty(fromUid)) return null;
        if (type == ImMessageBean.TYPE_TEXT) {
            ImMessageBean.TextMsgBean entry = new ImMessageBean.TextMsgBean(msgId, fromUid, "", ts, self);
            entry.setText(o.getString("text"));
            try {
                JSONObject trade = o.getJSONObject("trade");
                if (trade != null) {
                    entry.setExtraJson(trade.toJSONString());
                }
            } catch (Exception ignore) {
            }
            return new ImMessageBean(entry, ImMessageBean.TYPE_TEXT, ImMessageBean.STATUS_SEND_SUCC);
        } else if (type == ImMessageBean.TYPE_IMAGE) {
            ImMessageBean.ImageMsgBean entry = new ImMessageBean.ImageMsgBean(msgId, fromUid, "", ts, self);
            String origin = o.getString("origin");
            String thumb = o.getString("thumb");
            entry.setOriginImageUrl(origin);
            entry.setThumbImageUrl(thumb);
            entry.setWidth(o.getIntValue("w"));
            entry.setHeight(o.getIntValue("h"));
            try {
                JSONObject trade = o.getJSONObject("trade");
                if (trade != null) {
                    entry.setExtraJson(trade.toJSONString());
                }
            } catch (Exception ignore) {
            }
            if (!TextUtils.isEmpty(origin)) {
                mImageOriginUrlMap.put(msgId, origin);
            }
            return new ImMessageBean(entry, ImMessageBean.TYPE_IMAGE, ImMessageBean.STATUS_SEND_SUCC);
        } else if (type == ImMessageBean.TYPE_SOUND) {
            ImMessageBean.SoundMsgBean entry = new ImMessageBean.SoundMsgBean(msgId, fromUid, "", ts, self);
            entry.setDuration(o.getIntValue("duration"));
            String url = o.getString("url");
            if (!TextUtils.isEmpty(url)) {
                mSoundUrlMap.put(msgId, url);
            }
            return new ImMessageBean(entry, ImMessageBean.TYPE_SOUND, ImMessageBean.STATUS_SEND_SUCC);
        } else if (type == ImMessageBean.TYPE_LOCATION) {
            ImMessageBean.LocationMsgBean entry = new ImMessageBean.LocationMsgBean(msgId, fromUid, "", ts, self);
            entry.setAddress(o.getString("address"));
            entry.setLng(o.getDoubleValue("lng"));
            entry.setLat(o.getDoubleValue("lat"));
            return new ImMessageBean(entry, ImMessageBean.TYPE_LOCATION, ImMessageBean.STATUS_SEND_SUCC);
        } else if (type == ImMessageBean.TYPE_VIDEO) {
            ImMessageBean.VideoMsgBean entry = new ImMessageBean.VideoMsgBean(msgId, fromUid, "", ts, self);
            entry.setVideoUrl(o.getString("url"));
            entry.setThumbUrl(o.getString("thumb"));
            entry.setDuration(o.getIntValue("duration"));
            return new ImMessageBean(entry, ImMessageBean.TYPE_VIDEO, ImMessageBean.STATUS_SEND_SUCC);
        }
        return null;
    }

    private File buildVideoThumbFile(String videoPath) {
        if (TextUtils.isEmpty(videoPath)) return null;
        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        try {
            mmr.setDataSource(videoPath);
            Bitmap bmp = mmr.getFrameAtTime(0);
            if (bmp == null) {
                return null;
            }
            File dir = new File(CommonAppConfig.IMAGE_PATH);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File out = new File(dir, "im_video_thumb_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = null;
            try {
                fos = new FileOutputStream(out);
                bmp.compress(Bitmap.CompressFormat.JPEG, 80, fos);
                fos.flush();
                return out;
            } finally {
                if (fos != null) {
                    try {
                        fos.close();
                    } catch (Exception ignore) {
                    }
                }
            }
        } catch (Exception ignore) {
            return null;
        } finally {
            try {
                mmr.release();
            } catch (Exception ignore) {
            }
        }
    }

    private ImMessageBean buildLocalVideo(String localVideoPath, String localThumbPath, int duration) {
        ImMessageBean.VideoMsgBean entry = new ImMessageBean.VideoMsgBean(
                "local_" + System.currentTimeMillis(),
                CommonAppConfig.getInstance().getUid(),
                "",
                System.currentTimeMillis() / 1000,
                true
        );
        entry.setLocalVideoPath(localVideoPath);
        entry.setLocalThumbPath(localThumbPath);
        entry.setDuration(duration);
        return new ImMessageBean(entry, ImMessageBean.TYPE_VIDEO, ImMessageBean.STATUS_SEND_ING);
    }

    private JSONObject parseToFastJson(Object obj) {
        if (obj == null) return null;
        try {
            if (obj instanceof org.json.JSONObject) {
                return JSONObject.parseObject(((org.json.JSONObject) obj).toString());
            }
            if (obj instanceof org.json.JSONArray) {
                JSONObject wrap = new JSONObject();
                wrap.put("list", JSONArray.parseArray(((org.json.JSONArray) obj).toString()));
                return wrap;
            }
            return JSONObject.parseObject(String.valueOf(obj));
        } catch (Exception ignore) {
            return null;
        }
    }
}


