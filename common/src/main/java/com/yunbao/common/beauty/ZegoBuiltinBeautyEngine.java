package com.yunbao.common.beauty;

import android.content.Context;
import com.yunbao.common.utils.LogUtil;
import im.zego.zegoexpress.ZegoExpressEngine;
import im.zego.zegoexpress.entity.ZegoBeautifyOption;

/**
 * ZegoExpress 内置美颜引擎实现
 * 使用 ZegoExpress SDK 提供的免费基础美颜功能
 */
public class ZegoBuiltinBeautyEngine implements IBeautyEngine {
    
    private static final String TAG = "ZegoBuiltinBeauty";
    
    private ZegoExpressEngine zegoEngine;
    private BeautyParams params;
    private boolean enabled;
    
    public ZegoBuiltinBeautyEngine(ZegoExpressEngine zegoEngine) {
        this.zegoEngine = zegoEngine;
        this.params = new BeautyParams();
        this.enabled = true;
    }
    
    @Override
    public void init(Context context) {
        LogUtil.e(TAG, "初始化 ZegoExpress 内置美颜引擎");
        applyBeautySettings();
    }
    
    @Override
    public int processFrame(int textureId, int width, int height) {
        // ZegoExpress 内置美颜在 SDK 内部处理，不需要自定义视频处理
        return -1;
    }
    
    @Override
    public void setBeautyParams(BeautyParams params) {
        if (params == null) {
            return;
        }
        
        // 限制参数范围
        params.clamp();
        
        this.params = new BeautyParams(params);
        applyBeautySettings();
        
        LogUtil.e(TAG, "设置美颜参数: " + params.toString());
    }
    
    @Override
    public void enable(boolean enabled) {
        this.enabled = enabled;
        applyBeautySettings();
        
        LogUtil.e(TAG, "美颜" + (enabled ? "启用" : "禁用"));
    }
    
    @Override
    public void release() {
        // ZegoExpress 引擎由外部管理，这里不释放
        // 只需禁用美颜
        if (zegoEngine != null) {
            zegoEngine.enableBeautify(0);  // 0 = 禁用
        }
        
        LogUtil.e(TAG, "释放 ZegoExpress 内置美颜引擎");
    }
    
    @Override
    public BeautyEngineType getType() {
        return BeautyEngineType.ZEGO_BUILTIN;
    }
    
    /**
     * 应用美颜设置到 ZegoExpress 引擎
     */
    private void applyBeautySettings() {
        if (zegoEngine == null) {
            LogUtil.e(TAG, "ZegoExpress 引擎为空，无法应用美颜设置");
            return;
        }
        
        // 启用/禁用美颜（1 = 启用，0 = 禁用）
        zegoEngine.enableBeautify(enabled ? 1 : 0);
        
        if (enabled) {
            // 设置美颜参数
            ZegoBeautifyOption option = new ZegoBeautifyOption();
            option.polishStep = params.smooth;      // 磨皮
            option.whitenFactor = params.whiten;    // 美白
            option.sharpenFactor = params.sharpen;  // 锐化
            // 注意：ZegoExpress 内置美颜不支持红润参数
            
            zegoEngine.setBeautifyOption(option);
            
            LogUtil.e(TAG, "应用美颜设置: smooth=" + params.smooth + 
                    ", whiten=" + params.whiten + 
                    ", sharpen=" + params.sharpen);
        }
    }
}
