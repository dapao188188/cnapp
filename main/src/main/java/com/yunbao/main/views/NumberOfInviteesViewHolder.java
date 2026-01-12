package com.yunbao.main.views;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.viewpager.widget.ViewPager;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.Constants;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.adapter.ViewPagerAdapter;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.custom.ItemDecoration;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.pay.paypal.PaypalBuilder;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.JsonUtil;
import com.yunbao.common.utils.LanguageUtil;
import com.yunbao.common.utils.ScreenDimenUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.main.R;
import com.yunbao.main.adapter.IncomeSummaryAdapter;
import com.yunbao.main.adapter.NumberOfInviteesAdapter;
import com.yunbao.main.bean.IncomeBean;
import com.yunbao.main.bean.IncomeSummaryBean;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import net.lucode.hackware.magicindicator.MagicIndicator;
import net.lucode.hackware.magicindicator.ViewPagerHelper;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.CommonNavigator;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.abs.CommonNavigatorAdapter;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.abs.IPagerIndicator;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.abs.IPagerTitleView;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.indicators.LinePagerIndicator;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.titles.ColorTransitionPagerTitleView;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.titles.SimplePagerTitleView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 我的收益-受邀用户Tab
 */
public class NumberOfInviteesViewHolder extends AbsCommonViewHolder implements View.OnClickListener {

    private final List<Button> buttons = new ArrayList<>();
    private Button selectedButton = null;
    private int queryType = 1;
    private TextView head_content1;
    private TextView head_content2;
    private TextView head_content3;
    private TextView head_content4;
    private TextView head_content5;
    private TextView head_content6;
    private TextView content;
    private TextView content1;
    private TextView content2;
    private TextView content3;
    private TextView content4;
    private TextView content5;

    public NumberOfInviteesViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
        secondInit();
    }

    public NumberOfInviteesViewHolder(Context context, ViewGroup parentView, int type) {
        super(context, parentView);
        secondInit();
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_number_of_invitees_income;
    }

    @Override
    public void init() {

    }

    private void secondInit() {
        head_content1 = findViewById(R.id.head_content1);
        head_content2 = findViewById(R.id.head_content2);
        head_content3 = findViewById(R.id.head_content3);
        head_content4 = findViewById(R.id.head_content4);
        head_content5 = findViewById(R.id.head_content5);
        head_content6 = findViewById(R.id.head_content6);
        content = findViewById(R.id.content);
        content1 = findViewById(R.id.content1);
        content2 = findViewById(R.id.content2);
        content3 = findViewById(R.id.content3);
        content4 = findViewById(R.id.content4);
        content5 = findViewById(R.id.content5);

        int[] ids = { R.id.btn_yesterday, R.id.btn_today, R.id.btn_this_week, R.id.btn_last_week, R.id.btn_this_month };
        for (int i = 0; i < ids.length; i++) {
            Button btn = findViewById(ids[i]);
            buttons.add(btn);
            btn.setSelected(false);
            int finalI = i;
            btn.setOnClickListener(v -> {
                if (selectedButton != null) {
                    selectedButton.setSelected(false);
                }
                btn.setSelected(true);
                selectedButton = btn;
                queryType = finalI;
                loadData();
            });
        }

        // 默认选中第二个按钮（索引为 1）
        selectedButton = buttons.get(1);
        selectedButton.setSelected(true);
    }

    public void loadData() {
        MainHttpUtil.appAgentInviteData(queryType, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    if (info.length > 0) {
                        JSONObject obj = JSON.parseObject(info[0]);
                        head_content1.setText(obj.getString("useless_num"));
                        head_content2.setText(obj.getString("first_charge"));
                        head_content3.setText(obj.getString("charge_num"));
                        head_content4.setText(obj.getString("charge_money"));
                        head_content5.setText(obj.getString("invite_money"));
                        head_content6.setText(obj.getString("reward"));
                        content.setText(obj.getString("total_register_num"));
                        content1.setText(obj.getString("total_useless_num"));
                        content2.setText(obj.getString("total_charge_money"));
                        content3.setText(obj.getString("total_reward"));
                        content4.setText(obj.getString("total_no_reward"));
                        content5.setText(obj.getString("total_yes_reward"));
                    }
                } else {
                    ToastUtil.show(msg);
                }
            }
        });
    }

    @Override
    public void onClick(View v) {

    }

    @Override
    public void onDestroy() {
        MainHttpUtil.cancel(MainHttpConsts.APP_AGENT_INVITEDATA);
        super.onDestroy();
    }

}
