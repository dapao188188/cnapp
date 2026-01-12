package com.yunbao.live.views;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.util.Log;
import androidx.fragment.app.DialogFragment;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.Constants;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.bean.LiveGiftBean;
import com.yunbao.common.event.CoinChangeEvent;
import com.yunbao.common.event.PageGiftTotalChangeEvent;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.bean.BackPackGiftBean;
import com.yunbao.live.dialog.OneExchangeGiftConfirmFragment;
import com.yunbao.live.event.FreshPackageGiftEvent;
import com.yunbao.live.http.LiveHttpConsts;
import com.yunbao.live.http.LiveHttpUtil;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * Created by cxf on 2019/8/28.
 * 礼物 背包
 */

public class LiveGiftPackageViewHolder extends AbsLiveGiftViewHolder {

    private TextView mTvOneExchange;
    private static final String TAG = "LiveGiftPackageVH";

    public LiveGiftPackageViewHolder(Context context, ViewGroup parentView, String liveUid, String stream) {
        super(context, parentView, liveUid, stream);
    }

    @Override
    protected void processArguments(Object... args) {
        mLiveUid = (String) args[0];
        mStream = (String) args[1];
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_live_gift_package;
    }

    @Override
    public void init() {
        super.init();
        if (!EventBus.getDefault().isRegistered(this)){
            EventBus.getDefault().register(this);
        }
        mTvOneExchange = findViewById(R.id.tv_one_exchange);
        // 产品需求：隐藏“兑换”入口（背包内一键兑换）
        changeOneExchangeUIVisibility(false);
    }

    /**
     * 改变一键兑换UI可见状态
     */
    private void changeOneExchangeUIVisibility(boolean isShow) {
        if (mTvOneExchange == null) {
            return;
        }
        if (isShow) {
            mTvOneExchange.setVisibility(View.VISIBLE);
            mTvOneExchange.setOnClickListener(this);
        } else {
            mTvOneExchange.setVisibility(View.GONE);
            mTvOneExchange.setOnClickListener(null);
        }
    }

