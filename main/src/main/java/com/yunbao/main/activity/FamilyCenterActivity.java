package com.yunbao.main.activity;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.view.View;

import androidx.recyclerview.widget.LinearLayoutManager;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.http.StringHttpCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.JsonUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.main.R;
import com.yunbao.main.adapter.FamilyRecommendAdapter;
import com.yunbao.main.bean.FamilyRecommendBean;
import com.yunbao.main.http.FamilyHttpUtil;

import java.util.Arrays;
import java.util.List;

/**
 * 家族中心（原生）
 * 替代 H5 /appapi/Family/index
 */
public class FamilyCenterActivity extends AbsActivity {

    private CommonRefreshView mRefreshView;
    private FamilyRecommendAdapter mAdapter;

    @Override
    protected boolean isStatusBarWhite() {
        return true;
    }

    @Override
    protected int getLayoutId() {
        return R.layout.activity_family_center;
    }

    @Override
    protected void main() {
        setTitle(WordUtil.getString(R.string.family_title));

        View tvRight = findViewById(R.id.tv_record);
        if (tvRight instanceof android.widget.TextView) {
            ((android.widget.TextView) tvRight).setText(WordUtil.getString(R.string.a_064));
            tvRight.setVisibility(View.VISIBLE);
            tvRight.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(mContext, FamilyApplyActivity.class));
                }
            });
        }

        View btnReload = findViewById(R.id.btn_reload);
        if (btnReload != null) {
            btnReload.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mRefreshView != null) {
                        mRefreshView.initData();
                    }
                }
            });
        }

        mRefreshView = findViewById(R.id.refreshView);
        mRefreshView.setEmptyLayoutId(R.layout.view_no_data_family_center);
        mRefreshView.setBackgroundColor(0x00000000);
        mRefreshView.setClipToPadding(false);
        mRefreshView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<FamilyRecommendBean>() {
            @Override
            public com.yunbao.common.adapter.RefreshAdapter<FamilyRecommendBean> getAdapter() {
                if (mAdapter == null) {
                    mAdapter = new FamilyRecommendAdapter(mContext);
                    mAdapter.setActionListener(new FamilyRecommendAdapter.ActionListener() {
                        @Override
                        public void onJoinClick(FamilyRecommendBean bean) {
                            if (!checkLogin()) return;
                            if (bean == null) return;
                            doJoin(bean);
                        }

                        @Override
                        public void onItemClick(FamilyRecommendBean bean) {
                            // 先复用已赛博化的 H5 详情（后续可继续全原生）
                            String url = com.yunbao.common.CommonAppConfig.HOST
                                    + "/appapi/Family/detail?familyid=" + bean.getId();
                            FamilyActivity.forward(mContext, url);
                        }
                    });
                }
                return mAdapter;
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                FamilyHttpUtil.getIndexData(p, callback);
            }

            @Override
            public List<FamilyRecommendBean> processData(String[] info) {
                return JsonUtil.getJsonToList(Arrays.toString(info), FamilyRecommendBean.class);
            }

            @Override
            public void onRefreshSuccess(List<FamilyRecommendBean> list, int listCount) {
            }

            @Override
            public void onRefreshFailure() {
            }

            @Override
            public void onLoadMoreSuccess(List<FamilyRecommendBean> loadItemList, int loadItemCount) {
            }

            @Override
            public void onLoadMoreFailure() {
            }
        });
        mRefreshView.initData();
    }

    private void doJoin(final FamilyRecommendBean bean) {
        new DialogUitl.Builder(mContext)
                .setContent(WordUtil.getString(R.string.family_join_confirm))
                .setCancelable(true)
                .setIsHideTitle(true)
                .setBackgroundDimEnabled(true)
                .setClickCallback(new DialogUitl.SimpleCallback() {
                    @Override
                    public void onConfirmClick(Dialog dialog, String content) {
                        FamilyHttpUtil.attendedAdd(bean.getId(), new StringHttpCallback() {
                            @Override
                            public void onSuccess(String responseStr) {
                                try {
                                    JSONObject obj = JSON.parseObject(responseStr);
                                    int code = obj.getIntValue("code");
                                    String msg = obj.getString("msg");
                                    if (msg != null) ToastUtil.show(msg);
                                    if (code == 0) {
                                        // 申请中
                                        bean.setIsstatus(0);
                                        if (mAdapter != null) {
                                            mAdapter.notifyDataSetChanged();
                                        }
                                    }
                                } catch (Exception e) {
                                    ToastUtil.show(com.yunbao.common.R.string.load_failure);
                                }
                            }

                            @Override
                            public void onError(Throwable e) {
                                ToastUtil.show(com.yunbao.common.R.string.load_failure);
                            }
                        });
                    }
                }).build().show();
    }

    public static void forward(Context context) {
        context.startActivity(new Intent(context, FamilyCenterActivity.class));
    }
}


