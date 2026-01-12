package com.yunbao.live.views;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.LiveGiftBean;
import com.yunbao.common.event.CoinChangeEvent;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.event.FreshFoodGiftEvent;
import com.yunbao.live.http.LiveHttpUtil;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by cxf on 2019/8/28.
 * 礼物 礼物
 */

public class LiveGiftGiftViewHolder extends AbsLiveGiftViewHolder {

    private TextView mCoin;
    private boolean mIsFoods;
    private List<LiveGiftBean> mlist;
    private int mFilterMark = -1; // -1表示不过滤，其他值表示只显示对应mark的礼物
    private boolean mFilterFallbackToastShown = false;

    public LiveGiftGiftViewHolder(Context context, ViewGroup parentView, String liveUid, String stream, boolean isFoods) {
        super(context, parentView, liveUid, stream);
        mIsFoods = isFoods;
    }
    
    public LiveGiftGiftViewHolder(Context context, ViewGroup parentView, String liveUid, String stream, boolean isFoods, int filterMark) {
        super(context, parentView, liveUid, stream);
        mIsFoods = isFoods;
        mFilterMark = filterMark;
    }

    @Override
    protected void processArguments(Object... args) {
        mLiveUid = (String) args[0];
        mStream = (String) args[1];
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_live_gift_gift;
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onFollowEvent(FreshFoodGiftEvent e) {
        if (mIsFoods) {
            LiveHttpUtil.getFoodsBackpack(((LiveActivity) mContext).isChatRoom() ? 1 : 0, new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (code == 0 && info.length > 0) {
                        JSONObject obj = JSON.parseObject(info[0]);
                        String giftJson = obj.getString("giftlist");
                        List<LiveGiftBean> list = JSON.parseArray(giftJson, LiveGiftBean.class);

//                        CommonAppConfig.getInstance().setGiftDaoListJson(obj.getString("proplist"));
                        for (int i = 0; i < list.size(); i++) {
                            list.get(i).setFood(true);
                            if (mCurLiveGiftBean!=null&&mCurLiveGiftBean.isChecked()&&mCurLiveGiftBean.getId()==list.get(i).getId()){
                                list.get(i).setChecked(true);
                            }
                        }
                        refreshGiftList(list);
                        EventBus.getDefault().post(new CoinChangeEvent(obj.getString("coin")));
                        mCoin.setText(obj.getString("coin"));
                    }
                }

                @Override
                public void onFinish() {
                    if (mLoading != null) {
                        mLoading.setVisibility(View.INVISIBLE);
                    }
                }
            });
            //刷新背包数据

        }

    }

    @Override
    public void init() {
        super.init();
        if (!EventBus.getDefault().isRegistered(this)){
            EventBus.getDefault().register(this);
        }
        mCoin = findViewById(R.id.coin);
        findViewById(R.id.btn_charge).setOnClickListener(this);
    }

    public void loadData() {
        if (mActionListener != null) {
            mActionListener.onCountChanged(mCount+"");
            if (getNumAdapter()!=null&&getNumList()!=null){
                for (int z=0;z<getNumList().size();z++){
                    if (getNumList().get(z).getNum()==mCount){
                        getNumList().get(z).setSelecetd(true);
                    }else {
                        getNumList().get(z).setSelecetd(false);
                    }
                    getNumAdapter().notifyItemChanged(z);
                }

            }
        }
        if (!isFirstLoadData()) {
            return;
        }
//        List<LiveGiftBean> giftList = null;
//        String giftListJson = CommonAppConfig.getInstance().getGiftListJson();
//        if (!TextUtils.isEmpty(giftListJson)) {
//            try {
//                giftList = JSON.parseArray(giftListJson, LiveGiftBean.class);
//            } catch (Exception e) {
//                e.printStackTrace();
//            }
//        }
//
//        if (giftList == null) {
//            LiveHttpUtil.getGiftList(new HttpCallback() {
//                @Override
//                public void onSuccess(int code, String msg, String[] info) {
//                    if (code == 0 && info.length > 0) {
//                        JSONObject obj = JSON.parseObject(info[0]);
//                        String giftJson = obj.getString("giftlist");
//                        List<LiveGiftBean> list = JSON.parseArray(giftJson, LiveGiftBean.class);
//                        CommonAppConfig.getInstance().setGiftListJson(giftJson);
//                        CommonAppConfig.getInstance().setGiftDaoListJson(obj.getString("proplist"));
//                        showGiftList(list);
//                        mCoin.setText(obj.getString("coin"));
//                    }
//                }
//
//                @Override
//                public void onFinish() {
//                    if (mLoading != null) {
//                        mLoading.setVisibility(View.INVISIBLE);
//                    }
//                }
//            });
//
//        } else {
//            for (LiveGiftBean bean : giftList) {
//                bean.setChecked(false);
//            }
//            mLoading.setVisibility(View.INVISIBLE);
//            showGiftList(giftList);
//            LiveHttpUtil.getCoin(new HttpCallback() {
//                @Override
//                public void onSuccess(int code, String msg, String[] info) {
//                    if (code == 0 && info.length > 0) {
//                        mCoin.setText(JSONObject.parseObject(info[0]).getString("coin"));
//                    }
//                }
//            });
//        }

        if (mIsFoods) {
            LiveHttpUtil.getFoodsBackpack(((LiveActivity) mContext).isChatRoom() ? 1 : 0, new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (code == 0 && info.length > 0) {
                        JSONObject obj = JSON.parseObject(info[0]);
                        String giftJson = obj.getString("giftlist");
                        mlist = JSON.parseArray(giftJson, LiveGiftBean.class);
//                        CommonAppConfig.getInstance().setGiftDaoListJson(obj.getString("proplist"));
                        for (int i = 0; i< mlist.size(); i++){
                            mlist.get(i).setFood(true);
                        }
                        showGiftList(mlist);
                        EventBus.getDefault().post(new CoinChangeEvent(obj.getString("coin")));
                        mCoin.setText(obj.getString("coin"));
                    }
                }

                @Override
                public void onFinish() {
                    if (mLoading != null) {
                        mLoading.setVisibility(View.INVISIBLE);
                    }
                }
            });
        } else {
            LiveHttpUtil.getGiftList(((LiveActivity) mContext).isChatRoom() ? 1 : 0, new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (code == 0 && info.length > 0) {
                        JSONObject obj = JSON.parseObject(info[0]);
                        String giftJson = obj.getString("giftlist");
                        List<LiveGiftBean> list = JSON.parseArray(giftJson, LiveGiftBean.class);
//                    CommonAppConfig.getInstance().setGiftListJson(giftJson);
                        CommonAppConfig.getInstance().setGiftDaoListJson(obj.getString("proplist"));
                        
                        // 如果设置了mark过滤，只保留对应mark的礼物
                        if (mFilterMark >= 0) {
                            // 老版本逻辑：哈利/神龙幸运礼物不是从 giftlist 里按 mark 过滤出来的，
                            // 而是服务端在 Live.getGiftList 里单独下发 giftlist1。
                            if (mFilterMark == LiveGiftBean.MARK_LUCK) {
                                String giftJson1 = obj.getString("giftlist1");
                                List<LiveGiftBean> list1 = null;
                                try {
                                    list1 = JSON.parseArray(giftJson1, LiveGiftBean.class);
                                } catch (Exception ignored) {
                                }
                                if (list1 != null && !list1.isEmpty()) {
                                    list = list1;
                                } else {
                                    // giftlist1 没有配置/没有下发：哈利页就应该是空（不要回退成“跟礼物一样”）
                                    list = new ArrayList<>();
                                }
                            } else {
                                List<LiveGiftBean> filtered = filterGiftListByMarkCompat(giftJson, mFilterMark);
                                list = (filtered != null) ? filtered : new ArrayList<>();
                            }
                        }
                        
                        /*if (!SpUtil.getInstance().getBooleanValue(SpUtil.GAMES_SHOW)) {
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    for (int i=list.size()-1;i>=0;i--){
                                        if (list.get(i).getType()==0&&list.get(i).getMark()==3){
                                            list.remove(i);
                                        }
                                    }

                                    ((LiveActivity) mContext).runOnUiThread(new Runnable() {
                                        @Override
                                        public void run() {
                                            showGiftList(list);
                                            EventBus.getDefault().post(new CoinChangeEvent(obj.getString("coin")));
                                            mCoin.setText(obj.getString("coin"));
                                        }
                                    });
                                }
                            }).start();
                            return;
                        }*/
                        showGiftList(list);
                        EventBus.getDefault().post(new CoinChangeEvent(obj.getString("coin")));
                        mCoin.setText(obj.getString("coin"));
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
    }

    private List<LiveGiftBean> filterGiftListByMarkCompat(String giftJson, int filterMark) {
        if (filterMark < 0) return null;
        if (giftJson == null) return null;
        JSONArray arr;
        try {
            arr = JSON.parseArray(giftJson);
        } catch (Exception e) {
            return null;
        }
        if (arr == null || arr.isEmpty()) return null;
        List<LiveGiftBean> out = new ArrayList<>();
        for (int i = 0; i < arr.size(); i++) {
            JSONObject o = arr.getJSONObject(i);
            if (o == null) continue;
            int mark = parseMarkCompat(o, filterMark);
            if (mark == filterMark) {
                try {
                    LiveGiftBean bean = o.toJavaObject(LiveGiftBean.class);
                    if (bean != null) {
                        // 若服务端返回的是“幸运/热门”等字符串标识，强制回填 mark，方便后续逻辑统一
                        bean.setMark(filterMark);
                        out.add(bean);
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return out;
    }

    private int parseMarkCompat(JSONObject o, int expected) {
        // 常见字段名尝试：mark / biaoshi / tag / flag / sign
        Object v = o.get("mark");
        if (v == null) v = o.get("biaoshi");
        if (v == null) v = o.get("tag");
        if (v == null) v = o.get("flag");
        if (v == null) v = o.get("sign");
        if (v == null) {
            // 没字段：只能用解析后的默认 mark（可能为0）
            try {
                LiveGiftBean bean = o.toJavaObject(LiveGiftBean.class);
                return bean != null ? bean.getMark() : -1;
            } catch (Exception ignored) {
                return -1;
            }
        }
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        String s = String.valueOf(v);
        if (s == null) return -1;
        s = s.trim();
        if (s.length() == 0) return -1;
        // 数字字符串
        try {
            return Integer.parseInt(s);
        } catch (Exception ignored) {
        }
        String low = s.toLowerCase();
        // 仅对“幸运/哈利”页做强兼容
        if (expected == LiveGiftBean.MARK_LUCK) {
            if (s.contains("幸") || low.contains("luck") || low.contains("lucky")) {
                return LiveGiftBean.MARK_LUCK;
            }
        }
        if (s.contains("热") || low.contains("hot")) {
            return LiveGiftBean.MARK_HOT;
        }
        if (s.contains("守") || low.contains("guard")) {
            return LiveGiftBean.MARK_GUARD;
        }
        return -1;
    }

    @Override
    public int getGiftType() {
        return mIsFoods?Constants.GIFT_TYPE_FOODS:Constants.GIFT_TYPE_NORMAL;
    }


    public void setCoinString(String coinString) {
        if (mCoin != null) {
            mCoin.setText(coinString);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        EventBus.getDefault().unregister(this);
    }

}
