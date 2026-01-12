package com.yunbao.live.bean;

import com.alibaba.fastjson.annotation.JSONField;

public class ConsumeProgressBean {

    //消费总值(充值会变)
    private long mConsume;

    //已消费(送礼物会变)
    private long mConsumption;

    public long getConsume() {
        return mConsume;
    }

    @JSONField(name = "consume")
    public void setConsume(long consume) {
        mConsume = consume;
    }

    public long getConsumption() {
        return mConsumption;
    }

    @JSONField(name = "consumption")
    public void setConsumption(long consumption) {
        mConsumption = consumption;
    }
}
