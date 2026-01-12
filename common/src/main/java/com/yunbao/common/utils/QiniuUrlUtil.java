package com.yunbao.common.utils;

import android.net.Uri;
import android.text.TextUtils;

import com.yunbao.common.CommonAppConfig;

/**
 * 七牛域名重写工具：
 * - 把旧域名（qiniu*.jogalive.com）统一替换到新 CDN 域名（Manifest meta-data: QINIU_CDN_HOST）
 * - 用于图片、H5跳转链接等场景
 */
public class QiniuUrlUtil {

    private QiniuUrlUtil() {
    }

    /**
     * @param url 原始URL
     * @return 若命中旧七牛域名则替换为新域名；否则返回原值
     */
    public static String rewrite(String url) {
        if (TextUtils.isEmpty(url)) {
            return url;
        }
        String target = null;
        try {
            target = CommonAppConfig.getMetaDataString("QINIU_CDN_HOST");
        } catch (Throwable ignore) {
        }
        if (TextUtils.isEmpty(target)) {
            return url;
        }
        target = normalizeHost(target);
        if (TextUtils.isEmpty(target)) {
            return url;
        }

        try {
            Uri uri = Uri.parse(url);
            String host = uri.getHost();
            if (TextUtils.isEmpty(host)) {
                return url;
            }
            // 只处理 jogalive.com 下的 qiniu* 子域名（避免误伤第三方链接）
            boolean isOldQiniu = host.toLowerCase().endsWith("jogalive.com") && host.toLowerCase().contains("qiniu");
            if (!isOldQiniu) {
                return url;
            }
            // 已经是目标域名就不处理
            if (host.equalsIgnoreCase(target)) {
                return url;
            }
            return uri.buildUpon().encodedAuthority(target).build().toString();
        } catch (Throwable ignore) {
            return url;
        }
    }

    /**
     * 允许 meta-data 配置为：qn.yjg888.com 或 https://qn.yjg888.com
     */
    private static String normalizeHost(String raw) {
        if (TextUtils.isEmpty(raw)) return raw;
        String v = raw.trim();
        // 去掉末尾 /
        while (v.endsWith("/")) {
            v = v.substring(0, v.length() - 1);
        }
        if (v.startsWith("http://") || v.startsWith("https://")) {
            try {
                Uri u = Uri.parse(v);
                return u.getHost();
            } catch (Throwable ignore) {
                return v;
            }
        }
        return v;
    }
}


