package com.yunbao.live.bean;

public class LocalGiftBean {

    public LocalGiftBean(int id, long sendTime, int lianCount){
        this.id=id;
        this.sendTime=sendTime;
        this.lianCount=lianCount;
    }

    public int getLianCount() {
        return lianCount;
    }

    public void setLianCount(int lianCount) {
        this.lianCount = lianCount;
    }

    int lianCount;
    private int id;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public long getSendTime() {
        return sendTime;
    }

    public void setSendTime(long sendTime) {
        this.sendTime = sendTime;
    }

    private long sendTime;



}
