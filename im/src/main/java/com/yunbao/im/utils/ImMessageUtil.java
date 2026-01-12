package com.yunbao.im.utils;

import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.utils.WordFilterUtil;
import com.yunbao.im.bean.ImConversationBean;
import com.yunbao.im.bean.ImMessageBean;
import com.yunbao.im.interfaces.ImClient;
import com.yunbao.im.tpns.TpnsUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by cxf on 2017/8/10.
 * IM各种功能
 */

public class ImMessageUtil {

    private static ImMessageUtil sInstance;
    private ImClient mImClient;

    private ImMessageUtil() {
        // 自研 IM（Socket.IO + 落库），用于客服在线聊天
        // 若服务端未部署/不可用，会在具体调用处降级为失败回调，不影响主流程
        mImClient = new SocketIoImClient();
    }

    public static ImMessageUtil getInstance() {
        if (sInstance == null) {
            synchronized (ImMessageUtil.class) {
                if (sInstance == null) {
                    sInstance = new ImMessageUtil();
                }
            }
        }
        return sInstance;
    }


    public void init() {
        if (mImClient != null) {
            mImClient.init();
        }
    }

    /**
     * 登录IM
     */
    public void loginImClient(String uid) {
        if (mImClient != null) {
            mImClient.loginImClient(uid);
        }
    }


    /**
     * 登出IM
     */
    public void logoutImClient() {
        if (mImClient != null) {
            mImClient.logoutImClient();
        }
        TpnsUtil.clearPushAccount();
    }

    /**
     * 获取会话列表
     */
    public void getConversationList(CommonCallback<List<ImConversationBean>> callback) {
        if (mImClient != null) {
            // 兜底：部分服务端/落库实现可能会返回重复会话（同一个 peerUid 多条），这里统一按 uid 去重合并
            mImClient.getConversationList(new CommonCallback<List<ImConversationBean>>() {
                @Override
                public void callback(List<ImConversationBean> list) {
                    if (callback != null) {
                        callback.callback(dedupeConversationList(list));
                    }
                }
            });
        }
    }

    /**
     * 会话去重合并：
     * - 单聊：按 userID 合并
     * - 群聊：按 groupID 合并
     * 合并策略：保留 lastMsgTime 最大的一条作为主体；未读数累加；缺失的 peerName/avatar 用非空补齐。
     */
    private static List<ImConversationBean> dedupeConversationList(List<ImConversationBean> list) {
        if (list == null || list.isEmpty()) return list;
        Map<String, ImConversationBean> m = new LinkedHashMap<>();
        for (ImConversationBean b : list) {
            if (b == null) continue;
            String key;
            if (b.isGroup()) {
                String gid = b.getGroupID();
                if (gid == null || gid.length() == 0 || "0".equals(gid)) continue;
                key = "g:" + gid;
            } else {
                String uid = b.getUserID();
                if (uid == null || uid.length() == 0 || "0".equals(uid)) continue;
                key = "u:" + uid;
            }
            ImConversationBean exist = m.get(key);
            if (exist == null) {
                m.put(key, b);
                continue;
            }
            // 累加未读
            try {
                exist.setUnReadCount(exist.getUnReadCount() + b.getUnReadCount());
            } catch (Exception ignore) {
            }
            // 选 lastMsgTime 更大者作为“最新会话主体”
            if (b.getLastMsgTime() > exist.getLastMsgTime()) {
                // 尽量把已有的 peerName/avatar 补给新主体
                try {
                    if ((b.getPeerName() == null || b.getPeerName().length() == 0) && exist.getPeerName() != null) {
                        b.setPeerName(exist.getPeerName());
                    }
                    if ((b.getPeerAvatar() == null || b.getPeerAvatar().length() == 0) && exist.getPeerAvatar() != null) {
                        b.setPeerAvatar(exist.getPeerAvatar());
                    }
                } catch (Exception ignore) {
                }
                // 未读数转移到新主体
                try {
                    b.setUnReadCount(exist.getUnReadCount());
                } catch (Exception ignore) {
                }
                m.put(key, b);
            } else {
                // 用新的非空资料补齐旧主体
                try {
                    if ((exist.getPeerName() == null || exist.getPeerName().length() == 0) && b.getPeerName() != null) {
                        exist.setPeerName(b.getPeerName());
                    }
                    if ((exist.getPeerAvatar() == null || exist.getPeerAvatar().length() == 0) && b.getPeerAvatar() != null) {
                        exist.setPeerAvatar(b.getPeerAvatar());
                    }
                } catch (Exception ignore) {
                }
            }
        }
        return new ArrayList<>(m.values());
    }

    /**
     * 获取消息列表
     */
    public void getMessageList(String toUid, CommonCallback<List<ImMessageBean>> callback) {
        if (mImClient != null) {
            mImClient.getMessageList(toUid, callback);
        }
    }

