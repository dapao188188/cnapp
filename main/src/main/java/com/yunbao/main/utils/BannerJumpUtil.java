package com.yunbao.main.utils;

import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;

import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.utils.QiniuUrlUtil;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.activity.WebViewActivity;
import com.yunbao.main.presenter.CheckLivePresenter;
import com.yunbao.live.bean.LiveBean;

import java.util.List;

/**
 * 首页轮播/广告跳转工具
 *
 * 兼容：
 * - http/https：打开 WebView
 * - 相对路径(/appapi/... 或 /portal/...)：打开 WebView（交给 QiniuUrlUtil.rewrite 处理）
 *
 * 新增（可由后台 slide_item.url 配置）：
 * - live://?uid=25000285&stream=25000285_123456 或 live://25000285/25000285_123456
 * - user://25000285 或 user://?uid=25000285
 * - coin:// （打开充值）
 *
 * 说明：直播间跳转需要 uid+stream 才能复用现有 CheckLivePresenter 流程。
 */
public class BannerJumpUtil {

    private BannerJumpUtil() {
    }

    public static void jump(Context context, String rawLink) {
        if (context == null) return;
        if (TextUtils.isEmpty(rawLink)) return;

        String link = rawLink.trim();
        if (TextUtils.isEmpty(link)) return;

        // 1) http(s) 或 站内相对路径：默认用 WebView
        if (startsWithHttp(link) || link.startsWith("/") || link.contains("/portal/") || link.contains("/appapi/")) {
            WebViewActivity.forward(context, QiniuUrlUtil.rewrite(link));
            return;
        }

        Uri uri = null;
        try {
            uri = Uri.parse(link);
        } catch (Throwable ignore) {
        }
        if (uri == null) {
            WebViewActivity.forward(context, QiniuUrlUtil.rewrite(link));
            return;
        }

        String scheme = uri.getScheme();
        if (TextUtils.isEmpty(scheme)) {
            WebViewActivity.forward(context, QiniuUrlUtil.rewrite(link));
            return;
        }

        scheme = scheme.toLowerCase();

        switch (scheme) {
            case "user": {
                String uid = uri.getQueryParameter("uid");
                if (TextUtils.isEmpty(uid)) {
                    uid = uri.getHost();
                }
                if (TextUtils.isEmpty(uid)) {
                    List<String> ps = uri.getPathSegments();
                    if (ps != null && !ps.isEmpty()) {
                        uid = ps.get(0);
                    }
                }
                if (!TextUtils.isEmpty(uid)) {
                    RouteUtil.forwardUserHome(context, uid);
                }
                return;
            }
            case "coin": {
                RouteUtil.forwardMyCoin(context);
                return;
            }
            case "live": {
                String uid = uri.getQueryParameter("uid");
                String stream = uri.getQueryParameter("stream");
                if (TextUtils.isEmpty(uid)) {
                    uid = uri.getHost();
                }
                if (TextUtils.isEmpty(stream)) {
                    List<String> ps = uri.getPathSegments();
                    // live://uid/stream
                    if (ps != null && ps.size() >= 1) {
                        if (TextUtils.isEmpty(uid)) uid = ps.get(0);
                        if (ps.size() >= 2) stream = ps.get(1);
                    }
                }
                if (TextUtils.isEmpty(uid) || TextUtils.isEmpty(stream)) {
                    ToastUtil.show("轮播跳转配置缺少 uid/stream");
                    return;
                }
                if (!(context instanceof AbsActivity)) {
                    // 无法走 checkLive 的弹窗流程时，降级为 WebView（避免崩溃）
                    WebViewActivity.forward(context, QiniuUrlUtil.rewrite(link));
                    return;
                }
                LiveBean bean = new LiveBean();
                bean.setUid(uid);
                bean.setStream(stream);
                new CheckLivePresenter(context).watchLive(bean);
                return;
            }
            default:
                WebViewActivity.forward(context, QiniuUrlUtil.rewrite(link));
        }
    }

    private static boolean startsWithHttp(String s) {
        return s.startsWith("http://") || s.startsWith("https://");
    }
}


