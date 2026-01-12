package com.yunbao.main.bean;

import com.alibaba.fastjson.annotation.JSONField;

public class IncomeSummaryBean {

    //云票/邀请用户
    private int mType;

    //总兑换钻石数/总佣金
    private String mTotalCoin;

    //总兑换云票数
    private String mTotalVotes;

    //总注册用户数
    private String mTotalRegisterNumber;

    //有效总注册用户数
    private String mTotalUselessNumber;

    public String getTotalCoin() {
        return mTotalCoin;
    }

    @JSONField(name = "total_coin")
    public void setTotalCoin(String totalCoin) {
        mTotalCoin = totalCoin;
    }

    public String getTotalVotes() {
        return mTotalVotes;
    }

    @JSONField(name = "total_votes")
    public void setTotalVotes(String totalVotes) {
        mTotalVotes = totalVotes;
    }

    public String getTotalRegisterNumber() {
        return mTotalRegisterNumber;
    }

    @JSONField(name = "total_register_num")
    public void setTotalRegisterNumber(String totalRegisterNumber) {
        mTotalRegisterNumber = totalRegisterNumber;
    }

    public String getTotalUselessNumber() {
        return mTotalUselessNumber;
    }

    @JSONField(name = "total_useless_num")
    public void setTotalUselessNumber(String totalUselessNumber) {
        mTotalUselessNumber = totalUselessNumber;
    }

    public int getType() {
        return mType;
    }

    public void setType(int type) {
        mType = type;
    }
}
