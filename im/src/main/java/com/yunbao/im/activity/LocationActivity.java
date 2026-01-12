package com.yunbao.im.activity;

import android.app.Activity;
import android.content.Intent;
import android.view.View;

import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.im.R;

/**
 * 已移除腾讯地图/定位 SDK，位置发送功能降级为不可用。
 * 该页面仅用于兜底：避免聊天界面点击“位置”直接崩溃。
 */
public class LocationActivity extends AbsActivity implements View.OnClickListener {

    @Override
    protected int getLayoutId() {
        return R.layout.activity_location_stub;
    }

    @Override
    protected void main() {
        View btn = findViewById(R.id.btn_close);
        if (btn != null) {
            btn.setOnClickListener(this);
        }
    }

    @Override
    public void onClick(View v) {
        // 直接返回取消
        setResult(Activity.RESULT_CANCELED, new Intent().putExtra(Constants.ADDRESS, ""));
        finish();
    }
}


