package com.yunbao.main.utils;

import android.text.TextUtils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.main.bean.BannerBean;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 首页轮播解析工具：兼容后端字段名变更（slide/slides/banner/banners...）
 */
public class BannerParseUtil {

    private static final String[] KEYS = new String[]{
            "slide",
            "slides",
            "banner",
            "banners",
            "slide_list",
            "banner_list",
            "carousel",
            "carousels"
    };

    public static List<BannerBean> parse(JSONObject obj) {
        if (obj == null) return Collections.emptyList();

        List<BannerBean> list = parseDirect(obj);
        if (list == null || list.isEmpty()) {
            // 兼容部分接口把内容包在 data/info 里
            JSONObject dataObj = null;
            try {
                dataObj = obj.getJSONObject("data");
            } catch (Throwable ignore) {
            }
            if (dataObj != null) {
                list = parseDirect(dataObj);
            }
        }
        if (list == null || list.isEmpty()) {
            JSONArray infoArr = null;
            try {
                infoArr = obj.getJSONArray("info");
            } catch (Throwable ignore) {
            }
            if (infoArr != null && !infoArr.isEmpty()) {
                try {
                    JSONObject first = infoArr.getJSONObject(0);
                    if (first != null) {
                        list = parseDirect(first);
                    }
                } catch (Throwable ignore) {
                }
            }
        }

        if (list == null || list.isEmpty()) return Collections.emptyList();
        return filterEmpty(list);
    }

    private static List<BannerBean> parseDirect(JSONObject obj) {
        if (obj == null) return null;
        for (String k : KEYS) {
            if (TextUtils.isEmpty(k)) continue;

            // 1) 数组形式
            JSONArray arr = null;
            try {
                arr = obj.getJSONArray(k);
            } catch (Throwable ignore) {
            }
            if (arr != null && !arr.isEmpty()) {
                try {
                    return JSON.parseArray(arr.toJSONString(), BannerBean.class);
                } catch (Throwable ignore) {
                }
            }

            // 2) 字符串(JSON数组字符串)形式
            String s = null;
            try {
                s = obj.getString(k);
            } catch (Throwable ignore) {
            }
            if (!TextUtils.isEmpty(s)) {
                try {
                    return JSON.parseArray(s, BannerBean.class);
                } catch (Throwable ignore) {
                }
            }

            // 3) 对象包裹形式：{ slide: { list:[...] } } / { banner: { data:[...] } }
            JSONObject inner = null;
            try {
                inner = obj.getJSONObject(k);
            } catch (Throwable ignore) {
            }
            if (inner != null) {
                List<BannerBean> sub = null;
                try {
                    JSONArray a2 = inner.getJSONArray("list");
                    if (a2 != null && !a2.isEmpty()) {
                        sub = JSON.parseArray(a2.toJSONString(), BannerBean.class);
                    }
                } catch (Throwable ignore) {
                }
                if (sub == null || sub.isEmpty()) {
                    try {
                        JSONArray a3 = inner.getJSONArray("data");
                        if (a3 != null && !a3.isEmpty()) {
                            sub = JSON.parseArray(a3.toJSONString(), BannerBean.class);
                        }
                    } catch (Throwable ignore) {
                    }
                }
                if (sub != null && !sub.isEmpty()) {
                    return sub;
                }
            }
        }
        return null;
    }

    private static List<BannerBean> filterEmpty(List<BannerBean> list) {
        if (list == null || list.isEmpty()) return Collections.emptyList();
        List<BannerBean> out = new ArrayList<>();
        for (BannerBean b : list) {
            if (b == null) continue;
            if (TextUtils.isEmpty(b.getImageUrl())) continue;
            out.add(b);
        }
        return out;
    }
}


