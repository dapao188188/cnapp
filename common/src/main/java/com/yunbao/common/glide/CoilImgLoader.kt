package com.yunbao.common.glide

import android.content.Context
import android.net.Uri
import android.widget.ImageView
import coil.Coil
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.SvgDecoder
import coil.decode.VideoFrameDecoder
import coil.load
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.request.videoFrameMillis
import coil.target.ViewTarget
import coil.util.CoilUtils
import com.yunbao.common.CommonAppConfig
import com.yunbao.common.CommonAppContext
import com.yunbao.common.R
import android.util.Log
import okhttp3.Headers
import okhttp3.Headers.Companion.toHeaders
import java.io.File
import java.math.BigDecimal

/**
 * Created by http://www.yunbaokj.com on 2023/6/21.
 */
class CoilImgLoader : ImgLoaderStrategy {

    private val mImgLoader: ImageLoader = ImageLoader.Builder(CommonAppContext.getInstance())
        .components {
            add(VideoFrameDecoder.Factory())
            add(SvgDecoder.Factory())
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                add(ImageDecoderDecoder.Factory())
            } else {
                add(GifDecoder.Factory())
            }
        }
//        .logger(object : Logger {
//            override var level = 0
//            override fun log(
//                tag: String,
//                priority: Int,
//                message: String?,
//                throwable: Throwable?
//            ) {
//                L.e("Coil", message)
//            }
//
//        })
        .build()
    private val mRequestListener = object : ImageRequest.Listener {
        override fun onStart(request: ImageRequest) {
        }

        override fun onCancel(request: ImageRequest) {
//            (request.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
        }

        override fun onError(request: ImageRequest, result: ErrorResult) {
            (request.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
        }

        override fun onSuccess(request: ImageRequest, result: SuccessResult) {
            (request.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
        }
    }

    private val mHeaders: Headers = CommonAppConfig.HEADER.toHeaders()

    init {
        Coil.setImageLoader(mImgLoader)
    }

    private val mQiniuCdnHost: String? by lazy {
        try {
            // 只读域名，不包含 scheme
            CommonAppConfig.getMetaDataString("QINIU_CDN_HOST")
        } catch (e: Throwable) {
            null
        }
    }

    /**
     * 将老的七牛域名（如 qiniu3.jogalive.com）重写为新的自定义CDN域名（如 qn.yjg888.com）
     * - 仅对 jogalive.com 下的 qiniu* 域名做替换，避免误改第三方资源
     */
    private fun rewriteQiniuCdnUrl(url: String?): String? {
        if (url.isNullOrBlank()) return url
        return try {
            val uri = Uri.parse(url)
            val host = uri.host ?: return url
            val targetHost = mQiniuCdnHost?.trim()?.trimEnd('/')?.ifBlank { null } ?: return url

            // 已经是目标域名就不处理
            if (host.equals(targetHost, ignoreCase = true)) {
                return url
            }

            // 只处理 jogalive.com 下的 qiniu* 子域名
            val isOldQiniu = host.endsWith("jogalive.com", ignoreCase = true) && host.contains("qiniu", ignoreCase = true)
            if (!isOldQiniu) {
                return url
            }

            uri.buildUpon().encodedAuthority(targetHost).build().toString()
        } catch (e: Throwable) {
            url
        }
    }

    private fun toHttpFallbackUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        if (!url.startsWith("https://")) return null
        return try {
            val host = Uri.parse(url).host ?: return null
            // 仅对自家七牛域名做 https -> http 兜底，避免影响第三方资源
            if ((host.contains("qiniu") && host.endsWith("jogalive.com")) || host.equals("qn.yjg888.com", ignoreCase = true)) {
                url.replaceFirst("https://", "http://")
            } else {
                null
            }
        } catch (e: Throwable) {
            null
        }
    }

    /**
     * 国内网络下部分机型直连七牛自定义域名可能握手重置，这里统一走 agent.yjg888.com/pproxy 反代兜底
     * 仅处理 qn.yjg888.com，避免误改第三方资源。
     */
    private fun rewriteToPproxyForQiniu(url: String?): String? {
        if (url.isNullOrBlank()) return url
        return try {
            val uri = Uri.parse(url)
            val host = uri.host ?: return url
            if (!host.equals("qn.yjg888.com", ignoreCase = true)) return url
            // 保持 path + query，构造 /pproxy/<host>/<path>?q
            val path = uri.encodedPath ?: "/"
            val query = uri.encodedQuery
            val base = "https://agent.yjg888.com/pproxy/$host"
            val full = if (path.startsWith("/")) base + path else base + "/" + path
            if (!query.isNullOrBlank()) "$full?$query" else full
        } catch (e: Throwable) {
            url
        }
    }


    override fun display(context: Context?, url: String?, imageView: ImageView?) {
        if (imageView == null || url.isNullOrBlank()) {
            return
        }
        val cdnUrl = rewriteQiniuCdnUrl(url)
        imageView.load(cdnUrl) {
            headers(mHeaders)
            listener(
                onSuccess = { request, result ->
                    (request.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
                },
                onError = { request, result ->
                    Log.e("CoilImgLoader", "load error url=$cdnUrl", result.throwable)
                    (request.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
                    // 1) 失败后再尝试 pproxy（只有 qn.yjg888.com 才会改写，避免默认多一跳导致变慢）
                    val pproxyUrl = rewriteToPproxyForQiniu(cdnUrl)
                    if (!pproxyUrl.isNullOrBlank() && pproxyUrl != cdnUrl) {
                        imageView.load(pproxyUrl) {
                            headers(mHeaders)
                            listener(
                                onSuccess = { r, s -> (r.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) } },
                                onError = { r, e ->
                                    Log.e("CoilImgLoader", "pproxy load error url=$pproxyUrl", e.throwable)
                                    (r.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
                                    val httpFallback = toHttpFallbackUrl(cdnUrl)
                                    if (!httpFallback.isNullOrBlank()) {
                                        imageView.load(httpFallback) {
                                            headers(mHeaders)
                                            listener(mRequestListener)
                                        }
                                    }
                                }
                            )
                        }
                        return@listener
                    }

                    // 2) https -> http 兜底
                    val httpFallback = toHttpFallbackUrl(cdnUrl)
                    if (!httpFallback.isNullOrBlank()) {
                        imageView.load(httpFallback) {
                            headers(mHeaders)
                            listener(mRequestListener)
                        }
                    }
                }
            )
        }
    }

    override fun display(context: Context?, file: File?, imageView: ImageView?) {
        imageView?.load(file){
            listener(mRequestListener)
        }
    }

    override fun display(context: Context?, uri: Uri?, imageView: ImageView?) {
        imageView?.load(uri){
            listener(mRequestListener)
        }
    }

    override fun display(context: Context?, res: Int, imageView: ImageView?) {
        imageView?.load(res){
            listener(mRequestListener)
        }
    }

    override fun displayAvatar(context: Context?, url: String?, imageView: ImageView?) {
        if (imageView == null || url.isNullOrBlank()) {
            return
        }
        val cdnUrl = rewriteQiniuCdnUrl(url)
        imageView.load(cdnUrl) {
            error(R.mipmap.icon_avatar_placeholder)
            headers(mHeaders)
            listener(
                onSuccess = { request, result ->
                    (request.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
                },
                onError = { request, result ->
                    Log.e("CoilImgLoader", "avatar load error url=$cdnUrl", result.throwable)
                    (request.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
                    val pproxyUrl = rewriteToPproxyForQiniu(cdnUrl)
                    if (!pproxyUrl.isNullOrBlank() && pproxyUrl != cdnUrl) {
                        imageView.load(pproxyUrl) {
                            error(R.mipmap.icon_avatar_placeholder)
                            headers(mHeaders)
                            listener(
                                onSuccess = { r, s -> (r.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) } },
                                onError = { r, e ->
                                    Log.e("CoilImgLoader", "avatar pproxy load error url=$pproxyUrl", e.throwable)
                                    (r.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
                                    val httpFallback = toHttpFallbackUrl(cdnUrl)
                                    if (!httpFallback.isNullOrBlank()) {
                                        imageView.load(httpFallback) {
                                            error(R.mipmap.icon_avatar_placeholder)
                                            headers(mHeaders)
                                            listener(mRequestListener)
                                        }
                                    }
                                }
                            )
                        }
                        return@listener
                    }

                    val httpFallback = toHttpFallbackUrl(cdnUrl)
                    if (!httpFallback.isNullOrBlank()) {
                        imageView.load(httpFallback) {
                            error(R.mipmap.icon_avatar_placeholder)
                            headers(mHeaders)
                            listener(mRequestListener)
                        }
                    }
                }
            )
        }
    }

    override fun displayVideoThumb(context: Context?, videoPath: String?, imageView: ImageView?) {
        if (imageView == null || videoPath.isNullOrBlank()) {
            return
        }
        val cdnUrl = rewriteQiniuCdnUrl(videoPath)
        imageView.load(cdnUrl) {
            videoFrameMillis(0)
            headers(mHeaders)
            listener(
                onSuccess = { request, result ->
                    (request.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
                },
                onError = { request, result ->
                    Log.e("CoilImgLoader", "videoThumb load error url=$cdnUrl", result.throwable)
                    (request.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
                    val pproxyUrl = rewriteToPproxyForQiniu(cdnUrl)
                    if (!pproxyUrl.isNullOrBlank() && pproxyUrl != cdnUrl) {
                        imageView.load(pproxyUrl) {
                            videoFrameMillis(0)
                            headers(mHeaders)
                            listener(
                                onSuccess = { r, s -> (r.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) } },
                                onError = { r, e ->
                                    Log.e("CoilImgLoader", "videoThumb pproxy load error url=$pproxyUrl", e.throwable)
                                    (r.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
                                    val httpFallback = toHttpFallbackUrl(cdnUrl)
                                    if (!httpFallback.isNullOrBlank()) {
                                        imageView.load(httpFallback) {
                                            videoFrameMillis(0)
                                            headers(mHeaders)
                                            listener(mRequestListener)
                                        }
                                    }
                                }
                            )
                        }
                        return@listener
                    }

                    val httpFallback = toHttpFallbackUrl(cdnUrl)
                    if (!httpFallback.isNullOrBlank()) {
                        imageView.load(httpFallback) {
                            videoFrameMillis(0)
                            headers(mHeaders)
                            listener(mRequestListener)
                        }
                    }
                }
            )
        }
    }

    override fun displayVideoThumb(context: Context?, uri: Uri?, imageView: ImageView?) {
        imageView?.load(uri) {
            videoFrameMillis(0)
            listener(mRequestListener)
        }
    }

    override fun displayVideoThumb(context: Context?, file: File?, imageView: ImageView?) {
        imageView?.load(file) {
            videoFrameMillis(0)
            listener(mRequestListener)
        }
    }

    override fun displayDrawable(
        context: Context?,
        url: String?,
        callback: ImgLoader.DrawableCallback?
    ) {
        if (context != null) {
            val cdnUrl = rewriteQiniuCdnUrl(url)
            val request = ImageRequest.Builder(context)
                .data(cdnUrl)
                .target(
                    onSuccess = { result ->
                        callback?.onLoadSuccess(result)
                    },
                    onError = { error ->
                        // 1) 失败时先尝试 pproxy（仅 qn 域名）
                        val pproxyUrl = rewriteToPproxyForQiniu(cdnUrl)
                        if (!pproxyUrl.isNullOrBlank() && pproxyUrl != cdnUrl) {
                            val req2 = ImageRequest.Builder(context)
                                .data(pproxyUrl)
                                .target(
                                    onSuccess = { result2 -> callback?.onLoadSuccess(result2) },
                                    onError = {
                                        val httpFallback = toHttpFallbackUrl(cdnUrl)
                                        if (!httpFallback.isNullOrBlank()) {
                                            val req3 = ImageRequest.Builder(context)
                                                .data(httpFallback)
                                                .target(
                                                    onSuccess = { result3 -> callback?.onLoadSuccess(result3) },
                                                    onError = { callback?.onLoadFailed() }
                                                )
                                                .headers(mHeaders)
                                                .build()
                                            mImgLoader.enqueue(req3)
                                        } else {
                                            callback?.onLoadFailed()
                                        }
                                    }
                                )
                                .headers(mHeaders)
                                .build()
                            mImgLoader.enqueue(req2)
                            return@target
                        }

                        // 2) 否则尝试 http 兜底一次
                        val httpFallback = toHttpFallbackUrl(cdnUrl)
                        if (!httpFallback.isNullOrBlank()) {
                            val req2 = ImageRequest.Builder(context)
                                .data(httpFallback)
                                .target(
                                    onSuccess = { result2 -> callback?.onLoadSuccess(result2) },
                                    onError = { callback?.onLoadFailed() }
                                )
                                .headers(mHeaders)
                                .build()
                            mImgLoader.enqueue(req2)
                        } else callback?.onLoadFailed()
                    }
                )
                .headers(mHeaders)
                .build()
            mImgLoader.enqueue(request)
        }
    }

    override fun displayDrawable(
        context: Context?,
        file: File?,
        callback: ImgLoader.DrawableCallback?
    ) {
        if (context != null) {
            val request = ImageRequest.Builder(context)
                .data(file)
                .target(
                    onSuccess = { result ->
                        callback?.onLoadSuccess(result)
                    },
                    onError = { error ->
                        callback?.onLoadFailed()
                    }
                )
                .build()
            mImgLoader.enqueue(request)
        }
    }

    override fun displayDrawable(
        context: Context?,
        uri: Uri?,
        callback: ImgLoader.DrawableCallback?
    ) {
        if (context != null) {
            val request = ImageRequest.Builder(context)
                .data(uri)
                .target(
                    onSuccess = { result ->
                        callback?.onLoadSuccess(result)
                    },
                    onError = { error ->
                        callback?.onLoadFailed()
                    }
                )
                .build()
            mImgLoader.enqueue(request)
        }
    }

    override fun displayBlur(context: Context?, url: String?, imageView: ImageView?) {
        if (context != null) {
            if (imageView == null || url.isNullOrBlank()) {
                return
            }
            val fixedUrl = rewriteQiniuCdnUrl(url)
            imageView.load(fixedUrl) {
                headers(mHeaders)
                listener(
                    onSuccess = { request, result ->
                        (request.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
                    },
                    onError = { request, result ->
                        Log.e("CoilImgLoader", "blur load error url=$fixedUrl", result.throwable)
                        (request.target as? ViewTarget<*>)?.let { CoilUtils.dispose(it.view) }
                        val fallback = toHttpFallbackUrl(fixedUrl)
                        if (!fallback.isNullOrBlank()) {
                            imageView.load(fallback) {
                                headers(mHeaders)
                                listener(mRequestListener)
                                transformations(CoilBlurTransformation(context))
                            }
                        }
                    }
                )
                transformations(CoilBlurTransformation(context))
            }
        }
    }

    override fun clearImageCache() {
        mImgLoader.diskCache?.clear()
        mImgLoader.memoryCache?.clear()
    }

    /**
     * 获取缓存的大小
     */
    override fun getCacheSize(): String {
        val memoryCacheSize = mImgLoader.memoryCache?.size ?: 0
        val diskCacheSize = mImgLoader.diskCache?.size ?: 0
        val total = memoryCacheSize + diskCacheSize
        val KB = total.toDouble() / 1024
        if (KB < 1) {
            return "0.00MB"
        }
        val MB = KB / 1024f;
        if (MB < 1) {
            return BigDecimal(KB.toString()).setScale(2, BigDecimal.ROUND_HALF_UP)
                .toPlainString() + "KB"
        }
        val GB = MB / 1024f;
        if (GB < 1) {
            return BigDecimal(MB.toString()).setScale(2, BigDecimal.ROUND_HALF_UP)
                .toPlainString() + "MB"
        }
        val TB = GB / 1024f;
        if (TB < 1) {
            return BigDecimal(GB.toString()).setScale(2, BigDecimal.ROUND_HALF_UP)
                .toPlainString() + "GB"
        }
        return BigDecimal(TB.toString()).setScale(2, BigDecimal.ROUND_HALF_UP)
            .toPlainString() + "TB"
    }
}