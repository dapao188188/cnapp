package com.yunbao.mall.activity;

import android.app.Dialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import android.view.View;
import android.widget.TextView;

import com.alibaba.fastjson.JSON;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.bean.GoodsBean;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.mall.R;
import com.yunbao.mall.adapter.GoodsCollectAdapter;
import com.yunbao.mall.http.MallHttpConsts;
import com.yunbao.mall.http.MallHttpUtil;
import androidx.core.content.ContextCompat;

import java.util.Arrays;
import java.util.List;

/**
 * 商品收藏
 */
public class GoodsCollectActivity extends AbsActivity implements View.OnClickListener {

    private CommonRefreshView mRefreshView;
    private GoodsCollectAdapter mAdapter;
    private TextView mBtnOption;
    private boolean mCanDelete;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_goods_collect;
    }

    @Override
    protected void main() {
        setTitle(WordUtil.getString(R.string.mall_394));
        // 统一使用 cyber 标题栏右侧入口（tv_record）作为“管理/删除”按钮
        View titleBar = findViewById(R.id.title_bar);
        if (titleBar != null) {
            mBtnOption = titleBar.findViewById(R.id.tv_record);
            View divider = titleBar.findViewById(R.id.v_right_divider);
            if (divider != null) {
                divider.setVisibility(View.VISIBLE);
            }
        }
        if (mBtnOption != null) {
            mBtnOption.setVisibility(View.VISIBLE);
            mBtnOption.setText(R.string.manage);
            // 方案A：默认“管理”更克制
            mBtnOption.setTextColor(ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_text_secondary));
            mBtnOption.setOnClickListener(this);
        }
        mRefreshView = findViewById(R.id.refreshView);
        // 方案A：极简空状态
        mRefreshView.setEmptyLayoutId(com.yunbao.common.R.layout.view_empty_minimal);
        mRefreshView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<GoodsBean>() {
            @Override
            public RefreshAdapter<GoodsBean> getAdapter() {
                if (mAdapter == null) {
                    mAdapter = new GoodsCollectAdapter(mContext);
                }
                return mAdapter;
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                MallHttpUtil.getGoodsCollect(p, callback);
            }

            @Override
            public List<GoodsBean> processData(String[] info) {
                return JSON.parseArray(Arrays.toString(info), GoodsBean.class);
            }

            @Override
            public void onRefreshSuccess(List<GoodsBean> list, int listCount) {

            }

            @Override
            public void onRefreshFailure() {

            }

            @Override
            public void onLoadMoreSuccess(List<GoodsBean> loadItemList, int loadItemCount) {

            }

            @Override
            public void onLoadMoreFailure() {

            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mRefreshView != null) {
            mRefreshView.initData();
        }
    }

    @Override
    protected void onDestroy() {
        MallHttpUtil.cancel(MallHttpConsts.GET_GOODS_COLLECT);
        MallHttpUtil.cancel(MallHttpConsts.DELETE_GOODS_COLLECT);
        super.onDestroy();
    }

    public void setCanDelete(boolean canDelete) {
        mCanDelete = canDelete;
        if (mBtnOption != null) {
            mBtnOption.setText(canDelete ? R.string.delete : R.string.manage);
            // 方案A：进入删除态才稍微更醒目
            int c = ContextCompat.getColor(mContext,
                    canDelete ? com.yunbao.common.R.color.cyber_dialog_text_primary : com.yunbao.common.R.color.cyber_dialog_text_secondary);
            mBtnOption.setTextColor(c);
        }
    }

    @Override
    public void onClick(View v) {
        if (mAdapter != null) {
            if (mCanDelete) {
                new DialogUitl.Builder(mContext)
                        .setContent(WordUtil.getString(R.string.a_083))
                        .setCancelable(true)
                        .setIsHideTitle(true)
                        .setBackgroundDimEnabled(true)
                        .setClickCallback(new DialogUitl.SimpleCallback2() {
                            @Override
                            public void onCancelClick() {
                                mAdapter.setShowCheck(false);
                                setCanDelete(false);
                            }

                            @Override
                            public void onConfirmClick(Dialog dialog, String content) {
                                setCanDelete(false);
                                MallHttpUtil.deleteGoodsCollect(mAdapter.getCheckedId(), new HttpCallback() {
                                    @Override
                                    public void onSuccess(int code, String msg, String[] info) {
                                        if (code == 0) {
                                            if (mRefreshView != null) {
                                                mRefreshView.initData();
                                            }
                                        }
                                        ToastUtil.show(msg);
                                    }
                                });
                            }


                        })
                        .build()
                        .show();


            } else {
                mAdapter.toggleShowCheck();
            }
        }
    }
}
