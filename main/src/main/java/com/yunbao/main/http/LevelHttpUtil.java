package com.yunbao.main.http;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.http.HttpClient;
import com.yunbao.common.http.StringHttpCallback;
import com.yunbao.common.utils.LanguageUtil;

/**
 * 等级页（H5同源 ThinkPHP）接口封装
 * 返回格式：{"code":0,"info":{...},"msg":""}
 */
public class LevelHttpUtil {

    private static final String PATH_INDEX_DATA = "/appapi/level/indexdata";

    public static void getIndexData(StringHttpCallback callback) {
        HttpClient.getInstance()
                .getString(CommonAppConfig.HOST + PATH_INDEX_DATA, "Level_INDEX_DATA")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("language", LanguageUtil.getInstance().getLanguage())
                .execute(callback);
    }
}


