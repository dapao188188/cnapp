package com.yunbao.im.views;

import android.content.Context;
import android.os.Handler;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.custom.InterceptFrameLayout;
import com.yunbao.common.event.FollowEvent;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.utils.DateFormatUtil;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.views.AbsViewHolder;
import com.yunbao.common.views.InputViewHolder;
import com.yunbao.im.R;
import com.yunbao.im.activity.ChatRoomActivity;
import com.yunbao.im.adapter.ImRoomAdapter;
import com.yunbao.im.bean.ImMessageBean;
import com.yunbao.im.custom.MyImageView;
import com.yunbao.im.dialog.ChatImageDialog;
import com.yunbao.im.event.ImMessageRevokeEvent;
import com.yunbao.im.http.ImHttpUtil;
import com.yunbao.im.interfaces.ChatRoomActionListener;
import com.yunbao.im.utils.ImDateUtil;
import com.yunbao.im.utils.ImMessageUtil;
import com.yunbao.im.utils.MediaRecordUtil;
import com.yunbao.im.utils.VoiceMediaPlayerUtil;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.interfaces.ImageResultCallback;
import com.yunbao.common.interfaces.PermissionCallback;
import com.yunbao.common.utils.MediaUtil;
import com.yunbao.common.utils.PermissionUtil;
import com.yunbao.common.utils.FileUtil;
import com.yunbao.im.http.ImTradeHttpUtil;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import android.Manifest;
import java.io.File;
import java.util.List;


/**
 * Created by cxf on 2018/10/24.
 */

public class ChatRoomViewHolder extends AbsViewHolder implements View.OnClickListener, ImRoomAdapter.ActionListener {

    private RecyclerView mRecyclerView;
    private ImRoomAdapter mAdapter;
    private TextView mTitleView;
    private UserBean mUserBean;
    private String mToUid;
    private ChatRoomActionListener mActionListener;
    private ChatImageDialog mChatImageDialog;//图片预览弹窗
    private boolean mFollowing;
    private View mFollowGroup;
    private MediaRecordUtil mMediaRecordUtil;
    private File mRecordVoiceFile;//录音文件
    private long mRecordVoiceDuration;//录音时长
    private Handler mHandler;
    private VoiceMediaPlayerUtil mVoiceMediaPlayerUtil;
    private View mGroupVoiceTip;

    private InputViewHolder mInputViewHolder;
    private ImageResultCallback mReceiptImageCallback;
    private ImageResultCallback mPayProofCallback;
    private String mPendingReceiptOrderId;
    private String mPendingPayOrderId;
    private String mPendingPayTradeJson;

    public ChatRoomViewHolder(Context context, ViewGroup parentView, UserBean userBean, boolean following) {
        super(context, parentView, userBean, following);
    }

    @Override
    protected void processArguments(Object... args) {
        mUserBean = (UserBean) args[0];
        mFollowing = (boolean) args[1];
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_chat_room;
    }

    @Override
    public void init() {
        mRecyclerView = (RecyclerView) findViewById(R.id.recyclerView);
        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false);
        linearLayoutManager.setStackFromEnd(true);
        mRecyclerView.setLayoutManager(linearLayoutManager);
        mTitleView = (TextView) findViewById(R.id.titleView);
        mFollowGroup = findViewById(R.id.btn_follow_group);
        if (!mFollowing) {
            mFollowGroup.setVisibility(View.VISIBLE);
            mFollowGroup.findViewById(R.id.btn_close_follow).setOnClickListener(this);
            mFollowGroup.findViewById(R.id.btn_follow).setOnClickListener(this);
        }
        findViewById(R.id.btn_back).setOnClickListener(this);
        mGroupVoiceTip = findViewById(R.id.group_voice_record_tip);
        EventBus.getDefault().register(this);
        mHandler = new Handler();
        findViewById(R.id.btn_user_home).setOnClickListener(this);

