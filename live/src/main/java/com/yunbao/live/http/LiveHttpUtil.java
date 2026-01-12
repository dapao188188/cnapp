package com.yunbao.live.http;

import android.text.TextUtils;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.http.HttpClient;
import com.yunbao.common.http.IHttpRequest;
import com.yunbao.common.http.StringHttpCallback;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.MD5Util;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.live.LiveConfig;

/**
 * Created by cxf on 2019/3/21.
 */

public class LiveHttpUtil {

    /**
     * 取消网络请求
     */
    public static void cancel(String tag) {
        HttpClient.getInstance().cancel(tag);
    }

    /**
     * 获取当前直播间的用户列表
     */
    public static void getUserList(String liveuid, String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.getUserLists", LiveHttpConsts.GET_USER_LIST)
                .params("liveuid", liveuid)
                .params("stream", stream)
                .execute(callback);
    }

    /**
     * 获取直播间用户送礼物排行榜
     */
    public static void getLiveUserRank(String liveuid, String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.getUserRank", LiveHttpConsts.GET_LIVE_USER_RANK)
                .params("liveuid", liveuid)
                .params("stream", stream)
                .execute(callback);
    }

    /**
     * 获取直播间用户送礼物排行榜（按榜单类型）
     * 说明：后端若未实现 type 参数，会自动忽略并返回默认榜单。
     *
     * @param type 0日榜 1周榜 2月榜 3总榜（约定值；若后端不同可再调整）
     */
    public static void getLiveUserRank(String liveuid, String stream, int type, HttpCallback callback) {
        HttpClient.getInstance().get("Live.getUserRank", LiveHttpConsts.GET_LIVE_USER_RANK)
                .params("liveuid", liveuid)
                .params("stream", stream)
                .params("type", type)
                .execute(callback);
    }

    /**
     * 云票兑钻石代兑（主播用云票给他人兑换钻石，含手续费/奖励由后端计算）
     *
     * @param stream   直播stream（可选追溯）
     * @param liveType 直播类型（0视频/1语音聊天室，按你们现有约定）
     * @param toUid    接收钻石用户uid（可为空表示给自己，后端可允许/禁止）
     * @param diamond  请求兑换钻石数（整数）
     */
    public static void votesToDiamondExchange(String stream, int liveType, String toUid, String diamond, HttpCallback callback) {
        HttpClient.getInstance().get("Backpack.votesToDiamondExchange", LiveHttpConsts.VOTES_TO_DIAMOND_EXCHANGE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("live_type", liveType)
                .params("to_uid", toUid)
                .params("diamond", diamond)
                .execute(callback);
    }

    /**
     * 兑换成功后刷新用户基础信息，确保云票余额(votes)立刻更新
     */
    public static void refreshBaseInfo(final CommonCallback<UserBean> commonCallback) {
        HttpClient.getInstance().get("User.getBaseInfo", LiveHttpConsts.REFRESH_BASE_INFO)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0 && info != null && info.length > 0) {
                            JSONObject obj = JSON.parseObject(info[0]);
                            UserBean bean = JSON.toJavaObject(obj, UserBean.class);
                            CommonAppConfig.getInstance().setUserBean(bean);
                            CommonAppConfig.getInstance().setShowLiveFloatWindow(obj.getIntValue("live_window") == 1);
                            SpUtil.getInstance().setStringValue(SpUtil.USER_INFO, info[0]);
                            if (commonCallback != null) {
                                commonCallback.callback(bean);
                            }
                        } else {
                            if (commonCallback != null) {
                                commonCallback.callback(null);
                            }
                        }
                    }

