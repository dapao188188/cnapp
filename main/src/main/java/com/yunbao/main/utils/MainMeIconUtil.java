package com.yunbao.main.utils;

import android.content.Context;
import android.text.TextUtils;
import android.widget.ImageView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.core.widget.ImageViewCompat;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.bean.UserItemBean;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.main.R;

/**
 * “我的”页面入口图标本地化（统一风格）
 * - 后端返回的 thumb 是旧素材/多账号七牛，风格不稳定
 * - 这里按 id/name 映射到本地 vector，并为“认证管理”提供两种状态图标
 */
public class MainMeIconUtil {

    public static class IconSpec {
        @DrawableRes public final int iconRes;
        @ColorRes public final int tintRes;

        public IconSpec(@DrawableRes int iconRes, @ColorRes int tintRes) {
            this.iconRes = iconRes;
            this.tintRes = tintRes;
        }
    }

    /**
     * @return true 表示已使用本地 icon；false 表示应走原来的网络 thumb
     */
    public static boolean applyLocalIcon(Context context, UserItemBean bean, ImageView target) {
        if (context == null || bean == null || target == null) {
            return false;
        }
        IconSpec spec = getIconSpec(bean);
        if (spec == null || spec.iconRes == 0) {
            return false;
        }
        target.setImageResource(spec.iconRes);
        ImageViewCompat.setImageTintList(target,
                androidx.core.content.ContextCompat.getColorStateList(context, spec.tintRes));
        return true;
    }

    private static IconSpec getIconSpec(UserItemBean bean) {
        final int id = bean.getId();
        final String name = safe(bean.getName());

        // 直播记录（认证主播将“认证管理”入口替换为此文案）
        if (name.contains("直播记录")) {
            return new IconSpec(R.drawable.ic_me_record, R.color.nav_text_checked);
        }

        // 交易大厅
        if (name.contains("交易大厅") || name.contains("交易")) {
            return new IconSpec(R.drawable.ic_me_trade, R.color.nav_text_checked);
        }

        // 认证管理：两种状态图标
        if (name.contains("认证") || name.toLowerCase().contains("auth")) {
            return new IconSpec(isAuthPassed() ? R.drawable.ic_me_auth_done : R.drawable.ic_me_auth_pending,
                    isAuthPassed() ? R.color.nav_text_checked : R.color.nav_neon_purple);
        }

        // 先按 id 映射（稳定）
        switch (id) {
            case 19: // 我的视频
                return new IconSpec(R.drawable.ic_me_video, R.color.nav_text_checked);
            case 23: // 我的动态
                return new IconSpec(R.drawable.ic_me_dynamic, R.color.nav_neon_purple);
            case 2: // 我的钱包/钻石
                return new IconSpec(R.drawable.ic_me_wallet, R.color.nav_text_checked);
            case 1: // 我的收益
                return new IconSpec(R.drawable.ic_me_income, R.color.nav_text_checked);
            case 25: // 每日任务
                return new IconSpec(R.drawable.ic_me_task, R.color.nav_text_checked);
            case 26: // 记录（幸运大转盘中奖记录）
                return new IconSpec(R.drawable.ic_me_record, R.color.nav_text_checked);
            case 28: // 兑换券（礼物兑换列表）
            case 24: // 钻石兑换劵（付费内容入口被改为兑换码）
                return new IconSpec(R.drawable.ic_me_ticket, R.color.nav_text_checked);
            case 20: // 房间管理
                return new IconSpec(R.drawable.ic_me_room_manage, R.color.nav_text_checked);
            case 13: // 设置
                return new IconSpec(R.drawable.ic_me_settings, R.color.nav_text_checked);
            case 21: // 客服
                return new IconSpec(R.drawable.ic_me_service, R.color.nav_text_checked);
            case 22: // 我的小店
                return new IconSpec(R.drawable.ic_me_shop, R.color.nav_text_checked);
            case 6: // 家族中心
                return new IconSpec(R.drawable.ic_me_family, R.color.nav_text_checked);
            case 8: // 三级分销
                return new IconSpec(R.drawable.ic_me_distribute, R.color.nav_text_checked);
            case 27: // 青少年模式
                return new IconSpec(R.drawable.ic_me_teen, R.color.nav_text_checked);
            default:
                break;
        }

        // 再按 name 兜底（服务端新增入口时也能有统一图标）
        if (name.contains("视频")) return new IconSpec(R.drawable.ic_me_video, R.color.nav_text_checked);
        if (name.contains("动态")) return new IconSpec(R.drawable.ic_me_dynamic, R.color.nav_neon_purple);
        if (name.contains("等级")) return new IconSpec(R.drawable.ic_me_level, R.color.nav_text_checked);
        if (name.contains("道具")) return new IconSpec(R.drawable.ic_me_prop, R.color.nav_text_checked);
        if (name.contains("收益")) return new IconSpec(R.drawable.ic_me_income, R.color.nav_text_checked);
        if (name.contains("任务")) return new IconSpec(R.drawable.ic_me_task, R.color.nav_text_checked);
        if (name.contains("记录")) return new IconSpec(R.drawable.ic_me_record, R.color.nav_text_checked);
        if (name.contains("兑换")) return new IconSpec(R.drawable.ic_me_ticket, R.color.nav_text_checked);
        if (name.contains("房间")) return new IconSpec(R.drawable.ic_me_room_manage, R.color.nav_text_checked);
        return null;
    }

    /**
     * auth 状态字段名各版本不同，这里做兼容解析：
     * - auth_status / authStatus / is_auth / isAuth / isattestation / attestation 等
     * 取值规则：
     * - is_auth == 1 认为通过
     * - auth_status == 2 认为通过（常见：0未提交 1审核中 2通过 3拒绝）
     */
    private static boolean isAuthPassed() {
        try {
            String json = SpUtil.getInstance().getStringValue(SpUtil.USER_INFO);
            if (TextUtils.isEmpty(json)) {
                return false;
            }
            JSONObject obj = JSON.parseObject(json);
            if (obj == null) {
                return false;
            }
            // boolean-like
            int isAuth = firstInt(obj, "is_auth", "isAuth", "isauth", "is_attest", "isattest", "isattestation", "attestation");
            if (isAuth == 1) {
                return true;
            }
            int status = firstInt(obj, "auth_status", "authStatus", "rz_status", "cert_status", "attest_status");
            return status == 2;
        } catch (Exception e) {
            return false;
        }
    }

    private static int firstInt(JSONObject obj, String... keys) {
        if (obj == null || keys == null) return 0;
        for (String k : keys) {
            if (TextUtils.isEmpty(k)) continue;
            if (obj.containsKey(k)) {
                try {
                    return obj.getIntValue(k);
                } catch (Exception ignore) {
                }
            }
        }
        return 0;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}


