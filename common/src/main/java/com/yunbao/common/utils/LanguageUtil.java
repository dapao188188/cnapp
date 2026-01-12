package com.yunbao.common.utils;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.text.TextUtils;
import android.util.DisplayMetrics;

import androidx.core.os.ConfigurationCompat;
import androidx.core.os.LocaleListCompat;

import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;

import java.util.Locale;

/**
 * Created by cxf on 2019/6/5.
 */

public class LanguageUtil {

    private static LanguageUtil instance;
    private String mLanguage;

    public LanguageUtil() {
        mLanguage = SpUtil.getInstance().getStringValue(SpUtil.LANGUAGE);
        if (TextUtils.isEmpty(mLanguage)) {
            getSystemLanguage();
        }
    }


    public static LanguageUtil getInstance() {
        if (instance == null) {
            synchronized (LanguageUtil.class) {
                if (instance == null) {
                    instance = new LanguageUtil();
                }
            }
        }
        return instance;
    }

    /**
     * 根据系统语言初始化默认语言：
     * - 系统语言为中文 => 中文
     * - 其他 => 英文
     */
    private void getSystemLanguage() {
        String lang = Constants.LANG_EN;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            LocaleListCompat listCompat = ConfigurationCompat.getLocales(Resources.getSystem().getConfiguration());
            if (listCompat.size() > 0) {
                Locale locale = listCompat.get(0);
                if (locale != null) {
                    String language = locale.getLanguage();
                    if (!TextUtils.isEmpty(language) && language.toLowerCase().startsWith("zh")) {
                        lang = Constants.LANG_ZH;
                    }
                }
            }
        } else {
            Locale locale = Locale.getDefault();
            if (locale != null) {
                String language = locale.getLanguage();
                if (!TextUtils.isEmpty(language) && language.toLowerCase().startsWith("zh")) {
                    lang = Constants.LANG_ZH;
                }
            }
        }
        setLanguage(lang);
    }

    /**
     * 设置语言
     */
    private static void setConfiguration(Context context) {
        // 注意：attachBaseContext 阶段 CommonAppContext/SpUtil 可能还不可用
        Locale targetLocale = getLanguageLocale(context);
        Resources resources = context.getResources();
        Configuration configuration = resources.getConfiguration();
        configuration.setLocale(targetLocale);
        DisplayMetrics dm = resources.getDisplayMetrics();
        resources.updateConfiguration(configuration, dm);//语言更换生效的代码!
    }


    public static Locale getLanguageLocale() {
        String lang = LanguageUtil.getInstance().getLanguage();
        if (!TextUtils.isEmpty(lang)) {
            if (Constants.LANG_ZH.equals(lang)) {
                return Locale.SIMPLIFIED_CHINESE;
            } else if (Constants.LANG_EN.equals(lang)) {
                return Locale.US;
            }
        }
        return Locale.SIMPLIFIED_CHINESE;
    }

    /**
     * 启动早期（attachBaseContext）专用：直接从 baseContext 读取语言设置，避免依赖 CommonAppContext/SpUtil。
     */
    private static Locale getLanguageLocale(Context context) {
        String lang = readLanguageFromPrefs(context);
        if (TextUtils.isEmpty(lang)) {
            // 没有持久化语言时：按系统语言决定默认值（不写入本地，避免启动期依赖链）
            lang = isSystemZh() ? Constants.LANG_ZH : Constants.LANG_EN;
        }
        if (Constants.LANG_ZH.equals(lang)) {
            return Locale.SIMPLIFIED_CHINESE;
        }
        // 其他一律按英文
        return Locale.US;
    }

    private static String readLanguageFromPrefs(Context context) {
        if (context == null) {
            return null;
        }
        try {
            SharedPreferences sp = context.getSharedPreferences("SharedPreferences", Context.MODE_PRIVATE);
            return sp != null ? sp.getString(SpUtil.LANGUAGE, "") : "";
        } catch (Throwable ignore) {
            return "";
        }
    }

    private static boolean isSystemZh() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                LocaleListCompat listCompat = ConfigurationCompat.getLocales(Resources.getSystem().getConfiguration());
                if (listCompat.size() > 0) {
                    Locale locale = listCompat.get(0);
                    if (locale != null) {
                        String language = locale.getLanguage();
                        return !TextUtils.isEmpty(language) && language.toLowerCase().startsWith("zh");
                    }
                }
            } else {
                Locale locale = Locale.getDefault();
                if (locale != null) {
                    String language = locale.getLanguage();
                    return !TextUtils.isEmpty(language) && language.toLowerCase().startsWith("zh");
                }
            }
        } catch (Throwable ignore) {
        }
        return false;
    }


    public void updateLanguage(String language) {
        setLanguage(language);
        setConfiguration(CommonAppContext.getInstance());
    }


    public static Context attachBaseContext(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            return createConfigurationResources(context);
        } else {
            setConfiguration(context);
            return context;
        }
    }

    @TargetApi(Build.VERSION_CODES.N)
    private static Context createConfigurationResources(Context context) {
        Resources resources = context.getResources();
        Configuration configuration = resources.getConfiguration();
        Locale locale = getLanguageLocale(context);
        configuration.setLocale(locale);
        return context.createConfigurationContext(configuration);
    }

    public String getLanguage() {
        if (TextUtils.isEmpty(mLanguage)) {
            mLanguage = SpUtil.getInstance().getStringValue(SpUtil.LANGUAGE);
            if (TextUtils.isEmpty(mLanguage)) {
                getSystemLanguage();
            }
        }
        return mLanguage;
    }

    public void setLanguage(String language) {
        mLanguage = language;
        SpUtil.getInstance().setStringValue(SpUtil.LANGUAGE, language);
    }

    public static boolean isZh() {
        return Constants.LANG_ZH.equals(LanguageUtil.getInstance().getLanguage());
    }

    public static boolean isEn() {
        return Constants.LANG_EN.equals(LanguageUtil.getInstance().getLanguage());
    }
}
