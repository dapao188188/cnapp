package com.yunbao.live.bean;

import com.alibaba.fastjson.annotation.JSONField;
import com.yunbao.common.Constants;
import com.yunbao.common.utils.LanguageUtil;

/**
 * Created by cxf on 2019/4/29.
 */

public class LiveLuckGiftWinBean {

    private String socketMethod;
    private int usertype;
    private String mUid;
    private String mUserNiceName;
    private String mAvatar;
    private String mGiftId;
    private String mGiftName;
    private String mGiftNameEn;
    private String mLuckTime;
    //类型：0Sendplatgift(全站礼物) 1luckWins/luckWin/shenlongWin 4 jackpotWin
    private String msgType;
    // shenlongWin/luckWin/luckWins这三种类型才会有isLuck和isLuckAll字段
    // isLuck = 1 && isLuckall = 0，表示出神龙小奖，isLuck = 1，isLuckall = 1，表示出神龙大奖
    // isLuck = -1 && isLuckAll = -1肯定不是神龙奖
    private String mIsLuck = "-1";
    private String mIsLuckAll = "-1";

    public String getLuckcoin() {
        return luckcoin;
    }

    public void setLuckcoin(String luckcoin) {
        this.luckcoin = luckcoin;
    }

    private String luckcoin;

    public String getSocketMethod() {
        return socketMethod;
    }

    public void setSocketMethod(String socketMethod) {
        this.socketMethod = socketMethod;
    }

    @JSONField(name = "uid")
    public String getUid() {
        return mUid;
    }

    @JSONField(name = "uid")
    public void setUid(String uid) {
        mUid = uid;
    }

    @JSONField(name = "uname")
    public String getUserNiceName() {
        return mUserNiceName;
    }

    @JSONField(name = "uname")
    public void setUserNiceName(String userNiceName) {
        mUserNiceName = userNiceName;
    }

    @JSONField(name = "uhead")
    public String getAvatar() {
        return mAvatar;
    }

    @JSONField(name = "uhead")
    public void setAvatar(String avatar) {
        mAvatar = avatar;
    }

    @JSONField(name = "giftid")
    public String getGiftId() {
        return mGiftId;
    }

    @JSONField(name = "giftid")
    public void setGiftId(String giftId) {
        mGiftId = giftId;
    }

    @JSONField(name = "giftname")
    public String getGiftName() {
        String lang = LanguageUtil.getInstance().getLanguage();
        if (Constants.LANG_EN.equals(lang)) {
            return mGiftNameEn;
        }
        return mGiftName;
    }

    @JSONField(name = "giftname")
    public void setGiftName(String giftName) {
        mGiftName = giftName;
    }

    @JSONField(name = "giftname_en")
    public String getGiftNameEn() {
        return mGiftNameEn;
    }

    @JSONField(name = "giftname_en")
    public void setGiftNameEn(String giftNameEn) {
        mGiftNameEn = giftNameEn;
    }

    @JSONField(name = "lucktimes")
    public String getLuckTime() {
        return mLuckTime;
    }

    @JSONField(name = "lucktimes")
    public void setLuckTime(String luckTime) {
        mLuckTime = luckTime;
    }

    @JSONField(name = "isluck")
    public void setIsLuck(String isLuck) {
        this.mIsLuck = isLuck;
    }

    public String getIsLuck() {
        return mIsLuck;
    }

    @JSONField(name = "isluckall")
    public void setIsLuckAll(String isLuckAll) {
        this.mIsLuckAll = isLuckAll;
    }

    public String getIsLuckAll() {
        return mIsLuckAll;
    }

    @JSONField(name = "msgtype")
    public String getMsgType() {
        return msgType;
    }

    public int getUsertype() {
        return usertype;
    }

    public void setUsertype(int usertype) {
        this.usertype = usertype;
    }

}
