package com.yunbao.live.adapter;

import android.content.Context;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.chad.library.adapter4.BaseQuickAdapter;
import com.chad.library.adapter4.viewholder.QuickViewHolder;
import com.yunbao.common.bean.SelectGiftNumBean;
import com.yunbao.live.R;

public class SelectGiftNumAdapter extends BaseQuickAdapter<SelectGiftNumBean, QuickViewHolder> {

    @Override
    protected void onBindViewHolder(@NonNull QuickViewHolder holder, int position, @Nullable SelectGiftNumBean selectGiftNumBean) {
        if (selectGiftNumBean.getNum() != -1) {
            holder.setText(R.id.tv, selectGiftNumBean.getNum() + "");
        }else {
            holder.setText(R.id.tv, "所有");
        }
        if (selectGiftNumBean.isSelecetd()){
            holder.setVisible(R.id.view_bg,true);
        }else {
            holder.setVisible(R.id.view_bg,false);
        }
    }

    @NonNull
    @Override
    protected QuickViewHolder onCreateViewHolder(@NonNull Context context, @NonNull ViewGroup viewGroup, int i) {

         return new QuickViewHolder(R.layout.item_select_gift_num, viewGroup);
    }

}
