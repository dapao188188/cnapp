package com.yunbao.common.beauty.gpupixel;

import android.content.Context;
import androidx.annotation.Nullable;
import com.pixpark.gpupixel.FaceDetector;
import com.pixpark.gpupixel.GPUPixel;
import com.pixpark.gpupixel.GPUPixelFilter;
import com.pixpark.gpupixel.GPUPixelSinkRawData;
import com.pixpark.gpupixel.GPUPixelSourceRawData;
import com.yunbao.common.beauty.BeautyEngineType;
import com.yunbao.common.beauty.BeautyParams;
import com.yunbao.common.beauty.IRawBeautyEngine;

/**
 * GPUPixel 美颜引擎（RAW_DATA 链路）
 *
 * 输入：RGBA byte[]（width*height*4）
 * 输出：I420 byte[]（width*height*3/2）
 *
 * 说明：
 * - 适配 ZEGO “自定义采集 RAW_DATA”链路，确保预览/开播都能看到效果。
 * - 功能：磨皮/美白（BeautyFaceFilter）+ 大眼/瘦脸（FaceReshapeFilter）+ 口红/腮红（Lipstick/Blusher）
 * - 红润/锐化：用 RGB/Contrast 做近似增强（保证肉眼可见），后续可再细化。
 */
public class GPUPixelBeautyEngine implements IRawBeautyEngine {

    private boolean mEnabled = true;
    private BeautyParams mParams = new BeautyParams();

    private GPUPixelSourceRawData mSource;
    private GPUPixelSinkRawData mSink;
    private FaceDetector mFaceDetector;

    private GPUPixelFilter mBlusher;
    private GPUPixelFilter mLipstick;
    private GPUPixelFilter mBeautyFace;
    private GPUPixelFilter mReshape;
    private GPUPixelFilter mRgb;
    private GPUPixelFilter mContrast;

    @Override
    public void init(Context context) {
        // 初始化资源（会把 AAR assets 拷贝到外部目录并设置资源路径）
        GPUPixel.Init(context.getApplicationContext());

        // 构建处理链
        mSource = GPUPixelSourceRawData.Create();
        mSink = GPUPixelSinkRawData.Create();
        mFaceDetector = FaceDetector.Create();

        mBlusher = GPUPixelFilter.Create(GPUPixelFilter.BLUSHER_FILTER);
        mLipstick = GPUPixelFilter.Create(GPUPixelFilter.LIPSTICK_FILTER);
        mBeautyFace = GPUPixelFilter.Create(GPUPixelFilter.BEAUTY_FACE_FILTER);
        mReshape = GPUPixelFilter.Create(GPUPixelFilter.FACE_RESHAPE_FILTER);
        mRgb = GPUPixelFilter.Create(GPUPixelFilter.RGB_FILTER);
        mContrast = GPUPixelFilter.Create(GPUPixelFilter.CONTRAST_FILTER);

        // Source -> Blusher -> Lipstick -> Beauty -> Reshape -> RGB(rosy) -> Contrast(sharpen) -> Sink
        mSource.AddSink(mBlusher);
        mBlusher.AddSink(mLipstick);
        mLipstick.AddSink(mBeautyFace);
        mBeautyFace.AddSink(mReshape);
        mReshape.AddSink(mRgb);
        mRgb.AddSink(mContrast);
        mContrast.AddSink(mSink);

        applyParams();
    }

    @Override
    public int processFrame(int textureId, int width, int height) {
        // GPUPixel 走 RAW_DATA 链路，不走纹理前处理。返回输入纹理即可。
        return textureId;
    }

    @Override
    public void setBeautyParams(BeautyParams params) {
        if (params == null) return;
        params.clamp();
        mParams = new BeautyParams(params);
        applyParams();
    }

    @Override
    public void enable(boolean enabled) {
        mEnabled = enabled;
        applyParams();
    }

    @Override
    public void release() {
        try {
            if (mSource != null) {
                mSource.RemoveAllSinks();
            }
        } catch (Throwable ignore) {
        }
        try { if (mContrast != null) mContrast.Destroy(); } catch (Throwable ignore) {}
        try { if (mRgb != null) mRgb.Destroy(); } catch (Throwable ignore) {}
        try { if (mReshape != null) mReshape.Destroy(); } catch (Throwable ignore) {}
        try { if (mBeautyFace != null) mBeautyFace.Destroy(); } catch (Throwable ignore) {}
        try { if (mLipstick != null) mLipstick.Destroy(); } catch (Throwable ignore) {}
        try { if (mBlusher != null) mBlusher.Destroy(); } catch (Throwable ignore) {}
        try { if (mSink != null) mSink.Destroy(); } catch (Throwable ignore) {}
        try { if (mFaceDetector != null) mFaceDetector.destroy(); } catch (Throwable ignore) {}

        mSource = null;
        mSink = null;
        mFaceDetector = null;
        mBlusher = null;
        mLipstick = null;
        mBeautyFace = null;
        mReshape = null;
        mRgb = null;
        mContrast = null;
    }

