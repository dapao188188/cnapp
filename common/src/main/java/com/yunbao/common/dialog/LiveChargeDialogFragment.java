package com.yunbao.common.dialog;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.bean.CoinBean;
import com.yunbao.common.bean.CoinPayBean;
import com.yunbao.common.custom.ItemDecoration;
import com.yunbao.common.event.ChargeTypeEvent;
import com.yunbao.common.http.CommonHttpConsts;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.pay.PayPresenter;
import com.yunbao.common.utils.KeyBoardUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.R;
import com.yunbao.common.adapter.ChatChargeCoinAdapter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by cxf on 2019/4/22.
 */

public class LiveChargeDialogFragment extends AbsDialogFragment implements View.OnClickListener, OnItemClickListener<CoinBean>, LiveChargePayDialogFragment.ActionListener {

    private RecyclerView mRecyclerView;
    private TextView mBtnCharge;
    private LinearLayout mLlCustomCoin;
    private LinearLayout mLlCustomCoin2;
    private EditText mEtRecharge;
    private TextView mTvRecharge;

    private boolean mIsPayPal;
    //钱兑换钻石比例
    private String mCashCoinRate;
    private List<CoinPayBean> mPayList;
    private ChatChargeCoinAdapter mAdapter;
    private CoinBean mCheckedCoinBean;
    private PayPresenter mPayPresenter;

    @Override
    protected int getLayoutId() {
        return R.layout.dialog_chat_charge;
    }

    @Override
    protected int getDialogStyle() {
        return R.style.dialog2;
    }

    @Override
    protected boolean canCancel() {
        return true;
    }

    @Override
    protected void setWindowAttributes(Window window) {
        window.setWindowAnimations(R.style.bottomToTopAnim);
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = Gravity.BOTTOM;
        window.setAttributes(params);
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        mRecyclerView = findViewById(R.id.recyclerView);
        mRecyclerView.setHasFixedSize(true);
        mRecyclerView.setLayoutManager(new GridLayoutManager(mContext, 3, GridLayoutManager.VERTICAL, false));
        ItemDecoration decoration = new ItemDecoration(mContext, 0x00000000, 5, 10);
        decoration.setOnlySetItemOffsetsButNoDraw(true);
        mRecyclerView.addItemDecoration(decoration);
        mLlCustomCoin = findViewById(R.id.ll_custom_coin);
        mLlCustomCoin2 = findViewById(R.id.ll_custom_coin2);
        mEtRecharge = findViewById(R.id.et_recharge);
        mTvRecharge = findViewById(R.id.tv_recharge);
        mBtnCharge = findViewById(R.id.btn_charge);
        mBtnCharge.setOnClickListener(this);
        findViewById(R.id.btn_close).setOnClickListener(this);
        EventBus.getDefault().register(this);
        loadData();
    }

    @Override
    public void onResume() {
        super.onResume();
        KeyBoardUtil.hideKeyBoard(mContext, mEtRecharge);
    }

