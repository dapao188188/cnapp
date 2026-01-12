package com.yunbao.main.activity;

import android.content.Context;
import android.content.Intent;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.Manifest;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.ImageResultCallback;
import com.yunbao.common.interfaces.PermissionCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.MediaUtil;
import com.yunbao.common.utils.PermissionUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.im.activity.ChatRoomActivity;
import com.yunbao.im.utils.CustomerServiceUtil;
import com.yunbao.im.utils.ImMessageUtil;
import com.yunbao.live.http.LiveHttpUtil;
import com.yunbao.main.R;
import com.yunbao.main.adapter.TradeOrderGiftAdapter;
import com.yunbao.main.bean.TradeGiftItemBean;
import com.yunbao.main.http.TradeHttpUtil;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.io.File;
import java.util.List;

/**
 * 交易大厅：订单详情
 */
public class TradeOrderDetailActivity extends AbsActivity implements View.OnClickListener {

    public static final String EXTRA_ORDER_ID = "order_id";
    public static final String EXTRA_ROLE = "role"; // buyer / seller

    public static void forward(Context context, String orderId, String role) {
        if (context == null || TextUtils.isEmpty(orderId)) return;
        Intent intent = new Intent(context, TradeOrderDetailActivity.class);
        intent.putExtra(EXTRA_ORDER_ID, orderId);
        intent.putExtra(EXTRA_ROLE, role);
        context.startActivity(intent);
    }

    private String mOrderId;
    private String mRole;
    private TextView mTvStatus;
    private TextView mTvCountdown;
    private TextView mTvSummary;
    private TextView mTvGiftTitle;
    private RecyclerView mRecyclerGifts;
    private TradeOrderGiftAdapter mGiftAdapter;
    private View mBtnContact;
    private TextView mBtnAction;
    private View mBtnDispute;
    private CountDownTimer mTimer;
    private ImageResultCallback mPayProofCallback;

    private JSONObject mOrder;
    private List<TradeGiftItemBean> mGiftList = new ArrayList<>();

    @Override
    protected int getLayoutId() {
        return R.layout.activity_trade_order_detail;
    }

    @Override
    protected void main() {
        setTitle(WordUtil.getString(R.string.trade_hall));
        mOrderId = getIntent().getStringExtra(EXTRA_ORDER_ID);
        mRole = getIntent().getStringExtra(EXTRA_ROLE);
        if (TextUtils.isEmpty(mRole)) {
            mRole = "buyer";
        }

        mTvStatus = findViewById(R.id.tv_status);
        mTvCountdown = findViewById(R.id.tv_countdown);
        mTvSummary = findViewById(R.id.tv_summary);
        mTvGiftTitle = findViewById(R.id.tv_gift_title);
        mRecyclerGifts = findViewById(R.id.recycler_gifts);
        mBtnContact = findViewById(R.id.btn_contact);
        mBtnAction = findViewById(R.id.btn_action);
        mBtnDispute = findViewById(R.id.btn_dispute);

        if (mRecyclerGifts != null) {
            mRecyclerGifts.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
            mGiftAdapter = new TradeOrderGiftAdapter(mContext);
            mRecyclerGifts.setAdapter(mGiftAdapter);
        }

        if (mBtnContact != null) mBtnContact.setOnClickListener(this);
        if (mBtnAction != null) mBtnAction.setOnClickListener(this);
        if (mBtnDispute != null) mBtnDispute.setOnClickListener(this);

        mPayProofCallback = new ImageResultCallback() {
            @Override
            public void beforeCamera() {
            }

            @Override
            public void onSuccess(File file) {
                if (file == null || !file.exists()) {
                    ToastUtil.show("付款截图无效");
                    return;
                }
                sendPaidProofAndNotify(file);
            }

            @Override
            public void onFailure() {
                ToastUtil.show("选择图片失败");
            }
        };

        loadDetail();
    }

