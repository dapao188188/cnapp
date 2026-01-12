package com.yunbao.main.adapter;

import android.content.Context;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.chad.library.adapter4.BaseQuickAdapter;
import com.chad.library.adapter4.viewholder.QuickViewHolder;
import com.yunbao.main.R;
import com.yunbao.main.bean.CompanyBean;
import java.util.List;

/**
 * 企业列表适配器
 */
public class CompanyListAdapter extends BaseQuickAdapter<CompanyBean, QuickViewHolder> {

    public static final int UNSELECTED_ITEM = 10000;
    public static final int SELECTED_ITEM = 10001;

    private int mSelectedPosition = -1;

    @Override
    protected void onBindViewHolder(@NonNull QuickViewHolder viewHolder, int i, @Nullable CompanyBean item) {
        if (item != null) {
            TextView tvValue = viewHolder.getView(R.id.tv_value);
            tvValue.setText(item.getName());
        }
    }

    @Override
    protected void onBindViewHolder(@NonNull QuickViewHolder viewHolder, int position, @Nullable CompanyBean item, @NonNull List<?> payloads) {
        if (!payloads.isEmpty()) {
            Object object = payloads.get(0);
            if (object instanceof Integer) {
                switch ((int) object) {
                    case SELECTED_ITEM:
                        viewHolder.getView(R.id.tv_value).setSelected(true);
                        break;
                    default:
                        viewHolder.getView(R.id.tv_value).setSelected(false);
                        break;
                }
            }
        }
    }

    public void updateUI(int position) {
        if (mSelectedPosition != -1) {
            notifyItemChanged(mSelectedPosition, UNSELECTED_ITEM);
        }
        if (position != -1) {
            notifyItemChanged(position, SELECTED_ITEM);
        }
        mSelectedPosition = position;
    }

    public int getSelectedPosition() {
        return mSelectedPosition;
    }

    @NonNull
    @Override
    protected QuickViewHolder onCreateViewHolder(@NonNull Context context, @NonNull ViewGroup viewGroup, int i) {
         return new QuickViewHolder(R.layout.item_company_list, viewGroup);
    }

}