    @Override
    public BeautyEngineType getType() {
        return BeautyEngineType.GPUPIXEL;
    }

    @Override
    @Nullable
    public byte[] processRgbaToI420(byte[] rgba, int width, int height) {
        if (rgba == null || width <= 0 || height <= 0) return null;
        if (mSource == null || mSink == null || mFaceDetector == null) return null;

        // 1) 人脸关键点检测（用于大眼/瘦脸/美妆）
        float[] landmarks = mFaceDetector.detect(
                rgba,
                width,
                height,
                width * 4,
                FaceDetector.GPUPIXEL_MODE_FMT_VIDEO,
                FaceDetector.GPUPIXEL_FRAME_TYPE_RGBA
        );
        if (landmarks == null) landmarks = new float[0];
        try {
            if (mReshape != null) mReshape.SetProperty("face_landmark", landmarks);
            if (mLipstick != null) mLipstick.SetProperty("face_landmark", landmarks);
            if (mBlusher != null) mBlusher.SetProperty("face_landmark", landmarks);
        } catch (Throwable ignore) {
        }

        // 2) 输入帧并处理（GPUPixel 内部会跑 OpenGL 管线）
        try {
            mSource.ProcessData(rgba, width, height, width * 4, GPUPixelSourceRawData.FRAME_TYPE_RGBA);
            // 3) 输出 I420（内部 glReadPixels + libyuv 转换）
            return mSink.GetI420Buffer();
        } catch (Throwable ignore) {
            return null;
        }
    }

    private void applyParams() {
        if (mBeautyFace == null || mReshape == null || mRgb == null || mContrast == null
                || mLipstick == null || mBlusher == null) {
            return;
        }

        // enabled=false 时将所有强度归零，但仍走管线保证视频不断（避免“关美颜=没画面”）
        float smooth01 = mEnabled ? clamp01(mParams.smooth / 100f) : 0f;
        float whiten01 = mEnabled ? clamp01(mParams.whiten / 100f) : 0f;
        float rosy01 = mEnabled ? clamp01(mParams.rosy / 100f) : 0f;
        float sharpen01 = mEnabled ? clamp01(mParams.sharpen / 100f) : 0f;
        float bigEye01 = mEnabled ? clamp01(mParams.bigEye / 100f) : 0f;
        float thinFace01 = mEnabled ? clamp01(mParams.thinFace / 100f) : 0f;

        // 磨皮/美白：0..1（GPUPixel 注册的范围为 -1..1，这里只用正向）
        try {
            mBeautyFace.SetProperty("skin_smoothing", smooth01);
            mBeautyFace.SetProperty("whiteness", whiten01);
        } catch (Throwable ignore) {
        }

        // 大眼/瘦脸：建议使用“较小 delta”，避免过度变形；确保肉眼可见
        // bigEye: 0..0.16, thinFace: 0..0.12
        try {
            mReshape.SetProperty("big_eye", bigEye01 * 0.16f);
            mReshape.SetProperty("thin_face", thinFace01 * 0.12f);
        } catch (Throwable ignore) {
        }

        // 红润：用两段叠加，让效果更“明显”
        // 1) 腮红（需要关键点时效果更好）
        try {
            mBlusher.SetProperty("blend_level", rosy01 * 0.65f);
        } catch (Throwable ignore) {
        }
        // 2) RGB 微调：偏暖
        try {
            float red = 1.0f + rosy01 * 0.18f;
            float green = 1.0f + rosy01 * 0.04f;
            float blue = 1.0f - rosy01 * 0.08f;
            mRgb.SetProperty("redAdjustment", red);
            mRgb.SetProperty("greenAdjustment", green);
            mRgb.SetProperty("blueAdjustment", blue);
        } catch (Throwable ignore) {
        }

        // 锐化：用对比度增强近似（可见但不至于炸）
        try {
            float contrast = 1.0f + sharpen01 * 0.65f; // 1.0 .. 1.65
            mContrast.SetProperty("contrast", contrast);
        } catch (Throwable ignore) {
        }

        // 美妆：口红默认关闭（后续可加 UI）；这里先用 whiten 轻微带一点，避免突然变色
        try {
            float lip = 0f;
            mLipstick.SetProperty("blend_level", lip);
        } catch (Throwable ignore) {
        }
    }

    private static float clamp01(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }
}


