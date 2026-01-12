package com.yunbao.live.bean;

/**
 * 云票 -> 钻石 兑换记录
 */
public class VotesDiamondExchangeLogBean {

    private String id;
    private String addtime;
    private String order_no;
    private String to_uid;
    private String to_name;
    private String to_avatar;
    private String votes_net;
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

    public String getTo_uid() {
        return to_uid;
    }

    public void setTo_uid(String to_uid) {
        this.to_uid = to_uid;
    }

    public String getTo_name() {
        return to_name;
    }

    public void setTo_name(String to_name) {
        this.to_name = to_name;
    }

    public String getTo_avatar() {
        return to_avatar;
    }

    public void setTo_avatar(String to_avatar) {
        this.to_avatar = to_avatar;
    }

    public String getVotes_net() {
        return votes_net;
    }

    public void setVotes_net(String votes_net) {
        this.votes_net = votes_net;
    }

    public String getDiamond_to_user() {
        return diamond_to_user;
    }

    public void setDiamond_to_user(String diamond_to_user) {
        this.diamond_to_user = diamond_to_user;
    }
}


