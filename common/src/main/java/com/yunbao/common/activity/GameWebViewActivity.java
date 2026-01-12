package com.yunbao.common.activity;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.os.Build;
import android.net.Uri;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.SslErrorHandler;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import android.net.http.SslError;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.R;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.interfaces.ImageResultCallback;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.MediaUtil;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.ToastUtil;

import java.io.File;
import java.util.Locale;

/**
 * Created by cxf on 2018/9/25.
 */

public class GameWebViewActivity extends AbsActivity {

    private ProgressBar mProgressBar;
    private WebView mWebView;

    private Button dragButton;
    private FrameLayout rootView;
    private View mBalanceBar;
    private TextView mBalanceText;
    private View mErrorView;
    private TextView mErrorTitle;
    private TextView mErrorDesc;
    private View mRetryBtn;

    private String mLastUrl;

    private int lastX, lastY;
    private boolean isDragging;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_webview_game;
    }

    @Override
    protected void main() {
        setTitle("");


        // 状态栏字体设置白色
        Window window = getWindow();
        // 清除 LIGHT_STATUS_BAR（黑色图标）标志，确保状态栏图标是白色
        window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );
        window.setStatusBarColor(Color.TRANSPARENT); // 设置状态栏透明（或者你想要的背景色）


        rootView = findViewById(R.id.rootFrame);
        mBalanceBar = findViewById(R.id.game_balance_bar);
        mBalanceText = findViewById(R.id.game_balance_text);
        mErrorView = findViewById(R.id.game_error_view);
        mErrorTitle = findViewById(R.id.tv_game_error_title);
        mErrorDesc = findViewById(R.id.tv_game_error_desc);
        mRetryBtn = findViewById(R.id.btn_game_retry);
        dragButton = findViewById(R.id.drag_button);
        dragButton.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                int rawX = (int) event.getRawX();
                int rawY = (int) event.getRawY();

                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        lastX = rawX;
                        lastY = rawY;
                        isDragging = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        int dx = rawX - lastX;
                        int dy = rawY - lastY;

                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) {
                            isDragging = true;

                            float newX = v.getX() + dx;
                            float newY = v.getY() + dy;

                            // 边界限制
                            newX = Math.max(0, Math.min(newX, rootView.getWidth() - v.getWidth()));
                            newY = Math.max(0, Math.min(newY, rootView.getHeight() - v.getHeight()));

                            v.setX(newX);
                            v.setY(newY);
                        }

                        lastX = rawX;
                        lastY = rawY;
                        return true;

                    case MotionEvent.ACTION_UP:
                        if (!isDragging) {
                            // 是点击事件
                            onDragButtonClick();
                        }
