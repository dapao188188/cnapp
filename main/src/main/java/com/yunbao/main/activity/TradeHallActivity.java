package com.yunbao.main.activity;

import android.app.Dialog;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.os.Handler;
import android.os.Looper;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.im.utils.ImMessageUtil;
import com.yunbao.im.activity.ChatRoomActivity;
import com.yunbao.main.R;
import com.yunbao.main.adapter.TradeListingAdapter;
import com.yunbao.main.adapter.TradeOrderAdapter;
import com.yunbao.main.bean.TradeListingBean;
import com.yunbao.main.bean.TradeOrderBean;
import com.yunbao.main.bean.TradeGiftSelectItem;
import com.yunbao.main.dialog.TradeGiftSelectDialog;
import com.yunbao.main.event.TradeCancelListingEvent;
import com.yunbao.main.http.TradeHttpConsts;
import com.yunbao.main.http.TradeHttpUtil;
import com.yunbao.live.bean.BackPackGiftBean;
import com.yunbao.live.http.LiveHttpUtil;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.ArrayList;
import java.util.List;

/**
 * 交易大厅（MVP：大厅挂单列表 + 点击进入与卖家 IM 沟通并下单）
 */
public class TradeHallActivity extends AbsActivity implements OnItemClickListener<TradeListingBean> {

    private static final String TAG = "TradeHallActivity";
    private CommonRefreshView mRefreshView;
    private TradeListingAdapter mListingAdapter;
    private TradeOrderAdapter mOrderAdapter;

    private View mTabHall;
    private View mTabMyListings;
    private View mTabMyOrders;

    private int mTab = 0; // 0大厅 1我的挂单 2我的订单
    private String mOrderRole = "buyer"; // buyer / seller（只有认证主播才允许 seller）
    private boolean mInited;

