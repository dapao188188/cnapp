package com.yunbao.im.utils;

import android.net.Uri;
import android.text.TextUtils;

import com.yunbao.common.CommonAppConfig;

/**
 * 从 CommonAppConfig.HOST（通常是 https://domain/appapi/）推导出 Socket 连接 baseUrl（https://domain）。
 */
public class ImSocketUrlUtil {

    private ImSocketUrlUtil() {
    }

    public static String getSocketBaseUrl() {
        // 允许通过 Manifest meta-data 强制指定（便于“同机但未做 Nginx 反代/非 443 端口”场景）
        // AndroidManifest.xml:
        // <meta-data android:name="IM_SOCKET_HOST" android:value="https://your-domain.com:8801" />
        try {
            String forced = CommonAppConfig.getMetaDataString("IM_SOCKET_HOST");
            if (!TextUtils.isEmpty(forced)) {
                return trimSlash(forced);
            }
        } catch (Throwable ignore) {
        }

        String host = CommonAppConfig.HOST;
        if (TextUtils.isEmpty(host)) {
            return "";
        }
        // 常见：SERVER_HOST 配成 https://xxx.com/appapi/
        try {
            Uri u = Uri.parse(host);
            String scheme = u.getScheme();
            String h = u.getHost();
            int port = u.getPort();
            if (!TextUtils.isEmpty(scheme) && !TextUtils.isEmpty(h)) {
                if (port > 0) {
                    return scheme + "://" + h + ":" + port;
                }
                return scheme + "://" + h;
            }
        } catch (Throwable ignore) {
        }
        // fallback：粗暴截断到 /appapi 之前
        int idx = host.indexOf("/appapi");
        if (idx > 0) {
            return trimSlash(host.substring(0, idx));
        }
        return trimSlash(host);
    }

    private static String trimSlash(String s) {
        if (TextUtils.isEmpty(s)) return s;
        String v = s.trim();
        while (v.endsWith("/")) {
            v = v.substring(0, v.length() - 1);
        }
        return v;
    }
}


