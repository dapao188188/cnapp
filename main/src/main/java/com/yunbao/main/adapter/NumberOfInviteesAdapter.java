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
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.interfaces.OnItemClickListener2;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.main.bean.IncomeBean;
import com.yunbao.main.R;

/**
 * Created by cxf on 2019/8/27.
 * 受邀用户适配器
 */
public class NumberOfInviteesAdapter extends RefreshAdapter<IncomeBean> {

    public NumberOfInviteesAdapter(Context context) {
        super(context);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.adapter_item_number_of_invitees, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position), position);
    }

    class Vh extends RecyclerView.ViewHolder implements View.OnClickListener, OnItemClickListener2<IncomeBean> {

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
        void setData(IncomeBean bean, int position) {
            mTvTitle.setText(bean.getQuestion());
            mTvNumber.setText((int) bean.getNumber() + "");
            mIvQuestion.setTag(mIvQuestion.getId(), position);
            mIvQuestion.setOnClickListener(this);
        }

        @Override
        public void onClick(View v) {
            int position = (int) v.getTag(v.getId());
            IncomeBean incomeBean = getList().get(position);
            onItemClick(v, incomeBean, position);
        }

        @Override
        public void onItemClick(View view, IncomeBean bean, int position) {
            showQuestionPopWindow(view, bean.getAnswer());
        }

        private void showQuestionPopWindow(View view, String answerContent) {
            TextView tvAnswer = new TextView(mContext);
            tvAnswer.setText(answerContent);
            tvAnswer.setGravity(Gravity.CENTER);
            tvAnswer.setTextSize(13);
            int padding = DpUtil.dp2px(3);
            tvAnswer.setPadding(padding, padding, padding, padding);
            final PopupWindow popupWindow = new PopupWindow(
                    tvAnswer,
                    DpUtil.dp2px(100),
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    true
            );
            popupWindow.setOutsideTouchable(true);
            popupWindow.setBackgroundDrawable(
                    ContextCompat.getDrawable(mContext, R.drawable.bg_popwindow_myincome_answer)
            );
            popupWindow.showAsDropDown(view);
        }
    }

}
