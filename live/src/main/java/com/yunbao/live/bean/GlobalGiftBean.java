package com.yunbao.live.bean;

import com.alibaba.fastjson.annotation.JSONField;

/**
 * 全站礼物实体类
 */
public class GlobalGiftBean {

    private String liveuid_username;
    private String content;
    private int usertype;
    private String mLiveUid;
    private String mLiveName;
    private String mUserName;
    private String mGiftName = "";
    //礼物类型：0全站礼物  1神龙  2luckwin  3豪华礼物
    private int type;
    //礼物类型：0Sendplatgift(全站礼物) 1luckWins/luckWin/shenlongWin 4 jackpotWin
    private String msgtype = "-1";
    private String luckcoin;

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getLiveuid_username() {
        return liveuid_username;
    }

    public void setLiveuid_username(String liveuid_username) {
        this.liveuid_username = liveuid_username;
    }
    public int getUsertype() {
        return usertype;
    }

    public void setUsertype(int usertype) {
        this.usertype = usertype;
    }

    public String getMsgtype() {
        return msgtype;
    }

    public void setMsgtype(String msgtype) {
        this.msgtype = msgtype;
    }

    public String getLuckcoin() {
        return luckcoin;
    }

    public void setLuckcoin(String luckcoin) {
        this.luckcoin = luckcoin;
    }

    public int getType() {
        return type;
    }

    public void setType(int type) {
        this.type = type;
    }

    @JSONField(name = "liveuid")
    public String getLiveUid() {
        return mLiveUid;
    }

    @JSONField(name = "liveuid")
    public void setLiveUid(String liveUid) {
        mLiveUid = liveUid;
    }

    @JSONField(name = "livename")
    public String getLiveName() {
        return mLiveName;
    }

    @JSONField(name = "livename")
    public void setLiveName(String liveName) {
        mLiveName = liveName;
    }

    @JSONField(name = "uname")
    public String getUserName() {
        return mUserName;
    }

    @JSONField(name = "uname")
    public void setUserName(String userName) {
        mUserName = userName;
    }

    @JSONField(name = "giftname")
    public String getGiftName() {
        return mGiftName;
    }

    @JSONField(name = "giftname")
    public void setGiftName(String giftName) {
        mGiftName = giftName;
    }

}