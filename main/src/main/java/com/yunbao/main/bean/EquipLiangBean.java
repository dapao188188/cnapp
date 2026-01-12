package com.yunbao.main.bean;

public class EquipLiangBean {
    private int id;
    private String name;
    private int state; // 1使用中 0未使用

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getState() {
        return state;
    }

    public void setState(int state) {
        this.state = state;
    }
}


