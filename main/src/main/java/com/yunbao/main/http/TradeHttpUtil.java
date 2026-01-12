package com.yunbao.main.http;

import android.text.TextUtils;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.http.HttpClient;

/**
 * 交易大厅：走 game-api /v1/trade（已通过 Nginx 反代到与 appapi 同域名）
 */
public class TradeHttpUtil {

    private static String getBaseUrl() {
        String host = CommonAppConfig.HOST;
        if (TextUtils.isEmpty(host)) {
            host = "";
        }
        // host 末尾可能没有 /
        if (host.endsWith("/")) {
            host = host.substring(0, host.length() - 1);
        }
        return host;
    }

    private static String u(String path) {
        if (TextUtils.isEmpty(path)) {
            return getBaseUrl();
        }
        if (!path.startsWith("/")) {
            return getBaseUrl() + "/" + path;
        }
        return getBaseUrl() + path;
    }

    public static void getHallListings(int p, int per, HttpCallback callback) {
        HttpClient.getInstance()
                .getString(u("/v1/trade/listings"), TradeHttpConsts.GET_TRADE_LISTINGS)
                .params("p", p)
                .params("per", per)
                .execute(callback);
    }

    public static void getMyListings(int p, int per, HttpCallback callback) {
        HttpClient.getInstance()
                .getString(u("/v1/trade/me/listings"), TradeHttpConsts.TRADE_ME_LISTINGS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .params("per", per)
                .execute(callback);
    }

    public static void getMyOrders(String role, int p, int per, HttpCallback callback) {
        HttpClient.getInstance()
                .getString(u("/v1/trade/me/orders"), TradeHttpConsts.TRADE_ME_ORDERS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("role", role)
                .params("p", p)
                .params("per", per)
                .execute(callback);
    }

    public static void createVotesListing(int votesAmount, int price, HttpCallback callback) {
        HttpClient.getInstance()
                .postString(u("/v1/trade/listings/create-votes"), TradeHttpConsts.CREATE_TRADE_VOTES)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("votes_amount", votesAmount)
                .params("price", price)
                .execute(callback);
    }

    public static void createGiftListing(String itemsJson, int price, HttpCallback callback) {
        HttpClient.getInstance()
                .postString(u("/v1/trade/listings/create-gift"), TradeHttpConsts.CREATE_TRADE_GIFT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("items_json", itemsJson)
                .params("price", price)
                .execute(callback);
    }

    public static void buyListing(String listingId, HttpCallback callback) {
        HttpClient.getInstance()
                .postString(u("/v1/trade/buy"), TradeHttpConsts.TRADE_BUY)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("listing_id", listingId)
                .execute(callback);
    }

    public static void cancelOrder(String orderId, HttpCallback callback) {
        HttpClient.getInstance()
                .postString(u("/v1/trade/order/cancel"), TradeHttpConsts.TRADE_ORDER_CANCEL)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("order_id", orderId)
                .execute(callback);
    }

    public static void cancelListing(String listingId, HttpCallback callback) {
        HttpClient.getInstance()
                .postString(u("/v1/trade/listing/cancel"), TradeHttpConsts.TRADE_LISTING_CANCEL)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("listing_id", listingId)
                .execute(callback);
    }

    public static void confirmOrder(String orderId, HttpCallback callback) {
        HttpClient.getInstance()
                .postString(u("/v1/trade/order/confirm"), TradeHttpConsts.TRADE_ORDER_CONFIRM)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("order_id", orderId)
                .execute(callback);
    }

    /**
     * 买家标记“已付款”：服务端记录并提醒卖家（不改变成交状态，仍需卖家确认成交）
     */
    public static void markOrderPaid(String orderId, HttpCallback callback) {
        HttpClient.getInstance()
                .postString(u("/v1/trade/order/paid"), TradeHttpConsts.TRADE_ORDER_PAID)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("order_id", orderId)
                .execute(callback);
    }

    public static void disputeOrder(String orderId, String reason, HttpCallback callback) {
        HttpClient.getInstance()
                .postString(u("/v1/trade/order/dispute"), TradeHttpConsts.TRADE_ORDER_DISPUTE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("order_id", orderId)
                .params("reason", reason)
                .execute(callback);
    }

    public static void reviewOrder(String orderId, int score, String content, HttpCallback callback) {
        HttpClient.getInstance()
                .postString(u("/v1/trade/order/review"), TradeHttpConsts.TRADE_ORDER_REVIEW)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("order_id", orderId)
                .params("score", score)
                .params("content", content)
                .execute(callback);
    }

    public static void getOrderDetail(String orderId, HttpCallback callback) {
        HttpClient.getInstance()
                .getString(u("/v1/trade/order/detail"), TradeHttpConsts.TRADE_ORDER_DETAIL)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("order_id", orderId)
                .execute(callback);
    }

    public static void cancelAll() {
        HttpClient.getInstance().cancel(TradeHttpConsts.GET_TRADE_LISTINGS);
        HttpClient.getInstance().cancel(TradeHttpConsts.CREATE_TRADE_VOTES);
        HttpClient.getInstance().cancel(TradeHttpConsts.TRADE_BUY);
        HttpClient.getInstance().cancel(TradeHttpConsts.TRADE_ME_LISTINGS);
        HttpClient.getInstance().cancel(TradeHttpConsts.TRADE_ME_ORDERS);
        HttpClient.getInstance().cancel(TradeHttpConsts.TRADE_ORDER_CANCEL);
        HttpClient.getInstance().cancel(TradeHttpConsts.TRADE_LISTING_CANCEL);
        HttpClient.getInstance().cancel(TradeHttpConsts.TRADE_ORDER_CONFIRM);
        HttpClient.getInstance().cancel(TradeHttpConsts.TRADE_ORDER_DISPUTE);
        HttpClient.getInstance().cancel(TradeHttpConsts.TRADE_ORDER_DETAIL);
    }
}


