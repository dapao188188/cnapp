package com.yunbao.main.bean;

import com.alibaba.fastjson.annotation.JSONField;

/**
 * 云票记录（对应服务端 Voterecord.list）
 */
public class VotesRecordBean {

    private int type; // 0 支出 1 收入
    private int action;
    private String votes;
    private String balance;
    private int nums;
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

    public String getVotes() {
        return votes;
    }

    @JSONField(name = "votes")
    public void setVotes(String votes) {
        this.votes = votes;
    }

    public String getBalance() {
        return balance;
    }

    @JSONField(name = "balance")
    public void setBalance(String balance) {
        this.balance = balance;
    }

    public int getNums() {
        return nums;
    }

    @JSONField(name = "nums")
    public void setNums(int nums) {
        this.nums = nums;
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


