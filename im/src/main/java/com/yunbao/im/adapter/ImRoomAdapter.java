package com.yunbao.im.adapter;

import android.animation.ValueAnimator;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.utils.ClickUtil;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.FaceTextUtil;
import com.yunbao.common.utils.MD5Util;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.im.R;
import com.yunbao.im.bean.ImChatImageBean;
import com.yunbao.im.bean.ImMessageBean;
import com.yunbao.im.bean.ImMsgLocationBean;
import com.yunbao.im.custom.ChatVoiceLayout;
import com.yunbao.im.custom.MyImageView;
import com.yunbao.im.utils.ImDateUtil;
import com.yunbao.im.utils.ImMessageUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * Created by cxf on 2018/10/25.
 */

public class ImRoomAdapter extends RecyclerView.Adapter {

    private static final int TYPE_TEXT_LEFT = 1;
    private static final int TYPE_TEXT_RIGHT = 2;
    private static final int TYPE_IMAGE_LEFT = 3;
    private static final int TYPE_IMAGE_RIGHT = 4;
    // 聊天内交易闭环：收款码 / 付款凭证（依然是图片消息，但额外展示倒计时/按钮）
    private static final int TYPE_TRADE_RECEIPT_LEFT = 20;
    private static final int TYPE_TRADE_RECEIPT_RIGHT = 21;
    private static final int TYPE_TRADE_PROOF_LEFT = 22;
    private static final int TYPE_TRADE_PROOF_RIGHT = 23;
    private static final int TYPE_VOICE_LEFT = 5;
    private static final int TYPE_VOICE_RIGHT = 6;
    private static final int TYPE_LOCATION_LEFT = 7;
    private static final int TYPE_LOCATION_RIGHT = 8;
    private static final int TYPE_VIDEO_LEFT = 12;
    private static final int TYPE_VIDEO_RIGHT = 13;
    private static final int TYPE_GOODS_LEFT = 10;
    private static final int TYPE_GOODS_RIGHT = 11;
    private static final int TYPE_PROMPT = 9;


    private Context mContext;
    private RecyclerView mRecyclerView;
    private LinearLayoutManager mLayoutManager;
    private UserBean mUserBean;
    private UserBean mToUserBean;
    private String mToUid;
    private String mTxMapAppKey;
    private String mTxMapAppSecret;
    private List<ImMessageBean> mList;
    private LayoutInflater mInflater;
    private String mUserAvatar;
    private String mToUserAvatar;
    private ActionListener mActionListener;
    private View.OnClickListener mOnImageClickListener;
    private View.OnClickListener mOnVideoClickListener;
    private int[] mLocation;
    private ValueAnimator mAnimator;
    private ChatVoiceLayout mChatVoiceLayout;
    private View.OnClickListener mOnVoiceClickListener;
    private View.OnLongClickListener mOnLongClickListener;
    private PopupWindow mPopupWindow;
    private View.OnClickListener mGoodsClickListener;
    private View.OnClickListener mLocationClickListener;
    private int mDp120;
    private long mLastMsgTime;
    private static final Pattern PATTERN_ORDER_ID = Pattern.compile("订单\\s*#\\s*(\\d+)");

