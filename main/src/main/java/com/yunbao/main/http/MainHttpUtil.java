package com.yunbao.main.http;

import android.os.Build;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.bean.GoodsBean;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.http.HttpClient;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.utils.MD5Util;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.StringUtil;

/**
 * Created by cxf on 2018/9/17.
 */

public class MainHttpUtil {

    private static final String DEVICE = "android";

    /**
     * 取消网络请求
     */
    public static void cancel(String tag) {
        HttpClient.getInstance().cancel(tag);
    }

    /**
     * 获取登录国家区域码
     */
    public static void getCountryCode(String keyword, HttpCallback callback) {
        HttpClient.getInstance().get("Login.getCountrys", MainHttpConsts.GET_COUNTRY_CODE)
                .params("field", keyword)
                .execute(callback);
    }

    /**
     * 手机号 密码登录
     */
    public static void login(
            String phoneNum,
            String pwd,
            String countrycode,
            HttpCallback callback
    ) {
        HttpClient.getInstance().get("Login.userLogin", MainHttpConsts.LOGIN)
                .params("user_login", phoneNum)
                .params("user_pass", pwd)
                .params("country_code", countrycode)
                .params("UDID", CommonAppConfig.getInstance().getDeviceId())
                .params("client_version", CommonAppConfig.getInstance().getVersion())
                .params("source_info", CommonAppConfig.getInstance().getMobilePhoneBrand() + "-" +CommonAppConfig.getInstance().getMobilePhoneModel())
                .execute(callback);
    }

    /**
     * 第三方登录
     */
    public static void loginByThird(
            String openid,
            String access_token,
            String nicename,
            String avatar,
            String type,
            HttpCallback callback
    ) {
        String sign = MD5Util.getMD5("openid=" + openid + "&" + CommonHttpUtil.SALT);
        HttpClient.getInstance().get("Login.userLoginByThird", MainHttpConsts.LOGIN_BY_THIRD)
                .params("openid", openid)
                .params("access_token", access_token)
                .params("nicename", nicename)
                .params("avatar", avatar)
                .params("type", type)
                .params("source", DEVICE)
                .params("sign", sign)
                .execute(callback);
    }

    /**
     * 获取登录信息，三方登录类型，服务和隐私条款
     */
    public static void getLoginInfo(HttpCallback callback) {
        HttpClient.getInstance().get("Home.getLogin", MainHttpConsts.GET_LOGIN_INFO)
                .execute(callback);
    }

    /**
     * 注销账号
     */
    public static void cancelAccount(HttpCallback callback) {
        String time = String.valueOf(System.currentTimeMillis() / 1000);
        CommonAppConfig appConfig = CommonAppConfig.getInstance();
        String uid = appConfig.getUid();
        String token = appConfig.getToken();
        String sign = MD5Util.getMD5(StringUtil.contact("time=", time, "&token=", token, "&uid=", uid, "&", CommonHttpUtil.SALT));
        HttpClient.getInstance().get("Login.cancelAccount", MainHttpConsts.CANCEL_ACCOUNT)
                .params("uid", uid)
                .params("token", token)
                .params("time", time)
                .params("sign", sign)
                .execute(callback);
    }

    /**
     * 获取注销账户条件
     */
    public static void getCancelCondition(HttpCallback callback) {
        HttpClient.getInstance().get("Login.getCancelCondition", MainHttpConsts.GET_CANCEL_CONDITION)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }


    /**
     * 请求签到奖励
     */
    public static void requestBonus(HttpCallback callback) {
        HttpClient.getInstance().get("User.Bonus", MainHttpConsts.REQUEST_BONUS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }


    /**
     * 获取签到奖励
     */
    public static void getBonus(HttpCallback callback) {
        HttpClient.getInstance().get("User.getBonus", MainHttpConsts.GET_BONUS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 检查是否显示填写邀请码的弹窗
     */
    public static void checkAgent(HttpCallback callback) {
        HttpClient.getInstance().get("Agent.checkAgent", MainHttpConsts.CHECK_AGENT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }


    /**
     * 用于用户首次登录设置分销关系
     */
    public static void setDistribut(String code, HttpCallback callback) {
        HttpClient.getInstance().get("User.setDistribut", MainHttpConsts.SET_DISTRIBUT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("UDID", CommonAppConfig.getInstance().getDeviceId())
                //0:手动输入 1:自动输入
                .params("auto", 0)
                .params("code", code)
                .execute(callback);
    }

    /**
     * 钻石兑换码（cdkey抢购）
     */
    public static void diamondExchangeCode(String code, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.DIAMOND_EXCHANGE_CODE, MainHttpConsts.DIAMOND_EXCHANGE_CODE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("code", code)
                .execute(callback);
    }

    /**
     * 获取所有游戏类型
     */
    public static void getGameCategorys(HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.PG_GAME_GET_CATEGORY, MainHttpConsts.PG_GAME_GET_CATEGORY)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 获取游戏厂商分类（支持 NG 的 game_type：只返回该玩法下有游戏的平台）
     */
    public static void getGameCategorys(String gameType, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.PG_GAME_GET_CATEGORY, MainHttpConsts.PG_GAME_GET_CATEGORY)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("game_type", gameType)
                .execute(callback);
    }

    /**
     * 获取对应类型下的游戏列表
     */
    public static void getGameList(String searchName, String category_code, int page, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.PG_GAME_GET_LIST, MainHttpConsts.PG_GAME_GET_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("category_code", category_code)
                .params("page", page)
                .params("name", searchName)
                .execute(callback);
    }

    /**
     * 获取对应类型下的游戏列表（支持 NG 的 game_type 玩法筛选；服务端忽略时也不影响）
     */
    public static void getGameList(String searchName, String category_code, String gameType, int page, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.PG_GAME_GET_LIST, MainHttpConsts.PG_GAME_GET_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("category_code", category_code)
                .params("game_type", gameType)
                .params("page", page)
                .params("name", searchName)
                .execute(callback);
    }

    /**
     * 获取推荐游戏（总后台推荐位输出）
     */
    public static void getGameRecommend(String category_code, String gameType, int page, int pageSize, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.PG_GAME_GET_RECOMMEND, MainHttpConsts.PG_GAME_GET_RECOMMEND)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("category_code", category_code)
                .params("game_type", gameType)
                .params("page", page)
                .params("page_size", pageSize)
                .execute(callback);
    }

    /**
     * 获取游戏 url
     */
    public static void getGameUrl(String code, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.PG_GAME_GET_GAME_URL, MainHttpConsts.PG_GAME_GET_GAME_URL)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("code", code)
                .execute(callback);
    }

    /**
     * 首页直播
     */
    public static void getHot(int p, HttpCallback callback) {
        HttpClient.getInstance().get("Home.getHot", MainHttpConsts.GET_HOT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("p", p)
                .execute(callback);
    }

    /**
     * 首页
     */
    public static void getFollow(int p, int liveClassId, HttpCallback callback) {
        HttpClient.getInstance().get("Home.getFollow", MainHttpConsts.GET_FOLLOW)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("live_type", liveClassId)
                .params("p", p)
                .execute(callback);
    }

    /**
     * 首页 附近
     */
    public static void getNear(int p, int liveClassId, HttpCallback callback) {
        HttpClient.getInstance().get("Home.getNearby", MainHttpConsts.GET_NEAR)
                .params("lng", CommonAppConfig.getInstance().getLng())
                .params("lat", CommonAppConfig.getInstance().getLat())
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("live_type", liveClassId)
                .params("p", p)
                .execute(callback);
    }


    //排行榜  收益榜
    public static void profitList(String type, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Home.profitList", MainHttpConsts.PROFIT_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("type", type)
                .params("p", p)
                .execute(callback);
    }

    /**
     * 排行榜（兼容：部分服务端使用 int 类型的 type：0日/1周/2月/3总）
     */
    public static void profitList(int type, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Home.profitList", MainHttpConsts.PROFIT_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("type", type)
                .params("p", p)
                .execute(callback);
    }

    //排行榜  贡献榜
    public static void consumeList(String type, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Home.consumeList", MainHttpConsts.CONSUME_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("type", type)
                .params("p", p)
                .execute(callback);

    }

    /**
     * 排行榜（兼容：部分服务端使用 int 类型的 type：0日/1周/2月/3总）
     */
    public static void consumeList(int type, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Home.consumeList", MainHttpConsts.CONSUME_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("type", type)
                .params("p", p)
                .execute(callback);
    }


    /**
     * 获取用户信息
     */
    public static void getBaseInfo(String uid, String token, final CommonCallback<UserBean> commonCallback, final Runnable loginInvalidRunnable) {
        HttpClient.getInstance().get("User.getBaseInfo", MainHttpConsts.GET_BASE_INFO)
                .params("uid", uid)
                .params("token", token)
                .execute(new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0 && info.length > 0) {
                            JSONObject obj = JSON.parseObject(info[0]);
                            UserBean bean = JSON.toJavaObject(obj, UserBean.class);
                            CommonAppConfig.getInstance().setUserBean(bean);
                            CommonAppConfig.getInstance().setShowLiveFloatWindow(obj.getIntValue("live_window") == 1);
                            SpUtil.getInstance().setStringValue(SpUtil.USER_INFO, info[0]);
                            if (commonCallback != null) {
                                commonCallback.callback(bean);
                            }
                        }
                    }

                    @Override
                    public void onError() {
                        if (commonCallback != null) {
                            commonCallback.callback(null);
                        }
                    }

                    @Override
                    public boolean isUseLoginInvalid() {
                        return loginInvalidRunnable != null;
                    }

                    @Override
                    public void onLoginInvalid() {
                        if (loginInvalidRunnable != null) {
                            loginInvalidRunnable.run();
                        }
                    }
                });
    }