    /**
     * 获取未读消息数
     */
    public ImUnReadCount getUnReadMsgCount() {
        if (mImClient != null) {
            return mImClient.getUnReadMsgCount();
        }
        return null;
    }

    /**
     * 设置某个会话的消息为已读
     *
     * @param toUid 对方uid
     */
    public void markConversationAsRead(String toUid) {
        if (mImClient != null) {
            mImClient.markConversationAsRead(toUid);
        }
    }

    /**
     * 标记所有会话为已读  即忽略所有未读
     */
    public void markAllConversationAsRead() {
        if (mImClient != null) {
            mImClient.markAllConversationAsRead();
        }
    }


    /**
     * 获取图片文件
     *
     * @param thumbnail 是否是缩略图
     */
    public void getImageFile(ImMessageBean bean, boolean thumbnail, CommonCallback<File> commonCallback) {
        if (mImClient != null) {
            mImClient.getImageFile(bean, thumbnail, commonCallback);
        }
    }

    /**
     * 获取语音文件
     */
    public void getSoundFile(ImMessageBean bean, CommonCallback<File> commonCallback) {
        if (mImClient != null) {
            mImClient.getSoundFile(bean, commonCallback);
        }
    }

    /**
     * 发送单聊文本消息
     *
     * @param text  消息内容
     * @param toUid 对方的uid
     */
    public void sendC2CTextMessage(String text, String toUid, ImMessageUtil.SendMsgCallback callback) {
        text = WordFilterUtil.getInstance().filter(text);
        if (mImClient != null) {
            mImClient.sendC2CTextMessage(text, toUid, callback);
        }
    }

    /**
     * 发送单聊图片消息
     *
     * @param filePath 图片文件本地路径
     * @param toUid    对方的uid
     */
    public void sendC2CImageMessage(String filePath, String toUid, final ImMessageUtil.SendMsgCallback callback) {
        if (mImClient != null) {
            mImClient.sendC2CImageMessage(filePath, toUid, callback);
        }
    }

    /**
     * 发送带 trade 元数据的图片消息（收款码/付款凭证）
     */
    public void sendC2CTradeImageMessage(String filePath, String toUid, com.alibaba.fastjson.JSONObject trade, final ImMessageUtil.SendMsgCallback callback) {
        if (mImClient != null) {
            mImClient.sendC2CTradeImageMessage(filePath, toUid, trade, callback);
        }
    }

    /**
     * 发送单聊语音消息
     *
     * @param filePath 语音文件本地路径
     * @param toUid    对方的uid
     * @param duration 语音时长，单位 s
     */
    public void sendC2CSoundMessage(String filePath, int duration, String toUid, ImMessageUtil.SendMsgCallback callback) {
        if (mImClient != null) {
            mImClient.sendC2CSoundMessage(filePath, duration, toUid, callback);
        }
    }

    /**
     * 发送单聊位置消息
     *
     * @param address 详细地址
     * @param lng     经度
     * @param lat     纬度
     * @param toUid   对方的uid
     */
    public void sendC2CLocationMessage(String address, double lng, double lat, String toUid, SendMsgCallback callback) {
        if (mImClient != null) {
            mImClient.sendC2CLocationMessage(address, lng, lat, toUid, callback);
        }
    }

    /**
     * 发送单聊视频消息（mp4）
     *
     * @param filePath 本地视频路径
     * @param duration 视频时长，单位 s
     * @param toUid    对方 uid
     */
    public void sendC2CVideoMessage(String filePath, int duration, String toUid, SendMsgCallback callback) {
        if (mImClient != null) {
            mImClient.sendC2CVideoMessage(filePath, duration, toUid, callback);
        }
    }

    /**
     * 删除会话记录
     */
    public void removeConversation(String uid) {
        if (mImClient != null) {
            mImClient.removeConversation(uid);
        }
    }

    /**
     * 撤回消息
     */
    public void revokeMessage(String toUid, String v2MsgId) {
        if (mImClient != null) {
            mImClient.revokeMessage(toUid, v2MsgId);
        }
    }


    /**
     * 发送商品自定义消息
     */
    public void sendGoodsMessage(List<String> toUids, String goodsJson, Runnable allComplete) {
        if (mImClient != null) {
            mImClient.sendGoodsMessage(toUids, goodsJson, allComplete);
        }
    }

    /**
     * 是否打开聊天Activity
     */
    public void setOpenChatActivity(boolean openChatActivity) {
        if (mImClient != null) {
            mImClient.setOpenChatActivity(openChatActivity);
        }
    }


    public void playRing() {
        if (mImClient != null) {
            mImClient.playRing();
        }
    }

    public void changeString(){
        if (mImClient != null) {
            mImClient.changeString();
        }
    }

    public interface SendMsgCallback {
        void onStart(ImMessageBean imMsgBean);

        void onProgress(ImMessageBean imMsgBean, int progress);

        void onEnd(ImMessageBean imMsgBean, boolean success);
    }

}
