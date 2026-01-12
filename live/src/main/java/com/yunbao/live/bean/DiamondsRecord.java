package com.yunbao.live.bean;

import com.alibaba.fastjson.annotation.JSONField;

public class DiamondsRecord {

    private long totalCoin;

    private String addTime;

    private long balance;

    private GiftInfo giftInfo;

    public GiftInfo getGiftInfo() {
        return giftInfo;
    }

    @JSONField(name = "giftinfo")
    public void setGiftInfo(GiftInfo giftInfo) {
        this.giftInfo = giftInfo;
    }

    public long getTotalCoin() {
        return totalCoin;
    }

    @JSONField(name = "totalcoin")
    public void setTotalCoin(long totalCoin) {
        this.totalCoin = totalCoin;
    }

    public String getAddTime() {
        return addTime;
    }

    @JSONField(name = "addtime")
    public void setAddTime(String addTime) {
        this.addTime = addTime;
    }

    public long getBalance() {
        return balance;
    }

    @JSONField(name = "balance")
    public void setBalance(long balance) {
        this.balance = balance;
    }

    public static class GiftInfo {

        private String giftName;

        private String giftNameEn;

        public String getGiftName() {
            return giftName;
        }

        @JSONField(name = "giftname")
        public void setGiftName(String giftName) {
            this.giftName = giftName;
        }

        public String getGiftNameEn() {
            return giftNameEn;
        }

        @JSONField(name = "giftname_en")
        public void setGiftNameEn(String giftNameEn) {
            this.giftNameEn = giftNameEn;
        }
    }

}
