package com.yunbao.main.bean;

public class EquipCarUserBean {
    private int carid;
    private int status; // 1使用中 0未使用
    private String endtime_date;
    private EquipCarInfoBean carinfo;

    public int getCarid() {
        return carid;
    }

    public void setCarid(int carid) {
        this.carid = carid;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getEndtime_date() {
        return endtime_date;
    }

    public void setEndtime_date(String endtime_date) {
        this.endtime_date = endtime_date;
    }

    public EquipCarInfoBean getCarinfo() {
        return carinfo;
    }

    public void setCarinfo(EquipCarInfoBean carinfo) {
        this.carinfo = carinfo;
    }
}


