package com.yunbao.main.bean;

import com.alibaba.fastjson.annotation.JSONField;

public class CompanyBean {

    private int id;

    private String name;

    @JSONField(name = "id")
    public void setId(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    @JSONField(name = "name")
    public void setName(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

}