                    @Override
                    public void onError() {
                        if (commonCallback != null) {
                            commonCallback.callback(null);
                        }
                    }
                });
    }

    /**
     * 普通用户：获取“收到的云票 -> 钻石”兑换记录
     *
     * @param date      YYYY-MM-DD，不传默认今天
     * @param anchorUid 主播uid（可选；0/空表示全部）
     */
    public static void getVotesDiamondExchangeReceiveLog(String date, String anchorUid, int p, int per, HttpCallback callback) {
        HttpClient.getInstance().get("Backpack.getVotesDiamondExchangeReceiveLog", LiveHttpConsts.GET_VOTES_DIAMOND_EXCHANGE_RECEIVE_LOG)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("date", date)
                .params("anchor_uid", anchorUid)
                .params("p", p)
                .params("per", per)
                .execute(callback);
    }

    /**
     * 获取 我的收益 可提现金额数
     */
    public static void getProfit(HttpCallback callback) {
        HttpClient.getInstance().get("User.getProfit", "User.getProfit")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 用户个人主页信息
     */
    public static void getUserHomeNew(String touid, HttpCallback callback) {
        HttpClient.getInstance().get("User.chargeTo", "User.chargeTo")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("touid", touid)
                .execute(callback);
    }

    /**
     * 获取 兑换规则
     */
    public static void getChargeRules(HttpCallback callback) {
        HttpClient.getInstance().get("App.Charge.GetChargeRules", "User.getProfit")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    public static void getVips(HttpCallback callback) {
        HttpClient.getInstance().get("App.Scroll.GetVips", "App.Scroll.GetVips")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    public static void SignOutWatchLive(String stream,HttpCallback callback) {
        HttpClient.getInstance().get("App.Live.SignOutWatchLive", "App.Live.SignOutWatchLive")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .execute(callback);
    }

    //消费礼券
    public static void sendScroll(String sid,String sendid,HttpCallback callback) {
        HttpClient.getInstance().get("App.Scroll.Send_Scroll", "App.Scroll.Send_Scroll")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("sendid",sendid)
                .params("sid",sid)
                .execute(callback);
    }

    /**
     * 直播间内拉黑
     */
    public static void setLiveBlack(String liveid,String touid,HttpCallback callback) {
        HttpClient.getInstance().get("App.Live.Lahei", "App.Live.Lahei")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("touid",touid)
                .params("liveuid",liveid)
                .execute(callback);
    }

    /**
     * 设置消费提醒金额
     */
    public static void setConsume(String money,HttpCallback callback) {
        HttpClient.getInstance().get("App.User.SetConsume", "App.User.SetConsume")
                .params("consume",money)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 获取身份证信息
     */
    public static void getSfz( HttpCallback callback) {
        CommonAppConfig appConfig = CommonAppConfig.getInstance();
        String uid = appConfig.getUid();
        String token = appConfig.getToken();

        HttpClient.getInstance().get("user.user_identity", "user.user_identity")
                .params("uid", uid)
                .params("token", token)
                .execute(callback);

    }

    /**
     * 获取 兑换规则
     */
    public static void getCharge(String touid,int money,HttpCallback callback) {
        HttpClient.getInstance().get("App.User.Live_user_recharge", "App.User.Live_user_recharge")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("touid",touid)
                .params("money",money)
                .execute(callback);
    }

    /**
     * 获取Feifan支付
     */
    public static void getFeifanPay(String money, String coin, String changeid, HttpCallback callback) {
        CommonAppConfig appConfig = CommonAppConfig.getInstance();
        String uid = appConfig.getUid();
        String token = appConfig.getToken();
        HttpClient.getInstance().get("charge.getFeifanPay", "charge.getFeifanPay")
                .params("money", money)
                .params("coin", coin)
                .params("changeid", changeid)
                .params("uid", uid)
                .params("token", token)
                .execute(callback);
    }

    /**
     * 当直播间是门票收费，计时收费或切换成计时收费的时候，观众请求这个接口
     *
     * @param liveUid 主播的uid
     * @param stream  主播的stream
     */
    public static void roomCharge(String liveUid, String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.roomCharge", LiveHttpConsts.ROOM_CHARGE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("liveuid", liveUid)
                .execute(callback);

    }

    /**
     * 当直播间是计时收费的时候，观众每隔一分钟请求这个接口进行扣费
     *
     * @param liveUid 主播的uid
     * @param stream  主播的stream
     */
    public static void timeCharge(String liveUid, String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.timeCharge", LiveHttpConsts.TIME_CHARGE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("liveuid", liveUid)
                .execute(callback);
    }


    /**
     * 获取用户余额
     */
    public static void getCoin(HttpCallback callback) {
        HttpClient.getInstance().get("Live.getCoin", LiveHttpConsts.GET_COIN)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 获取用户的直播记录
     *
     * @param touid 对方的uid
     */
    public static void getLiveRecord(String touid, int p, HttpCallback callback) {
        HttpClient.getInstance().get("User.getLiverecord", LiveHttpConsts.GET_LIVE_RECORD)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("touid", touid)
                .params("p", p)
                .execute(callback);
    }

    /**
     * 获取直播回放url
     *
     * @param recordId 视频的id
     */
    public static void getAliCdnRecord(String recordId, HttpCallback callback) {
        HttpClient.getInstance().get("User.getAliCdnRecord", LiveHttpConsts.GET_ALI_CDN_RECORD)
                .params("id", recordId)
                .execute(callback);
    }


    /**
     * 获取主播印象列表
     */
    public static void getAllImpress(String touid, HttpCallback callback) {
        HttpClient.getInstance().get("User.GetUserLabel", LiveHttpConsts.GET_ALL_IMPRESS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("touid", touid)
                .execute(callback);
    }

    /**
     * 给主播设置印象
     */
    public static void setImpress(String touid, String ImpressIDs, HttpCallback callback) {
        HttpClient.getInstance().get("User.setUserLabel", LiveHttpConsts.SET_IMPRESS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("touid", touid)
                .params("labels", ImpressIDs)
                .execute(callback);
    }


    /**
     * 获取当前直播间的管理员列表
     */
    public static void getAdminList(String liveUid, HttpCallback callback) {
        HttpClient.getInstance().get("Live.getAdminList", LiveHttpConsts.GET_ADMIN_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .execute(callback);
    }

    /**
     * 主播设置或取消直播间的管理员
     */
    public static void setAdmin(String liveUid, String touid, HttpCallback callback) {
        HttpClient.getInstance().get("Live.setAdmin", LiveHttpConsts.SET_ADMIN)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("touid", touid)
                .execute(callback);
    }

    /**
     * 获取直播间的禁言列表
     */
    public static void getLiveShutUpList(String liveUid, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Livemanage.getShutList", LiveHttpConsts.GET_LIVE_SHUT_UP_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("p", p)
                .execute(callback);
    }

    /**
     * 直播间解除禁言
     */
    public static void liveCancelShutUp(String liveUid, String toUid, HttpCallback callback) {
        HttpClient.getInstance().get("Livemanage.cancelShut", LiveHttpConsts.LIVE_CANCEL_SHUT_UP)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("touid", toUid)
                .execute(callback);
    }

    /**
     * 获取直播间的拉黑列表
     */
    public static void getLiveBlackList(String liveUid, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Livemanage.getKickList", LiveHttpConsts.GET_LIVE_BLACK_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("p", p)
                .execute(callback);
    }

    /**
     * 获取直播间的拉黑列表
     */
    public static void getLiveNewBlackList(String liveUid, int p, HttpCallback callback) {
        HttpClient.getInstance().get("App.Livemanage.GetLaheiList", "App.Livemanage.GetLaheiList")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("p", p)
                .execute(callback);
    }

    /**
     * 直播间解除拉黑
     */
    public static void liveCancelBlack(String liveUid, String toUid, HttpCallback callback) {
        HttpClient.getInstance().get("Livemanage.cancelKick", LiveHttpConsts.LIVE_CANCEL_BLACK)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("touid", toUid)
                .execute(callback);
    }

    /**
     * 直播间解除拉黑
     */
    public static void liveCancelNewBlack(String liveUid, String toUid, HttpCallback callback) {
        HttpClient.getInstance().get("App.Livemanage.CancelLahei","App.Livemanage.CancelLahei")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("touid", toUid)
                .execute(callback);
    }

    /**
     * 直播结束后，获取直播收益，观看人数，时长等信息
     */
    public static void getLiveEndInfo(String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.stopInfo", LiveHttpConsts.GET_LIVE_END_INFO)
                .params("stream", stream)
                .execute(callback);
    }

    /**
     * 获取直播间举报内容列表
     */
    public static void getLiveReportList(HttpCallback callback) {
        HttpClient.getInstance().get("Live.getReportClass", LiveHttpConsts.GET_LIVE_REPORT_LIST)
                .execute(callback);
    }

    /**
     * 举报用户
     */
    public static void setReport(String touid, String content, HttpCallback callback) {
        HttpClient.getInstance().get("Live.setReport", LiveHttpConsts.SET_REPORT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("touid", touid)
                .params("content", content)
                .execute(callback);
    }

    /**
     * 直播间点击聊天列表和头像出现的弹窗
     */
    public static void getLiveUser(String touid, String liveUid, HttpCallback callback) {
        HttpClient.getInstance().get("Live.getPop", LiveHttpConsts.GET_LIVE_USER)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("touid", touid)
                .params("liveuid", liveUid)
                .execute(callback);
    }

    /**
     * 主播或管理员踢人
     */
    public static void kicking(String liveUid, String touid, HttpCallback callback) {
        HttpClient.getInstance().get("Live.kicking", LiveHttpConsts.KICKING)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("touid", touid)
                .execute(callback);
    }


    /**
     * 主播或管理员禁言
     */
    public static void setShutUp(String liveUid, String stream, int type, String touid, HttpCallback callback) {
        HttpClient.getInstance().get("Live.setShutUp", LiveHttpConsts.SET_SHUT_UP)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("stream", stream)
                .params("type", type)
                .params("touid", touid)
                .execute(callback);
    }


    /**
     * 超管关闭直播间或禁用账户
     *
     * @param type         0表示关闭当前直播 1表示禁播，2表示封禁账号
     * @param forbidTimeId 当type=1时房间禁播规则id
     */
    public static void superCloseRoom(String liveUid, int type, String forbidTimeId, HttpCallback callback) {
        HttpClient.getInstance().get("Live.superStopRoom", LiveHttpConsts.SUPER_CLOSE_ROOM)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("type", type)
                .params("banruleid", forbidTimeId)
                .execute(callback);
    }


    /**
     * 超管封禁直播间，选择时间
     */
    public static void getSuperForbidTime(HttpCallback callback) {
        HttpClient.getInstance().get("Live.getLiveBanRules", LiveHttpConsts.GET_SUPER_FORBID_TIME)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }


    /**
     * 守护商品类型列表
     */
    public static void getGuardBuyList(HttpCallback callback) {
        HttpClient.getInstance().get("Guard.getList", LiveHttpConsts.GET_GUARD_BUY_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 购买守护接口
     */
    public static void buyGuard(String liveUid, String stream, int guardId, HttpCallback callback) {
        HttpClient.getInstance().get("Guard.BuyGuard", LiveHttpConsts.BUY_GUARD)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("stream", stream)
                .params("guardid", guardId)
                .execute(callback);
    }


    /**
     * 查看主播的守护列表
     */
    public static void getGuardList(String liveUid, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Guard.GetGuardList", LiveHttpConsts.GET_GUARD_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("p", p)
                .execute(callback);
    }


    /**
     * 观众跟主播连麦时，获取自己的流地址
     */
    public static void getLinkMicStream(String liveuid, HttpCallback callback) {
        HttpClient.getInstance().get("Linkmic.RequestLVBAddrForLinkMic", LiveHttpConsts.GET_LINK_MIC_STREAM)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("liveuid", liveuid)
                .execute(callback);
    }

    /**
     * 主播连麦成功后，要把这些信息提交给服务器
     *
     * @param touid    连麦用户ID
     * @param pull_url 连麦用户播流地址
     */
    public static void linkMicShowVideo(String touid, String pull_url) {
        HttpClient.getInstance().get("Live.showVideo", LiveHttpConsts.LINK_MIC_SHOW_VIDEO)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", CommonAppConfig.getInstance().getUid())
                .params("touid", touid)
                .params("pull_url", pull_url)
                .execute(new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {

                    }
                });
    }


    /**
     * 主播设置是否允许观众发起连麦
     */
    public static void setLinkMicEnable(boolean linkMicEnable, HttpCallback callback) {
        HttpClient.getInstance().get("Linkmic.setMic", LiveHttpConsts.SET_LINK_MIC_ENABLE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("ismic", linkMicEnable ? 1 : 0)
                .execute(callback);
    }


    /**
     * 观众检查主播是否允许连麦
     */
    public static void checkLinkMicEnable(String liveUid, HttpCallback callback) {
        HttpClient.getInstance().get("Linkmic.isMic", LiveHttpConsts.CHECK_LINK_MIC_ENABLE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("liveuid", liveUid)
                .execute(callback);
    }

    /**
     * 主播与主播连麦时获取直播间的声网通用token
     */
    public static void getSwRtcToken(String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Linkmic.getSwRtcToken", LiveHttpConsts.GET_SW_RTC_TOKEN)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .execute(callback);
    }
    /**
     * 主播与主播连麦生成跨频道token
     */
    public static void getSwRtcPKToken(String stream, String tostream,HttpCallback callback) {
        HttpClient.getInstance().get("Linkmic.getSwRtcPKToken", LiveHttpConsts.GET_SW_RTC_PKTOKEN)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("tostream", tostream)
                .execute(callback);
    }

    /**
     * 连麦pk检查对方主播在线状态
     */
    public static void livePkCheckLive(String liveUid, String stream, String uidStream, HttpCallback callback) {
        HttpClient.getInstance().get("Livepk.checkLive", LiveHttpConsts.LIVE_PK_CHECK_LIVE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("stream", stream)
                .params("uid_stream", uidStream)
                .execute(callback);
    }

    /**
     * 直播间发红包
     */
    public static void sendRedPack(String stream, String coin, String count, String title, int type, int sendType, HttpCallback callback) {
        HttpClient.getInstance().get("Red.SendRed", LiveHttpConsts.SEND_RED_PACK)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("coin", coin)
                .params("nums", count)
                .params("des", title)
                .params("type", type)
                .params("type_grant", sendType)
                .execute(callback);
    }

    /**
     * 获取直播间红包列表
     */
    public static void getRedPackList(String stream, HttpCallback callback) {
        String sign = MD5Util.getMD5("stream=" + stream + "&" + CommonHttpUtil.SALT);
        HttpClient.getInstance().get("Red.GetRedList", LiveHttpConsts.GET_RED_PACK_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("sign", sign)
                .execute(callback);
    }

    /**
     * 直播间抢红包
     */
    public static void robRedPack(String stream, int redPackId, HttpCallback callback) {
        String uid = CommonAppConfig.getInstance().getUid();
        String sign = MD5Util.getMD5("redid=" + redPackId + "&stream=" + stream + "&uid=" + uid + "&" + CommonHttpUtil.SALT);
        HttpClient.getInstance().get("Red.RobRed", LiveHttpConsts.ROB_RED_PACK)
                .params("uid", uid)
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("redid", redPackId)
                .params("sign", sign)
                .execute(callback);
    }


    /**
     * 直播间红包领取详情
     */
    public static void getRedPackResult(String stream, int redPackId, HttpCallback callback) {
        String uid = CommonAppConfig.getInstance().getUid();
        String sign = MD5Util.getMD5("redid=" + redPackId + "&stream=" + stream + "&" + CommonHttpUtil.SALT);
        HttpClient.getInstance().get("Red.GetRedRobList", LiveHttpConsts.GET_RED_PACK_RESULT)
                .params("uid", uid)
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("redid", redPackId)
                .params("sign", sign)
                .execute(callback);
    }

    /**
     * 发送弹幕
     */
    public static void sendDanmu(String content, String liveUid, String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.sendBarrage", LiveHttpConsts.SEND_DANMU)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("stream", stream)
                .params("giftid", "1")
                .params("giftcount", "1")
                .params("content", content)
                .execute(callback);
    }

    /**
     * 检查直播间状态，是否收费 是否有密码等
     *
     * @param liveUid 主播的uid
     * @param stream  主播的stream
     */
    public static void checkLive(String liveUid, String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.checkLive", LiveHttpConsts.CHECK_LIVE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("stream", stream)
                .execute(callback);
    }


    /**
     * 观众进入直播间
     */
    public static void enterRoom(String liveUid, String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.enterRoom", LiveHttpConsts.ENTER_ROOM)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("city", CommonAppConfig.getInstance().getCity())
                .params("liveuid", liveUid)
                .params("mobileid", CommonAppConfig.getInstance().getDeviceId())
                .params("stream", stream)
                .execute(callback);
    }


    /**
     * 获取礼物列表，同时会返回剩余的钱
     *
     * @param live_type 1语音直播间  0普通直播
     */
    public static void getGiftList(int live_type, HttpCallback callback) {
        HttpClient.getInstance().get("Live.getGiftList", LiveHttpConsts.GET_GIFT_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("live_type", live_type)
                .execute(callback);
    }

    /**
     * 获取对方的关注列表
     *
     * @param touid 对方的uid
     */
    public static void getFollowList(String touid, int p, HttpCallback callback) {
        HttpClient.getInstance().get("User.getFollowsList", "User.getFollowsList")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("touid", touid)
                .params("p", p)
                .execute(callback);
    }


    /**
     * 获取美食礼物列表，同时会返回剩余的钱
     *
     * @param live_type 1语音直播间  0普通直播
     */
    public static void getFoodsBackpack(int live_type, HttpCallback callback) {
        HttpClient.getInstance().get("Delicacy.GetDelicacy", LiveHttpConsts.GET_GIFT_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("live_type", live_type)
                .execute(callback);
    }

    /**
     * 领取美食奖励
     *
     *
     */
    public static void getFoodsRewards(int giftid, String lun, HttpCallback callback) {
        IHttpRequest req = HttpClient.getInstance().get("Delicacy.Lingqu_delicacy", LiveHttpConsts.LINGQU_DELICACY)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("giftid", giftid);
        if (!TextUtils.isEmpty(lun)) {
            req.params("lun", lun);
        }
        req.execute(callback);
    }

    /**
     * 领取前查询宝箱奖励明细（不入背包、不改变领取状态）
     */
    public static void getFoodsRewardsDetail(int giftid, String lun, HttpCallback callback) {
        IHttpRequest req = HttpClient.getInstance().get("Delicacy.GetLingquDetail", LiveHttpConsts.GET_LINGQU_DETAIL)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("giftid", giftid);
        if (!TextUtils.isEmpty(lun)) {
            req.params("lun", lun);
        }
        req.execute(callback);
    }

    /**
     * 美食奖励记录
     *
     *
     */
    public static void getFoodsRecords(HttpCallback callback) {
        // 新版做法：避免该接口被 CDN/反代按“路径”缓存（忽略 query，导致一直返回同一份数据）。
        // 1) 使用 POST（CDN 通常不缓存 POST）
        // 2) 加 no-cache header（即使经过中间层也尽量强制回源）
        HttpClient.getInstance().post("Delicacy.GetWin", LiveHttpConsts.DELICACY_RECORD)
                .headers("Cache-Control", "no-cache, no-store, must-revalidate")
                .headers("Pragma", "no-cache")
                .headers("Expires", "0")
                // 有些环境会对“无鉴权接口”做缓存或降级路由，这里仍带上 uid/token 便于区分用户上下文
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                // 额外加时间戳，便于排查链路缓存（服务端可记录/打印该字段）
                .params("_t", String.valueOf(System.currentTimeMillis()))
                .execute(callback);
    }

    /**
     * 观众给主播送礼物
     *
     * @param touids 需要被送礼物的用户，多个用户时用英文,分隔
     */
    public static void sendGift(String liveUid, String stream, String touids, int giftId, String giftCount, int ispack, int is_sticker, HttpCallback callback) {
        HttpClient.getInstance().get("Live.sendGift", LiveHttpConsts.SEND_GIFT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("stream", stream)
                .params("touids", touids)
                .params("giftid", giftId)
                .params("ispack", ispack)
                .params("is_sticker", is_sticker)
                .params("giftcount", TextUtils.isEmpty(giftCount) ? "1" : giftCount)
                .execute(callback);
    }

    /**
     * 连麦pk搜索主播
     */

    public static void livePkSearchAnchor(String key, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Livepk.Search", LiveHttpConsts.LIVE_PK_SEARCH_ANCHOR)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("key", key)
                .params("p", p)
                .execute(callback);
    }


    /**
     * 获取主播连麦pk列表
     */
    public static void getLivePkList(int p, HttpCallback callback) {
        HttpClient.getInstance().get("Livepk.GetLiveList", LiveHttpConsts.GET_LIVE_PK_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .execute(callback);
    }

    /**
     * 主播添加背景音乐时，搜索歌曲
     *
     * @param key      关键字
     * @param callback
     */
    public static void searchMusic(String key, HttpCallback callback) {
        HttpClient.getInstance().get("Livemusic.searchMusic", LiveHttpConsts.SEARCH_MUSIC)
                .params("key", key)
                .execute(callback);
    }

    /**
     * 获取歌曲的地址 和歌词的地址
     */
    public static void getMusicUrl(String musicId, HttpCallback callback) {
        HttpClient.getInstance().get("Livemusic.getDownurl", LiveHttpConsts.GET_MUSIC_URL)
                .params("audio_id", musicId)
                .execute(callback);
    }


    /**
     * 主播开播
     *
     * @param title       直播标题
     * @param type        直播类型 普通 密码 收费等
     * @param typeVal     密码 价格等
     * @param isChatRoom 是否是语音聊天室
     * @param callback
     */
    public static void createRoom(String title, int liveClassId, int type, String typeVal, int isShop, String thumb, boolean openLocation, int isChatRoom,int chatRoomType, HttpCallback callback) {
        CommonAppConfig appConfig = CommonAppConfig.getInstance();
        UserBean u = appConfig.getUserBean();
        if (u == null) {
            return;
        }
        HttpClient.getInstance().get("Live.createRoom", LiveHttpConsts.CREATE_ROOM)
                .params("uid", u.getId())
                .params("token", appConfig.getToken())
                .params("user_nickname", u.getUserNiceName())
                .params("avatar", u.getAvatar())
                .params("avatar_thumb", u.getAvatarThumb())
                .params("city", openLocation ? appConfig.getCity() : "")
                .params("province", openLocation ? appConfig.getProvince() : "")
                .params("lat", openLocation ? String.valueOf(appConfig.getLat()) : "")
                .params("lng", openLocation ? String.valueOf(appConfig.getLng()) : "")
                .params("title", title)
                .params("liveclassid", liveClassId)
                .params("type", type)
                .params("type_val", typeVal)
                .params("isshop", isShop)
                .params("thumb", thumb)
                .params("live_type", isChatRoom)
                .params("voice_type", chatRoomType)
                .params("deviceinfo", LiveConfig.getSystemParams())
                .execute(callback);
    }

    /**
     * 修改直播状态
     */
    public static void changeLive(String stream) {
        HttpClient.getInstance().get("Live.changeLive", LiveHttpConsts.CHANGE_LIVE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("status", "1")
                .execute(new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        LogUtil.e("开播---changeLive---->" + info[0]);
                    }
                });
    }

    /**
     * 主播结束直播
     */
    public static void stopLive(String stream, HttpCallback callback) {
        String time = String.valueOf(System.currentTimeMillis() / 1000);
        CommonAppConfig appConfig = CommonAppConfig.getInstance();
        String uid = appConfig.getUid();
        String token = appConfig.getToken();
        String sign = MD5Util.getMD5(StringUtil.contact("stream=", stream, "&time=", time, "&token=", token, "&uid=", uid, "&", CommonHttpUtil.SALT));
        HttpClient.getInstance().get("Live.stopRoom", LiveHttpConsts.STOP_LIVE)
                .params("stream", stream)
                .params("uid", uid)
                .params("token", token)
                .params("time", time)
                .params("sign", sign)
                .execute(callback);
    }


    /**
     * 获取主播被封禁信息
     */
    public static void getLiveBanInfo(HttpCallback callback) {
        HttpClient.getInstance().get("Live.getLiveBanInfo", LiveHttpConsts.GET_LIVE_BAN_INFO)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }


    /**
     * 主播开播前获取sdk类型  0金山  1腾讯
     */
    public static void getLiveSdk(HttpCallback callback) {
        HttpClient.getInstance().get("Live.getSDK", LiveHttpConsts.GET_LIVE_SDK)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .execute(callback);
    }

    /**
     * 腾讯sdk 跟主播连麦时，获取主播的低延时流
     */
    public static void getTxLinkMicAccUrl(String liveuid, String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Linkmic.RequestPlayUrlWithSignForLinkMic", LiveHttpConsts.GET_TX_LINK_MIC_ACC_URL)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("liveuid", liveuid)
                .params("stream", stream)
                .execute(callback);
    }

    /**
     * 连麦时候 主播混流
     */
    public static void linkMicTxMixStream(String mergeparams, HttpCallback callback) {
        HttpClient.getInstance().get("Linkmic.MergeVideoStream", LiveHttpConsts.LINK_MIC_TX_MIX_STREAM)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("mergeparams", mergeparams)
                .execute(callback);
    }

    /**
     * 我是哪些直播间的管理员，返回这些直播间列表
     */
    public static void getMyAdminRoomList(int p, HttpCallback callback) {
        HttpClient.getInstance().get("Livemanage.GetRoomList", LiveHttpConsts.GET_MY_ADMIN_ROOM_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .execute(callback);
    }

    /**
     * 获取直播间奖池等级
     */
    public static void getLiveGiftPrizePool(String liveUid, String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Jackpot.GetJackpot", LiveHttpConsts.GET_LIVE_GIFT_PRIZE_POOL)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("stream", stream)
                .execute(callback);
    }

    /**
     * 主播checkLive
     */
    public static void anchorCheckLive(String liveUid, String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.checkLiveing", LiveHttpConsts.ANCHOR_CHECK_LIVE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("stream", stream)
                .execute(callback);
    }


    /**
     * 检查socket是否连接正常
     */
    public static void checkSocketConnect(String liveuid, String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.checkUserRedis", LiveHttpConsts.CHECK_SOCKET_CONNECT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("mobileid", CommonAppConfig.getInstance().getDeviceId())
                .params("liveuid", liveuid)
                .params("stream", stream)
                .execute(callback);
    }


    /**
     * 获取直播间信息
     */
    public static void getLiveInfo(String liveUid, HttpCallback callback) {
        HttpClient.getInstance().get("Live.getLiveInfo", LiveHttpConsts.GET_LIVE_INFO)
                .params("liveuid", liveUid)
                .execute(callback);
    }

    /**
     * 签到
     */
    public static void getSign(String liveUid, HttpCallback callback) {
        HttpClient.getInstance().get("Signlog.Sign", LiveHttpConsts.SIGN_LOG_SIGN)
                .params("liveuid", liveUid)
                .params("mobileid", CommonAppConfig.getInstance().getDeviceId())
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 获取转盘礼物列表
     */
    public static void getTurntable(int live_type, HttpCallback callback) {
        HttpClient.getInstance().get("Turntable.GetTurntable", LiveHttpConsts.GET_TURN_TABLE)
                .params("live_type", live_type)
                .execute(callback);
    }

    /**
     * 全站活动转盘：获取当前回合状态
     */
    public static void globalTurntableState(HttpCallback callback) {
        HttpClient.getInstance().get("Turntable.globalState", LiveHttpConsts.GLOBAL_TURNTABLE_STATE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 全站活动转盘：下注（5000/10000/15000 钻石）
     */
    public static void globalTurntableBet(int coin, HttpCallback callback) {
        HttpClient.getInstance().get("Turntable.globalBet", LiveHttpConsts.GLOBAL_TURNTABLE_BET)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("coin", coin)
                .execute(callback);
    }

    /**
     * 转盘抽奖
     */

    public static void turn(String id, String liveUid, String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Turntable.Turn", LiveHttpConsts.TURN)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("id", id)
                .params("stream", stream)
                .params("liveuid", liveUid)
                .execute(callback);
    }

    /**
     * 转盘抽奖记录
     */

    public static void getTurnRecord(int live_type, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Turntable.GetWin", LiveHttpConsts.GET_WIN)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("live_type", live_type)
                .params("p", p)
                .execute(callback);
    }


    /**
     * 清空转盘抽奖记录
     */

    public static void clearTurnRecord(HttpCallback callback) {
        HttpClient.getInstance().get("User.clearTurntableWinLists", LiveHttpConsts.CLEAR_TURN_RECORD)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 是否显示背包礼物一键兑换按钮
     * hasOneExchangeStatus = 1 显示，hasOneExchangeStatus = 0 不显示
     */
    public static void hasOneExchangeStatus(HttpCallback callback) {
        HttpClient.getInstance().get("Backpack.hasOneExchangeStatus", LiveHttpConsts.HAS_ONE_EXCHANGE_STATUS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 背包礼物一键兑换
     */
    public static void oneExchange(String stream, int live_type, HttpCallback callback) {
        oneExchange(stream, live_type, null, callback);
    }

    /**
     * 背包礼物一键兑换（可选收款人ID）
     *
     * @param toUid 兑换钻石打到哪个用户ID；为空/空串表示默认给自己
     */
    public static void oneExchange(String stream, int live_type, String toUid, HttpCallback callback) {
        oneExchange(stream, live_type, toUid, null, 0, callback);
    }

    /**
     * 背包礼物兑换（可选收款人ID + 指定兑换钻石数量）
     *
     * @param toUid  收款人用户ID；为空/空串表示默认给自己
     * @param coin   兑换钻石数量（必须为数字字符串）
     * @param force  0=要求精确匹配，否则返回建议值；1=按 coin 强制兑换（前端二次确认后使用）
     */
    public static void oneExchange(String stream, int live_type, String toUid, String coin, int force, HttpCallback callback) {
        HttpClient.getInstance().get("Backpack.oneExchange", LiveHttpConsts.ONE_EXCHANGE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("live_type", live_type)
                .params("stream", stream)
                .params("touid", TextUtils.isEmpty(toUid) ? "" : toUid)
                .params("coin", TextUtils.isEmpty(coin) ? "" : coin)
                .params("force", force)
                .execute(callback);
    }

    /**
     * 查看一键兑换的记录
     */
    public static void getOneExchangeLog(String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Backpack.getOneExchangeLog", LiveHttpConsts.GET_ONE_EXCHANGE_LOG)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .execute(callback);
    }

    /**
     * 云票 -> 钻石 兑换记录（主播侧）
     * @param date  YYYY-MM-DD；为空默认今天
     * @param toUid 收款人uid；为空/0表示全部
     */
    public static void getVotesDiamondExchangeLog(String date, String toUid, int p, int per, HttpCallback callback) {
        HttpClient.getInstance().get("Backpack.getVotesDiamondExchangeLog", LiveHttpConsts.GET_VOTES_DIAMOND_EXCHANGE_LOG)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("date", TextUtils.isEmpty(date) ? "" : date)
                .params("to_uid", TextUtils.isEmpty(toUid) ? "0" : toUid)
                .params("p", p)
                .params("per", per)
                .execute(callback);
    }

    /**
     *
     * @param live_type
     * @param callback
     */

    /*获取背包礼物*/
    public static void getBackpack(int live_type, HttpCallback callback) {
        HttpClient.getInstance().get("Backpack.getBackpack", LiveHttpConsts.GET_BACK_PACK)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("live_type", live_type)
                .execute(callback);
    }

    //获取当前等级经验值 User.Level_progress
    public static void getLevelProgress(HttpCallback callback) {
        HttpClient.getInstance().get("User.Level_progress", LiveHttpConsts.LEVEL_PROGRESS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    //获取打满值 User.Level_progress
    public static void getConsumeProgress(HttpCallback callback) {
        HttpClient.getInstance().get("User.consume_progress", LiveHttpConsts.CONSUME_PROGRESS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /*获取直播间在售商品*/
    public static void getSale(int p, String liveUid, HttpCallback callback) {
        HttpClient.getInstance().get("Shop.GetSale", LiveHttpConsts.GET_SALE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .params("liveuid", liveUid)
                .execute(callback);
    }


    /**
     * 添加或者移除直播间在售商品
     */
    public static void shopSetSale(String goodsid, int issale, HttpCallback callback) {
        HttpClient.getInstance().get("Shop.SetSale", LiveHttpConsts.SET_SALE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("goodsid", goodsid)
                .params("issale", issale)
                .execute(callback);
    }


    /**
     * 主播增删直播间代售的平台商品
     */
    public static void setPlatGoodsSale(String goodsid, int issale, HttpCallback callback) {
        HttpClient.getInstance().get("Shop.setPlatformGoodsSale", LiveHttpConsts.SET_PLAT_GOODS_SALE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("goodsid", goodsid)
                .params("issale", issale)
                .execute(callback);
    }


    /**
     * 展示或取消直播间的商品
     */
    public static void setLiveGoodsShow(String goodsid, HttpCallback callback) {
        HttpClient.getInstance().get("Live.setLiveGoodsIsShow", LiveHttpConsts.SET_LIVE_GOODS_SHOW)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("goodsid", goodsid)
                .execute(callback);
    }


    /**
     * 获取道具礼物贴纸列表
     */
    public static void getLiveStickerList(String beautyKey, final CommonCallback<String> commonCallback) {
        String sign = MD5Util.getMD5(StringUtil.contact("package_name=", CommonAppConfig.PACKAGE_NAME, "&source=android&", beautyKey));
        HttpClient.getInstance().getString("http://data.facegl.com/appapi/gift/index", "")
                .params("package_name", CommonAppConfig.PACKAGE_NAME)
                .params("source", "android")
                .params("sign", sign)
                .execute(new StringHttpCallback() {
                    @Override
                    public void onSuccess(String responseStr) {
                        try {
                            JSONObject obj = JSON.parseObject(responseStr);
                            if (commonCallback != null) {
                                commonCallback.callback(obj.getString("info"));
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                });

    }


    /**
     * 直播间添加商品 搜索商品
     */
    public static void searchLiveGoodsList(int p, String keyword, HttpCallback callback) {
        HttpClient.getInstance().get("Shop.searchShopGoods", LiveHttpConsts.SEARCH_LIVE_GOODS_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("keywords", keyword)
                .params("p", p)
                .execute(callback);
    }


    /**
     * 直播间添加商品 搜索商品
     */
    public static void searchLivePlatGoodsList(int p, String keyword, HttpCallback callback) {
        HttpClient.getInstance().get("Shop.searchOnsalePlatformGoods", LiveHttpConsts.SEARCH_LIVE_PLAT_GOODS_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("keywords", keyword)
                .params("p", p)
                .execute(callback);
    }

    /**
     * 获取每日任务列表
     * 旧接口：仅为兼容老版本保留，新主播收益任务请使用 IncomeTask.*（incomeTaskGetDailyStatus / incomeTaskGetSignStatus）
     */
    public static void getDailyTask(String liveUid, int isLive, HttpCallback callback) {
        HttpClient.getInstance().get("User.seeDailyTasks", LiveHttpConsts.GET_DAILY_TASK)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveUid)
                .params("islive", isLive)
                .execute(callback);
    }


    /**
     * 每日任务--分享直播间
     * 旧接口：新主播收益任务不再依赖该埋点
     */
    public static void dailyTaskShareLive() {
        HttpClient.getInstance().get("Live.shareLiveRoom", LiveHttpConsts.DAILY_TASK_SHARE_LIVE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(CommonHttpUtil.NO_CALLBACK);
    }

    /**
     * 每日任务--领取奖励
     * 旧接口：新主播收益任务请使用 incomeTaskClaimDailyTier / incomeTaskClaimSignReward
     */
    public static void dailyTaskReward(String taskId, HttpCallback callback) {
        HttpClient.getInstance().get("User.receiveTaskReward", LiveHttpConsts.DAILY_TASK_REWARD)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("taskid", taskId)
                .execute(callback);
    }

    /**
     * 独立系统：获取每日6档状态（IncomeTask.getDailyStatus）
     */
    public static void incomeTaskGetDailyStatus(String dateYmd, HttpCallback callback) {
        HttpClient.getInstance().get("IncomeTask.getDailyStatus", LiveHttpConsts.INCOME_TASK_DAILY_STATUS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("date", dateYmd == null ? "" : dateYmd)
                .execute(callback);
    }

    /**
     * 独立系统：领取每日档位（IncomeTask.claimDailyTier）
     */
    public static void incomeTaskClaimDailyTier(int tier, String dateYmd, HttpCallback callback) {
        HttpClient.getInstance().get("IncomeTask.claimDailyTier", LiveHttpConsts.INCOME_TASK_DAILY_CLAIM)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("tier", tier)
                .params("date", dateYmd == null ? "" : dateYmd)
                .execute(callback);
    }

    /**
     * 独立系统：获取签到奖励状态（IncomeTask.getSignStatus）
     */
    public static void incomeTaskGetSignStatus(String dateYmd, HttpCallback callback) {
        HttpClient.getInstance().get("IncomeTask.getSignStatus", LiveHttpConsts.INCOME_TASK_SIGN_STATUS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("date", dateYmd == null ? "" : dateYmd)
                .execute(callback);
    }

    /**
     * 独立系统：领取签到奖励（IncomeTask.claimSignReward）
     */
    public static void incomeTaskClaimSignReward(String dateYmd, HttpCallback callback) {
        HttpClient.getInstance().get("IncomeTask.claimSignReward", LiveHttpConsts.INCOME_TASK_SIGN_CLAIM)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("date", dateYmd == null ? "" : dateYmd)
                .execute(callback);
    }


    /**
     * 语音聊天室--上麦申请
     */
    public static void applyVoiceLiveMic(String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.applyVoiceLiveMic", LiveHttpConsts.APPLY_VOICE_LIVE_MIC)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .execute(callback);
    }


    /**
     * 语音聊天室--取消上麦申请
     */
    public static void cancelVoiceLiveMic(String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.cancelVoiceLiveMicApply", LiveHttpConsts.CANCEL_VOICE_LIVE_MIC)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .execute(callback);
    }


    /**
     * 语音聊天室--获取上麦申请列表
     */
    public static void getVoiceMicApplyList(String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.getVoiceMicApplyList", LiveHttpConsts.GET_VOICE_MIC_APPLY_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .execute(callback);
    }


    /**
     * 语音聊天室--上麦的用户自己主动下麦
     */
    public static void userDownVoiceMic(String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.userCloseVoiceMic", LiveHttpConsts.USER_DOWN_VOICE_MIC)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .execute(callback);
    }

    /**
     * 神秘人身份切换 直播间
     */
    public static void changeShenMiRen(String stream,String liveuid, HttpCallback callback) {
        HttpClient.getInstance().get("App.Live.SetMystery", LiveHttpConsts.USER_DOWN_VOICE_MIC)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("liveuid", liveuid)
                .params("stream", stream)
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 神秘人身份切换 外面
     */
    public static void changeShenMiRen( HttpCallback callback) {
        HttpClient.getInstance().get("App.User.SetMystery", LiveHttpConsts.USER_DOWN_VOICE_MIC)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 语音聊天室--主播同意/拒绝用户上麦申请
     *
     * @param applyUid 申请上麦用户的uid
     * @param status   0 拒绝 1 同意
     */
    public static void handleVoiceMicApply(String stream, String applyUid, int status, HttpCallback callback) {
        HttpClient.getInstance().get("Live.handleVoiceMicApply", LiveHttpConsts.HANDLE_VOICE_MIC_APPLY)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("apply_uid", applyUid)
                .params("status", status)
                .execute(callback);
    }


    /**
     * 语音聊天室--主播获取控麦列表
     */
    public static void getVoiceControlList(String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.anchorGetVoiceMicList", LiveHttpConsts.GET_VOICE_CONTROL_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .execute(callback);
    }


    /**
     * 语音聊天室--主播对空麦位设置禁麦或取消禁麦
     *
     * @param position 麦位
     * @param status   0禁麦   1取消禁麦
     */
    public static void banEmptyMicPosition(String stream, int position, int status, HttpCallback callback) {
        HttpClient.getInstance().get("Live.changeVoiceEmptyMicStatus", LiveHttpConsts.BAN_EMPTY_MIC_POSITION)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("position", position)
                .params("status", status)
                .execute(callback);
    }


    /**
     * 语音聊天室--主播对麦位上的用户开麦/闭麦
     *
     * @param position 麦位
     * @param status   0关麦 1开麦
     */
    public static void changeVoiceMicOpen(String stream, int position, int status, HttpCallback callback) {
        HttpClient.getInstance().get("Live.changeVoiceMicStatus", LiveHttpConsts.CHANGE_VOICE_MIC_OPEN)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("position", position)
                .params("status", status)
                .execute(callback);
    }


    /**
     * 语音聊天室--主播或管理员将连麦用户下麦
     */
    public static void closeUserVoiceMic(String stream, String toUid, HttpCallback callback) {
        HttpClient.getInstance().get("Live.closeUserVoiceMic", LiveHttpConsts.CLOSE_USER_VOICE_MIC)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .params("touid", toUid)
                .execute(callback);
    }


    /**
     * 语音聊天室--上麦用户获取推拉流地址
     */
    public static void getVoiceMicStream(String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.getVoiceMicStream", LiveHttpConsts.GET_VOICE_MIC_STREAM)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .execute(callback);
    }


    /**
     * 语音聊天室--麦上用户获取语音聊天室内主播和麦上其他用户的低延迟播流地址
     */
    public static void getVoiceLivePullStreams(String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.getVoiceLivePullStreams", LiveHttpConsts.GET_VOICE_LIVE_PULL_STREAMS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .execute(callback);
    }

    /**
     * 语音聊天室--麦上用户获取最新上麦用户的低延迟播流地址
     */
    public static void getNewUpMicPullUrl(String stream, HttpCallback callback) {
        HttpClient.getInstance().get("Live.getMicPullUrl", LiveHttpConsts.GET_NEW_UP_MIC_PULL_URL)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("stream", stream)
                .execute(callback);
    }


    /**
     * 设置个人中心 顶部背景图
     */
    public static void setUserHomeBgImg(String img, HttpCallback callback) {
        HttpClient.getInstance().get("User.updateBgImg", LiveHttpConsts.SET_USER_HOME_BG_IMG)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("img", img)
                .execute(callback);
    }


    /**
     * 星球探宝
     */
    public static void gameGetXqtbInfo(HttpCallback callback) {
        HttpClient.getInstance().get("Game.getXqtbRandList", LiveHttpConsts.GAME_XQTB_PLAY)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 星球探宝
     */
    public static void gameXqtbPlay(String liveuid, String stream, int type, int nums, HttpCallback callback) {
        HttpClient.getInstance().get("Game.xqtbPlay", LiveHttpConsts.GAME_XQTB_PLAY)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveuid)
                .params("stream", stream)
                .params("type", type)
                .params("nums", nums)
                .execute(callback);
    }

    /**
     * 获取用户星球探宝获奖记录
     */
    public static void gameXqtbRecord(int p, HttpCallback callback) {
        HttpClient.getInstance().get("Game.getXqtbWinList", LiveHttpConsts.GAME_XQTB_RECORD)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .execute(callback);
    }

    /**
     * 获取用户星球探宝获排行榜
     */
    public static void gameXqtbRank(HttpCallback callback) {
        HttpClient.getInstance().get("Game.getXqtbTotalList", LiveHttpConsts.GAME_XQTB_RANK)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }


    /**
     * 幸运转盘
     */
    public static void gameGetLuckpanInfo(HttpCallback callback) {
        HttpClient.getInstance().get("Game.getXydzpRandList", LiveHttpConsts.GAME_GET_LUCKPAN_INFO)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }


    /**
     * 幸运转盘
     */
    public static void gameLuckpanPlay(String liveuid, String stream, String type, HttpCallback callback) {
        HttpClient.getInstance().get("Game.xydzpPlay", LiveHttpConsts.GAME_LUCKPAN_PLAY)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liveuid", liveuid)
                .params("stream", stream)
                .params("type", type)
                .execute(callback);
    }

    /**
     * 获取用户幸运转盘获奖记录
     */
    public static void gameLuckpanRecord(int p, HttpCallback callback) {
        HttpClient.getInstance().get("Game.getXydzpWinList", LiveHttpConsts.GAME_LUCKPAN_RECORD)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .execute(callback);
    }

    /**
     * 获取用户户幸运转盘获排行榜
     */
    public static void gameLuckpanRank(HttpCallback callback) {
        HttpClient.getInstance().get("Game.getXydzpTotalList", LiveHttpConsts.GAME_LUCKPAN_RANK)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    public static void backLive( HttpCallback callback) {
        HttpClient.getInstance().get("Live.BackLive", LiveHttpConsts.BACK_LIVE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    public static void liveTask( HttpCallback callback) {
        HttpClient.getInstance().get("live.LiveTask", "live.LiveTask")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    public static void agentProfitList(int type, HttpCallback callback) {
        HttpClient.getInstance().get("App.agent.get_agent_teacher_profit_list", "live.LiveTask")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("type", type)
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 意见反馈
     * type 反馈类型（'1'=>'禁封申诉', '2'=>'反馈BUG', '3'=>'建议修改', '4'=>'其他问题'）
     * thumb 图片地址
     * content 反馈内容
     */
    public static void feedback(int type, String thumb, String content, HttpCallback callback) {
        HttpClient.getInstance().get(LiveHttpConsts.FEEDBACK_DETAIL, LiveHttpConsts.FEEDBACK_DETAIL)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("type", type)
                .params("thumb", thumb)
                .params("content", content)
                .execute(callback);
    }

}
