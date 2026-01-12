package com.yunbao.live.event;

import android.text.TextUtils;

/**
 * 普通直播间麦位头像展示事件（兼容 linkMic/voiceRoom）
 */
public class LiveMicSeatEvent {
    public static final int ACTION_JOIN = 1;
    public static final int ACTION_LEAVE = 2;

    private final String mUid;
    private final String mAvatar;
    private final int mAction;

    public LiveMicSeatEvent(String uid, String avatar, int action) {
        mUid = uid;
        mAvatar = avatar;
        mAction = action;
    }

    public String getUid() {
        return mUid;
    }

    public String getAvatar() {
        return mAvatar;
    }

    public int getAction() {
        return mAction;
    }

    public boolean isValid() {
        return !TextUtils.isEmpty(mUid);
    }
}


