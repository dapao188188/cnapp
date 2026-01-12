package com.yunbao.live.bean;

import com.alibaba.fastjson.annotation.JSONField;

public class DailyTaskBean {
    private String mId;
    private String mTitle;
    private String mTip;
    private int mStatus;// 0代表未达标  1代表可领取  2代表已领取
    // 客户端扩展字段：用于对接独立任务系统 IncomeTask.*
    private int mActionType; // 0=旧接口/未知 1=每日档位 2=签到奖励
    private int mTier;       // 每日档位 1-6，非档位为0

    @JSONField(name = "id")
    public String getId() {
        return mId;
    }

    @JSONField(name = "id")
    public void setId(String id) {
        mId = id;
    }

    @JSONField(name = "title")
    public String getTitle() {
        return mTitle;
    }

    @JSONField(name = "title")
    public void setTitle(String title) {
        mTitle = title;
    }

    @JSONField(name = "tip_m")
    public String getTip() {
        return mTip;
    }

    @JSONField(name = "tip_m")
    public void setTip(String tip) {
        mTip = tip;
    }

    @JSONField(name = "state")
    public int getStatus() {
        return mStatus;
    }

    @JSONField(name = "state")
    public void setStatus(int status) {
        mStatus = status;
    }

    public int getActionType() {
        return mActionType;
    }

    public void setActionType(int actionType) {
        mActionType = actionType;
    }

    public int getTier() {
        return mTier;
    }

    public void setTier(int tier) {
        mTier = tier;
    }
}
