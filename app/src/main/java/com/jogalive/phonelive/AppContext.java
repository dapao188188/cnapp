package com.jogalive.phonelive;

import android.text.TextUtils;

import com.fm.openinstall.OpenInstall;
import com.hjq.toast.ToastUtils;
import com.hjq.toast.config.IToastInterceptor;
import com.meihu.beautylibrary.MHSDK;
import com.mob.MobSDK;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.utils.DecryptUtil;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.UmengUtil;
import com.yunbao.im.utils.ImMessageUtil;
import com.yunbao.im.utils.TradeReminderManager;


/**
 * Created by cxf on 2017/8/3.
 */

public class AppContext extends CommonAppContext {

    private boolean mBeautyInited;

    @Override
    public void onCreate() {
        super.onCreate();
        ToastUtils.init(this);
        ToastUtils.setInterceptor(new IToastInterceptor() {
            @Override
            public boolean intercept(CharSequence charSequence) {
                return !CommonAppContext.getInstance().isFront();
            }
        });
        LogUtil.setDeBug(BuildConfig.DEBUG);
    }

    public static void initSdk() {
        CommonAppContext context = CommonAppContext.getInstance();
        if (BuildConfig.DEBUG) {
            LogUtil.e("应用签名：" + context.getAppSignature());
            //L.e("facebook散列秘钥------>" + context.getFacebookHashKey());
        }
        //初始化ShareSdk
        MobSDK.init(context);
        MobSDK.submitPolicyGrantResult(true);
        //初始化IM
        ImMessageUtil.getInstance().init();
        // 初始化交易提醒（消息列表入口 + 60s 提示）
        TradeReminderManager.init();
        //初始化友盟统计
        UmengUtil.init(context, BuildConfig.DEBUG);
        //OpenInstall
        OpenInstall.init(context);
    }

    /**
     * 初始化美狐
     */
    public void initBeautySdk(String beautyAppId, String beautyKey) {
        if (!TextUtils.isEmpty(beautyAppId) && !TextUtils.isEmpty(beautyKey)) {
            if (!mBeautyInited) {
                mBeautyInited = true;
                if (CommonAppConfig.isYunBaoApp()) {
                    beautyAppId = DecryptUtil.decrypt(beautyAppId);
                    beautyKey = DecryptUtil.decrypt(beautyKey);
                }
                MHSDK.init(this, beautyAppId, beautyKey);
                CommonAppConfig.getInstance().setMhBeautyEnable(true);
                LogUtil.e("美狐初始化----AppId--->" + beautyAppId + "---AppKey--->" + beautyKey);
            }
        } else {
            CommonAppConfig.getInstance().setMhBeautyEnable(false);
        }
    }

    @Override
    public void startInitSdk() {
        initSdk();
    }

}
