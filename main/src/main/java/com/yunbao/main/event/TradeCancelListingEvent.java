package com.yunbao.main.event;

import com.yunbao.main.bean.TradeListingBean;

/**
 * 交易大厅：从列表点击“取消挂单”触发的事件兜底（避免 Adapter 回调丢失导致无响应）
 */
public class TradeCancelListingEvent {
    private final TradeListingBean bean;

    public TradeCancelListingEvent(TradeListingBean bean) {
        this.bean = bean;
    }

    public TradeListingBean getBean() {
        return bean;
    }
}


