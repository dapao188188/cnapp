package com.yunbao.common.activity;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceError;
import android.webkit.SslErrorHandler;
import android.net.http.SslError;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.R;
import com.yunbao.common.interfaces.ImageResultCallback;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.MediaUtil;
import com.yunbao.common.utils.QiniuUrlUtil;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.ToastUtil;

import java.io.File;

/**
 * Created by cxf on 2018/9/25.
 */

public class WebViewActivity extends AbsActivity {

    public static final String EXTRA_CYBER = "extra_web_cyber";

    private ProgressBar mProgressBar;
    private WebView mWebView;
    private View mErrorView;
    private String mInitialUrl;
    private final int CODE_AUTH = 8001;//我的认证
    private final int CODE_FAMILY = 8002;//我的家族
    private boolean mCyber;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_webview;
    }

    @Override
    protected void getIntentParams() {
        Intent intent = getIntent();
        mCyber = intent != null && intent.getBooleanExtra(EXTRA_CYBER, false);
    }

    @Override
    protected boolean isStatusBarWhite() {
        // 赛博暗色模式：状态栏图标用浅色
        return mCyber;
    }

    @Override
    protected void main() {
        String url = CommonAppConfig.getHtmlUrl(getIntent().getStringExtra(Constants.URL));
        // 统一兜底：历史遗留的 qiniu*.jogalive.com H5 链接已废弃，重写到新 CDN 域名
        url = QiniuUrlUtil.rewrite(url);
        LogUtil.e("H5---> " + url);
        mInitialUrl = url;

        // 兜底：如果还有任何入口误打开了 H5 的“我的明细/钻石记录”，强制跳转到原生页面
        if (!TextUtils.isEmpty(url)) {
            String u = url.toLowerCase();
            if (u.contains("/appapi/detail/index2") || u.contains("/appapi/detail/index")) {
                RouteUtil.forwardDiamondRecord(this);
                finish();
                return;
            }
            // 兜底：H5 “我的等级” 强制跳转到原生页面
            if (u.contains("/appapi/level/index")) {
                RouteUtil.forwardMyLevel(this);
                finish();
                return;
            }
            // 兜底：H5 “装备中心” 强制跳转到原生页面
            if (u.contains("/appapi/equipment/index")) {
                RouteUtil.forwardEquipmentCenter(this);
                finish();
                return;
            }
            // 兜底：H5 “邀请奖励” 强制跳转到原生页面
            if (u.contains("/appapi/agent/index")) {
                RouteUtil.forwardInviteReward(this);
                finish();
                return;
            }
        }

        LinearLayout rootView = (LinearLayout) findViewById(R.id.rootView);
        mProgressBar = (ProgressBar) findViewById(R.id.progressbar);
        if (mCyber) {
            applyCyberChrome(rootView, mProgressBar);
        }
        mWebView = new WebView(mContext);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        params.topMargin = mCyber ? 0 : DpUtil.dp2px(1);
        mWebView.setLayoutParams(params);
        mWebView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        if (mCyber) {
            mWebView.setBackgroundColor(Color.TRANSPARENT);
        }
        rootView.addView(mWebView);
        mWebView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                LogUtil.e("H5-------->" + url);
                if (!TextUtils.isEmpty(url)) {
                    String u = url.toLowerCase();
                    if (u.contains("/appapi/agent/index")) {
                        RouteUtil.forwardInviteReward(WebViewActivity.this);
                        finish();
                        return true;
                    }
                }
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
                } else if (url.startsWith(Constants.AUTH_PREFIX)) {
                    RouteUtil.forwardAuth(WebViewActivity.this, CODE_AUTH);
                } else {
                    // 站内 H5 内链也需要补 uid/token（服务端菜单可能下发 admin 域名）
                    String fixed = CommonAppConfig.getHtmlUrl(url);
                    fixed = QiniuUrlUtil.rewrite(fixed);
                    hideErrorView();
                    view.loadUrl(fixed);
                }
                return true;
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                // 只处理主文档错误，避免子资源失败导致误报
                if (request != null && request.isForMainFrame()) {
                    showErrorView(view != null ? view.getUrl() : mInitialUrl, "网页无法打开");
                }
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
                showErrorView(failingUrl, "网页无法打开");
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                // 出于安全考虑不自动忽略 SSL 错误；给用户重试/用浏览器打开的选择
                if (handler != null) {
                    handler.cancel();
                }
                showErrorView(view != null ? view.getUrl() : mInitialUrl, "SSL 连接失败");
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                setTitle(view.getTitle());
                if (mCyber) {
                    applyCyberContentCss(view);
                }
                hideErrorView();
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
                MediaUtil.getImageByAlumb(WebViewActivity.this, false, new ImageResultCallback() {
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
        webSettings.setJavaScriptEnabled(true);
        webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        if (mCyber && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+ 原生 WebView 支持 force dark
            webSettings.setForceDark(WebSettings.FORCE_DARK_ON);
        }
        mWebView.loadUrl(url);
    }

    private void showErrorView(final String url, String title) {
        if (mErrorView != null) {
            return;
        }
        final LinearLayout rootView = (LinearLayout) findViewById(R.id.rootView);
        if (rootView == null) {
            return;
        }
        LinearLayout wrap = new LinearLayout(mContext);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER);
        wrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (mCyber) {
            wrap.setBackgroundColor(Color.TRANSPARENT);
        } else {
            wrap.setBackgroundColor(Color.WHITE);
        }
        int p = DpUtil.dp2px(24);
        wrap.setPadding(p, p, p, p);

        TextView tv = new TextView(mContext);
        tv.setText(!TextUtils.isEmpty(title) ? title : "网页无法打开");
        tv.setTextColor(mCyber ? 0xCCFFFFFF : 0xFF333333);
        tv.setTextSize(16);
        wrap.addView(tv);

        TextView tv2 = new TextView(mContext);
        tv2.setText("请重试，或使用系统浏览器打开");
        tv2.setTextColor(mCyber ? 0x99FFFFFF : 0xFF666666);
        tv2.setTextSize(13);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp2.topMargin = DpUtil.dp2px(8);
        tv2.setLayoutParams(lp2);
        wrap.addView(tv2);

        LinearLayout btnRow = new LinearLayout(mContext);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = DpUtil.dp2px(16);
        btnRow.setLayoutParams(rowLp);

        TextView btnRetry = buildBtn("重试");
        btnRetry.setOnClickListener(v -> {
            hideErrorView();
            if (mWebView != null) {
                String reload = !TextUtils.isEmpty(url) ? url : mInitialUrl;
                if (!TextUtils.isEmpty(reload)) {
                    mWebView.loadUrl(reload);
                } else {
                    mWebView.reload();
                }
            }
        });
        btnRow.addView(btnRetry);

        TextView btnOpen = buildBtn("用浏览器打开");
        LinearLayout.LayoutParams openLp = (LinearLayout.LayoutParams) btnOpen.getLayoutParams();
        openLp.leftMargin = DpUtil.dp2px(12);
        btnOpen.setLayoutParams(openLp);
        btnOpen.setOnClickListener(v -> {
            String openUrl = !TextUtils.isEmpty(url) ? url : mInitialUrl;
            if (TextUtils.isEmpty(openUrl)) {
                return;
            }
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse(openUrl));
                startActivity(intent);
            } catch (Exception e) {
                ToastUtil.show("无法打开浏览器");
            }
        });
        btnRow.addView(btnOpen);

        wrap.addView(btnRow);

        mErrorView = wrap;
        rootView.addView(mErrorView);
    }

    private TextView buildBtn(String text) {
        TextView tv = new TextView(mContext);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(14);
        tv.setPadding(DpUtil.dp2px(14), DpUtil.dp2px(10), DpUtil.dp2px(14), DpUtil.dp2px(10));
        tv.setTextColor(0xFFFFFFFF);
        tv.setBackgroundColor(0xFF0BABD1);
        tv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return tv;
    }

    private void hideErrorView() {
        if (mErrorView != null) {
            ViewGroup parent = (ViewGroup) mErrorView.getParent();
            if (parent != null) {
                parent.removeView(mErrorView);
            }
            mErrorView = null;
        }
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent intent) {
        super.onActivityResult(requestCode, resultCode, intent);
        switch (requestCode) {
            case CODE_AUTH://我的认证
            case CODE_FAMILY://我的家族
                if (resultCode == RESULT_OK) {
                    finish();
                }
                break;
        }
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
        Intent intent = new Intent(context, WebViewActivity.class);
        intent.putExtra(Constants.URL, url);
        // 默认使用赛博暗色模式：全站 H5 页面风格统一，避免“白底老页面”割裂
        intent.putExtra(EXTRA_CYBER, true);
        context.startActivity(intent);
    }

    /**
     * 赛博暗色模式打开（登录页的隐私政策/服务协议等）
     */
    public static void forward(Context context, String url, boolean cyber) {
        Intent intent = new Intent(context, WebViewActivity.class);
        intent.putExtra(Constants.URL, url);
        intent.putExtra(EXTRA_CYBER, cyber);
        context.startActivity(intent);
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

    private void applyCyberChrome(LinearLayout rootView, ProgressBar progressBar) {
        if (rootView != null) {
            rootView.setBackgroundResource(R.drawable.bg_cyber_page_root);
        }
        if (progressBar != null) {
            progressBar.setProgressDrawable(getResources().getDrawable(R.drawable.bg_cyber_horizontal_progressbar));
        }
        // 顶部栏（view_title）运行时改成暗色玻璃风
        FrameLayout nav = findViewById(R.id.navigation_bar);
        if (nav != null) {
            nav.setBackgroundColor(Color.TRANSPARENT);
        }
        TextView title = findViewById(R.id.titleView);
        if (title != null) {
            title.setTextColor(getResources().getColor(R.color.cyber_dialog_text_primary));
        }
        ImageView back = findViewById(R.id.btn_back);
        if (back != null) {
            back.setBackgroundResource(R.drawable.bg_cyber_circle_btn);
            back.setImageResource(R.drawable.ic_cyber_back);
            back.setColorFilter(getResources().getColor(R.color.cyber_dialog_accent));
        }
    }

    private void applyCyberContentCss(WebView webView) {
        if (webView == null) return;
        // 兜底：给 H5 页面注入暗色 CSS（不改业务逻辑，仅做视觉统一）
        String js = "(function(){"
                + "try{"
                + "var id='__cyber_style__';"
                + "var s=document.getElementById(id);"
                + "if(!s){"
                + "s=document.createElement('style');"
                + "s.id=id;"
                + "s.type='text/css';"
                + "var href=(location&&location.href)?location.href:'';"
                + "var isAuth=/m=Auth|appapi\\/?Auth|Auth\\b|auth\\b|identity|verify|认证/i.test(href);"
                + "var isLevel=/\\/appapi\\/Level\\//i.test(href)||/\\/appapi\\/Level\\/index/i.test(href);"
                + "var css="
                + "'html,body{background:#0F1322 !important;color:rgba(255,255,255,.88) !important;}' +"
                + "'*{border-color:rgba(255,255,255,.12) !important;}' +"
                + "'a{color:#00E5FF !important;}' +"
                + "'h1,h2,h3,h4,h5,h6,strong,b{color:#FFFFFF !important;}' +"
                + "'p,span,li{color:rgba(255,255,255,.84) !important;}' +"
                + "'img{max-width:100% !important;height:auto !important;}' ;"
                + "if(isAuth){"
                + "css += "
                + "'button,input[type=button],input[type=submit],.btn,.button{border-radius:999px !important;"
                + "background:linear-gradient(90deg,#00E5FF,#A855F7) !important;"
                + "color:#0B0F1C !important;border:0 !important;"
                + "box-shadow:0 10px 28px rgba(0,229,255,.18) !important;}' +"
                + "'input,textarea,select{background:rgba(18,15,34,.78) !important;"
                + "color:#FFFFFF !important;border:1px solid rgba(0,229,255,.18) !important;"
                + "border-radius:14px !important;outline:none !important;}' +"
                + "'div,section,article,main{background-color:transparent !important;}' +"
                // 认证引导页主插图：液态玻璃卡容器（带流光与呼吸发光）
                + "'.cyber-hero-wrap{position:relative;display:block;width:82vw;max-width:520px;margin:22px auto 10px;"
                + "padding:12px;border-radius:22px;overflow:hidden;"
                + "background:linear-gradient(180deg,rgba(255,255,255,.10),rgba(255,255,255,.04));"
                + "border:1px solid rgba(255,255,255,.16);"
                + "box-shadow:0 22px 60px rgba(0,0,0,.45),0 0 0 1px rgba(0,229,255,.12) inset;"
                + "-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);"
                + "animation:cyberPulse 3.6s ease-in-out infinite;}' +"
                + "'.cyber-hero-wrap::before{content:\"\";position:absolute;inset:-40%;"
                + "background:linear-gradient(120deg,transparent 0%,rgba(0,229,255,.22) 20%,rgba(168,85,247,.18) 40%,transparent 60%);"
                + "transform:translateX(-35%) rotate(10deg);"
                + "filter:blur(10px);opacity:.0;animation:cyberSheen 2.8s ease-in-out infinite;}' +"
                + "'.cyber-hero-wrap::after{content:\"\";position:absolute;inset:0;"
                + "background:radial-gradient(closest-side at 30% 20%,rgba(0,229,255,.14),transparent 60%),"
                + "radial-gradient(closest-side at 70% 30%,rgba(168,85,247,.10),transparent 65%);"
                + "opacity:.85;pointer-events:none;}' +"
                + "'.cyber-hero-wrap img{display:block;width:100% !important;height:auto !important;border-radius:16px;position:relative;z-index:1;}' +"
                + "'@keyframes cyberSheen{0%{opacity:0;transform:translateX(-35%) rotate(10deg);}15%{opacity:.9;}55%{opacity:.0;transform:translateX(45%) rotate(10deg);}100%{opacity:0;transform:translateX(45%) rotate(10deg);}}' +"
                + "'@keyframes cyberPulse{0%,100%{box-shadow:0 22px 60px rgba(0,0,0,.45),0 0 0 1px rgba(0,229,255,.12) inset;}50%{box-shadow:0 26px 70px rgba(0,0,0,.52),0 0 0 1px rgba(0,229,255,.22) inset;}}' ;"
                + "}"
                + "if(isLevel){"
                + "css += "
                + "'body{background:#0F1322 !important;}' +"
                + "'.main{background:transparent !important;padding:0 !important;}' +"
                + "'.tab{margin:14px 16px 10px !important;}' +"
                + "'.tab ul{display:flex !important;gap:8px !important;background:linear-gradient(180deg,rgba(255,255,255,.10),rgba(255,255,255,.05)) !important;"
                + "border:1px solid rgba(255,255,255,.14) !important;border-radius:999px !important;padding:6px !important;"
                + "box-shadow:0 18px 45px rgba(0,0,0,.35) !important;-webkit-backdrop-filter:blur(10px) !important;backdrop-filter:blur(10px) !important;}' +"
                + "'.tab ul li{flex:1 !important;text-align:center !important;color:rgba(255,255,255,.66) !important;font-weight:700 !important;letter-spacing:.5px !important;}' +"
                + "'.tab ul li.on{color:#00E5FF !important;text-shadow:0 0 18px rgba(0,229,255,.22) !important;}' +"
                + "'.tab_line{height:3px !important;border-radius:3px !important;margin:6px auto 0 !important;width:34px !important;background:linear-gradient(90deg,#00E5FF,#A855F7) !important;opacity:.85 !important;}' +"
                + "'.top-body{background:transparent !important;padding:0 0 18px !important;}' +"
                + "'.top-body .level{margin:0 16px 12px !important;border-radius:22px !important;overflow:hidden !important;"
                + "background:linear-gradient(180deg,rgba(255,255,255,.10),rgba(255,255,255,.04)) !important;"
                + "border:1px solid rgba(255,255,255,.16) !important;"
                + "box-shadow:0 22px 60px rgba(0,0,0,.45),0 0 0 1px rgba(0,229,255,.12) inset !important;"
                + "-webkit-backdrop-filter:blur(10px) !important;backdrop-filter:blur(10px) !important;}' +"
                + "'.top-body .speed{padding:14px 14px 16px !important;}' +"
                + "'.top-body .info{display:flex !important;align-items:center !important;gap:12px !important;}' +"
                + "'.top-body .name{width:58px !important;height:58px !important;border-radius:999px !important;overflow:hidden !important;"
                + "box-shadow:0 0 0 2px rgba(0,229,255,.22),0 0 28px rgba(0,229,255,.12) !important;}' +"
                + "'.top-body .name img{width:100% !important;height:100% !important;object-fit:cover !important;}' +"
                + "'.top-body .avatar_bg{display:none !important;}' +"
                + "'.top-body .tip{margin-left:auto !important;padding:8px 12px !important;border-radius:999px !important;"
                + "background:linear-gradient(90deg,rgba(0,229,255,.22),rgba(168,85,247,.18)) !important;"
                + "border:1px solid rgba(0,229,255,.20) !important;color:#FFFFFF !important;font-weight:800 !important;}' +"
                + "'.level_val{margin-top:10px !important;color:rgba(255,255,255,.78) !important;}' +"
                + "'.level_jindu{margin-top:10px !important;}' +"
                + "'.levelnp{background:rgba(255,255,255,.08) !important;border:1px solid rgba(255,255,255,.12) !important;border-radius:999px !important;overflow:hidden !important;}' +"
                + "'.leveln{height:10px !important;border-radius:999px !important;background:linear-gradient(90deg,#00E5FF,#A855F7) !important;"
                + "box-shadow:0 0 18px rgba(0,229,255,.18) !important;}' +"
                + "'.privilege{margin:0 16px 12px !important;border-radius:20px !important;"
                + "background:linear-gradient(180deg,rgba(255,255,255,.08),rgba(255,255,255,.04)) !important;"
                + "border:1px solid rgba(255,255,255,.14) !important;"
                + "box-shadow:0 18px 45px rgba(0,0,0,.35) !important;-webkit-backdrop-filter:blur(10px) !important;backdrop-filter:blur(10px) !important;}' +"
                + "'.privilege .title{padding:14px 14px 10px !important;text-align:center !important;"
                + "color:rgba(255,255,255,.92) !important;font-weight:800 !important;}' +"
                + "'.privilege .title img{display:none !important;}' +"
                + "'.privilege ul{display:flex !important;gap:10px !important;padding:0 14px 14px !important;}' +"
                + "'.privilege ul li{flex:1 !important;border-radius:16px !important;background:rgba(0,0,0,.22) !important;"
                + "border:1px solid rgba(0,229,255,.14) !important;padding:12px 10px !important;}' +"
                + "'.privilege ul li img{width:54px !important;height:54px !important;filter:drop-shadow(0 8px 18px rgba(0,229,255,.10)) !important;}' +"
                + "'.privilege_t{margin-top:8px !important;color:rgba(255,255,255,.82) !important;font-weight:700 !important;}' ;"
                + "}"
                + "s.innerHTML=css;"
                + "document.head.appendChild(s);"
                + "}"
                // 认证引导页大图替换：把顶部最大那张插图替换为更赛博的证件卡 SVG
                + "try{"
                + "var href2=(location&&location.href)?location.href:'';"
                + "var isAuth2=/m=Auth|appapi\\/?Auth|Auth\\b|auth\\b|identity|verify|认证/i.test(href2);"
                + "if(isAuth2){"
                + "var txt=(document.body&&document.body.innerText)?document.body.innerText:'';"
                + "var hit=/立即认证|身份认证|申请认证|认证/.test(txt);"
                + "if(hit){"
                + "var imgs=[].slice.call(document.images||[]);"
                + "var best=null,bestArea=0;"
                + "for(var i=0;i<imgs.length;i++){"
                + "var im=imgs[i];"
                + "if(!im||!im.getBoundingClientRect) continue;"
                + "var r=im.getBoundingClientRect();"
                + "if(r.top>window.innerHeight*0.75) continue;"
                + "var area=(r.width||0)*(r.height||0);"
                + "if(area>bestArea){bestArea=area;best=im;}"
                + "}"
                + "if(best && bestArea>30000){"
                + "var wrap=best.parentElement;"
                + "if(!wrap || !wrap.classList || !wrap.classList.contains('cyber-hero-wrap')){"
                + "wrap=document.createElement('div');"
                + "wrap.className='cyber-hero-wrap';"
                + "best.parentNode.insertBefore(wrap,best);"
                + "wrap.appendChild(best);"
                + "}"
                + "var svg='<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 640 360\">"
                + "<defs><linearGradient id=\"g\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
                + "<stop offset=\"0\" stop-color=\"#00E5FF\"/><stop offset=\"1\" stop-color=\"#A855F7\"/>"
                + "</linearGradient>"
                + "<linearGradient id=\"c\" x1=\"0\" y1=\"0\" x2=\"0\" y2=\"1\">"
                + "<stop offset=\"0\" stop-color=\"#1B2140\"/><stop offset=\"1\" stop-color=\"#0C0F1C\"/>"
                + "</linearGradient></defs>"
                + "<rect x=\"70\" y=\"60\" rx=\"28\" ry=\"28\" width=\"500\" height=\"240\" fill=\"url(#c)\" stroke=\"url(#g)\" stroke-width=\"6\"/>"
                + "<rect x=\"110\" y=\"105\" rx=\"18\" ry=\"18\" width=\"170\" height=\"150\" fill=\"#0F1322\" stroke=\"#22FFFFFF\" stroke-width=\"2\"/>"
                + "<circle cx=\"195\" cy=\"155\" r=\"34\" fill=\"#00E5FF\" opacity=\".25\"/>"
                + "<path d=\"M175 168c10-14 30-14 40 0\" fill=\"none\" stroke=\"#00E5FF\" stroke-width=\"3\" opacity=\".85\"/>"
                + "<circle cx=\"195\" cy=\"143\" r=\"12\" fill=\"#00E5FF\" opacity=\".65\"/>"
                + "<rect x=\"310\" y=\"118\" rx=\"10\" ry=\"10\" width=\"220\" height=\"18\" fill=\"#00E5FF\" opacity=\".35\"/>"
                + "<rect x=\"310\" y=\"150\" rx=\"10\" ry=\"10\" width=\"220\" height=\"18\" fill=\"#A855F7\" opacity=\".22\"/>"
                + "<rect x=\"310\" y=\"182\" rx=\"10\" ry=\"10\" width=\"180\" height=\"18\" fill=\"#00E5FF\" opacity=\".22\"/>"
                + "<path d=\"M106 104h40M106 256h40M494 104h40M494 256h40\" stroke=\"#00E5FF\" stroke-width=\"4\" opacity=\".35\"/>"
                + "</svg>';"
                + "best.src='data:image/svg+xml;charset=utf-8,'+encodeURIComponent(svg);"
                + "best.style.borderRadius='16px';"
                + "best.style.boxShadow='none';"
                + "best.style.filter='saturate(1.12)';"
                + "}"
                + "}"
                + "}"
                + "}catch(e){}"
                + "document.documentElement.style.background='#0F1322';"
                + "document.body.style.background='#0F1322';"
                + "}catch(e){}"
                + "})();";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            webView.evaluateJavascript(js, null);
        } else {
            webView.loadUrl("javascript:" + js);
        }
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
