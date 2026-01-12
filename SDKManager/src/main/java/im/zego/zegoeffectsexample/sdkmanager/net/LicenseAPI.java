package im.zego.zegoeffectsexample.sdkmanager.net;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.jetbrains.annotations.NotNull;

import im.zego.zegoeffectsexample.sdkmanager.SDKManager;
import im.zego.zegoeffectsexample.sdkmanager.ZegoLicense;

public class LicenseAPI {

    private static final String TAG = "LicenseAPI";
    private static final String PREFS = "zego_effects_license_cache";
    private static final String KEY_LICENSE = "license";
    private static final String KEY_SAVED_AT = "saved_at_ms";

    public static void getLicense(Context context, @NotNull final IGetLicenseCallback callback) {
        final Context app = context.getApplicationContext();

        // 0) 优先使用内置固定 License（不依赖网络/不依赖系统时间）
        try {
            if (ZegoLicense.hasFixedLicense()) {
                String fixed = ZegoLicense.getFixedLicense();
                if (fixed != null && !fixed.isEmpty()) {
                    Log.d(TAG, "使用内置固定 License，len=" + fixed.length());
                    // 同时写入缓存，方便后续逻辑统一走缓存
                    try {
                        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                .edit()
                                .putString(KEY_LICENSE, fixed)
                                .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                                .apply();
                    } catch (Throwable ignore) {
                    }
                    License l = new License();
                    l.setLicense(fixed);
                    callback.onGetLicense(0, "fixed", l);
                    return;
                }
            }
        } catch (Throwable ignore) {
        }

        // 1) 优先使用本地缓存（避免“时间改回后在线鉴权失败→美颜无效果”）
        try {
            SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String cached = sp.getString(KEY_LICENSE, "");
            if (cached != null && !cached.isEmpty()) {
                Log.d(TAG, "使用缓存 License，len=" + cached.length());
                License l = new License();
                l.setLicense(cached);
                callback.onGetLicense(0, "cached", l);
                return;
            }
        } catch (Throwable ignore) {
        }

        // 2) 在线获取
        String authInfo = SDKManager.getAuthInfo(app);
        Log.d(TAG, "获取 License（在线鉴权）");
        getLicense(authInfo, new IGetLicenseCallback() {
            @Override
            public void onGetLicense(int code, String message, License license) {
                // 成功后缓存（不打印原文）
                if (code == 0 && license != null && license.getLicense() != null && !license.getLicense().isEmpty()) {
                    try {
                        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                .edit()
                                .putString(KEY_LICENSE, license.getLicense())
                                .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                                .apply();
                    } catch (Throwable ignore) {
                    }
                }
                if (callback != null) {
                    callback.onGetLicense(code, message, license);
                }
            }
        });
    }

    public static void getLicense(String authInfo, @NotNull final IGetLicenseCallback callback) {
        String url = ZegoLicense.getURL(authInfo);
        // 安全：不要把 AuthInfo 打到日志
        Log.d(TAG, "请求 License URL: (AuthInfo redacted)");
        
        APIBase.asyncGet(url, License.class, new IAsyncGetCallback<License>() {
            @Override
            public void onResponse(int code, @NotNull String message, License responseJsonBean) {
                int licLen = 0;
                try {
                    if (responseJsonBean != null && responseJsonBean.getLicense() != null) {
                        licLen = responseJsonBean.getLicense().length();
                    }
                } catch (Throwable ignore) {
                }
                Log.d(TAG, "License 响应: code=" + code + ", message=" + message + ", licenseLen=" + licLen);
                
                if (callback != null) {
                    callback.onGetLicense(code, message, responseJsonBean);
                }
            }
        });
    }

}
