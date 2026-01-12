package com.yunbao.main.adapter;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.common.glide.ImgLoader;
import com.yunbao.main.R;
import com.yunbao.main.bean.EquipCarInfoBean;
import com.yunbao.main.bean.EquipCarUserBean;

import java.util.ArrayList;
import java.util.List;

public class EquipmentCarAdapter extends RecyclerView.Adapter<EquipmentCarAdapter.Vh> {

    public interface ActionListener {
        void onUseClick(int carId, int currentStatus);
    }

    private final LayoutInflater mInflater;
    private final List<EquipCarUserBean> mList;
    private ActionListener mActionListener;

    public EquipmentCarAdapter(Context context) {
        mInflater = LayoutInflater.from(context);
        mList = new ArrayList<>();
    }

    public void setActionListener(ActionListener actionListener) {
        mActionListener = actionListener;
    }

    public void setList(List<EquipCarUserBean> list) {
        mList.clear();
        if (list != null) {
            mList.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_equipment_car, parent, false));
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
        ImageView thumb;
        TextView name;
        TextView expire;
        TextView btn;
        EquipCarUserBean bean;

        Vh(@NonNull View itemView) {
            super(itemView);
            thumb = itemView.findViewById(R.id.thumb);
            name = itemView.findViewById(R.id.tv_name);
            expire = itemView.findViewById(R.id.tv_expire);
            btn = itemView.findViewById(R.id.btn_use);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (bean == null || mActionListener == null) return;
                    mActionListener.onUseClick(bean.getCarid(), bean.getStatus());
                }
            });
        }

        void setData(EquipCarUserBean b) {
            bean = b;
            EquipCarInfoBean info = b.getCarinfo();
            if (info != null) {
                name.setText(info.getName());
                if (!TextUtils.isEmpty(info.getThumb())) {
                    ImgLoader.display(itemView.getContext(), info.getThumb(), thumb);
                } else {
                    thumb.setImageDrawable(null);
                }
            } else {
                name.setText("");
                thumb.setImageDrawable(null);
            }
            expire.setText(itemView.getContext().getString(com.yunbao.common.R.string.a_114, b.getEndtime_date()));
            if (b.getStatus() == 1) {
                btn.setText(R.string.equipment_btn_uninstall);
                btn.setSelected(true);
            } else {
                btn.setText(R.string.equipment_btn_use);
                btn.setSelected(false);
            }
        }
    }
}


