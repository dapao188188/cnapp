package com.yunbao.live.event;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * ZEGO 声音强度事件（用于直播间“说话音波”UI）
 *
 * key 通常为 streamID（本项目上麦推流用 uid 作为 streamID），value 为 sound level。
 */
public class LiveSoundLevelEvent {
    private final Map<String, Float> mRemoteLevels;
    private final float mCapturedLevel;

    public LiveSoundLevelEvent(Map<String, Float> remoteLevels, float capturedLevel) {
        if (remoteLevels == null || remoteLevels.isEmpty()) {
            mRemoteLevels = Collections.emptyMap();
        } else {
            mRemoteLevels = Collections.unmodifiableMap(new HashMap<>(remoteLevels));
        }
        mCapturedLevel = capturedLevel;
    }

    public Map<String, Float> getRemoteLevels() {
        return mRemoteLevels;
    }

    public float getCapturedLevel() {
        return mCapturedLevel;
    }
}


