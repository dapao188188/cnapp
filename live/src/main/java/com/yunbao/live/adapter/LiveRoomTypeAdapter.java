package com.yunbao.live.adapter;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.ConfigBean;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.live.R;
import com.yunbao.live.bean.LiveRoomTypeBean;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by cxf on 2018/10/8.
 */

public class LiveRoomTypeAdapter extends RecyclerView.Adapter<LiveRoomTypeAdapter.Vh> {

    private List<LiveRoomTypeBean> mList;
    private LayoutInflater mInflater;
    private View.OnClickListener mOnClickListener;
    private OnItemClickListener<LiveRoomTypeBean> mOnItemClickListener;
    private int mCheckedColor;
    private int mUnCheckedColor;

    public LiveRoomTypeAdapter(Context context, int checkedId) {
        mCheckedColor = ContextCompat.getColor(context, R.color.global);
        mUnCheckedColor = 0xffffffff;
        mList = new ArrayList<>();
        ConfigBean configBean = CommonAppConfig.getInstance().getConfig();
        if (configBean != null) {
            String[][] liveType = configBean.getLiveType();
            if (liveType != null) {
                List<LiveRoomTypeBean> list = LiveRoomTypeBean.getLiveTypeList(liveType);
                if (list != null) {
                    mList.addAll(list);
                }
            }
        }
        // 兜底：有些后台配置可能未下发 liveType，导致无法选择“密码房”等类型
        ensureDefaultTypesIfNeeded(context);
        // 设置选中项
        for (LiveRoomTypeBean bean : mList) {
            if (bean.getId() == checkedId) {
                bean.setChecked(true);
                break;
            }
        }
        mInflater = LayoutInflater.from(context);
        mOnClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Object tag = v.getTag();
                if (tag != null) {
                    int position = (int) tag;
                    if (mOnItemClickListener != null) {
                        mOnItemClickListener.onItemClick(mList.get(position), position);
                    }
                }
            }
        };
    }

    private void ensureDefaultTypesIfNeeded(Context context) {
        boolean hasNormal = false;
        boolean hasPwd = false;
        boolean hasPay = false;
        boolean hasTime = false;
        for (LiveRoomTypeBean bean : mList) {
            if (bean == null) continue;
            int id = bean.getId();
            if (id == Constants.LIVE_TYPE_NORMAL) hasNormal = true;
            else if (id == Constants.LIVE_TYPE_PWD) hasPwd = true;
            else if (id == Constants.LIVE_TYPE_PAY) hasPay = true;
            else if (id == Constants.LIVE_TYPE_TIME) hasTime = true;
        }

        if (mList.isEmpty()) {
            // 配置为空：补齐完整四种类型
            mList.add(buildTypeBean(context, Constants.LIVE_TYPE_NORMAL));
            mList.add(buildTypeBean(context, Constants.LIVE_TYPE_PWD));
            mList.add(buildTypeBean(context, Constants.LIVE_TYPE_PAY));
            mList.add(buildTypeBean(context, Constants.LIVE_TYPE_TIME));
            return;
        }
        // 配置非空但缺关键项：至少补齐普通房 + 密码房，满足业务需求
        if (!hasNormal) {
            mList.add(0, buildTypeBean(context, Constants.LIVE_TYPE_NORMAL));
        }
        if (!hasPwd) {
            mList.add(buildTypeBean(context, Constants.LIVE_TYPE_PWD));
        }
        // 付费/计时不强制补（尊重后台配置），但如果缺图标/名称，buildTypeBean 会统一好
        if (hasPay || hasTime) {
            // no-op
        }
    }

    private LiveRoomTypeBean buildTypeBean(Context context, int typeId) {
        String name;
        int checkedIcon = 0;
        int unCheckedIcon = 0;
        switch (typeId) {
            case Constants.LIVE_TYPE_NORMAL:
                name = context.getString(R.string.main_live_type_normal);
                checkedIcon = R.mipmap.icon_live_type_normal_1;
                unCheckedIcon = R.mipmap.icon_live_type_normal_2;
                break;
            case Constants.LIVE_TYPE_PWD:
                name = context.getString(R.string.main_live_type_pwd);
                checkedIcon = R.mipmap.icon_live_type_pwd_1;
                unCheckedIcon = R.mipmap.icon_live_type_pwd_2;
                break;
            case Constants.LIVE_TYPE_PAY:
                name = context.getString(R.string.main_live_type_pay);
                checkedIcon = R.mipmap.icon_live_type_pay_1;
                unCheckedIcon = R.mipmap.icon_live_type_pay_2;
                break;
            case Constants.LIVE_TYPE_TIME:
                name = context.getString(R.string.main_live_type_time);
                checkedIcon = R.mipmap.icon_live_type_time_1;
                unCheckedIcon = R.mipmap.icon_live_type_time_2;
                break;
            default:
                name = context.getString(R.string.main_live_type_normal);
                checkedIcon = R.mipmap.icon_live_type_normal_1;
                unCheckedIcon = R.mipmap.icon_live_type_normal_2;
                break;
        }
        return new LiveRoomTypeBean(typeId, name, checkedIcon, unCheckedIcon);
    }

    public void setOnItemClickListener(OnItemClickListener<LiveRoomTypeBean> onItemClickListener) {
        mOnItemClickListener = onItemClickListener;
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_live_type, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh vh, int position) {
        vh.setData(mList.get(position), position);
    }

    @Override
    public int getItemCount() {
        return mList.size();
    }

    class Vh extends RecyclerView.ViewHolder {

        ImageView mIcon;
        TextView mName;

        public Vh(View itemView) {
            super(itemView);
            mIcon = (ImageView) itemView.findViewById(R.id.icon);
            mName = (TextView) itemView.findViewById(R.id.name);
            itemView.setOnClickListener(mOnClickListener);
        }

        void setData(LiveRoomTypeBean bean, int position) {
            itemView.setTag(position);
            mName.setText(bean.getName());
            if (bean.isChecked()) {
                mName.setTextColor(mCheckedColor);
                mIcon.setImageResource(bean.getCheckedIcon());
            } else {
                mName.setTextColor(mUnCheckedColor);
                mIcon.setImageResource(bean.getUnCheckedIcon());
            }
        }
    }
}
