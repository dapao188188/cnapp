package com.yunbao.main.views;

import android.app.Dialog;
import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.JsonUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.live.dialog.OneExchangeGiftConfirmFragment;
import com.yunbao.live.http.LiveHttpUtil;
import com.yunbao.main.R;
import com.yunbao.main.bean.IncomeBean;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import java.util.Arrays;
import java.util.List;

/**
 * 我的收益-云票Tab
 */
public class CloudTicketIncomeViewHolder extends AbsCommonViewHolder implements View.OnClickListener {

    // 自兑一键兑换：按手续费（0.94）将“当前可兑换云票”换算为钻石，再走新接口（含2%钻石奖励）
    private static final double SELF_EXCHANGE_FEE_RATE = 0.94d;

    private TextView content;
    private TextView content1;
    private TextView content2;
    private TextView content3;
    private TextView content4;
    private TextView content5;
    private TextView mTvProxyExchange;
    private Dialog mDialog;
    private int mCurExchangeableVotes; // list[3] 当前可兑换云票（整数）

    public CloudTicketIncomeViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
        secondInit();
    }

    public CloudTicketIncomeViewHolder(Context context, ViewGroup parentView, int type) {
        super(context, parentView);
        secondInit();
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_cloud_ticket_income;
    }

    @Override
    public void init() {

    }

    private void secondInit() {
        content = findViewById(R.id.content);
        content1 = findViewById(R.id.content1);
        content2 = findViewById(R.id.content2);
        content3 = findViewById(R.id.content3);
        content4 = findViewById(R.id.content4);
        content5 = findViewById(R.id.content5);
        findViewById(R.id.tv_one_exchange).setOnClickListener(this);
        mTvProxyExchange = findViewById(R.id.tv_proxy_exchange);
        if (mTvProxyExchange != null) {
            mTvProxyExchange.setOnClickListener(this);
        }
        updateProxyExchangeBtnVisibility();
        loadData();
    }

    public void loadData() {
        MainHttpUtil.getDataByfaq(Constants.WITHDRAWAL_CLOUD_TICKET, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    if (info.length > 0) {
                        List<IncomeBean> list = JsonUtil.getJsonToList(Arrays.toString(info), IncomeBean.class);
                        content.setText(String.valueOf((int) list.get(0).getNumber()));
                        content1.setText(String.valueOf((int) list.get(1).getNumber()));
                        content2.setText(String.valueOf((int) list.get(2).getNumber()));
                        mCurExchangeableVotes = (int) list.get(3).getNumber();
                        content3.setText(String.valueOf(mCurExchangeableVotes));
                        content4.setText(String.valueOf((int) list.get(4).getNumber()));
                        content5.setText(String.valueOf((int) list.get(5).getNumber()));
                    }
                } else {
                    ToastUtil.show(msg);
                }
            }
        });
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.tv_one_exchange) {
            doExchangeVotes();
        } else if (id == R.id.tv_proxy_exchange) {
            openProxyExchangeDialog();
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

    private void doExchangeVotes() {
        if (mCurExchangeableVotes <= 0) {
            ToastUtil.show("暂无可兑换云票");
            return;
        }
        // 将“可兑换云票”按费率换算成“请求兑换钻石数”
        // D = floor(V * 0.94)，保证 votesCost = ceil(D/0.94) <= V
        final int diamond = (int) Math.floor(mCurExchangeableVotes * SELF_EXCHANGE_FEE_RATE);
        if (diamond <= 0) {
            ToastUtil.show("可兑换云票不足");
            return;
        }

        // 你确认的自兑规则：扣手续费后 + 奖励 2% 钻石（按“本次扣掉的云票”口径）
        // 这里展示预估：基础钻石 = floor(V*0.94)，奖励钻石 = round(V*0.02)，预计到账 = 基础 + 奖励
        final int bonusDiamond = (int) Math.round(mCurExchangeableVotes * 0.02d);
        final int finalDiamond = diamond + bonusDiamond;
        String tip = "本次将消耗可兑换云票：" + mCurExchangeableVotes
                + "\n基础到账钻石 = floor(云票×0.94) = " + diamond
                + "\n额外奖励钻石 = round(云票×0.02) = " + bonusDiamond
                + "\n预计总到账钻石 = " + finalDiamond
                + "\n\n是否确认兑换？";
        DialogUitl.showSimpleDialog(mContext, tip, new DialogUitl.SimpleCallback() {
            @Override
            public void onConfirmClick(Dialog dialog, String content) {
                dialog.dismiss();
                showLoadingDialog();
                // 自兑：to_uid 传空（给自己）。服务端需按“自兑规则”计算：奖励按扣云票×2%（与你给的例子一致）
                LiveHttpUtil.votesToDiamondExchange("", 0, "", String.valueOf(diamond), new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        ToastUtil.show(msg);
                        dismissLoadingDialog();
                        if (code == 0) {
                            loadData();
                            // 兑换成功后刷新用户信息（用于“我的”页云票/钻石实时刷新）
                            try {
                                MainHttpUtil.getBaseInfo(new com.yunbao.common.interfaces.CommonCallback<com.yunbao.common.bean.UserBean>() {
                                    @Override
                                    public void callback(com.yunbao.common.bean.UserBean bean) {
                                        // no-op
                                    }
                                });
                            } catch (Throwable ignore) {
                            }
                        }
                    }

                    @Override
                    public void onError() {
                        dismissLoadingDialog();
                    }
                });
            }
        });
    }

    /**
     * 认证主播：显示“兑换（给他人）”按钮
     */
    private void updateProxyExchangeBtnVisibility() {
        if (mTvProxyExchange == null) {
            return;
        }
        mTvProxyExchange.setVisibility(isApprovedAnchorUser() ? View.VISIBLE : View.GONE);
    }

    private boolean isApprovedAnchorUser() {
        String userInfoJson = SpUtil.getInstance().getStringValue(SpUtil.USER_INFO);
        if (TextUtils.isEmpty(userInfoJson)) {
            return false;
        }
        JSONObject obj;
        try {
            obj = JSON.parseObject(userInfoJson);
        } catch (Exception e) {
            return false;
        }
        if (obj == null) {
            return false;
        }
        // 服务端 getBaseInfo 明确返回 isauth：1=认证通过主播
        return obj.getIntValue("isauth") == 1;
    }

    /**
     * 代兑给他人（云票 -> 钻石），复用同一套弹窗 UI
     */
    private void openProxyExchangeDialog() {
        if (!(mContext instanceof FragmentActivity)) {
            ToastUtil.show("当前页面不支持弹窗");
            return;
        }
        if (!isApprovedAnchorUser()) {
            ToastUtil.show("仅认证主播可使用该功能");
            return;
        }
        OneExchangeGiftConfirmFragment fragment = new OneExchangeGiftConfirmFragment();
        fragment.show(((FragmentActivity) mContext).getSupportFragmentManager(),
                OneExchangeGiftConfirmFragment.class.getSimpleName());
        fragment.setOnClickListener(new OneExchangeGiftConfirmFragment.OnClickListener() {
            @Override
            public void onCancel(DialogFragment dialogFragment) {
                dialogFragment.dismiss();
            }

            @Override
            public void onConfirm(DialogFragment dialogFragment) {
                String toUid = "";
                if (dialogFragment instanceof OneExchangeGiftConfirmFragment) {
                    OneExchangeGiftConfirmFragment f = (OneExchangeGiftConfirmFragment) dialogFragment;
                    // 收款用户（可空 -> 默认自己）
                    toUid = f.getTargetUid();
                    com.yunbao.live.adapter.ExchangePackageAdapter.ExchangePackage pkg = f.getSelectedPackage();
                    if (pkg == null) {
                        ToastUtil.show("请选择兑换套餐");
                        return;
                    }
                    String diamond = String.valueOf(pkg.diamond);
                    // 兼容：输入法可能产生全角/Unicode数字；粘贴可能带空格/换行
                    if (!TextUtils.isEmpty(toUid)) {
                        toUid = toUid.replaceAll("\\\\s+", "");
                    }
                    if (!TextUtils.isEmpty(toUid) && !android.text.TextUtils.isDigitsOnly(toUid)) {
                        ToastUtil.show("请输入正确的用户ID");
                        return;
                    }
                    // 非直播场景：stream 传空，仅用于后端追溯（可选）
                    LiveHttpUtil.votesToDiamondExchange("", 0, toUid, diamond, new HttpCallback() {
                        @Override
                        public void onSuccess(int code, String msg, String[] info) {
                            ToastUtil.show(msg);
                            if (code == 0) {
                                dialogFragment.dismiss();
                                // 兑换成功后刷新云票概览
                                loadData();
                                // 同时刷新 userBean（云票余额/钻石等），方便全局显示
                                // 失败也不影响主流程
                                try {
                                    com.yunbao.main.http.MainHttpUtil.getBaseInfo(new com.yunbao.common.interfaces.CommonCallback<com.yunbao.common.bean.UserBean>() {
                                        @Override
                                        public void callback(com.yunbao.common.bean.UserBean bean) {
                                            // no-op
                                        }
                                    });
                                } catch (Throwable ignore) {
                                }
                            }
                        }
                    });
                    return;
                }
            }
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        MainHttpUtil.cancel(MainHttpConsts.GET_COIN_CHANGE_VOTES);
        MainHttpUtil.cancel(MainHttpConsts.GET_DATA_BY_FAQ);
        dismissLoadingDialog();
    }

}