    private void loadDetail() {
        if (TextUtils.isEmpty(mOrderId)) {
            ToastUtil.show("订单号为空");
            finish();
            return;
        }
        TradeHttpUtil.getOrderDetail(mOrderId, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code != 0 || info == null || info.length == 0) {
                    ToastUtil.show(TextUtils.isEmpty(msg) ? "加载失败" : msg);
                    return;
                }
                try {
                    JSONObject root = JSON.parseObject(info[0]);
                    mOrder = root.getJSONObject("order");
                    JSONArray giftsArr = root.getJSONArray("gifts");
                    if (giftsArr != null) {
                        mGiftList = JSON.parseArray(giftsArr.toJSONString(), TradeGiftItemBean.class);
                    } else {
                        mGiftList = new ArrayList<>();
                    }
                    render(root);
                } catch (Exception e) {
                    ToastUtil.show("解析失败");
                }
            }
        });
    }

    private void render(JSONObject root) {
        if (mOrder == null) return;
        String status = mOrder.getString("status");
        if (mTvStatus != null) {
            mTvStatus.setText("状态：" + mapStatus(status));
        }
        updateActionButtons(status);
        // summary
        StringBuilder sb = new StringBuilder();
        sb.append("订单#").append(mOrder.getString("id")).append("\n");
        final boolean isGift = "gift".equals(mOrder.getString("type"));
        sb.append("类型：").append(isGift ? "礼物" : "云票").append("\n");
        sb.append("站外￥：").append(mOrder.getIntValue("price")).append("\n");
        sb.append("卖家：").append(safe(mOrder.getString("seller_name"))).append("(").append(mOrder.getString("seller_uid")).append(")\n");
        sb.append("买家：").append(safe(mOrder.getString("buyer_name"))).append("(").append(mOrder.getString("buyer_uid")).append(")\n");
        if (!isGift) {
            sb.append("云票：").append(mOrder.getString("votes_amount")).append("\n");
            String vStr = mOrder.getString("votes_amount");
            double v = 0;
            try {
                v = Double.parseDouble(vStr);
            } catch (Exception ignore) {
            }
            int raw = (int) Math.floor(v);
            double fr = 0;
            try {
                fr = Double.parseDouble(mOrder.getString("fee_rate"));
            } catch (Exception ignore) {
            }
            int feeVotes = (int) Math.floor(raw * fr);
            sb.append("手续费（卖家扣云票）：").append(feeVotes).append("（比例 ").append(mOrder.getString("fee_rate")).append("）").append("\n");
            sb.append("买家到账钻石：").append(raw).append("\n");
        } else {
            sb.append("礼物数量：").append(mGiftList != null ? mGiftList.size() : 0).append(" 种\n");
        }
        String createdAt = safe(mOrder.getString("created_at"));
        if (!TextUtils.isEmpty(createdAt)) {
            sb.append("创建：").append(createdAt).append("\n");
        }
        if (mTvSummary != null) {
            mTvSummary.setText(sb.toString());
        }

        // gifts section
        if (isGift && mGiftAdapter != null && mGiftList != null && !mGiftList.isEmpty()) {
            if (mTvGiftTitle != null) mTvGiftTitle.setVisibility(View.VISIBLE);
            if (mRecyclerGifts != null) mRecyclerGifts.setVisibility(View.VISIBLE);
            mGiftAdapter.setList(mGiftList);
        } else {
            if (mTvGiftTitle != null) mTvGiftTitle.setVisibility(View.GONE);
            if (mRecyclerGifts != null) mRecyclerGifts.setVisibility(View.GONE);
        }

        startCountdown(status, mOrder.getLongValue("reserved_until"));
    }

    private void startCountdown(String status, long reservedUntil) {
        stopTimer();
        if (!"WAIT_SELLER_CONFIRM".equals(status)) {
            if (mTvCountdown != null) mTvCountdown.setText("剩余：--");
            return;
        }
        long now = System.currentTimeMillis() / 1000;
        long left = reservedUntil > 0 ? (reservedUntil - now) : 0;
        if (left <= 0) {
            if (mTvCountdown != null) mTvCountdown.setText("剩余：00:00");
            // 超时后回拉一次，拿到 EXPIRED 状态
            loadDetail();
            return;
        }
        mTimer = new CountDownTimer(left * 1000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long sec = millisUntilFinished / 1000;
                long mm = sec / 60;
                long ss = sec % 60;
                if (mTvCountdown != null) {
                    mTvCountdown.setText(String.format("剩余：%02d:%02d", mm, ss));
                }
            }

            @Override
            public void onFinish() {
                if (mTvCountdown != null) mTvCountdown.setText("剩余：00:00");
                // 到点后刷新一次，服务端会把订单置为 EXPIRED 并释放挂单
                loadDetail();
            }
        };
        mTimer.start();
    }

    private void stopTimer() {
        if (mTimer != null) {
            try {
                mTimer.cancel();
            } catch (Exception ignore) {
            }
            mTimer = null;
        }
    }

    @Override
    protected void onDestroy() {
        stopTimer();
        super.onDestroy();
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_contact) {
            openPeerChat();
        } else if (id == R.id.btn_action) {
            handlePrimaryAction();
        } else if (id == R.id.btn_dispute) {
            handleSecondaryAction();
        }
    }

    private void openPeerChat() {
        if (mOrder == null) return;
        String buyerUid = mOrder.getString("buyer_uid");
        String sellerUid = mOrder.getString("seller_uid");
        String peerUid = "seller".equals(mRole) ? buyerUid : sellerUid;
        if (TextUtils.isEmpty(peerUid) || "0".equals(peerUid)) return;
        String peerName = "seller".equals(mRole) ? mOrder.getString("buyer_name") : mOrder.getString("seller_name");
        UserBean u = new UserBean();
        u.setId(peerUid);
        u.setUserNiceName(TextUtils.isEmpty(peerName) ? (("seller".equals(mRole) ? "买家" : "卖家") + peerUid) : peerName);
        ChatRoomActivity.forward(mContext, u, false, false);
    }

    private void handlePrimaryAction() {
        if (mOrder == null) return;
        String status = mOrder.getString("status");
            if ("seller".equals(mRole)) {
            if ("WAIT_SELLER_CONFIRM".equals(status)) {
                confirm();
            } else if ("EXPIRED".equals(status) || "CANCELLED".equals(status)) {
                cancelListingFromOrder();
            } else {
                ToastUtil.show("当前状态不可操作");
            }
        } else {
            if ("WAIT_SELLER_CONFIRM".equals(status)) {
                buyerPaid();
            } else {
                ToastUtil.show("当前状态不可操作");
            }
        }
    }

    private void handleSecondaryAction() {
        if (mOrder == null) return;
        final String status = mOrder.getString("status");
        // 卖家：待确认阶段提供“催促付款”
        if ("seller".equals(mRole) && "WAIT_SELLER_CONFIRM".equals(status)) {
            urgePay();
            return;
        }
        // 买家：待确认阶段提供“取消订单”
        if (!"seller".equals(mRole) && "WAIT_SELLER_CONFIRM".equals(status)) {
            cancel();
            return;
        }
            // 成交后：优先申诉窗口，其次评价
        if ("SUCCESS".equals(status)) {
                int canAppeal = 0;
                int canReview = 0;
                try {
                    canAppeal = mOrder.getIntValue("can_appeal");
                } catch (Exception ignore) {
                }
                try {
                    canReview = mOrder.getIntValue("can_review");
                } catch (Exception ignore) {
                }
                if (canAppeal == 1) {
                    dispute();
                } else if (canReview == 1) {
                    review();
                } else {
                    ToastUtil.show("当前不可申诉/评价");
                }
            } else {
                dispute();
        }
    }

    /**
     * 卖家催付：给买家发一条交易大厅提示消息（会触发买家端弹窗/消息入口）
     */
    private void urgePay() {
        if (mOrder == null) return;
        String buyerUid = mOrder.getString("buyer_uid");
        if (TextUtils.isEmpty(buyerUid) || "0".equals(buyerUid)) {
            ToastUtil.show("买家信息异常");
            return;
        }
        String orderId = mOrder.getString("id");
        String price = String.valueOf(mOrder.getIntValue("price"));
        String text = "【交易大厅】订单#" + orderId + " 待付款确认（站外￥" + price + "）。如已付款请尽快联系卖家并等待确认；超时将自动取消。";
        ImMessageUtil.getInstance().sendC2CTextMessage(text, buyerUid, null);
        ToastUtil.show("已发送催付提醒");
    }

    /**
     * 卖家取消挂单（订单已结束）：退回冻结云票/礼物
     */
    private void cancelListingFromOrder() {
        if (mOrder == null) return;
        final String listingId = mOrder.getString("listing_id");
        if (TextUtils.isEmpty(listingId) || "0".equals(listingId)) {
            ToastUtil.show("挂单号为空");
            return;
        }
        DialogUitl.showSimpleDialog(mContext, "确认取消挂单？\n取消后冻结的云票/礼物将退回到余额/背包。", new DialogUitl.SimpleCallback() {
            @Override
            public void onConfirmClick(android.app.Dialog dialog, String content) {
                dialog.dismiss();
                TradeHttpUtil.cancelListing(listingId, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0) {
                            ToastUtil.show("已取消挂单，资产已退回");
                            try {
                                LiveHttpUtil.refreshBaseInfo(null);
                            } catch (Exception ignore) {
                            }
                            loadDetail();
                        } else {
                            ToastUtil.show(msg);
                        }
                    }
                });
            }
        });
    }

    private void cancel() {
        if (mOrder == null) return;
        if (!"WAIT_SELLER_CONFIRM".equals(mOrder.getString("status"))) {
            ToastUtil.show("当前状态不可取消");
            return;
        }
        DialogUitl.showSimpleDialog(mContext, "确认取消该订单？", new DialogUitl.SimpleCallback() {
            @Override
            public void onConfirmClick(android.app.Dialog dialog, String content) {
                dialog.dismiss();
                TradeHttpUtil.cancelOrder(mOrderId, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0) {
                            ToastUtil.show("已取消订单");
                            loadDetail();
                        } else {
                            ToastUtil.show(msg);
                        }
                    }
                });
            }
        });
    }

    private void confirm() {
        if (mOrder == null) return;
        if (!"WAIT_SELLER_CONFIRM".equals(mOrder.getString("status"))) {
            ToastUtil.show("当前状态不可确认成交");
            return;
        }
        DialogUitl.showSimpleDialog(mContext, "确认成交？（确认后系统会发放钻石/礼物）", new DialogUitl.SimpleCallback() {
            @Override
            public void onConfirmClick(android.app.Dialog dialog, String content) {
                dialog.dismiss();
                TradeHttpUtil.confirmOrder(mOrderId, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0) {
                            ToastUtil.show("已确认成交");
                            loadDetail();
                        } else {
                            ToastUtil.show(msg);
                        }
                    }
                });
            }
        });
    }

    private void dispute() {
        if (mOrder == null) return;
        final String status = mOrder.getString("status");
        if ("CANCELLED".equals(status) || "EXPIRED".equals(status)) {
            ToastUtil.show("订单已结束，无法申诉");
            return;
        }
        if ("SUCCESS".equals(status)) {
            int can = 0;
            try {
                can = mOrder.getIntValue("can_appeal");
            } catch (Exception ignore) {
            }
            if (can != 1) {
                ToastUtil.show("已超过成交后2小时申诉时限");
                return;
            }
        }
        DialogUitl.showSimpleInputDialog(mContext, "申诉原因", "例如：已付款未发货/对方未确认等", DialogUitl.INPUT_TYPE_TEXT, 80, new DialogUitl.SimpleCallback() {
            @Override
            public void onConfirmClick(android.app.Dialog dialog, String reason) {
                dialog.dismiss();
                final String finalReason = TextUtils.isEmpty(reason) ? "交易纠纷" : reason;
                TradeHttpUtil.disputeOrder(mOrderId, finalReason, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0) {
                            ToastUtil.show("已申请客服介入");
                            // 自动打开客服聊天，并补发一条摘要（便于客服快速定位）
                            try {
                                CustomerServiceUtil.open(mContext);
                                String kefuUid = "10000";
                                String summary = buildDisputeSummary(finalReason);
                                ImMessageUtil.getInstance().sendC2CTextMessage(summary, kefuUid, null);
                            } catch (Exception ignore) {
                            }
                            loadDetail();
                        } else {
                            ToastUtil.show(msg);
                        }
                    }
                });
            }
        });
    }

    private void review() {
        if (mOrder == null) return;
        final String status = mOrder.getString("status");
        if (!"SUCCESS".equals(status)) {
            ToastUtil.show("仅成交订单可评价");
            return;
        }
        int can = 0;
        try {
            can = mOrder.getIntValue("can_review");
        } catch (Exception ignore) {
        }
        if (can != 1) {
            ToastUtil.show("已超过评价时限或已评价");
            return;
        }
        final String[] scores = new String[]{"5星 好评", "4星", "3星", "2星", "1星 差评"};
        DialogUitl.showStringArrayDialog(mContext, scores, new DialogUitl.StringArrayDialogCallback() {
            @Override
            public void onItemClick(String text, int tag) {
                final int score = Math.max(1, 5 - tag);
                DialogUitl.showSimpleInputDialog(mContext, "评价内容（可选）", "说点什么…", DialogUitl.INPUT_TYPE_TEXT, 120, new DialogUitl.SimpleCallback() {
                    @Override
                    public void onConfirmClick(android.app.Dialog dialog, String content) {
                        dialog.dismiss();
                        TradeHttpUtil.reviewOrder(mOrderId, score, content, new HttpCallback() {
                            @Override
                            public void onSuccess(int code, String msg, String[] info) {
                                if (code == 0) {
                                    ToastUtil.show("评价成功");
                                    loadDetail();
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

    private void updateActionButtons(String status) {
        boolean canAct = "WAIT_SELLER_CONFIRM".equals(status);
        if (mBtnAction != null) {
            if ("seller".equals(mRole)) {
                boolean canCancelListing = "EXPIRED".equals(status) || "CANCELLED".equals(status);
                mBtnAction.setText(canAct ? "确认成交" : (canCancelListing ? "取消挂单" : "已结束"));
                mBtnAction.setEnabled(canAct || canCancelListing);
                mBtnAction.setAlpha((canAct || canCancelListing) ? 1f : 0.5f);
            } else {
                mBtnAction.setText(canAct ? "我已付款(上传凭证)" : "已结束");
                mBtnAction.setEnabled(canAct);
                mBtnAction.setAlpha(canAct ? 1f : 0.5f);
            }
        }
        if (mBtnDispute != null) {
            if ("seller".equals(mRole) && "WAIT_SELLER_CONFIRM".equals(status)) {
                if (mBtnDispute instanceof TextView) {
                    ((TextView) mBtnDispute).setText("催促付款");
                }
                mBtnDispute.setEnabled(true);
                mBtnDispute.setAlpha(1f);
                return;
            }
            if (!"seller".equals(mRole) && "WAIT_SELLER_CONFIRM".equals(status)) {
                if (mBtnDispute instanceof TextView) {
                    ((TextView) mBtnDispute).setText("取消订单");
                }
                mBtnDispute.setEnabled(true);
                mBtnDispute.setAlpha(1f);
                return;
            }
            boolean canDispute = !("CANCELLED".equals(status) || "EXPIRED".equals(status));
            // 成交后申诉窗口：服务端返回 can_appeal=1 才可点
            if ("SUCCESS".equals(status)) {
                int can = 0;
                try {
                    can = mOrder != null ? mOrder.getIntValue("can_appeal") : 0;
                } catch (Exception ignore) {
                }
                if (can == 1) {
                    canDispute = true;
                } else {
                    // 申诉窗口过了则尝试显示评价
                    int canReview = 0;
                    try {
                        canReview = mOrder != null ? mOrder.getIntValue("can_review") : 0;
                    } catch (Exception ignore) {
                    }
                    canDispute = canReview == 1;
                }
            }
            mBtnDispute.setEnabled(canDispute);
            mBtnDispute.setAlpha(canDispute ? 1f : 0.5f);
            if (mBtnDispute instanceof TextView) {
                if ("SUCCESS".equals(status)) {
                    int canAppeal = 0;
                    int canReview = 0;
                    try {
                        canAppeal = mOrder != null ? mOrder.getIntValue("can_appeal") : 0;
                    } catch (Exception ignore) {
                    }
                    try {
                        canReview = mOrder != null ? mOrder.getIntValue("can_review") : 0;
                    } catch (Exception ignore) {
                    }
                    if (canAppeal == 1) {
                        ((TextView) mBtnDispute).setText("申诉（2小时内）");
                    } else if (canReview == 1) {
                        ((TextView) mBtnDispute).setText("评价");
                    } else {
                        ((TextView) mBtnDispute).setText("已结束");
                    }
                } else {
                    ((TextView) mBtnDispute).setText("DISPUTE".equals(status) ? "纠纷中" : "申诉");
                }
            }
        }
    }

    /**
     * 买家：上传付款凭证并通知卖家
     */
    private void buyerPaid() {
        if (mOrder == null) return;
        if (!"WAIT_SELLER_CONFIRM".equals(mOrder.getString("status"))) {
            ToastUtil.show("当前状态不可操作");
            return;
        }
        DialogUitl.Builder b = new DialogUitl.Builder(mContext)
                .setTitle("我已付款")
                .setContent("请上传付款成功截图，系统将自动通知卖家确认收款。")
                .setCancelString("相册选择")
                .setConfrimString("拍照上传")
                .setCancelable(true)
                .setClickCallback(new DialogUitl.SimpleCallback2() {
                    @Override
                    public void onConfirmClick(android.app.Dialog dialog, String content) {
                        dialog.dismiss();
                        requestPickProof(true);
                    }

                    @Override
                    public void onCancelClick() {
                        requestPickProof(false);
                    }
                });
        b.build().show();
    }

    private void requestPickProof(final boolean camera) {
        PermissionUtil.request(this, new PermissionCallback() {
                    @Override
                    public void onAllGranted() {
                        if (camera) {
                            MediaUtil.getImageByCamera(TradeOrderDetailActivity.this, false, mPayProofCallback);
                        } else {
                            MediaUtil.getImageByAlumb(TradeOrderDetailActivity.this, false, mPayProofCallback);
                        }
                    }
                },
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                Manifest.permission.CAMERA);
    }

    private void sendPaidProofAndNotify(File file) {
        if (mOrder == null) return;
        final String sellerUid = mOrder.getString("seller_uid");
        final String orderId = mOrder.getString("id");
        if (TextUtils.isEmpty(sellerUid) || "0".equals(sellerUid) || TextUtils.isEmpty(orderId)) {
            ToastUtil.show("订单信息异常");
            return;
        }
        // 1) 先把图片发给卖家（聊天里可直接看到凭证）
        ImMessageUtil.getInstance().sendC2CImageMessage(file.getAbsolutePath(), sellerUid, null);
        // 2) 再补一条摘要文本，方便卖家快速定位订单
        String price = String.valueOf(mOrder.getIntValue("price"));
        String text = "【交易大厅】订单#" + orderId + " 买家已付款（站外￥" + price + "），已发送付款凭证截图。请查收后点击“确认成交”。";
        ImMessageUtil.getInstance().sendC2CTextMessage(text, sellerUid, null);
        // 3) 调后端记录一次“买家已付款”，并再次提醒卖家（即使卖家不在聊天页也能收到）
        TradeHttpUtil.markOrderPaid(orderId, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    ToastUtil.show("已提交付款凭证，等待卖家确认");
                } else {
                    ToastUtil.show(TextUtils.isEmpty(msg) ? "已发送给卖家" : msg);
                }
            }

            @Override
            public void onError() {
                ToastUtil.show("网络异常，已发送给卖家，请等待确认");
            }
        });
    }

    private String mapStatus(String st) {
        if (TextUtils.isEmpty(st)) return "-";
        if ("WAIT_SELLER_CONFIRM".equals(st)) return "待确认";
        if ("SUCCESS".equals(st)) return "已成交";
        if ("CANCELLED".equals(st)) return "已取消";
        if ("EXPIRED".equals(st)) return "已超时";
        if ("DISPUTE".equals(st)) return "纠纷中";
        return st;
    }

    private String buildDisputeSummary(String reason) {
        if (mOrder == null) return "【交易大厅纠纷】申诉";
        boolean isGift = "gift".equals(mOrder.getString("type"));
        StringBuilder sb = new StringBuilder();
        sb.append("【交易大厅纠纷】订单#").append(mOrder.getString("id")).append("\n");
        sb.append("类型：").append(isGift ? "礼物" : "云票").append("  站外￥：").append(mOrder.getIntValue("price")).append("\n");
        sb.append("卖家：").append(safe(mOrder.getString("seller_name"))).append("(").append(mOrder.getString("seller_uid")).append(")\n");
        sb.append("买家：").append(safe(mOrder.getString("buyer_name"))).append("(").append(mOrder.getString("buyer_uid")).append(")\n");
        if (!isGift) {
            sb.append("云票：").append(mOrder.getString("votes_amount")).append("  手续费：").append(mOrder.getString("fee_rate"))
                    .append("  买家到账钻石：").append(mOrder.getString("buyer_diamond")).append("\n");
        } else {
            sb.append("礼物种类：").append(mGiftList != null ? mGiftList.size() : 0).append("\n");
        }
        if (!TextUtils.isEmpty(reason)) {
            sb.append("原因：").append(reason);
        }
        return sb.toString();
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}


