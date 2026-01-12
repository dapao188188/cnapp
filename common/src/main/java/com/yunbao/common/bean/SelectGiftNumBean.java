package com.yunbao.common.bean;

public class SelectGiftNumBean {

    public SelectGiftNumBean(int i, boolean s){
        num=i;
        selecetd=s;
    }

    public int getNum() {
        return num;
    }

    public void setNum(int num) {
        this.num = num;
    }

    public boolean isSelecetd() {
        return selecetd;
    }

    public void setSelecetd(boolean selecetd) {
        this.selecetd = selecetd;
    }

    private int num;
    private boolean selecetd;
}
