package com.yunbao.main.activity;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.Window;
import android.view.animation.AccelerateInterpolator;
import android.widget.EditText;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.HtmlConfig;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.activity.WebViewActivity;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.ActivityResultCallback;
import com.yunbao.common.utils.ActivityResultUtil;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.main.R;
import com.yunbao.main.http.MainHttpUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 提现信息页面
 */
public class WithdrawalInfoActivity extends AbsActivity implements View.OnClickListener {

    private TextView mTvConfirm;
    private TextView mTvAccountBalance;
    private TextView mTvTip;
    private TextView mTvBankAccount;
    private TextView mTvMoneyTip;
    private EditText mEtWithdrawalValue;
    private EditText mEtPassword;

    private String mAccountId;
    private Dialog mDialog;

    private String commissionPointStr = null;
    private String commissionFeePercentStr = null;
    private static final BigDecimal VOTES_TO_RMB_RATE = new BigDecimal("1000"); // 1000云票=1元

    @Override
    protected int getLayoutId() {
        return R.layout.activity_withdrawal_info;
    }

    @Override
    protected void main(Bundle savedInstanceState) {
        super.main(savedInstanceState);

        // 状态栏字体设置白色
        Window window = getWindow();
        // 清除 LIGHT_STATUS_BAR（黑色图标）标志，确保状态栏图标是白色
        window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );
        window.setStatusBarColor(Color.TRANSPARENT); // 设置状态栏透明（或者你想要的背景色）

        // 设置标题栏
        View titleBar = findViewById(R.id.title_bar);
        if (titleBar != null) {
            TextView titleView = titleBar.findViewById(R.id.titleView);
            if (titleView != null) {
                titleView.setText(WordUtil.getString(R.string.withdrawal_info));
            }
            TextView tvRecord = titleBar.findViewById(R.id.tv_record);
            if (tvRecord != null) {
                tvRecord.setText(WordUtil.getString(R.string.cash_record));
                tvRecord.setVisibility(View.VISIBLE);
                tvRecord.setOnClickListener(this);
            }
            // btn_back 已通过布局的 onClick="backClick" 绑定到 AbsActivity.backClick()
        }

