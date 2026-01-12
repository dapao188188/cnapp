package com.yunbao.main.bean;

import com.yunbao.live.bean.BackPackGiftBean;

/**
 * 交易大厅：礼物选择条目（带选择数量）
 */
public class TradeGiftSelectItem {
    private BackPackGiftBean gift;
    private int selected; // 选择数量

    public TradeGiftSelectItem(BackPackGiftBean gift) {
        this.gift = gift;
    }

    public BackPackGiftBean getGift() {
        return gift;
    }

    public int getSelected() {
        return selected;
    }

    public void setSelected(int selected) {
        this.selected = selected;
    }

    public int getStock() {
        return gift != null ? gift.getNums() : 0;
    }
}


