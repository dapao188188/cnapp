package com.yunbao.main.bean;

import com.alibaba.fastjson.annotation.JSONField;

public class PropLiangItemBean {
    private int id;
    private String name;
    private String liang;
    private long coin;
    private long score;
    private String coin_date;
    private String score_date;

    @JSONField(name = "id")
    public int getId() {
        return id;
    }

    @JSONField(name = "id")
    public void setId(int id) {
        this.id = id;
    }

    @JSONField(name = "name")
    public String getName() {
        return name;
    }

    @JSONField(name = "name")
    public void setName(String name) {
        this.name = name;
    }

    @JSONField(name = "liang")
    public String getLiang() {
        return liang;
    }

    @JSONField(name = "liang")
    public void setLiang(String liang) {
        this.liang = liang;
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

    @JSONField(name = "coin_date")
    public String getCoin_date() {
        return coin_date;
    }

    @JSONField(name = "coin_date")
    public void setCoin_date(String coin_date) {
        this.coin_date = coin_date;
    }

    @JSONField(name = "score_date")
    public String getScore_date() {
        return score_date;
    }

    @JSONField(name = "score_date")
    public void setScore_date(String score_date) {
        this.score_date = score_date;
    }
}


