package com.yunbao.main.utils;

import android.text.TextUtils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.http.StringHttpCallback;
import com.yunbao.main.bean.EquipmentIndexData;
import com.yunbao.main.http.EquipmentHttpUtil;

import java.util.ArrayList;
import java.util.List;

public class EquipmentDataRepo {

    public interface Callback {
        void onResult(EquipmentIndexData data);
    }

    private static EquipmentIndexData sData;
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
        EquipmentHttpUtil.getIndexData(new StringHttpCallback() {
            @Override
            public void onSuccess(String responseStr) {
                sLoading = false;
                EquipmentIndexData data = parse(responseStr);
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

    private static EquipmentIndexData parse(String raw) {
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
            return JSON.parseObject(info.toJSONString(), EquipmentIndexData.class);
        } catch (Exception e) {
            return null;
        }
    }
}