    // 列表倒计时刷新（每秒刷新一次，避免每个 item 自己开 timer）
    private Handler mTickHandler;
    private Runnable mTickRunnable;
    private boolean mTicking;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_trade_hall;
    }

    @Override
    protected void main() {
        setTitle(WordUtil.getString(R.string.trade_hall));
        initTitleRightBtn();

        try {
            EventBus.getDefault().register(this);
        } catch (Exception ignore) {
        }

        mTabHall = findViewById(R.id.tab_hall);
        mTabMyListings = findViewById(R.id.tab_my_listings);
        mTabMyOrders = findViewById(R.id.tab_my_orders);
        if (mTabHall != null) mTabHall.setOnClickListener(mTabClick);
        if (mTabMyListings != null) mTabMyListings.setOnClickListener(mTabClick);
        if (mTabMyOrders != null) mTabMyOrders.setOnClickListener(mTabClick);

        mRefreshView = findViewById(R.id.refreshView);
        mRefreshView.setEmptyLayoutId(com.yunbao.common.R.layout.view_empty_minimal);
        mRefreshView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<Object>() {
            @Override
            public RefreshAdapter<Object> getAdapter() {
                if (mTab == 2) {
                    if (mOrderAdapter == null) {
                        mOrderAdapter = new TradeOrderAdapter(mContext);
                        mOrderAdapter.setOnItemClickListener(mOrderClickListener);
                    }
                    return (RefreshAdapter) mOrderAdapter;
                } else {
                    if (mListingAdapter == null) {
                        mListingAdapter = new TradeListingAdapter(mContext);
                    }
                    // 重要：不要只在 new 的时候设置回调。某些情况下 Adapter 会被复用/提前创建，
                    // 若回调未绑定，会出现“点取消挂单没反应”（实际 click 已触发但没有回调处理）。
                        mListingAdapter.setOnItemClickListener(TradeHallActivity.this);
                    mListingAdapter.setCancelClickListener(new TradeListingAdapter.CancelClickListener() {
                        @Override
                        public void onCancelClick(TradeListingBean bean) {
                            confirmCancelListing(bean);
                        }
                    });
                    return (RefreshAdapter) mListingAdapter;
                }
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                if (mTab == 0) {
                    TradeHttpUtil.getHallListings(p, 20, callback);
                } else if (mTab == 1) {
                    TradeHttpUtil.getMyListings(p, 20, callback);
                } else {
                    TradeHttpUtil.getMyOrders(mOrderRole, p, 20, callback);
                }
            }

            @Override
            public List<Object> processData(String[] info) {
                if (info == null || info.length == 0) {
                    return new ArrayList<>();
                }
                try {
                    JSONObject o = JSON.parseObject(info[0]);
                    JSONArray arr = o.getJSONArray("list");
                    if (arr == null) {
                        return new ArrayList<>();
                    }
                    if (mTab == 2) {
                        return (List) JSON.parseArray(arr.toJSONString(), TradeOrderBean.class);
                    } else {
                        return (List) JSON.parseArray(arr.toJSONString(), TradeListingBean.class);
                    }
                } catch (Exception e) {
                    return new ArrayList<>();
                }
            }

            @Override
            public void onRefreshSuccess(List<Object> list, int listCount) {
            }

            @Override
            public void onRefreshFailure() {
            }

            @Override
            public void onLoadMoreSuccess(List<Object> loadItemList, int loadItemCount) {
            }

            @Override
            public void onLoadMoreFailure() {
            }
        });

        switchTab(0);
        mRefreshView.initData();
        mInited = true;

        mTickHandler = new Handler(Looper.getMainLooper());
        mTickRunnable = new Runnable() {
            @Override
            public void run() {
                if (!mTicking) {
                    return;
                }
                try {
                    if (mTab == 1 && mListingAdapter != null) {
                        mListingAdapter.notifyDataSetChanged();
                    } else if (mTab == 2 && mOrderAdapter != null) {
                        mOrderAdapter.notifyDataSetChanged();
                    }
                } catch (Exception ignore) {
                }
                mTickHandler.postDelayed(this, 1000);
            }
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从详情页返回后刷新一次，保证状态（如超时/取消/成交）及时同步
        if (mInited && mRefreshView != null) {
            mRefreshView.initData();
        }
        startTickIfNeeded();
    }

    @Override
    protected void onDestroy() {
        TradeHttpUtil.cancelAll();
        try {
            EventBus.getDefault().unregister(this);
        } catch (Exception ignore) {
        }
        super.onDestroy();
    }

    /**
     * 兜底：Adapter 未绑定 CancelClickListener 时，通过 EventBus 仍可触发取消弹窗。
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onTradeCancelListingEvent(TradeCancelListingEvent e) {
        if (e == null) return;
        TradeListingBean bean = e.getBean();
        if (bean == null) return;
        confirmCancelListing(bean);
    }

    @Override
    protected void onPause() {
        stopTick();
        super.onPause();
    }

    private void initTitleRightBtn() {
        // view_title_cyber_common 的右侧按钮：认证主播才显示“发布”
        View tvRecord = findViewById(R.id.tv_record);
        if (tvRecord instanceof android.widget.TextView) {
            android.widget.TextView t = (android.widget.TextView) tvRecord;
            if (isApprovedAnchorUser()) {
                t.setVisibility(View.VISIBLE);
                t.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (mTab == 2) {
                            toggleOrderRole();
                        } else {
                            showPublishDialog();
                        }
                    }
                });
            } else {
                t.setVisibility(View.GONE);
            }
        }
    }

    private boolean isApprovedAnchorUser() {
        // 兼容多版本字段名：避免因为 userInfo 字段差异导致“已认证主播看不到发布按钮”
        try {
            String json = SpUtil.getInstance().getStringValue(SpUtil.USER_INFO);
            if (TextUtils.isEmpty(json)) {
                return false;
            }
            JSONObject obj = JSON.parseObject(json);
            if (obj == null) {
                return false;
            }
            // boolean-like：1 表示通过
            int isAuth = firstInt(obj,
                    "isauth", "is_auth", "isAuth",
                    "is_anchor", "isanchor", "isAnchor",
                    "is_zhubo", "iszhibo", "is_zhibo", "iszb",
                    "is_attest", "isattest", "isattestation", "attestation");
            if (isAuth == 1) {
                return true;
            }
            // 状态型：常见约定 2=通过（0未提交 1审核中 2通过 3拒绝）
            int status = firstInt(obj, "auth_status", "authStatus", "rz_status", "cert_status", "attest_status");
            return status == 2;
        } catch (Exception e) {
            return false;
        }
    }

    private int firstInt(JSONObject obj, String... keys) {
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

    private View.OnClickListener mTabClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            int id = v.getId();
            if (id == R.id.tab_hall) {
                switchTab(0);
            } else if (id == R.id.tab_my_listings) {
                switchTab(1);
            } else if (id == R.id.tab_my_orders) {
                switchTab(2);
            }
        }
    };

    private void switchTab(int tab) {
        mTab = tab;
        // 简单高亮
        setTabTextColor(mTabHall, tab == 0);
        setTabTextColor(mTabMyListings, tab == 1);
        setTabTextColor(mTabMyOrders, tab == 2);
        updateRightBtnText();
        // 关键：CommonRefreshView 一旦 recyclerView 已经有 adapter，就不会自动替换。
        // tab 切换时必须显式切换 adapter，否则会出现 “TradeOrderBean 被 TradeListingAdapter 强转” 的崩溃。
        if (mRefreshView != null) {
            if (mTab == 2) {
                if (mOrderAdapter == null) {
                    mOrderAdapter = new TradeOrderAdapter(mContext);
                    mOrderAdapter.setOnItemClickListener(mOrderClickListener);
                }
                mOrderAdapter.clearData();
                mRefreshView.setRecyclerViewAdapter(mOrderAdapter);
            } else {
                if (mListingAdapter == null) {
                    mListingAdapter = new TradeListingAdapter(mContext);
                    mListingAdapter.setOnItemClickListener(TradeHallActivity.this);
                }
                mListingAdapter.clearData();
                mRefreshView.setRecyclerViewAdapter(mListingAdapter);
            }
        }
        if (mRefreshView != null) {
            mRefreshView.initData();
        }
        startTickIfNeeded();
    }

    private void startTickIfNeeded() {
        if (mTab == 1 || mTab == 2) {
            if (!mTicking && mTickHandler != null && mTickRunnable != null) {
                mTicking = true;
                mTickHandler.removeCallbacks(mTickRunnable);
                mTickHandler.post(mTickRunnable);
            }
        } else {
            stopTick();
        }
    }

    private void stopTick() {
        mTicking = false;
        if (mTickHandler != null && mTickRunnable != null) {
            mTickHandler.removeCallbacks(mTickRunnable);
        }
    }

    private void updateRightBtnText() {
        View tvRecord = findViewById(R.id.tv_record);
        if (!(tvRecord instanceof android.widget.TextView)) return;
        android.widget.TextView t = (android.widget.TextView) tvRecord;
        if (!isApprovedAnchorUser()) {
            t.setVisibility(View.GONE);
            return;
        }
        t.setVisibility(View.VISIBLE);
        if (mTab == 2) {
            t.setText("我买/我卖");
        } else {
            t.setText("发布");
        }
    }

    private void toggleOrderRole() {
        if (!isApprovedAnchorUser()) {
            return;
        }
        // 仅认证主播允许切换为 seller；默认从 buyer 开始
        if ("buyer".equals(mOrderRole)) {
            mOrderRole = "seller";
            ToastUtil.show("已切换：我卖出的订单");
        } else {
            mOrderRole = "buyer";
            ToastUtil.show("已切换：我买入的订单");
        }
        if (mRefreshView != null) {
            mRefreshView.initData();
        }
    }

    private void setTabTextColor(View v, boolean active) {
        if (v instanceof android.widget.TextView) {
            ((android.widget.TextView) v).setTextColor(
                    androidx.core.content.ContextCompat.getColor(mContext,
                            active ? com.yunbao.common.R.color.cyber_dialog_text_primary : com.yunbao.common.R.color.cyber_dialog_text_secondary)
            );
        }
    }

    private void showPublishDialog() {
        new DialogUitl.Builder(mContext)
                .setTitle("发布挂单")
                .setContent("请选择要挂卖的类型")
                .setCancelString("卖礼物")
                .setConfrimString("卖云票")
                .setCancelable(true)
                .setClickCallback(new DialogUitl.SimpleCallback2() {
                    @Override
                    public void onConfirmClick(Dialog dialog, String content) {
                        dialog.dismiss();
                        showPublishVotes();
                    }

                    @Override
                    public void onCancelClick() {
                        showPublishGift();
                    }
                })
                .build()
                .show();
    }

    private void showPublishVotes() {
        DialogUitl.showSimpleInputDialog(mContext, "输入云票数量（最低30）", DialogUitl.INPUT_TYPE_NUMBER, 9, new DialogUitl.SimpleCallback() {
            @Override
            public void onConfirmClick(final Dialog dialog, String content) {
                dialog.dismiss();
                final int votes = safeInt(content);
                if (votes < 30) {
                    ToastUtil.show("云票数量最低30");
                    return;
                }
                DialogUitl.showSimpleInputDialog(mContext, "输入定价（整数，最低30）", DialogUitl.INPUT_TYPE_NUMBER, 9, new DialogUitl.SimpleCallback() {
                    @Override
                    public void onConfirmClick(Dialog dialog2, String c2) {
                        dialog2.dismiss();
                        int price = safeInt(c2);
                        if (price < 30) {
                            ToastUtil.show("定价最低30");
                            return;
                        }
                        TradeHttpUtil.createVotesListing(votes, price, new HttpCallback() {
                            @Override
                            public void onSuccess(int code, String msg, String[] info) {
                                if (code == 0) {
                                    ToastUtil.show("发布成功");
                                    switchTab(1);
                                } else {
                                    ToastUtil.show(msg);
                                }
                            }
                        });
                    }
                });
            }
        });
    }

    private void showPublishGift() {
        LiveHttpUtil.getBackpack(0, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code != 0 || info == null || info.length == 0) {
                    ToastUtil.show(TextUtils.isEmpty(msg) ? "获取背包失败" : msg);
                    return;
                }
                try {
                    JSONObject o = JSON.parseObject(info[0]);
                    List<BackPackGiftBean> gifts = JSON.parseArray(o.getString("list"), BackPackGiftBean.class);
                    if (gifts == null || gifts.isEmpty()) {
                        ToastUtil.show("背包暂无礼物");
                        return;
                    }
                    final List<TradeGiftSelectItem> items = new ArrayList<>();
                    for (BackPackGiftBean g : gifts) {
                        if (g == null) continue;
                        if (g.getNums() <= 0) continue;
                        items.add(new TradeGiftSelectItem(g));
                    }
                    if (items.isEmpty()) {
                        ToastUtil.show("背包暂无可用礼物");
                        return;
                    }
                    TradeGiftSelectDialog dialog = new TradeGiftSelectDialog(mContext, items, new TradeGiftSelectDialog.Callback() {
                        @Override
                        public void onConfirm(final List<TradeGiftSelectItem> selected) {
                            if (selected == null || selected.isEmpty()) {
                                ToastUtil.show("请选择礼物数量");
                                return;
                            }
                            DialogUitl.showSimpleInputDialog(mContext, "输入定价（整数，最低30）", DialogUitl.INPUT_TYPE_NUMBER, 9, new DialogUitl.SimpleCallback() {
                                @Override
                                public void onConfirmClick(Dialog dialog2, String c2) {
                                    dialog2.dismiss();
                                    int price = safeInt(c2);
                                    if (price < 30) {
                                        ToastUtil.show("定价最低30");
                                        return;
                                    }
                                    JSONArray arr = new JSONArray();
                                    for (TradeGiftSelectItem it : selected) {
                                        if (it == null || it.getGift() == null) continue;
                                        JSONObject j = new JSONObject();
                                        j.put("giftid", it.getGift().getId());
                                        j.put("nums", it.getSelected());
                                        arr.add(j);
                                    }
                                    TradeHttpUtil.createGiftListing(arr.toJSONString(), price, new HttpCallback() {
                                        @Override
                                        public void onSuccess(int code, String msg, String[] info) {
                                            if (code == 0) {
                                                ToastUtil.show("发布成功");
                                                switchTab(1);
                                            } else {
                                                ToastUtil.show(msg);
                                            }
                                        }
                                    });
                                }
                            });
                        }
                    });
                    dialog.show();
                } catch (Exception e) {
                    ToastUtil.show("解析背包失败");
                }
            }
        });
    }

    private int safeInt(String s) {
        try {
            return Integer.parseInt(String.valueOf(s).trim());
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public void onItemClick(final TradeListingBean bean, int position) {
        if (bean == null) {
            return;
        }
        if (bean.getSeller_uid() == null) {
            return;
        }
        if (bean.getSeller_uid().equals(CommonAppConfig.getInstance().getUid())) {
            ToastUtil.show("不能购买自己的挂单");
            return;
        }

        // 大厅：提供“联系卖家/下单购买”
        if (mTab == 0) {
            new DialogUitl.Builder(mContext)
                    .setTitle("确认操作")
                    .setContent(bean.getTitle() + "\n\n卖家：" + bean.getSeller_name() + "\n站外￥：" + bean.getPrice() + "\n\n提示：付款走微信/支付宝/银行卡二维码，平台只托管资产。")
                    .setCancelString("联系卖家")
                    .setConfrimString("下单购买")
                    .setCancelable(true)
                    .setClickCallback(new DialogUitl.SimpleCallback2() {
                        @Override
                        public void onConfirmClick(Dialog dialog, String content) {
                            dialog.dismiss();
                            TradeHttpUtil.buyListing(bean.getId(), new HttpCallback() {
                                @Override
                                public void onSuccess(int code, String msg, String[] info) {
                                    if (code == 0) {
                                        ToastUtil.show("已下单，去和卖家沟通收款二维码");
                                        removeListingFromHall(bean.getId());
                                        openChatWithSeller(bean);
                                        switchTab(2);
                                    } else {
                                        ToastUtil.show(msg);
                                    }
                                }

                                @Override
                                public void onError() {
                                    ToastUtil.show("网络错误，下单失败，请稍后重试");
                                }
                            });
                        }

                        @Override
                        public void onCancelClick() {
                            // 联系卖家：同时发一条“交易大厅联系”消息给卖家，触发卖家端弹窗提示进入聊天
                            trySendTradeContactMsg(bean);
                            openChatWithSeller(bean);
                        }
                    })
                    .build()
                    .show();
        } else if (mTab == 1) {
            // 我的挂单：取消挂单 / 联系买家（若已被占用）
            final String status = bean.getStatus();
            final String buyerUid = bean.getReserved_by();
            final boolean reserved = "RESERVED".equalsIgnoreCase(status) && !TextUtils.isEmpty(buyerUid) && !"0".equals(buyerUid);
            final long reservedUntil = bean.getReserved_until();
            String tip = bean.getTitle() + "\n\n状态：" + mapListingStatus(status, reservedUntil);
            final boolean reservedExpired = reserved && reservedUntil > 0 && reservedUntil <= (System.currentTimeMillis() / 1000);
            if (reserved && !reservedExpired && reservedUntil > 0) {
                long now = System.currentTimeMillis() / 1000;
                long left = reservedUntil - now;
                if (left < 0) left = 0;
                long mm = left / 60;
                long ss = left % 60;
                tip += String.format("\n剩余：%02d:%02d", mm, ss);
            }
            if (reserved) {
                tip += "\n买家UID：" + buyerUid + "\n订单号：" + bean.getOrder_id();
            }
            new DialogUitl.Builder(mContext)
                    .setTitle("我的挂单")
                    .setContent(tip)
                    .setCancelString(reserved ? "联系买家" : "关闭")
                    .setConfrimString(reserved && !reservedExpired ? "查看订单" : "取消挂单")
                    .setCancelable(true)
                    .setClickCallback(new DialogUitl.SimpleCallback2() {
                        @Override
                        public void onConfirmClick(Dialog dialog, String content) {
                            dialog.dismiss();
                            // 已被下单且未超时：查看订单详情（卖家视角），避免“挂单中不知道进度”
                            if (reserved && !reservedExpired) {
                                String oid = bean.getOrder_id();
                                if (TextUtils.isEmpty(oid) || "0".equals(oid)) {
                                    ToastUtil.show("订单号为空，稍后下拉刷新再试");
                                    return;
                                }
                                TradeOrderDetailActivity.forward(mContext, oid, "seller");
                                return;
                                }
                            // 可取消：LISTED 或 已超时的 RESERVED
                            confirmCancelListing(bean);
                        }

                        @Override
                        public void onCancelClick() {
                            if (reserved) {
                                openChatWithUid(buyerUid, "买家");
                            }
                        }
                    })
                    .build()
                    .show();
        } else {
            openChatWithSeller(bean);
        }
    }

    private void confirmCancelListing(final TradeListingBean bean) {
        if (bean == null) return;
        try {
            Log.e(TAG, "confirmCancelListing called, listingId=" + bean.getId()
                    + ", status=" + bean.getStatus()
                    + ", reservedUntil=" + bean.getReserved_until()
                    + ", reservedBy=" + bean.getReserved_by()
                    + ", orderId=" + bean.getOrder_id());
        } catch (Exception ignore) {
        }
        // 服务端取消前会尝试把已超时的 RESERVED 订单置为 EXPIRED 并释放挂单为 LISTED
        // 这里避免“明明已超时但客户端挡掉取消”的情况：若 RESERVED 已到期，也允许尝试取消
        String status = bean.getStatus();
        if (!TextUtils.isEmpty(status) && !"LISTED".equalsIgnoreCase(status)) {
            if ("RESERVED".equalsIgnoreCase(status)) {
                long until = bean.getReserved_until();
                long now = System.currentTimeMillis() / 1000;
                if (until > 0 && until <= now) {
                    // 允许继续走取消接口（服务端会先释放再取消）
                } else {
                    ToastUtil.show("挂单已被买家下单占用，未超时前暂不可取消");
                    return;
                }
            } else {
                ToastUtil.show("挂单已结束，无法取消");
                return;
            }
        }
        new DialogUitl.Builder(mContext)
                .setTitle("取消挂单")
                .setContent("确认取消该挂单？\n\n取消成功后，冻结的云票/礼物将自动退回到你的余额/背包。")
                .setCancelString(WordUtil.getString(com.yunbao.common.R.string.cancel))
                .setConfrimString(WordUtil.getString(com.yunbao.common.R.string.confirm))
                .setCancelable(true)
                .setClickCallback(new DialogUitl.SimpleCallback2() {
                    @Override
                    public void onConfirmClick(android.app.Dialog dialog, String content) {
                        dialog.dismiss();
                        TradeHttpUtil.cancelListing(bean.getId(), new HttpCallback() {
                            @Override
                            public void onSuccess(int code, String msg, String[] info) {
                                if (code == 0) {
                                    ToastUtil.show("已取消挂单");
                                    // 刷新用户余额（云票）
                                    try {
                                        LiveHttpUtil.refreshBaseInfo(null);
                                    } catch (Exception ignore) {
                                    }
                                    if (mRefreshView != null) {
                                        mRefreshView.initData();
                                    }
                                } else {
                                    ToastUtil.show(msg);
                                }
                            }

                            @Override
                            public void onError() {
                                ToastUtil.show("网络错误，取消失败，请稍后重试");
                            }
                        });
                    }

                    @Override
                    public void onCancelClick() {
                        // no-op
                    }
                })
                .build()
                .show();
    }

    /**
     * 大厅列表兜底：下单成功后立刻从本地列表移除，避免同一页缓存里还能继续点。
     */
    private void removeListingFromHall(String listingId) {
        if (TextUtils.isEmpty(listingId) || mListingAdapter == null) return;
        try {
            List<TradeListingBean> list = mListingAdapter.getList();
            if (list == null || list.isEmpty()) return;
            boolean changed = false;
            for (int i = list.size() - 1; i >= 0; i--) {
                TradeListingBean b = list.get(i);
                if (b != null && listingId.equals(b.getId())) {
                    list.remove(i);
                    changed = true;
                }
            }
            if (changed) {
                mListingAdapter.notifyDataSetChanged();
            }
        } catch (Exception ignore) {
        }
        if (mTab == 0 && mRefreshView != null) {
            try {
                mRefreshView.initData();
            } catch (Exception ignore) {
            }
        }
    }

    private String mapListingStatus(String st, long reservedUntil) {
        if (TextUtils.isEmpty(st)) return "-";
        if ("LISTED".equalsIgnoreCase(st)) return "可交易";
        if ("CANCELLED".equalsIgnoreCase(st)) return "已取消";
        if ("SOLD".equalsIgnoreCase(st)) return "已成交";
        if ("RESERVED".equalsIgnoreCase(st)) {
            long now = System.currentTimeMillis() / 1000;
            if (reservedUntil > 0 && reservedUntil <= now) {
                return "已超时（可取消）";
            }
            return "已被下单（待确认）";
        }
        return st;
    }

    private void openChatWithSeller(TradeListingBean bean) {
        com.yunbao.common.bean.UserBean u = new com.yunbao.common.bean.UserBean();
        u.setId(bean.getSeller_uid());
        u.setUserNiceName(bean.getSeller_name());
        u.setAvatar(bean.getSeller_avatar());
        u.setAvatarThumb(bean.getSeller_avatar());
        ChatRoomActivity.forward(mContext, u, false, false);
    }

    /**
     * 交易大厅“联系卖家”：给卖家发一条带前缀的消息，卖家端可据此弹窗提示进入聊天。
     * - 这里走自研 IM 的 socket（im:send），服务端会落库并推送给卖家。
     */
    private void trySendTradeContactMsg(TradeListingBean bean) {
        try {
            if (bean == null) return;
            String toUid = bean.getSeller_uid();
            if (TextUtils.isEmpty(toUid) || "0".equals(toUid)) return;
            // 不给自己发
            if (toUid.equals(CommonAppConfig.getInstance().getUid())) return;
            String buyerUid = CommonAppConfig.getInstance().getUid();
            String title = bean.getTitle();
            if (TextUtils.isEmpty(title)) title = "交易";
            String text = "【交易大厅】买家(uid=" + buyerUid + ")想联系你：" + title + "（站外￥" + bean.getPrice() + "）。";
            ImMessageUtil.getInstance().sendC2CTextMessage(text, toUid, null);
        } catch (Exception ignore) {
        }
    }

    private void openChatWithUid(String uid, String defaultName) {
        if (TextUtils.isEmpty(uid) || "0".equals(uid)) {
            return;
        }
        com.yunbao.common.bean.UserBean u = new com.yunbao.common.bean.UserBean();
        u.setId(uid);
        u.setUserNiceName(TextUtils.isEmpty(defaultName) ? ("用户" + uid) : (defaultName + uid));
        ChatRoomActivity.forward(mContext, u, false, false);
    }

    private OnItemClickListener<TradeOrderBean> mOrderClickListener = new OnItemClickListener<TradeOrderBean>() {
        @Override
        public void onItemClick(final TradeOrderBean b, int position) {
            if (b == null) return;
            final String orderId = b.getId();
            TradeOrderDetailActivity.forward(mContext, orderId, mOrderRole);
        }
    };
}


