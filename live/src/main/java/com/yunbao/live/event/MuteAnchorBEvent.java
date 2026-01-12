package com.yunbao.live.event;

public class MuteAnchorBEvent {
    public boolean isMute() {
        return mute;
    }

    public void setMute(boolean mute) {
        this.mute = mute;
    }

    private boolean mute;
    public MuteAnchorBEvent(boolean b){
        mute=b;
    }
}