    /**
     * 获取用户信息
     */
    public static void getBaseInfo(CommonCallback<UserBean> commonCallback) {
        getBaseInfo(CommonAppConfig.getInstance().getUid(),
                CommonAppConfig.getInstance().getToken(),
                commonCallback, null);
    }


    /**
     * 用户个人主页信息
     */
    public static void getUserHome(String touid, HttpCallback callback) {
        HttpClient.getInstance().get("User.getUserHome", MainHttpConsts.GET_USER_HOME)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("touid", touid)
                .execute(callback);
    }

    /**
     * 拉黑对方， 解除拉黑
     */
    public static void setBlack(String toUid, HttpCallback callback) {
        HttpClient.getInstance().get("User.setBlack", MainHttpConsts.SET_BLACK)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("touid", toUid)
                .execute(callback);
    }

    /**
     * 获取个性设置列表
     */
    public static void getSettingList(HttpCallback callback) {
        HttpClient.getInstance().get("User.getPerSetting", MainHttpConsts.GET_SETTING_LIST)
                .execute(callback);
    }

    /**
     * 搜索
     */
    public static void search(String key, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Home.search", MainHttpConsts.SEARCH)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("key", key)
                .params("p", p)
                .execute(callback);
    }

    /**
     * 获取对方的关注列表
     *
     * @param touid 对方的uid
     */
    public static void getFollowList(String touid, int p, HttpCallback callback) {
        HttpClient.getInstance().get("User.getFollowsList", MainHttpConsts.GET_FOLLOW_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("touid", touid)
                .params("p", p)
                .execute(callback);
    }

    /**
     * 获取对方的粉丝列表
     *
     * @param touid 对方的uid
     */
    public static void getFansList(String touid, int p, HttpCallback callback) {
        HttpClient.getInstance().get("User.getFansList", MainHttpConsts.GET_FANS_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("touid", touid)
                .params("p", p)
                .execute(callback);

    }

    /**
     * 上传头像，用post
     */
    public static void updateAvatar(String imageUrl, HttpCallback callback) {
        HttpClient.getInstance().get("User.updateAvatar", MainHttpConsts.UPDATE_AVATAR)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("avatar", imageUrl)
                .execute(callback);
    }

    /**
     * 更新用户资料
     *
     * @param fields 用户资料 ,以json形式出现
     */
    public static void updateFields(String fields, HttpCallback callback) {
        HttpClient.getInstance().get("User.updateFields", MainHttpConsts.UPDATE_FIELDS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("fields", fields)
                .execute(callback);
    }


    /**
     * 获取 我的收益 可提现金额数
     */
    public static void getProfit(int resource, HttpCallback callback) {
        HttpClient.getInstance().get("User.getProfit", MainHttpConsts.GET_PROFIT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("resource", resource) //0云票 1钻石
                .execute(callback);
    }

    /**
     * 云票/邀请统计数据
     */
    public static void getDataByfaq(int type, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.GET_DATA_BY_FAQ, MainHttpConsts.GET_DATA_BY_FAQ)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("type", type) //0云票 1邀请
                .execute(callback);
    }

    /**
     * 邀请用户
     */
    public static void appAgentInviteData(int day, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.APP_AGENT_INVITEDATA, MainHttpConsts.APP_AGENT_INVITEDATA)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("day", day) //(0昨天 1今天 2本周 3上周 4本月)
                .execute(callback);
    }

    /**
     * 兑换记录
     */
    public static void appUserCoinChangeVotesList(int page, int pageRow, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.APP_USER_COINCHANGVOTESLIST, MainHttpConsts.APP_USER_COINCHANGVOTESLIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("page", page)
                .params("pageRow", pageRow)
                .execute(callback);
    }

    /**
     * 云票一键兑换钻石
     */
    public static void coinChangeVotes(HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.GET_COIN_CHANGE_VOTES, MainHttpConsts.GET_COIN_CHANGE_VOTES)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 云票兑换钻石记录列表
     */
    public static void coinChangeVotesList(int resource, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.COIN_CHANGE_VOTES_LIST, MainHttpConsts.COIN_CHANGE_VOTES_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("resource", resource)
                .execute(callback);
    }

    /**
     * 云票兑换钻石汇总列表
     */
    public static void getCoinChangeVotesList(int type, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.GET_COIN_CHANGE_VOTES_LIST, MainHttpConsts.GET_COIN_CHANGE_VOTES_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("type", type)
                .execute(callback);
    }

    /**
     * 钻石记录（原生化：替代 H5 /appapi/Detail/index2）
     */
    public static void getDiamondRecordList(int page, int pageRow, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.DIAMOND_RECORD_LIST, MainHttpConsts.DIAMOND_RECORD_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("page", page)
                .params("pageRow", pageRow)
                .execute(callback);
    }

    /**
     * 云票记录（原生化新增）
     */
    public static void getVotesRecordList(int page, int pageRow, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.VOTES_RECORD_LIST, MainHttpConsts.VOTES_RECORD_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("page", page)
                .params("pageRow", pageRow)
                .execute(callback);
    }

    /**
     * 获取用户邀请的数据
     */
    public static void getAgentData(int type, HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.GET_AGENT_DATA, MainHttpConsts.GET_AGENT_DATA)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("type", type)
                .execute(callback);
    }

    /**
     * 获取邀请奖励明细列表
     */
    public static void getAgentDataList(HttpCallback callback) {
        HttpClient.getInstance().get(MainHttpConsts.GET_AGENT_DATA_LIST, MainHttpConsts.GET_AGENT_DATA_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 邀请奖励页（原生化）：邀请码 + 分享链接 + 二维码 + 上级信息 + 邀请说明
     */
    public static void getAgentIndexData(HttpCallback callback) {
        // 注意：当前后端不存在 Agent.indexData（会返回 404），这里直接复用已存在的 Agent.getCode
        // 该接口会返回 info[0].code / href / qr，用于邀请码与二维码展示
        HttpClient.getInstance().get("Agent.getCode", MainHttpConsts.AGENT_INDEX_DATA)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 领取用户邀请的奖励
     */
    public static void lingQuCoin(long id, HttpCallback callback) {
        HttpClient.getInstance().get("User.lingquCoin", MainHttpConsts.LING_QU_COIN)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("id", id)
                .execute(callback);
    }

    /**
     * 获取提现账户列表
     */
    public static void getCashAccountList(HttpCallback callback) {
        HttpClient.getInstance().get("User.GetUserAccountList", MainHttpConsts.GET_USER_ACCOUNT_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }


    /**
     * 添加 提现账户
     */
    public static void addCashAccount(
            int type,
            String account,
            String name,
            String cert,
            String bank,
            String bank_code,
            HttpCallback callback
    ) {
        HttpClient.getInstance().get("User.SetUserAccount", MainHttpConsts.ADD_CASH_ACCOUNT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("type", type)
                .params("account", account)
                .params("name", name)
                .params("cert", cert)
                .params("account_bank", bank)
                .params("bank_code", bank_code)
                .execute(callback);
    }

    /**
     * 删除 提现账户
     */
    public static void deleteCashAccount(String accountId, HttpCallback callback) {
        HttpClient.getInstance().get("User.delUserAccount", MainHttpConsts.DEL_CASH_ACCOUNT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("id", accountId)
                .execute(callback);
    }

    /**
     * 手续费点数 查询
     */
    public static void commissionPoint(HttpCallback callback) {
        HttpClient.getInstance().get("user.drawSxf", "user.drawSxf")
                .execute(callback);
    }

    /**
     * 提现
     */
    public static void doCash(
            String votes,
            String accountId,
            int resource,
            String password,
            HttpCallback callback
    ) {
        HttpClient.getInstance().get("User.setCash", MainHttpConsts.DO_CASH)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("cashvote", votes)//提现的票数
                .params("accountid", accountId)//账号ID
                .params("resource", resource)//type 0是云票  1是钻石
                .params("pass", password)
                .execute(callback);
    }


    /**
     * 分类直播
     */
    public static void getClassLive(int classId, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Home.getClassLive", MainHttpConsts.GET_CLASS_LIVE)
                .params("liveclassid", classId)
                .params("p", p)
                .execute(callback);
    }


    /**
     * 获取语音直播列表
     */
    public static void getVoiceRoomList(int p, HttpCallback callback) {
        HttpClient.getInstance().get("Home.getVoiceLiveList", MainHttpConsts.GET_VOICE_ROOM_LIST)
                .params("p", p)
                .execute(callback);
    }


    /**
     * 获取推荐直播列表
     */
    public static void getRecommendLive(int p, HttpCallback callback) {
        HttpClient.getInstance().get("Home.getRecommendLive", MainHttpConsts.GET_RECOMMEND_LIVE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("p", p)
                .execute(callback);
    }

    /**
     * 获取自己收到的主播印象列表
     */
    public static void getMyImpress(HttpCallback callback) {
        HttpClient.getInstance().get("User.GetMyLabel", MainHttpConsts.GET_MY_IMPRESS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 用于用户首次登录推荐
     */
    public static void getRecommend(HttpCallback callback) {
        HttpClient.getInstance().get("Home.getRecommend", MainHttpConsts.GET_RECOMMEND)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .execute(callback);
    }


    /**
     * 用于用户首次登录推荐,关注主播
     */
    public static void recommendFollow(String touid, HttpCallback callback) {
        HttpClient.getInstance().get("Home.attentRecommend", MainHttpConsts.RECOMMEND_FOLLOW)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("touid", touid)
                .execute(callback);
    }

    /**
     * 获取验证码接口 注册用
     */
    public static void getRegisterCode(String mobile, String countrycode, HttpCallback callback) {
        String sign = MD5Util.getMD5("mobile=" + mobile + "&" + CommonHttpUtil.SALT);
        HttpClient.getInstance().get("Login.getCode", MainHttpConsts.GET_REGISTER_CODE)
                .params("mobile", mobile)
                .params("country_code", countrycode)
                .params("sign", sign)
                .execute(callback);
    }

    /**
     * 手机注册接口
     */
    public static void register(
            String user_login,
            String pass,
            String pass2,
            String code,
            String countrycode,
            HttpCallback callback
    ) {
        HttpClient.getInstance().get("Login.userReg", MainHttpConsts.REGISTER)
                .params("UDID", CommonAppConfig.getInstance().getDeviceId())
                .params("client_version", CommonAppConfig.getInstance().getVersion())
                .params("user_login", user_login)
                .params("user_pass", pass)
                .params("user_pass2", pass2)
                .params("code", code)
                .params("country_code", countrycode)
                .params("source", DEVICE)
                .params("source_info", Build.MODEL)
                .execute(callback);
    }

    /**
     * 找回密码
     */
    public static void findPwd(String user_login, String pass, String pass2, String code, String countrycode, HttpCallback callback) {
        HttpClient.getInstance().get("Login.userFindPass", MainHttpConsts.FIND_PWD)
                .params("user_login", user_login)
                .params("user_pass", pass)
                .params("user_pass2", pass2)
                .params("code", code)
                .params("country_code", countrycode)
                .execute(callback);
    }


    /**
     * 重置密码
     */
    public static void modifyPwd(String oldpass, String pass, String pass2, HttpCallback callback) {
        HttpClient.getInstance().get("User.updatePass", MainHttpConsts.MODIFY_PWD)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("oldpass", oldpass)
                .params("pass", pass)
                .params("pass2", pass2)
                .execute(callback);
    }


    /**
     * 获取验证码接口 找回密码用
     */
    public static void getFindPwdCode(String mobile, String countrycode, HttpCallback callback) {
        String sign = MD5Util.getMD5("mobile=" + mobile + "&" + CommonHttpUtil.SALT);
        HttpClient.getInstance().get("Login.getForgetCode", MainHttpConsts.GET_FIND_PWD_CODE)
                .params("mobile", mobile)
                .params("country_code", countrycode)
                .params("sign", sign)
                .execute(callback);
    }


    /**
     * 三级分销页面 获取二维码
     */
    public static void getQrCode(HttpCallback callback) {
        HttpClient.getInstance().get("Agent.getCode", MainHttpConsts.GET_QR_CODE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 获取店铺信息
     */

    public static void getShop(int p, String touid, HttpCallback callback) {
        HttpClient.getInstance().get("Shop.GetShop", MainHttpConsts.GET_SHOP)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .params("touid", touid)
                .execute(callback);
    }

    /**
     * 获取不含有推荐商品的店铺信息
     */

    public static void getShopInfo(String touid, HttpCallback callback) {
        HttpClient.getInstance().get("Shop.getShopInfo", MainHttpConsts.GET_SHOP_INFO)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("touid", touid)
                .execute(callback);
    }


    /**
     * 发布商品
     */

    public static void setGoods(int type, GoodsBean goodsBean, HttpCallback callback) {
        HttpClient.getInstance().get("Shop.SetGoods", MainHttpConsts.SET_GOODS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("type", type)
                .params("name", goodsBean.getName())
                .params("href", goodsBean.getLink())
                .params("thumb", goodsBean.getThumb())
//                .params("old_price", goodsBean.getPriceOrigin())
                .params("price", goodsBean.getPriceNow())
                .params("des", goodsBean.getDes())
                .execute(callback);
    }

    /**
     * 获取推荐商品列表
     */

    public static void getRecommentGoods(String touid, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Shop.GetRecomment", MainHttpConsts.GET_RECOMMENT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("touid", touid)
                .params("p", p)
                .execute(callback);
    }


    /*用于上架/下架商品 状态，-1下架1上架*/
    public static void upGoodsStatus(String goodsid, int status, HttpCallback callback) {
        HttpClient.getInstance().get("Shop.UpStatus", MainHttpConsts.SHOP_UPSTATUS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("goodsid", goodsid)
                .params("status", status)
                .execute(callback);
    }

    /*删除商品*/
    public static void delGoods(String goodsid, HttpCallback callback) {
        HttpClient.getInstance().get("Shop.DelGoods", MainHttpConsts.SHOP_UPSTATUS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("goodsid", goodsid)
                .execute(callback);
    }


    /*获取小程序商品*/
    public static void getApplets(String goodsid, HttpCallback callback) {
        HttpClient.getInstance().get("Shop.GetApplets", MainHttpConsts.GET_APPLETS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("id", goodsid)
                .execute(callback);
    }


    /**
     * 发布动态
     *
     * @param activeType    动态类型：0：纯文字；1：文字+图片；2：文字+视频；3：文字+音频
     * @param text          文字内容
     * @param images        图片地址集合：每张图片地址之间用；号隔开
     * @param videoImage    视频封面
     * @param videoUrl      视频地址
     * @param address       详细地理位置
     * @param voiceUrl      语音地址
     * @param voiceDuration 语音时长
     * @param topicId       话题ID
     * @param callback
     */
    public static void activePublish(
            int activeType, String text, String images, String videoImage,
            String videoUrl, String address, String voiceUrl, int voiceDuration, String topicId, String goodsId,
            HttpCallback callback) {
        CommonAppConfig appConfig = CommonAppConfig.getInstance();
        String uid = appConfig.getUid();
        String sign = MD5Util.getMD5(StringUtil.contact("type=", String.valueOf(activeType), "&uid=", uid, "&", CommonHttpUtil.SALT));
        HttpClient.getInstance().get("Dynamic.setDynamic", MainHttpConsts.ACTIVE_PUBLISH)
                .params("uid", uid)
                .params("token", appConfig.getToken())
                .params("lat", appConfig.getLat())
                .params("lng", appConfig.getLng())
                .params("city", appConfig.getCity())
                .params("type", activeType)
                .params("title", text)
                .params("thumb", images)
                .params("video_thumb", videoImage)
                .params("href", videoUrl)
                .params("address", address)
                .params("voice", voiceUrl)
                .params("length", voiceDuration)
                .params("labelid", topicId)
                .params("goodsid", goodsId)
                .params("sign", sign)
                .execute(callback);
    }


    /**
     * 获取个人中心的动态
     */
    public static void getActiveHome(String touid, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.getHomeDynamic", MainHttpConsts.GET_HOME_ACTIVE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("touid", touid)
                .params("p", p)
                .execute(callback);
    }


    /**
     * 获取首页推荐的动态
     */
    public static void getActiveRecommend(int p, HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.getRecommendDynamics", MainHttpConsts.GET_ACTIVE_RECOMMEND)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .execute(callback);
    }


    /**
     * 获取首页关注的动态
     */
    public static void getActiveFollow(int p, HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.getAttentionDynamic", MainHttpConsts.GET_ACTIVE_FOLLOW)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .execute(callback);
    }


    /**
     * 获取首页最新的动态
     */
    public static void getActiveNewest(int p, HttpCallback callback) {
        CommonAppConfig appConfig = CommonAppConfig.getInstance();
        HttpClient.getInstance().get("Dynamic.getNewDynamic", MainHttpConsts.GET_ACTIVE_NEWEST)
                .params("uid", appConfig.getUid())
                .params("token", appConfig.getToken())
                .params("lng", appConfig.getLng())
                .params("lat", appConfig.getLat())
                .params("p", p)
                .execute(callback);
    }


    /**
     * 点赞动态
     */
    public static void activeAddLike(String activeId, HttpCallback callback) {
        String uid = CommonAppConfig.getInstance().getUid();
        String sign = MD5Util.getMD5(StringUtil.contact("dynamicid=", activeId, "&uid=", uid, "&", CommonHttpUtil.SALT));
        HttpClient.getInstance().get("Dynamic.addLike", MainHttpConsts.ACTIVE_ADD_LIKE)
                .params("uid", uid)
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("dynamicid", activeId)
                .params("sign", sign)
                .execute(callback);
    }


    /**
     * 获取举报动态内容列表
     */
    public static void getActiveReportList(HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.getReportlist", MainHttpConsts.GET_ACTIVE_REPORT_LIST)
                .execute(callback);
    }


    /**
     * 举报动态
     */
    public static void activeReport(String activeId, String content, HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.report", MainHttpConsts.ACTIVE_REPORT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("dynamicid", activeId)
                .params("content", content)
                .execute(callback);
    }


    /**
     * 删除动态
     */
    public static void activeDelete(String activeId, HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.del", MainHttpConsts.ACTIVE_DELETE)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("dynamicid", activeId)
                .execute(callback);
    }


    /**
     * 评论动态
     *
     * @param activeId  动态ID
     * @param toUid     回复的评论UID
     * @param commentId 回复的评论commentid
     * @param parentId  回复的评论ID
     * @param content   内容
     * @param callback
     */
    public static void activeComment(String activeId, String toUid, String commentId, String parentId, String content, HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.setComment", MainHttpConsts.ACTIVE_COMMENT)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("dynamicid", activeId)
                .params("touid", toUid)
                .params("commentid", commentId)
                .params("parentid", parentId)
                .params("content", content)
                .params("type", 0)//0：文字；1：语音
                .params("voice", "")//语音Url
                .params("length", "")//语音时长
                .execute(callback);
    }


    /**
     * 获取动态评论列表
     */
    public static void getActiveComments(String activeId, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.getComments", MainHttpConsts.GET_ACTIVE_COMMENTS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("dynamicid", activeId)
                .params("p", p)
                .execute(callback);
    }


    /**
     * 动态评论点赞
     */
    public static void setActiveCommentLike(String commentId, HttpCallback callback) {
        String uid = CommonAppConfig.getInstance().getUid();
        String sign = MD5Util.getMD5(StringUtil.contact("commentid=", commentId, "&uid=", uid, "&", CommonHttpUtil.SALT));
        HttpClient.getInstance().get("Dynamic.addCommentLike", MainHttpConsts.SET_ACTIVE_COMMENT_LIKE)
                .params("uid", uid)
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("commentid", commentId)
                .params("sign", sign)
                .execute(callback);
    }


    /**
     * 获取动态评论回复
     */
    public static void getActiveCommentReply(String commentid, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.getReplys", MainHttpConsts.GET_ACTIVE_COMMENT_REPLY)
                .params("commentid", commentid)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .execute(callback);
    }


    /**
     * 删除评论
     */
    public static void deleteComment(String dynamicid, String commentid, String commentUid, HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.delComments", MainHttpConsts.DELETE_COMMENT)
                .params("dynamicid", dynamicid)
                .params("commentid", commentid)
                .params("commentuid", commentUid)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }


    /**
     * 获取首页商品列表
     */
    public static void getHomeGoodsList(int p, HttpCallback callback) {
        HttpClient.getInstance().get("Home.getShopList", MainHttpConsts.GET_HOME_GOODS_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .execute(callback);
    }


    /**
     * 获取首页三级分类
     */
    public static void getShopThreeClass(String classId, HttpCallback callback) {
        HttpClient.getInstance().get("Home.getShopThreeClass", MainHttpConsts.GET_SHOP_THREE_CLASS)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("shopclassid", classId)
                .execute(callback);
    }


    /**
     * 获取三级分类下的商品列表
     */
    public static void getShopClassList(String classId, String saleSort, String priceSort, int isNew, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Home.getShopClassList", MainHttpConsts.GET_SHOP_CLASS_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("shopclassid", classId)
                .params("sell", saleSort)
                .params("price", priceSort)
                .params("isnew", isNew)
                .params("p", p)
                .execute(callback);
    }


    /**
     * 搜索商品列表
     */
    public static void searchGoodsList(String key, String saleSort, String priceSort, int isNew, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Home.searchShop", MainHttpConsts.SEARCH_GOODS_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("key", key)
                .params("sell", saleSort)
                .params("price", priceSort)
                .params("isnew", isNew)
                .params("p", p)
                .execute(callback);
    }

    /**
     * 获取首页动态模块展示前10个热门话题
     */
    public static void getActiveHotTopic(HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.getHotDynamicLabels", MainHttpConsts.GET_ACTIVE_HOT_TOPIC)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }


    /**
     * 获取动态全部话题
     */
    public static void getActiveAllTopic(int p, HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.getDynamicLabels", MainHttpConsts.GET_ACTIVE_ALL_TOPIC)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .execute(callback);
    }


    /**
     * 获取某个话题下的动态列表
     */
    public static void getTopicActiveList(String topicId, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.getLabelDynamic", MainHttpConsts.GET_TOPIC_ACTIVE_LIST)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("labelid", topicId)
                .params("p", p)
                .execute(callback);
    }


    /**
     * 动态搜索话题
     */
    public static void searchActiveTopic(String key, int p, HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.searchLabels", MainHttpConsts.SEARCH_ACTIVE_TOPIC)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("key", key)
                .params("p", p)
                .execute(callback);
    }

    /**
     * 获取动态推荐话题
     */
    public static void getActiveRecomTopic(HttpCallback callback) {
        HttpClient.getInstance().get("Dynamic.searchHotLabels", MainHttpConsts.GET_ACTIVE_RECOM_TOPIC)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }


    /**
     * 提交认证信息
     */
    public static void setAuth(String name,
                               String phone,
                               String cardNo,
                               String imgFrontUrl,
                               String imgBackUrl,
                               String imgFrontHandUrl,
                               HttpCallback callback) {
        HttpClient.getInstance().get("Auth.setAuth", MainHttpConsts.SET_AUTH)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("real_name", name)
                .params("mobile", phone)
                .params("cer_no", cardNo)
                .params("front_view", imgFrontUrl)
                .params("back_view", imgBackUrl)
                .params("handset_view", imgFrontHandUrl)
                .execute(callback);
    }

    /**
     * 获取认证信息（用于判断是否已认证/审核中/失败）
     */
    public static void getAuth(HttpCallback callback) {
        HttpClient.getInstance().get("Auth.getAuth", MainHttpConsts.GET_AUTH)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }


    /**
     * 创建家族（新加）
     *
     * @param familyName   家族名称
     * @param userName     用户姓名
     * @param cardNo       身份证号
     * @param chou         家族抽成比例
     * @param familyDes    家族简介
     * @param imgFrontUrl  身份证正面照
     * @param imgBackUrl   身份证背面照
     * @param imgFamilyUrl 家族图标
     */
    public static void createFamily(String familyName,
                                    String userName,
                                    String cardNo,
                                    String chou,
                                    String familyDes,
                                    String imgFrontUrl,
                                    String imgBackUrl,
                                    String imgFamilyUrl,
                                    HttpCallback callback) {
        HttpClient.getInstance().get("Family.createFamily", MainHttpConsts.SET_AUTH)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("familyname", familyName)
                .params("username", userName)
                .params("cardno", cardNo)
                .params("divide_family", chou)
                .params("briefing", familyDes)
                .params("apply_pos", imgFrontUrl)
                .params("apply_side", imgBackUrl)
                .params("apply_map", imgFamilyUrl)
                .execute(callback);
    }


    /**
     * 获取用户是否开启青少年模式
     */
    public static void checkTeenager(HttpCallback callback) {
        HttpClient.getInstance().get("User.checkTeenager", MainHttpConsts.CHECK_TEENAGER)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 开启青少年模式
     */
    public static void openTeenager(String password, int type, HttpCallback callback) {
        HttpClient.getInstance().get("User.setTeenagerPassword", MainHttpConsts.OPEN_TEENAGER)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("password", password)
                .params("type", type)
                .execute(callback);
    }

    /**
     * 关闭青少年模式
     */
    public static void closeTeenager(String password, HttpCallback callback) {
        HttpClient.getInstance().get("User.closeTeenager", MainHttpConsts.CLOSE_TEENAGER)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("password", password)
                .execute(callback);
    }


    /**
     * 修改青少年模式密码
     */
    public static void modifyTeenagerPwd(String oldpassword, String password, HttpCallback callback) {
        HttpClient.getInstance().get("User.updateTeenagerPassword", MainHttpConsts.MODIFY_TEENAGER_PWD)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("oldpassword", oldpassword)
                .params("password", password)
                .execute(callback);
    }


    /**
     * 消耗青少年模式下App的使用时间
     */
    public static void changeTeenagerTime(HttpCallback callback) {
        HttpClient.getInstance().get("User.addTeenagerTime", MainHttpConsts.CHANGE_TEENAGER_TIME)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 用户设置直播小窗
     */
    public static void setLiveWindow(HttpCallback callback) {
        HttpClient.getInstance().get("User.setLiveWindow", MainHttpConsts.SET_LIVE_WINDOW)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 新增/修改提现密码
     */
    public static void updateTXPass(
            String oldPassword,
            String newPassword,
            String confirmNewPassword,
            HttpCallback callback
    ) {
        HttpClient.getInstance().get("User.updateTXPass", MainHttpConsts.UPDATE_TXPASSWORD)
                .params("oldpass", oldPassword)
                .params("pass", newPassword)
                .params("pass2", confirmNewPassword)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 获取企业列表
     */
    public static void getCompanyList(String name, HttpCallback callback) {
        HttpClient.getInstance().get("Home.getCompany", MainHttpConsts.HOME_GETCOMPANY)
                .params("name", name)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .execute(callback);
    }

    /**
     * 获取feedBackList
     *
     *
     */
    public static void getFeedbackRecords( int p, HttpCallback callback) {
        HttpClient.getInstance().get("Feedback.Feedback_log", MainHttpConsts.GET_FEEDBACK)
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("p", p)
                .execute(callback);

    }

}






