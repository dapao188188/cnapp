package com.yunbao.main.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.HtmlConfig;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.activity.WebViewActivity;
import com.yunbao.common.bean.CoinBean;
import com.yunbao.common.bean.CoinPayBean;
import com.yunbao.common.custom.ItemDecoration;
import com.yunbao.common.event.CoinChangeEvent;
import com.yunbao.common.event.FirstChargeEvent;
import com.yunbao.common.http.CommonHttpConsts;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.pay.PayCallback;
import com.yunbao.common.pay.PayPresenter;
import com.yunbao.common.utils.KeyBoardUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.main.R;
import com.yunbao.main.adapter.CoinAdapter;
import com.yunbao.main.adapter.CoinPayAdapter;
import com.yunbao.common.dialog.FirstChargeDialogFragment;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Created by cxf on 2018/10/23.
 * 充值
 */
public class MyCoinActivity extends AbsActivity implements View.OnClickListener {

    private SwipeRefreshLayout mRefreshLayout;
    private LinearLayout mLlCustomCoin;
    private LinearLayout mLlCustomCoin2;
    private EditText mEtRecharge;
    private TextView mTvRecharge;
    private RecyclerView mRecyclerView;
    private RecyclerView mPayRecyclerView;
    private CoinAdapter mAdapter;
    private CoinPayAdapter mPayAdapter;
    private TextView mBalance;
    private long mBalanceValue;
    private boolean mFirstLoad = true;
    private PayPresenter mPayPresenter;
    private String mCoinName;
    //private TextView mTip1;
    //private TextView mTip2;
    private TextView mCoin2;
    private TextView mBtnCharge;
    private boolean mIsPayPal;
    //钱兑换钻石比例
    private String mCashCoinRate;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_coin;
    }

    @Override
    protected void main() {
        setTitle(WordUtil.getString(R.string.wallet));
//        mTip1 = findViewById(R.id.tip_1);
//        mTip2 = findViewById(R.id.tip_2);
        mBtnCharge = findViewById(R.id.btn_charge);
        mBtnCharge.setOnClickListener(this);
        findViewById(R.id.btn_charge_first).setOnClickListener(this);
        mLlCustomCoin = findViewById(R.id.ll_custom_coin);
        mLlCustomCoin2 = findViewById(R.id.ll_custom_coin2);
        mEtRecharge = findViewById(R.id.et_recharge);
        mTvRecharge = findViewById(R.id.tv_recharge);
        findViewById(R.id.btn_charge_detail).setOnClickListener(this);
        mCoin2 = findViewById(R.id.coin_2);
        mRefreshLayout = findViewById(R.id.refreshLayout);
        mRefreshLayout.setColorSchemeResources(R.color.blue3);
        mRefreshLayout.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                loadData();
            }
        });
        mCoinName = CommonAppConfig.getInstance().getCoinName();
        mBalance = findViewById(R.id.coin);
        TextView coinNameTextView = findViewById(R.id.coin_name);
        coinNameTextView.setText(String.format(WordUtil.getString(R.string.wallet_coin_name), mCoinName));
        TextView scoreName = findViewById(R.id.score_name);
        scoreName.setText(String.format(WordUtil.getString(R.string.wallet_coin_name), CommonAppConfig.getInstance().getScoreName()));
        mRecyclerView = findViewById(R.id.recyclerView);
        // 2 列：更像主流充值页，卡片不拥挤
        mRecyclerView.setLayoutManager(new GridLayoutManager(mContext, 2, GridLayoutManager.VERTICAL, false));
        ItemDecoration decoration = new ItemDecoration(mContext, 0x00000000, 5, 10);
        decoration.setOnlySetItemOffsetsButNoDraw(true);
        mRecyclerView.addItemDecoration(decoration);
        mAdapter = new CoinAdapter(mContext, mCoinName);
        mAdapter.setOnItemClickListener(new OnItemClickListener<CoinBean>() {
            @Override
            public void onItemClick(CoinBean bean, int position) {
                if (bean != null && mBtnCharge != null) {
                    if (Constants.CUSTOM_COIN.equals(bean.getId())) {
                        showCustomCoinUI();
                    } else {
                        dismissCustomCoinUI();
                        updateBtnChargeUI(false, bean.getMoney());
                    }
                }
            }
        });
