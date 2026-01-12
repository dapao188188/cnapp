package com.yunbao.common.http;

/**
 * Created by http://www.yunbaokj.com on 2023/3/15.
 */
public interface IHttpClient {
    IHttpRequest get(String serviceName, String tag);

    IHttpRequest post(String serviceName, String tag);

    IHttpRequest getString(String url, String tag);

    /**
     * 对完整 URL 发起 POST（不走 /appapi serviceName 机制）
     * 例如：https://xxx.com/v1/trade/buy
     */
    IHttpRequest postString(String url, String tag);

    IHttpRequest getFile(String url, String tag);

    void cancel(String tag);
}
