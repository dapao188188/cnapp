package com.yunbao.main.views;

import android.app.Dialog;
import android.content.Context;
import android.view.View;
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
import com.yunbao.main.adapter.PropVipAdapter;
import com.yunbao.main.bean.PropMallIndexData;
import com.yunbao.main.bean.PropVipItemBean;
import com.yunbao.main.http.PropMallHttpUtil;
import com.yunbao.main.utils.PropMallDataRepo;

public class PropVipViewHolder extends AbsCommonViewHolder implements View.OnClickListener {

    private TextView mTvBalance;
    private TextView mTvVipEnd;
    private RecyclerView mRv;
    private TextView mBtnBuy;
    private PropVipAdapter mAdapter;

    private PropMallIndexData mData;

    public PropVipViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_prop_vip;
    }

    @Override
    public void init() {
        mTvBalance = findViewById(R.id.tv_balance);
        mTvVipEnd = findViewById(R.id.tv_vip_endtime);
        mRv = findViewById(R.id.rv_vip);
        mBtnBuy = findViewById(R.id.btn_vip_buy);
        mBtnBuy.setOnClickListener(this);

        mRv.setLayoutManager(new GridLayoutManager(mContext, 2));
        mAdapter = new PropVipAdapter(mContext);
        mRv.setAdapter(mAdapter);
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
        if (mData == null) {
            return;
        }
        String coinName = mData.nameCoin == null ? "" : mData.nameCoin;
        String scoreName = mData.nameScore == null ? "" : mData.nameScore;
        mTvBalance.setText(mContext.getString(R.string.prop_balance_format, mData.userCoin, coinName, mData.userScore, scoreName));

        String end = mData.vipEndTimeText;
        if (end == null || end.length() == 0) {
            mTvVipEnd.setText(R.string.prop_vip_not_open);
        } else {
            mTvVipEnd.setText(mContext.getString(R.string.prop_vip_endtime_format, end));
        }

        if (mData.vipTxt != null && mData.vipTxt.length() > 0) {
            mBtnBuy.setText(mData.vipTxt);
        } else {
            mBtnBuy.setText(R.string.prop_open_vip);
        }

        mAdapter.setNames(coinName, scoreName);
        mAdapter.setList(mData.vipList);
    }

    @Override
    public void onClick(View v) {
        if (v.getId() == R.id.btn_vip_buy) {
            onBuyPressed();
        }
    }

    private void onBuyPressed() {
        if (mData == null) return;
        final PropVipItemBean selected = mAdapter.getSelected();
        if (selected == null) return;

        final String coinName = mData.nameCoin == null ? "余额" : mData.nameCoin;
        final String scoreName = mData.nameScore == null ? "积分" : mData.nameScore;
        DialogUitl.showStringArrayDialog(mContext, new String[]{coinName, scoreName}, new DialogUitl.StringArrayDialogCallback() {
            @Override
            public void onItemClick(String text, int position) {
                final int type = (text != null && text.equals(scoreName)) ? 1 : 0;
                confirmBuyVip(selected, type);
            }
        });
    }

    private void confirmBuyVip(final PropVipItemBean vip, final int type) {
        String title = mContext.getString(R.string.prop_confirm_buy_vip_title);
        String content = mContext.getString(R.string.prop_confirm_buy_vip_content, vip.getLength());
        new DialogUitl.Builder(mContext)
                .setTitle(title)
                .setContent(content)
                .setCancelable(true)
                .setBackgroundDimEnabled(true)
                .setClickCallback(new DialogUitl.SimpleCallback() {
                    @Override
                    public void onConfirmClick(Dialog dialog, String content) {
                        doBuyVip(vip, type);
                    }
                })
                .build()
                .show();
    }

    private void doBuyVip(final PropVipItemBean vip, int type) {
        PropMallHttpUtil.buyVip(vip.getId(), type, new StringHttpCallback() {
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
                            String end = info.getString("endtime");
                            mData.vipEndTimeText = end;
                            // 购买成功后默认变为续费按钮文案（与H5一致）
                            mData.vipTxt = mContext.getString(com.yunbao.common.R.string.a_113);
                            bindData();
                        }
                    }
                    ToastUtil.show(msg);
                } catch (Exception e) {
                    ToastUtil.show(com.yunbao.common.R.string.load_failure);
                }
            }
        });
    }
}


