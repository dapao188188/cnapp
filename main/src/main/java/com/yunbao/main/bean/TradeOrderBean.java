package com.yunbao.main.bean;

/**
 * 交易大厅：订单（用于“我的订单”列表）
 */
public class TradeOrderBean {
    private String id;
    private String listing_id;
    private String seller_uid;
    private String buyer_uid;
    private String type; // votes/gift
    private String votes_amount;
    private String buyer_diamond;
    private String fee_rate;
    private int price;
    private String status;
    private long reserved_until;
    private String created_at;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getListing_id() {
        return listing_id;
    }

    public void setListing_id(String listing_id) {
        this.listing_id = listing_id;
    }

    public String getSeller_uid() {
        return seller_uid;
    }

    public void setSeller_uid(String seller_uid) {
        this.seller_uid = seller_uid;
    }

    public String getBuyer_uid() {
        return buyer_uid;
    }

    public void setBuyer_uid(String buyer_uid) {
        this.buyer_uid = buyer_uid;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getVotes_amount() {
        return votes_amount;
    }

    public void setVotes_amount(String votes_amount) {
        this.votes_amount = votes_amount;
    }

    public String getBuyer_diamond() {
        return buyer_diamond;
    }

    public void setBuyer_diamond(String buyer_diamond) {
        this.buyer_diamond = buyer_diamond;
    }

    public String getFee_rate() {
        return fee_rate;
    }

    public void setFee_rate(String fee_rate) {
        this.fee_rate = fee_rate;
    }

    public int getPrice() {
        return price;
    }

    public void setPrice(int price) {
        this.price = price;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public long getReserved_until() {
        return reserved_until;
    }

    public void setReserved_until(long reserved_until) {
        this.reserved_until = reserved_until;
    }

    public String getCreated_at() {
        return created_at;
    }

    public void setCreated_at(String created_at) {
        this.created_at = created_at;
    }
}