        mInputViewHolder = new InputViewHolder(mContext,
                (ViewGroup) findViewById(R.id.input_container),
                false, R.layout.view_input_top_msg, R.layout.view_input_face
        );
        mInputViewHolder.addToParent();
        mInputViewHolder.subscribeActivityLifeCycle();
        View moreView = LayoutInflater.from(mContext).inflate(R.layout.view_chat_more, null, false);
        moreView.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, DpUtil.dp2px(120)));
        moreView.findViewById(R.id.btn_img).setOnClickListener(this);
        moreView.findViewById(R.id.btn_camera).setOnClickListener(this);
        moreView.findViewById(R.id.btn_voice).setOnClickListener(this);
        moreView.findViewById(R.id.btn_location).setOnClickListener(this);
        View btnVideo = moreView.findViewById(R.id.btn_video);
        if (btnVideo != null) {
            btnVideo.setOnClickListener(this);
        }
        View btnReceipt = moreView.findViewById(R.id.btn_trade_receipt);
        if (btnReceipt != null) {
            btnReceipt.setOnClickListener(this);
        }
        mInputViewHolder.addMoreView(moreView);
        mInputViewHolder.setActionListener(new InputViewHolder.ActionListener() {
            @Override
            public void onSendClick(String text) {
                sendText(text);
            }

            @Override
            public void onVoiceRecordStart() {
                startRecordVoice();
            }

            @Override
            public void onVoiceRecordEnd() {
                stopRecordVoice();
            }

            @Override
            public void onVoiceRecordCancel() {
                cancelRecordVoice();
            }
        });
        InterceptFrameLayout groupIntercept = findViewById(R.id.group_intercept);
        groupIntercept.setOnInterceptListener(new InterceptFrameLayout.OnInterceptListener() {
            @Override
            public boolean onInterceptCall() {
                if (mInputViewHolder != null) {
                    return mInputViewHolder.hideKeyBoardFaceMore();
                }
                return false;
            }
        });

        mReceiptImageCallback = new ImageResultCallback() {
            @Override
            public void beforeCamera() {
            }

            @Override
            public void onSuccess(File file) {
                if (file == null || !file.exists()) {
                    ToastUtil.show("收款码图片无效");
                    return;
                }
                saveAsDefaultReceipt(file);
                sendReceiptForOrder(mPendingReceiptOrderId, file.getAbsolutePath());
            }

            @Override
            public void onFailure() {
                ToastUtil.show("选择图片失败");
            }
        };

        mPayProofCallback = new ImageResultCallback() {
            @Override
            public void beforeCamera() {
            }

            @Override
            public void onSuccess(File file) {
                if (file == null || !file.exists()) {
                    ToastUtil.show("付款凭证图片无效");
                    return;
                }
                sendPayProofForOrder(mPendingPayOrderId, mPendingPayTradeJson, file.getAbsolutePath());
            }

            @Override
            public void onFailure() {
                ToastUtil.show("选择图片失败");
            }
        };
    }


    public void loadData() {
        if (mUserBean == null) {
            return;
        }
        mToUid = mUserBean.getId();
        if (TextUtils.isEmpty(mToUid)) {
            return;
        }
        // 兜底：对方资料缺失时不要显示“用户不存在”
        String name = mUserBean.getUserNiceName();
        if (TextUtils.isEmpty(name) || "用户不存在".equals(name)) {
            name = "用户" + mToUid;
        }
        mTitleView.setText(name);
        mAdapter = new ImRoomAdapter(mContext, mToUid, mUserBean);
        mAdapter.setActionListener(this);
        mRecyclerView.setAdapter(mAdapter);
        ImMessageUtil.getInstance().getMessageList(mToUid, new CommonCallback<List<ImMessageBean>>() {
            @Override
            public void callback(List<ImMessageBean> list) {
                if (list.size() > 0) {
                    ImMessageBean bean;
                    for (int i = 0; i < list.size(); i++) {
                        bean = list.get(i);
                        long msgTime = bean.getTimestamp();
                        if (!ImDateUtil.isCloseEnough(msgTime, mAdapter.getLastMsgTime())) {
                            bean.setShowTimeString(ImDateUtil.getTimestampString(msgTime));
                            mAdapter.setLastMsgTime(msgTime);
                        }
                    }
                }
                mAdapter.setList(list);
                mAdapter.scrollToBottom();
            }
        });
    }


    public void setActionListener(ChatRoomActionListener actionListener) {
        mActionListener = actionListener;
    }

    public void onKeyBoardHeightChanged(int keyboardHeight) {
        if (mAdapter != null) {
            mAdapter.scrollToBottom();
        }
        if (mInputViewHolder != null) {
            mInputViewHolder.onKeyBoardHeightChanged(keyboardHeight);
        }
    }

    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.btn_back) {
            back();

        } else if (i == R.id.btn_img) {
            if (mActionListener != null) {
                mActionListener.onChooseImageClick();
            }

        } else if (i == R.id.btn_camera) {
            if (mActionListener != null) {
                mActionListener.onCameraClick();
            }

        } else if (i == R.id.btn_voice) {
            if (mActionListener != null) {
                mActionListener.onVoiceInputClick();
            }

        } else if (i == R.id.btn_location) {
            if (mActionListener != null) {
                mActionListener.onLocationClick();
            }

        } else if (i == R.id.btn_video) {
            if (mActionListener != null) {
                mActionListener.onChooseVideoClick();
            }

        } else if (i == R.id.btn_trade_receipt) {
            openSendReceiptFlow();

        } else if (i == R.id.btn_close_follow) {
            closeFollow();

        } else if (i == R.id.btn_follow) {
            follow();

        } else if (i == R.id.btn_user_home) {
            if (mContext instanceof ChatRoomActivity && ((ChatRoomActivity) mContext).isFromUserHome()) {
                ((ChatRoomActivity) mContext).superBackPressed();
            } else {
                RouteUtil.forwardUserHome(mContext, mToUid);
            }
        }
    }

    private void openSendReceiptFlow() {
        if (!(mContext instanceof AbsActivity)) {
            ToastUtil.show("页面状态异常");
            return;
        }
        if (TextUtils.isEmpty(mToUid) || "0".equals(mToUid)) {
            ToastUtil.show("对方信息异常");
            return;
        }
        DialogUitl.showSimpleInputDialog(mContext, "发送收款码", "请输入订单号（例如 5），将绑定到该订单", DialogUitl.INPUT_TYPE_NUMBER, 20, new DialogUitl.SimpleCallback() {
            @Override
            public void onConfirmClick(android.app.Dialog dialog, String content) {
                dialog.dismiss();
                final String orderId = TextUtils.isEmpty(content) ? "" : content.trim();
                if (TextUtils.isEmpty(orderId) || "0".equals(orderId)) {
                    ToastUtil.show("订单号不能为空");
                    return;
                }
                checkCanSendReceipt(orderId, new com.yunbao.common.interfaces.CommonCallback<Boolean>() {
                    @Override
                    public void callback(Boolean ok) {
                        if (ok != null && ok) {
                            mPendingReceiptOrderId = orderId;
                            chooseReceiptImageForSend();
                        }
                    }
                });
            }
        });
    }

    private void chooseReceiptImageForSend() {
        final String key = SpUtil.TRADE_RECEIPT_IMG_PATH_PREFIX + CommonAppConfig.getInstance().getUid();
        final String saved = SpUtil.getInstance().getStringValue(key);
        if (!TextUtils.isEmpty(saved) && new File(saved).exists()) {
            new DialogUitl.Builder(mContext)
                    .setTitle("发送收款码")
                    .setContent("是否使用已保存的默认收款码？\n你也可以更换并保存，方便下次复用。")
                    .setCancelString("更换并保存")
                    .setConfrimString("使用默认发送")
                    .setCancelable(true)
                    .setClickCallback(new DialogUitl.SimpleCallback2() {
                        @Override
                        public void onConfirmClick(android.app.Dialog dialog, String content) {
                            dialog.dismiss();
                            sendReceiptForOrder(mPendingReceiptOrderId, saved);
                        }

                        @Override
                        public void onCancelClick() {
                            requestPickImage((AbsActivity) mContext, false, mReceiptImageCallback);
                        }
                    })
                    .build()
                    .show();
            return;
        }
        requestPickImage((AbsActivity) mContext, false, mReceiptImageCallback);
    }

    private void requestPickImage(AbsActivity act, final boolean camera, final ImageResultCallback cb) {
        PermissionUtil.request(act, new PermissionCallback() {
                    @Override
                    public void onAllGranted() {
                        if (camera) {
                            MediaUtil.getImageByCamera(act, false, cb);
                        } else {
                            MediaUtil.getImageByAlumb(act, false, cb);
                        }
                    }
                },
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                Manifest.permission.CAMERA);
    }

    private void saveAsDefaultReceipt(File src) {
        try {
            if (src == null || !src.exists()) return;
            File dir = new File(CommonAppConfig.IMAGE_PATH);
            if (!dir.exists()) dir.mkdirs();
            File dst = new File(dir, "trade_receipt_" + CommonAppConfig.getInstance().getUid() + ".jpg");
            boolean ok = FileUtil.copyFile(src, dst);
            if (ok) {
                String key = SpUtil.TRADE_RECEIPT_IMG_PATH_PREFIX + CommonAppConfig.getInstance().getUid();
                SpUtil.getInstance().setStringValue(key, dst.getAbsolutePath());
            }
        } catch (Exception ignore) {
        }
    }

    private void sendReceiptForOrder(final String orderId, final String imgPath) {
        if (TextUtils.isEmpty(orderId) || TextUtils.isEmpty(imgPath)) return;
        ImTradeHttpUtil.getOrderDetail(orderId, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                long reservedUntil = 0;
                String buyerUid = "";
                String sellerUid = "";
                int price = 0;
                String status = "";
                try {
                    if (code == 0 && info != null && info.length > 0) {
                        JSONObject root = JSON.parseObject(info[0]);
                        JSONObject order = root.getJSONObject("order");
                        if (order != null) {
                            reservedUntil = order.getLongValue("reserved_until");
                            buyerUid = order.getString("buyer_uid");
                            sellerUid = order.getString("seller_uid");
                            price = order.getIntValue("price");
                            status = order.getString("status");
                        }
                    } else {
                        ToastUtil.show(TextUtils.isEmpty(msg) ? "订单查询失败" : msg);
                        return;
                    }
                } catch (Exception ignore) {
                }

                // 严谨性：订单已结束/不属于当前卖家/聊天对象不匹配时，不允许发送收款码
                String myUid = "";
                try {
                    myUid = CommonAppConfig.getInstance().getUid();
                } catch (Exception ignore) {
                }
                if (!TextUtils.isEmpty(status) && !"WAIT_SELLER_CONFIRM".equals(status)) {
                    ToastUtil.show("该订单已" + mapStatus(status) + "，无法发送收款码");
                    return;
                }
                if (!TextUtils.isEmpty(myUid) && !TextUtils.isEmpty(sellerUid) && !TextUtils.equals(myUid, sellerUid)) {
                    ToastUtil.show("你不是该订单卖家，无法发送收款码");
                    return;
                }
                if (!TextUtils.isEmpty(buyerUid) && !TextUtils.isEmpty(mToUid) && !TextUtils.equals(mToUid, buyerUid)) {
                    ToastUtil.show("该订单买家不是当前聊天对象，无法发送收款码");
                    return;
                }

                com.alibaba.fastjson.JSONObject trade = new com.alibaba.fastjson.JSONObject();
                trade.put("kind", "receipt");
                trade.put("order_id", orderId);
                trade.put("reserved_until", reservedUntil);
                trade.put("buyer_uid", buyerUid);
                trade.put("seller_uid", sellerUid);
                trade.put("price", price);
                ImMessageUtil.getInstance().sendC2CTradeImageMessage(imgPath, mToUid, trade, null);
            }

            @Override
            public void onError() {
                // 严谨性：网络异常时无法校验订单状态，避免误发给已取消/已结束订单
                ToastUtil.show("网络异常，暂无法校验订单状态，请稍后再试");
            }
        });
    }

    private void checkCanSendReceipt(final String orderId, final com.yunbao.common.interfaces.CommonCallback<Boolean> cb) {
        if (TextUtils.isEmpty(orderId) || "0".equals(orderId)) {
            if (cb != null) cb.callback(false);
            return;
        }
        ImTradeHttpUtil.getOrderDetail(orderId, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code != 0 || info == null || info.length == 0) {
                    ToastUtil.show(TextUtils.isEmpty(msg) ? "订单查询失败" : msg);
                    if (cb != null) cb.callback(false);
                    return;
                }
                try {
                    JSONObject root = JSON.parseObject(info[0]);
                    JSONObject order = root.getJSONObject("order");
                    if (order == null) {
                        ToastUtil.show("订单信息异常");
                        if (cb != null) cb.callback(false);
                        return;
                    }
                    String status = order.getString("status");
                    String buyerUid = order.getString("buyer_uid");
                    String sellerUid = order.getString("seller_uid");
                    String myUid = "";
                    try {
                        myUid = CommonAppConfig.getInstance().getUid();
                    } catch (Exception ignore) {
                    }
                    if (!TextUtils.isEmpty(status) && !"WAIT_SELLER_CONFIRM".equals(status)) {
                        ToastUtil.show("该订单已" + mapStatus(status) + "，无法发送收款码");
                        if (cb != null) cb.callback(false);
                        return;
                    }
                    if (!TextUtils.isEmpty(myUid) && !TextUtils.isEmpty(sellerUid) && !TextUtils.equals(myUid, sellerUid)) {
                        ToastUtil.show("你不是该订单卖家，无法发送收款码");
                        if (cb != null) cb.callback(false);
                        return;
                    }
                    if (!TextUtils.isEmpty(buyerUid) && !TextUtils.isEmpty(mToUid) && !TextUtils.equals(mToUid, buyerUid)) {
                        ToastUtil.show("该订单买家不是当前聊天对象，无法发送收款码");
                        if (cb != null) cb.callback(false);
                        return;
                    }
                } catch (Exception e) {
                    ToastUtil.show("解析失败");
                    if (cb != null) cb.callback(false);
                    return;
                }
                if (cb != null) cb.callback(true);
            }

            @Override
            public void onError() {
                ToastUtil.show("网络异常，暂无法校验订单状态");
                if (cb != null) cb.callback(false);
            }
        });
    }

    private String mapStatus(String st) {
        if (TextUtils.isEmpty(st)) return "结束";
        if ("WAIT_SELLER_CONFIRM".equals(st)) return "待确认";
        if ("SUCCESS".equals(st)) return "成交";
        if ("CANCELLED".equals(st)) return "取消";
        if ("EXPIRED".equals(st)) return "超时";
        if ("DISPUTE".equals(st)) return "纠纷中";
        return st;
    }

    // ====== trade action callbacks from adapter ======

    @Override
    public void onTradeBuyerPaidClick(String tradeJson) {
        if (!(mContext instanceof AbsActivity)) return;
        if (TextUtils.isEmpty(tradeJson)) return;
        com.alibaba.fastjson.JSONObject trade = null;
        try {
            trade = com.alibaba.fastjson.JSONObject.parseObject(tradeJson);
        } catch (Exception ignore) {
        }
        if (trade == null) return;
        String orderId = trade.getString("order_id");
        if (TextUtils.isEmpty(orderId)) {
            ToastUtil.show("订单信息异常");
            return;
        }
        mPendingPayOrderId = orderId;
        // 发给卖家：把 trade.kind 改为 pay_proof（仍绑定同一个订单）
        trade.put("kind", "pay_proof");
        // 兜底补全关键信息：避免上游未带 buyer/seller 导致卖家端不展示按钮
        try {
            String myUid = CommonAppConfig.getInstance().getUid();
            if (TextUtils.isEmpty(trade.getString("buyer_uid"))) {
                trade.put("buyer_uid", myUid);
            }
            if (TextUtils.isEmpty(trade.getString("seller_uid"))) {
                // 单聊中对方就是卖家（此处是买家点击“我已支付”）
                trade.put("seller_uid", mToUid);
            }
        } catch (Exception ignore) {
        }
        mPendingPayTradeJson = trade.toJSONString();
        new DialogUitl.Builder(mContext)
                .setTitle("上传付款凭证")
                .setContent("请上传支付成功截图，我们将通知卖家确认收款。")
                .setCancelString("相册选择")
                .setConfrimString("拍照上传")
                .setCancelable(true)
                .setClickCallback(new DialogUitl.SimpleCallback2() {
                    @Override
                    public void onConfirmClick(android.app.Dialog dialog, String content) {
                        dialog.dismiss();
                        requestPickImage((AbsActivity) mContext, true, mPayProofCallback);
                    }

                    @Override
                    public void onCancelClick() {
                        requestPickImage((AbsActivity) mContext, false, mPayProofCallback);
                    }
                })
                .build()
                .show();
    }

    private void sendPayProofForOrder(final String orderId, final String tradeJson, final String proofImgPath) {
        if (TextUtils.isEmpty(orderId) || TextUtils.isEmpty(proofImgPath)) return;
        com.alibaba.fastjson.JSONObject trade = null;
        try {
            trade = com.alibaba.fastjson.JSONObject.parseObject(tradeJson);
        } catch (Exception ignore) {
        }
        if (trade == null) {
            trade = new com.alibaba.fastjson.JSONObject();
            trade.put("kind", "pay_proof");
            trade.put("order_id", orderId);
        }
        // 再兜底一次 buyer/seller（确保卖家侧按钮可见）
        try {
            String myUid = CommonAppConfig.getInstance().getUid();
            if (TextUtils.isEmpty(trade.getString("buyer_uid"))) {
                trade.put("buyer_uid", myUid);
            }
            if (TextUtils.isEmpty(trade.getString("seller_uid"))) {
                trade.put("seller_uid", mToUid);
            }
        } catch (Exception ignore) {
        }
        ImMessageUtil.getInstance().sendC2CTradeImageMessage(proofImgPath, mToUid, trade, null);
        // 记录“买家已付款”，并触发卖家提醒（即使卖家不在聊天页）
        ImTradeHttpUtil.markOrderPaid(orderId, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                // 仅做服务端标记与提醒，不影响本地提示；这里不强依赖返回
            }

            @Override
            public void onError() {
                // ignore
            }
        });
        ToastUtil.show("已提交付款凭证，等待卖家确认");
    }

    @Override
    public void onTradeSellerConfirmClick(String tradeJson) {
        com.alibaba.fastjson.JSONObject trade = null;
        try {
            trade = com.alibaba.fastjson.JSONObject.parseObject(tradeJson);
        } catch (Exception ignore) {
        }
        if (trade == null) return;
        final String orderId = trade.getString("order_id");
        if (TextUtils.isEmpty(orderId)) {
            ToastUtil.show("订单信息异常");
            return;
        }
        DialogUitl.showSimpleDialog(mContext, "确认已收款并完成交易？（确认后系统会发放钻石/礼物）", new DialogUitl.SimpleCallback() {
            @Override
            public void onConfirmClick(android.app.Dialog dialog, String content) {
                dialog.dismiss();
                ImTradeHttpUtil.confirmOrder(orderId, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        ToastUtil.show(code == 0 ? "已确认成交" : (TextUtils.isEmpty(msg) ? "操作失败" : msg));
                    }

                    @Override
                    public void onError() {
                        ToastUtil.show("网络异常");
                    }
                });
            }
        });
    }

    @Override
    public void onTradeSellerNotReceivedClick(String tradeJson) {
        com.alibaba.fastjson.JSONObject trade = null;
        try {
            trade = com.alibaba.fastjson.JSONObject.parseObject(tradeJson);
        } catch (Exception ignore) {
        }
        if (trade == null) return;
        final String orderId = trade.getString("order_id");
        if (TextUtils.isEmpty(orderId)) {
            ToastUtil.show("订单信息异常");
            return;
        }
        final String[] ops = new String[]{"提醒买家重新提交", "申请客服介入"};
        DialogUitl.showStringArrayDialog(mContext, ops, new DialogUitl.StringArrayDialogCallback() {
            @Override
            public void onItemClick(String text, int tag) {
                if (tag == 0) {
                    String tip = "【交易大厅】订单#" + orderId + " 未收到付款，请核对后重新提交付款凭证或与卖家沟通。";
                    ImMessageUtil.getInstance().sendC2CTextMessage(tip, mToUid, null);
                    ToastUtil.show("已提醒买家");
                } else {
                    ImTradeHttpUtil.disputeOrder(orderId, "卖家未收到付款", new HttpCallback() {
                        @Override
                        public void onSuccess(int code, String msg, String[] info) {
                            ToastUtil.show(code == 0 ? "已申请客服介入" : (TextUtils.isEmpty(msg) ? "操作失败" : msg));
                        }
                    });
                }
            }
        });
    }

    @Override
    public void onTradeQuickSendReceipt(String orderId) {
        if (TextUtils.isEmpty(orderId) || "0".equals(orderId)) {
            openSendReceiptFlow();
            return;
        }
        final String oid = orderId;
        checkCanSendReceipt(oid, new com.yunbao.common.interfaces.CommonCallback<Boolean>() {
            @Override
            public void callback(Boolean ok) {
                if (ok != null && ok) {
                    mPendingReceiptOrderId = oid;
                    chooseReceiptImageForSend();
                }
            }
        });
    }

    /**
     * 关闭关注提示
     */
    private void closeFollow() {
        if (mFollowGroup != null && mFollowGroup.getVisibility() == View.VISIBLE) {
            mFollowGroup.setVisibility(View.GONE);
        }
    }

    /**
     * 关注
     */
    private void follow() {
        CommonHttpUtil.setAttention(mToUid, null);
    }

    /**
     * 返回
     */
    public void back() {
        if (mInputViewHolder != null && mInputViewHolder.hideKeyBoardFaceMore()) {
            return;
        }
        if (mActionListener != null) {
            mActionListener.onCloseClick();
        }
    }


    /**
     * 释放资源
     */
    public void release() {
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
        }
        mHandler = null;
        if (mMediaRecordUtil != null) {
            mMediaRecordUtil.release();
        }
        mMediaRecordUtil = null;
        if (mVoiceMediaPlayerUtil != null) {
            mVoiceMediaPlayerUtil.destroy();
        }
        mVoiceMediaPlayerUtil = null;
        if (mAdapter != null) {
            mAdapter.release();
        }
        EventBus.getDefault().unregister(this);
        mActionListener = null;
        if (mChatImageDialog != null) {
            mChatImageDialog.dismiss();
        }
        mChatImageDialog = null;
    }

    /**
     * 点击图片的回调，显示图片
     */
    @Override
    public void onImageClick(MyImageView imageView, int x, int y) {
        if (mAdapter == null || imageView == null) {
            return;
        }
        ImMessageBean imMessageBean = imageView.getImMessageBean();
        if (imMessageBean != null) {
            mChatImageDialog = new ChatImageDialog();
            mChatImageDialog.setImageInfo(mAdapter.getChatImageBean(imMessageBean), x, y, imageView.getWidth(), imageView.getHeight(), imageView.getDrawable());
            mChatImageDialog.show(((AbsActivity) mContext).getSupportFragmentManager(), "ChatImageDialog2");
        }
    }


    /**
     * 点击语音消息的回调，播放语音
     */
    @Override
    public void onVoiceStartPlay(File voiceFile) {
        if (voiceFile == null || !voiceFile.exists()) {
            ToastUtil.show(R.string.im_msg_send_failed);
            if (mAdapter != null) {
                mAdapter.stopVoiceAnim();
            }
            return;
        }
        if (mVoiceMediaPlayerUtil == null) {
            mVoiceMediaPlayerUtil = new VoiceMediaPlayerUtil(mContext);
            mVoiceMediaPlayerUtil.setActionListener(new VoiceMediaPlayerUtil.ActionListener() {
                @Override
                public void onPlayEnd() {
                    if (mAdapter != null) {
                        mAdapter.stopVoiceAnim();
                    }
                }
            });
        }
        mVoiceMediaPlayerUtil.startPlay(voiceFile.getAbsolutePath());
    }

    /**
     * 点击语音消息的回调，停止播放语音
     */
    @Override
    public void onVoiceStopPlay() {
        if (mVoiceMediaPlayerUtil != null) {
            mVoiceMediaPlayerUtil.stopPlay();
        }
    }


    /**
     * 开始录音
     */
    private void startRecordVoice() {
        if (mGroupVoiceTip != null && mGroupVoiceTip.getVisibility() != View.VISIBLE) {
            mGroupVoiceTip.setVisibility(View.VISIBLE);
        }
        if (mMediaRecordUtil == null) {
            mMediaRecordUtil = new MediaRecordUtil();
        }
        File dir = new File(CommonAppConfig.MUSIC_PATH);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        mRecordVoiceFile = new File(dir, DateFormatUtil.getCurTimeString() + ".m4a");
        mMediaRecordUtil.startRecord(mRecordVoiceFile.getAbsolutePath());
        if (mHandler != null) {
            mHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    stopRecordVoice();
                }
            }, 60000);
        }
    }

    /**
     * 结束录音
     */
    private void stopRecordVoice() {
        if (mGroupVoiceTip != null && mGroupVoiceTip.getVisibility() == View.VISIBLE) {
            mGroupVoiceTip.setVisibility(View.INVISIBLE);
        }
        mRecordVoiceDuration = mMediaRecordUtil.stopRecord();
        if (mRecordVoiceDuration < 2000) {
            ToastUtil.show(WordUtil.getString(R.string.im_record_audio_too_short));
            deleteVoiceFile();
        } else {
            sendSound();
        }
    }


    /**
     * 取消录音
     */
    private void cancelRecordVoice() {
        if (mGroupVoiceTip != null && mGroupVoiceTip.getVisibility() == View.VISIBLE) {
            mGroupVoiceTip.setVisibility(View.INVISIBLE);
        }
        if (mMediaRecordUtil != null) {
            mMediaRecordUtil.stopRecord();
        }
        deleteVoiceFile();
    }

    /**
     * 删除录音文件
     */
    private void deleteVoiceFile() {
        if (mRecordVoiceFile != null && mRecordVoiceFile.exists()) {
            mRecordVoiceFile.delete();
        }
        mRecordVoiceFile = null;
        mRecordVoiceDuration = 0;
    }

    /**************************************************************************************************/
    /*********************************以上是处理界面逻辑，以下是处理消息逻辑***********************************/
    /**************************************************************************************************/



    /**
     * 收到消息的回调
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onImMessageBean(ImMessageBean bean) {
        if (!bean.getSenderId().equals(mToUid)) {
            return;
        }
        ImMessageUtil.getInstance().markConversationAsRead(mToUid);
        if (mAdapter != null) {
            mAdapter.insertItem(bean);
        }
    }

    /**
     * 撤回消息的回调
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void ImMessageRevokeEvent(ImMessageRevokeEvent e) {
        String toUid = e.getToUid();
        if (TextUtils.isEmpty(toUid) || !toUid.equals(mToUid)) {
            return;
        }
        if (mChatImageDialog != null) {
            mChatImageDialog.dismiss();
        }
        mChatImageDialog = null;
        if (mAdapter != null) {
            mAdapter.onPromptMessage(e.getMsgId());
        }
    }


    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onFollowEvent(FollowEvent e) {
        if (e.getToUid().equals(mToUid)) {
            if (mFollowGroup != null) {
                if (e.getIsAttention() == 1) {
                    if (mFollowGroup.getVisibility() == View.VISIBLE) {
                        mFollowGroup.setVisibility(View.GONE);
                    }
                    ToastUtil.show(R.string.im_follow_tip_2);
                } else {
                    if (mFollowGroup.getVisibility() != View.VISIBLE) {
                        mFollowGroup.setVisibility(View.VISIBLE);
                    }
                }
            }
        }
    }

    /**
     * 发消息前，检测是否能够发消息
     */
    private void checkSendMessage(final CommonCallback<CheckSendMsgResult> callback) {
        ImHttpUtil.checkBlack(mToUid, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    // 兼容：部分服务端成功时可能返回空 info（或字段缺失）
                    boolean canSend = true;
                    try {
                        if (info != null && info.length > 0 && !TextUtils.isEmpty(info[0])) {
                        JSONObject obj = JSON.parseObject(info[0]);
                            int t2u = obj != null ? obj.getIntValue("t2u") : 0;
                            if (1 == t2u) { // 被拉黑
                                canSend = false;
                            }
                        }
                    } catch (Exception ignore) {
                        // 解析失败也不阻塞发送
                        canSend = true;
                    }
                    if (!canSend) {
                            ToastUtil.show(R.string.im_you_are_blacked);
                    }
                            if (callback != null) {
                        callback.callback(new CheckSendMsgResult(canSend));
                    }
                } else {
                    ToastUtil.show(msg);
                    // 兜底：黑名单接口异常不应阻塞交易沟通，否则“发不出去”体验很差
                    if (callback != null) {
                        callback.callback(new CheckSendMsgResult(true));
                    }
                }
            }

            @Override
            public void onError() {
                // 兜底：网络错误时也允许继续尝试发送
                if (callback != null) {
                    callback.callback(new CheckSendMsgResult(true));
                }
            }
        });
    }


    /**
     * 发送文本信息
     */
    public void sendText(final String content) {
        if (TextUtils.isEmpty(content)) {
            ToastUtil.show(R.string.content_empty);
            return;
        }
        if (TextUtils.isEmpty(mToUid) || "0".equals(mToUid)) {
            ToastUtil.show("对方uid为空，无法发送");
            return;
        }
        checkSendMessage(new CommonCallback<CheckSendMsgResult>() {
            @Override
            public void callback(CheckSendMsgResult checkResult) {
                if (checkResult.isCanSend()) {
                    ImMessageUtil.getInstance().sendC2CTextMessage(content, mToUid, new ImMessageUtil.SendMsgCallback() {
                        @Override
                        public void onStart(ImMessageBean imMsgBean) {
                            if (mInputViewHolder != null) {
                                mInputViewHolder.clearEditText();
                            }
                            if (mAdapter != null) {
                                mAdapter.insertItem(imMsgBean);
                            }
                        }

                        @Override
                        public void onProgress(ImMessageBean imMsgBean, int progress) {

                        }

                        @Override
                        public void onEnd(ImMessageBean imMsgBean, boolean success) {
                            if (success) {
                                if (mAdapter != null) {
                                    mAdapter.updateSendStatus(imMsgBean, ImMessageBean.STATUS_SEND_SUCC);
                                }
                            } else {
                                if (mAdapter != null) {
                                    mAdapter.updateSendStatus(imMsgBean, ImMessageBean.STATUS_SEND_FAIL);
                                }
                                ToastUtil.show(R.string.im_msg_send_failed);
                            }
                        }
                    });
                }
            }
        });
    }


    /**
     * 发送图片消息
     */
    public void sendImage(final String path) {
        if (TextUtils.isEmpty(path)) {
            return;
        }
        checkSendMessage(new CommonCallback<CheckSendMsgResult>() {
            @Override
            public void callback(CheckSendMsgResult checkResult) {
                if (checkResult.isCanSend()) {
                    ImMessageUtil.getInstance().sendC2CImageMessage(path, mToUid, new ImMessageUtil.SendMsgCallback() {
                        @Override
                        public void onStart(ImMessageBean imMsgBean) {
                            if (mAdapter != null) {
                                mAdapter.insertItem(imMsgBean);
                            }
                        }

                        @Override
                        public void onProgress(ImMessageBean imMsgBean, int progress) {

                        }

                        @Override
                        public void onEnd(ImMessageBean imMsgBean, boolean success) {
                            if (success) {
                                if (mAdapter != null) {
                                    mAdapter.updateSendStatus(imMsgBean, ImMessageBean.STATUS_SEND_SUCC);
                                }
                            } else {
                                if (mAdapter != null) {
                                    mAdapter.updateSendStatus(imMsgBean, ImMessageBean.STATUS_SEND_FAIL);
                                }
                                ToastUtil.show(R.string.im_msg_send_failed);
                            }
                        }
                    });
                }
            }
        });
    }

    /**
     * 发送语音消息
     */
    public void sendSound() {
        checkSendMessage(new CommonCallback<CheckSendMsgResult>() {
            @Override
            public void callback(CheckSendMsgResult checkResult) {
                if (checkResult.isCanSend()) {
                    ImMessageUtil.getInstance().sendC2CSoundMessage(mRecordVoiceFile.getAbsolutePath(), (int) (mRecordVoiceDuration / 1000), mToUid, new ImMessageUtil.SendMsgCallback() {
                        @Override
                        public void onStart(ImMessageBean imMsgBean) {
                            if (mAdapter != null) {
                                mAdapter.insertItem(imMsgBean);
                            }
                        }

                        @Override
                        public void onProgress(ImMessageBean imMsgBean, int progress) {

                        }

                        @Override
                        public void onEnd(ImMessageBean imMsgBean, boolean success) {
                            if (success) {
                                if (mAdapter != null) {
                                    mAdapter.updateSendStatus(imMsgBean, ImMessageBean.STATUS_SEND_SUCC);
                                }
                            } else {
                                if (mAdapter != null) {
                                    mAdapter.updateSendStatus(imMsgBean, ImMessageBean.STATUS_SEND_FAIL);
                                }
                                ToastUtil.show(R.string.im_msg_send_failed);
                            }
                        }
                    });
                } else {
                    deleteVoiceFile();
                }
            }
        });
    }


    /**
     * 发送位置消息
     */
    public void sendLocation(final double lat, final double lng, final String address) {
        checkSendMessage(new CommonCallback<CheckSendMsgResult>() {
            @Override
            public void callback(CheckSendMsgResult checkResult) {
                if (checkResult.isCanSend()) {
                    ImMessageUtil.getInstance().sendC2CLocationMessage(address, lng, lat, mToUid, new ImMessageUtil.SendMsgCallback() {
                        @Override
                        public void onStart(ImMessageBean imMsgBean) {
                            if (mAdapter != null) {
                                mAdapter.insertItem(imMsgBean);
                            }
                        }

                        @Override
                        public void onProgress(ImMessageBean imMsgBean, int progress) {

                        }

                        @Override
                        public void onEnd(ImMessageBean imMsgBean, boolean success) {
                            if (success) {
                                if (mAdapter != null) {
                                    mAdapter.updateSendStatus(imMsgBean, ImMessageBean.STATUS_SEND_SUCC);
                                }
                            } else {
                                if (mAdapter != null) {
                                    mAdapter.updateSendStatus(imMsgBean, ImMessageBean.STATUS_SEND_FAIL);
                                }
                                ToastUtil.show(R.string.im_msg_send_failed);
                            }
                        }
                    });
                }
            }
        });
    }

    /**
     * 发送视频消息
     */
    public void sendVideo(final String videoPath, final int durationSec) {
        if (TextUtils.isEmpty(videoPath)) {
            return;
        }
        checkSendMessage(new CommonCallback<CheckSendMsgResult>() {
            @Override
            public void callback(CheckSendMsgResult checkResult) {
                if (checkResult.isCanSend()) {
                    ImMessageUtil.getInstance().sendC2CVideoMessage(videoPath, durationSec, mToUid, new ImMessageUtil.SendMsgCallback() {
                        @Override
                        public void onStart(ImMessageBean imMsgBean) {
                            if (mAdapter != null) {
                                mAdapter.insertItem(imMsgBean);
                            }
                        }

                        @Override
                        public void onProgress(ImMessageBean imMsgBean, int progress) {
                        }

                        @Override
                        public void onEnd(ImMessageBean imMsgBean, boolean success) {
                            if (success) {
                                if (mAdapter != null) {
                                    mAdapter.updateSendStatus(imMsgBean, ImMessageBean.STATUS_SEND_SUCC);
                                }
                            } else {
                                if (mAdapter != null) {
                                    mAdapter.updateSendStatus(imMsgBean, ImMessageBean.STATUS_SEND_FAIL);
                                }
                                ToastUtil.show(R.string.im_msg_send_failed);
                            }
                        }
                    });
                }
            }
        });
    }


    public void onPause() {
        if (mVoiceMediaPlayerUtil != null) {
            mVoiceMediaPlayerUtil.pausePlay();
        }
    }

    public void onResume() {
        if (mVoiceMediaPlayerUtil != null) {
            mVoiceMediaPlayerUtil.resumePlay();
        }
    }

}
