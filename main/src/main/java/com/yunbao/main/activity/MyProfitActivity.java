package com.yunbao.main.activity;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.viewpager.widget.ViewPager;
import com.yunbao.common.Constants;
import com.yunbao.common.HtmlConfig;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.activity.WebViewActivity;
import com.yunbao.common.adapter.ViewPagerAdapter;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.LanguageUtil;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.live.activity.VotesDiamondExchangeReceiveRecordActivity;
import com.yunbao.main.R;
import com.yunbao.main.views.CloudTicketIncomeViewHolder;
import com.yunbao.main.views.NumberOfInviteesViewHolder;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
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
import java.util.List;

/**
 * Created by cxf on 2018/10/20.
 */

public class MyProfitActivity extends AbsActivity implements View.OnClickListener {

    private String[] mIndicatorTitles;
    private TextView mTvRecord;
    private ViewPager mViewPager;
    private List<FrameLayout> mViewList;
    private AbsCommonViewHolder[] mViewHolders;
    private boolean mIsApprovedAnchor;

    @Override
    protected boolean isStatusBarWhite() {
        return true;
    }

    @Override
    protected int getLayoutId() {
        return R.layout.activity_my_profit;
    }

    @Override
    protected void main() {
        setTitle(WordUtil.getString(R.string.profit));

        mTvRecord = findViewById(R.id.tv_record);
        if (mTvRecord != null) {
            mTvRecord.setVisibility(View.VISIBLE);
        }
        mTvRecord.setOnClickListener(this);
        mViewPager = findViewById(R.id.viewPager);
        MagicIndicator indicator = findViewById(R.id.indicator);
        mViewPager.setOffscreenPageLimit(1);

        // 普通用户：不显示“直播云票”Tab，只保留“邀请用户”
        // 认证主播：保留“直播云票 + 邀请用户”
        mIsApprovedAnchor = isApprovedAnchorUser();
        if (mIsApprovedAnchor) {
            mIndicatorTitles = new String[] {
                    WordUtil.getString(R.string.live_cloud_ticket),
                    WordUtil.getString(R.string.invited_users),
            };
        } else {
            mIndicatorTitles = new String[] {
                    WordUtil.getString(R.string.invited_users),
            };
        }
        mViewHolders = new AbsCommonViewHolder[mIndicatorTitles.length];
        mViewList = new ArrayList<>(mIndicatorTitles.length);
        for (int i = 0; i < mIndicatorTitles.length; i++) {
            FrameLayout frameLayout = new FrameLayout(mContext);
            frameLayout.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            mViewList.add(frameLayout);
        }
        ViewPagerAdapter viewPagerAdapter = new ViewPagerAdapter(mViewList, mIndicatorTitles);
        mViewPager.setAdapter(viewPagerAdapter);
        mViewPager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {

            }

            @Override
            public void onPageSelected(int position) {
                loadPageData(position);
            }

            @Override
            public void onPageScrollStateChanged(int state) {

            }
        });

        CommonNavigator commonNavigator = new CommonNavigator(mContext);
        commonNavigator.setAdjustMode(true);
        commonNavigator.setAdapter(new CommonNavigatorAdapter() {

            @Override
            public int getCount() {
                return mIndicatorTitles.length;
            }

            @Override
            public IPagerTitleView getTitleView(Context context, final int index) {
                SimplePagerTitleView simplePagerTitleView = new ColorTransitionPagerTitleView(context);
                simplePagerTitleView.setNormalColor(ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_text_secondary));
                simplePagerTitleView.setSelectedColor(ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_accent));
                simplePagerTitleView.setText(mIndicatorTitles[index]);
                simplePagerTitleView.setTextSize(15);
                simplePagerTitleView.setGravity(Gravity.CENTER);
                Typeface tf = ResourcesCompat.getFont(mContext, R.font.home_title_font);
                simplePagerTitleView.setTypeface(tf, Typeface.NORMAL);
                simplePagerTitleView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (mViewPager != null) {
                            mViewPager.setCurrentItem(index);
                        }
                    }
                });
                return simplePagerTitleView;
            }

            @Override
            public IPagerIndicator getIndicator(Context context) {
                LinePagerIndicator linePagerIndicator = new LinePagerIndicator(context);
                linePagerIndicator.setMode(LinePagerIndicator.MODE_WRAP_CONTENT);
                linePagerIndicator.setLineWidth(DpUtil.dp2px(26));
                linePagerIndicator.setLineHeight(DpUtil.dp2px(3));
                linePagerIndicator.setRoundRadius(DpUtil.dp2px(2));
                linePagerIndicator.setColors(
                        ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_accent),
                        ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_accent_purple)
                );
                return linePagerIndicator;
            }

        });

        indicator.setNavigator(commonNavigator);
        ViewPagerHelper.bind(indicator, mViewPager);

        loadPageData(0);
    }

    /**
     * 更新右上角UI文本
     */
    private void updateTvRecordUI(String content) {
        mTvRecord.setText(content);
    }

    private void loadPageData(int position) {
        if (mViewList == null || mViewHolders == null) {
            return;
        }
        AbsCommonViewHolder vh = mViewHolders[position];
        if (vh == null) {
            FrameLayout parent = mViewList.get(position);
            if (mIsApprovedAnchor) {
                switch (position) {
                    case 1:
                        vh = new NumberOfInviteesViewHolder(mContext, parent);
                        updateTvRecordUI(WordUtil.getString(R.string.invitation_records));
                        break;
                    default:
                        vh = new CloudTicketIncomeViewHolder(mContext, parent);
                        updateTvRecordUI(WordUtil.getString(R.string.exchange_records));
                        break;
                }
            } else {
                // 普通用户：只保留邀请用户页；右上角固定为“兑换记录”（查看哪个主播给自己兑换了多少钻石）
                vh = new NumberOfInviteesViewHolder(mContext, parent);
                updateTvRecordUI(WordUtil.getString(R.string.exchange_records));
            }
            mViewHolders[position] = vh;
            vh.addToParent();
            vh.subscribeActivityLifeCycle();
        } else {
            if (mIsApprovedAnchor) {
                switch (position) {
                    case 1:
                        updateTvRecordUI(WordUtil.getString(R.string.invitation_records));
                        break;
                    default:
                        updateTvRecordUI(WordUtil.getString(R.string.exchange_records));
                        break;
                }
            } else {
                updateTvRecordUI(WordUtil.getString(R.string.exchange_records));
            }
        }

        vh.loadData();
    }

    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.tv_record) {
            //提现记录换成云票/邀请用户汇总记录
            //cashRecord();
            forwardRecord();
        }
    }

    /**
     * 提现记录
     */
    private void cashRecord() {
        int currentPosition = mViewPager.getCurrentItem();
        WebViewActivity.forward(mContext, HtmlConfig.CASH_RECORD + "?resource=" + currentPosition);
    }

    /**
     * 跳转云票/邀请用户记录
     */
    private void forwardRecord() {
        if (!mIsApprovedAnchor) {
            // 普通用户：兑换记录（收到的兑换钻石明细/合计）
            VotesDiamondExchangeReceiveRecordActivity.forward(this);
            return;
        }
        int currentPosition = mViewPager.getCurrentItem();
        if (currentPosition == 0) {
            RouteUtil.forwardProfitRecord(this, Constants.INCOME_CLOUD_TICKET);
        } else {
            RouteUtil.forwardInvitationRecords(this);
        }
    }

    /**
     * 认证主播判断：getBaseInfo 返回 isauth=1
     */
    private boolean isApprovedAnchorUser() {
        String userInfoJson = SpUtil.getInstance().getStringValue(SpUtil.USER_INFO);
        if (userInfoJson == null || userInfoJson.length() == 0) {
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
        return obj.getIntValue("isauth") == 1;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

}
