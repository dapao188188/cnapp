package com.yunbao.live.dialog;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSON;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.dialog.AbsDialogFragment;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.http.HttpClient;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.live.R;
import com.yunbao.live.adapter.FollowUserSelectAdapter;
import com.yunbao.live.bean.SearchUserBean;

import java.util.Arrays;
import java.util.List;

/**
 * 选择已关注用户（用于代兑时快速选择 toUid）
 */
public class FollowUserSelectDialogFragment extends AbsDialogFragment implements View.OnClickListener {

    private RecyclerView mRecyclerView;
    private FollowUserSelectAdapter mAdapter;
    private OnSelectListener mOnSelectListener;

    @Override
    protected int getLayoutId() {
        return R.layout.dialog_follow_user_select;
    }

    @Override
    protected int getDialogStyle() {
        return R.style.dialog;
    }

    @Override
    protected boolean canCancel() {
        return true;
    }

    @Override
    protected void setWindowAttributes(Window window) {
        WindowManager.LayoutParams params = window.getAttributes();
        int screenW = getResources().getDisplayMetrics().widthPixels;
        params.width = (int) (screenW * 0.9f);
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = Gravity.CENTER;
        window.setAttributes(params);
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        mRecyclerView = findViewById(R.id.recyclerView);
        mRecyclerView.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false));
        mAdapter = new FollowUserSelectAdapter(getContext());
        mRecyclerView.setAdapter(mAdapter);
        mAdapter.setOnItemClickListener((bean, position) -> {
            if (mOnSelectListener != null) {
                mOnSelectListener.onSelect(bean);
            }
            dismiss();
        });
        View close = findViewById(R.id.btn_close);
        if (close != null) {
            close.setOnClickListener(this);
        }
        loadData();
    }

    private void loadData() {
        // 拉第一页关注列表即可（足够做“快速选择”）；如后续需要分页再扩展
        HttpClient.getInstance().get("User.getFollowsList", "live_follow_select")
                .params("uid", CommonAppConfig.getInstance().getUid())
                .params("touid", CommonAppConfig.getInstance().getUid())
                .params("p", 1)
                .execute(new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code != 0) {
                            ToastUtil.show(msg);
                            return;
                        }
                        List<SearchUserBean> list = JSON.parseArray(Arrays.toString(info), SearchUserBean.class);
                        mAdapter.setList(list);
                    }
                });
    }

    public void setOnSelectListener(OnSelectListener l) {
        mOnSelectListener = l;
    }

    @Override
    public void onClick(View v) {
        dismiss();
    }

    public interface OnSelectListener {
        void onSelect(SearchUserBean bean);
    }
}


