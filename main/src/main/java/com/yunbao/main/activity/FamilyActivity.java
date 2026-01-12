package com.yunbao.main.activity;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.interfaces.ActivityResultCallback;
import com.yunbao.common.utils.ActivityResultUtil;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.main.R;

/**
 * Created by cxf on 2018/9/25.
 */

public class FamilyActivity extends AbsActivity {

    private ProgressBar mProgressBar;
    private WebView mWebView;
    private View mBtnCreate;

    @Override
    protected boolean isStatusBarWhite() {
        return true;
    }

    @Override
    protected int getLayoutId() {
        return R.layout.activity_family;
    }

    @Override
    protected void main() {
        // title bar 已切换为 view_title_cyber_common，右侧使用 tv_record 作为“创建家族”
        mBtnCreate = findViewById(R.id.tv_record);
        mBtnCreate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ActivityResultUtil.startActivityForResult(FamilyActivity.this, new Intent(mContext, FamilyApplyActivity.class), new ActivityResultCallback() {
                    @Override
                    public void onSuccess(Intent intent) {
                        finish();
                    }
                });
            }
        });
        if (mBtnCreate instanceof android.widget.TextView) {
            android.widget.TextView tv = (android.widget.TextView) mBtnCreate;
            tv.setText(getString(R.string.a_064));
            tv.setVisibility(View.INVISIBLE);
        }
        String url = CommonAppConfig.getHtmlUrl(getIntent().getStringExtra(Constants.URL));
        LogUtil.e("H5---> " + url);
        if (!TextUtils.isEmpty(url) && url.contains("index")) {
            if (mBtnCreate != null && mBtnCreate.getVisibility() != View.VISIBLE) {
                mBtnCreate.setVisibility(View.VISIBLE);
            }
        }
        LinearLayout rootView = (LinearLayout) findViewById(R.id.rootView);
        mProgressBar = (ProgressBar) findViewById(R.id.progressbar);
        mWebView = new WebView(mContext);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        params.topMargin = DpUtil.dp2px(1);
        mWebView.setLayoutParams(params);
        mWebView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        mWebView.setBackgroundColor(Color.TRANSPARENT);
        rootView.addView(mWebView);
        mWebView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                LogUtil.e("H5-------->" + url);
                if (url.startsWith("familyindex://")) {
                    url = url.substring("familyindex://".length());
                    url = url.replace("host", CommonAppConfig.HOST);
                    FamilyActivity.forward(mContext, url);
                    finish();
                } else {
                    view.loadUrl(url);
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                setTitle(view.getTitle());
                applyCyberFamilyCss(view, url);
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                LogUtil.e("H5-----onPageStarted--->" + url);
                if (!TextUtils.isEmpty(url)&&url.contains("index")) {
                    if (mBtnCreate != null && mBtnCreate.getVisibility() != View.VISIBLE) {
                        mBtnCreate.setVisibility(View.VISIBLE);
                    }
                } else {
                    if (mBtnCreate != null && mBtnCreate.getVisibility() == View.VISIBLE) {
                        mBtnCreate.setVisibility(View.INVISIBLE);
                    }
                }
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
        });
        WebSettings webSettings = mWebView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                webSettings.setForceDark(WebSettings.FORCE_DARK_ON);
            } catch (Throwable ignore) {
            }
        }
        mWebView.loadUrl(url);
    }

    private void applyCyberFamilyCss(WebView webView, String url) {
        if (webView == null) return;
        if (TextUtils.isEmpty(url)) return;
        String u = url.toLowerCase();
        if (!u.contains("/appapi/family/")) {
            return;
        }
        String js = "(function(){try{"
                + "var id='cyber_family_css';"
                + "if(document.getElementById(id)) return;"
                + "var s=document.createElement('style');s.id=id;s.type='text/css';"
                + "s.appendChild(document.createTextNode(`"
                + ":root{--c:#00E5FF;--p:#A855F7;--bg:#0B1020;--card:rgba(255,255,255,.06);--stroke:rgba(255,255,255,.14);--text:rgba(255,255,255,.92);--muted:rgba(255,255,255,.62);}"
                + "html,body{background:var(--bg)!important;color:var(--text)!important;}"
                + "body.attended{background:var(--bg)!important;}"
                + ".attended_top{height:0!important;min-height:0!important;background:none!important;}"
                + ".tab{position:sticky;top:0;z-index:9;background:rgba(11,16,32,.88)!important;backdrop-filter:blur(14px);-webkit-backdrop-filter:blur(14px);border-bottom:1px solid var(--stroke);}"
                + ".tab ul{display:flex!important;justify-content:center!important;gap:18px!important;}"
                + ".tab ul li{color:var(--muted)!important;font-weight:700!important;}"
                + ".tab ul li.on{color:var(--text)!important;}"
                + ".tab ul li .tab_line{height:3px!important;border-radius:999px!important;background:linear-gradient(90deg,var(--c),var(--p))!important;box-shadow:0 0 16px rgba(0,229,255,.35)!important;}"
                + ".list_title{margin:14px 16px 10px!important;color:var(--text)!important;font-weight:800!important;}"
                + ".user-list{width:auto!important;margin:0 16px 16px!important;background:transparent!important;}"
                + ".user-list-fillet{background:transparent!important;}"
                + ".user-list ul li{margin:10px 0!important;padding:14px 14px 14px 76px!important;border-radius:16px!important;background:var(--card)!important;border:1px solid var(--stroke)!important;box-shadow:0 12px 28px rgba(0,0,0,.35)!important;}"
                + ".user-list ul li .thumb{left:14px!important;top:14px!important;width:52px!important;height:52px!important;}"
                + ".user-list ul li .thumb img{border-radius:14px!important;border:1px solid rgba(0,229,255,.28)!important;}"
                + ".user-list ul li .info-title{color:var(--text)!important;font-weight:800!important;}"
                + ".user-list ul li .info-des2{color:var(--muted)!important;}"
                + ".user-list ul li .action{top:28px!important;right:14px!important;}"
                + ".user-list ul li .action .ok{display:inline-flex;align-items:center;justify-content:center;height:30px;padding:0 14px;border-radius:999px;background:linear-gradient(90deg,var(--c),var(--p));color:#0B1020!important;font-weight:800;box-shadow:0 0 18px rgba(0,229,255,.22);}"
                + ".li_empty{margin:16px!important;border-radius:18px!important;background:var(--card)!important;border:1px solid var(--stroke)!important;padding:18px 16px!important;text-align:center!important;}"
                + ".li_empty .title{color:var(--text)!important;font-weight:800!important;}"
                + ".li_empty .des{color:var(--muted)!important;}"
                + "`));document.head.appendChild(s);"
                + "}catch(e){}})();";
        try {
            webView.evaluateJavascript(js, null);
        } catch (Throwable ignore) {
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
                return url.contains("Family/home");
            }
        }
        return false;
    }

    public static void forward(Context context, String url) {
        // 家族中心入口原生化：如果是 index/home，直接打开原生页
        if (!TextUtils.isEmpty(url)) {
            String u = url.toLowerCase();
            if (u.contains("/appapi/family/index") || u.contains("/appapi/family/home")) {
                context.startActivity(new Intent(context, FamilyCenterActivity.class));
                return;
            }
        }
        Intent intent = new Intent(context, FamilyActivity.class);
        intent.putExtra(Constants.URL, url);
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


}
