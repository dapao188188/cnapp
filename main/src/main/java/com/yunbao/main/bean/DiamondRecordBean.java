package com.yunbao.main.bean;

import com.alibaba.fastjson.annotation.JSONField;

/**
 * 钻石记录（对应服务端 Coinrecord.list）
 */
public class DiamondRecordBean {

    private int type; // 0 消费 1 收入（和旧 H5 一致）
    private int action;
    private long totalcoin;
    /**
     * 余额：服务端返回可能是 "3700.00" 这种带小数的字符串
     */
    private String balance;
    private int giftcount;
    private String addtime;
    private GiftInfo giftInfo;
    private UserInfo userInfo;

    public int getType() {
        return type;
    }

    @JSONField(name = "type")
    public void setType(int type) {
        this.type = type;
    }

    public int getAction() {
        return action;
    }

    @JSONField(name = "action")
    public void setAction(int action) {
        this.action = action;
    }

    public long getTotalcoin() {
        return totalcoin;
    }

    @JSONField(name = "totalcoin")
    public void setTotalcoin(long totalcoin) {
        this.totalcoin = totalcoin;
    }

    public String getBalance() {
        return balance;
    }

    @JSONField(name = "balance")
    public void setBalance(String balance) {
        this.balance = balance;
    }

    public int getGiftcount() {
        return giftcount;
    }

    @JSONField(name = "giftcount")
    public void setGiftcount(int giftcount) {
        this.giftcount = giftcount;
    }

    public String getAddtime() {
        return addtime;
    }

    @JSONField(name = "addtime")
    public void setAddtime(String addtime) {
        this.addtime = addtime;
    }

    public GiftInfo getGiftInfo() {
        return giftInfo;
    }

    @JSONField(name = "giftinfo")
    public void setGiftInfo(GiftInfo giftInfo) {
        this.giftInfo = giftInfo;
    }

    public UserInfo getUserInfo() {
        return userInfo;
    }

    @JSONField(name = "userinfo")
    public void setUserInfo(UserInfo userInfo) {
        this.userInfo = userInfo;
    }

    public static class GiftInfo {
        private String giftName;

        public String getGiftName() {
            return giftName;
        }

        @JSONField(name = "giftname")
        public void setGiftName(String giftName) {
            this.giftName = giftName;
        }
    }

    public static class UserInfo {
        private String userNickname;

        public String getUserNickname() {
            return userNickname;
        }

        @JSONField(name = "user_nickname")
        public void setUserNickname(String userNickname) {
            this.userNickname = userNickname;
        }
    }
}


