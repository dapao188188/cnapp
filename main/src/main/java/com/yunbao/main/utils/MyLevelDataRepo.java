package com.yunbao.main.utils;

import android.text.TextUtils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.http.StringHttpCallback;
import com.yunbao.main.bean.MyLevelIndexData;
import com.yunbao.main.http.LevelHttpUtil;

import java.util.ArrayList;
import java.util.List;

public class MyLevelDataRepo {

    public interface Callback {
        void onResult(MyLevelIndexData data);
    }

    private static MyLevelIndexData sData;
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
        LevelHttpUtil.getIndexData(new StringHttpCallback() {
            @Override
            public void onSuccess(String responseStr) {
                sLoading = false;
                MyLevelIndexData data = parse(responseStr);
                sData = data;
                for (Callback w : new ArrayList<>(sWaiters)) {
                    if (w != null) w.onResult(data);
                }
                sWaiters.clear();
            }

            @Override
            public void onError(Throwable e) {
                sLoading = false;
                ToastUtil.show(com.yunbao.common.R.string.load_failure);
                for (Callback w : new ArrayList<>(sWaiters)) {
                    if (w != null) w.onResult(null);
                }
                sWaiters.clear();
            }
        });
    }

    private static MyLevelIndexData parse(String raw) {
        if (TextUtils.isEmpty(raw)) return null;
        try {
            JSONObject root = JSON.parseObject(raw);
            int code = root.getIntValue("code");
            String msg = root.getString("msg");
            if (code == 700) {
                RouteUtil.forwardLoginInvalid(msg);
                return null;
            }
            if (code != 0) {
                if (!TextUtils.isEmpty(msg)) {
                    ToastUtil.show(msg);
                }
                return null;
            }
            JSONObject info = root.getJSONObject("info");
            if (info == null) return null;

            MyLevelIndexData data = new MyLevelIndexData();
            JSONObject userinfo = info.getJSONObject("userinfo");
            if (userinfo != null) {
                data.avatar = userinfo.getString("avatar");
                data.userTotal = userinfo.getLongValue("consumption");
                data.anchorTotal = userinfo.getLongValue("votestotal");
            }
            JSONObject user = info.getJSONObject("user");
            if (user != null) {
                JSONObject levelinfo = user.getJSONObject("levelinfo");
                if (levelinfo != null) {
                    data.userLevelId = levelinfo.getIntValue("levelid");
                }
                data.userProgress = clampPercent(user.getIntValue("baifen"));
                data.userDiff = user.getLongValue("cha");
                data.userMax = !"1".equals(user.getString("type"));
            }
            JSONObject anchor = info.getJSONObject("anchor");
            if (anchor != null) {
                JSONObject levelinfo = anchor.getJSONObject("levelinfo");
                if (levelinfo != null) {
                    data.anchorLevelId = levelinfo.getIntValue("levelid");
                }
                data.anchorProgress = clampPercent(anchor.getIntValue("baifen"));
                data.anchorDiff = anchor.getLongValue("cha");
                data.anchorMax = !"1".equals(anchor.getString("type"));
            }
            return data;
        } catch (Exception e) {
            return null;
        }
    }

    private static int clampPercent(int p) {
        if (p < 0) return 0;
        if (p > 100) return 100;
        return p;
    }
}