    private void showCustomCoinUI() {
        mEtRecharge.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                updateBtnChargeUI(true, "");
            }
        });
        updateLlCustomCoinUI(true);
        updateBtnChargeUI(true, "");
        KeyBoardUtil.showKeyBoard(mContext, mEtRecharge);
    }

    private void dismissCustomCoinUI() {
        updateLlCustomCoinUI(false);
        KeyBoardUtil.hideKeyBoard(mContext, mEtRecharge);
    }

    private void updateLlCustomCoinUI(boolean isVisibility) {
        if (isVisibility) {
            mLlCustomCoin.setVisibility(View.VISIBLE);
            mLlCustomCoin2.setVisibility(View.VISIBLE);
        } else {
            mLlCustomCoin.setVisibility(View.GONE);
            mLlCustomCoin2.setVisibility(View.GONE);
            clearInputContent();
        }
    }

    @SuppressLint("SetTextI18n")
    private void updateBtnChargeUI(boolean isCustomCoin, String money) {
        if (isCustomCoin) {
            String inputValue = mEtRecharge.getText().toString();
            if (TextUtils.isEmpty(mCashCoinRate) || TextUtils.isEmpty(inputValue)) {
                clearInputContent();
                mBtnCharge.setText(WordUtil.getString(R.string.chat_charge_tip).substring(0, 4));
                mBtnCharge.setEnabled(false);
                mBtnCharge.setOnClickListener(null);
                return;
            }
            BigDecimal inputValueBd = new BigDecimal(inputValue);
            if (inputValueBd.compareTo(BigDecimal.ZERO) <= 0) {
                clearInputContent();
                mBtnCharge.setText(WordUtil.getString(R.string.chat_charge_tip).substring(0, 4));
                mBtnCharge.setEnabled(false);
                mBtnCharge.setOnClickListener(null);
                return;
            }
            BigDecimal cashCoinRateBd = new BigDecimal(mCashCoinRate);
            BigDecimal totalDiamondsBd = inputValueBd.multiply(cashCoinRateBd);
            mTvRecharge.setText(totalDiamondsBd.toString());

            CoinBean checkedBean = mAdapter.getCheckedBean();
            checkedBean.setCoinPaypal(totalDiamondsBd.toString());
            checkedBean.setCoin(totalDiamondsBd.toString());
            checkedBean.setMoney(inputValueBd.toString());

            // 统一人民币展示：￥
            String moneyStr = StringUtil.contact("￥", inputValueBd.toString());
            mBtnCharge.setText(String.format(WordUtil.getString(R.string.chat_charge_tip), moneyStr));
            mBtnCharge.setEnabled(true);
            mBtnCharge.setOnClickListener(this);
        } else {
            // 统一人民币展示：￥
            String moneyStr = StringUtil.contact("￥", money);
            mBtnCharge.setText(String.format(WordUtil.getString(R.string.chat_charge_tip), moneyStr));
            mBtnCharge.setEnabled(true);
            mBtnCharge.setOnClickListener(this);
        }
    }

    private void clearInputContent() {
        String inputContent = mEtRecharge.getText().toString();
        if (!TextUtils.isEmpty(inputContent)) {
            mEtRecharge.setText("");
        }
        mTvRecharge.setText("");
    }


    private void loadData() {
        CommonHttpUtil.getBalance(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    if (mRecyclerView == null) {
                        return;
                    }
                    JSONObject obj = JSON.parseObject(info[0]);
                    List<CoinPayBean> paylist = JSON.parseArray(obj.getString("paylist"), CoinPayBean.class);
                    mPayList = paylist;
                    if (paylist != null && !paylist.isEmpty()) {
                        //mIsPayPal = Constants.PAY_TYPE_PAYPAL.equals(paylist.get(0).getId());
                        mIsPayPal = Constants.PAY_TYPE_PAYPAL1.equals(paylist.get(0).getId());
                    }
                    List<CoinBean> list = JSON.parseArray(obj.getString("rules"), CoinBean.class);
                    if (list != null && !list.isEmpty()) {
                        CoinBean bean = list.get(0);
                        bean.setChecked(true);
                        mAdapter = new ChatChargeCoinAdapter(mContext, list);
                        mAdapter.setOnItemClickListener(LiveChargeDialogFragment.this);
                        mRecyclerView.setAdapter(mAdapter);
                        mAdapter.setIsPaypal(mIsPayPal);
                        showMoney(bean);
                    }
                    if (mPayPresenter != null) {
                        String coin = obj.getString("coin");
                        mCashCoinRate = obj.getString("cash_coin_rate");
                        mPayPresenter.setBalanceValue(Long.parseLong(coin));
                        mPayPresenter.setAliPartner(obj.getString("aliapp_partner"));
                        mPayPresenter.setAliSellerId(obj.getString("aliapp_seller_id"));
                        mPayPresenter.setAliPrivateKey(obj.getString("aliapp_key_android"));
                        mPayPresenter.setWxAppID(obj.getString("wx_appid"));
                    }
                }
            }
        });
    }


    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.btn_close) {
            dismiss();
        } else if (i == R.id.btn_charge) {
            charge();
        }
    }

    @Override
    public void onItemClick(CoinBean bean, int position) {
        showMoney(bean);
    }

    private void showMoney(CoinBean bean) {
        mCheckedCoinBean = bean;
        if (mCheckedCoinBean != null && mBtnCharge != null) {
            if (Constants.CUSTOM_COIN.equals(bean.getId())) {
                showCustomCoinUI();
            } else {
                dismissCustomCoinUI();
                updateBtnChargeUI(false, bean.getMoney());
            }
        }
    }

    private void charge() {
        if (mCheckedCoinBean == null || mPayList == null || mPayList.isEmpty()) {
            return;
        }
        KeyBoardUtil.hideKeyBoard(mContext, mEtRecharge);
        LiveChargePayDialogFragment fragment = new LiveChargePayDialogFragment();
        fragment.setCoinBean(mCheckedCoinBean);
        fragment.setPayList(mPayList);
        fragment.setActionListener(this);
        fragment.show(((AbsActivity) mContext).getSupportFragmentManager(), "ChatChargePayDialogFragment");
    }

    @Override
    public void onChargeClick(CoinPayBean coinPayBean) {
        if (mPayPresenter != null && mCheckedCoinBean != null) {
            String href = coinPayBean.getHref();
            if (TextUtils.isEmpty(href)) {
                String money = mCheckedCoinBean.getMoney();
                //String coin = Constants.PAY_TYPE_PAYPAL.equals(coinPayBean.getId()) ? mCheckedCoinBean.getCoinPaypal() : mCheckedCoinBean.getCoin();
                String coin = mCheckedCoinBean.getCoin();
                String goodsName = StringUtil.contact(coin, CommonAppConfig.getInstance().getCoinName());
                Map<String, String> orderParams = new HashMap<>();
                orderParams.put("uid", CommonAppConfig.getInstance().getUid());
                orderParams.put("token", CommonAppConfig.getInstance().getToken());
                orderParams.put("money", money);
                orderParams.put("changeid", mCheckedCoinBean.getId());
                orderParams.put("coin", coin);
                mPayPresenter.pay(coinPayBean.getId(), money, goodsName, orderParams);
            } else {
                Intent intent = new Intent();
                intent.setAction(Intent.ACTION_VIEW);
                intent.setData(Uri.parse(href));
                mContext.startActivity(intent);
            }
        }
        dismiss();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onChargeTypeEvent(ChargeTypeEvent e) {
        //boolean isPayPal = Constants.PAY_TYPE_PAYPAL.equals(e.getPayType());
        boolean isPayPal = Constants.PAY_TYPE_PAYPAL1.equals(e.getPayType());
        if (mIsPayPal != isPayPal) {
            if (mAdapter != null) {
                CoinBean coinBean = mAdapter.getCheckedBean();
                if (coinBean != null && mBtnCharge != null) {
                    // 统一人民币展示：￥
                    String money = StringUtil.contact("￥", coinBean.getMoney());
                    mBtnCharge.setText(String.format(WordUtil.getString(R.string.chat_charge_tip), money));
                }
            }
        }
        mIsPayPal = isPayPal;
        if (mAdapter != null) {
            mAdapter.setIsPaypal(isPayPal);
        }
    }

    @Override
    public void onDestroy() {
        EventBus.getDefault().unregister(this);
        CommonHttpUtil.cancel(CommonHttpConsts.GET_BALANCE);
        mPayPresenter = null;
        super.onDestroy();
    }

    public void setPayPresenter(PayPresenter payPresenter) {
        mPayPresenter = payPresenter;
    }
}