    public ImRoomAdapter(Context context, String toUid, UserBean toUserBean) {
        mContext = context;
        mList = new ArrayList<>();
        mInflater = LayoutInflater.from(context);
        mUserBean = CommonAppConfig.getInstance().getUserBean();
        mToUserBean = toUserBean;
        mToUid = toUid;
        mTxMapAppKey = CommonAppConfig.getInstance().getTxMapAppKey();
        mTxMapAppSecret = CommonAppConfig.getInstance().getTxMapAppSecret();
        mUserAvatar = mUserBean.getAvatar();
        mToUserAvatar = mToUserBean.getAvatar();
        mLocation = new int[2];
        mDp120 = DpUtil.dp2px(120);
        mOnImageClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!ClickUtil.canClick()) {
                    return;
                }
                MyImageView imageView = (MyImageView) v;
                imageView.getLocationOnScreen(mLocation);
                if (mActionListener != null) {
                    mActionListener.onImageClick(imageView, mLocation[0], mLocation[1]);
                }
            }
        };

        mOnVideoClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!ClickUtil.canClick()) {
                    return;
                }
                Object tag = v.getTag();
                if (!(tag instanceof ImMessageBean)) {
                    return;
                }
                ImMessageBean msg = (ImMessageBean) tag;
                ImMessageBean.VideoMsgBean vb = msg.getVideoBean();
                if (vb == null) {
                    return;
                }
                try {
                    String localVideo = vb.getLocalVideoPath();
                    if (!TextUtils.isEmpty(localVideo) && new File(localVideo).exists()) {
                        com.yunbao.im.activity.ImVideoPlayActivity.forward(mContext, Uri.fromFile(new File(localVideo)).toString());
                        return;
                    }
                    String url = vb.getVideoUrl();
                    if (TextUtils.isEmpty(url)) {
                        ToastUtil.show(R.string.im_msg_send_failed);
                        return;
                    }
                    com.yunbao.im.activity.ImVideoPlayActivity.forward(mContext, url);
                } catch (Exception e) {
                    ToastUtil.show(R.string.im_msg_send_failed);
                }
            }
        };
        mOnVoiceClickListener = new View.OnClickListener() {

            @Override
            public void onClick(View v) {
                if (!ClickUtil.canClick()) {
                    return;
                }
                Object tag = v.getTag();
                if (tag == null) {
                    return;
                }
                final int position = (int) tag;
                ImMessageBean bean = mList.get(position);
                if (mChatVoiceLayout != null) {
                    mChatVoiceLayout.cancelAnim();
                    if (mChatVoiceLayout.getImMessageBean() == bean) {//同一个消息对象
                        if (mRecyclerView != null) {
                            mRecyclerView.setLayoutFrozen(false);
                        }
                        mChatVoiceLayout = null;
                        if (mActionListener != null) {
                            mActionListener.onVoiceStopPlay();
                        }
                    } else {
                        mChatVoiceLayout = (ChatVoiceLayout) v;
                        ImMessageUtil.getInstance().getSoundFile(bean, new CommonCallback<File>() {
                            @Override
                            public void callback(File file) {
                                if (file == null || !file.exists()) {
                                    ToastUtil.show(R.string.im_msg_send_failed);
                                    stopVoiceAnim();
                                    return;
                                }
                                notifyItemChanged(position, Constants.PAYLOAD);
                                if (mAnimator != null) {
                                    mAnimator.start();
                                }
                                if (mActionListener != null) {
                                    mActionListener.onVoiceStartPlay(file);
                                }
                            }
                        });
                    }
                } else {
                    mChatVoiceLayout = (ChatVoiceLayout) v;
                    ImMessageUtil.getInstance().getSoundFile(bean, new CommonCallback<File>() {
                        @Override
                        public void callback(File file) {
                            if (file == null || !file.exists()) {
                                ToastUtil.show(R.string.im_msg_send_failed);
                                stopVoiceAnim();
                                return;
                            }
                            notifyItemChanged(position, Constants.PAYLOAD);
                            if (mRecyclerView != null) {
                                mRecyclerView.setLayoutFrozen(true);
                            }
                            if (mAnimator != null) {
                                mAnimator.start();
                            }
                            if (mActionListener != null) {
                                mActionListener.onVoiceStartPlay(file);
                            }
                        }
                    });
                }
            }
        };
        mAnimator = ValueAnimator.ofFloat(0, 900);
        mAnimator.setInterpolator(new LinearInterpolator());
        mAnimator.setDuration(700);
        mAnimator.setRepeatCount(-1);
        mAnimator.setRepeatMode(ValueAnimator.RESTART);
        mAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float v = (float) animation.getAnimatedValue();
                if (mChatVoiceLayout != null) {
                    mChatVoiceLayout.animate((int) (v / 300));
                }
            }
        });

        mOnLongClickListener = new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                final ImMessageBean bean = (ImMessageBean) v.getTag(R.id.btn_copy);
                View contentV = null;
                if (bean.getType() == ImMessageBean.TYPE_TEXT) {
                    contentV = LayoutInflater.from(mContext).inflate(R.layout.view_chat_popup, null);
                    contentV.findViewById(R.id.btn_copy).setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String text = bean.getTextMsgContent();
                            ClipboardManager cm = (ClipboardManager) mContext.getSystemService(Context.CLIPBOARD_SERVICE);
                            ClipData clipData = ClipData.newPlainText("text", text);
                            cm.setPrimaryClip(clipData);
                            ToastUtil.show(R.string.copy_success);
                            if (mPopupWindow != null) {
                                mPopupWindow.dismiss();
                            }
                        }
                    });
                } else {
                    contentV = LayoutInflater.from(mContext).inflate(R.layout.view_chat_popup_2, null);
                }
                if (contentV == null) {
                    return false;
                }
                contentV.findViewById(R.id.btn_cancel).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        onPromptVoiceMessage(bean);
                        ImMessageUtil.getInstance().revokeMessage(mToUserBean.getId(), bean.getMsgId());
                        if (mPopupWindow != null) {
                            mPopupWindow.dismiss();
                        }
                    }
                });
                v.getLocationInWindow(mLocation);
