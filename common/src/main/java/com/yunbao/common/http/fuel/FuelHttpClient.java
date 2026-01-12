package com.yunbao.common.http.fuel;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.http.IHttpClient;
import com.yunbao.common.http.IHttpRequest;
import java.net.CookieHandler;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

/**
 * Created by cxf on 2018/9/17.
 */
public class FuelHttpClient implements IHttpClient {

    private final String mUrl;
    private CookieManager mCookieManager = null;
    //private final HashMap<String, FuelRequest> mMap;

    public FuelHttpClient() {
        mUrl = CommonAppConfig.HOST + "/appapi/";
        //mMap = new HashMap<>();
        enableCookie();
        HostnameVerifier ignoreHostnameVerifier = new HostnameVerifier() {
            public boolean verify(String hostname, SSLSession sslsession) {
                /*L.e("FuelHttpClient","hostnameVerifier----->" + hostname);
                if ("yinni.yyyybbbb.com".equals(hostname)
                        || "maps.googleapis.com".equals(hostname)
                        || "aip.baidubce.com".equals(hostname)
                        || "cdn-dev.foximediainternational.com".equals(hostname)
                        || "txplay.dev-foxizhibolian.xyz".equals(hostname)
                        || "mlvbdc.live.qcloud.com".equals(hostname)
                        || "license.vod2.myqcloud.com".equals(hostname)
                        || "inland-sdklog.trtc.tencent-cloud.com".equals(hostname)
                        || "events.my-imcloud.com".equals(hostname)
                        || "errnewlog.umeng.com".equals(hostname)
                        || "platform-lookaside.fbsbx.com".equals(hostname)
                        || "lh3.googleusercontent.com".equals(hostname)
                        || "ulogs.umengcloud.com".equals(hostname)
                        || "ulogs.umeng.com".equals(hostname)
                        || "sdkdc.live.qcloud.com".equals(hostname)
                        || "videoapi-sgp.im.qcloud.com".equals(hostname)
                ) {
                    return true;
                }
                return false;*/
                return true;
            }
        };
        HttpsURLConnection.setDefaultHostnameVerifier(ignoreHostnameVerifier);
        HttpsURLConnection.setDefaultSSLSocketFactory(createUnsafeSslSocketFactory());
    }

    /**
     * 替代 OkGo 的 HttpsUtils：信任所有证书（仅用于兼容历史环境 / 自签名证书）。
     * 注意：生产环境建议改为证书锁定或系统信任链校验。
     */
    private static SSLSocketFactory createUnsafeSslSocketFactory() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        @Override
                        public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) {
                        }

                        @Override
                        public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) {
                        }

                        @Override
                        public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                            return new java.security.cert.X509Certificate[0];
                        }
                    }
            };
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new SecureRandom());
            return sslContext.getSocketFactory();
        } catch (NoSuchAlgorithmException | KeyManagementException e) {
            throw new RuntimeException(e);
        }
    }

    public IHttpRequest get(String serviceName, String tag) {
        FuelRequest req = new FuelRequest(mUrl, FuelRequest.Method.GET, mCookieManager);
        req.setServiceName(serviceName);
//        if (!TextUtils.isEmpty(tag)) {
//            mMap.put(tag, req);
//        }
        return req;
    }

    public IHttpRequest post(String serviceName, String tag) {
        FuelRequest req = new FuelRequest(mUrl, FuelRequest.Method.POST, mCookieManager);
        req.setServiceName(serviceName);
//        if (!TextUtils.isEmpty(tag)) {
//            mMap.put(tag, req);
//        }
        return req;
    }

    @Override
    public IHttpRequest getString(String url, String tag) {
        FuelRequest req = new FuelRequest(url, FuelRequest.Method.GET, mCookieManager);
//        if (!TextUtils.isEmpty(tag)) {
//            mMap.put(tag, req);
//        }
        return req;
    }

    @Override
    public IHttpRequest postString(String url, String tag) {
        FuelRequest req = new FuelRequest(url, FuelRequest.Method.POST, mCookieManager);
        return req;
    }

    @Override
    public IHttpRequest getFile(String url, String tag) {
        FuelRequest req = new FuelRequest(url, FuelRequest.Method.GET, mCookieManager);
//        if (!TextUtils.isEmpty(tag)) {
//            mMap.put(tag, req);
//        }
        return req;
    }

    public void enableCookie() {
        if (mCookieManager == null) {
            // 必须把 CookieManager 传给 FuelRequest 才会带上 PHPSESSID
            // 使用持久化 CookieStore，避免进程重启后 session 丢失（测试注册/找回密码会依赖 session）
            PersistentCookieStore persistentCookieStore = new PersistentCookieStore(
                    CommonAppContext.getInstance()
            );
            mCookieManager = new CookieManager(persistentCookieStore, CookiePolicy.ACCEPT_ALL);
            CookieHandler.setDefault(mCookieManager);
        }
    }

    public void cancel(String tag) {
//        if (!TextUtils.isEmpty(tag)) {
//            FuelRequest req = mMap.get(tag);
//            if (req != null) {
//                req.cancel();
//                mMap.remove(tag);
//            }
//        }
    }

}
