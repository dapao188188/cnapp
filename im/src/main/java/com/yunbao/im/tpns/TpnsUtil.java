package com.yunbao.im.tpns;

import com.yunbao.common.utils.LogUtil;

/**
 * Created by http://www.yunbaokj.com on 2022/12/9.
 */
public class TpnsUtil {

    private static final String TAG = "TPNS(已移除)";

    public static void register(boolean isDebug) {
        // no-op：已移除腾讯 TPNS SDK
        LogUtil.e(TAG, "register skipped");
    }


//    public static void unRegister() {
//        XGPushManager.unregisterPush(CommonAppContext.getInstance(), new XGIOperateCallback() {
//            @Override
//            public void onSuccess(Object data, int i) {
//                L.e(TAG, "反注册成功");
//            }
//
//            @Override
//            public void onFail(Object data, int errCode, String msg) {
//                L.e(TAG, "反注册失败，错误码：" + errCode + ",错误信息：" + msg);
//            }
//        });
//    }

    /**
     * 绑定账号
     */
    public static void bindPushAccount() {
        // no-op
    }

    /**
     * 解绑账号
     */
    public static void clearPushAccount() {
        // no-op
    }

    public static void changeTag() {
        // no-op
    }

    public static void queryTags() {
        // no-op
    }
}
