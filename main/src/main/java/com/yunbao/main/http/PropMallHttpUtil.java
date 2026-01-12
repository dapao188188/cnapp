package com.yunbao.main.http;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.http.HttpClient;
import com.yunbao.common.http.StringHttpCallback;
import com.yunbao.common.utils.LanguageUtil;

/**
 * 道具商城（会员/靓号/坐骑）H5 同源接口封装
 * 注意：这些接口返回的是 {"code":...,"msg":...,"info":...}，不是标准 appapi ret/data 包装，
 * 所以这里统一用 StringHttpCallback 由调用方解析。
 */
public class PropMallHttpUtil {

    private static final String PATH_INDEX_DATA = "/appapi/mall/indexdata";
    private static final String PATH_BUY_VIP = "/appapi/mall/buyvip";
    private static final String PATH_GET_LIANG_MORE = "/appapi/mall/getliangmore";
    private static final String PATH_BUY_LIANG = "/appapi/mall/buyliang";
    private static final String PATH_BUY_CAR = "/appapi/mall/buycar";

    private static String buildUrl(String path) {
        return CommonAppConfig.HOST + path;
    }

    public static void getIndexData(StringHttpCallback callback) {
        HttpClient.getInstance()
                .getString(buildUrl(PATH_INDEX_DATA), "PropMall_INDEX_DATA")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("language", LanguageUtil.getInstance().getLanguage())
                .execute(callback);
    }

    /**
     * @param vipId vip 表 id
     * @param type 0余额(coin) 1积分(score)
     */
    public static void buyVip(int vipId, int type, StringHttpCallback callback) {
        HttpClient.getInstance()
                .getString(buildUrl(PATH_BUY_VIP), "PropMall_BUY_VIP")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("vipid", vipId)
                .params("type", type)
                .params("language", LanguageUtil.getInstance().getLanguage())
                .execute(callback);
    }

    public static void getLiangMore(int page, StringHttpCallback callback) {
        HttpClient.getInstance()
                .getString(buildUrl(PATH_GET_LIANG_MORE), "PropMall_GET_LIANG_MORE")
                .params("p", page)
                .params("language", LanguageUtil.getInstance().getLanguage())
                .execute(callback);
    }

    /**
     * @param liangId liang 表 id
     * @param type 0余额(coin) 1积分(score)
     */
    public static void buyLiang(int liangId, int type, StringHttpCallback callback) {
        HttpClient.getInstance()
                .getString(buildUrl(PATH_BUY_LIANG), "PropMall_BUY_LIANG")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liangid", liangId)
                .params("type", type)
                .params("language", LanguageUtil.getInstance().getLanguage())
                .execute(callback);
    }

    /**
     * @param carId car 表 id
     * @param type 0余额(coin) 1积分(score)
     */
    public static void buyCar(int carId, int type, StringHttpCallback callback) {
        HttpClient.getInstance()
                .getString(buildUrl(PATH_BUY_CAR), "PropMall_BUY_CAR")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("carid", carId)
                .params("type", type)
                .params("language", LanguageUtil.getInstance().getLanguage())
                .execute(callback);
    }
}


