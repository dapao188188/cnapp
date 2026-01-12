package com.yunbao.im.utils;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.im.bean.ImConUserBean;
import com.yunbao.im.bean.ImConversationBean;
import com.yunbao.im.event.TradeReminderEvent;

import org.greenrobot.eventbus.EventBus;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 交易大厅提醒（本地）
 * - 入口放在“消息”列表：伪会话条目（Constants.TRADE_ORDER）
 * - App 前台：每 60 秒提示一次（仅当存在待处理交易）
 */
public class TradeReminderManager {

    private static final String PREFIX = "【交易大厅】";
    private static final long TICK_MS = 60_000L;
    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("订单#(\\d+)");

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static boolean sInited;
    private static boolean sRunning;

    private static final Runnable TICK = new Runnable() {
        @Override
        public void run() {
            if (!sRunning) {
                return;
            }
            try {
                maybeRemind();
            } catch (Exception ignore) {
            }
            MAIN.postDelayed(this, TICK_MS);
        }
    };

    private TradeReminderManager() {
    }

    public static void init() {
        if (sInited) {
            return;
        }
        sInited = true;
        com.yunbao.common.interfaces.AppLifecycleUtil.addLifecycleCallback(new com.yunbao.common.interfaces.AppLifecycleUtil.LifecycleCallback() {
            @Override
            public void onAppFrontGround() {
                start();
            }

            @Override
            public void onAppBackGround() {
                stop();
            }
        });
        // 如果启动时就在前台（少数 ROM），也启动一次
        if (CommonAppContext.getInstance() != null && CommonAppContext.getInstance().isFront()) {
            start();
        }
    }

    private static void start() {
        if (sRunning) {
            return;
        }
        sRunning = true;
        MAIN.removeCallbacks(TICK);
        MAIN.post(TICK); // 立刻跑一次
    }

    private static void stop() {
        sRunning = false;
        MAIN.removeCallbacks(TICK);
    }

    public static boolean isTradeText(String text) {
        return !TextUtils.isEmpty(text) && text.startsWith(PREFIX);
    }

    /**
     * 收到交易大厅文本消息时调用：累计待处理数量，并刷新“消息列表”入口。
     */
    public static void onTradeTextReceived(String text) {
        if (!isTradeText(text)) {
            return;
        }
        int c = SpUtil.getInstance().getIntValue(SpUtil.TRADE_PENDING_COUNT, 0);
        c = Math.min(99, Math.max(0, c + 1));
        SpUtil.getInstance().setIntValue(SpUtil.TRADE_PENDING_COUNT, c);
        SpUtil.getInstance().setStringValue(SpUtil.TRADE_LAST_TIP, safeTip(text));
        SpUtil.getInstance().setStringValue(SpUtil.TRADE_LAST_TS, String.valueOf(System.currentTimeMillis()));

        String orderId = parseOrderId(text);
        if (!TextUtils.isEmpty(orderId)) {
            SpUtil.getInstance().setStringValue(SpUtil.TRADE_LAST_ORDER_ID, orderId);
        }
        EventBus.getDefault().post(new TradeReminderEvent());
    }

    public static int getPendingCount() {
        return SpUtil.getInstance().getIntValue(SpUtil.TRADE_PENDING_COUNT, 0);
    }

    public static void clearPending() {
        SpUtil.getInstance().setIntValue(SpUtil.TRADE_PENDING_COUNT, 0);
        SpUtil.getInstance().setStringValue(SpUtil.TRADE_LAST_TIP, "");
        SpUtil.getInstance().setStringValue(SpUtil.TRADE_LAST_ORDER_ID, "");
        SpUtil.getInstance().setStringValue(SpUtil.TRADE_LAST_TS, "");
        EventBus.getDefault().post(new TradeReminderEvent());
    }

    public static ImConUserBean buildTradeEntry() {
        int c = getPendingCount();
        String tip = SpUtil.getInstance().getStringValue(SpUtil.TRADE_LAST_TIP);
        if (TextUtils.isEmpty(tip)) {
            tip = c > 0 ? "你有交易待处理，点击进入" : "暂无待处理交易";
        }
        long nowSec = System.currentTimeMillis() / 1000;

        ImConversationBean con = new ImConversationBean();
        con.setUserID(Constants.TRADE_ORDER);
        con.setLastMsgId("trade_local");
        con.setLastMsgString(tip);
        con.setLastMsgTime(nowSec);
        con.setUnReadCount(Math.max(0, c));
        con.setLastMsgTimeString(""); // 不强制显示时间，避免格式不一致

        ImConUserBean bean = new ImConUserBean();
        bean.setId(Constants.TRADE_ORDER);
        bean.setUserNiceName("交易提醒");
        bean.setAvatar(""); // 头像由 adapter 做特殊兜底显示
        bean.setConBean(con);
        return bean;
    }

    private static void maybeRemind() {
        // 未登录/已退出：不提示（避免用户退出后仍弹“交易未处理”）
        try {
            String uid = CommonAppConfig.getInstance().getUid();
            String token = CommonAppConfig.getInstance().getToken();
            if (TextUtils.isEmpty(uid) || "0".equals(uid) || TextUtils.isEmpty(token)) {
                return;
            }
        } catch (Exception ignore) {
        }
        int c = getPendingCount();
        if (c <= 0) {
            return;
        }
        // 如果正在聊天页，避免打扰（入口仍在消息列表里）
        Activity top = CommonAppContext.getTopActivity();
        if (top != null) {
            String n = top.getClass().getName();
            if (n.contains("ChatRoomActivity") || n.contains("TradeHallActivity") || n.contains("TradeOrderDetailActivity")) {
                return;
            }
        }
        String s = c >= 99 ? "99+" : String.valueOf(c);
        ToastUtil.show("你有 " + s + " 笔交易待处理，去【消息】-【交易提醒】处理");
        EventBus.getDefault().post(new TradeReminderEvent());
    }

    private static String safeTip(String s) {
        if (TextUtils.isEmpty(s)) return "";
        String t = s.trim();
        if (t.length() > 60) {
            t = t.substring(0, 60) + "...";
        }
        return t;
    }

    private static String parseOrderId(String text) {
        if (TextUtils.isEmpty(text)) return "";
        try {
            Matcher m = ORDER_ID_PATTERN.matcher(text);
            if (m.find()) {
                return m.group(1);
            }
        } catch (Exception ignore) {
        }
        return "";
    }
}


