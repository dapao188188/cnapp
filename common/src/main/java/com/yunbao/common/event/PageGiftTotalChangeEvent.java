package com.yunbao.common.event;

public class PageGiftTotalChangeEvent {

    public PageGiftTotalChangeEvent(String s) {
        total=s;

    }

    public String getTotal() {
        return total;
    }

    public void setTotal(String total) {
        this.total = total;
    }

    private String total;

}
