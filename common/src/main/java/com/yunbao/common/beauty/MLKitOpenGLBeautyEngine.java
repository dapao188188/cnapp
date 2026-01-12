package com.yunbao.common.beauty;

import android.content.Context;
import android.graphics.Bitmap;
import android.opengl.GLES20;
import android.os.SystemClock;
import androidx.annotation.Nullable;
import com.yunbao.common.utils.LogUtil;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Google ML Kit + OpenGL 美颜引擎（高级）
 * - ML Kit：低频率检测人脸关键点（轮廓/眼睛）
 * - OpenGL：每帧做大眼/瘦脸（纹理形变）+ 轻微提亮（PoC）
 */
public class MLKitOpenGLBeautyEngine implements IBeautyEngine {

    private static final String TAG = "MLKitOpenGLBeauty";

    // 人脸检测频率：每 N 帧做一次（其余帧用缓存点位）
    private static final int DETECT_INTERVAL_FRAMES = 4;
    private static final int DETECT_MAX_W = 256;

    private Context mContext;
    private BeautyParams mParams = new BeautyParams();
    private boolean mEnabled = true;

    private MLKitFaceDetector mDetector;
    private BeautyGLRenderer mRenderer;

    private final ExecutorService mDetectExecutor = Executors.newSingleThreadExecutor();
    private final AtomicBoolean mDetecting = new AtomicBoolean(false);
    private volatile FacePoints mLastFacePoints;
    private int mFrameCount = 0;

    // readback buffer (RGBA)
    private ByteBuffer mReadBuffer;
    private int mReadW = 0, mReadH = 0;

    @Override
    public void init(Context context) {
        mContext = context.getApplicationContext();
        mDetector = new MLKitFaceDetector(mContext);
        mRenderer = new BeautyGLRenderer();
        mRenderer.init();
    }

    @Override
    public int processFrame(int textureId, int width, int height) {
        if (!mEnabled || mRenderer == null) {
            return textureId;
        }

        // 低频触发检测（异步）
        maybeDetectAsync(textureId, width, height);

        // 每帧使用缓存点位做形变渲染
        try {
            return mRenderer.processTexture(textureId, width, height, mLastFacePoints, mParams);
        } catch (Throwable t) {
            LogUtil.e(TAG, "processTexture fail: " + t.getMessage());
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
            if (mDetector != null) {
                mDetector.release();
                mDetector = null;
            }
        } catch (Throwable ignore) {
        }
        try {
            if (mRenderer != null) {
                mRenderer.release();
                mRenderer = null;
            }
        } catch (Throwable ignore) {
        }
        try {
            mDetectExecutor.shutdownNow();
        } catch (Throwable ignore) {
        }
    }

    @Override
    public BeautyEngineType getType() {
        return BeautyEngineType.ML_KIT_OPENGL;
    }

    private void maybeDetectAsync(final int textureId, final int width, final int height) {
        mFrameCount++;
        if (mFrameCount % DETECT_INTERVAL_FRAMES != 0) {
            return;
        }
        if (mDetector == null) return;
        if (!mDetecting.compareAndSet(false, true)) return;

        // 读取一个缩小版本给 ML Kit（减少开销）
        final int targetW = Math.min(DETECT_MAX_W, width);
        final int targetH = Math.max(1, (int) (height * (targetW / (float) width)));

        final Bitmap bmp;
        try {
            bmp = TextureReadback.readTextureToBitmap(textureId, width, height, targetW, targetH);
        } catch (Throwable t) {
            mDetecting.set(false);
            return;
        }

        mDetectExecutor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    FacePoints pts = mDetector.detect(bmp);
                    if (pts != null) {
                        // 检测是在缩小图上做的，需要按比例放大回原分辨率坐标
                        float sx = width / (float) targetW;
                        float sy = height / (float) targetH;
                        scaleFacePoints(pts, sx, sy);
                        mLastFacePoints = pts;
                    }
                } catch (Throwable ignore) {
                } finally {
                    try { bmp.recycle(); } catch (Throwable ignore2) {}
                    mDetecting.set(false);
                }
            }
        });
    }

    private static void scaleFacePoints(FacePoints p, float sx, float sy) {
        if (p.faceCenter != null) {
            p.faceCenter.x *= sx;
            p.faceCenter.y *= sy;
            p.faceRadiusX *= sx;
            p.faceRadiusY *= sy;
        }
        if (p.leftEyeCenter != null) {
            p.leftEyeCenter.x *= sx;
            p.leftEyeCenter.y *= sy;
            p.leftEyeRadius *= (sx + sy) * 0.5f;
        }
        if (p.rightEyeCenter != null) {
            p.rightEyeCenter.x *= sx;
            p.rightEyeCenter.y *= sy;
            p.rightEyeRadius *= (sx + sy) * 0.5f;
        }
        if (p.leftCheekPoints != null) {
            for (int i = 0; i < p.leftCheekPoints.size(); i++) {
                p.leftCheekPoints.get(i).x *= sx;
                p.leftCheekPoints.get(i).y *= sy;
            }
        }
        if (p.rightCheekPoints != null) {
            for (int i = 0; i < p.rightCheekPoints.size(); i++) {
                p.rightCheekPoints.get(i).x *= sx;
                p.rightCheekPoints.get(i).y *= sy;
            }
        }
        if (p.chinPoints != null) {
            for (int i = 0; i < p.chinPoints.size(); i++) {
                p.chinPoints.get(i).x *= sx;
                p.chinPoints.get(i).y *= sy;
            }
        }
    }

    /**
     * 纹理读回 Bitmap（PoC：在 GL 线程调用）
     * 说明：这里先走最直观方案，后续可优化为复用 FBO/减少分配。
     */
    static class TextureReadback {
        static Bitmap readTextureToBitmap(int texId, int srcW, int srcH, int outW, int outH) {
            // PoC：直接读原始纹理（不缩放）：先绑定到 FBO 再 readPixels
            // 说明：为了保证功能尽快跑通；后续可优化为“先缩放到小 FBO 再读回”，减少 readPixels 开销。
            int[] fbo2 = new int[1];
            GLES20.glGenFramebuffers(1, fbo2, 0);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo2[0]);
            GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, texId, 0);
            ByteBuffer buf = ByteBuffer.allocateDirect(srcW * srcH * 4).order(ByteOrder.nativeOrder());
            GLES20.glReadPixels(0, 0, srcW, srcH, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
            GLES20.glDeleteFramebuffers(1, fbo2, 0);

            Bitmap bmp = Bitmap.createBitmap(srcW, srcH, Bitmap.Config.ARGB_8888);
            buf.rewind();
            bmp.copyPixelsFromBuffer(buf);
            if (outW != srcW || outH != srcH) {
                Bitmap scaled = Bitmap.createScaledBitmap(bmp, outW, outH, false);
                bmp.recycle();
                bmp = scaled;
            }
            return bmp;
        }
    }
}


