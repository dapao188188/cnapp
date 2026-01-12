package com.yunbao.common.beauty;

/**
 * 原始帧（RawData）美颜引擎扩展接口
 *
 * 说明：
 * - 现有 IBeautyEngine 主要面向“纹理前处理（Texture）”。
 * - GPUPixel 更适合走“自定义采集 RAW_DATA”链路：输入 RGBA，输出 I420/RGBA。
 * - 该接口用于 Live 模块在自采集链路中调用，避免破坏现有 Texture 引擎实现。
 */
public interface IRawBeautyEngine extends IBeautyEngine {

    /**
     * 处理一帧 RGBA 数据并输出 I420（YUV420P）数据
     *
     * @param rgba   RGBA byte[]，长度应为 width * height * 4
     * @param width  宽
     * @param height 高
     * @return I420 byte[]，长度为 width * height * 3 / 2；若返回 null 表示本帧不处理
     */
    byte[] processRgbaToI420(byte[] rgba, int width, int height);
}