//                        else {
//                            // 自动吸边（左右吸附）
//                            float centerX = v.getX() + v.getWidth() / 2f;
//                            if (centerX < rootView.getWidth() / 2f) {
//                                v.setX(0); // 吸左边
//                            } else {
//                                v.setX(rootView.getWidth() - v.getWidth()); // 吸右边
//                            }
//                        }
                        return true;
                }
                return false;
            }
        });

        String url = CommonAppConfig.getHtmlUrl(getIntent().getStringExtra(Constants.URL));
        LogUtil.e("H5---> " + url);
        url = rewriteVendorUrlToPproxy(url);
        mLastUrl = url;

        // 展示平台余额（转账钱包模式下：游戏内余额可能与平台余额不同，需避免用户误解）
        try {
            if (mBalanceBar != null && mBalanceText != null) {
                String hint = getIntent().getStringExtra(Constants.GAME_HINT);
                String balanceLine = buildPlatformBalanceLine();
                if (!TextUtils.isEmpty(hint)) {
                    mBalanceText.setText(balanceLine + "\n" + hint);
                } else {
                    mBalanceText.setText(balanceLine + "\n" + "提示：如游戏内余额未到账，可稍后重进游戏或联系客服");
                }
                mBalanceBar.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        ToastUtil.show("已显示平台余额（钻石）");
                    }
                });
            }
        } catch (Throwable ignore) {
        }

        LinearLayout rootView = (LinearLayout) findViewById(R.id.rootView);
        mProgressBar = (ProgressBar) findViewById(R.id.progressbar);
        mWebView = new WebView(mContext);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        params.topMargin = DpUtil.dp2px(1);
        mWebView.setLayoutParams(params);
        mWebView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        rootView.addView(mWebView);
        mWebView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                LogUtil.e("H5-------->" + url);
                if (url.startsWith(Constants.COPY_PREFIX)) {
                    String content = url.substring(Constants.COPY_PREFIX.length());
                    if (!TextUtils.isEmpty(content)) {
                        copy(content);
                    }
                } else if (url.startsWith(Constants.TEL_PREFIX)) {
                    String phoneNum = url.substring(Constants.TEL_PREFIX.length());
                    if (!TextUtils.isEmpty(phoneNum)) {
                        callPhone(phoneNum);
                    }
                } else {
                    String fixed = rewriteVendorUrlToPproxy(url);
                    mLastUrl = fixed;
                    view.loadUrl(fixed);
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {

            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                // SSL 握手失败/证书异常时：展示错误页（避免白屏），不强行忽略证书
                try {
                    if (handler != null) handler.cancel();
                } catch (Throwable ignore) {
                }
                showError("连接失败", "网络或线路受限（SSL 握手失败），可尝试重试或切换玩法/厂商");
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                showError("加载失败", "网络异常：" + errorCode + "，" + (description != null ? description : "") + "\n可尝试重试或稍后再进入");
            }
        });
        mWebView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress == 100) {
                    mProgressBar.setVisibility(View.GONE);
                } else {
                    mProgressBar.setProgress(newProgress);
                }
            }

            @Override
            public boolean onShowFileChooser(WebView webView,
                                             final ValueCallback<Uri[]> filePathCallback,
                                             FileChooserParams fileChooserParams) {
                MediaUtil.getImageByAlumb(GameWebViewActivity.this, false, new ImageResultCallback() {
                    @Override
                    public void beforeCamera() {

                    }

                    @Override
                    public void onSuccess(File file) {
                        filePathCallback.onReceiveValue(new Uri[]{Uri.fromFile(file)});
                    }

                    @Override
                    public void onFailure() {
                        filePathCallback.onReceiveValue(null);
                    }
                });
                return true;
            }

        });
        WebSettings webSettings = mWebView.getSettings();
        // 基础能力
        webSettings.setJavaScriptEnabled(true);
        webSettings.setJavaScriptCanOpenWindowsAutomatically(true);
        webSettings.setAllowFileAccess(true);
        webSettings.setAllowContentAccess(true);

        // H5 游戏常用：localStorage / indexedDB / cache（否则容易出现 dll.js 读取 cache 报错、Connect Close）
        webSettings.setDomStorageEnabled(true);
        webSettings.setDatabaseEnabled(true);

        // 性能/渲染
        webSettings.setUseWideViewPort(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setTextZoom(100);
        webSettings.setSupportZoom(false);
        webSettings.setBuiltInZoomControls(false);
        webSettings.setDisplayZoomControls(false);
        webSettings.setLoadsImagesAutomatically(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            webSettings.setOffscreenPreRaster(true);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            // 旧机型上略有帮助
            try {
                webSettings.setMediaPlaybackRequiresUserGesture(false);
            } catch (Throwable ignore) {
            }
        }

        // 网络/混合内容
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }

        // WebView 渲染层：优先硬件加速（个别机型若出现黑屏/花屏再单独降级）
        try {
            mWebView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        } catch (Throwable ignore) {
        }
        bindRetry();
        mWebView.loadUrl(url);
    }

    private void bindRetry() {
        if (mRetryBtn == null) return;
        mRetryBtn.setOnClickListener(v -> {
            hideError();
            try {
                if (mWebView != null) {
                    if (!TextUtils.isEmpty(mLastUrl)) {
                        mWebView.loadUrl(mLastUrl);
                    } else {
                        mWebView.reload();
                    }
                }
            } catch (Throwable ignore) {
            }
        });
    }

    private void showError(String title, String desc) {
        try {
            if (mErrorView != null) {
                mErrorView.setVisibility(View.VISIBLE);
            }
            if (mErrorTitle != null && !TextUtils.isEmpty(title)) {
                mErrorTitle.setText(title);
            }
            if (mErrorDesc != null && !TextUtils.isEmpty(desc)) {
                mErrorDesc.setText(desc);
            }
        } catch (Throwable ignore) {
        }
    }

    private void hideError() {
        try {
            if (mErrorView != null) {
                mErrorView.setVisibility(View.GONE);
            }
        } catch (Throwable ignore) {
        }
    }

    /**
     * 游戏域名在国内经常出现连接重置/握手失败，这里统一把 H5 导航重写为走 /pproxy 反代。
     * 只对白名单域名生效，避免误改第三方资源。
     */
    private String rewriteVendorUrlToPproxy(String url) {
        if (TextUtils.isEmpty(url)) return url;
        try {
            Uri uri = Uri.parse(url);
            String host = uri.getHost();
            if (TextUtils.isEmpty(host)) return url;
            host = host.toLowerCase();

            // allowlist（与服务端 /pproxy 一致的常见域名）
            boolean ok = host.endsWith("ilomhzji.biz")
                    || host.endsWith("prerelease-env.biz")
                    || host.equals("videoie.com")
                    || host.endsWith("wh8pro.net")
                    || host.endsWith("68123501.xyz")
                    || host.endsWith("qkurfub.com")
                    || host.endsWith("ommujct.com")
                    || host.endsWith("erdfcv.xyz")
                    || host.endsWith("giocoplus.live")
                    || host.endsWith("dirdelivery.com")
                    || host.endsWith("gathef.com")
                    || host.endsWith("poltech3.com")
                    || host.endsWith("wynnpalaces.com")
                    || host.equals("qn.yjg888.com");
            if (!ok) return url;

            String path = uri.getEncodedPath();
            if (path == null) path = "/";
            String query = uri.getEncodedQuery();
            String fixed = "https://agent.yjg888.com/pproxy/" + host + path;
            if (!TextUtils.isEmpty(query)) {
                fixed += "?" + query;
            }
            return fixed;
        } catch (Throwable ignore) {
            return url;
        }
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent intent) {
        super.onActivityResult(requestCode, resultCode, intent);
    }

    private void onDragButtonClick() {
        finish();
    }

    protected boolean canGoBack() {
        return mWebView != null && mWebView.canGoBack();
    }

    @Override
    public void onBackPressed() {
        if (isNeedExitActivity()) {
            finish();
        } else {
            if (canGoBack()) {
                mWebView.goBack();
            } else {
                finish();
            }
        }
    }


    private boolean isNeedExitActivity() {
        if (mWebView != null) {
            String url = mWebView.getUrl();
            if (!TextUtils.isEmpty(url)) {
                return url.contains("appapi/Auth/succ");//身份认证成功页面

            }
        }
        return false;
    }

    public static void forward(Context context, String url) {
        Intent intent = new Intent(context, GameWebViewActivity.class);
        intent.putExtra(Constants.URL, url);
        context.startActivity(intent);
    }

    public static void forward(Context context, String url, String hint) {
        Intent intent = new Intent(context, GameWebViewActivity.class);
        intent.putExtra(Constants.URL, url);
        if (!TextUtils.isEmpty(hint)) {
            intent.putExtra(Constants.GAME_HINT, hint);
        }
        context.startActivity(intent);
    }

    private String buildPlatformBalanceLine() {
        long coin = 0L;
        try {
            UserBean userBean = CommonAppConfig.getInstance().getUserBean();
            if (userBean != null) {
                String c = userBean.getCoin();
                if (!TextUtils.isEmpty(c)) {
                    // coin 是“钻石”字符串，可能是整数字符串
                    coin = (long) Double.parseDouble(c);
                }
            }
        } catch (Throwable ignore) {
        }
        double yuan = coin / 1000.0d;
        return "平台余额：" + coin + "钻石 (≈¥" + String.format(Locale.US, "%.2f", yuan) + ")";
    }


    @Override
    protected void onDestroy() {
        if (mWebView != null) {
            ViewGroup parent = (ViewGroup) mWebView.getParent();
            if (parent != null) {
                parent.removeView(mWebView);
            }
            mWebView.destroy();
        }
        super.onDestroy();
    }

    /**
     * 复制到剪贴板
     */
    private void copy(String content) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        ClipData clipData = ClipData.newPlainText("text", content);
        cm.setPrimaryClip(clipData);
        ToastUtil.show(R.string.copy_success);
    }

    /**
     * 拨打电话
     */
    private void callPhone(String phoneNum) {
        Intent intent = new Intent(Intent.ACTION_DIAL);
        Uri data = Uri.parse("tel:" + phoneNum);
        intent.setData(data);
        startActivity(intent);
    }


}
