package com.yunbao.live.event;

public class ReceiveCoinEvent {

    public ReceiveCoinEvent(String s){
        coin=s;
    }
    public String getCoin() {
        return coin;
    }

    public void setCoin(String coin) {
        this.coin = coin;
    }

    private String coin;

}
