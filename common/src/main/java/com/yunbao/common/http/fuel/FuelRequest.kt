package com.yunbao.common.http.fuel

import android.net.Uri
import com.alibaba.fastjson.JSON
import com.github.kittinunf.fuel.Fuel
import com.github.kittinunf.fuel.core.FuelError
import com.github.kittinunf.fuel.core.Request
import com.github.kittinunf.fuel.core.Response
import com.github.kittinunf.fuel.core.ResponseHandler
import com.github.kittinunf.fuel.core.extensions.httpString
import com.github.kittinunf.fuel.core.requests.CancellableRequest
import com.yunbao.common.BuildConfig
import com.yunbao.common.CommonAppContext
import com.yunbao.common.R
import com.yunbao.common.event.LoginInvalidEvent
import com.yunbao.common.http.Data
import com.yunbao.common.http.FileDownloadCallback
import com.yunbao.common.http.HttpCallback
import com.yunbao.common.http.IHttpRequest
import com.yunbao.common.http.StringHttpCallback
import com.yunbao.common.http.UriDownloadCallback
import com.yunbao.common.utils.LogUtil
import com.yunbao.common.utils.RouteUtil
import com.yunbao.common.utils.ToastUtil
import org.greenrobot.eventbus.EventBus
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.ConnectException
import java.net.CookieManager
import java.net.HttpCookie
import java.net.URI
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.UnknownServiceException

/**
 * Created by http://www.yunbaokj.com on 2023/3/14.
 */
