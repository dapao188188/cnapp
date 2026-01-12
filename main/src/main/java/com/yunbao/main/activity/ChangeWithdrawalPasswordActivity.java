package com.yunbao.main.activity;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.widget.TextView;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.main.R;

/**
 * 修改提现密码页面
 */
public class ChangeWithdrawalPasswordActivity extends AbsActivity implements View.OnClickListener {

    private TextView mTvConfirm;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_change_withdrawal_password;
    }

    @Override
    protected void main(Bundle savedInstanceState) {
        super.main(savedInstanceState);
        mTvConfirm = findViewById(R.id.tv_confirm);
        mTvConfirm.setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.tv_confirm) {
            ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(mTvConfirm,
                    PropertyValuesHolder.ofFloat("scaleX", 0.9f, 1.2f, 1f),
                    PropertyValuesHolder.ofFloat("scaleY", 0.9f, 1.2f, 1f));
            animator.setDuration(150);
            animator.setInterpolator(new AccelerateInterpolator());
            animator.start();
        }
    }

}
