package com.yunbao.main.utils;

import android.text.TextUtils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.main.bean.PropCarItemBean;
import com.yunbao.main.bean.PropLiangItemBean;
import com.yunbao.main.bean.PropMallIndexData;
import com.yunbao.main.bean.PropVipItemBean;
import com.yunbao.main.http.PropMallHttpUtil;
import com.yunbao.common.http.StringHttpCallback;

import java.util.ArrayList;
import java.util.List;

/**
 * 道具商城首页数据缓存（避免三个Tab重复请求）
 */
public class PropMallDataRepo {

    public interface Callback {
        void onResult(PropMallIndexData data);
    }

    private static PropMallIndexData sData;
    private static boolean sLoading;
    private static final List<Callback> sWaiters = new ArrayList<>();

    public static void clear() {
        sData = null;
        sLoading = false;
        sWaiters.clear();
    }

    public static void load(final Callback cb) {
        if (cb == null) return;
        if (sData != null) {
            cb.onResult(sData);
            return;
        }
        sWaiters.add(cb);
        if (sLoading) return;
        sLoading = true;
        PropMallHttpUtil.getIndexData(new StringHttpCallback() {
            @Override
            public void onSuccess(String responseStr) {
                sLoading = false;
                PropMallIndexData data = parseIndexData(responseStr);
                sData = data;
                for (Callback w : new ArrayList<>(sWaiters)) {
                    if (w != null) {
                        w.onResult(data);
                    }
                }
                sWaiters.clear();
            }

            @Override
            public void onError(Throwable e) {
                sLoading = false;
                ToastUtil.show(com.yunbao.common.R.string.load_failure);
                for (Callback w : new ArrayList<>(sWaiters)) {
                    if (w != null) {
                        w.onResult(null);
                    }
                }
                sWaiters.clear();
            }
        });
    }

    private static PropMallIndexData parseIndexData(String raw) {
        if (TextUtils.isEmpty(raw)) return null;
        try {
            JSONObject root = JSON.parseObject(raw);
            int code = root.getIntValue("code");
            String msg = root.getString("msg");
            if (code == 700) {
                // token 失效
                RouteUtil.forwardLoginInvalid(msg);
                return null;
            }
            if (code != 0) {
                ToastUtil.show(msg);
                return null;
            }
            JSONObject info = root.getJSONObject("info");
            if (info == null) return null;

            PropMallIndexData data = new PropMallIndexData();
            JSONObject user = info.getJSONObject("user");
            if (user != null) {
                data.userCoin = user.getLongValue("coin");
                data.userScore = user.getLongValue("score");
            }
            JSONObject config = info.getJSONObject("config");
            if (config != null) {
                data.nameCoin = config.getString("name_coin");
                data.nameScore = config.getString("name_score");
            }
            data.vipTxt = info.getString("vip_txt");
            JSONObject uservip = info.getJSONObject("uservip");
            if (uservip != null) {
                data.vipEndTimeText = uservip.getString("endtime");
            }

            JSONArray vipArr = info.getJSONArray("vip_list");
            if (vipArr != null) {
                data.vipList = JSON.parseArray(vipArr.toJSONString(), PropVipItemBean.class);
            }
            JSONArray liangArr = info.getJSONArray("liang_list");
            if (liangArr != null) {
                data.liangList = JSON.parseArray(liangArr.toJSONString(), PropLiangItemBean.class);
            }
            JSONArray carArr = info.getJSONArray("car_list");
            if (carArr != null) {
                data.carList = JSON.parseArray(carArr.toJSONString(), PropCarItemBean.class);
            }
            return data;
        } catch (Exception e) {
            return null;
        }
    }
}


