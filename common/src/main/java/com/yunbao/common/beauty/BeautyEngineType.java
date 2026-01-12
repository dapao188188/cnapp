package com.yunbao.common.beauty;

/**
 * 美颜引擎类型枚举
 */
public enum BeautyEngineType {
    /**
     * ZegoExpress 内置美颜（简单模式）
     * - 磨皮、美白、锐化、红润
     * - 完全免费，无需 License
     * - 性能优秀，适合所有设备
     */
    ZEGO_BUILTIN,
    
    /**
     * Google ML Kit + OpenGL 美颜（高级模式）
     * - 磨皮、美白、锐化、大眼、瘦脸
     * - 基于 Google ML Kit 人脸检测（轮廓点/关键点）
     * - 效果专业，适合高端设备
     */
    ML_KIT_OPENGL,

    /**
     * GPUPixel（开源美颜）
     * - 磨皮/美白 + 大眼/瘦脸 + 口红/腮红（部分美妆）
     * - 自带人脸关键点（Mars-Face），效果明显
     * - 推荐与 ZEGO “自定义采集”结合，保证预览/开播都能看到效果
     */
    GPUPIXEL,

    /**
     * Google MediaPipe 美颜（全量重构目标）
     * - 目标：A/B/C/D 全套（磨皮/美白/红润/锐化/祛噪 + 大眼/瘦脸/五官 + 美妆/贴纸/背景虚化）
     * - 阶段1：先用 GPU baseline shader 验证“预览/开播链路必生效”
     * - 阶段2+：接入 MediaPipe Face Landmarker / Segmentation
     */
    MEDIAPIPE
}