        mTvConfirm = findViewById(R.id.tv_confirm);
        mTvConfirm.setOnClickListener(this);
        mTvAccountBalance = findViewById(R.id.tv_account_balance);
        mTvTip = findViewById(R.id.tv_tip);
        mTvBankAccount = findViewById(R.id.tv_bank_account);
        mTvBankAccount.setOnClickListener(this);
        mTvMoneyTip = findViewById(R.id.tv_money_tip);
        mEtWithdrawalValue = findViewById(R.id.et_withdrawal_value);
        mEtPassword = findViewById(R.id.et_password);
        mEtWithdrawalValue.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                // 文本改变之前调用
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                // 文本改变时调用
                String currentText = charSequence.toString();
                calculateWithdrawalAmount(currentText);
            }

            @Override
            public void afterTextChanged(Editable editable) {
                // 文本改变之后调用
            }
        });

        // 主播提现：按云票(votes)提现（1000:1）
        updateAccountBalanceUI(CommonAppConfig.getInstance().getUserBean().getVotes());
        // 提示区：改为展示“实际扣除云票/手续费云票”，不再展示投注限制
        mTvTip.setText(WordUtil.getString(R.string.withdrawal_password_tip9));

        String accountDefaultInfo = CommonAppConfig.getInstance().getUserBean().getAccountDefaultInfo();
        if (TextUtils.isEmpty(accountDefaultInfo)) {
            mTvBankAccount.setText(WordUtil.getString(R.string.withdrawal_password_tip10));
        } else {
            mTvBankAccount.setText(accountDefaultInfo);
        }
        getCommissionPoint();
        calculateWithdrawalAmount(null);
    }

    private void getCommissionPoint() {
        MainHttpUtil.commissionPoint(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (!TextUtils.isEmpty(msg)) {
                    ToastUtil.show(msg);
                }
                if (code == 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    commissionPointStr = obj.getString("dz");
                    commissionFeePercentStr = obj.getString("sxf");
                }
            }

            @Override
            public void onError() {
            }
        });
    }

    private void calculateWithdrawalAmount(String inputCoinNum) {
        // 约定：输入的是“预计到账金额(元)”（用户想要实际到账的人民币金额）
        String moneyTipStr = "0.00";
        BigDecimal inputAmount = parseDecimalSafe(inputCoinNum, BigDecimal.ZERO);
        BigDecimal ratio = parseDecimalSafe(commissionPointStr, BigDecimal.ONE);
        if (inputAmount.compareTo(BigDecimal.ZERO) > 0) {
            // 预计到账金额 = 用户输入的金额
            moneyTipStr = inputAmount.setScale(2, RoundingMode.HALF_UP).toPlainString();
        }

        // 实际扣除云票 = 向上取整(预计到账金额(元)*1000 / 到账系数)
        if (inputAmount.compareTo(BigDecimal.ZERO) > 0 && ratio.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal baseVotes = inputAmount
                    .multiply(VOTES_TO_RMB_RATE)
                    .setScale(0, RoundingMode.CEILING);
            BigDecimal requiredVotes = baseVotes.divide(ratio, 0, RoundingMode.CEILING);
            BigDecimal feeVotes = requiredVotes.subtract(baseVotes);
            if (feeVotes.compareTo(BigDecimal.ZERO) < 0) {
                feeVotes = BigDecimal.ZERO;
            }
            mTvTip.setText(String.format(
                    WordUtil.getString(R.string.withdrawal_tip_deduct_votes),
                    requiredVotes.toPlainString(),
                    feeVotes.toPlainString()
            ));
        } else {
            mTvTip.setText(WordUtil.getString(R.string.withdrawal_password_tip9));
        }

        String accountBalanceStr;
        // 展示“到账系数(如0.94)”优先；手续费百分比（如6）可选展示
        if (!TextUtils.isEmpty(commissionPointStr) && !TextUtils.isEmpty(commissionFeePercentStr)) {
            accountBalanceStr = String.format(
                    WordUtil.getString(R.string.withdrawal_password_tip13_ratio_fee),
                    moneyTipStr,
                    commissionPointStr,
                    commissionFeePercentStr
            );
        } else if (!TextUtils.isEmpty(commissionPointStr)) {
            accountBalanceStr = String.format(
                    WordUtil.getString(R.string.withdrawal_password_tip13_ratio),
                    moneyTipStr,
                    commissionPointStr
            );
        } else if (!TextUtils.isEmpty(commissionFeePercentStr)) {
            accountBalanceStr = String.format(
                    WordUtil.getString(R.string.withdrawal_password_tip13_fee),
                    moneyTipStr,
                    commissionFeePercentStr
            );
        } else {
            accountBalanceStr = String.format(WordUtil.getString(R.string.withdrawal_password_tip13), moneyTipStr);
        }
        int moneyIndexInStr = accountBalanceStr.indexOf(moneyTipStr);

        SpannableString spannableString = new SpannableString(accountBalanceStr);
        // 使用赛博风格的高亮色
        ForegroundColorSpan foregroundColorSpan = new ForegroundColorSpan(ContextCompat.getColor(mContext, R.color.cyber_dialog_accent));
        spannableString.setSpan(foregroundColorSpan, moneyIndexInStr, accountBalanceStr.length(), Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
        mTvMoneyTip.setText(spannableString);

    }

    private void updateAccountBalanceUI(String coin) {
        String accountBalanceStr = String.format(WordUtil.getString(R.string.account_balance), coin);
        int coinIndexInStr = accountBalanceStr.indexOf(coin);

        SpannableString spannableString = new SpannableString(accountBalanceStr);
        // 使用赛博风格的高亮色
        ForegroundColorSpan foregroundColorSpan = new ForegroundColorSpan(ContextCompat.getColor(mContext, R.color.cyber_dialog_accent));
        spannableString.setSpan(foregroundColorSpan, coinIndexInStr, accountBalanceStr.length(), Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
        mTvAccountBalance.setText(spannableString);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_back) {
            finish();
        } else if (id == R.id.tv_record) {
            // 提现记录：云票提现
            WebViewActivity.forward(mContext, HtmlConfig.CASH_RECORD + "?resource=0");
        } else if (id == R.id.tv_bank_account || id == R.id.ll_bank_account) {
            chooseAccount();
        } else if (id == R.id.tv_confirm) {
            ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(mTvConfirm,
                    PropertyValuesHolder.ofFloat("scaleX", 0.9f, 1.2f, 1f),
                    PropertyValuesHolder.ofFloat("scaleY", 0.9f, 1.2f, 1f));
            animator.setDuration(150);
            animator.setInterpolator(new AccelerateInterpolator());
            animator.start();
            withdrawal();
        }
    }

    private void chooseAccount() {
        Intent intent = new Intent(this, CashActivity.class);
        intent.putExtra(Constants.WITHDRAWAL_TYPE, Constants.WITHDRAWAL_CLOUD_TICKET);
        intent.putExtra(Constants.CASH_ACCOUNT_ID, mAccountId);
        ActivityResultUtil.startActivityForResult(this, intent, new ActivityResultCallback() {
            @Override
            public void onSuccess(Intent intent) {
                if (intent != null) {
                    String account = intent.getStringExtra(Constants.CASH_ACCOUNT);
                    mAccountId = intent.getStringExtra(Constants.CASH_ACCOUNT_ID);
                    mTvBankAccount.setTextColor(ContextCompat.getColor(mContext, R.color.white));
                    mTvBankAccount.setText(account);
                }
            }
        });
    }

    private void clearInputUI() {
        mEtWithdrawalValue.setText("");
        mEtPassword.setText("");
        mEtPassword.clearFocus();
    }

    private void withdrawal() {
        // 需求：进入提现页不强制设置安全码；但在真正提现时必须要求已设置
        if (!CommonAppConfig.getInstance().getUserBean().isHasTxPass()) {
            DialogUitl.showSimpleDialog(mContext, "为保障资金安全，请先设置安全码后再提现。", new DialogUitl.SimpleCallback() {
                @Override
                public void onConfirmClick(Dialog dialog, String content) {
                    dialog.dismiss();
                    com.yunbao.common.utils.RouteUtil.forwardWithdrawalPassword(mContext, false);
                }
            });
            return;
        }

        String accountDefaultInfo = mTvBankAccount.getText().toString();
        if (accountDefaultInfo.equals(WordUtil.getString(R.string.withdrawal_password_tip10))) {
            ToastUtil.show(WordUtil.getString(R.string.withdrawal_password_toast_tip4));
            return;
        }

        String withdrawalValue = mEtWithdrawalValue.getText().toString();
        if (TextUtils.isEmpty(withdrawalValue)) {
            ToastUtil.show(WordUtil.getString(R.string.withdrawal_password_toast_tip5));
            return;
        }

        BigDecimal inputAmount = parseDecimalSafe(withdrawalValue, BigDecimal.ZERO);
        if (inputAmount.compareTo(BigDecimal.ZERO) <= 0) {
            ToastUtil.show(WordUtil.getString(R.string.withdrawal_password_toast_tip8));
            return;
        }

        String password = mEtPassword.getText().toString();
        if (TextUtils.isEmpty(password)) {
            ToastUtil.show(WordUtil.getString(R.string.withdrawal_password_toast_tip6));
        } else {
            // 余额不足提示：按“实际扣除云票(含手续费)”判断
            BigDecimal ratio = parseDecimalSafe(commissionPointStr, BigDecimal.ONE);
            BigDecimal baseVotes = inputAmount.multiply(VOTES_TO_RMB_RATE).setScale(0, RoundingMode.CEILING);
            BigDecimal requiredVotes = baseVotes;
            if (ratio.compareTo(BigDecimal.ZERO) > 0) {
                requiredVotes = baseVotes.divide(ratio, 0, RoundingMode.CEILING);
            }
            BigDecimal balanceVotes = parseDecimalSafe(CommonAppConfig.getInstance().getUserBean().getVotes(), BigDecimal.ZERO);
            if (balanceVotes.compareTo(requiredVotes) < 0) {
                ToastUtil.show(String.format(
                        WordUtil.getString(R.string.withdrawal_tip_balance_not_enough),
                        requiredVotes.toPlainString(),
                        balanceVotes.toPlainString()
                ));
                return;
            }

            showLoadingDialog();
            // 0=云票提现
            MainHttpUtil.doCash(requiredVotes.toPlainString(), mAccountId, Constants.WITHDRAWAL_CLOUD_TICKET, password, new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (!TextUtils.isEmpty(msg)) {
                        ToastUtil.show(msg);
                    }
                    dismissLoadingDialog();
                    finish();
                }

                @Override
                public void onError() {
                    dismissLoadingDialog();
                }
            });
        }
    }

    private BigDecimal parseDecimalSafe(String s, BigDecimal defaultVal) {
        if (TextUtils.isEmpty(s)) {
            return defaultVal;
        }
        try {
            return new BigDecimal(s.trim());
        } catch (Exception e) {
            return defaultVal;
        }
    }

    private void showLoadingDialog() {
        dismissLoadingDialog();
        mDialog = DialogUitl.loadingDialog(mContext, WordUtil.getString(R.string.dialog_waiting));
        mDialog.show();
    }

    private void dismissLoadingDialog() {
        if (mDialog != null && mDialog.isShowing()) {
            mDialog.dismiss();
            mDialog = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }
}
