package com.yunbao.main.views;

import android.content.Context;

import androidx.core.content.ContextCompat;

import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.SparseIntArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.custom.DrawableTextView;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.views.AbsViewHolder;
import com.yunbao.common.Constants;
import com.yunbao.main.R;
import com.yunbao.main.activity.CashActivity;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.main.http.MainHttpUtil;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.ToastUtil;

/**
 * Created by cxf on 2018/10/22.
 */

public class CashAccountViewHolder extends AbsViewHolder implements View.OnClickListener {

    private int mKey;
    private int mWithdrawalType;
    private boolean mShowed;
    private DrawableTextView mBtnChooseType;
    private LayoutInflater mInflater;
    private SparseIntArray mSparseIntArray;
    private View mGroup1;
    private View mGroup2;
    private View mGroup3;
    private EditText mEditAliAccount;
    private EditText mEditAliName;
    private EditText mEditWxAccount;
    private EditText mEditBankName;
    private EditText mEditBankAccount;
    private EditText mEditBankUserName;
    private EditText mEditIDCard;
    private HttpCallback mAddAccountCallback;

    public CashAccountViewHolder(Context context, int withdrawalType, ViewGroup parentView) {
        super(context, parentView);
        mWithdrawalType = withdrawalType;
        secondInit();
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_add_cash_account;
    }

