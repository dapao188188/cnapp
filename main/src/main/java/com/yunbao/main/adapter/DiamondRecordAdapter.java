package com.yunbao.main.adapter;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.main.R;
import com.yunbao.main.bean.DiamondRecordBean;

import java.util.List;

public class DiamondRecordAdapter extends RefreshAdapter<DiamondRecordBean> {

    private final LayoutInflater mInflater;
    private final int mColorPlus;
    private final int mColorMinus;
    private final int mColorPrimary;
    private final int mColorSecondary;

    public DiamondRecordAdapter(Context context) {
        super(context);
        mInflater = LayoutInflater.from(context);
        mColorPlus = context.getResources().getColor(com.yunbao.common.R.color.cyber_dialog_accent);
        mColorMinus = context.getResources().getColor(com.yunbao.common.R.color.cyber_dialog_accent_purple);
        mColorPrimary = context.getResources().getColor(com.yunbao.common.R.color.cyber_dialog_text_primary);
        mColorSecondary = context.getResources().getColor(com.yunbao.common.R.color.cyber_dialog_text_secondary);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_diamond_record, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position, @NonNull List payloads) {
        Object payload = payloads.size() > 0 ? payloads.get(0) : null;
        ((Vh) vh).setData(mList.get(position), payload);
    }

    class Vh extends RecyclerView.ViewHolder {

        TextView mTitle;
        TextView mAmount;
        TextView mTime;
        TextView mBalance;

        Vh(View itemView) {
            super(itemView);
            mTitle = itemView.findViewById(R.id.title);
            mAmount = itemView.findViewById(R.id.amount);
            mTime = itemView.findViewById(R.id.time);
            mBalance = itemView.findViewById(R.id.balance);
        }

        void setData(DiamondRecordBean bean, Object payload) {
            if (payload == null) {
                String giftName = "";
                if (bean.getGiftInfo() != null && bean.getGiftInfo().getGiftName() != null) {
                    giftName = bean.getGiftInfo().getGiftName();
                }
                String toUser = "";
                if (bean.getUserInfo() != null && bean.getUserInfo().getUserNickname() != null) {
                    toUser = bean.getUserInfo().getUserNickname();
                }

                String title;
                if (bean.getType() == 1) {
                    // 收入：直接显示名称（服务端已按 action 映射）
                    title = giftName;
                } else {
                    // 消费：尽量做成“礼物 x 数量 → 对方”这种中性描述（多语言也不突兀）
                    if (bean.getGiftcount() > 0 && !TextUtils.isEmpty(toUser)) {
                        title = StringUtil.contact(giftName, " x", String.valueOf(bean.getGiftcount()), "  →  ", toUser);
                    } else {
                        title = giftName;
                    }
                }
                mTitle.setText(title);
                mTitle.setTextColor(mColorPrimary);

                String amountStr = (bean.getType() == 1 ? "+" : "-") + bean.getTotalcoin();
                mAmount.setText(amountStr);
                mAmount.setTextColor(bean.getType() == 1 ? mColorPlus : mColorMinus);

                mTime.setText(bean.getAddtime());
                mTime.setTextColor(mColorSecondary);

                String coinName = CommonAppConfig.getInstance().getCoinName();
                String prefix = WordUtil.getString(com.yunbao.common.R.string.diamond_record_balance_prefix);
                String bal = bean.getBalance();
                if (TextUtils.isEmpty(bal)) {
                    bal = "0";
                }
                mBalance.setText(StringUtil.contact(prefix, bal, coinName));
                mBalance.setTextColor(mColorSecondary);
            }
        }
    }
}


