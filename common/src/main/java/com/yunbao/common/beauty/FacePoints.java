package com.yunbao.common.beauty;

import android.graphics.PointF;
import java.util.List;

/**
 * 人脸关键点数据模型
 * 用于 ML Kit 人脸检测结果的存储
 */
public class FacePoints {
    
    /** 左眼中心点 */
    public PointF leftEyeCenter;
    
    /** 右眼中心点 */
    public PointF rightEyeCenter;
    
    /** 左眼半径（用于大眼效果） */
    public float leftEyeRadius;
    
    /** 右眼半径（用于大眼效果） */
    public float rightEyeRadius;
    
    /** 左脸颊关键点（用于瘦脸效果） */
    public List<PointF> leftCheekPoints;
    
    /** 右脸颊关键点（用于瘦脸效果） */
    public List<PointF> rightCheekPoints;
    
    /** 下巴关键点（用于瘦脸效果） */
    public List<PointF> chinPoints;

    /**
     * 人脸区域（用于“只对脸生效”的 mask）
     * - faceCenter: 人脸框中心（像素坐标）
     * - faceRadiusX/Y: 半宽/半高（像素）
     */
    public PointF faceCenter;
    public float faceRadiusX;
    public float faceRadiusY;
    
    /**
     * 检查是否有有效的人脸数据
     */
    public boolean isValid() {
        return leftEyeCenter != null && rightEyeCenter != null && faceCenter != null && faceRadiusX > 0 && faceRadiusY > 0;
    }
    
    @Override
    public String toString() {
        return "FacePoints{" +
                "leftEye=" + leftEyeCenter +
                ", rightEye=" + rightEyeCenter +
                ", leftEyeRadius=" + leftEyeRadius +
                ", rightEyeRadius=" + rightEyeRadius +
                ", faceCenter=" + faceCenter +
                ", faceRadiusX=" + faceRadiusX +
                ", faceRadiusY=" + faceRadiusY +
                ", cheekPoints=" + (leftCheekPoints != null ? leftCheekPoints.size() : 0) +
                ", chinPoints=" + (chinPoints != null ? chinPoints.size() : 0) +
                '}';
    }
}
