package com.yunbao.common.beauty;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.bean.ConfigBean;
import com.yunbao.common.beauty.mediapipe.MediaPipeBeautyEngine;
import com.yunbao.common.beauty.gpupixel.GPUPixelBeautyEngine;
import com.yunbao.common.beauty.gpupixel.GPUPixelCompat;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.SpUtil;
import im.zego.zegoexpress.ZegoExpressEngine;

/**
 * 美颜引擎管理器
 * 管理和切换不同的美颜引擎，提供统一的对外接口
 */
public class BeautyEngineManager {
    
    private static final String TAG = "BeautyEngineManager";
    private static final String PREF_NAME = "beauty_engine_config";
    private static final String KEY_ENGINE_TYPE = "engine_type";
    private static final String KEY_BEAUTY_PARAMS = "beauty_params";
    
    private static BeautyEngineManager instance;
    
    private Context context;
    private ZegoExpressEngine zegoEngine;
    private IBeautyEngine currentEngine;
    private BeautyEngineType currentType;
    private BeautyParams beautyParams;
    
    private BeautyEngineManager() {
        beautyParams = new BeautyParams();
    }
    
    public static BeautyEngineManager getInstance() {
        if (instance == null) {
            synchronized (BeautyEngineManager.class) {
                if (instance == null) {
                    instance = new BeautyEngineManager();
                }
            }
        }
        return instance;
    }
    
    /**
     * 初始化管理器
     * @param context 应用上下文
     * @param zegoEngine ZegoExpress 引擎实例
     */
    public void init(Context context, ZegoExpressEngine zegoEngine) {
        this.context = context.getApplicationContext();
        this.zegoEngine = zegoEngine;
        
        // 加载美颜参数
        loadBeautyParams();
        
        // 加载引擎类型并创建引擎
        BeautyEngineType type = loadBeautyEngineType();
        createEngine(type);
        
        LogUtil.e(TAG, "美颜引擎管理器初始化完成，当前引擎: " + currentType);
    }
    
    /**
     * 切换美颜引擎
     * @param type 目标引擎类型
     */
    public void switchEngine(BeautyEngineType type) {
        if (type == currentType) {
            LogUtil.e(TAG, "已经是 " + type + " 引擎，无需切换");
            return;
        }
        
        LogUtil.e(TAG, "切换美颜引擎: " + currentType + " -> " + type);
        
        try {
            // 释放旧引擎资源
            if (currentEngine != null) {
                currentEngine.release();
                currentEngine = null;
            }
            
            // 创建新引擎
            createEngine(type);
            
            // 保存配置
            saveBeautyEngineType(type);
            
            LogUtil.e(TAG, "美颜引擎切换成功");
            
        } catch (Exception e) {
            LogUtil.e(TAG, "美颜引擎切换失败: " + e.getMessage());
            
            // 降级：如果切换失败，尝试使用内置美颜
            if (type != BeautyEngineType.ZEGO_BUILTIN) {
                LogUtil.e(TAG, "降级到 ZegoExpress 内置美颜");
                createEngine(BeautyEngineType.ZEGO_BUILTIN);
            }
        }
    }
    
    /**
     * 处理视频帧（委托给当前引擎）
     */
    public int processFrame(int textureId, int width, int height) {
        if (currentEngine == null) {
            return textureId;
        }
        
        try {
            return currentEngine.processFrame(textureId, width, height);
        } catch (Exception e) {
            LogUtil.e(TAG, "美颜处理失败: " + e.getMessage());
            // 降级：返回原始纹理
            return textureId;
        }
    }
    
    /**
     * 设置美颜参数（委托给当前引擎）
     */
    public void setBeautyParams(BeautyParams params) {
        if (params == null) {
            return;
        }
        
        this.beautyParams = new BeautyParams(params);
        saveBeautyParams();
        
        if (currentEngine != null) {
            currentEngine.setBeautyParams(params);
        }
    }
    
    /**
     * 启用/禁用美颜（委托给当前引擎）
     */
    public void enableBeauty(boolean enabled) {
        if (currentEngine != null) {
            currentEngine.enable(enabled);
        }
    }
    
    /**
     * 获取当前引擎类型
     */
    public BeautyEngineType getCurrentType() {
        return currentType;
    }
    
    /**
     * 获取当前美颜参数
     */
    public BeautyParams getBeautyParams() {
        return new BeautyParams(beautyParams);
    }

    /**
     * 获取当前引擎实例（供 Live 模块在“自定义采集 RAW_DATA”链路中做特殊调用）
     */
    public IBeautyEngine getCurrentEngine() {
        return currentEngine;
    }
    
