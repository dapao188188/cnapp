package com.yunbao.main.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.chad.library.adapter4.BaseQuickAdapter;
import com.chad.library.adapter4.viewholder.QuickViewHolder;

/**
 * 提现账户类型适配器
 */
public class AccountTypeAdapter extends BaseQuickAdapter<String, QuickViewHolder> {

    @Override
    protected void onBindViewHolder(@NonNull QuickViewHolder viewHolder, int i, @Nullable String content) {
        viewHolder.setText(android.R.id.text1,content);
        viewHolder.<TextView>getView(android.R.id.text1).setTextColor(Color.WHITE);
    }

    @NonNull
    @Override
    protected QuickViewHolder onCreateViewHolder(@NonNull Context context, @NonNull ViewGroup viewGroup, int i) {
        return new QuickViewHolder(android.R.layout.simple_list_item_1, viewGroup);
    }

}
