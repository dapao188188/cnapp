package com.yunbao.main.bean;

import com.alibaba.fastjson.annotation.JSONField;

public class ExchangeRecordBean {

    private String addtime;
    private String votes;
    private String coin;

    public String getAddtime() {
        return addtime;
    }

    public void setAddtime(String addtime) {
        this.addtime = addtime;
    }

    public String getVotes() {
        return votes;
    }

    public void setVotes(String votes) {
        this.votes = votes;
    }

    public String getCoin() {
        return coin;
    }

    public void setCoin(String coin) {
        this.coin = coin;
    }
}
