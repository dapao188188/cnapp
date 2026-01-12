package com.yunbao.main.http;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.http.HttpClient;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.http.StringHttpCallback;
import com.yunbao.common.utils.LanguageUtil;

public class FamilyHttpUtil {

    private static final String PATH_INDEX_DATA = "/appapi/Family/indexdata";
    private static final String PATH_ATTENDED_ADD = "/appapi/Family/attended_add";

    public static void getIndexData(int page, HttpCallback callback) {
        HttpClient.getInstance()
                .get(PATH_INDEX_DATA, "Family_INDEX_DATA")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("language", LanguageUtil.getInstance().getLanguage())
                .params("page", String.valueOf(page))
                .execute(callback);
    }

    public static void attendedAdd(int familyId, StringHttpCallback callback) {
        HttpClient.getInstance()
                .getString(CommonAppConfig.HOST + PATH_ATTENDED_ADD, "Family_ATTENDED_ADD")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("token", CommonAppConfig.getInstance().getToken())
                .params("language", LanguageUtil.getInstance().getLanguage())
                .params("familyid", String.valueOf(familyId))
                .execute(callback);
    }
}


