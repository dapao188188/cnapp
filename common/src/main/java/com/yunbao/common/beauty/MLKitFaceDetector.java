package com.yunbao.common.beauty;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.PointF;
import android.graphics.Rect;
import android.os.SystemClock;
import androidx.annotation.Nullable;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceContour;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.google.mlkit.vision.face.FaceDetection;
import com.yunbao.common.utils.LogUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Google ML Kit 人脸检测（轮廓点）封装
 * 输出用于大眼/瘦脸的关键点信息（轻量、离线、免费）
 */
public class MLKitFaceDetector {

    private static final String TAG = "MLKitFaceDetector";

    private final FaceDetector mDetector;

    public MLKitFaceDetector(Context context) {
        // 轮廓点用于大眼/瘦脸；不需要分类/表情
        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
                .build();
        mDetector = FaceDetection.getClient(options);
    }

    /**
     * 同步检测（内部会等待 ML Kit Task 完成）
     * 注意：请在后台线程调用，避免卡住 GL 回调线程
     */
    @Nullable
    public FacePoints detect(Bitmap bitmap) {
        if (bitmap == null) {
            return null;
        }
        try {
            long t0 = SystemClock.elapsedRealtime();
            InputImage image = InputImage.fromBitmap(bitmap, 0);
            List<Face> faces = Tasks.await(mDetector.process(image), 600, TimeUnit.MILLISECONDS);
            if (faces == null || faces.isEmpty()) {
                return null;
            }

            // 取最大脸（一般就是主播本人）
            Face face = faces.get(0);
            if (faces.size() > 1) {
                float maxArea = 0f;
                for (Face f : faces) {
                    float area = f.getBoundingBox().width() * f.getBoundingBox().height();
                    if (area > maxArea) {
                        maxArea = area;
                        face = f;
                    }
                }
            }

            FacePoints out = new FacePoints();

            // 人脸框（用于“只对脸生效”的 mask）
            try {
                Rect box = face.getBoundingBox();
                if (box != null) {
                    out.faceCenter = new PointF(box.centerX(), box.centerY());
                    out.faceRadiusX = Math.max(1f, box.width() * 0.55f);
                    out.faceRadiusY = Math.max(1f, box.height() * 0.60f);
                }
            } catch (Throwable ignore) {
            }

            // 眼睛：用轮廓点求中心与半径
            FaceContour leftEye = face.getContour(FaceContour.LEFT_EYE);
            FaceContour rightEye = face.getContour(FaceContour.RIGHT_EYE);
            out.leftEyeCenter = avgPoint(leftEye != null ? leftEye.getPoints() : null);
            out.rightEyeCenter = avgPoint(rightEye != null ? rightEye.getPoints() : null);
            out.leftEyeRadius = calcAvgRadius(leftEye != null ? leftEye.getPoints() : null, out.leftEyeCenter);
            out.rightEyeRadius = calcAvgRadius(rightEye != null ? rightEye.getPoints() : null, out.rightEyeCenter);

            // 脸部轮廓：用于瘦脸
            FaceContour faceOval = face.getContour(FaceContour.FACE);
            List<PointF> oval = faceOval != null ? faceOval.getPoints() : null;
            if (oval != null && oval.size() >= 10) {
                // 简单分左右：按 x 与脸中心分
                PointF center = avgPoint(oval);
                List<PointF> left = new ArrayList<>();
                List<PointF> right = new ArrayList<>();
                for (PointF p : oval) {
                    if (p.x <= center.x) left.add(new PointF(p.x, p.y));
                    else right.add(new PointF(p.x, p.y));
                }
                out.leftCheekPoints = left;
                out.rightCheekPoints = right;
            } else {
                out.leftCheekPoints = Collections.emptyList();
                out.rightCheekPoints = Collections.emptyList();
            }

            FaceContour chin = face.getContour(FaceContour.LOWER_LIP_BOTTOM);
            out.chinPoints = chin != null ? copyPoints(chin.getPoints()) : Collections.<PointF>emptyList();

            long cost = SystemClock.elapsedRealtime() - t0;
            LogUtil.e(TAG, "detect cost=" + cost + "ms, valid=" + out.isValid());
            return out.isValid() ? out : null;
        } catch (Throwable t) {
            LogUtil.e(TAG, "detect failed: " + t.getMessage());
            return null;
        }
    }

    public void release() {
        try {
            mDetector.close();
        } catch (Throwable ignore) {
        }
    }

    private static List<PointF> copyPoints(List<PointF> src) {
        if (src == null || src.isEmpty()) return Collections.emptyList();
        List<PointF> out = new ArrayList<>(src.size());
        for (PointF p : src) {
            out.add(new PointF(p.x, p.y));
        }
        return out;
    }

    @Nullable
    private static PointF avgPoint(@Nullable List<PointF> pts) {
        if (pts == null || pts.isEmpty()) return null;
        float sx = 0f, sy = 0f;
        for (PointF p : pts) {
            sx += p.x;
            sy += p.y;
        }
        return new PointF(sx / pts.size(), sy / pts.size());
    }

    private static float calcAvgRadius(@Nullable List<PointF> pts, @Nullable PointF center) {
        if (pts == null || pts.isEmpty() || center == null) return 0f;
        float sum = 0f;
        for (PointF p : pts) {
            float dx = p.x - center.x;
            float dy = p.y - center.y;
            sum += (float) Math.sqrt(dx * dx + dy * dy);
        }
        return sum / pts.size();
    }
}


