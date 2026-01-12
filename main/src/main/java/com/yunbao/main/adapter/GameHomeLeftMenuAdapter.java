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
 * 游戏首页：左侧一级菜单（玩法 gameType）
 */
public class GameHomeLeftMenuAdapter extends RefreshAdapter<GameHomeCategoryAdapter.CategoryItem> {

    public interface OnMenuClickListener {
        void onClick(GameHomeCategoryAdapter.CategoryItem item, int position);
    }

    private String mSelectedCode;
    private OnMenuClickListener mListener;

    private final View.OnClickListener mOnClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            if (!canClick()) return;
            int pos = (int) v.getTag();
            if (pos < 0 || pos >= mList.size()) return;
            GameHomeCategoryAdapter.CategoryItem it = mList.get(pos);
            if (it == null || TextUtils.isEmpty(it.code)) return;
            mSelectedCode = it.code;
            notifyDataSetChanged();
            if (mListener != null) {
                mListener.onClick(it, pos);
            }
        }
    };

    public GameHomeLeftMenuAdapter(Context context, List<GameHomeCategoryAdapter.CategoryItem> list) {
        super(context, list);
    }

    public void setSelectedCode(String code) {
        mSelectedCode = code;
    }

    public void setOnMenuClickListener(OnMenuClickListener l) {
        mListener = l;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_game_left_menu, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {
        ((Vh) vh).setData(mList.get(position), position);
    }

    class Vh extends RecyclerView.ViewHolder {
        TextView title;

        public Vh(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tv_left_menu_title);
            itemView.setOnClickListener(mOnClick);
        }

        void setData(GameHomeCategoryAdapter.CategoryItem item, int position) {
            itemView.setTag(position);
            if (item == null) return;
            title.setText(item.label);
            boolean selected = !TextUtils.isEmpty(mSelectedCode) && TextUtils.equals(item.code, mSelectedCode);
            itemView.setBackgroundResource(selected ? R.drawable.bg_game_left_menu_selected : R.drawable.bg_game_left_menu_normal);
            title.setTextColor(ContextCompat.getColor(mContext, selected ? R.color.white : R.color.cyber_dialog_text_primary));
        }
    }
}


