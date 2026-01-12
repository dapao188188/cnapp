package com.yunbao.main.bean;

import com.alibaba.fastjson.annotation.JSONField;

public class PropCarItemBean {
    private int id;
    private String name;
    private String thumb;
    private long needcoin;
    private long score;
    private String swf;

    @JSONField(name = "id")
    public int getId() {
        return id;
    }

    @JSONField(name = "id")
    public void setId(int id) {
        this.id = id;
    }

    @JSONField(name = "name")
    public String getName() {
        return name;
    }

    @JSONField(name = "name")
    public void setName(String name) {
        this.name = name;
    }

    @JSONField(name = "thumb")
    public String getThumb() {
        return thumb;
    }

    @JSONField(name = "thumb")
    public void setThumb(String thumb) {
        this.thumb = thumb;
    }

    @JSONField(name = "needcoin")
    public long getNeedcoin() {
        return needcoin;
    }

    @JSONField(name = "needcoin")
    public void setNeedcoin(long needcoin) {
        this.needcoin = needcoin;
    }

    @JSONField(name = "score")
    public long getScore() {
        return score;
    }

    @JSONField(name = "score")
    public void setScore(long score) {
        this.score = score;
    }

    @JSONField(name = "swf")
    public String getSwf() {
        return swf;
    }

    @JSONField(name = "swf")
    public void setSwf(String swf) {
        this.swf = swf;
    }
}


