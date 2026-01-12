package com.yunbao.main.bean;

import java.util.List;

public class EquipmentIndexData {
    private List<EquipLiangBean> liang_list;
    private List<EquipCarUserBean> car_list;

    public List<EquipLiangBean> getLiang_list() {
        return liang_list;
    }

    public void setLiang_list(List<EquipLiangBean> liang_list) {
        this.liang_list = liang_list;
    }

    public List<EquipCarUserBean> getCar_list() {
        return car_list;
    }

    public void setCar_list(List<EquipCarUserBean> car_list) {
        this.car_list = car_list;
    }
}


