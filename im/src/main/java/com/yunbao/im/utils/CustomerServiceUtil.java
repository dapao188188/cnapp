package com.yunbao.im.utils;

import android.content.Context;
import android.text.TextUtils;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.bean.ConfigBean;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.im.activity.ChatRoomActivity;

/**
 * 客服会话工具：
 * - 复用现有 IM 单聊 UI（ChatRoomActivity）
 * - 客服 uid / 昵称 / 头像 / 接待语 从 Home.getConfig 下发（ConfigBean.kefu_*）
 */
public class CustomerServiceUtil {

    // 兜底：服务端未配置时使用（你可以按实际客服账号调整）
    private static final String DEFAULT_KEFU_UID = "10000";
    private static final String DEFAULT_KEFU_NAME = "在线客服";

    public static void open(Context context) {
        if (context == null) {
            return;
        }
        CommonAppConfig.getInstance().getConfig(new CommonCallback<ConfigBean>() {
            @Override
            public void callback(ConfigBean config) {
                UserBean kefu = buildKefuUserBean(config);
                if (kefu == null || TextUtils.isEmpty(kefu.getId())) {
                    return;
                }
                ChatRoomActivity.forward(context, kefu, false, false);
            }
        });
    }

    private static UserBean buildKefuUserBean(ConfigBean config) {
        String uid = null;
        String name = null;
        String avatar = null;
        if (config != null) {
            uid = config.getKefuUid();
            name = config.getKefuName();
            avatar = config.getKefuAvatar();
        }
        if (TextUtils.isEmpty(uid)) {
            uid = DEFAULT_KEFU_UID;
        }
        if (TextUtils.isEmpty(name)) {
            name = DEFAULT_KEFU_NAME;
        }
        UserBean u = new UserBean();
        u.setId(uid);
        u.setUserNiceName(name);
        if (!TextUtils.isEmpty(avatar)) {
            u.setAvatar(avatar);
            u.setAvatarThumb(avatar);
        }
        return u;
    }
}


