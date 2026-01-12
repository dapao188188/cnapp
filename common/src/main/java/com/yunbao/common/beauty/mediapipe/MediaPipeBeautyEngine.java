package com.yunbao.common.beauty.mediapipe;

import android.content.Context;
import com.yunbao.common.BuildConfig;
import com.yunbao.common.beauty.BeautyEngineType;
import com.yunbao.common.beauty.BeautyParams;
import com.yunbao.common.beauty.IBeautyEngine;
import com.yunbao.common.utils.LogUtil;

/**
 * Google MediaPipe 美颜引擎（全量重构）
 *
 * 阶段1：仅做“强可见差异”的 GPU baseline shader，验证 ZEGO 预览/开播链路。
 * 阶段2+：接入 MediaPipe Face Landmarker / Segmentation，完成 A/B/C/D 全套。
 */
public class MediaPipeBeautyEngine implements IBeautyEngine {

    private static final String TAG = "MediaPipeBeautyEngine";

    private boolean mEnabled = true;
    private BeautyParams mParams = new BeautyParams();
    private MpBaselineRenderer mRenderer;

    @Override
    public void init(Context context) {
        mRenderer = new MpBaselineRenderer();
        mRenderer.init();
        LogUtil.e(TAG, "init done (stage1 baseline)");
    }

    @Override
    public int processFrame(int textureId, int width, int height) {
        if (!mEnabled || mRenderer == null) {
            return textureId;
        }
        // 阶段1：参数映射到“非常明显”的调色/对比
        // whiten -> brightness, sharpen -> contrast, rosy -> warm, smooth -> extra sharpen（临时借用）
        float whiten01 = clamp01(mParams.whiten / 100f);
        float sharpen01 = clamp01(mParams.sharpen / 100f);
        float rosy01 = clamp01(mParams.rosy / 100f);
        float smooth01 = clamp01(mParams.smooth / 100f);
        float any01 = whiten01 + sharpen01 + rosy01 + smooth01;

        // brightness：0..+0.28（很明显）
        float brightness = whiten01 * 0.28f;
        // contrast：1.0..2.2（很明显）
        float contrast = 1.0f + sharpen01 * 1.2f;
        // warm：0..1
        float warm = rosy01;
        // extra sharpen：0..1（smooth 临时借用，后续阶段2换成真正磨皮）
        float extraSharpen = smooth01;
        // Debug：当任意滑杆>0 时，在处理结果上叠一个红色边框，肉眼验证“预览是否吃到处理后纹理”
        float debugBorder = (BuildConfig.DEBUG && any01 > 0.01f) ? 1.0f : 0.0f;

        try {
            return mRenderer.process(textureId, width, height, brightness, contrast, warm, extraSharpen, debugBorder);
        } catch (Throwable t) {
            LogUtil.e(TAG, "process fail: " + t.getMessage());
            return textureId;
        }
    }

    @Override
    public void setBeautyParams(BeautyParams params) {
        if (params == null) return;
        params.clamp();
        mParams = new BeautyParams(params);
    }

    @Override
    public void enable(boolean enabled) {
        mEnabled = enabled;
    }

    @Override
    public void release() {
        try {
            if (mRenderer != null) {
                mRenderer.release();
                mRenderer = null;
            }
        } catch (Throwable ignore) {
        }
    }

    @Override
    public BeautyEngineType getType() {
        return BeautyEngineType.MEDIAPIPE;
    }

    private static float clamp01(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }
}



