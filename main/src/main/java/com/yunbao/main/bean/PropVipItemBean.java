package com.yunbao.main.bean;

import com.alibaba.fastjson.annotation.JSONField;

public class PropVipItemBean {
    private int id;
    private int length;
    private long coin;
    private long score;

    @JSONField(name = "id")
    public int getId() {
        return id;
    }

    @JSONField(name = "id")
    public void setId(int id) {
        this.id = id;
    }

    @JSONField(name = "length")
    public int getLength() {
        return length;
    }

    @JSONField(name = "length")
    public void setLength(int length) {
        this.length = length;
    }

    @JSONField(name = "coin")
    public long getCoin() {
        return coin;
    }

    @JSONField(name = "coin")
    public void setCoin(long coin) {
        this.coin = coin;
    }

    @JSONField(name = "score")
    public long getScore() {
        return score;
    }

    @JSONField(name = "score")
    public void setScore(long score) {
        this.score = score;
    }
}


