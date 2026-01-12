package com.yunbao.live.bean;

import java.util.List;

public class BeautyBean {

    public List<BeautyInnerBean> getBeans() {
        return beans;
    }

    public void setBeans(List<BeautyInnerBean> beans) {
        this.beans = beans;
    }

    private List<BeautyInnerBean> beans;


    public static class BeautyInnerBean{
        public  BeautyInnerBean(int name,boolean checked,int value){
        this.name=name;
        this.checked=checked;
        this.value=value;
        }

        public int getName() {
            return name;
        }

        public void setName(int name) {
            this.name = name;
        }

        public boolean isChecked() {
            return checked;
        }

        public void setChecked(boolean checked) {
            this.checked = checked;
        }

        public int getValue() {
            return value;
        }

        public void setValue(int value) {
            this.value = value;
        }

        int name;
        boolean checked;
        int value;
    }




}
