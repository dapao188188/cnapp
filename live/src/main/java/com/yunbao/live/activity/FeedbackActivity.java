package com.yunbao.live.activity;

import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.utils.KeyBoardUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.im.utils.CustomerServiceUtil;
import com.yunbao.live.R;
import android.os.Handler;

public class FeedbackActivity extends AbsActivity implements KeyBoardUtil.KeyBoardHeightListener {

    @Override
    protected void main() {
        setTitle(WordUtil.getString(R.string.feedback));
        // 直接进入聊天页（替代原意见反馈表单）
        CustomerServiceUtil.open(FeedbackActivity.this);
        // 延迟 finish：避免部分机型因过早 finish 导致跳转失败
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                finish();
            }
        }, 250);
        return;
    }

    @Override
    protected int getLayoutId() {
        return R.layout.activity_feedback;
    }

    @Override
    public void onKeyBoardHeightChanged(int keyboardHeight) {

    }
}