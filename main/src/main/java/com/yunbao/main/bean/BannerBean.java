package com.yunbao.main.bean;

import android.text.TextUtils;

import com.alibaba.fastjson.annotation.JSONField;

/**
 * Created by cxf on 2019/3/30.
 */

public class BannerBean {
    private String mImageUrl;
    private String mLink;

    @JSONField(name = "slide_pic")
    public String getImageUrl() {
        return mImageUrl;
    }

    @JSONField(name = "slide_pic")
    public void setImageUrl(String imageUrl) {
        mImageUrl = imageUrl;
    }

    // 兼容服务端字段变更：图片字段可能不是 slide_pic
    @JSONField(name = "slide_pic_url")
    public void setImageUrl2(String imageUrl) {
        mImageUrl = imageUrl;
    }

    @JSONField(name = "image")
    public void setImageUrl3(String imageUrl) {
        mImageUrl = imageUrl;
    }

    @JSONField(name = "img")
    public void setImageUrl4(String imageUrl) {
        mImageUrl = imageUrl;
    }

    @JSONField(name = "pic")
    public void setImageUrl5(String imageUrl) {
        mImageUrl = imageUrl;
    }

    @JSONField(name = "thumb")
    public void setImageUrl6(String imageUrl) {
        mImageUrl = imageUrl;
    }

    @JSONField(name = "url")
    public void setImageUrl7(String imageUrl) {
        mImageUrl = imageUrl;
    }

    @JSONField(name = "slide_url")
    public String getLink() {
        return mLink;
    }

    @JSONField(name = "slide_url")
    public void setLink(String link) {
        mLink = link;
    }

    // 兼容服务端字段变更：跳转字段可能不是 slide_url
    @JSONField(name = "link")
    public void setLink2(String link) {
        mLink = link;
    }

    @JSONField(name = "href")
    public void setLink3(String link) {
        mLink = link;
    }

    @JSONField(name = "jump_url")
    public void setLink4(String link) {
        mLink = link;
    }

    @JSONField(name = "jumpUrl")
    public void setLink5(String link) {
        mLink = link;
    }

    public boolean isEqual(BannerBean bean) {
        if (bean == null) {
            return false;
        }
        if (TextUtils.isEmpty(mImageUrl) || !mImageUrl.equals(bean.getImageUrl())) {
            return false;
        }
        if (TextUtils.isEmpty(mLink) || !mLink.equals(bean.getLink())) {
            return false;
        }
        return true;
    }
}
