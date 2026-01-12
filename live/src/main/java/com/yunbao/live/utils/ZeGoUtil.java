package com.yunbao.live.utils;

import com.yunbao.common.utils.LogUtil;

import im.zego.effects.ZegoEffects;
import im.zego.effects.entity.ZegoEffectsVideoFrameParam;
import im.zego.effects.enums.ZegoEffectsVideoFrameFormat;

/**
 * 即构美颜工具类
 */
public class ZeGoUtil {

    /**
     * 对于 Texture2D 类型纹理，进行图像处理，即原始视频的textureID进行处理
     */
    public static int processTexture(ZegoEffects zegoEffects, int width, int height, int originTextureID) {
        try {
            ZegoEffectsVideoFrameParam zegoEffectsVideoFrameParam = new ZegoEffectsVideoFrameParam();
            zegoEffectsVideoFrameParam.setFormat(ZegoEffectsVideoFrameFormat.RGBA32);
            zegoEffectsVideoFrameParam.setWidth(width);
            zegoEffectsVideoFrameParam.setHeight(height);
            // 传入待处理的原始视频的 textureID，返回处理后的 textureID。
            return zegoEffects.processTexture(originTextureID, zegoEffectsVideoFrameParam);
        } catch (Exception e) {
            LogUtil.e(e.getMessage());
        }
        return originTextureID;
    }

}
