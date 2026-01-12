package com.yunbao.main.bean;

import com.alibaba.fastjson.annotation.JSONField;

public class NumberOfInvitees {

    private long id;

    private long uid;
    private String date;

    // 注册用户数

    private long register_num;
    // 有效充值用户数
    private long useless_num;

    // 0：未领取，1：已领取
    private int status;

    private long coin;

    private long receivedTime;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUid() {
        return uid;
    }

    public void setUid(long uid) {
        this.uid = uid;
    }

    public long getRegister_num() {
        return register_num;
    }

    public void setRegister_num(long register_num) {
        this.register_num = register_num;
    }

    public long getUseless_num() {
        return useless_num;
    }

    public void setUseless_num(long useless_num) {
        this.useless_num = useless_num;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public long getCoin() {
        return coin;
    }

    public void setCoin(long coin) {
        this.coin = coin;
    }

    public Long getReceivedTime() {
        return receivedTime;
    }
    @JSONField(name = "lqtime")
    public void setReceivedTime(Long receivedTime) {
        this.receivedTime = receivedTime;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }
}
