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
import com.yunbao.main.bean.VotesRecordBean;
import java.util.List;

public class VotesRecordAdapter extends RefreshAdapter<VotesRecordBean> {

    private final LayoutInflater mInflater;
    private final int mColorPlus;
    private final int mColorMinus;
    private final int mColorPrimary;
    private final int mColorSecondary;

    public VotesRecordAdapter(Context context) {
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

        void setData(VotesRecordBean bean, Object payload) {
            if (payload != null) {
                return;
            }
            String giftName = "";
            if (bean.getGiftInfo() != null && bean.getGiftInfo().getGiftName() != null) {
                giftName = bean.getGiftInfo().getGiftName();
            }
            String fromUser = "";
            if (bean.getUserInfo() != null && bean.getUserInfo().getUserNickname() != null) {
                fromUser = bean.getUserInfo().getUserNickname();
            }
            String title;
            // 收入：← 来源用户；支出：→ 对方/用途（当前服务端主要是收入，先按 type 做方向区分）
            String arrow = bean.getType() == 0 ? "  →  " : "  ←  ";
            if (TextUtils.isEmpty(fromUser)) {
                fromUser = WordUtil.getString(com.yunbao.common.R.string.system);
            }
            if (bean.getNums() > 0 && !TextUtils.isEmpty(fromUser)) {
                title = StringUtil.contact(giftName, " x", String.valueOf(bean.getNums()), arrow, fromUser);
            } else if (!TextUtils.isEmpty(fromUser)) {
                title = StringUtil.contact(giftName, arrow, fromUser);
            } else {
                title = giftName;
            }
            mTitle.setText(title);
            mTitle.setTextColor(mColorPrimary);

            String v = bean.getVotes();
            if (TextUtils.isEmpty(v)) {
                v = "0";
            }
            String amountStr = (bean.getType() == 1 ? "+" : "-") + v;
            mAmount.setText(amountStr);
            mAmount.setTextColor(bean.getType() == 1 ? mColorPlus : mColorMinus);

            mTime.setText(bean.getAddtime());
            mTime.setTextColor(mColorSecondary);

            String votesName = CommonAppConfig.getInstance().getVotesName();
            String prefix = WordUtil.getString(com.yunbao.common.R.string.diamond_record_balance_prefix);
            String bal = bean.getBalance();
            if (TextUtils.isEmpty(bal)) {
                bal = "0";
            }
            mBalance.setText(StringUtil.contact(prefix, bal, votesName));
            mBalance.setTextColor(mColorSecondary);
        }
    }
}


