package com.yunbao.main.activity;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.Window;
import android.view.animation.AccelerateInterpolator;
import android.widget.EditText;
import android.widget.TextView;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.main.R;
import com.yunbao.main.http.MainHttpUtil;

/**
 * 提现密码页面
 */
public class WithdrawalPasswordActivity extends AbsActivity implements View.OnClickListener {

    private boolean mIsForwardWithdrawalInfoPage;
    private TextView mTvConfirm;
    private EditText etNewPassword;
    private EditText etConfirmNewPassword;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_withdrawal_password;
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

        mIsForwardWithdrawalInfoPage = getIntent().getBooleanExtra(Constants.FORWARD_WITHDRAWAL_INFO_PAGE, false);

        mTvConfirm = findViewById(R.id.tv_confirm);
        mTvConfirm.setOnClickListener(this);
        etNewPassword = findViewById(R.id.et_new_password);
        etConfirmNewPassword = findViewById(R.id.et_confirm_password);
        findViewById(R.id.iv_back).setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.iv_back) {
            finish();
        } else if (id == R.id.tv_confirm) {
            ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(mTvConfirm,
                    PropertyValuesHolder.ofFloat("scaleX", 0.9f, 1.2f, 1f),
                    PropertyValuesHolder.ofFloat("scaleY", 0.9f, 1.2f, 1f));
            animator.setDuration(150);
            animator.setInterpolator(new AccelerateInterpolator());
            animator.start();

            String newPassword = etNewPassword.getText().toString();
            String confirmNewPassword = etConfirmNewPassword.getText().toString();
            if (TextUtils.isEmpty(newPassword)) {
                ToastUtil.show(WordUtil.getString(R.string.withdrawal_password_toast_tip));
                return;
            }

            if (TextUtils.isEmpty(confirmNewPassword)) {
                ToastUtil.show(WordUtil.getString(R.string.withdrawal_password_toast_tip2));
                return;
            }

            if (newPassword.equals(confirmNewPassword)) {
                MainHttpUtil.updateTXPass("", newPassword, confirmNewPassword, new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0) {
                            ToastUtil.show(msg);
                            CommonAppConfig.getInstance().getUserBean().setHasTxPass(true);
                            if (mIsForwardWithdrawalInfoPage) {
                                RouteUtil.forwardWithdrawalInfo(mContext);
                            }
                            finish();
                        }
                    }
                });
            } else {
                ToastUtil.show(WordUtil.getString(R.string.withdrawal_password_toast_tip3));
            }
        }
    }

}
