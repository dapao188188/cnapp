package com.yunbao.live.bean;

/**
 * 押八门/美食竞猜 中奖Bean（用于全站中奖弹窗与个人中奖回调）
 */
public class LiveAnimalWinBean {

    private String giftid;
    private String giftname;
    private String giftLun;

    public void setGiftId(String giftId) {
        this.giftid = giftId;
    }

    public void setGiftName(String giftName) {
        this.giftname = giftName;
    }

    public void setGiftLun(String giftLun) {
        this.giftLun = giftLun;
    }

    public String getGiftid() {
        return giftid;
    }

    public String getGiftname() {
        return giftname;
    }

    public String getGiftLun() {
        return giftLun;
    }

    public String getGiftName() {
        return giftname;
    }

    /**
     * 用于全站中奖动画显示
     */
    public int getGiftAvatarResId() {
        int id = 0;
        try {
            id = Integer.parseInt(giftid);
        } catch (Exception ignored) {
        }
        switch (id) {
            case 127:
                return com.yunbao.live.R.drawable.bamen_infantry;
            case 120:
                return com.yunbao.live.R.drawable.bamen_scout;
            case 121:
                return com.yunbao.live.R.drawable.bamen_machinegun;
            case 122:
                return com.yunbao.live.R.drawable.bamen_sniper;
            case 123:
                return com.yunbao.live.R.drawable.bamen_armor;
            case 124:
                return com.yunbao.live.R.drawable.bamen_cavalry;
            case 126:
                return com.yunbao.live.R.drawable.bamen_special;
            case 125:
                return com.yunbao.live.R.drawable.bamen_heavy;
            default:
                return com.yunbao.live.R.drawable.bamen_commander;
        }
    }
}

