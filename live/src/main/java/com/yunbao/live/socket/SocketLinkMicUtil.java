package com.yunbao.live.socket;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.UserBean;

/**
 * Created by cxf on 2018/10/25.
 */

public class SocketLinkMicUtil {

    /**
     * 观众申请连麦
     */
    public static void audienceApplyLinkMic(SocketClient client) {
        if (client == null) {
            return;
        }
        UserBean u = CommonAppConfig.getInstance().getUserBean();
        if (u == null) {
            return;
        }
        client.send(new SocketSendBean()
                .param("_method_", Constants.SOCKET_LINK_MIC)
                .param("action", 1)
                .param("msgtype", 10)
                .param("uid", u.getId())
                .param("uname", u.getUserNiceName())
                .param("level", u.getLevel())
                .param("sex", u.getSex())
                .param("uhead", u.getAvatar())
                .param("ct", ""));
    }

    /**
     * 主播同意观众连麦请求
     */
    public static void anchorAcceptLinkMic(SocketClient client, String toUid) {
        if (client == null) {
            return;
        }
        UserBean u = CommonAppConfig.getInstance().getUserBean();
        if (u == null) {
            return;
        }
        client.send(new SocketSendBean()
                .param("_method_", Constants.SOCKET_LINK_MIC)
                .param("action", 2)
                .param("msgtype", 10)
                .param("uid", u.getId())
                .param("uname", u.getUserNiceName())
                .param("level", u.getLevel())
                .param("touid", toUid)
                .param("ct", ""));
    }


    /**
     * 主播拒绝观众连麦请求
     */
    public static void anchorRefuseLinkMic(SocketClient client, String touid) {
        if (client == null) {
            return;
        }
        UserBean u = CommonAppConfig.getInstance().getUserBean();
        if (u == null) {
            return;
        }
        client.send(new SocketSendBean()
                .param("_method_", Constants.SOCKET_LINK_MIC)
                .param("action", 3)
                .param("msgtype", 10)
                .param("uid", u.getId())
                .param("uname", u.getUserNiceName())
                .param("level", u.getLevel())
                .param("touid", touid)
                .param("ct", ""));
    }

    /**
     * 主播同意连麦后，观众把自己的流地址发送给主播
     */
    public static void audienceSendLinkMicUrl(SocketClient client, String playUrl) {
        if (client == null) {
            return;
        }
        UserBean u = CommonAppConfig.getInstance().getUserBean();
        if (u == null) {
            return;
        }
        client.send(new SocketSendBean()
                .param("_method_", Constants.SOCKET_LINK_MIC)
                .param("action", 4)
                .param("msgtype", 10)
                .param("uid", u.getId())
                .param("ct", "")
                .param("uname", u.getUserNiceName())
                .param("level", u.getLevel())
                // 让房间里所有人都能拿到头像，用于“连麦头像席位”展示
                .param("uhead", u.getAvatar())
                .param("playurl", playUrl));
    }

    /**
     * 观众断开连麦
     */
    public static void audienceCloseLinkMic(SocketClient client) {
        if (client == null) {
            return;
        }
        UserBean u = CommonAppConfig.getInstance().getUserBean();
        if (u == null) {
            return;
        }
        client.send(new SocketSendBean()
                .param("_method_", Constants.SOCKET_LINK_MIC)
                .param("action", 5)
                .param("msgtype", 10)
                .param("uid", u.getId())
                .param("ct", "")
                .param("uname", u.getUserNiceName()));
    }

    /**
     * 主播断开某人的连麦
     */
    public static void anchorCloseLinkMic(SocketClient client, String touid, String uname) {
        if (client == null) {
            return;
        }
        client.send(new SocketSendBean()
                .param("_method_", Constants.SOCKET_LINK_MIC)
                .param("action", 6)
                .param("msgtype", 10)
                .param("touid", touid)
                .param("ct", "")
                .param("uname", uname));
    }

    /**
     * 主播广播“某用户已在连麦”（用于让所有观众都能显示连麦头像，不依赖 playurl）
     */
    public static void anchorBroadcastLinkMicJoin(SocketClient client, String uid, String uname, String avatar) {
        if (client == null || uid == null) {
            return;
        }
        client.send(new SocketSendBean()
                .param("_method_", Constants.SOCKET_LINK_MIC)
                .param("action", 4)
                .param("msgtype", 10)
                .param("uid", uid)
                .param("uname", uname == null ? "" : uname)
                .param("uhead", avatar == null ? "" : avatar)
                // 兼容旧字段，但我们不再依赖它
                .param("playurl", ""));
    }


    /**
     * 主播正在忙
     */
    public static void anchorBusy(SocketClient client, String touid) {
        if (client == null) {
            return;
        }
        client.send(new SocketSendBean()
                .param("_method_", Constants.SOCKET_LINK_MIC)
                .param("action", 7)
                .param("msgtype", 10)
                .param("touid", touid));
    }

    /**
     * 主播未响应
     */
    public static void anchorNotResponse(SocketClient client, String touid) {
        if (client == null) {
            return;
        }
        client.send(new SocketSendBean()
                .param("_method_", Constants.SOCKET_LINK_MIC)
                .param("action", 8)
                .param("msgtype", 10)
                .param("touid", touid));
    }
}
