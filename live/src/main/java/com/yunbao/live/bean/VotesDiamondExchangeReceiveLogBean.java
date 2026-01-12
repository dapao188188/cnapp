package com.yunbao.live.bean;

/**
 * 普通用户：收到的云票 -> 钻石 兑换记录
 */
public class VotesDiamondExchangeReceiveLogBean {

    private String id;
    private String addtime;
    private String order_no;
    private String anchor_uid;
    private String anchor_name;
    private String anchor_avatar;
    private String diamond_to_user;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAddtime() {
        return addtime;
    }

    public void setAddtime(String addtime) {
        this.addtime = addtime;
    }

    public String getOrder_no() {
        return order_no;
    }

    public void setOrder_no(String order_no) {
        this.order_no = order_no;
    }

    public String getAnchor_uid() {
        return anchor_uid;
    }

    public void setAnchor_uid(String anchor_uid) {
        this.anchor_uid = anchor_uid;
    }

    public String getAnchor_name() {
        return anchor_name;
    }

    public void setAnchor_name(String anchor_name) {
        this.anchor_name = anchor_name;
    }

    public String getAnchor_avatar() {
        return anchor_avatar;
    }

    public void setAnchor_avatar(String anchor_avatar) {
        this.anchor_avatar = anchor_avatar;
    }

    public String getDiamond_to_user() {
        return diamond_to_user;
    }

    public void setDiamond_to_user(String diamond_to_user) {
        this.diamond_to_user = diamond_to_user;
    }
}



