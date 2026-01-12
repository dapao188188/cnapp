package com.yunbao.main.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.common.Constants;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.interfaces.OnItemClickListener2;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.main.R;
import com.yunbao.main.bean.IncomeBean;
import com.yunbao.main.bean.IncomeSummaryBean;

/**
 * 收益汇总适配器
 */
public class IncomeSummaryAdapter extends RefreshAdapter<IncomeSummaryBean> {

    public IncomeSummaryAdapter(Context context) {
        super(context);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.adpter_item_cloud_ticket_income, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ((IncomeSummaryAdapter.Vh) holder).setData(mList.get(position), position);
    }

    class Vh extends RecyclerView.ViewHolder {

        ImageView mIvQuestion;
        TextView mTvTitle;
        TextView mTvNumber;

        public Vh(View itemView) {
            super(itemView);
            mIvQuestion = itemView.findViewById(R.id.iv_question);
            mTvTitle = itemView.findViewById(R.id.tv_title);
            mTvNumber = itemView.findViewById(R.id.tv_number);
        }

        @SuppressLint("SetTextI18n")
        void setData(IncomeSummaryBean bean, int position) {
            if (bean.getType() == Constants.INCOME_CLOUD_TICKET) {
                if (position == 0) {
                    mTvTitle.setText(WordUtil.getString(R.string.total_exchange_diamonds));
                    mTvNumber.setText(bean.getTotalCoin());
                } else {
                    mTvTitle.setText(WordUtil.getString(R.string.total_exchange_cloud_tickets));
                    mTvNumber.setText(bean.getTotalVotes());
                }
            } else {
                if (position == 0) {
                    mTvTitle.setText(WordUtil.getString(R.string.total_commission));
                    mTvNumber.setText(bean.getTotalCoin());
                } else if (position == 1) {
                    mTvTitle.setText(WordUtil.getString(R.string.total_register_users));
                    mTvNumber.setText(bean.getTotalRegisterNumber());
                } else {
                    mTvTitle.setText(WordUtil.getString(R.string.total_effective_register_users));
                    mTvNumber.setText(bean.getTotalUselessNumber());
                }
            }

            mIvQuestion.setVisibility(View.GONE);
        }

    }

}
