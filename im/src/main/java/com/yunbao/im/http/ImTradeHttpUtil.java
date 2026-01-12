package com.yunbao.im.http;

import android.text.TextUtils;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.http.HttpClient;

/**
 * 聊天内交易闭环：直接调用 game-api /v1/trade
 * （避免 im 模块依赖 main 模块的 TradeHttpUtil，防止循环依赖）
 */
public class ImTradeHttpUtil {

    private static HttpCallback ensureCallback(HttpCallback callback) {
        if (callback != null) return callback;
        return new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                // ignore
            }

            @Override
            public void onError() {
                // ignore
            }
        };
    }

    private static String getBaseUrl() {
        String host = CommonAppConfig.HOST;
        if (TextUtils.isEmpty(host)) host = "";
        if (host.endsWith("/")) host = host.substring(0, host.length() - 1);
        return host;
    }

    private static String u(String path) {
        if (TextUtils.isEmpty(path)) return getBaseUrl();
        if (!path.startsWith("/")) return getBaseUrl() + "/" + path;
        return getBaseUrl() + path;
    }

    public static void getOrderDetail(String orderId, HttpCallback callback) {
        HttpClient.getInstance()
                .getString(u("/v1/trade/order/detail"), "im_trade_order_detail")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("order_id", orderId)
                .execute(ensureCallback(callback));
    }

    public static void markOrderPaid(String orderId, HttpCallback callback) {
        HttpClient.getInstance()
                .postString(u("/v1/trade/order/paid"), "im_trade_order_paid")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("order_id", orderId)
                .execute(ensureCallback(callback));
    }

    public static void confirmOrder(String orderId, HttpCallback callback) {
        HttpClient.getInstance()
                .postString(u("/v1/trade/order/confirm"), "im_trade_order_confirm")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("order_id", orderId)
                .execute(ensureCallback(callback));
    }

    public static void disputeOrder(String orderId, String reason, HttpCallback callback) {
        HttpClient.getInstance()
                .postString(u("/v1/trade/order/dispute"), "im_trade_order_dispute")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("order_id", orderId)
                .params("reason", reason)
                .execute(ensureCallback(callback));
    }
}


