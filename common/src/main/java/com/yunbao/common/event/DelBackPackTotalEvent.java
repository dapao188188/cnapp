package com.yunbao.common.event;

public class DelBackPackTotalEvent {

    public DelBackPackTotalEvent(int s) {
        total=s;

    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    private int total;

}
