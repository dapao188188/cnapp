package com.yunbao.live.dialog;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.content.Intent;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.yunbao.common.dialog.AbsDialogFragment;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.live.bean.SearchUserBean;
import com.yunbao.live.dialog.FollowUserSelectDialogFragment;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.live.R;
import com.yunbao.live.adapter.ExchangePackageAdapter;
import com.yunbao.live.activity.VotesDiamondExchangeRecordActivity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by cxf on 2019/8/27.
 * 云票兑换钻石（自兑/代兑）
 */

public class OneExchangeGiftConfirmFragment extends AbsDialogFragment implements View.OnClickListener {

    private TextView mTvConfirmExchange;
    private TextView mTvCancelExchange;
    private EditText mEtTargetUid;
    private TextView mTvExchangeTips;
    private OnClickListener mListener;

    private TextView mTvCurrentVotes;
    private TextView mBtnExchangeRecord;
    private View mGroupTargetUser;
    private TextView mBtnChooseFollowed;
    private RadioGroup mRgTab;
    private RadioButton mRbSelf;
    private RadioButton mRbOther;
    private RecyclerView mRvPackages;
    private ExchangePackageAdapter mPackageAdapter;

    // 规则展示用：1000云票=940钻石
    private static final BigDecimal VOTES_TO_DIAMOND_RATE = new BigDecimal("0.94");

    @Override
    protected int getLayoutId() {
        return R.layout.dialog_one_exchange_gift_confirm;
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
        // 旧版固定宽高在小屏/大字体下会裁剪内容，改成自适应高度 + 按屏宽计算
        int screenW = getResources().getDisplayMetrics().widthPixels;
        params.width = (int) (screenW * 0.88f);
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = Gravity.CENTER;
        window.setAttributes(params);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        mTvConfirmExchange = findViewById(R.id.tv_confirm_exchange);
        mTvConfirmExchange.setOnClickListener(this);
        mTvCancelExchange = findViewById(R.id.tv_cancel_exchange);
        mTvCancelExchange.setOnClickListener(this);
        mTvExchangeTips = findViewById(R.id.tv_exchange_tips);
        mTvCurrentVotes = findViewById(R.id.tv_current_votes);
        mBtnExchangeRecord = findViewById(R.id.btn_exchange_record);
        if (mBtnExchangeRecord != null) {
            mBtnExchangeRecord.setOnClickListener(this);
        }
        mGroupTargetUser = findViewById(R.id.group_target_user);
        mEtTargetUid = findViewById(R.id.et_target_uid);
        mBtnChooseFollowed = findViewById(R.id.btn_choose_followed);
        if (mBtnChooseFollowed != null) {
            mBtnChooseFollowed.setOnClickListener(this);
        }
        mRgTab = findViewById(R.id.rg_exchange_tab);
        mRbSelf = findViewById(R.id.rb_exchange_self);
        mRbOther = findViewById(R.id.rb_exchange_other);
        if (mRgTab != null) {
            mRgTab.setOnCheckedChangeListener((group, checkedId) -> updateTabUI());
        }
        mRvPackages = findViewById(R.id.rv_exchange_packages);
        if (mRvPackages != null) {
            mRvPackages.setLayoutManager(new GridLayoutManager(getContext(), 3));
            mPackageAdapter = new ExchangePackageAdapter(getContext());
            mRvPackages.setAdapter(mPackageAdapter);
            mPackageAdapter.setList(buildDefaultPackages());
        }
        updateTabUI();
        updateCurrentVotesUI();
    }

    @Override
    public void onResume() {
        super.onResume();
        // 直播中云票余额会实时变化，但本弹窗展示依赖 CommonAppConfig 缓存；
        // 在 onResume() 里刷新一次，确保打开/返回弹窗时展示最新余额。
        updateCurrentVotesUI();
    }

    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.tv_cancel_exchange) {
            if (mListener != null) {
                mListener.onCancel(this);
            }
        } else if (i == R.id.tv_confirm_exchange) {
            if (mListener != null) {
                mListener.onConfirm(this);
            }
        } else if (i == R.id.btn_choose_followed) {
            FollowUserSelectDialogFragment f = new FollowUserSelectDialogFragment();
            f.show(getChildFragmentManager(), FollowUserSelectDialogFragment.class.getSimpleName());
            f.setOnSelectListener(new FollowUserSelectDialogFragment.OnSelectListener() {
                @Override
                public void onSelect(SearchUserBean bean) {
                    if (bean == null) {
                        return;
                    }
                    if (mEtTargetUid != null) {
                        mEtTargetUid.setText(String.valueOf(bean.getId()));
                        mEtTargetUid.setSelection(mEtTargetUid.getText().length());
                    }
                }
            });
        } else if (i == R.id.btn_exchange_record) {
            // 兑换记录（默认今天全部+合计；支持日期/已关注用户筛选）
            try {
                if (getContext() != null) {
                    startActivity(new Intent(getContext(), VotesDiamondExchangeRecordActivity.class));
                }
            } catch (Exception ignore) {
            }
        }
    }

    public void setOnClickListener(OnClickListener listener) {
        mListener = listener;
    }

    /**
     * 可选：输入用户ID。不填则返回空字符串，表示默认给自己。
     */
    public String getTargetUid() {
        return mEtTargetUid == null ? "" : mEtTargetUid.getText().toString().trim();
    }

    /**
     * 必选：兑换套餐（云票->钻石）
     */
    public ExchangePackageAdapter.ExchangePackage getSelectedPackage() {
        return mPackageAdapter == null ? null : mPackageAdapter.getSelected();
    }

    public boolean isProxyMode() {
        return mRbOther != null && mRbOther.isChecked();
    }

    private void updateTabUI() {
        boolean proxy = isProxyMode();
        if (mGroupTargetUser != null) {
            mGroupTargetUser.setVisibility(proxy ? View.VISIBLE : View.GONE);
        }
    }

    private void updateCurrentVotesUI() {
        if (mTvCurrentVotes == null) {
            return;
        }
        String votes = "0";
        try {
            if (CommonAppConfig.getInstance().getUserBean() != null) {
                votes = CommonAppConfig.getInstance().getUserBean().getVotes();
            }
        } catch (Exception ignore) {
        }
        mTvCurrentVotes.setText("当前云票：" + com.yunbao.common.utils.StringUtil.formatVotes(votes));
    }

    private List<ExchangePackageAdapter.ExchangePackage> buildDefaultPackages() {
        // 你的固定档位（云票->钻石）
        List<ExchangePackageAdapter.ExchangePackage> list = new ArrayList<>();
        list.add(new ExchangePackageAdapter.ExchangePackage(31900, 30000));
        list.add(new ExchangePackageAdapter.ExchangePackage(72300, 68000));
        list.add(new ExchangePackageAdapter.ExchangePackage(125500, 118000));
        list.add(new ExchangePackageAdapter.ExchangePackage(348900, 328000));
        list.add(new ExchangePackageAdapter.ExchangePackage(553100, 520000));
        list.add(new ExchangePackageAdapter.ExchangePackage(1397800, 1314000));
        list.add(new ExchangePackageAdapter.ExchangePackage(3510600, 3300000));
        list.add(new ExchangePackageAdapter.ExchangePackage(5319100, 5000000));
        list.add(new ExchangePackageAdapter.ExchangePackage(10638200, 10000000));
        return list;
    }

    public interface OnClickListener {

        void onCancel(DialogFragment dialogFragment);

        void onConfirm(DialogFragment dialogFragment);

    }

}
