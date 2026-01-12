package com.yunbao.live.event;

public class ShowUserDialogEvent {

    public ShowUserDialogEvent(String ids){
        id=ids;
    }
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    private String id;
}