class FuelRequest(
    val mUrl: String,
    val mMehtod: Method = Method.GET,
    val mCookieManager: CookieManager? = null
) : IHttpRequest {

    enum class Method {
        GET, POST
    }

    val mParams: MutableList<Pair<String, Any?>> = mutableListOf()
    val mDebug: Boolean = BuildConfig.DEBUG
    var mReq: CancellableRequest? = null
    var mHeaders: MutableMap<String, String>? = null

    fun setServiceName(serviceName: String): IHttpRequest {
        mParams.add(Pair("service", serviceName))
        return this
    }

    override fun params(key: String, value: Any?): IHttpRequest {
        if (value != null) {
            mParams.add(Pair(key, value))
        }
        return this
    }

    override fun headers(key: String, value: String): IHttpRequest {
        val map = mHeaders ?: mutableMapOf<String, String>().apply { mHeaders = this }
        map.put(key, value)
        ensureCookieHeader(map)
        return this
    }

    private fun ensureCookieHeader(map: MutableMap<String, String>) {
        val cm = mCookieManager ?: return
        if (map.containsKey("Cookie")) return
        val cookieBuilder = StringBuilder()
        var divider = ""
        for (cookie in cm.cookieStore.cookies) {
            cookieBuilder.append(divider)
            divider = ";"
            cookieBuilder.append(cookie.name)
            cookieBuilder.append("=")
            cookieBuilder.append(cookie.value)
        }
        if (cookieBuilder.isNotEmpty()) {
            map["Cookie"] = cookieBuilder.toString()
        }
    }

    private fun saveSetCookieFromResponse(response: Response) {
        val cm = mCookieManager ?: return
        try {
            // Fuel 的 response.headers 是 Headers 类型，不同版本实现不同；直接按 key 读取即可
            val setCookies = response.headers["Set-Cookie"] ?: response.headers["set-cookie"] ?: return
            if (setCookies.isEmpty()) return
            val uri = URI(mUrl)
            for (sc in setCookies) {
                try {
                    val parsed = HttpCookie.parse(sc)
                    for (c in parsed) {
                        cm.cookieStore.add(uri, c)
                    }
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun cancel() {
        mReq?.cancel()
        mReq = null
    }

    private fun log(content: String) {
        LogUtil.e("http", content)
    }

    override fun execute(callback: HttpCallback) {
        val req = if (mMehtod == Method.POST) {
            Fuel.post(mUrl, mParams)
        } else {
            Fuel.get(mUrl, mParams)
        }
        // 即使外部没调用 headers()，也要自动带上 cookie（PHPSESSID），否则注册/找回密码会失败
        val hdrs = mHeaders ?: mutableMapOf<String, String>().apply { mHeaders = this }
        ensureCookieHeader(hdrs)
        mHeaders?.let {
            req.header(it)
        }
        if (mDebug) {
            log("发起请求===>${req.httpString()}")
        }
        callback.onStart()
        mReq = req.responseString(object : ResponseHandler<String> {
            override fun success(request: Request, response: Response, value: String) {
                // 保存 Set-Cookie，保证下一次请求能带上同一个 PHPSESSID
                saveSetCookieFromResponse(response)
                if (mDebug) {
                    log("请求成功<===${request.httpString()}")
                    log("返回数据：$value")
                }
                val str = if (!value.startsWith("{")) {
                    val index = value.indexOf("{")
                    if (index != -1) {
                        value.substring(index)
                    } else {
                        value
                    }
                } else value
                val jsonObject = try {
                    JSON.parseObject(str)
                } catch (e: Exception) {
                    null
                }
                if (jsonObject == null) {
                    if (mDebug) {
                        log("服务器返回值异常--->jsonObject = null, raw=$value")
                    }
                    callback.onError()
                    callback.onFinish()
                    mReq = null
                    return
                }

                // 兼容两种返回结构：
                // 1) 新结构：{"ret":200,"msg":"ok","data":"{\"code\":0,\"msg\":\"\",\"info\":[...]}"}
                // 2) 旧结构：{"code":0,"msg":"","info":[...]}
                if (!jsonObject.containsKey("ret") && jsonObject.containsKey("code")) {
                    try {
                        val code = jsonObject.getIntValue("code")
                        val msg = jsonObject.getString("msg")
                        val infoArr = jsonObject.getJSONArray("info")
                        val info = if (infoArr != null && infoArr.size > 0) {
                            Array(infoArr.size) { idx -> infoArr.get(idx).toString() }
                        } else {
                            emptyArray()
                        }
                        if (700 == code) {
                            if (callback.isUseLoginInvalid()) {
                                callback.onLoginInvalid()
                            } else {
                                EventBus.getDefault().post(LoginInvalidEvent())
                                RouteUtil.forwardLoginInvalid(msg)
                            }
                        } else {
                            callback.onSuccess(code, msg, info)
                        }
                    } catch (e: Exception) {
                        if (mDebug) {
                            log("服务器返回值异常--->legacy parse error: ${e.javaClass} raw=$value")
                        }
                        callback.onError()
                    }
                    callback.onFinish()
                    mReq = null
                    return
                }

                val ret = jsonObject.getIntValue("ret")
                val msg = jsonObject.getString("msg")
                if (200 == ret) {
                    val data = try {
                        JSON.parseObject(jsonObject.getString("data"), Data::class.java)
                    } catch (e: Exception) {
                        null
                    }
                    if (data != null) {
                        if (700 == data.code) {
                            //token过期，重新登录
                            if (callback.isUseLoginInvalid()) {
                                callback.onLoginInvalid()
                            } else {
                                EventBus.getDefault().post(LoginInvalidEvent())
                                RouteUtil.forwardLoginInvalid(data.msg)
                            }
                        } else {
                            callback.onSuccess(data.code, data.msg, data.info)
                        }
                    } else {
                        if (mDebug) {
                            log("服务器返回值异常--->ret: $ret msg: $msg data=null raw=$value")
                        }
                        callback.onError()
                    }
                } else {
                    if (mDebug) {
                        log("服务器返回值异常--->ret: $ret msg: $msg raw=$value")
                    }
                    callback.onError()
                }
                callback.onFinish()
                mReq = null
            }

            override fun failure(request: Request, response: Response, error: FuelError) {
                val t: Throwable = error.exception
                if (mDebug) {
                    log("请求失败<===${request.httpString()}")
                    log("错误--message-->${error.message}--Throwable-->${t.javaClass}")
                }
                // 即使失败，也尝试保存 cookie（某些错误场景仍可能带 Set-Cookie）
                try { saveSetCookieFromResponse(response) } catch (_: Throwable) {}
                if (t is SocketTimeoutException || t is ConnectException || t is UnknownHostException || t is UnknownServiceException || t is SocketException) {
                    ToastUtil.show(R.string.load_failure)
                }
                callback.onError()
                callback.onFinish()
                mReq = null
            }
        })
    }

    override fun execute(callback: StringHttpCallback) {
        val req = if (mMehtod == Method.POST) {
            Fuel.post(mUrl, mParams)
        } else {
            Fuel.get(mUrl, mParams)
        }
        mHeaders?.let {
            req.header(it)
        }
        if (mDebug) {
            log("发起请求===>${req.httpString()}")
        }
        mReq = req.responseString(object : ResponseHandler<String> {
            override fun success(request: Request, response: Response, value: String) {
                if (mDebug) {
                    log("请求成功<===${request.httpString()}")
                    log("返回数据：$value")
                }
                callback.onSuccess(value)
                callback.onFinish()
                mReq = null
            }

            override fun failure(request: Request, response: Response, error: FuelError) {
                val e: Throwable = error.exception
                if (mDebug) {
                    log("请求失败<===${request.httpString()}")
                    log("错误--message-->${error.message}--Throwable-->${e.javaClass}")
                }
                callback.onError(e)
                callback.onFinish()
                mReq = null
            }
        })
    }

    override fun execute(dir: File, fileName: String, callback: FileDownloadCallback) {
        val saveFile = File(dir, fileName)
        var intputStream: InputStream? = null
        var outputStream: OutputStream? = null
        try {
            var p1 = 0;
            outputStream = FileOutputStream(saveFile)
            val req = Fuel.download(path = mUrl, parameters = mParams)
            val executor = req.executionOptions.callbackExecutor
            req.streamDestination { response, request ->
                Pair(outputStream, {
                    intputStream = request.body.toStream()
                    intputStream!!
                })
            }.progress { readBytes, totalBytes ->
                val p2: Int = (readBytes.toFloat() / totalBytes.toFloat() * 100).toInt()
                if (p1 != p2) {
                    p1 = p2
                    if (mDebug) {
                        log("下载进度--->$p1")
                    }
                    executor.execute { callback.onProgress(p1 / 100f) }
                }
            }
            mHeaders?.let {
                req.header(it)
            }
            if (mDebug) {
                log("开始下载===>${req.httpString()}")
            }
            mReq = req.response(object : ResponseHandler<ByteArray> {
                override fun success(request: Request, response: Response, value: ByteArray) {
                    try {
                        intputStream?.close()
                        outputStream.close()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    if (mDebug) {
                        log("下载成功--path->${saveFile.absolutePath}--size-->${saveFile.length()}")
                    }
                    callback.onSuccess(saveFile)
                    callback.onFinish()
                }

                override fun failure(request: Request, response: Response, error: FuelError) {
                    try {
                        intputStream?.close()
                        outputStream.close()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    val e: Throwable = error.exception
                    if (mDebug) {
                        log("下载失败---message-->${error.message}--Throwable-->${e.javaClass}")
                    }
                    callback.onError(e)
                    callback.onFinish()
                }
            })
        } catch (e: Exception) {
            if (mDebug) {
                log("下载报错---Exception-->${e.printStackTrace()}")
            }
        }
    }

    override fun execute(uri: Uri, callback: UriDownloadCallback) {
        var intputStream: InputStream? = null
        val outputStream: OutputStream? =
            CommonAppContext.getInstance().contentResolver.openOutputStream(uri)
        if (outputStream == null) {
            return
        }
        try {
            var p1 = 0;
            val req = Fuel.download(path = mUrl, parameters = mParams)
            val executor = req.executionOptions.callbackExecutor
            req.streamDestination { response, request ->
                Pair(outputStream, {
                    intputStream = request.body.toStream()
                    intputStream!!
                })
            }.progress { readBytes, totalBytes ->
                val p2: Int = (readBytes.toFloat() / totalBytes.toFloat() * 100).toInt()
                if (p1 != p2) {
                    p1 = p2
                    if (mDebug) {
                        log("下载进度--->$p1")
                    }
                    executor.execute { callback.onProgress(p1 / 100f) }
                }
            }
            mHeaders?.let {
                req.header(it)
            }
            if (mDebug) {
                log("开始下载===>${req.httpString()}")
            }
            mReq = req.response(object : ResponseHandler<ByteArray> {
                override fun success(request: Request, response: Response, value: ByteArray) {
                    try {
                        intputStream?.close()
                        outputStream.close()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    if (mDebug) {
                        log("下载成功--uri->${uri}")
                    }
                    callback.onSuccess()
                    callback.onFinish()
                }

                override fun failure(request: Request, response: Response, error: FuelError) {
                    try {
                        intputStream?.close()
                        outputStream.close()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    val e: Throwable = error.exception
                    if (mDebug) {
                        log("下载失败---message-->${error.message}--Throwable-->${e.javaClass}")
                    }
                    callback.onError(e)
                    callback.onFinish()
                }
            })
        } catch (e: Exception) {
            if (mDebug) {
                log("下载报错---Exception-->${e.printStackTrace()}")
            }
        }
    }

}