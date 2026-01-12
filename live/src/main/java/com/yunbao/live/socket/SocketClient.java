package com.yunbao.live.socket;

import android.graphics.PointF;
import android.net.Uri;
import android.os.Handler;
import android.os.Message;
import android.text.TextUtils;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.hjq.toast.ToastUtils;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.GoodsBean;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.LanguageUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;
import com.yunbao.live.bean.GlobalGiftBean;
import com.yunbao.live.bean.LiveAnimalWinBean;
import com.yunbao.live.bean.LiveBuyGuardMsgBean;
import com.yunbao.live.bean.LiveChatBean;
import com.yunbao.live.bean.LiveDanMuBean;
import com.yunbao.live.bean.LiveEnterRoomBean;
import com.yunbao.live.bean.LiveGiftPrizePoolWinBean;
import com.yunbao.live.bean.LiveLuckGiftWinBean;
import com.yunbao.live.bean.LiveReceiveGiftBean;
import com.yunbao.live.bean.LiveUserGiftBean;
import com.yunbao.live.event.FreshFoodGiftEvent;
import com.yunbao.live.event.FreshFoodHistoryEvent;
import com.yunbao.live.event.LiveMicSeatEvent;
import com.yunbao.live.event.MeishiKaiEvent;
import org.greenrobot.eventbus.EventBus;
import org.json.JSONArray;
import org.json.JSONException;
import java.lang.ref.WeakReference;
import java.util.List;
import io.socket.client.IO;
import io.socket.client.Socket;
import io.socket.emitter.Emitter;

/**
 * Created by cxf on 2018/10/9.
 */

public class SocketClient {

    private static final String TAG = "socket";
    private Socket mSocket;
    private String mLiveUid;
    private String mStream;
    private SocketHandler mSocketHandler;

    public SocketClient(String url, SocketMessageListener listener) {
        /**
         * 重要：这里是【直播间】Socket（path=/ws/），用于直播间消息、用户列表、连麦等实时功能。
         * - 它不是 IM 的 Socket.IO（/socket.io2/），两套通道不要混改。
         * - 线上曾出现后端 Live.enterRoom 返回的 chatserver 被双重转义（https:\\/\\/xxx），
         *   直接导致 URL 解析异常、Socket 无法初始化，从而表现为“没有 socket/聊天列表看不到”。
         * - 因此这里必须做 normalizeSocketServerUrl 兼容；除非同时改后端输出并全量灰度验证，否则不要随意改动。
         */
        url = normalizeSocketServerUrl(url);
        if (!TextUtils.isEmpty(url)) {
            try {
                IO.Options option = new IO.Options();
                option.forceNew = true;
                option.reconnection = true;
                option.reconnectionDelay = 2000;
                option.path = "/ws/";
                option.transports = new String[] { "websocket" };
                mSocket = IO.socket(url, option);
                mSocket.on(Socket.EVENT_CONNECT, mConnectListener);//连接成功
                mSocket.on(Socket.EVENT_DISCONNECT, mDisConnectListener);//断开连接
                mSocket.on(Socket.EVENT_CONNECT_ERROR, mErrorListener);//连接错误
                mSocket.on(Socket.EVENT_CONNECT_TIMEOUT, mTimeOutListener);//连接超时
                mSocket.on(Socket.EVENT_RECONNECT, mReConnectListener);//重连
                mSocket.on(Constants.SOCKET_CONN, onConn);//连接socket消息
                mSocket.on(Constants.SOCKET_BROADCAST, onBroadcast);//接收服务器广播的具体业务逻辑相关的消息
                mSocketHandler = new SocketHandler(listener);
            } catch (Exception e) {
                LogUtil.e(TAG, "socket url 异常--->" + e.getMessage() + " url=" + url);
            }
        }
    }

    /**
     * 兼容后端返回的 chatserver 被双重转义（例如：https:\\/\\/admin.xxx.com）
     * 目标：归一化为 https://admin.xxx.com
     *
     * 注意：请不要轻易删除/改写该方法。它是线上兼容性修复点。
     */
    private static String normalizeSocketServerUrl(String url) {
        if (TextUtils.isEmpty(url)) {
            return url;
        }
        String u = url.trim();
        if (TextUtils.isEmpty(u)) {
            return u;
        }
        // 1) 去掉多余反斜杠（把 https:\\/\\/a.b 变成 https:////a.b）
        if (u.contains("\\")) {
            u = u.replace("\\", "");
        }
        // 2) 规整 scheme 后的斜杠数量（https:////a.b -> https://a.b；https:///a.b -> https://a.b）
        // 注意：只修正开头的 scheme 部分，避免误伤路径中的 ///
        u = u.replaceFirst("^(https?):/{3,}", "$1://");
        // 3) 最后兜底：若是 http:/a.b 这种，补齐为 http://a.b
        u = u.replaceFirst("^(https?):/([^/])", "$1://$2");
        return u;
    }


