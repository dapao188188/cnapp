package com.yunbao.live.event;

/**
 * 美食竞猜开奖事件（meishijingsai_kai）
 * 用于传递 lun(期号)、giftid 等信息给UI做去重/持久化。
 */
public class MeishiKaiEvent {
    public final String lun;
    public final int giftId;
    public final String giftName;

    public MeishiKaiEvent(String lun, int giftId, String giftName) {
        this.lun = lun;
        this.giftId = giftId;
        this.giftName = giftName;
    }
}


