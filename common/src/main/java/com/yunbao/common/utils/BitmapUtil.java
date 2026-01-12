package com.yunbao.common.utils;

import android.content.ContentValues;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.provider.MediaStore;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;

import org.apache.commons.io.IOUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.ref.SoftReference;

/**
 * Created by cxf on 2018/6/22.
 */

public class BitmapUtil {

    private static BitmapUtil sInstance;
    private Resources mResources;
    private BitmapFactory.Options mOptions;

    private BitmapUtil() {
        mResources = CommonAppContext.getInstance().getResources();
        mOptions = new BitmapFactory.Options();
        mOptions.inPreferredConfig = Bitmap.Config.RGB_565;
        mOptions.inDither = true;
        mOptions.inSampleSize = 1;
    }

    public static BitmapUtil getInstance() {
        if (sInstance == null) {
            synchronized (BitmapUtil.class) {
                if (sInstance == null) {
                    sInstance = new BitmapUtil();
                }
            }
        }
        return sInstance;
    }


    public Bitmap decodeBitmap(File file) {
        Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
        return new SoftReference<>(bitmap).get();
    }


    public Bitmap decodeBitmap(int imgRes) {
        Bitmap bitmap = null;
        try {
            byte[] bytes = IOUtils.toByteArray(mResources.openRawResource(imgRes));
            bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, mOptions);
        } catch (IOException e) {
            e.printStackTrace();
        }
        return new SoftReference<>(bitmap).get();
    }

    public static Bitmap resizeBitmap(Bitmap originalBitmap, int newWidth, int newHeight) {
        // 1. 创建一个新的Bitmap.Config对象
        Bitmap.Config newConfig = originalBitmap.getConfig();
        if (newConfig == null) {
            newConfig = Bitmap.Config.ARGB_8888;
        }
        // 2. 创建一个新的Bitmap并指定新的宽度和高度
        Bitmap resizedBitmap = Bitmap.createBitmap(newWidth, newHeight, newConfig);

        // 3. 创建一个Canvas并将新的Bitmap传递给它
        Canvas canvas = new Canvas(resizedBitmap);

        // 4. 使用drawBitmap()方法将旧的Bitmap绘制到新的Canvas上
        Rect src = new Rect(0, 0, originalBitmap.getWidth(), originalBitmap.getHeight());
        Rect dst = new Rect(0, 0, newWidth, newHeight);
        canvas.drawBitmap(originalBitmap, src, dst, null);

        return resizedBitmap;
    }

}
