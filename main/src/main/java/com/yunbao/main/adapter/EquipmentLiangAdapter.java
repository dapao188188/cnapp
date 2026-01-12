package com.yunbao.main.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.main.R;
import com.yunbao.main.bean.EquipLiangBean;

import java.util.ArrayList;
import java.util.List;

public class EquipmentLiangAdapter extends RecyclerView.Adapter<EquipmentLiangAdapter.Vh> {

    public interface ActionListener {
        void onUseClick(int liangId, int currentState);
    }

    private final LayoutInflater mInflater;
    private final List<EquipLiangBean> mList;
    private ActionListener mActionListener;

    public EquipmentLiangAdapter(Context context) {
        mInflater = LayoutInflater.from(context);
        mList = new ArrayList<>();
    }

    public void setActionListener(ActionListener actionListener) {
        mActionListener = actionListener;
    }

    public void setList(List<EquipLiangBean> list) {
        mList.clear();
        if (list != null) {
            mList.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_equipment_liang, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh holder, int position) {
        holder.setData(mList.get(position));
    }

    @Override
    public int getItemCount() {
        return mList.size();
    }

    class Vh extends RecyclerView.ViewHolder {
        TextView id;
        TextView btn;
        EquipLiangBean bean;

        Vh(@NonNull View itemView) {
            super(itemView);
            id = itemView.findViewById(R.id.tv_id);
            btn = itemView.findViewById(R.id.btn_use);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (bean == null || mActionListener == null) return;
                    mActionListener.onUseClick(bean.getId(), bean.getState());
                }
            });
        }

        void setData(EquipLiangBean b) {
            bean = b;
            id.setText(itemView.getContext().getString(R.string.equipment_liang_id_format, b.getName()));
            if (b.getState() == 1) {
                btn.setText(R.string.equipment_btn_uninstall);
                btn.setSelected(true);
            } else {
                btn.setText(R.string.equipment_btn_use);
                btn.setSelected(false);
            }
        }
    }
}


