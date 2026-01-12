package com.yunbao.main.bean;

import java.util.List;

/**
 * 交易大厅：挂单
 */
public class TradeListingBean {
    private String id;
    private String seller_uid;
    private String seller_name;
    private String seller_avatar;
    private String type; // votes / gift
    private String votes_amount;
    private int price;
    private String title;
    private String created_at;
    private List<TradeGiftItemBean> gifts;

    // 我的挂单接口会返回（大厅列表可为空）
    private String status;
    private String reserved_by;
    private long reserved_until;
    private String order_id;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSeller_uid() {
        return seller_uid;
    }

    public void setSeller_uid(String seller_uid) {
        this.seller_uid = seller_uid;
    }

    public String getSeller_name() {
        return seller_name;
    }

    public void setSeller_name(String seller_name) {
        this.seller_name = seller_name;
    }

    public String getSeller_avatar() {
        return seller_avatar;
    }

    public void setSeller_avatar(String seller_avatar) {
        this.seller_avatar = seller_avatar;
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

    public int getPrice() {
        return price;
    }

    public void setPrice(int price) {
        this.price = price;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCreated_at() {
        return created_at;
    }

    public void setCreated_at(String created_at) {
        this.created_at = created_at;
    }

    public List<TradeGiftItemBean> getGifts() {
        return gifts;
    }

    public void setGifts(List<TradeGiftItemBean> gifts) {
        this.gifts = gifts;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getReserved_by() {
        return reserved_by;
    }

    public void setReserved_by(String reserved_by) {
        this.reserved_by = reserved_by;
    }

    public long getReserved_until() {
        return reserved_until;
    }

    public void setReserved_until(long reserved_until) {
        this.reserved_until = reserved_until;
    }

    public String getOrder_id() {
        return order_id;
    }

    public void setOrder_id(String order_id) {
        this.order_id = order_id;
    }
}


