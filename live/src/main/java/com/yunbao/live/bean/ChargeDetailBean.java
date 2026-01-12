package com.yunbao.live.bean;

import com.alibaba.fastjson.annotation.JSONField;

public class ChargeDetailBean {

    private long coin;

    private long coinGive;

    private String addTime;

    private String money;

    public long getCoin() {
        return coin;
    }

    @JSONField(name = "coin")
    public void setCoin(long coin) {
        this.coin = coin;
    }

    public long getCoinGive() {
        return coinGive;
    }

    @JSONField(name = "coin_give")
    public void setCoinGive(long coinGive) {
        this.coinGive = coinGive;
    }

    public String getMoney() {
        return money;
    }

    @JSONField(name = "money")
    public void setMoney(String money) {
        this.money = money;
    }

    public String getAddTime() {
        return addTime;
    }

    @JSONField(name = "addtime")
    public void setAddTime(String addTime) {
        this.addTime = addTime;
    }

}
