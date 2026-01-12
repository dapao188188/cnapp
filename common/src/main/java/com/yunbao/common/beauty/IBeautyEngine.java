package com.yunbao.common.beauty;

import android.content.Context;

/**
 * 美颜引擎接口
 * 定义统一的美颜引擎标准接口，确保不同实现的可互换性
 */
public interface IBeautyEngine {
    
    /**
     * 初始化引擎
     * @param context 应用上下文
     */
    void init(Context context);
    
    /**
     * 处理视频帧
     * @param textureId 输入纹理 ID
     * @param width 视频宽度
     * @param height 视频高度
     * @return 处理后的纹理 ID，返回 -1 表示不需要自定义处理
     */
    int processFrame(int textureId, int width, int height);
    
    /**
     * 设置美颜参数
     * @param params 美颜参数对象
     */
    void setBeautyParams(BeautyParams params);
    
    /**
     * 启用/禁用美颜
     * @param enabled true 启用，false 禁用
     */
    void enable(boolean enabled);
    
    /**
     * 释放资源
     */
    void release();
    
    /**
     * 获取引擎类型
     * @return 引擎类型枚举
     */
    BeautyEngineType getType();
}