//                L.e("mLocation---x---> " + mLocation[0] + "---y--->" + mLocation[1]);
                PopupWindow popupWindow = new PopupWindow(contentV, ViewGroup.LayoutParams.WRAP_CONTENT, DpUtil.dp2px(30), true);
                popupWindow.setBackgroundDrawable(new ColorDrawable());
                popupWindow.setOutsideTouchable(true);
                popupWindow.showAtLocation(mRecyclerView, Gravity.LEFT | Gravity.TOP, mLocation[0], mLocation[1] - DpUtil.dp2px(30));
                mPopupWindow = popupWindow;
                return true;
            }
        };

        mGoodsClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String goodsId = (String) v.getTag(R.string.a_001);
                int type = Integer.parseInt((String) v.getTag(R.string.a_002));
                if (type == Constants.GOODS_TYPE_OUT) {
                    RouteUtil.forwardGoodsDetailOutSide(mContext, goodsId, false);
                } else {
                    RouteUtil.forwardGoodsDetail(mContext, goodsId, false, "0", mToUid);
                }
            }
        };
        mLocationClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ImMessageBean.LocationMsgBean locationBean  = (ImMessageBean.LocationMsgBean) v.getTag(R.id.btn_location);
                if (locationBean == null) {
                    return;
                }

                List<Integer> list = new ArrayList<>();
                if (CommonAppConfig.isAppExist(Constants.PACKAGE_NAME_GAODE_MAP)) {
                    list.add(R.string.map_gaode);
                }
                if (CommonAppConfig.isAppExist(Constants.PACKAGE_NAME_BAIDU_MAP)) {
                    list.add(R.string.map_baidu);
                }
                if (list.size() == 0) {
                    ToastUtil.show(R.string.a_141);
                    return;
                }
                final String lat = String.valueOf(locationBean.getLat());
                final String lng = String.valueOf(locationBean.getLng());
                String addressName = "";
                try {
                    addressName = JSON.parseObject(locationBean.getAddress()).getString("name");
                } catch (Exception e) {
                    e.printStackTrace();
                }
                final String address = addressName;


                DialogUitl.showStringArrayDialog(mContext, list.toArray(new Integer[list.size()]), new DialogUitl.StringArrayDialogCallback() {
                    @Override
                    public void onItemClick(String text, int tag) {
                        if (tag == R.string.map_gaode) {
                            String url = StringUtil.contact(
                                    "amapuri://route/plan?sname=我的位置&slat=",
                                    String.valueOf(CommonAppConfig.getInstance().getLat()),
                                    "&slon=",
                                    String.valueOf(CommonAppConfig.getInstance().getLng()),
                                    "&dlat=", lat,
                                    "&dlon=", lng,
                                    "&dname=", address,
                                    "&dev=0"
                            );
                            Intent intent = new Intent(Intent.ACTION_VIEW);
                            intent.setPackage(Constants.PACKAGE_NAME_GAODE_MAP);
                            intent.setData(Uri.parse(url));
                            mContext.startActivity(intent);

                        } else if (tag == R.string.map_baidu) {
                            String url = StringUtil.contact(
                                    "baidumap://map/direction?origin=name:我的位置|latlng:",
                                    String.valueOf(CommonAppConfig.getInstance().getLat()), ",",
                                    String.valueOf(CommonAppConfig.getInstance().getLng()),
                                    "&destination=name:", address, "|latlng:", lat, ",", lng,
                                    "&mode=driving&coord_type=wgs84&src=", CommonAppConfig.PACKAGE_NAME
                            );
                            Intent intent = new Intent(Intent.ACTION_VIEW);
                            intent.setPackage(Constants.PACKAGE_NAME_BAIDU_MAP);
                            intent.setData(Uri.parse(url));
                            mContext.startActivity(intent);
                        }
                    }
                });


            }
        };
    }

    /**
     * 停止语音动画
     */
    public void stopVoiceAnim() {
        if (mChatVoiceLayout != null) {
            mChatVoiceLayout.cancelAnim();
        }
        mChatVoiceLayout = null;
        if (mRecyclerView != null) {
            mRecyclerView.setLayoutFrozen(false);
        }
    }

    @Override
    public int getItemViewType(int position) {
        ImMessageBean msg = mList.get(position);
        if (msg.isRevoked()) {
            return TYPE_PROMPT;
        }
        switch (msg.getType()) {
            case ImMessageBean.TYPE_TEXT:
                if (msg.isSelf()) {
                    return TYPE_TEXT_RIGHT;
                } else {
                    return TYPE_TEXT_LEFT;
                }
            case ImMessageBean.TYPE_IMAGE:
                // 交易闭环：根据图片消息携带的 trade.kind 决定渲染样式
                try {
                    ImMessageBean.ImageMsgBean ib = msg.getImageBean();
                    String extra = ib != null ? ib.getExtraJson() : "";
                    if (!TextUtils.isEmpty(extra)) {
                        JSONObject t = JSON.parseObject(extra);
                        String kind = t != null ? t.getString("kind") : null;
                        if ("receipt".equals(kind)) {
                            return msg.isSelf() ? TYPE_TRADE_RECEIPT_RIGHT : TYPE_TRADE_RECEIPT_LEFT;
                        }
                        if ("pay_proof".equals(kind)) {
                            return msg.isSelf() ? TYPE_TRADE_PROOF_RIGHT : TYPE_TRADE_PROOF_LEFT;
                        }
                    }
                } catch (Exception ignore) {
                }
                if (msg.isSelf()) {
                    return TYPE_IMAGE_RIGHT;
                } else {
                    return TYPE_IMAGE_LEFT;
                }
            case ImMessageBean.TYPE_SOUND:
                if (msg.isSelf()) {
                    return TYPE_VOICE_RIGHT;
                } else {
                    return TYPE_VOICE_LEFT;
                }
            case ImMessageBean.TYPE_LOCATION:
                if (msg.isSelf()) {
                    return TYPE_LOCATION_RIGHT;
                } else {
                    return TYPE_LOCATION_LEFT;
                }
            case ImMessageBean.TYPE_VIDEO:
                if (msg.isSelf()) {
                    return TYPE_VIDEO_RIGHT;
                } else {
                    return TYPE_VIDEO_LEFT;
                }
            case ImMessageBean.TYPE_GOODS:
                if (msg.isSelf()) {
                    return TYPE_GOODS_RIGHT;
                } else {
                    return TYPE_GOODS_LEFT;
                }
        }
        return 0;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        switch (viewType) {
            case TYPE_TEXT_LEFT:
                return new TextVh(mInflater.inflate(R.layout.item_chat_text_left, parent, false));
            case TYPE_TEXT_RIGHT:
                return new SelfTextVh(mInflater.inflate(R.layout.item_chat_text_right, parent, false));
            case TYPE_IMAGE_LEFT:
                return new ImageVh(mInflater.inflate(R.layout.item_chat_image_left, parent, false));
            case TYPE_IMAGE_RIGHT:
                return new SelfImageVh(mInflater.inflate(R.layout.item_chat_image_right, parent, false));
            case TYPE_TRADE_RECEIPT_LEFT:
                return new TradeReceiptVh(mInflater.inflate(R.layout.item_chat_trade_receipt_left, parent, false));
            case TYPE_TRADE_RECEIPT_RIGHT:
                return new SelfTradeReceiptVh(mInflater.inflate(R.layout.item_chat_trade_receipt_right, parent, false));
            case TYPE_TRADE_PROOF_LEFT:
                return new TradeProofVh(mInflater.inflate(R.layout.item_chat_trade_proof_left, parent, false));
            case TYPE_TRADE_PROOF_RIGHT:
                return new SelfTradeProofVh(mInflater.inflate(R.layout.item_chat_trade_proof_right, parent, false));
            case TYPE_VOICE_LEFT:
                return new VoiceVh(mInflater.inflate(R.layout.item_chat_voice_left, parent, false));
            case TYPE_VOICE_RIGHT:
                return new SelfVoiceVh(mInflater.inflate(R.layout.item_chat_voice_right, parent, false));
            case TYPE_LOCATION_LEFT:
                return new LocationVh(mInflater.inflate(R.layout.item_chat_location_left, parent, false));
            case TYPE_LOCATION_RIGHT:
                return new SelfLocationVh(mInflater.inflate(R.layout.item_chat_location_right, parent, false));
            case TYPE_VIDEO_LEFT:
                return new VideoVh(mInflater.inflate(R.layout.item_chat_video_left, parent, false));
            case TYPE_VIDEO_RIGHT:
                return new SelfVideoVh(mInflater.inflate(R.layout.item_chat_video_right, parent, false));
            case TYPE_GOODS_LEFT:
                return new GoodsVh(mInflater.inflate(R.layout.item_chat_goods_left, parent, false));
            case TYPE_GOODS_RIGHT:
                return new GoodsVh(mInflater.inflate(R.layout.item_chat_goods_right, parent, false));
            case TYPE_PROMPT:
                return new PromptVh(mInflater.inflate(R.layout.item_chat_prompt, parent, false));
        }
        return null;
    }

    @Override
    public void onBindViewHolder(RecyclerView.ViewHolder vh, int position) {

    }

    @Override
    public void onBindViewHolder(RecyclerView.ViewHolder vh, int position, List payloads) {
        if (vh instanceof Vh) {
            Object payload = payloads.size() > 0 ? payloads.get(0) : null;
            ((Vh) vh).setData(mList.get(position), position, payload);
        } else if (vh instanceof PromptVh) {
            ((PromptVh) vh).setData(mList.get(position));
        }
    }

    @Override
    public int getItemCount() {
        return mList.size();
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        mRecyclerView = recyclerView;
        mLayoutManager = (LinearLayoutManager) recyclerView.getLayoutManager();
    }

    public void insertItem(ImMessageBean bean) {
        if (mList != null && bean != null) {
            long msgTime = bean.getTimestamp();
            if (!ImDateUtil.isCloseEnough(msgTime, mLastMsgTime)) {
                bean.setShowTimeString(ImDateUtil.getTimestampString(msgTime));
                mLastMsgTime = msgTime;
            }
            int size = mList.size();
            mList.add(bean);
            notifyItemInserted(size);
            int lastItemPosition = mLayoutManager.findLastCompletelyVisibleItemPosition();
            if (lastItemPosition != size - 1) {
                mRecyclerView.smoothScrollToPosition(size);
            } else {
                mRecyclerView.scrollToPosition(size);
            }
        }
    }

    public void updateSendStatus(ImMessageBean imMsgBean, int sendStatus) {
        for (int i = 0, size = mList.size(); i < size; i++) {
            if (mList.get(i)==imMsgBean) {
                mList.get(i).setStatus(sendStatus);
                notifyItemChanged(i, Constants.PAYLOAD);
                break;
            }
        }
    }


    public ImChatImageBean getChatImageBean(ImMessageBean imMessageBean) {
        List<ImMessageBean> list = new ArrayList<>();
        int imagePosition = 0;
        for (int i = 0, size = mList.size(); i < size; i++) {
            ImMessageBean bean = mList.get(i);
            if (bean.getType() == ImMessageBean.TYPE_IMAGE) {
                list.add(bean);
                if (bean == imMessageBean) {
                    imagePosition = list.size() - 1;
                }
            }
        }
        return new ImChatImageBean(list, imagePosition);
    }

    public void setList(List<ImMessageBean> list) {
        if (mList != null && list != null && list.size() > 0) {
            mList.clear();
            mList.addAll(list);
            notifyDataSetChanged();
        }
    }

    public void scrollToBottom() {
        if (mList.size() > 0 && mLayoutManager != null) {
            mLayoutManager.scrollToPositionWithOffset(mList.size() - 1, -DpUtil.dp2px(20));
        }
    }

    public long getLastMsgTime() {
        return mLastMsgTime;
    }

    public void setLastMsgTime(long lastMsgTime) {
        mLastMsgTime = lastMsgTime;
    }


    class Vh extends RecyclerView.ViewHolder {
        ImageView mAvatar;
        TextView mTime;

        public Vh(View itemView) {
            super(itemView);
            mAvatar = (ImageView) itemView.findViewById(R.id.avatar);
            mTime = (TextView) itemView.findViewById(R.id.time);
        }

        void setData(ImMessageBean bean, int position, Object payload) {
            if (payload == null) {
                if (bean.isSelf()) {
                    ImgLoader.display(mContext, mUserAvatar, mAvatar);
                } else {
                    ImgLoader.display(mContext, mToUserAvatar, mAvatar);
                }
                String showTimeString = bean.getShowTimeString();
                if (TextUtils.isEmpty(showTimeString)) {
                    if (mTime.getVisibility() != View.GONE) {
                        mTime.setVisibility(View.GONE);
                    }
                } else {
                    if (mTime.getVisibility() != View.VISIBLE) {
                        mTime.setVisibility(View.VISIBLE);
                    }
                    mTime.setText(showTimeString);
                }
            }
        }
    }

    class TextVh extends Vh {

        TextView mText;
        TextView mQuickReceipt;

        public TextVh(View itemView) {
            super(itemView);
            mText = (TextView) itemView.findViewById(R.id.text);
            mQuickReceipt = (TextView) itemView.findViewById(R.id.btn_quick_receipt);
        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            if (payload == null) {
                String text = bean.getTextMsgContent();
                if (!TextUtils.isEmpty(text)) {
                    mText.setText(FaceTextUtil.renderChatMessage(text));
                }
                // 快捷按钮：卖家收到“下单提示”时，一键发送收款码（避免去 + 号里找）
                if (mQuickReceipt != null) {
                    String orderId = extractOrderId(text);
                    // 注意：服务端可能会把 self 标记写错；这里用 senderId 与本地 uid 是否相等来判断“是否我发的”，更稳。
                    String myUid = "";
                    try {
                        myUid = CommonAppConfig.getInstance().getUid();
                    } catch (Exception ignore) {
                    }
                    boolean isFromMe = !TextUtils.isEmpty(myUid) && TextUtils.equals(myUid, bean.getSenderId());
                    boolean show = !isFromMe && !TextUtils.isEmpty(orderId) && shouldShowQuickReceipt(text);
                    if (show) {
                        if (mQuickReceipt.getVisibility() != View.VISIBLE) {
                            mQuickReceipt.setVisibility(View.VISIBLE);
                        }
                        mQuickReceipt.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (!ClickUtil.canClick()) return;
                                if (mActionListener != null) {
                                    mActionListener.onTradeQuickSendReceipt(orderId);
                                }
                            }
                        });
                    } else {
                        if (mQuickReceipt.getVisibility() != View.GONE) {
                            mQuickReceipt.setVisibility(View.GONE);
                        }
                        mQuickReceipt.setOnClickListener(null);
                    }
                }
            }
        }
    }

    class SelfTextVh extends TextVh {

        View mFailIcon;
        View mLoading;
        View mBubble;

        public SelfTextVh(View itemView) {
            super(itemView);
            mFailIcon = itemView.findViewById(R.id.icon_fail);
            mLoading = itemView.findViewById(R.id.loading);
            mBubble = itemView.findViewById(R.id.bubble);
            mBubble.setOnLongClickListener(mOnLongClickListener);
        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            mBubble.setTag(R.id.btn_copy, bean);
            if (bean.getStatus() == ImMessageBean.STATUS_SEND_ING) {
                if (mLoading.getVisibility() != View.VISIBLE) {
                    mLoading.setVisibility(View.VISIBLE);
                }
            } else {
                if (mLoading.getVisibility() == View.VISIBLE) {
                    mLoading.setVisibility(View.INVISIBLE);
                }
            }
            if (bean.getStatus() == ImMessageBean.STATUS_SEND_FAIL) {
                if (mFailIcon.getVisibility() != View.VISIBLE) {
                    mFailIcon.setVisibility(View.VISIBLE);
                }
            } else {
                if (mFailIcon.getVisibility() == View.VISIBLE) {
                    mFailIcon.setVisibility(View.INVISIBLE);
                }
            }
        }
    }

    class ImageVh extends Vh {

        MyImageView mImg;

        public ImageVh(View itemView) {
            super(itemView);
            mImg = (MyImageView) itemView.findViewById(R.id.img);
            mImg.setOnClickListener(mOnImageClickListener);
        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            if (payload == null) {
                mImg.setImageDrawable(null);
                mImg.setImMessageBean(bean);
                ImMessageBean.ImageMsgBean imageMsgBean = bean.getImageBean();
                if (imageMsgBean == null) {
                    return;
                }
                ImgLoader.DrawableCallback drawableCallback = new ImgLoader.DrawableCallback() {
                    @Override
                    public void onLoadSuccess(Drawable drawable) {
                        if (mImg != null) {
                            float w = drawable.getIntrinsicWidth();
                            float h = drawable.getIntrinsicHeight();
                            int targetHeight = (int) (h / w * mDp120);
                            ViewGroup.LayoutParams lp = mImg.getLayoutParams();
                            if (lp.height != targetHeight) {
                                lp.height = targetHeight;
                                mImg.requestLayout();
                            }
                            mImg.setImageDrawable(drawable);
                        }
                    }

                    @Override
                    public void onLoadFailed() {

                    }
                };
                String localPath = imageMsgBean.getLocalPath();
                if (!TextUtils.isEmpty(localPath)) {
                    ImgLoader.displayDrawable(mContext, new File(localPath), drawableCallback);
                } else {
                    ImgLoader.displayDrawable(mContext, imageMsgBean.getThumbImageUrl(), drawableCallback);
                }
            }
        }
    }

    class VideoVh extends Vh {

        MyImageView mThumb;
        TextView mDuration;
        View mContainer;

        public VideoVh(View itemView) {
            super(itemView);
            mContainer = itemView.findViewById(R.id.video_container);
            mThumb = (MyImageView) itemView.findViewById(R.id.thumb);
            mDuration = (TextView) itemView.findViewById(R.id.tv_duration);
            if (mContainer != null) {
                mContainer.setOnClickListener(mOnVideoClickListener);
            } else if (mThumb != null) {
                mThumb.setOnClickListener(mOnVideoClickListener);
            }
        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            if (payload == null) {
                ImMessageBean.VideoMsgBean vb = bean.getVideoBean();
                if (vb == null) return;
                int d = vb.getDuration();
                if (mDuration != null) {
                    mDuration.setText(d > 0 ? (d + "s") : "");
                }
                if (mContainer != null) {
                    mContainer.setTag(bean);
                }
                if (mThumb != null) {
                    mThumb.setImageDrawable(null);
                    String localThumb = vb.getLocalThumbPath();
                    if (!TextUtils.isEmpty(localThumb)) {
                        ImgLoader.display(mContext, new File(localThumb), mThumb);
                    } else {
                        String thumbUrl = vb.getThumbUrl();
                        if (!TextUtils.isEmpty(thumbUrl)) {
                            ImgLoader.display(mContext, thumbUrl, mThumb);
                        } else {
                            // 后台发送视频可能不带封面：直接从视频 url 抽第一帧作为封面
                            String videoUrl = vb.getVideoUrl();
                            if (!TextUtils.isEmpty(videoUrl)) {
                                ImgLoader.displayVideoThumb(mContext, videoUrl, mThumb);
                            }
                        }
                    }
                }
            }
        }
    }

    class SelfVideoVh extends VideoVh {

        View mFailIcon;
        View mLoading;

        public SelfVideoVh(View itemView) {
            super(itemView);
            mFailIcon = itemView.findViewById(R.id.icon_fail);
            mLoading = itemView.findViewById(R.id.loading);
            if (mContainer != null) {
                mContainer.setOnLongClickListener(mOnLongClickListener);
            }
        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            if (mContainer != null) {
                mContainer.setTag(R.id.btn_copy, bean);
            }
            if (bean.getStatus() == ImMessageBean.STATUS_SEND_ING) {
                if (mLoading != null && mLoading.getVisibility() != View.VISIBLE) {
                    mLoading.setVisibility(View.VISIBLE);
                }
            } else {
                if (mLoading != null && mLoading.getVisibility() == View.VISIBLE) {
                    mLoading.setVisibility(View.INVISIBLE);
                }
            }
            if (bean.getStatus() == ImMessageBean.STATUS_SEND_FAIL) {
                if (mFailIcon != null && mFailIcon.getVisibility() != View.VISIBLE) {
                    mFailIcon.setVisibility(View.VISIBLE);
                }
            } else {
                if (mFailIcon != null && mFailIcon.getVisibility() == View.VISIBLE) {
                    mFailIcon.setVisibility(View.INVISIBLE);
                }
            }
        }
    }

    class SelfImageVh extends ImageVh {

        View mFailIcon;
        View mLoading;

        public SelfImageVh(View itemView) {
            super(itemView);
            mFailIcon = itemView.findViewById(R.id.icon_fail);
            mLoading = itemView.findViewById(R.id.loading);
            mImg.setOnLongClickListener(mOnLongClickListener);
        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            mImg.setTag(R.id.btn_copy, bean);
            if (bean.getStatus() == ImMessageBean.STATUS_SEND_ING) {
                if (mLoading.getVisibility() != View.VISIBLE) {
                    mLoading.setVisibility(View.VISIBLE);
                }
            } else {
                if (mLoading.getVisibility() == View.VISIBLE) {
                    mLoading.setVisibility(View.INVISIBLE);
                }
            }
            if (bean.getStatus() == ImMessageBean.STATUS_SEND_FAIL) {
                if (mFailIcon.getVisibility() != View.VISIBLE) {
                    mFailIcon.setVisibility(View.VISIBLE);
                }
            } else {
                if (mFailIcon.getVisibility() == View.VISIBLE) {
                    mFailIcon.setVisibility(View.INVISIBLE);
                }
            }
        }
    }

    class TradeReceiptVh extends ImageVh {
        TextView mCountdown;
        TextView mBtnPaid;
        private String mBoundMsgId;
        private Runnable mTick;

        public TradeReceiptVh(View itemView) {
            super(itemView);
            mCountdown = itemView.findViewById(R.id.trade_countdown);
            mBtnPaid = itemView.findViewById(R.id.btn_trade_paid);
        }

        @Override
        public void setData(final ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            if (payload != null) return;
            final ImMessageBean.ImageMsgBean ib = bean.getImageBean();
            final String tradeJson = ib != null ? ib.getExtraJson() : "";
            final JSONObject trade;
            try {
                trade = TextUtils.isEmpty(tradeJson) ? null : JSON.parseObject(tradeJson);
            } catch (Exception e) {
                return;
            }
            if (trade == null) return;
            final String myUid = CommonAppConfig.getInstance().getUid();
            final String buyerUid = trade.getString("buyer_uid");
            final long reservedUntil = trade.getLongValue("reserved_until");

            // 只有买家侧显示“我已支付”
            boolean isBuyer = !TextUtils.isEmpty(myUid) && myUid.equals(buyerUid);
            if (mBtnPaid != null) {
                mBtnPaid.setVisibility(isBuyer ? View.VISIBLE : View.GONE);
                mBtnPaid.setEnabled(isBuyer);
                mBtnPaid.setOnClickListener(isBuyer ? new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!ClickUtil.canClick()) return;
                        if (mActionListener != null) {
                            mActionListener.onTradeBuyerPaidClick(tradeJson);
                        }
                    }
                } : null);
            }

            // 倒计时（无 reserved_until 则展示 --）
            if (mCountdown != null) {
                mCountdown.setVisibility(View.VISIBLE);
            }
            // cancel previous tick
            if (mBoundMsgId != null && mTick != null) {
                itemView.removeCallbacks(mTick);
            }
            mBoundMsgId = bean.getMsgId();
            mTick = new Runnable() {
                @Override
                public void run() {
                    if (mCountdown == null) return;
                    if (!TextUtils.equals(mBoundMsgId, bean.getMsgId())) return;
                    if (reservedUntil <= 0) {
                        mCountdown.setText("支付倒计时：--");
                        return;
                    }
                    long now = System.currentTimeMillis() / 1000;
                    long left = reservedUntil - now;
                    if (left <= 0) {
                        mCountdown.setText("支付倒计时：已超时");
                        if (mBtnPaid != null) {
                            mBtnPaid.setEnabled(false);
                            mBtnPaid.setAlpha(0.5f);
                        }
                        return;
                    }
                    long mm = left / 60;
                    long ss = left % 60;
                    mCountdown.setText(String.format("支付倒计时：%02d:%02d", mm, ss));
                    itemView.postDelayed(this, 1000);
                }
            };
            itemView.post(mTick);
        }
    }

    class SelfTradeReceiptVh extends SelfImageVh {
        TextView mCountdown;
        public SelfTradeReceiptVh(View itemView) {
            super(itemView);
            mCountdown = itemView.findViewById(R.id.trade_countdown);
        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            if (payload != null) return;
            if (mCountdown != null) {
                mCountdown.setText("收款码");
            }
        }
    }

    class TradeProofVh extends ImageVh {
        View mBtnOk;
        View mBtnNo;

        public TradeProofVh(View itemView) {
            super(itemView);
            mBtnOk = itemView.findViewById(R.id.btn_trade_ok);
            mBtnNo = itemView.findViewById(R.id.btn_trade_no);
        }

        @Override
        public void setData(final ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            if (payload != null) return;
            final ImMessageBean.ImageMsgBean ib = bean.getImageBean();
            final String tradeJson = ib != null ? ib.getExtraJson() : "";
            final JSONObject trade;
            try {
                trade = TextUtils.isEmpty(tradeJson) ? null : JSON.parseObject(tradeJson);
            } catch (Exception e) {
                return;
            }
            if (trade == null) return;
            // 交易闭环按钮：用于“对方发来的付款凭证”（该 VH 只会在 LEFT 侧使用）
            // 不强依赖 seller_uid，避免上游元数据缺失导致按钮不展示
            boolean showActions = !bean.isSelf();
            if (mBtnOk != null) {
                mBtnOk.setVisibility(showActions ? View.VISIBLE : View.GONE);
                mBtnOk.setOnClickListener(showActions ? new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!ClickUtil.canClick()) return;
                        if (mActionListener != null) {
                            mActionListener.onTradeSellerConfirmClick(tradeJson);
                        }
                    }
                } : null);
            }
            if (mBtnNo != null) {
                mBtnNo.setVisibility(showActions ? View.VISIBLE : View.GONE);
                mBtnNo.setOnClickListener(showActions ? new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!ClickUtil.canClick()) return;
                        if (mActionListener != null) {
                            mActionListener.onTradeSellerNotReceivedClick(tradeJson);
                        }
                    }
                } : null);
            }
        }
    }

    class SelfTradeProofVh extends SelfImageVh {
        TextView mLabel;
        public SelfTradeProofVh(View itemView) {
            super(itemView);
            mLabel = itemView.findViewById(R.id.trade_label);
        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            if (payload != null) return;
            if (mLabel != null) {
                mLabel.setText("付款凭证已提交");
            }
        }
    }

    class VoiceVh extends Vh {

        TextView mDuration;
        View mRedPoint;
        ChatVoiceLayout mChatVoiceLayout;

        public VoiceVh(View itemView) {
            super(itemView);
            mRedPoint = itemView.findViewById(R.id.red_point);
            mDuration = (TextView) itemView.findViewById(R.id.duration);
            mChatVoiceLayout = itemView.findViewById(R.id.voice);
            mChatVoiceLayout.setOnClickListener(mOnVoiceClickListener);
        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            ImMessageBean.SoundMsgBean soundMsgBean = bean.getSoundBean();
            if (soundMsgBean == null) {
                return;
            }
            if (payload == null) {
                mDuration.setText(soundMsgBean.getDuration() + "s");
                mChatVoiceLayout.setTag(position);
                mChatVoiceLayout.setImMessageBean(bean);
                mChatVoiceLayout.setDuration(soundMsgBean.getDuration());
            }
            if (soundMsgBean.isRead()) {
                if (mRedPoint.getVisibility() == View.VISIBLE) {
                    mRedPoint.setVisibility(View.INVISIBLE);
                }
            } else {
                if (mRedPoint.getVisibility() != View.VISIBLE) {
                    mRedPoint.setVisibility(View.VISIBLE);
                }
            }
        }
    }

    class SelfVoiceVh extends Vh {

        TextView mDuration;
        ChatVoiceLayout mChatVoiceLayout;
        View mFailIcon;
        View mLoading;
        View mBubble;

        public SelfVoiceVh(View itemView) {
            super(itemView);
            mDuration = (TextView) itemView.findViewById(R.id.duration);
            mChatVoiceLayout = itemView.findViewById(R.id.voice);
            mChatVoiceLayout.setOnClickListener(mOnVoiceClickListener);
            mFailIcon = itemView.findViewById(R.id.icon_fail);
            mLoading = itemView.findViewById(R.id.loading);
            mBubble = itemView.findViewById(R.id.bubbleLayout);
            mBubble.setOnLongClickListener(mOnLongClickListener);
            mChatVoiceLayout.setOnLongClickListener(mOnLongClickListener);
        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            ImMessageBean.SoundMsgBean soundMsgBean = bean.getSoundBean();
            if (soundMsgBean == null) {
                return;
            }
            if (payload == null) {
                mBubble.setTag(R.id.btn_copy, bean);
                mDuration.setText(soundMsgBean.getDuration() + "s");
                mChatVoiceLayout.setTag(position);
                mChatVoiceLayout.setTag(R.id.btn_copy, bean);
                mChatVoiceLayout.setImMessageBean(bean);
                mChatVoiceLayout.setDuration(soundMsgBean.getDuration());
            }
            if (bean.getStatus() == ImMessageBean.STATUS_SEND_ING) {
                if (mLoading.getVisibility() != View.VISIBLE) {
                    mLoading.setVisibility(View.VISIBLE);
                }
            } else {
                if (mLoading.getVisibility() == View.VISIBLE) {
                    mLoading.setVisibility(View.INVISIBLE);
                }
            }
            if (bean.getStatus() == ImMessageBean.STATUS_SEND_FAIL) {
                if (mFailIcon.getVisibility() != View.VISIBLE) {
                    mFailIcon.setVisibility(View.VISIBLE);
                }
            } else {
                if (mFailIcon.getVisibility() == View.VISIBLE) {
                    mFailIcon.setVisibility(View.INVISIBLE);
                }
            }
        }
    }


    class LocationVh extends Vh {

        TextView mTitle;
        TextView mAddress;
        ImageView mMap;
        View mGroup;


        public LocationVh(View itemView) {
            super(itemView);
            mTitle = (TextView) itemView.findViewById(R.id.title);
            mAddress = (TextView) itemView.findViewById(R.id.address);
            mMap = (ImageView) itemView.findViewById(R.id.map);
            mGroup = itemView.findViewById(R.id.group);
            mGroup.setOnClickListener(mLocationClickListener);
        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            if (payload == null) {
                ImMessageBean.LocationMsgBean locationBean = bean.getLocationBean();
                mGroup.setTag(R.id.btn_location, locationBean);
                if (locationBean == null) {
                    return;
                }
                try {
                    JSONObject obj = JSON.parseObject(locationBean.getAddress());
                    mTitle.setText(obj.getString("name"));
                    mAddress.setText(obj.getString("info"));
                } catch (Exception e) {
                    mTitle.setText("");
                    mAddress.setText("");
                }
                int zoom = 16;
                double lat = locationBean.getLat();
                double lng = locationBean.getLng();
                //腾讯地图生成静态图接口
                String sign = MD5Util.getMD5("/ws/staticmap/v2/?center=" + lat + "," + lng + "&key=" + mTxMapAppKey + "&scale=2&size=200*120&zoom=" + zoom + mTxMapAppSecret);

                String staticMapUrl = "http://apis.map.qq.com/ws/staticmap/v2/?center=" + lat + "," + lng + "&size=200*120&scale=2&zoom=" + zoom + "&key=" + mTxMapAppKey + "&sig=" + sign;
                ImgLoader.display(mContext, staticMapUrl, mMap);
            }

        }
    }

    class SelfLocationVh extends LocationVh {

        View mFailIcon;
        View mLoading;


        public SelfLocationVh(View itemView) {
            super(itemView);
            mFailIcon = itemView.findViewById(R.id.icon_fail);
            mLoading = itemView.findViewById(R.id.loading);
            mGroup.setOnLongClickListener(mOnLongClickListener);

        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            mGroup.setTag(R.id.btn_copy, bean);
            if (bean.getStatus() == ImMessageBean.STATUS_SEND_ING) {
                if (mLoading.getVisibility() != View.VISIBLE) {
                    mLoading.setVisibility(View.VISIBLE);
                }
            } else {
                if (mLoading.getVisibility() == View.VISIBLE) {
                    mLoading.setVisibility(View.INVISIBLE);
                }
            }
            if (bean.getStatus() == ImMessageBean.STATUS_SEND_FAIL) {
                if (mFailIcon.getVisibility() != View.VISIBLE) {
                    mFailIcon.setVisibility(View.VISIBLE);
                }
            } else {
                if (mFailIcon.getVisibility() == View.VISIBLE) {
                    mFailIcon.setVisibility(View.INVISIBLE);
                }
            }

        }
    }


    class GoodsVh extends Vh {

        View mBtnGoods;
        ImageView mGoodsThumb;
        TextView mGoodsPrice;
        TextView mGoodsTitle;
        TextView mGoodsSaleNum;

        public GoodsVh(View itemView) {
            super(itemView);
            mBtnGoods = itemView.findViewById(R.id.btn_goods);
            mGoodsThumb = itemView.findViewById(R.id.goods_thumb);
            mGoodsPrice = itemView.findViewById(R.id.goods_price);
            mGoodsTitle = itemView.findViewById(R.id.goods_title);
            mGoodsSaleNum = itemView.findViewById(R.id.goods_sale_num);
            mBtnGoods.setOnClickListener(mGoodsClickListener);
        }

        @Override
        public void setData(ImMessageBean bean, int position, Object payload) {
            super.setData(bean, position, payload);
            if (payload == null) {
                ImMessageBean.GoodsMsgBean goodsBean = bean.getGoodsBean();
                if (goodsBean == null) {
                    return;
                }
                String goodsId = goodsBean.getGoodsId();
                if (!TextUtils.isEmpty(goodsId)) {
                    CommonHttpUtil.getGoodsInfo(goodsId, new HttpCallback() {
                        @Override
                        public void onSuccess(int code, String msg, String[] info) {
                            JSONObject obj = JSON.parseObject(info[0]);
                            JSONObject goodsInfo = obj.getJSONObject("goods_info");
                            mBtnGoods.setTag(R.string.a_001, goodsInfo.getString("id"));
                            mBtnGoods.setTag(R.string.a_002, goodsInfo.getString("type"));
                            List<String> thumbs = JSON.parseArray(goodsInfo.getString("thumbs_format"), String.class);
                            if (thumbs != null && thumbs.size() > 0) {
                                if (mGoodsThumb != null) {
                                    ImgLoader.display(mContext, thumbs.get(0), mGoodsThumb);
                                }
                            }
                            if (mGoodsTitle != null) {
                                mGoodsTitle.setText(goodsInfo.getString("name"));
                            }
                            JSONArray specArray = goodsInfo.getJSONArray("specs_format");
                            if (specArray != null && specArray.size() > 0) {
                                JSONObject specObj = specArray.getJSONObject(0);
                                if (mGoodsPrice != null) {
                                    mGoodsPrice.setText(specObj.getString("price"));
                                }
                            }
                            if (mGoodsSaleNum != null) {
                                mGoodsSaleNum.setText(String.format(WordUtil.getString(R.string.mall_114), goodsInfo.getString("sale_nums")));
                            }
                        }
                    });
                }
            }
        }
    }

    class PromptVh extends RecyclerView.ViewHolder {

        TextView mTextView;

        public PromptVh(@NonNull View itemView) {
            super(itemView);
            mTextView = (TextView) itemView;
        }

        void setData(ImMessageBean bean) {
            mTextView.setText(bean.isSelf() ? R.string.chat_msg_prompt_0 : R.string.chat_msg_prompt_1);
        }
    }


    public void setActionListener(ActionListener actionListener) {
        mActionListener = actionListener;
    }

    public interface ActionListener {
        void onImageClick(MyImageView imageView, int x, int y);

        void onVoiceStartPlay(File voiceFile);

        void onVoiceStopPlay();

        // ====== trade chat actions ======
        void onTradeBuyerPaidClick(String tradeJson);

        void onTradeSellerConfirmClick(String tradeJson);

        void onTradeSellerNotReceivedClick(String tradeJson);

        void onTradeQuickSendReceipt(String orderId);
    }

    private static String extractOrderId(String text) {
        if (TextUtils.isEmpty(text)) return "";
        try {
            Matcher m = PATTERN_ORDER_ID.matcher(text);
            if (m.find()) {
                return m.group(1);
            }
        } catch (Exception ignore) {
        }
        return "";
    }

    /**
     * “发送收款码”是给卖家的快捷动作：只应该出现在“买家下单 / 待收款码”提示下，
     * 不应该出现在“已确认成交/已到账/已取消”等状态通知下。
     */
    private static boolean shouldShowQuickReceipt(String text) {
        if (TextUtils.isEmpty(text)) return false;
        // 正向：必须是下单/收款码提示类文案
        boolean isOrderTip =
                text.contains("请发送收款码")
                        || text.contains("请发送收款二维码")
                        || text.contains("收款二维码")
                        || (text.contains("下单") && (text.contains("收款码") || text.contains("收款二维码")));
        if (!isOrderTip) return false;
        // 负向：成交/取消/超时等通知不展示
        String[] deny = new String[]{
                "已确认成交", "已成交", "已完成", "已取消", "已超时", "已关闭", "已到账"
        };
        for (String d : deny) {
            if (!TextUtils.isEmpty(d) && text.contains(d)) return false;
        }
        return true;
    }

    public void release() {
        if (mAnimator != null) {
            mAnimator.cancel();
        }
        mActionListener = null;
        mOnImageClickListener = null;
        mOnVoiceClickListener = null;
    }

    public void clear() {
        if (mList != null) {
            mList.clear();
        }
        notifyDataSetChanged();
    }

    public void onPromptMessage(String msgId) {
        if (mList == null || mList.size() == 0) {
            return;
        }
        for (int i = 0, size = mList.size(); i < size; i++) {
            ImMessageBean bean = mList.get(i);
            if (bean.getMsgId().equals(msgId)) {
                onPromptVoiceMessage(bean);
                bean.setRevoked(true);
                notifyItemChanged(i);
                break;
            }
        }
    }


    /**
     * 撤回语音消息的时候要停止播放语音
     */
    private void onPromptVoiceMessage(ImMessageBean bean) {
        if (bean.getType() == ImMessageBean.TYPE_SOUND) {
            if (mChatVoiceLayout != null) {
                if (mChatVoiceLayout.getImMessageBean() == bean) {//同一个消息对象
                    mChatVoiceLayout.cancelAnim();
                    if (mRecyclerView != null) {
                        mRecyclerView.setLayoutFrozen(false);
                    }
                    mChatVoiceLayout = null;
                    if (mActionListener != null) {
                        mActionListener.onVoiceStopPlay();
                    }
                }
            }
        }
    }

}
