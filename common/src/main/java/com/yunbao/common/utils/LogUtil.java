package com.yunbao.common.utils;

import android.text.TextUtils;
import android.util.Log;
import java.io.File;
import java.io.FileWriter;

/**
 * Created by cxf on 2017/8/3.
 */

public class LogUtil {

    private final static String TAG = "jogalive log ---> ";

    private static boolean mIsDebug;

    public static void setDeBug(boolean isDebug) {
        mIsDebug = isDebug;
    }

    public static void e(String s) {
        e(TAG, s);
    }

    public static void e(String tag, String s) {
        if (mIsDebug) {
            Log.e(tag, s);
        }
    }

    public static void print(File file, String content) {
        if (file == null || TextUtils.isEmpty(content)) {
            return;
        }
        FileWriter writer = null;
        try {
            writer = new FileWriter(file, true);
            writer.write(content);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                if (writer != null) {
                    writer.close();
                }
            } catch (Exception e1) {
                e1.printStackTrace();
            }
        }
    }

}
