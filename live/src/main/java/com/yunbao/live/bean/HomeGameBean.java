package com.yunbao.live.bean;

import android.os.Parcel;
import android.os.Parcelable;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import com.alibaba.fastjson.annotation.JSONField;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;

/**
 * Created by cxf on 2017/8/9.
 */

public class HomeGameBean {
    private int id;
    private String category;
    private String icon;
    private String name;
    private String code;

    @JSONField(name = "id")
    public int getId() {
        return id;
    }

    @JSONField(name = "id")
    public void setId(int id) {
        this.id = id;
    }

    @JSONField(name = "category")
    public String getCategory() {
        return category;
    }

    @JSONField(name = "category")
    public void setCategory(String category) {
        this.category = category;
    }

    @JSONField(name = "icon")
    public String getIcon() {
        return icon;
    }

    @JSONField(name = "icon")
    public void setIcon(String icon) {
        this.icon = icon;
    }

    @JSONField(name = "name")
    public String getName() {
        return name;
    }

    @JSONField(name = "name")
    public void setName(String name) {
        this.name = name;
    }

    @JSONField(name = "code")
    public String getCode() {
        return code;
    }

    @JSONField(name = "code")
    public void setCode(String code) {
        this.code = code;
    }
}