package com.yunbao.main.http;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.http.HttpClient;
import com.yunbao.common.http.StringHttpCallback;
import com.yunbao.common.utils.LanguageUtil;

/**
 * 装备中心（靓号/坐骑）接口封装
 */
public class EquipmentHttpUtil {

    private static final String PATH_INDEX_DATA = "/appapi/equipment/indexdata";
    private static final String PATH_SET_LIANG = "/appapi/equipment/setliang";
    private static final String PATH_SET_CAR = "/appapi/equipment/setcar";

    public static void getIndexData(StringHttpCallback callback) {
        HttpClient.getInstance()
                .getString(CommonAppConfig.HOST + PATH_INDEX_DATA, "Equipment_INDEX_DATA")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("language", LanguageUtil.getInstance().getLanguage())
                .execute(callback);
    }

    public static void setLiang(int liangId, int currentState, StringHttpCallback callback) {
        HttpClient.getInstance()
                .getString(CommonAppConfig.HOST + PATH_SET_LIANG, "Equipment_SET_LIANG")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("liangid", String.valueOf(liangId))
                .params("state", String.valueOf(currentState))
                .params("language", LanguageUtil.getInstance().getLanguage())
                .execute(callback);
    }

    public static void setCar(int carId, int currentStatus, StringHttpCallback callback) {
        HttpClient.getInstance()
                .getString(CommonAppConfig.HOST + PATH_SET_CAR, "Equipment_SET_CAR")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("carid", String.valueOf(carId))
                .params("status", String.valueOf(currentStatus))
                .params("language", LanguageUtil.getInstance().getLanguage())
                .execute(callback);
    }
}