    /**
     * 获取推荐的引擎类型（基于设备性能）
     */
    public BeautyEngineType getRecommendedEngineType() {
        // 注意：这里不能再调用 loadBeautyEngineType()，否则会与 loadBeautyEngineType() 互相递归
        // 简化策略：高端设备默认高级美颜，其余默认内置美颜（用户/后台配置仍可覆盖）
        DevicePerformance performance = getDevicePerformance();
        if (performance == DevicePerformance.HIGH_END) {
            // 关键：部分机型 EGL Pbuffer 不可用，GPUPixel 会在 native 里直接崩（SIGSEGV）
            if (GPUPixelCompat.isPbufferEglSupported(context)) {
                return BeautyEngineType.GPUPIXEL;
            } else {
                LogUtil.e(TAG, "设备不支持 EGL Pbuffer，禁用 GPUPIXEL，降级到 ZEGO_BUILTIN");
                return BeautyEngineType.ZEGO_BUILTIN;
            }
        }
        return BeautyEngineType.ZEGO_BUILTIN;
    }
    
    /**
     * 释放资源
     */
    public void release() {
        if (currentEngine != null) {
            currentEngine.release();
            currentEngine = null;
        }
        
        LogUtil.e(TAG, "美颜引擎管理器已释放");
    }
    
    /**
     * 创建美颜引擎
     */
    private void createEngine(BeautyEngineType type) {
        currentType = type;
        
        switch (type) {
            case ZEGO_BUILTIN:
                currentEngine = new ZegoBuiltinBeautyEngine(zegoEngine);
                break;
                
            case ML_KIT_OPENGL:
                currentEngine = new MLKitOpenGLBeautyEngine();
                break;

            case GPUPIXEL:
                currentEngine = new GPUPixelBeautyEngine();
                break;

            case MEDIAPIPE:
                currentEngine = new MediaPipeBeautyEngine(); // 阶段1为 GPU baseline，后续接入真正 MediaPipe
                break;
        }
        
        if (currentEngine != null) {
            currentEngine.init(context);
            currentEngine.setBeautyParams(beautyParams);
        }
    }
    
    /**
     * 加载美颜引擎类型
     * 优先级：后台配置 > 本地缓存 > 设备推荐 > 默认值
     */
    private BeautyEngineType loadBeautyEngineType() {
        // 1. 尝试从后台配置加载
        BeautyEngineType serverType = getBeautyEngineTypeFromServer();
        if (serverType != null) {
            BeautyEngineType normalized = normalizeType(serverType);
            LogUtil.e(TAG, "使用后台配置的引擎类型: " + serverType + " -> " + normalized);
            return normalized;
        }
        
        // 2. 尝试从本地缓存加载
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String typeName = prefs.getString(KEY_ENGINE_TYPE, null);
        if (typeName != null) {
            try {
                BeautyEngineType cachedType = BeautyEngineType.valueOf(typeName);
                BeautyEngineType normalized = normalizeType(cachedType);
                LogUtil.e(TAG, "使用本地缓存的引擎类型: " + cachedType + " -> " + normalized);
                return normalized;
            } catch (Exception e) {
                LogUtil.e(TAG, "解析本地缓存的引擎类型失败: " + e.getMessage());
            }
        }
        
        // 3. 使用设备推荐
        BeautyEngineType recommendedType = normalizeType(getRecommendedEngineType());
        LogUtil.e(TAG, "使用设备推荐的引擎类型: " + recommendedType);
        return recommendedType;
    }

    /**
     * 归一化/兼容性降级：确保不会选择到当前设备不支持、且会触发 native 崩溃的引擎
     */
    private BeautyEngineType normalizeType(BeautyEngineType type) {
        if (type == null) return BeautyEngineType.ZEGO_BUILTIN;
        if (type == BeautyEngineType.GPUPIXEL) {
            // 允许开发者/测试强制开启（默认 false）
            boolean force = false;
            try {
                force = SpUtil.getInstance().getBooleanValue("beauty_force_gpupixel");
            } catch (Throwable ignore) {
            }

            // 已知部分机型/ROM 在 GPUPixel 的离屏 EGL + FBO 路径会 SIGSEGV（表现为“开播回首页/重启”）
            // 当前用户机器：vivo PD1616B 已复现 libgpupixel.so -> GPUPixelFramebuffer::Activate() 崩溃
            String brand = Build.BRAND == null ? "" : Build.BRAND.toLowerCase();
            String manu = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.toLowerCase();
            String model = Build.MODEL == null ? "" : Build.MODEL;
            boolean blacklisted = (!force) && (model.contains("PD1616B")
                    || brand.contains("vivo") || manu.contains("vivo"));

            boolean ok = !blacklisted && GPUPixelCompat.isPbufferEglSupported(context);
            if (!ok) {
                LogUtil.e(TAG, "GPUPIXEL 在当前设备不可用(blacklisted=" + blacklisted + ")，降级到 ZEGO_BUILTIN");
                // 强制降级，避免“点开播=直接重启”
                saveBeautyEngineType(BeautyEngineType.ZEGO_BUILTIN);
                return BeautyEngineType.ZEGO_BUILTIN;
            }
        }
        return type;
    }
    
