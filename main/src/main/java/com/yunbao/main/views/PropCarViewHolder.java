package com.yunbao.main.views;

import android.app.Dialog;
import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.http.StringHttpCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.main.R;
import com.yunbao.main.adapter.PropCarAdapter;
import com.yunbao.main.bean.PropCarItemBean;
import com.yunbao.main.bean.PropMallIndexData;
import com.yunbao.main.http.PropMallHttpUtil;
import com.yunbao.main.utils.PropMallDataRepo;

public class PropCarViewHolder extends AbsCommonViewHolder {

    private TextView mTvBalance;
    private RecyclerView mRv;
    private PropCarAdapter mAdapter;
    private PropMallIndexData mData;

    public PropCarViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_prop_car;
    }

    @Override
    public void init() {
        mTvBalance = findViewById(R.id.tv_balance);
        mRv = findViewById(R.id.rv_car);
        mRv.setLayoutManager(new GridLayoutManager(mContext, 2));
        mAdapter = new PropCarAdapter(LayoutInflater.from(mContext));
        mRv.setAdapter(mAdapter);
        mAdapter.setOnItemClickListener(new PropCarAdapter.OnItemClickListener() {
            @Override
            public void onClick(PropCarItemBean bean) {
                onBuy(bean);
            }
        });
    }

    @Override
    public void loadData() {
        if (!isFirstLoadData()) return;
        PropMallDataRepo.load(new PropMallDataRepo.Callback() {
            @Override
            public void onResult(PropMallIndexData data) {
                mData = data;
                bindData();
            }
        });
    }

    private void bindData() {
        if (mData == null) return;
        String coinName = mData.nameCoin == null ? "" : mData.nameCoin;
        String scoreName = mData.nameScore == null ? "" : mData.nameScore;
        mTvBalance.setText(mContext.getString(R.string.prop_balance_format, mData.userCoin, coinName, mData.userScore, scoreName));
        mAdapter.setNames(coinName, scoreName);
        mAdapter.setList(mData.carList);
    }

    private void onBuy(final PropCarItemBean bean) {
        if (mData == null || bean == null) return;
        final String coinName = mData.nameCoin == null ? "余额" : mData.nameCoin;
        final String scoreName = mData.nameScore == null ? "积分" : mData.nameScore;
        DialogUitl.showStringArrayDialog(mContext, new String[]{coinName, scoreName}, new DialogUitl.StringArrayDialogCallback() {
            @Override
            public void onItemClick(String text, int position) {
                final int type = (text != null && text.equals(scoreName)) ? 1 : 0;
                confirmBuy(bean, type);
            }
        });
    }

    private void confirmBuy(final PropCarItemBean bean, final int type) {
        String title = mContext.getString(R.string.prop_confirm_buy_car_title);
        String content = mContext.getString(R.string.prop_confirm_buy_car_content, bean.getName());
        new DialogUitl.Builder(mContext)
                .setTitle(title)
                .setContent(content)
                .setCancelable(true)
                .setBackgroundDimEnabled(true)
                .setClickCallback(new DialogUitl.SimpleCallback() {
                    @Override
                    public void onConfirmClick(Dialog dialog, String content) {
                        doBuy(bean, type);
                    }
                })
                .build()
                .show();
    }

    private void doBuy(final PropCarItemBean bean, int type) {
        PropMallHttpUtil.buyCar(bean.getId(), type, new StringHttpCallback() {
            @Override
            public void onSuccess(String responseStr) {
                try {
                    JSONObject root = JSON.parseObject(responseStr);
                    int code = root.getIntValue("code");
                    String msg = root.getString("msg");
                    if (code == 0) {
                        JSONObject info = root.getJSONObject("info");
                        if (info != null && mData != null) {
                            mData.userCoin = info.getLongValue("coin");
                            mData.userScore = info.getLongValue("score");
                            bindData();
                        }
                    }
                    if (!TextUtils.isEmpty(msg)) {
                        ToastUtil.show(msg);
                    }
                } catch (Exception e) {
                    ToastUtil.show(com.yunbao.common.R.string.load_failure);
                }
            }
        });
    }
}