    private static int safeParseInt(String s, int defaultVal) {
        if (TextUtils.isEmpty(s)) {
            return defaultVal;
        }
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return defaultVal;
        }
    }

    /**
     * 一键兑换仅对“已审核主播”开放
     * 由于后端字段命名可能存在差异，这里兼容多个常见字段；只要能明确判断为主播才返回 true。
     * 无法判断时默认返回 false（更安全：宁可不展示，也不要误放开给普通用户）。
     */
    private boolean isApprovedAnchorUser() {
        String userInfoJson = SpUtil.getInstance().getStringValue(SpUtil.USER_INFO);
        if (TextUtils.isEmpty(userInfoJson)) {
            return false;
        }
        JSONObject obj;
        try {
            obj = JSON.parseObject(userInfoJson);
        } catch (Exception e) {
            return false;
        }
        if (obj == null) {
            return false;
        }

        // 兼容字段：1 表示是主播/已通过审核（不同后端命名差异很大）
        final String[] intKeys = new String[]{
                "is_anchor", "isanchor", "isAnchor",
                "is_zhubo", "iszhibo", "is_zhibo", "iszb",
                "isauth", "is_auth", "auth", "auth_status", "authStatus",
                "anchor", "anchor_status", "anchorStatus",
                "live_auth", "liveAuth", "live_apply_status", "apply_live_status",
                "is_live_auth", "isLiveAuth"
        };
        for (String k : intKeys) {
            if (obj.containsKey(k)) {
                try {
                    return obj.getIntValue(k) == 1;
                } catch (Exception ignore) {
                    // continue
                }
            }
        }

        // 兼容字段：true/false
        final String[] boolKeys = new String[]{"anchor", "is_anchor_user", "isAnchorUser"};
        for (String k : boolKeys) {
            if (obj.containsKey(k)) {
                try {
                    return obj.getBooleanValue(k);
                } catch (Exception ignore) {
                    // continue
                }
            }
        }

        // 无法明确判断，默认不展示
        return false;
    }

    public void loadData() {
        if (!isFirstLoadData()) {
            return;
        }
        _loadData(false);
    }

    private void _loadData(boolean isRefresh) {
        if(mActionListener != null){
            mActionListener.onCountChanged(mCount + "");
        }
        // 普通用户（非已审核主播）直接隐藏并禁用“一键兑换”
        if (!isApprovedAnchorUser()) {
            changeOneExchangeUIVisibility(false);
        } else {
            // 主播仍需走后端开关：hasOneExchangeStatus = 1 显示
            LiveHttpUtil.hasOneExchangeStatus(new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (code == 0 && info.length > 0) {
                        JSONObject obj = JSON.parseObject(info[0]);
                        int hasOneExchangeStatus = obj.getIntValue("hasOneExchangeStatus");
                        changeOneExchangeUIVisibility(hasOneExchangeStatus == 1);
                    }
                }
            });
        }
        // 注意：mContext 在 DialogFragment 场景下可能是 ContextThemeWrapper，不一定是 LiveActivity
        // 这里必须做类型保护，否则点击“背包”会 ClassCastException 导致直接退回首页
        int liveType = 0;
        if (mContext instanceof LiveActivity) {
            liveType = ((LiveActivity) mContext).isChatRoom() ? 1 : 0;
        }
        LiveHttpUtil.getBackpack(liveType, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    List<BackPackGiftBean> list = JSON.parseArray( obj.getString("list"), BackPackGiftBean.class);
                    // 兼容：后端可能返回“简化背包条目”（仅 giftid/nums），这种礼物多半已下架或缺少关键信息；
                    // 继续展示会导致送礼时报“礼物信息不存在”。这里先过滤掉，避免用户点到无效礼物。
                    if (list != null && !list.isEmpty()) {
                        Iterator<BackPackGiftBean> it = list.iterator();
                        while (it.hasNext()) {
                            BackPackGiftBean b = it.next();
                            if (b == null || b.getId() <= 0) {
                                it.remove();
                                continue;
                            }
                            boolean noName = TextUtils.isEmpty(b.getName()) && TextUtils.isEmpty(b.getNameEn());
                            boolean noIcon = TextUtils.isEmpty(b.getIcon());
                            boolean noPrice = TextUtils.isEmpty(b.getPrice());
                            if (noName && noIcon && noPrice) {
                                it.remove();
                            }
                        }
                    }
                    if (list != null && !list.isEmpty()) {
                        Collections.sort(list,new Comparator<BackPackGiftBean>(){
                            public int compare(BackPackGiftBean bean0, BackPackGiftBean bean1) {
                                //第一次比较专业
                                int i = 0;
                                if (bean0.getMark()== LiveGiftBean.MARK_LUCK&&bean1.getMark()!=LiveGiftBean.MARK_LUCK){
                                    i = -1;
                                }else if (bean0.getMark()!= LiveGiftBean.MARK_LUCK&&bean1.getMark()==LiveGiftBean.MARK_LUCK){
                                    i = 1;
                                }else {
                                    // 后端可能返回简化条目（只有 giftid/nums），price 为空时不能直接 parseInt
                                    int p0 = safeParseInt(bean0.getPrice(), Integer.MAX_VALUE);
                                    int p1 = safeParseInt(bean1.getPrice(), Integer.MAX_VALUE);
                                    if (p0 > p1){
                                        i = 1;
                                    }else if (p0 < p1){
                                        i = -1;
                                    }else {
                                        if (bean0.getNums()>bean1.getNums()){
                                            i = -1;
                                        }else if (bean0.getNums()<bean1.getNums()){
                                            i = 1;
                                        }else {
                                            i = 0;
                                        }

                                    }
                                }
                                return i;
                            }
                        });
                    }
                    if (list != null) {
                        if (isRefresh) {
                            refreshGiftList(list);
                        } else {
                            showGiftList(list);
                        }
                        if (mTvOneExchange != null) {
                            mTvOneExchange.setEnabled(!list.isEmpty());
                        }
                    }
                    EventBus.getDefault().post(new PageGiftTotalChangeEvent(obj.getString("total")));
                    EventBus.getDefault().post(new CoinChangeEvent(obj.getString("coin")));
                }
            }

            @Override
            public void onFinish() {
                if (mLoading != null) {
                    mLoading.setVisibility(View.INVISIBLE);
                }
            }
        });
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onPackageGiftEvent(FreshPackageGiftEvent event) {
        _loadData(true);
    }

    @Override
    public void onClick(View v) {
        super.onClick(v);
        int id = v.getId();
        if (id == R.id.tv_one_exchange) {
            // 一键兑换
            if (!isApprovedAnchorUser()) {
                // 正常情况下按钮会被隐藏，这里是兜底防御
                return;
            }
            if (mContext instanceof LiveActivity) {
                LiveActivity activity = ((LiveActivity)mContext);
                OneExchangeGiftConfirmFragment fragment = new OneExchangeGiftConfirmFragment();
                fragment.show(activity.getSupportFragmentManager(), OneExchangeGiftConfirmFragment.class.getSimpleName());
                fragment.setOnClickListener(new OneExchangeGiftConfirmFragment.OnClickListener() {
                    @Override
                    public void onCancel(DialogFragment dialogFragment) {
                        dialogFragment.dismiss();
                    }

                    @Override
                    public void onConfirm(DialogFragment dialogFragment) {
                        if (dialogFragment instanceof OneExchangeGiftConfirmFragment) {
                            OneExchangeGiftConfirmFragment f = (OneExchangeGiftConfirmFragment) dialogFragment;
                            boolean proxy = f.isProxyMode();
                            String toUid = proxy ? f.getTargetUid() : "";
                            if (!TextUtils.isEmpty(toUid) && !toUid.matches("\\d+")) {
                                ToastUtil.show("请输入正确的用户ID");
                                return;
                            }
                            com.yunbao.live.adapter.ExchangePackageAdapter.ExchangePackage pkg = f.getSelectedPackage();
                            if (pkg == null) {
                                ToastUtil.show("请选择兑换套餐");
                                return;
                            }
                            final String finalStream = mStream;
                            final int finalLiveType = ((LiveActivity) mContext).isChatRoom() ? 1 : 0;
                            final String finalToUid = toUid;
                            final String diamond = String.valueOf(pkg.diamond);
                            LiveHttpUtil.votesToDiamondExchange(finalStream, finalLiveType, finalToUid, diamond, new HttpCallback() {
                            @Override
                            public void onSuccess(int code, String msg, String[] info) {
                                ToastUtil.show(msg);
                                if (code == 0) {
                                    // 兑换成功后刷新用户云票余额，避免需要重登才更新
                                    LiveHttpUtil.refreshBaseInfo(null);
                                    _loadData(true);
                                    dialogFragment.dismiss();
                                }
                            }
                        });
                        }
                    }
                });
            }
        }
    }

    @Override
    public int getGiftType() {
        return Constants.GIFT_TYPE_PACK;
    }

    @Override
    public void onDestroy() {
        LiveHttpUtil.cancel(LiveHttpConsts.GET_BACK_PACK);
        EventBus.getDefault().unregister(this);
        super.onDestroy();
    }

    public void reducePackageCount(int giftId, int count,int allmoney) {
        if (mLiveGiftPagerAdapter != null) {
            mLiveGiftPagerAdapter.reducePackageCount(giftId, count,allmoney);
        }
    }
}
