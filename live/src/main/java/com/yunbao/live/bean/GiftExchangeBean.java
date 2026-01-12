package com.yunbao.live.bean;

/**
 * Created by cxf on 2019/8/27.
 */

public class GiftExchangeBean {

    /**
     * id : 2
     * name : 四叶之草
     * thumb : http://yblive.yunbaozb.com/gift_62.png
     * nums : 13
     */

    private String uid;
    private int num;
    private String coin;
    private Long addtime;

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getCoin() {
        return coin;
    }

    public void setCoin(String coin) {
        this.coin = coin;
    }

    public int getNum() {
        return num;
    }

    public void setNum(int num) {
        this.num = num;
    }

    public Long getAddtime() {
        return addtime;
    }

    public void setAddtime(Long addtime) {
        this.addtime = addtime;
    }
}
