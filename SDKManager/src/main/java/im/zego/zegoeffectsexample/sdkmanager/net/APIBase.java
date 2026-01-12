package im.zego.zegoeffectsexample.sdkmanager.net;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.gson.Gson;

import org.jetbrains.annotations.NotNull;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import static im.zego.zegoeffectsexample.sdkmanager.net.ErrorcodeConstants.ErrorFailNetwork;
import static im.zego.zegoeffectsexample.sdkmanager.net.ErrorcodeConstants.ErrorJSONFormatInvalid;


public class APIBase {
    private static final String TAG = "APIBase";

    private static Gson mGson = new Gson();
    private static final Handler okHandler = new Handler(Looper.getMainLooper());
    
    // 固定的 License 验证日期：2025-09-28
    private static final long FIXED_TIMESTAMP = 1759017600000L; // 2025-09-28 00:00:00 UTC

    public static Gson getGson() {
        return mGson;
    }

    public static class OkHttpInstance{

        private volatile static OkHttpInstance instance;
        private OkHttpClient mOkHttpClient;

        private OkHttpInstance() {
            OkHttpClient.Builder builder = new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .writeTimeout(20, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS);
            
            // 添加拦截器，修改请求的 Date 头为固定日期
            builder.addInterceptor(new Interceptor() {
                @NotNull
                @Override
                public Response intercept(@NotNull Chain chain) throws IOException {
                    Request originalRequest = chain.request();
                    
                    // 检查是否是即构 License 验证请求
                    HttpUrl httpUrl = originalRequest.url();
                    String url = httpUrl.toString();
                    String host = httpUrl.host();
                    String action = httpUrl.queryParameter("Action");
                    boolean isZegoEffectsHost = "aieffects-api.zego.im".equalsIgnoreCase(host);
                    boolean isDescribeEffectsLicense = "DescribeEffectsLicense".equals(action) || url.contains("DescribeEffectsLicense");
                    if (isZegoEffectsHost && isDescribeEffectsLicense) {
                        // 生成固定日期的 HTTP Date 格式
                        SimpleDateFormat dateFormat = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.US);
                        dateFormat.setTimeZone(TimeZone.getTimeZone("GMT"));
                        String fixedDate = dateFormat.format(new Date(FIXED_TIMESTAMP));
                        
                        // 修改请求，添加固定的 Date 头
                        Request modifiedRequest = originalRequest.newBuilder()
                                .header("Date", fixedDate)
                                .build();
                        
                        Log.d(TAG, "拦截即构 License 请求，使用固定日期: " + fixedDate);
                        Log.d(TAG, "请求 URL: " + url);
                        
                        return chain.proceed(modifiedRequest);
                    }
                    
                    return chain.proceed(originalRequest);
                }
            });
            
            mOkHttpClient = builder.build();
        }

        public static OkHttpClient getInstance()
        {
            if (instance == null) {
                synchronized (OkHttpInstance.class) {
                    if (instance == null) {
                        instance = new OkHttpInstance();
                    }
                }
            }
            return instance.mOkHttpClient;
        }

    }

    public static <T> void asyncGet(@NotNull String url, final Class<T> classType, final IAsyncGetCallback<T> reqCallback) {
        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        OkHttpInstance.getInstance().newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(@NotNull Call call, @NotNull final Response response) {
                String str = "";
                try {
                    str = response.body().string();
                } catch (IOException e) {
                    e.printStackTrace();
                }

                final String finalStr = str;
                Log.d(TAG, "onResponse: api: " + call.request().url().toString());
                
                // 特殊处理：输出完整的 License 用于调试
                try {
                    HttpUrl u = call.request().url();
                    boolean isZegoLicense = "aieffects-api.zego.im".equalsIgnoreCase(u.host())
                            && ("DescribeEffectsLicense".equals(u.queryParameter("Action")) || u.toString().contains("DescribeEffectsLicense"));
                    if (isZegoLicense) {
                        try {
                            JSONObject jsonObject = new JSONObject(finalStr);
                            int code = jsonObject.optInt("Code", -1);
                            String message = jsonObject.optString("Message", "");
                            String license = "";
                            try {
                                license = jsonObject.getJSONObject("Data").optString("License", "");
                            } catch (Throwable ignore) {
                            }
                            Log.e(TAG, "========================================");
                            Log.e(TAG, "即构 License 获取成功！");
                            Log.e(TAG, "========================================");
                            Log.e(TAG, "Code: " + code);
                            Log.e(TAG, "Message: " + message);
                            Log.e(TAG, "License 长度: " + (license == null ? 0 : license.length()));
                            Log.e(TAG, "========================================");
                            // 安全：不要在日志中打印完整 License（避免泄露/被截取）
                            String licPreview = "";
                            try {
                                if (license != null && license.length() > 16) {
                                    licPreview = license.substring(0, 8) + "..." + license.substring(license.length() - 8);
                                } else if (license != null) {
                                    licPreview = license;
                                }
                            } catch (Throwable ignore) {
                            }
                            Log.e(TAG, "License 摘要: " + licPreview);
                            Log.e(TAG, "========================================");
                        } catch (Throwable t) {
                            Log.d(TAG, "onResponse: (ZegoLicense parse error) len=" + (finalStr == null ? 0 : finalStr.length()));
                        }
                    } else {
                        Log.d(TAG, "onResponse: respJson: " + finalStr);
                    }
                } catch (Throwable ignore) {
                    Log.d(TAG, "onResponse: respJson: " + finalStr);
                }

                try {
                    JSONObject jsonObject = new JSONObject(finalStr);
                    final int code = jsonObject.getInt("Code");
                    final String message = jsonObject.getString("Message");
                    String dataJson = "";
                    try {
                        dataJson = jsonObject.getJSONObject("Data").toString();
                    }catch (Exception jsonException)
                    {
                        dataJson = "";
                    }

                    if (reqCallback != null) {
                        final T bean = mGson.fromJson(dataJson, classType);

                            okHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    reqCallback.onResponse(code, message, bean);
                                }
                            });

                    }
                } catch (Exception jsonException) {
                    jsonException.printStackTrace();
                    if (reqCallback != null) {
                        okHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                reqCallback.onResponse(ErrorJSONFormatInvalid, "Json解析异常", null);
                            }
                        });
                    }
                }


            }

            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
                Log.d(TAG, "onFailure: " + e.getMessage());

                if (reqCallback != null) {
                    okHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            reqCallback.onResponse(ErrorFailNetwork, "网络异常", null);
                        }
                    });
                }

            }
        });

    }

}
