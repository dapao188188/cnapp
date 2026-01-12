package com.yunbao.main.views;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.http.StringHttpCallback;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.main.R;
import com.yunbao.main.activity.PropMallActivity;
import com.yunbao.main.adapter.EquipmentCarAdapter;
import com.yunbao.main.adapter.EquipmentLiangAdapter;
import com.yunbao.main.bean.EquipmentIndexData;
import com.yunbao.main.http.EquipmentHttpUtil;
import com.yunbao.main.utils.EquipmentDataRepo;

public class EquipmentTabViewHolder extends AbsCommonViewHolder {

    private final boolean mCarTab;
    private RecyclerView mRecyclerView;
    private View mEmptyCard;
    private TextView mEmptyTitle;
    private TextView mEmptyDesc;
    private View mEmptyBtn;

    private EquipmentLiangAdapter mLiangAdapter;
    private EquipmentCarAdapter mCarAdapter;

    public EquipmentTabViewHolder(Context context, ViewGroup parentView, boolean carTab) {
        super(context, parentView, carTab);
        mCarTab = carTab;
    }

    @Override
    protected void processArguments(Object... args) {
        // no-op
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_equipment_tab;
    }

    @Override
    public void init() {
        mRecyclerView = findViewById(R.id.recyclerView);
        mEmptyCard = findViewById(R.id.empty_card);
        mEmptyTitle = findViewById(R.id.empty_title);
        mEmptyDesc = findViewById(R.id.empty_desc);
        mEmptyBtn = findViewById(R.id.empty_btn);

        mRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));

        if (mCarTab) {
            mEmptyTitle.setText(R.string.equipment_empty_car_title);
        } else {
            mEmptyTitle.setText(R.string.equipment_empty_liang_title);
        }
        mEmptyDesc.setText(R.string.equipment_empty_desc);
        mEmptyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mContext.startActivity(new Intent(mContext, PropMallActivity.class));
            }
        });
    }

    @Override
    public void loadData() {
        if (!isFirstLoadData()) return;
        refresh();
    }

    private void refresh() {
        EquipmentDataRepo.load(new EquipmentDataRepo.Callback() {
            @Override
            public void onResult(EquipmentIndexData data) {
                bind(data);
            }
        });
    }

    private void bind(EquipmentIndexData data) {
        if (data == null) {
            showEmpty(true);
            return;
        }
        if (mCarTab) {
            if (mCarAdapter == null) {
                mCarAdapter = new EquipmentCarAdapter(mContext);
                mCarAdapter.setActionListener(new EquipmentCarAdapter.ActionListener() {
                    @Override
                    public void onUseClick(int carId, int currentStatus) {
                        doSetCar(carId, currentStatus);
                    }
                });
                mRecyclerView.setAdapter(mCarAdapter);
            }
            mCarAdapter.setList(data.getCar_list());
            showEmpty(mCarAdapter.getItemCount() <= 0);
        } else {
            if (mLiangAdapter == null) {
                mLiangAdapter = new EquipmentLiangAdapter(mContext);
                mLiangAdapter.setActionListener(new EquipmentLiangAdapter.ActionListener() {
                    @Override
                    public void onUseClick(int liangId, int currentState) {
                        doSetLiang(liangId, currentState);
                    }
                });
                mRecyclerView.setAdapter(mLiangAdapter);
            }
            mLiangAdapter.setList(data.getLiang_list());
            showEmpty(mLiangAdapter.getItemCount() <= 0);
        }
    }

    private void showEmpty(boolean show) {
        if (mEmptyCard != null) mEmptyCard.setVisibility(show ? View.VISIBLE : View.GONE);
        if (mRecyclerView != null) mRecyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void doSetLiang(int liangId, int currentState) {
        EquipmentHttpUtil.setLiang(liangId, currentState, new StringHttpCallback() {
            @Override
            public void onSuccess(String responseStr) {
                handleActionSuccess(responseStr);
            }

            @Override
            public void onError(Throwable e) {
                ToastUtil.show(com.yunbao.common.R.string.load_failure);
            }
        });
    }

    private void doSetCar(int carId, int currentStatus) {
        EquipmentHttpUtil.setCar(carId, currentStatus, new StringHttpCallback() {
            @Override
            public void onSuccess(String responseStr) {
                handleActionSuccess(responseStr);
            }

            @Override
            public void onError(Throwable e) {
                ToastUtil.show(com.yunbao.common.R.string.load_failure);
            }
        });
    }

    private void handleActionSuccess(String raw) {
        try {
            JSONObject obj = JSON.parseObject(raw);
            int code = obj.getIntValue("code");
            String msg = obj.getString("msg");
            if (code == 0) {
                if (msg != null) ToastUtil.show(msg);
                EquipmentDataRepo.clear();
                refresh();
            } else {
                if (msg != null) {
                    ToastUtil.show(msg);
                }
            }
        } catch (Exception e) {
            ToastUtil.show(com.yunbao.common.R.string.load_failure);
        }
    }
}


