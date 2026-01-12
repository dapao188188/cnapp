package com.yunbao.live.dialog;

import android.os.Bundle;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.yunbao.common.dialog.AbsDialogFragment;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.live.R;

/**
 * 幸运哈利游戏弹窗 - 新版UI
 */
public class LiveHarryGameFragmentNew extends AbsDialogFragment {

    // View 引用
    private TextView tvPrizeAmount;
    private ProgressBar progressBar;
    private TextView tvProgressPercent;
    private TextView tvProgressRemaining;
    private TextView tvCountdown;
    private RecyclerView recyclerGifts;
    private ChipGroup chipGroupQuantity;
    private EditText etCustomQuantity;
    private TextView btnSendGift;

    // 数据
    private String mLiveUid;
    private String mStream;
    private int mSelectedQuantity = 1;

    @Override
    protected int getLayoutId() {
        return R.layout.dialog_lucky_harry_game_new;
    }

    @Override
    protected int getDialogStyle() {
        return R.style.dialog2;
    }

    @Override
    protected boolean canCancel() {
        return true;
    }

    @Override
    protected void setWindowAttributes(Window window) {
        window.setWindowAnimations(R.style.bottomToTopAnim);
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.MATCH_PARENT;
        params.gravity = Gravity.BOTTOM;
        window.setAttributes(params);
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        
        // 获取参数
        Bundle bundle = getArguments();
        if (bundle != null) {
            mLiveUid = bundle.getString("liveuid");
            mStream = bundle.getString("stream");
        }
        
        initView();
        loadTestData();
    }

    private void initView() {
        // 初始化所有 View
        tvPrizeAmount = findViewById(R.id.tv_prize_amount);
        progressBar = findViewById(R.id.progress_bar);
        tvProgressPercent = findViewById(R.id.tv_progress_percent);
        tvProgressRemaining = findViewById(R.id.tv_progress_remaining);
        tvCountdown = findViewById(R.id.tv_countdown);
        recyclerGifts = findViewById(R.id.recycler_gifts);
        chipGroupQuantity = findViewById(R.id.chip_group_quantity);
        etCustomQuantity = findViewById(R.id.et_custom_quantity);
        btnSendGift = findViewById(R.id.btn_send_gift);

        // 设置点击事件
        findViewById(R.id.btn_close).setOnClickListener(v -> dismiss());
        findViewById(R.id.btn_close_overlay).setOnClickListener(v -> dismiss());
        findViewById(R.id.btn_help).setOnClickListener(v -> showHelp());
        findViewById(R.id.btn_charge).setOnClickListener(v -> goCharge());
        findViewById(R.id.btn_my_records).setOnClickListener(v -> showMyRecords());
        findViewById(R.id.btn_game_rules).setOnClickListener(v -> showGameRules());
        btnSendGift.setOnClickListener(v -> sendGift());

        // 设置礼物列表
        setupGiftRecyclerView();

        // 设置数量选择
        setupQuantitySelection();
    }

    private void setupGiftRecyclerView() {
        GridLayoutManager layoutManager = new GridLayoutManager(mContext, 4);
        recyclerGifts.setLayoutManager(layoutManager);
        
        // TODO: 后续添加真实数据的 Adapter
        // HarryGiftAdapter adapter = new HarryGiftAdapter(mGiftList);
        // recyclerGifts.setAdapter(adapter);
    }

    private void setupQuantitySelection() {
        chipGroupQuantity.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chip_qty_1) {
                mSelectedQuantity = 1;
                etCustomQuantity.setEnabled(false);
            } else if (checkedId == R.id.chip_qty_10) {
                mSelectedQuantity = 10;
                etCustomQuantity.setEnabled(false);
            } else if (checkedId == R.id.chip_qty_52) {
                mSelectedQuantity = 52;
                etCustomQuantity.setEnabled(false);
            } else if (checkedId == R.id.chip_qty_99) {
                mSelectedQuantity = 99;
                etCustomQuantity.setEnabled(false);
            } else if (checkedId == R.id.chip_qty_520) {
                mSelectedQuantity = 520;
                etCustomQuantity.setEnabled(false);
            } else if (checkedId == R.id.chip_qty_custom) {
                etCustomQuantity.setEnabled(true);
                etCustomQuantity.requestFocus();
            }
            updateSendButton();
        });
    }

    private void updateSendButton() {
        // 暂时显示默认文本
        btnSendGift.setText("🎁 送出礼物");
        btnSendGift.setEnabled(true);
    }

    private void sendGift() {
        ToastUtil.show("送礼功能待接入");
        // TODO: 调用真实的送礼接口
    }

    private void showHelp() {
        ToastUtil.show("帮助说明");
    }

    private void goCharge() {
        ToastUtil.show("跳转充值");
    }

    private void showMyRecords() {
        ToastUtil.show("我的记录");
    }

    private void showGameRules() {
        ToastUtil.show("游戏规则");
    }

    // 加载测试数据
    private void loadTestData() {
        // 显示测试数据
        tvPrizeAmount.setText("9,937,000");
        progressBar.setProgress(75);
        tvProgressPercent.setText("75%");
        tvProgressRemaining.setText("还差 2,463,000 即可开奖");
        tvCountdown.setText("00:52");
    }

    // 更新神龙信息（供外部调用）
    public void updateDragonInfo(int current, int total) {
        if (tvPrizeAmount == null) return;
        
        tvPrizeAmount.setText(String.format("%,d", total));
        
        int progress = (int) ((current * 100.0f) / total);
        progressBar.setProgress(progress);
        tvProgressPercent.setText(progress + "%");
        
        int remaining = total - current;
        tvProgressRemaining.setText(String.format("还差 %,d 即可开奖", remaining));
    }

    // 更新倒计时（供外部调用）
    public void updateCountdown(int seconds) {
        if (tvCountdown == null) return;
        tvCountdown.setText(String.format("%02d:%02d", seconds / 60, seconds % 60));
    }
}
