package com.yunbao.common.bean;

import android.text.TextUtils;
import android.view.View;

import com.alibaba.fastjson.annotation.JSONField;
import com.yunbao.common.utils.LanguageUtil;

/**
 * Created by cxf on 2018/10/12.
 */

public class LiveGiftBean {

    public static final int TYPE_NORMAL = 0;
    public static final int TYPE_DELUXE = 1;
    public static final int TYPE_DRAW = 3;
    public static final int MARK_NORMAL = 0;
    public static final int MARK_HOT = 1;
    public static final int MARK_GUARD = 2;
    public static final int MARK_LUCK = 3;

    public boolean isFood() {
        return isFood;
    }

    public void setFood(boolean food) {
        isFood = food;
    }

    private boolean isFood=false;


    private int id;
    private int type;//0 普通礼物 1是豪华礼物
    private int mark;// 0 普通  1热门  2守护 3幸运
    private String name;
    private String nameEn;
    private String price;
    private String icon;
    private boolean checked;
    private int page;
    private View mView;
    private int mStickerId;//道具贴纸ID
    private int mIsGlobal;

    // 食物美食特定参数
    private String giftid_pic;

    // 押8门（美食竞赛）特定参数：倍数（cmf_delicacy_gift.gift_num）
    // 普通礼物列表没有该字段，默认 0
    private int giftNum;

    private int baoxian;  // 0为普通美食  1为宝箱

    private int giftid;

    public int getGiftid() {
        return giftid;
    }

    public void setGiftid(int giftid) {
        this.giftid = giftid;
    }

    public int getBaoxian() {
        return baoxian;
    }

    public void setBaoxian(int baoxian) {
        this.baoxian = baoxian;
    }

    public String getGiftid_pic() {
        return giftid_pic;
    }

    public void setGiftid_pic(String giftid_pic) {
        this.giftid_pic = giftid_pic;
    }

    @JSONField(name = "gift_num")
    public int getGiftNum() {
        return giftNum;
    }

    @JSONField(name = "gift_num")
    public void setGiftNum(int giftNum) {
        this.giftNum = giftNum;
    }

    public int getId() {
        return giftid == 0 ? id : giftid;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getType() {
        return type;
    }

    public void setType(int type) {
        this.type = type;
    }

    public int getMark() {
        return mark;
    }

    public void setMark(int mark) {
        this.mark = mark;
    }

    public String getNameTrans() {
        if (LanguageUtil.isZh()) {
            return name;
        }
        return nameEn;
    }

    @JSONField(name = "giftname")
    public String getName() {
        return name;
    }

    @JSONField(name = "giftname")
    public void setName(String name) {
        this.name = name;
    }

    @JSONField(name = "giftname_en")
    public String getNameEn() {
        return nameEn;
    }

    @JSONField(name = "giftname_en")
    public void setNameEn(String nameEn) {
        this.nameEn = nameEn;
    }

    @JSONField(name = "needcoin")
    public String getPrice() {
        return price;
    }

    @JSONField(name = "needcoin")
    public void setPrice(String price) {
        this.price = price;
    }

    @JSONField(name = "gifticon")
    public String getIcon() {
        return icon == null ? giftid_pic : icon;
    }

    @JSONField(name = "gifticon")
    public void setIcon(String icon) {
        this.icon = icon;
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public View getView() {
        return mView;
    }

    public void setView(View view) {
        mView = view;
    }

    @JSONField(name = "sticker_id")
    public int getStickerId() {
        return mStickerId;
    }

    @JSONField(name = "sticker_id")
    public void setStickerId(int stickerId) {
        mStickerId = stickerId;
    }

    public boolean isSticker() {
        return mStickerId != 0;
    }

    @JSONField(name = "isplatgift")
    public int getIsGlobal() {
        return mIsGlobal;
    }

    @JSONField(name = "isplatgift")
    public void setIsGlobal(int isGlobal) {
        mIsGlobal = isGlobal;
    }

    public boolean isGlobal() {
        return mIsGlobal == 1;
    }

}
