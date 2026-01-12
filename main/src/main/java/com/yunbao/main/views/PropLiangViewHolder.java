package com.yunbao.main.views;

import android.app.Dialog;
import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.http.StringHttpCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.main.R;
import com.yunbao.main.adapter.PropLiangAdapter;
import com.yunbao.main.bean.PropLiangItemBean;
import com.yunbao.main.bean.PropMallIndexData;
import com.yunbao.main.http.PropMallHttpUtil;
import com.yunbao.main.utils.PropMallDataRepo;

import java.util.List;

public class PropLiangViewHolder extends AbsCommonViewHolder {

    private TextView mTvBalance;
    private RecyclerView mRv;
    private PropLiangAdapter mAdapter;

    private PropMallIndexData mData;
    private int mPage = 1;
    private boolean mLoadingMore;
    private boolean mCanLoadMore = true;

    public PropLiangViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_prop_liang;
    }

    @Override
    public void init() {
        mTvBalance = findViewById(R.id.tv_balance);
        mRv = findViewById(R.id.rv_liang);
        mRv.setLayoutManager(new GridLayoutManager(mContext, 2));
        mAdapter = new PropLiangAdapter(LayoutInflater.from(mContext));
        mRv.setAdapter(mAdapter);
        mAdapter.setOnItemClickListener(new PropLiangAdapter.OnItemClickListener() {
            @Override
            public void onClick(PropLiangItemBean bean) {
                onBuy(bean);
            }
        });
        mRv.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                if (dy <= 0) return;
                if (!mCanLoadMore || mLoadingMore) return;
                GridLayoutManager lm = (GridLayoutManager) recyclerView.getLayoutManager();
                if (lm == null) return;
                int last = lm.findLastVisibleItemPosition();
                if (last >= mAdapter.getItemCount() - 4) {
                    loadMore();
                }
            }
        });
    }

    @Override
    public void loadData() {
        if (!isFirstLoadData()) return;
        PropMallDataRepo.load(new PropMallDataRepo.Callback() {
            @Override
            public void onResult(PropMallIndexData data) {
                mData = data;
                bindData();
            }
        });
    }

    private void bindData() {
        if (mData == null) return;
        String coinName = mData.nameCoin == null ? "" : mData.nameCoin;
        String scoreName = mData.nameScore == null ? "" : mData.nameScore;
        mTvBalance.setText(mContext.getString(R.string.prop_balance_format, mData.userCoin, coinName, mData.userScore, scoreName));
        mAdapter.setNames(coinName, scoreName);
        mAdapter.setList(mData.liangList);
        mPage = 1;
        // 如果第一页不足 21 条，认为没有更多
        List<PropLiangItemBean> list = mData.liangList;
        mCanLoadMore = list != null && list.size() >= 21;
    }

    private void loadMore() {
        mLoadingMore = true;
        PropMallHttpUtil.getLiangMore(mPage + 1, new StringHttpCallback() {
            @Override
            public void onSuccess(String responseStr) {
                mLoadingMore = false;
                try {
                    JSONObject root = JSON.parseObject(responseStr);
                    int code = root.getIntValue("code");
                    if (code != 0) {
                        String msg = root.getString("msg");
                        if (!TextUtils.isEmpty(msg)) {
                            ToastUtil.show(msg);
                        }
                        mCanLoadMore = false;
                        return;
                    }
                    JSONObject info = root.getJSONObject("info");
                    JSONArray arr = info == null ? null : info.getJSONArray("list");
                    if (arr == null || arr.isEmpty()) {
                        mCanLoadMore = false;
                        return;
                    }
                    List<PropLiangItemBean> more = JSON.parseArray(arr.toJSONString(), PropLiangItemBean.class);
                    mPage++;
                    mAdapter.append(more);
                    // isscroll=0 表示没有更多
                    if (info != null && info.getIntValue("isscroll") == 0) {
                        mCanLoadMore = false;
                    }
                } catch (Exception e) {
                    mCanLoadMore = false;
                }
            }

            @Override
            public void onError(Throwable e) {
                mLoadingMore = false;
            }
        });
    }

    private void onBuy(final PropLiangItemBean bean) {
        if (mData == null || bean == null) return;
        final String coinName = mData.nameCoin == null ? "余额" : mData.nameCoin;
        final String scoreName = mData.nameScore == null ? "积分" : mData.nameScore;
        DialogUitl.showStringArrayDialog(mContext, new String[]{coinName, scoreName}, new DialogUitl.StringArrayDialogCallback() {
            @Override
            public void onItemClick(String text, int position) {
                final int type = (text != null && text.equals(scoreName)) ? 1 : 0;
                confirmBuy(bean, type);
            }
        });
    }

    private void confirmBuy(final PropLiangItemBean bean, final int type) {
        String title = mContext.getString(R.string.prop_confirm_buy_liang_title);
        String num = !TextUtils.isEmpty(bean.getLiang()) ? bean.getLiang() : bean.getName();
        String content = mContext.getString(R.string.prop_confirm_buy_liang_content, num);
        new DialogUitl.Builder(mContext)
                .setTitle(title)
                .setContent(content)
                .setCancelable(true)
                .setBackgroundDimEnabled(true)
                .setClickCallback(new DialogUitl.SimpleCallback() {
                    @Override
                    public void onConfirmClick(Dialog dialog, String content) {
                        doBuy(bean, type);
                    }
                })
                .build()
                .show();
    }

    private void doBuy(final PropLiangItemBean bean, int type) {
        PropMallHttpUtil.buyLiang(bean.getId(), type, new StringHttpCallback() {
            @Override
            public void onSuccess(String responseStr) {
                try {
                    JSONObject root = JSON.parseObject(responseStr);
                    int code = root.getIntValue("code");
                    String msg = root.getString("msg");
                    if (code == 0) {
                        JSONObject info = root.getJSONObject("info");
                        if (info != null && mData != null) {
                            mData.userCoin = info.getLongValue("coin");
                            mData.userScore = info.getLongValue("score");
                            bindData();
                        }
                    }
                    ToastUtil.show(msg);
                } catch (Exception e) {
                    ToastUtil.show(com.yunbao.common.R.string.load_failure);
                }
            }
        });
    }
}


