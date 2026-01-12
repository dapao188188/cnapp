package com.yunbao.main.adapter;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.main.R;

import java.util.List;

/**
 * 游戏首页：分类 chips（OneAPI categoryCode）
 */
public class GameHomeCategoryAdapter extends RefreshAdapter<GameHomeCategoryAdapter.CategoryItem> {

    public static class CategoryItem {
        public final String code;
        public final String label;

        public CategoryItem(String code, String label) {
            this.code = code;
            this.label = label;
        }
    }

    public interface OnCategoryClickListener {
        void onClick(CategoryItem item, int position);
    }

    private String mSelectedCode;
    private OnCategoryClickListener mListener;
    private final View.OnClickListener mOnClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            if (!canClick()) return;
            int pos = (int) v.getTag();
            if (pos < 0 || pos >= mList.size()) return;
            CategoryItem it = mList.get(pos);
            if (it == null) return;
            mSelectedCode = it.code;
            notifyDataSetChanged();
            if (mListener != null) {
                mListener.onClick(it, pos);
            }
        }
    };

    public GameHomeCategoryAdapter(Context context, List<CategoryItem> list) {
        super(context, list);
    }

    public void setOnItemClickListener(OnCategoryClickListener l) {
        mListener = l;
    }

    public void setSelectedCode(String code) {
        mSelectedCode = code;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_game_home_category_chip, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position), position);
    }

    class Vh extends RecyclerView.ViewHolder {
        TextView mText;

        public Vh(@NonNull View itemView) {
            super(itemView);
            mText = itemView.findViewById(R.id.tv_chip);
            itemView.setOnClickListener(mOnClick);
        }

        void setData(CategoryItem item, int position) {
            itemView.setTag(position);
            if (item == null) return;
            boolean selected = !TextUtils.isEmpty(mSelectedCode) && TextUtils.equals(item.code, mSelectedCode);
            mText.setText(item.label);
            mText.setBackgroundResource(selected ? R.drawable.bg_game_chip_selected : R.drawable.bg_game_chip_normal);
            mText.setTextColor(ContextCompat.getColor(mContext, selected ? R.color.nav_text_checked : R.color.cyber_dialog_text_secondary));
        }
    }
}


