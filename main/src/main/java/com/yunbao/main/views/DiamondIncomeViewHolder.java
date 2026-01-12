package com.yunbao.main.views;

import android.content.Context;
import android.content.Intent;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.fragment.app.FragmentActivity;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.ActivityResultCallback;
import com.yunbao.common.utils.ActivityResultUtil;
import com.yunbao.common.utils.CommonIconUtil;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.main.R;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;

/**
 * 我的收益-钻石Tab
 */
public class DiamondIncomeViewHolder extends AbsCommonViewHolder implements View.OnClickListener {

    private TextView mAllName;//总钻石数
    private TextView mAll;//总钻石数
    private TextView mCanName;//可提取钻石数
    private TextView mCan;//可提取钻石数
    private TextView mGetName;//输入要提取的钻石数
    private TextView mMoney;
    private TextView mTip;//温馨提示
    private EditText mEdit;
    private EditText mEtPassword;
    private double mRate;
    private double mCashTake;//抽成比例
    private long mMaxCanMoney;//可提取钻石数
    private View mChooseTip;
    private View mAccountGroup;
    private ImageView mAccountIcon;
    private TextView mAccount;
    private String mAccountID;
    private View mBtnCash;
    private String mMoneySymbol;

    public DiamondIncomeViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_diamond_income;
    }

    @Override
    public void init() {
        mMoneySymbol = WordUtil.getString(R.string.money_symbol);
        mAllName = findViewById(R.id.all_name);
        mAll = findViewById(R.id.all);
        mCanName = findViewById(R.id.can_name);
        mCan = findViewById(R.id.can);
        mGetName = findViewById(R.id.get_name);
        mTip = findViewById(R.id.tip);
        mMoney = findViewById(R.id.money);
        mEdit = findViewById(R.id.edit);
        mEtPassword = findViewById(R.id.et_password);
        mEdit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) {
                    long i = Long.parseLong(s.toString());
//                    if (i > mMaxCanMoney) {
//                        i = mMaxCanMoney;
//                        s = String.valueOf(mMaxCanMoney);
//                        mEdit.setText(s);
//                        mEdit.setSelection(s.length());
//                    }
                    if (mRate != 0) {
                        double res = (1 - mCashTake / mRate) * i;
                        mMoney.setText(StringUtil.contact(mMoneySymbol, String.format("%.2f", res)));
                    }
                    mBtnCash.setEnabled(true);
                } else {
                    mMoney.setText(StringUtil.contact(mMoneySymbol, "0"));
                    mBtnCash.setEnabled(false);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });
        mAllName.setText(String.format(WordUtil.getString(R.string.profit_tip_1), WordUtil.getString(R.string.diamond)));
        mCanName.setText(String.format(WordUtil.getString(R.string.profit_tip_2), WordUtil.getString(R.string.diamond)));
        mGetName.setText(String.format(WordUtil.getString(R.string.profit_tip_3), WordUtil.getString(R.string.diamond)));
        mBtnCash = findViewById(R.id.btn_cash);
        mBtnCash.setOnClickListener(this);
        findViewById(R.id.btn_choose_account).setOnClickListener(this);
        mChooseTip = findViewById(R.id.choose_tip);
        mAccountGroup = findViewById(R.id.account_group);
        mAccountIcon = findViewById(R.id.account_icon);
        mAccount = findViewById(R.id.account);
    }

    public void loadData() {
        clearInputContent();
        MainHttpUtil.getProfit(Constants.WITHDRAWAL_DIAMOND, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    try {
                        JSONObject obj = JSON.parseObject(info[0]);
                        mAll.setText(obj.getString("coinstotal"));
                        mTip.setText(obj.getString("tips"));
                        String votes = obj.getString("coins_total");
                        mCan.setText(votes);
                        if (votes.contains(".")) {
                            votes = votes.substring(0, votes.indexOf('.'));
                        }
                        mMaxCanMoney = Long.parseLong(votes);
                        mRate = obj.getDoubleValue("cash_coins_rate");
                        mCashTake = obj.getDoubleValue("cash_coins_take");
                    } catch (Exception e) {
                        LogUtil.e("提现接口错误------>" + e.getClass() + "------>" + e.getMessage());
                    }
                }
            }
        });
    }

    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.btn_cash) {
            cash();
        } else if (i == R.id.btn_choose_account) {
            chooseAccount();
        }
    }

    /**
     * 清除人输入内容
     */
    public void clearInputContent() {
        mEdit.setText("");
        mEtPassword.setText("");
    }

    /**
     * 提现
     */
    private void cash() {
        String votes = mEdit.getText().toString().trim();
        if (TextUtils.isEmpty(votes)) {
            ToastUtil.show(String.format(WordUtil.getString(R.string.profit_coin_empty), WordUtil.getString(R.string.diamond)));
            return;
        }
        if (Long.parseLong(votes) > mMaxCanMoney) {
            ToastUtil.show(R.string.profit_tip_0);
            return;
        }
        if (TextUtils.isEmpty(mAccountID)) {
            ToastUtil.show(R.string.profit_choose_account);
            return;
        }
        String password = mEtPassword.getText().toString();
        if (TextUtils.isEmpty(password)) {
            ToastUtil.show(WordUtil.getString(R.string.withdrawal_password_toast_tip6));
            return;
        }
        MainHttpUtil.doCash(votes, mAccountID, Constants.WITHDRAWAL_DIAMOND, password, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    if (mEdit != null) {
                        mEdit.setText(null);
                    }
                    loadData();
                }
                ToastUtil.show(msg);
            }
        });
    }

    /**
     * 选择账户
     */
    private void chooseAccount() {
        if (mContext instanceof FragmentActivity) {
            Intent i = new Intent();
            i.putExtra(Constants.WITHDRAWAL_TYPE, Constants.WITHDRAWAL_CLOUD_TICKET);
            i.setClassName(CommonAppConfig.PACKAGE_NAME, "com.yunbao.main.activity.CashActivity");
            i.putExtra(Constants.CASH_ACCOUNT_ID, mAccountID);
            ActivityResultUtil.startActivityForResult((FragmentActivity) mContext, i, new ActivityResultCallback() {
                @Override
                public void onSuccess(Intent intent) {
                    if (intent != null) {
                        String accountId = intent.getStringExtra(Constants.CASH_ACCOUNT_ID);
                        String account = intent.getStringExtra(Constants.CASH_ACCOUNT);
                        String typeString = intent.getStringExtra(Constants.CASH_ACCOUNT_TYPE);
                        String accountName = intent.getStringExtra(Constants.CASH_ACCOUNT_NAME);
                        int type = 0;
                        if (!TextUtils.isEmpty(typeString)) {
                            type = Integer.parseInt(typeString);
                        }
                        if (!TextUtils.isEmpty(accountId) && !TextUtils.isEmpty(account)) {
                            if (mChooseTip.getVisibility() == View.VISIBLE) {
                                mChooseTip.setVisibility(View.INVISIBLE);
                            }
                            if (mAccountGroup.getVisibility() != View.VISIBLE) {
                                mAccountGroup.setVisibility(View.VISIBLE);
                            }
                            mAccountID = accountId;
                            mAccountIcon.setImageResource(CommonIconUtil.getCashTypeIcon(type));
                            if (type == 2) {
                                mAccount.setText(account);
                            } else {
                                mAccount.setText(StringUtil.contact(account, "(", accountName, ")"));
                            }
                        }
                    }
                }
            });
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        MainHttpUtil.cancel(MainHttpConsts.DO_CASH);
        MainHttpUtil.cancel(MainHttpConsts.GET_PROFIT);
    }

}
