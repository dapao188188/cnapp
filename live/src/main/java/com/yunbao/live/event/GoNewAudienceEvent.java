package com.yunbao.live.event;

import com.yunbao.live.bean.LiveBean;

public class GoNewAudienceEvent {

    public LiveBean getBean() {
        return bean;
    }

    public void setBean(LiveBean bean) {
        this.bean = bean;
    }

    private LiveBean bean;


}
