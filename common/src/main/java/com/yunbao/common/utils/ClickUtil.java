package com.yunbao.common.utils;

import android.os.SystemClock;

/**
 * Created by cxf on 2018/9/29.
 */

public class ClickUtil {

    private static long sLastClickTime;

    public static boolean canClick() {
        // 使用单调时钟，避免用户手动修改系统时间导致“永远不能点击”
        long curTime = SystemClock.elapsedRealtime();
        if (curTime - sLastClickTime < 500) {
            return false;
        }
        sLastClickTime = curTime;
        return true;
    }

}