    @Override
    public void init() {
        mInflater = LayoutInflater.from(mContext);
        findViewById(R.id.root).setOnClickListener(this);
        findViewById(R.id.btn_confirm).setOnClickListener(this);
        mGroup1 = findViewById(R.id.input_group_1);
        mGroup2 = findViewById(R.id.input_group_2);
        mGroup3 = findViewById(R.id.input_group_3);
        mEditAliAccount = (EditText) findViewById(R.id.input_ali_account);
        mEditAliName = (EditText) findViewById(R.id.input_ali_name);
        mEditWxAccount = (EditText) findViewById(R.id.input_wx_account);
        mEditBankName = (EditText) findViewById(R.id.input_bank_name);
        mEditBankAccount = (EditText) findViewById(R.id.input_bank_account);
        mEditBankUserName = (EditText) findViewById(R.id.input_bank_user_name);
        mEditIDCard = (EditText) findViewById(R.id.input_id_card);
        mAddAccountCallback = new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
//                if (code == 0 && info.length > 0) {
//                    CashAccountBean bean = JSON.parseObject(info[0], CashAccountBean.class);
//                    ((CashActivity) mContext).insertAccount(bean);
//                }
                if (code == 0) {
                    if (mContext != null) {
                        ((CashActivity) mContext).loadData();
                    }
                }
                ToastUtil.show(msg);
            }
        };
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.root) {
            removeFromParent();
        } else if (id == R.id.btn_choose_type) {
            chooseType();
        } else if (id == R.id.btn_confirm) {
            addCashAccount();
        }
    }

    private void secondInit() {
        mBtnChooseType = findViewById(R.id.btn_choose_type);
        mSparseIntArray = new SparseIntArray();
        // 中国：支持“银行卡 / 支付宝”，不使用巴西 PIX（CPF/CNPJ/PHONE/EMAIL）
        mKey = Constants.CASH_ACCOUNT_BANK;
        mSparseIntArray.put(Constants.CASH_ACCOUNT_BANK, R.string.cash_type_bank);
        mSparseIntArray.put(Constants.CASH_ACCOUNT_ALI, R.string.cash_type_ali);
        mBtnChooseType.setText(WordUtil.getString(R.string.cash_type_bank));
        mBtnChooseType.setOnClickListener(this);

        // 默认展示银行卡输入
        if (mGroup1.getVisibility() == View.VISIBLE) {
            mGroup1.setVisibility(View.GONE);
        }
        if (mGroup2.getVisibility() == View.VISIBLE) {
            mGroup2.setVisibility(View.GONE);
        }
        if (mGroup3.getVisibility() != View.VISIBLE) {
            mGroup3.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void addToParent() {
        super.addToParent();
        mShowed = true;
    }

    @Override
    public void removeFromParent() {
        super.removeFromParent();
        mShowed = false;
    }

    public boolean isShowed() {
        return mShowed;
    }

    private void addCashAccount() {
        String account = null;
        String name = null;
        String cert = null;
        String bank = null;

        // 需求：点击“提现”不强制设置安全码；但在“保存收款账户”时若未设置，则要求先设置
        if (!CommonAppConfig.getInstance().getUserBean().isHasTxPass()) {
            DialogUitl.showSimpleDialog(mContext, "为保障资金安全，请先设置安全码后再保存收款账户。", new DialogUitl.SimpleCallback() {
                @Override
                public void onConfirmClick(android.app.Dialog dialog, String content) {
                    dialog.dismiss();
                    RouteUtil.forwardWithdrawalPassword(mContext, false);
                }
            });
            return;
        }

        if (mKey == Constants.CASH_ACCOUNT_ALI) {
            account = mEditAliAccount.getText().toString().trim();
            if (TextUtils.isEmpty(account)) {
                ToastUtil.show(R.string.cash_input_ali_account);
                return;
            }
            name = mEditAliName.getText().toString().trim();
            if (TextUtils.isEmpty(name)) {
                ToastUtil.show(R.string.cash_input_ali_name);
                return;
            }
            mEditAliAccount.setText("");
            mEditAliName.setText("");
            removeFromParent();
            // 支付宝：bank_code 固定为 ALIPAY（服务端已放开该类型）
            MainHttpUtil.addCashAccount(mKey, account, name, "", "支付宝", "ALIPAY", mAddAccountCallback);
        } else if (mKey == Constants.CASH_ACCOUNT_WX) {
            account = mEditWxAccount.getText().toString().trim();
            if (TextUtils.isEmpty(account)) {
                ToastUtil.show(R.string.cash_input_wx_account);
                return;
            }
            mEditWxAccount.setText("");
            removeFromParent();
            ToastUtil.show("暂不支持微信收款，请选择银行卡或支付宝");
        } else {
            bank = mEditBankName.getText().toString().trim();
            if (TextUtils.isEmpty(bank)) {
                ToastUtil.show("请输入银行名称");
                return;
            }
            account = mEditBankAccount.getText().toString().trim();
            if (TextUtils.isEmpty(account)) {
                ToastUtil.show(R.string.cash_input_bank_account);
                return;
            }
            name = mEditBankUserName.getText().toString().trim();
            if (TextUtils.isEmpty(name)) {
                ToastUtil.show(R.string.cash_input_bank_user_name);
                return;
            }
            cert = mEditIDCard.getText().toString().trim();
            mEditBankName.setText("");
            mEditBankAccount.setText("");
            mEditBankUserName.setText("");
            mEditIDCard.setText("");
            removeFromParent();
            MainHttpUtil.addCashAccount(
                    mKey,
                    account,
                    name,
                    cert == null ? "" : cert,
                    bank,
                    "BANK",
                    mAddAccountCallback
            );
        }
    }

    /**
     * 选择账户类型
     */
    private void chooseType() {
        View v = mInflater.inflate(R.layout.view_cash_type_pop, null);
        final PopupWindow popupWindow = new PopupWindow(v, DpUtil.dp2px(60), ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popupWindow.setOutsideTouchable(true);
        popupWindow.setBackgroundDrawable(ContextCompat.getDrawable(mContext, R.drawable.bg_pop_cash));
        TextView btn1 = v.findViewById(R.id.btn_1);
        TextView btn2 = v.findViewById(R.id.btn_2);
        // 仅两种：银行卡 / 支付宝
        btn1.setTag(mSparseIntArray.keyAt(0));
        btn1.setText(mSparseIntArray.valueAt(0));
        btn2.setTag(mSparseIntArray.keyAt(1));
        btn2.setText(mSparseIntArray.valueAt(1));
        View.OnClickListener onClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                popupWindow.dismiss();
                Object tag = v.getTag();
                if (tag != null) {
                    int key = (int) tag;
                    mBtnChooseType.setText(mSparseIntArray.get(key));
                    mKey = key;
                    switch (key) {
                        case Constants.CASH_ACCOUNT_ALI:
                            if (mGroup1.getVisibility() != View.VISIBLE) {
                                mGroup1.setVisibility(View.VISIBLE);
                            }
                            if (mGroup2.getVisibility() == View.VISIBLE) {
                                mGroup2.setVisibility(View.GONE);
                            }
                            if (mGroup3.getVisibility() == View.VISIBLE) {
                                mGroup3.setVisibility(View.GONE);
                            }
                            break;
                        case Constants.CASH_ACCOUNT_BANK:
                            if (mGroup1.getVisibility() == View.VISIBLE) {
                                mGroup1.setVisibility(View.GONE);
                            }
                            if (mGroup2.getVisibility() == View.VISIBLE) {
                                mGroup2.setVisibility(View.GONE);
                            }
                            if (mGroup3.getVisibility() != View.VISIBLE) {
                                mGroup3.setVisibility(View.VISIBLE);
                            }
                            break;
                    }
                }
            }
        };
        btn1.setOnClickListener(onClickListener);
        btn2.setOnClickListener(onClickListener);
        popupWindow.showAsDropDown(mBtnChooseType);
    }

}
