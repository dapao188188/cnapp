package com.yunbao.main.bean;

import java.io.Serializable;

public class FeedBackBean implements Serializable {
    public String getTecoyer() {
        return tecoyer;
    }

    public void setTecoyer(String tecoyer) {
        this.tecoyer = tecoyer;
    }

    /**
     * id : 7
     * pid : 0
     * uid : 105085
     * type : 1
     * title :
     * version : 9
     * model : MI 6X
     * content : 来咯来咯
     * addtime : 1715080479
     * status : 0
     * recover : null
     * admin_id : 0
     * uptime : 0
     * thumb :
     */

    private String tecoyer;

    private int id;
    private int pid;
    private int uid;
    private int type;
    private String title;
    private String version;
    private String model;
    private String content;
    private long addtime;
    private int status;
    private String recover;
    private int admin_id;
    private int uptime;
    private String thumb;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getPid() {
        return pid;
    }

    public void setPid(int pid) {
        this.pid = pid;
    }

    public int getUid() {
        return uid;
    }

    public void setUid(int uid) {
        this.uid = uid;
    }

    public int getType() {
        return type;
    }

    public void setType(int type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public long getAddtime() {
        return addtime;
    }

    public void setAddtime(long addtime) {
        this.addtime = addtime;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getRecover() {
        return recover;
    }

    public void setRecover(String recover) {
        this.recover = recover;
    }

    public int getAdmin_id() {
        return admin_id;
    }

    public void setAdmin_id(int admin_id) {
        this.admin_id = admin_id;
    }

    public int getUptime() {
        return uptime;
    }

    public void setUptime(int uptime) {
        this.uptime = uptime;
    }

    public String getThumb() {
        return thumb;
    }

    public void setThumb(String thumb) {
        this.thumb = thumb;
    }
}
