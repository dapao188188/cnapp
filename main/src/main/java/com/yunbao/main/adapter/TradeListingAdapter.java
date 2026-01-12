package com.yunbao.main.adapter;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.main.R;
import com.yunbao.main.bean.TradeListingBean;
import com.yunbao.main.event.TradeCancelListingEvent;

import org.greenrobot.eventbus.EventBus;

/**
 * 交易大厅挂单列表
 */
public class TradeListingAdapter extends RefreshAdapter<TradeListingBean> {

    private View.OnClickListener mOnClickListener;
    private View.OnClickListener mOnCancelClickListener;
    private CancelClickListener mCancelClickListener;

    public interface CancelClickListener {
        void onCancelClick(TradeListingBean bean);
    }

    public void setCancelClickListener(CancelClickListener listener) {
        mCancelClickListener = listener;
    }

    public TradeListingAdapter(Context context) {
        super(context);
        mOnClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!canClick()) {
                    return;
                }
                Object tag = v.getTag();
                if (tag instanceof TradeListingBean) {
                    if (mOnItemClickListener != null) {
                        mOnItemClickListener.onItemClick((TradeListingBean) tag, 0);
                    }
                }
            }
        };

        mOnCancelClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Object tagObj = null;
                try {
                    tagObj = v.getTag();
                } catch (Exception ignore) {
                }
                if (!canClick()) {
                    return;
                }
                if (tagObj instanceof TradeListingBean) {
                    if (mCancelClickListener != null) {
                        mCancelClickListener.onCancelClick((TradeListingBean) tagObj);
                    } else {
                        // 兜底：用 EventBus 派发给 Activity 处理，避免“点了没反应”
                        try {
                            EventBus.getDefault().post(new TradeCancelListingEvent((TradeListingBean) tagObj));
                        } catch (Exception ignore) {
                        }
                    }
                }
            }
        };
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_trade_listing, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position));
    }

    class Vh extends RecyclerView.ViewHolder {

        ImageView mAvatar;
        TextView mName;
        TextView mTitle;
        TextView mPrice;
        TextView mType;
        TextView mBtnCancel;

        public Vh(View itemView) {
            super(itemView);
            mAvatar = itemView.findViewById(R.id.avatar);
            mName = itemView.findViewById(R.id.name);
            mTitle = itemView.findViewById(R.id.title);
            mPrice = itemView.findViewById(R.id.price);
            mType = itemView.findViewById(R.id.type);
            mBtnCancel = itemView.findViewById(R.id.btn_cancel_listing);
            itemView.setOnClickListener(mOnClickListener);
            if (mBtnCancel != null) {
                // 部分机型对 TextView 触控/焦点较苛刻，这里显式开启可点击，避免“点了没反应”
                mBtnCancel.setClickable(true);
                mBtnCancel.setFocusable(true);
                mBtnCancel.setOnClickListener(mOnCancelClickListener);
            }
        }

        void setData(TradeListingBean bean) {
            itemView.setTag(bean);
            if (bean == null) return;
            if (mName != null) {
                String n = bean.getSeller_name();
                if (TextUtils.isEmpty(n)) {
                    try {
                        n = com.yunbao.common.CommonAppConfig.getInstance().getUserBean().getUserNiceName();
                    } catch (Exception ignore) {
                    }
                }
                mName.setText(n);
            }
            if (mTitle != null) {
                String t = bean.getTitle();
                if (TextUtils.isEmpty(t)) {
                    // 兜底：我的挂单接口历史版本可能不返回 title，这里本地拼一个
                    String tp = bean.getType();
                    if ("votes".equals(tp)) {
                        String va = bean.getVotes_amount();
                        double vNum = 0;
                        try {
                            vNum = Double.parseDouble(String.valueOf(va));
                        } catch (Exception ignore) {
                        }
                        t = "云票 " + (long) Math.floor(vNum) + "（站外￥" + bean.getPrice() + "）";
                    } else if ("gift".equals(tp)) {
                        t = "礼物交易（站外￥" + bean.getPrice() + "）";
                    } else {
                    t = "交易";
                    }
                }
                // 我的挂单会带 status/reserved_until，这里把状态/倒计时拼到标题里（大厅挂单一般不带 status）
                String status = bean.getStatus();
                if (!TextUtils.isEmpty(status)) {
                    String st = mapStatus(status);
                    long now = System.currentTimeMillis() / 1000;
                    long reservedUntil = bean.getReserved_until();
                    long leftSec = reservedUntil > 0 ? (reservedUntil - now) : 0;
                    if (leftSec < 0) leftSec = 0;
                    String left = leftSec > 0 ? formatLeft(leftSec) : "";
                    if ("RESERVED".equalsIgnoreCase(status) && !TextUtils.isEmpty(left)) {
                        t = t + "  ·  " + st + " " + left;
                    } else {
                        t = t + "  ·  " + st;
                    }
                    // 我的挂单：补充买家/订单信息（便于卖家判断进行到哪一步）
                    if ("RESERVED".equalsIgnoreCase(status)) {
                        String buyerUid = bean.getReserved_by();
                        String oid = bean.getOrder_id();
                        if (!TextUtils.isEmpty(buyerUid) && !"0".equals(buyerUid)) {
                            t = t + "\n买家UID：" + buyerUid + (TextUtils.isEmpty(oid) || "0".equals(oid) ? "" : "  订单#" + oid);
                        }
                    }
                }
                mTitle.setText(t);
            }
            if (mPrice != null) {
                mPrice.setText("￥" + bean.getPrice());
            }
            if (mType != null) {
                String tp = bean.getType();
                if ("gift".equals(tp)) {
                    mType.setText("礼物");
                } else {
                    mType.setText("云票");
                }
                // 我的挂单：类型 pill 颜色弱化显示（避免和状态重复强提示）
                String status = bean.getStatus();
                if (!TextUtils.isEmpty(status)) {
                    int color = androidx.core.content.ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_text_secondary);
                    mType.setTextColor(color);
                } else {
                    int color = androidx.core.content.ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_accent);
                    mType.setTextColor(color);
                }
            }
            if (mAvatar != null) {
                String a = bean.getSeller_avatar();
                if (TextUtils.isEmpty(a)) {
                    try {
                        a = com.yunbao.common.CommonAppConfig.getInstance().getUserBean().getAvatarThumb();
                    } catch (Exception ignore) {
                    }
                }
                ImgLoader.displayAvatar(mContext, a, mAvatar);
            }

            // 我的挂单：显示“取消挂单”按钮（服务端只允许 status=LISTED 取消）
            if (mBtnCancel != null) {
                String status = bean.getStatus();
                boolean show = false;
                if (!TextUtils.isEmpty(status)) {
                    if ("LISTED".equalsIgnoreCase(status)) {
                        show = true;
                    } else if ("RESERVED".equalsIgnoreCase(status)) {
                        // 若已超时，允许卖家尝试取消（服务端会先释放占用再取消）
                        long until = bean.getReserved_until();
                        long now = System.currentTimeMillis() / 1000;
                        show = until > 0 && until <= now;
                    }
                }
                mBtnCancel.setTag(bean);
                mBtnCancel.setVisibility(show ? View.VISIBLE : View.GONE);
            }
        }

        private String mapStatus(String st) {
            if (TextUtils.isEmpty(st)) return "-";
            if ("LISTED".equalsIgnoreCase(st)) return "可交易";
            if ("RESERVED".equalsIgnoreCase(st)) {
                long until = 0;
                try {
                    TradeListingBean b = (TradeListingBean) itemView.getTag();
                    if (b != null) until = b.getReserved_until();
                } catch (Exception ignore) {
                }
                long now = System.currentTimeMillis() / 1000;
                if (until > 0 && until <= now) {
                    return "已超时（可取消）";
                }
                return "已被下单（待确认）";
            }
            if ("SOLD".equalsIgnoreCase(st)) return "已成交";
            if ("CANCELLED".equalsIgnoreCase(st)) return "已取消";
            if ("EXPIRED".equalsIgnoreCase(st)) return "已超时";
            if ("DISPUTE".equalsIgnoreCase(st)) return "纠纷中";
            return st;
        }

        private String formatLeft(long sec) {
            long m = sec / 60;
            long s = sec % 60;
            return String.format("%02d:%02d", m, s);
        }
    }
}


