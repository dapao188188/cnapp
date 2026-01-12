package com.yunbao.common.beauty;

/**
 * 美颜参数数据模型
 * 所有参数范围：0-100
 */
public class BeautyParams {
    
    /** 磨皮强度 0-100 */
    public float smooth;
    
    /** 美白强度 0-100 */
    public float whiten;
    
    /** 锐化强度 0-100 */
    public float sharpen;
    
    /** 红润强度 0-100 */
    public float rosy;
    
    /** 大眼强度 0-100（仅高级美颜支持） */
    public float bigEye;
    
    /** 瘦脸强度 0-100（仅高级美颜支持） */
    public float thinFace;
    
    /**
     * 默认构造函数，使用推荐的默认值
     */
    public BeautyParams() {
        smooth = 60.0f;
        whiten = 50.0f;
        sharpen = 30.0f;
        rosy = 30.0f;
        bigEye = 30.0f;
        thinFace = 30.0f;
    }
    
    /**
     * 复制构造函数
     */
    public BeautyParams(BeautyParams other) {
        this.smooth = other.smooth;
        this.whiten = other.whiten;
        this.sharpen = other.sharpen;
        this.rosy = other.rosy;
        this.bigEye = other.bigEye;
        this.thinFace = other.thinFace;
    }
    
    /**
     * 限制参数值在有效范围内（0-100）
     */
    public void clamp() {
        smooth = clampValue(smooth);
        whiten = clampValue(whiten);
        sharpen = clampValue(sharpen);
        rosy = clampValue(rosy);
        bigEye = clampValue(bigEye);
        thinFace = clampValue(thinFace);
    }
    
    private float clampValue(float value) {
        if (value < 0) return 0;
        if (value > 100) return 100;
        return value;
    }
    
    @Override
    public String toString() {
        return "BeautyParams{" +
                "smooth=" + smooth +
                ", whiten=" + whiten +
                ", sharpen=" + sharpen +
                ", rosy=" + rosy +
                ", bigEye=" + bigEye +
                ", thinFace=" + thinFace +
                '}';
    }
}