//        mAdapter.setContactView(findViewById(R.id.top));
        mRecyclerView.setAdapter(mAdapter);
        findViewById(R.id.btn_tip).setOnClickListener(this);
//        View headView = mAdapter.getHeadView();
        mPayRecyclerView = findViewById(R.id.pay_recyclerView);
        ItemDecoration decoration2 = new ItemDecoration(mContext, 0x00000000, 14, 10);
        decoration2.setOnlySetItemOffsetsButNoDraw(true);
        mPayRecyclerView.addItemDecoration(decoration2);
        mPayRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        mPayAdapter = new CoinPayAdapter(mContext);
        mPayAdapter.setOnItemClickListener(new OnItemClickListener<CoinPayBean>() {
            @Override
            public void onItemClick(CoinPayBean bean, int position) {
                // 统一显示人民币：￥（不再根据通道切换 R$）
                mIsPayPal = false;
                if (mAdapter != null) {
                    mAdapter.setIsPaypal(false);
                    CoinBean coinBean = mAdapter.getCheckedBean();
                    if (coinBean != null) {
                        if (Constants.CUSTOM_COIN.equals(coinBean.getId())) {
                            updateBtnChargeUI(true, "");
                        } else {
                            updateBtnChargeUI(false, coinBean.getMoney());
                        }
                    }
                }
            }
        });
        mPayRecyclerView.setAdapter(mPayAdapter);
        mPayPresenter = new PayPresenter(this);
        mPayPresenter.setServiceNameAli(Constants.PAY_BUY_COIN_ALI);
        mPayPresenter.setServiceNameWx(Constants.PAY_BUY_COIN_WX);
        mPayPresenter.setServiceNamePaypal(Constants.PAY_BUY_COIN_PAYPAL);
        mPayPresenter.setAliCallbackUrl(HtmlConfig.ALI_PAY_COIN_URL);
        mPayPresenter.setPayCallback(new PayCallback() {
            @Override
            public void onSuccess() {
                if (mPayPresenter != null) {
                    mPayPresenter.checkPayResult();
                    clearInputContent();
                    //showCustomCoinUI();
                }
            }

            @Override
            public void onFailed() {

            }
        });
        EventBus.getDefault().register(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mFirstLoad) {
            mFirstLoad = false;
            loadData();
        }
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
        KeyBoardUtil.hideKeyBoard(mContext, mEtRecharge);
        updateLlCustomCoinUI(false);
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

            String moneyStr = StringUtil.contact("￥", inputValueBd.toString());
            mBtnCharge.setText(String.format(WordUtil.getString(R.string.chat_charge_tip), moneyStr));
            mBtnCharge.setEnabled(true);
            mBtnCharge.setOnClickListener(this);
        } else {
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
                    JSONObject obj = JSON.parseObject(info[0]);
                    String coin = obj.getString("coin");
                    mCashCoinRate = obj.getString("cash_coin_rate");
                    mBalanceValue = Long.parseLong(coin);
                    mBalance.setText(coin);
                    //mTip1.setText(obj.getString("tip_t"));
                    //mTip2.setText(obj.getString("tip_d"));
                    mCoin2.setText(obj.getString("score"));
                    List<CoinPayBean> payList = JSON.parseArray(obj.getString("paylist"), CoinPayBean.class);
                    if (mPayAdapter != null) {
                        mPayAdapter.setList(payList);
                    }
                    List<CoinBean> list = JSON.parseArray(obj.getString("rules"), CoinBean.class);
                    if (mAdapter != null) {
                        if (payList != null && !payList.isEmpty()) {
                            if (TextUtils.isEmpty(mCashCoinRate)) {
                                //若未设置钱兑换钻石比例，就不显示自定义充值项
                                Iterator<CoinBean> iterator = list.iterator();
                                while (iterator.hasNext()) {
                                    CoinBean coinBean = iterator.next();
                                    if (Constants.CUSTOM_COIN.equals(coinBean.getId())) {
                                        iterator.remove();
                                        break;
                                    }
                                }
                            }
                            // 统一人民币显示
                            mIsPayPal = false;
                            mAdapter.setIsPaypal(false);
                        }
                        mAdapter.setList(list);
                        CoinBean coinBean = mAdapter.getCheckedBean();
                        if (coinBean != null && mBtnCharge != null) {
                            updateBtnChargeUI(false, coinBean.getMoney());
                        }
                    }
                    if (mPayPresenter != null) {
                        mPayPresenter.setBalanceValue(mBalanceValue);
                        mPayPresenter.setAliPartner(obj.getString("aliapp_partner"));
                        mPayPresenter.setAliSellerId(obj.getString("aliapp_seller_id"));
                        mPayPresenter.setAliPrivateKey(obj.getString("aliapp_key_android"));
                        mPayPresenter.setWxAppID(obj.getString("wx_appid"));
                    }
                }
            }

            @Override
            public void onFinish() {
                if (mRefreshLayout != null) {
                    mRefreshLayout.setRefreshing(false);
                }
            }
        });
    }

    /**
     * 充值
     */
    private void charge() {
        if (mAdapter == null) {
            return;
        }
        if (mPayPresenter == null) {
            return;
        }
        if (mPayAdapter == null) {
            return;
        }
        CoinBean bean = mAdapter.getCheckedBean();
        if (bean == null) {
            return;
        }
        CoinPayBean coinPayBean = mPayAdapter.getPayCoinPayBean();
        if (coinPayBean == null) {
            ToastUtil.show(R.string.wallet_tip_5);
            return;
        }
        String href = coinPayBean.getHref();
        if (TextUtils.isEmpty(href)) {
            String money = bean.getMoney();
            //String coin = Constants.PAY_TYPE_PAYPAL.equals(coinPayBean.getId()) ? bean.getCoinPaypal() : bean.getCoin();
            String coin = bean.getCoin();
            String goodsName = StringUtil.contact(coin, mCoinName);
            Map<String, String> orderParams = new HashMap<>();
            orderParams.put("uid", CommonAppConfig.getInstance().getUid());
            orderParams.put("token", CommonAppConfig.getInstance().getToken());
            orderParams.put("money", money);
            orderParams.put("changeid", bean.getId());
            orderParams.put("coin", coin);
            mPayPresenter.pay(coinPayBean.getId(), money, goodsName, orderParams);
        } else {
            Intent intent = new Intent();
            intent.setAction(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(href));
            mContext.startActivity(intent);
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onCoinChangeEvent(CoinChangeEvent e) {
        if (mBalance != null) {
            mBalance.setText(e.getCoin());
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onFirstChargeEvent(FirstChargeEvent e) {
        loadData();
    }


    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.btn_tip) {
            WebViewActivity.forward(mContext, HtmlConfig.CHARGE_PRIVCAY);
        } else if (i == R.id.btn_charge) {
            charge();
        } else if (i == R.id.btn_charge_first) {
            FirstChargeDialogFragment fragment = new FirstChargeDialogFragment();
            fragment.show(getSupportFragmentManager(), "FirstChargeDialogFragment");
        } else if (i == R.id.btn_charge_detail) {
            WebViewActivity.forward(mContext, HtmlConfig.CHARGE_DETAIL);
        }
    }

    @Override
    protected void onDestroy() {
        EventBus.getDefault().unregister(this);
        CommonHttpUtil.cancel(CommonHttpConsts.GET_BALANCE);
        CommonHttpUtil.cancel(CommonHttpConsts.GET_ALI_ORDER);
        CommonHttpUtil.cancel(CommonHttpConsts.GET_WX_ORDER);
        if (mRefreshLayout != null) {
            mRefreshLayout.setOnRefreshListener(null);
            mRefreshLayout = null;
        }
        if (mPayPresenter != null) {
            mPayPresenter.release();
            mPayPresenter = null;
        }
        super.onDestroy();
    }

}