    public void connect(String liveuid, String stream) {
        mLiveUid = liveuid;
        mStream = stream;
        if (mSocket != null) {
            mSocket.connect();
        }
        if (mSocketHandler != null) {
            mSocketHandler.setLiveUid(liveuid);
        }
    }

    public void disConnect() {
        if (mSocket != null) {
            mSocket.close();
            mSocket.off();
        }
        if (mSocketHandler != null) {
            mSocketHandler.release();
        }
        mSocketHandler = null;
        mLiveUid = null;
        mStream = null;
    }

    /**
     * 向服务发送连接消息
     */
    private void conn() {
        org.json.JSONObject data = new org.json.JSONObject();
        try {
            data.put("uid", CommonAppConfig.getInstance().getUid());
            data.put("token", CommonAppConfig.getInstance().getToken());
            data.put("mobileid", CommonAppConfig.getInstance().getDeviceId());
            data.put("liveuid", mLiveUid);
            data.put("roomnum", mLiveUid);
            data.put("stream", mStream);
            mSocket.emit("conn", data);
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }


    private Emitter.Listener mConnectListener = new Emitter.Listener() {
        @Override
        public void call(Object... args) {
            LogUtil.e(TAG, "--onConnect-->" + args);
            conn();
        }
    };

    private Emitter.Listener mReConnectListener = new Emitter.Listener() {
        @Override
        public void call(Object... args) {
            LogUtil.e(TAG, "--reConnect-->" + args);
            //conn();
        }
    };

    private Emitter.Listener mDisConnectListener = new Emitter.Listener() {
        @Override
        public void call(Object... args) {
            LogUtil.e(TAG, "--onDisconnect-->" + args);
            if (mSocketHandler != null) {
                mSocketHandler.sendEmptyMessage(Constants.SOCKET_WHAT_DISCONN);
            }
        }
    };
    private Emitter.Listener mErrorListener = new Emitter.Listener() {
        @Override
        public void call(Object... args) {
            LogUtil.e(TAG, "--onConnectError-->" + args);
        }
    };

    private Emitter.Listener mTimeOutListener = new Emitter.Listener() {
        @Override
        public void call(Object... args) {
            LogUtil.e(TAG, "--onConnectTimeOut-->" + args);
        }
    };

    private Emitter.Listener onConn = new Emitter.Listener() {
        @Override
        public void call(Object... args) {
            if (mSocketHandler != null) {
                try {
                    String s = ((JSONArray) args[0]).getString(0);
                    LogUtil.e(TAG, "--onConn-->" + s);
                    Message msg = Message.obtain();
                    msg.what = Constants.SOCKET_WHAT_CONN;
                    msg.obj = s.equals("ok");
                    mSocketHandler.sendMessage(msg);
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
        }
    };

    private Emitter.Listener onBroadcast = new Emitter.Listener() {
        @Override
        public void call(Object... args) {
            if (mSocketHandler != null) {
                try {
                    JSONArray array = (JSONArray) args[0];
                    for (int i = 0; i < array.length(); i++) {
                        Message msg = Message.obtain();
                        msg.what = Constants.SOCKET_WHAT_BROADCAST;
                        msg.obj = array.getString(i);
                        if (mSocketHandler != null) {
                            mSocketHandler.sendMessage(msg);
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

        }
    };


    public void send(SocketSendBean bean) {
        if (mSocket != null) {
            mSocket.emit(Constants.SOCKET_SEND, bean.create());
        }
    }

    public boolean isConnected() {
        try {
            return mSocket != null && mSocket.connected();
        } catch (Exception e) {
            return false;
        }
    }

    private static class SocketHandler extends Handler {

        private SocketMessageListener mListener;
        private String mLiveUid;
        private boolean isKai = false;

        public SocketHandler(SocketMessageListener listener) {
            mListener = new WeakReference<>(listener).get();
        }

        public void setLiveUid(String liveUid) {
            mLiveUid = liveUid;
        }

        @Override
        public void handleMessage(Message msg) {
            if (mListener == null) {
                return;
            }
            try {
                switch (msg.what) {
                    case Constants.SOCKET_WHAT_CONN:
                        mListener.onConnect((Boolean) msg.obj);
                        break;
                    case Constants.SOCKET_WHAT_BROADCAST:
                        processBroadcast((String) msg.obj);
                        break;
                    case Constants.SOCKET_WHAT_DISCONN:
                        mListener.onDisConnect();
                        break;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

        }

        private String getLanguageCt(JSONObject map) {
            String ct = null;
            String lang = LanguageUtil.getInstance().getLanguage();
            if (Constants.LANG_EN.equals(lang)) {
                ct = map.getString(Constants.SOCKET_CT_EN);
            } else {
                ct = map.getString(Constants.SOCKET_CT_ZH);
            }
            if (TextUtils.isEmpty(ct)) {
                ct = map.getString("ct");
            }
            return ct;
        }

        /**
         * 押8门下注礼物（giftId: 120~127）在直播间送礼飘条/动画里显示成“士兵”（新版规则）
         * - 名称：步兵/侦察兵/机枪兵/狙击兵/装甲兵/骑兵/特战兵/重装兵
         * - 倍数：5 5 5 5 10 15 25 38（倍数展示由 UI 自行处理，这里只保证名称/图标是士兵）
         */
        private void overrideBamenGiftDisplayIfNeeded(LiveReceiveGiftBean bean) {
            if (bean == null) {
                return;
            }
            int gid;
            try {
                gid = Integer.parseInt(bean.getGiftId());
            } catch (Exception e) {
                return;
            }
            int nameRes = 0;
            int iconRes = 0;
            switch (gid) {
                case 127:
                    nameRes = R.string.bamen_unit_name_infantry;
                    iconRes = R.drawable.bamen_infantry;
                    break;
                case 120:
                    nameRes = R.string.bamen_unit_name_scout;
                    iconRes = R.drawable.bamen_scout;
                    break;
                case 121:
                    nameRes = R.string.bamen_unit_name_machinegun;
                    iconRes = R.drawable.bamen_machinegun;
                    break;
                case 122:
                    nameRes = R.string.bamen_unit_name_sniper;
                    iconRes = R.drawable.bamen_sniper;
                    break;
                case 123:
                    nameRes = R.string.bamen_unit_name_armor;
                    iconRes = R.drawable.bamen_armor;
                    break;
                case 124:
                    nameRes = R.string.bamen_unit_name_cavalry;
                    iconRes = R.drawable.bamen_cavalry;
                    break;
                case 126:
                    nameRes = R.string.bamen_unit_name_special;
                    iconRes = R.drawable.bamen_special;
                    break;
                case 125:
                    nameRes = R.string.bamen_unit_name_heavy;
                    iconRes = R.drawable.bamen_heavy;
                    break;
            }
            if (nameRes == 0 || iconRes == 0) {
                return;
            }
            bean.setGiftName(WordUtil.getString(nameRes));
            try {
                String pkg = CommonAppContext.getInstance().getPackageName();
                Uri uri = Uri.parse("android.resource://" + pkg + "/" + iconRes);
                bean.setGiftIcon(uri.toString());
            } catch (Exception ignored) {
            }
        }

        private void processBroadcast(String socketMsg) {
            LogUtil.e("收到socket--->" + socketMsg);
            if (Constants.SOCKET_STOP_PLAY.equals(socketMsg)) {
                mListener.onSuperCloseLive();//超管关闭房间
                return;
            }
            SocketReceiveBean received = JSON.parseObject(socketMsg, SocketReceiveBean.class);
            JSONObject map = received.getMsg().getJSONObject(0);
            switch (map.getString("_method_")) {
                case Constants.SOCKET_IS_ONLINE://系统消息
                    mListener.setIsAnchorOnline(true);
                    break;

                case Constants.SOCKET_NOT_ONLINE:
                    LogUtil.e("LiveLeave", "setIsAnchorOnline");
                    mListener.setIsAnchorOnline(false);
                    break;
                case Constants.SOCKET_SYSTEM://系统消息
                    systemChatMessage(getLanguageCt(map));
                    break;
                case Constants.SOCKET_KICK://踢人
                    systemChatMessage(getLanguageCt(map));
                    mListener.onKick(map.getString("touid"));
                    break;
                case Constants.SOCKET_SHUT_UP://禁言
                    String ct = getLanguageCt(map);
                    systemChatMessage(ct);
                    mListener.onShutUp(map.getString("touid"), ct);
                    break;
                case Constants.SOCKET_SEND_MSG://文字消息，点亮，用户进房间，这种混乱的设计是因为服务器端逻辑就是这样设计的,客户端无法自行修改
                    String msgtype = map.getString("msgtype");
                    if ("2".equals(msgtype)) {//发言，点亮
                        if ("409002".equals(received.getRetcode())) {
                            ToastUtil.show(R.string.live_you_are_shut);
                            return;
                        }
                        LiveChatBean chatBean = new LiveChatBean();
                        chatBean.setId(map.getString("uid"));
                        chatBean.setUserNiceName(map.getString("uname"));
                        chatBean.setLevel(map.getIntValue("level"));
                        chatBean.setAnchor(map.getIntValue("isAnchor") == 1);
                        chatBean.setManager(map.getIntValue("usertype") == Constants.SOCKET_USER_TYPE_ADMIN);
                        int heart = map.getIntValue("heart");
                        chatBean.setHeart(heart);
                        if (heart > 0) {
                            chatBean.setType(LiveChatBean.LIGHT);
                        }
                        chatBean.setContent(getLanguageCt(map));
                        chatBean.setLiangName(map.getString("liangname"));
                        chatBean.setVipType(map.getIntValue("vip_type"));
                        chatBean.setGuardType(map.getIntValue("guard_type"));
                        mListener.onChat(chatBean);
                    } else if ("0".equals(msgtype)) {//用户进入房间
                        JSONObject obj = JSON.parseObject(map.getString("ct"));
                        LiveUserGiftBean u = JSON.toJavaObject(obj, LiveUserGiftBean.class);
                        if (CommonAppConfig.getInstance().isLogin() && CommonAppConfig.getInstance().getUid().equals(u.getId())) {
                            UserBean userBean = CommonAppConfig.getInstance().getUserBean();
                            userBean.setLevel(u.getLevel());
                        }
                        UserBean.Vip vip = new UserBean.Vip();
                        int vipType = obj.getIntValue("vip_type");
                        vip.setType(vipType);
                        u.setVip(vip);
                        UserBean.Car car = new UserBean.Car();
                        car.setId(obj.getIntValue("car_id"));
                        car.setSwf(obj.getString("car_swf"));
                        car.setSwftime(obj.getFloatValue("car_swftime"));
                        String carWords = obj.getString("car_words");
                        if (LanguageUtil.isEn()) {
                            carWords = " " + obj.getString("words_en");
                        }
                        car.setWords(carWords);
                        u.setCar(car);
                        UserBean.Liang liang = new UserBean.Liang();
                        String liangName = obj.getString("liangname");
                        liang.setName(liangName);
                        u.setLiang(liang);
                        LiveChatBean chatBean = new LiveChatBean();
                        chatBean.setType(LiveChatBean.ENTER_ROOM);
                        chatBean.setId(u.getId());
                        chatBean.setUserNiceName(u.getUserNiceName());
                        chatBean.setLevel(u.getLevel());
                        chatBean.setVipType(vipType);
                        chatBean.setLiangName(liangName);
                        chatBean.setManager(obj.getIntValue("usertype") == Constants.SOCKET_USER_TYPE_ADMIN);
                        chatBean.setContent(WordUtil.getString(R.string.live_enter_room));
                        chatBean.setGuardType(obj.getIntValue("guard_type"));
                        mListener.onEnterRoom(new LiveEnterRoomBean(u, chatBean));
                    }
                    break;
                case Constants.SOCKET_LIGHT://飘心
                    mListener.onLight();
                    break;

                case Constants.MEISHI_ZHONGJIANG:
                    //if (SpUtil.getInstance().getBooleanValue(SpUtil.GAMES_SHOW) && !CommonAppConfig.getInstance().isTeenagerType()) {
                    //if (!CommonAppConfig.getInstance().isTeenagerType()) {
                        LiveChatBean chatBean1 = new LiveChatBean();
                        chatBean1.setUserNiceName(map.getString("nickname"));
                        chatBean1.setId(map.getString("uid"));
                        chatBean1.setLevel(Integer.parseInt(map.getString("level")));
                        chatBean1.setContent(map.getString("ct"));
                        chatBean1.setType(LiveChatBean.MEISHI_ZHONGJIANG);
                        mListener.onChat(chatBean1);
                    //}
                    break;

                case Constants.MEISHI_WAITING:
                    mListener.onMeiShiStatus(0, 1, map.getIntValue("lasttime"));
                    isKai = false;
                    break;

                case Constants.MEISHI_ROLLING:
                    mListener.onMeiShiStatus(1, 1, -1);
                    isKai = false;
                    break;

                case Constants.MEISHI_OPEN:
                    mListener.onMeiShiStatus(2, map.getIntValue("giftid"), -1);
                    // 开奖期号 lun 只在 meishijingsai_kai 下发，用于客户端去重/持久化
                    try {
                        String lun = map.getString("lun");
                        int gid = map.getIntValue("giftid");
                        String gname = map.getString("giftname");
                        EventBus.getDefault().post(new MeishiKaiEvent(lun, gid, gname));
                    } catch (Exception ignored) {
                    }
                    if (!isKai) {
                        isKai = true;
                        EventBus.getDefault().post(new FreshFoodHistoryEvent());
                        EventBus.getDefault().post(new FreshFoodGiftEvent());
                    }
                    break;
                case Constants.MEISHI_OPEN_ALL:
                    LiveAnimalWinBean bean = new LiveAnimalWinBean();
                    bean.setGiftId(map.getString("giftid"));
                    bean.setGiftName(map.getString("giftname"));
                    bean.setGiftLun(map.getString("lun"));
                    mListener.onGlobalAnimalGift(bean);
                    break;
                case Constants.MEISHI_OPEN_YU:
                    LiveAnimalWinBean winBean = new LiveAnimalWinBean();
                    winBean.setGiftId(map.getString("giftid"));
                    winBean.setGiftName(map.getString("giftname"));
                    // 某些版本会下发期号，用于避免重复领取
                    if (map.containsKey("lun")) {
                        winBean.setGiftLun(map.getString("lun"));
                    }
                    mListener.onAnimalGameYuWin(winBean);
                    break;

                case Constants.SOCKET_SEND_GIFT://送礼物
                    LiveReceiveGiftBean receiveGiftBean = JSON.parseObject(map.getString("ct"), LiveReceiveGiftBean.class);
                    receiveGiftBean.setAvatar(map.getString("uhead"));
                    receiveGiftBean.setUserNiceName(map.getString("uname"));
                    // 押8门下注礼物：强制展示为“士兵”（避免服务端配置/历史数据导致显示成包子/馒头等）
                    overrideBamenGiftDisplayIfNeeded(receiveGiftBean);

                    if (receiveGiftBean.getType() == 3) {//手绘礼物
                        List<PointF> list = JSON.parseArray(map.getString("paintedPath"), PointF.class);
                        receiveGiftBean.setPointList(list);
                        receiveGiftBean.setDrawWidth(map.getFloatValue("paintedWidth"));
                        receiveGiftBean.setDrawHeight(map.getFloatValue("paintedHeight"));
                    }

                    LiveChatBean chatBean = new LiveChatBean();
                    chatBean.setUserNiceName(receiveGiftBean.getUserNiceName());
                    chatBean.setLevel(receiveGiftBean.getLevel());
                    chatBean.setId(map.getString("uid"));
                    chatBean.setLiangName(map.getString("liangname"));
                    chatBean.setVipType(map.getIntValue("vip_type"));
                    chatBean.setType(LiveChatBean.GIFT);

                    if (map.getIntValue("ifpk") == 1) {
                        if (!TextUtils.isEmpty(mLiveUid)) {
                            if (mLiveUid.equals(map.getString("roomnum"))) {
                                mListener.onSendGift(receiveGiftBean, chatBean);
                                mListener.onSendGiftPk(map.getLongValue("pktotal1"), map.getLongValue("pktotal2"));
                            } else {
                                mListener.onSendGiftPk(map.getLongValue("pktotal2"), map.getLongValue("pktotal1"));
                            }
                        }
                    } else {
                        mListener.onSendGift(receiveGiftBean, chatBean);
                    }

                    break;
                case Constants.SOCKET_SEND_BARRAGE://发弹幕
                    LiveDanMuBean liveDanMuBean = JSON.parseObject(map.getString("ct"), LiveDanMuBean.class);
                    liveDanMuBean.setAvatar(map.getString("uhead"));
                    liveDanMuBean.setUserNiceName(map.getString("uname"));
                    mListener.onSendDanMu(liveDanMuBean);
                    break;
                case Constants.SOCKET_LEAVE_ROOM://离开房间
                    UserBean u = JSON.parseObject(map.getString("ct"), UserBean.class);
                    mListener.onLeaveRoom(u);
                    break;
                case Constants.SOCKET_LIVE_END://主播关闭直播
                    int action = map.getIntValue("action");
                    if (action == 18) {
                        mListener.onLiveEnd();
                    } else if (action == 19) {
                        mListener.onAnchorInvalid();
                    }
                    break;
                case Constants.SOCKET_CHANGE_LIVE://主播切换计时收费类型
                    mListener.onChangeTimeCharge(map.getIntValue("type_val"));
                    break;
                case Constants.SOCKET_UPDATE_VOTES:
                    mListener.onUpdateVotes(map.getString("uid"), map.getString("votes"), map.getIntValue("isfirst"));
                    break;
                case Constants.SOCKET_FAKE_FANS:
                    if (map.containsKey("ct")) {
                        JSONObject obj = map.getJSONObject("ct");
                        if (obj != null) {
                            try {
                                String s = obj.getJSONObject("data").getJSONArray("info").getJSONObject(0).getString("list");
                                LogUtil.e("僵尸粉--->" + s);
                                List<LiveUserGiftBean> list = JSON.parseArray(s, LiveUserGiftBean.class);
                                mListener.addFakeFans(list);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }
                    break;
                case Constants.SOCKET_SET_ADMIN://设置或取消管理员
                    systemChatMessage(getLanguageCt(map));
                    mListener.onSetAdmin(map.getString("touid"), map.getIntValue("action"));
                    break;
                case Constants.SOCKET_BUY_GUARD://购买守护
                    LiveBuyGuardMsgBean buyGuardMsgBean = new LiveBuyGuardMsgBean();
                    buyGuardMsgBean.setUid(map.getString("uid"));
                    buyGuardMsgBean.setUserName(map.getString("uname"));
                    buyGuardMsgBean.setVotes(map.getString("votestotal"));
                    buyGuardMsgBean.setGuardNum(map.getIntValue("guard_nums"));
                    buyGuardMsgBean.setGuardType(map.getIntValue("guard_type"));
                    mListener.onBuyGuard(buyGuardMsgBean);
                    break;
                case Constants.SOCKET_VOICE_ROOM://语音聊天室
                    processVoiceRoom(map);
                    break;
                case Constants.SOCKET_VOICE_ROOM2://语音聊天室
                    processVoiceRoom(map);
                    break;
                case Constants.START_LIVE:
                    String uids = map.getString("uid");
                    mListener.goNewLiveAudienceSameAnthor(uids);
                    break;
                case Constants.SOCKET_LINK_MIC://连麦
                    processLinkMic(map);
                    break;
                case Constants.SOCKET_LINK_MIC_ANCHOR://主播连麦
                    processLinkMicAnchor(map);
                    break;
                case Constants.SOCKET_LINK_MIC_PK://主播PK
                    processAnchorLinkMicPk(map);
                    break;
                case Constants.SOCKET_RED_PACK://红包消息
                    String uid = map.getString("uid");
                    if (TextUtils.isEmpty(uid)) {
                        return;
                    }
                    LiveChatBean liveChatBean = new LiveChatBean();
                    liveChatBean.setType(LiveChatBean.RED_PACK);
                    liveChatBean.setId(uid);
                    String name = uid.equals(mLiveUid) ? WordUtil.getString(R.string.live_anchor) : map.getString("uname");
                    if (LanguageUtil.isZh()) {
                        liveChatBean.setContent(StringUtil.contact(name, getLanguageCt(map)));
                    } else {
                        liveChatBean.setContent(StringUtil.contact(name, " ", getLanguageCt(map)));
                    }
                    mListener.onRedPack(liveChatBean);
                    break;

                case Constants.SOCKET_LUCK_WIN://幸运礼物中大奖
                    //原版 mListener.onPrizePoolWin(map.toJavaObject(LiveLuckGiftWinBean.class));
                    LiveLuckGiftWinBean liveLuckGiftWinBean = map.toJavaObject(LiveLuckGiftWinBean.class);
                    liveLuckGiftWinBean.setSocketMethod(Constants.SOCKET_LUCK_WIN);
                    mListener.onPrizePoolWin(liveLuckGiftWinBean);
                    break;

                case Constants.SOCKET_LUCK_WINS://幸运礼物WIN通告
                    //原版  mListener.onLuckGiftWin(map.toJavaObject(LiveLuckGiftWinBean.class));
                    GlobalGiftBean globalGiftBean = map.toJavaObject(GlobalGiftBean.class);
                    globalGiftBean.setType(2);
                    mListener.onGlobalGift(globalGiftBean);
                    //if (SpUtil.getInstance().getBooleanValue(SpUtil.GAMES_SHOW) && !CommonAppConfig.getInstance().isTeenagerType()) {
                    //if (!CommonAppConfig.getInstance().isTeenagerType()) {
                        chatBean1 = new LiveChatBean();
                        chatBean1.setUserNiceName(map.getString("uname"));
                        chatBean1.setId(map.getString("uid"));
                        chatBean1.setUserType(Integer.parseInt(map.getString("usertype")));
                        chatBean1.setLevel(Integer.parseInt(map.getString("level")));
                        chatBean1.setContent("在幸运活动中喜获系统赠送" + map.getString("luckcoin") + "钻石！");
                        chatBean1.setType(LiveChatBean.XINGYUN_ZHONGJIANG);
                        mListener.onChat(chatBean1);
                    //}
                    break;

                case Constants.SOCKET_ShenLongWin://shenlong礼物
                    globalGiftBean = map.toJavaObject(GlobalGiftBean.class);
                    globalGiftBean.setType(1);
                    mListener.onGlobalGift(globalGiftBean);
                    break;

                case Constants.SOCKET_PRIZE_POOL_WIN://中小奖
                    //原版  mListener.onPrizePoolWin(map.toJavaObject(LiveGiftPrizePoolWinBean.class));
                    mListener.onLuckGiftWin(map.toJavaObject(LiveGiftPrizePoolWinBean.class));
                    break;

                case Constants.SOCKET_PRIZE_POOL_UP://奖池升级
                    mListener.onPrizePoolUp(map.getString("uplevel"));
                    break;

                case Constants.SOCKET_GIFT_GLOBAL://全站礼物
                    mListener.onGlobalGift(map.toJavaObject(GlobalGiftBean.class));
                    break;
                case Constants.SOCKET_LIVE_GOODS_SHOW:
                    if (map.getIntValue("action") == 1) {
                        GoodsBean goodsbean = new GoodsBean();
                        goodsbean.setId(map.getString("goodsid"));
                        goodsbean.setThumb(map.getString("goods_thumb"));
                        goodsbean.setName(map.getString("goods_name"));
                        goodsbean.setPriceNow(map.getString("goods_price"));
                        goodsbean.setType(map.getIntValue("goods_type"));
                        mListener.onLiveGoodsShow(goodsbean);
                    } else {
                        mListener.onLiveGoodsShow(null);
                    }
                    break;
                case Constants.SOCKET_LIVE_GOODS_FLOAT:
                    mListener.onLiveGoodsFloat(map.getString("uname"));
                    break;
                case Constants.SOCKET_LIVE_WARNING:
                    mListener.onLiveRoomWarning(getLanguageCt(map));
                    break;
                case Constants.SOCKET_XQTB_WIN://星球探宝中奖
                    mListener.onGameXqtbWin(map.getString("list"));
                    break;

                case Constants.SOCKET_LUCKPAN_WIN://幸运大转盘中奖
                    mListener.onGameLuckpanWin(map.getString("list"));
                    break;

                case Constants.SOCKET_GAME_ZJH:
                    //游戏 智勇三张
                    /*if (CommonAppConfig.GAME_ENABLE) {
                        mListener.onGameZjh(map);
                    }*/
                    break;

                case Constants.SOCKET_ZHA_JIN_HUA_JIANG_LING:
                    // 游戏 炸金花 降临(等待)
                    if (CommonAppConfig.GAME_ENABLE) {
                        mListener.onGameZjhJiangLing(map);
                    }
                    break;

                case Constants.SOCKET_ZHA_JIN_HUA_TOU_ZHU:
                    // 游戏 炸金花 投注
                    if (CommonAppConfig.GAME_ENABLE) {
                        mListener.onGameZjhTouZhu(map);
                    }
                    break;

                case Constants.SOCKET_ZHA_JIN_HUA_KAI:
                    // 游戏 炸金花 开奖
                    if (CommonAppConfig.GAME_ENABLE) {
                        mListener.onGameZjhKai(map);
                    }
                    break;

                case Constants.SOCKET_GAME_ZP:
                    //游戏 幸运转盘
                    /*if (CommonAppConfig.GAME_ENABLE) {
                        mListener.onGameZp(map);
                    }*/
                    break;
            }
        }

        /**
         * 接收到系统消息，显示在聊天栏中
         */
        private void systemChatMessage(String content) {
            LiveChatBean bean = new LiveChatBean();
            bean.setContent(content);
            bean.setType(LiveChatBean.SYSTEM);
            mListener.onChat(bean);
        }

        /**
         * 处理观众与主播连麦逻辑
         */
        private void processLinkMic(JSONObject map) {
            int action = map.getIntValue("action");
            switch (action) {
                case 1://主播收到观众连麦的申请
                    UserBean u = new UserBean();
                    u.setId(map.getString("uid"));
                    u.setUserNiceName(map.getString("uname"));
                    u.setAvatar(map.getString("uhead"));
                    u.setSex(map.getIntValue("sex"));
                    u.setLevel(map.getIntValue("level"));
                    mListener.onAudienceApplyLinkMic(u);
                    break;
                case 2://观众收到主播同意连麦的消息
                    mListener.onAnchorAcceptLinkMic(map.getString("touid"));
                    break;
                case 3://观众收到主播拒绝连麦的消息
                    if (map.getString("touid").equals(CommonAppConfig.getInstance().getUid())) {
                        mListener.onAnchorRefuseLinkMic();
                    }
                    break;
                case 4://所有人收到连麦观众发过来的流地址
                    String uid = map.getString("uid");
                    if (!TextUtils.isEmpty(uid) && !uid.equals(CommonAppConfig.getInstance().getUid())) {
                        mListener.onAudienceSendLinkMicUrl(uid, map.getString("uname"), map.getString("playurl"));
                        // 同步更新直播间“连麦头像席位”（uhead 由客户端发送，确保房间里所有人都能渲染头像）
                        EventBus.getDefault().post(new LiveMicSeatEvent(uid, map.getString("uhead"), LiveMicSeatEvent.ACTION_JOIN));
                    }
                    break;
                case 5://连麦观众自己断开连麦
                    mListener.onAudienceCloseLinkMic(map.getString("uid"), map.getString("uname"));
                    EventBus.getDefault().post(new LiveMicSeatEvent(map.getString("uid"), null, LiveMicSeatEvent.ACTION_LEAVE));
                    break;
                case 6://主播断开已连麦观众的连麦
                    mListener.onAnchorCloseLinkMic(map.getString("touid"), map.getString("uname"));
                    EventBus.getDefault().post(new LiveMicSeatEvent(map.getString("touid"), null, LiveMicSeatEvent.ACTION_LEAVE));
                    break;
                case 7://已申请连麦的观众收到主播繁忙的消息
                    if (map.getString("touid").equals(CommonAppConfig.getInstance().getUid())) {
                        mListener.onAnchorBusy();
                    }
                    break;
                case 8://已申请连麦的观众收到主播无响应的消息
                    if (map.getString("touid").equals(CommonAppConfig.getInstance().getUid())) {
                        mListener.onAnchorNotResponse();
                    }
                    break;
                case 9://所有人收到已连麦的观众退出直播间消息
                    mListener.onAudienceLinkMicExitRoom(map.getString("touid"));
                    EventBus.getDefault().post(new LiveMicSeatEvent(map.getString("touid"), null, LiveMicSeatEvent.ACTION_LEAVE));
                    break;
            }
        }

        /**
         * 处理主播与主播连麦逻辑
         *
         * @param map
         */
        private void processLinkMicAnchor(JSONObject map) {
            int action = map.getIntValue("action");
            switch (action) {
                case 1://收到其他主播连麦的邀请的回调
                    UserBean u = new UserBean();
                    u.setId(map.getString("uid"));
                    u.setUserNiceName(map.getString("uname"));
                    u.setAvatar(map.getString("uhead"));
                    u.setSex(map.getIntValue("sex"));
                    u.setLevel(map.getIntValue("level"));
                    u.setLevelAnchor(map.getIntValue("level_anchor"));
                    mListener.onLinkMicAnchorApply(u, map.getString("stream"));
                    break;
                case 3://对方主播拒绝连麦的回调
                    mListener.onLinkMicAnchorRefuse();
                    break;
                case 4://所有人收到对方主播的播流地址的回调
                    mListener.onLinkMicAnchorPlayUrl(map.getString("pkuid"), map.getString("tostream"), map.getString("pkpull"));
                    mListener.hideMicRandomWait();
                    break;
                case 5://断开连麦的回调
                    mListener.onLinkMicAnchorClose();
                    break;
                case 7://对方主播正在忙的回调
                    mListener.onLinkMicAnchorBusy();
                    break;
                case 8://对方主播无响应的回调
                    mListener.onLinkMicAnchorNotResponse();
                    break;
                case 9://对方主播正在游戏
                    mListener.onlinkMicPlayGaming();
                    break;
                case 21://申请随机连麦结果
                    int code = map.getIntValue("code");
                    if (code==200) {
                        mListener.onlinkMicRandomWaitSuccess();
                    }
                    break;
                case 22://申请随机连麦失败
                    mListener.hideMicRandomWait();
                    ToastUtils.show(map.getString("reason"));
                    break;

                case 24://取消随机连麦失败
                    mListener.hideMicRandomWait();
                    ToastUtils.show("取消连麦");
                    break;
            }
        }

        /**
         * 处理主播与主播PK逻辑
         *
         * @param map
         */
        private void processAnchorLinkMicPk(JSONObject map) {
            int action = map.getIntValue("action");
            switch (action) {
                case 1://收到对方主播PK回调
                    UserBean u = new UserBean();
                    u.setId(map.getString("uid"));
                    u.setUserNiceName(map.getString("uname"));
                    u.setAvatar(map.getString("uhead"));
                    u.setSex(map.getIntValue("sex"));
                    u.setLevel(map.getIntValue("level"));
                    u.setLevelAnchor(map.getIntValue("level_anchor"));
                    mListener.onLinkMicPkApply(u, map.getString("stream"));
                    break;
                case 3://对方主播拒绝PK的回调
                    mListener.onLinkMicPkRefuse();
                    break;
                case 4://所有人收到PK开始址的回调
                    mListener.onLinkMicPkStart(map.getString("pkuid"));
                    break;
                case 5://PK时候断开连麦的回调
                    mListener.onLinkMicPkClose();
                    break;
                case 7://对方主播正在忙的回调
                    mListener.onLinkMicPkBusy();
                    break;
                case 8://对方主播无响应的回调
                    mListener.onLinkMicPkNotResponse();
                    break;
                case 9://pk结束的回调
                    mListener.onLinkMicPkEnd(map.getString("win_uid"));
                    break;
            }
        }

        /**
         * 处理语音聊天室逻辑
         */
        private void processVoiceRoom(JSONObject map) {
            int action = map.getIntValue("action");
            // voiceRoom2 的错误提示：服务端只会下发 ct，不包含 touid/position
            // 这里直接透传给 UI 做 Toast，避免用户“点了没反应”
            try {
                if (Constants.SOCKET_VOICE_ROOM2.equals(map.getString("_method_"))
                        && action == 2
                        && TextUtils.isEmpty(map.getString("touid"))
                        && !TextUtils.isEmpty(map.getString("ct"))) {
                    mListener.onVoiceRoomTip(map.getString("ct"));
                    return;
                }
            } catch (Exception ignore) {
            }
            if (map.getIntValue("is_new_type") == 0) {
                switch (action) {
                    case 1://主播收到观众的上麦申请
                        mListener.onVoiceRoomApplyUpMic();
                        break;
                    case 2://观众收到主播同意或拒绝上麦的消息
                        //Log.e(TAG, "processVoiceRoom: ");
                        mListener.onVoiceRoomHandleApply(map.getString("touid"), map.getString("toname"), map.getString("avatar"), map.getIntValue("position"), map.getIntValue("usertype"));
                        break;
                    case 3://所有人收到某人下麦的消息
                        mListener.onVoiceRoomDownMic(map.getString("uid"), map.getIntValue("type"));
                        break;
                    case 4://主播控制麦位 闭麦开麦禁麦等
                        mListener.onControlMicPosition(map.getString("uid"), map.getIntValue("position"), map.getIntValue("status"));
                        break;
                    case 5://观众上麦后推流成功，把自己的播放地址广播给所有人
                        mListener.onVoiceRoomPushSuccess(map.getString("uid"), map.getString("pull"), map.getString("user_stream"));
                        break;
                    case 6://收到上麦观众发送表情的消息
                        mListener.onVoiceRoomFace(map.getString("uid"), map.getIntValue("face"));
                        break;
                }
            } else if (map.getIntValue("is_new_type") == 1) {
                switch (action) {
                    case 2://观众收到主播同意或拒绝上麦的消息
                        //Log.e(TAG, "processVoiceRoom: ");
                        mListener.onVoiceRoomHandleApply2(map.getString("touid"), map.getString("toname"), map.getString("avatar"), map.getIntValue("position"), map.getIntValue("usertype"));
                        break;
                }
            }
        }


        public void release() {
            mListener = null;
        }
    }
}