    /**
     * 保存美颜引擎类型到本地
     */
    private void saveBeautyEngineType(BeautyEngineType type) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_ENGINE_TYPE, type.name()).apply();
        
        LogUtil.e(TAG, "保存引擎类型到本地: " + type);
    }
    
    /**
     * 从后台配置获取美颜引擎类型
     */
    private BeautyEngineType getBeautyEngineTypeFromServer() {
        try {
            ConfigBean config = CommonAppConfig.getInstance().getConfig();
            if (config != null) {
                String typeName = config.getBeautyEngineType();
                if (typeName != null && !typeName.isEmpty()) {
                    return BeautyEngineType.valueOf(typeName);
                }
            }
        } catch (Exception e) {
            LogUtil.e(TAG, "从后台配置获取引擎类型失败: " + e.getMessage());
        }
        
        return null;
    }
    
    /**
     * 评估设备性能
     */
    private DevicePerformance getDevicePerformance() {
        // 获取设备内存大小（单位：GB）
        long totalMemoryMB = getTotalMemoryMB();
        double totalMemoryGB = totalMemoryMB / 1024.0;
        
        LogUtil.e(TAG, "设备内存: " + totalMemoryGB + " GB");
        
        if (totalMemoryGB >= 6.0) {
            return DevicePerformance.HIGH_END;
        } else if (totalMemoryGB >= 4.0) {
            return DevicePerformance.MID_RANGE;
        } else {
            return DevicePerformance.LOW_END;
        }
    }
    
    /**
     * 获取设备总内存（单位：MB）
     */
    private long getTotalMemoryMB() {
        try {
            android.app.ActivityManager.MemoryInfo memInfo = new android.app.ActivityManager.MemoryInfo();
            android.app.ActivityManager activityManager = 
                (android.app.ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (activityManager != null) {
                activityManager.getMemoryInfo(memInfo);
                return memInfo.totalMem / (1024 * 1024);
            }
        } catch (Exception e) {
            LogUtil.e(TAG, "获取设备内存失败: " + e.getMessage());
        }
        
        return 2048; // 默认 2GB（低端设备）
    }
    
    /**
     * 加载美颜参数
     */
    private void loadBeautyParams() {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        
        beautyParams.smooth = prefs.getFloat(KEY_BEAUTY_PARAMS + "_smooth", 60.0f);
        beautyParams.whiten = prefs.getFloat(KEY_BEAUTY_PARAMS + "_whiten", 50.0f);
        beautyParams.sharpen = prefs.getFloat(KEY_BEAUTY_PARAMS + "_sharpen", 30.0f);
        beautyParams.rosy = prefs.getFloat(KEY_BEAUTY_PARAMS + "_rosy", 30.0f);
        beautyParams.bigEye = prefs.getFloat(KEY_BEAUTY_PARAMS + "_bigEye", 30.0f);
        beautyParams.thinFace = prefs.getFloat(KEY_BEAUTY_PARAMS + "_thinFace", 30.0f);
        
        LogUtil.e(TAG, "加载美颜参数: " + beautyParams.toString());
    }
    
    /**
     * 保存美颜参数
     */
    private void saveBeautyParams() {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        
        editor.putFloat(KEY_BEAUTY_PARAMS + "_smooth", beautyParams.smooth);
        editor.putFloat(KEY_BEAUTY_PARAMS + "_whiten", beautyParams.whiten);
        editor.putFloat(KEY_BEAUTY_PARAMS + "_sharpen", beautyParams.sharpen);
        editor.putFloat(KEY_BEAUTY_PARAMS + "_rosy", beautyParams.rosy);
        editor.putFloat(KEY_BEAUTY_PARAMS + "_bigEye", beautyParams.bigEye);
        editor.putFloat(KEY_BEAUTY_PARAMS + "_thinFace", beautyParams.thinFace);
        
        editor.apply();
        
        LogUtil.e(TAG, "保存美颜参数: " + beautyParams.toString());
    }
    
    /**
     * 设备性能等级
     */
    private enum DevicePerformance {
        HIGH_END,    // 高端设备（6GB+ 内存）
        MID_RANGE,   // 中端设备（4-6GB 内存）
        LOW_END      // 低端设备（<4GB 内存）
    }
}
