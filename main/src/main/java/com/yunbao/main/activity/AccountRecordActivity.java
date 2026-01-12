package com.yunbao.main.activity;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.viewpager.widget.ViewPager;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.adapter.ViewPagerAdapter;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.main.R;
import com.yunbao.main.views.DiamondRecordViewHolder;
import com.yunbao.main.views.VotesRecordViewHolder;
import java.util.ArrayList;
import java.util.List;
import net.lucode.hackware.magicindicator.MagicIndicator;
import net.lucode.hackware.magicindicator.ViewPagerHelper;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.CommonNavigator;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.abs.CommonNavigatorAdapter;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.abs.IPagerIndicator;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.abs.IPagerTitleView;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.indicators.LinePagerIndicator;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.titles.ColorTransitionPagerTitleView;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.titles.SimplePagerTitleView;

/**
 * 我的-明细（钻石明细 / 云票明细）
 */
public class AccountRecordActivity extends AbsActivity {

    public static void forward(Context context) {
        Intent intent = new Intent(context, AccountRecordActivity.class);
        context.startActivity(intent);
    }

    private String[] mIndicatorTitles;
    private ViewPager mViewPager;
    private List<FrameLayout> mViewList;
    private AbsCommonViewHolder[] mViewHolders;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_account_record;
    }

    @Override
    protected boolean isStatusBarWhite() {
        return true;
    }

    @Override
    protected void main() {
        setTitle(WordUtil.getString(com.yunbao.common.R.string.account_record_title));

        mIndicatorTitles = new String[]{
                WordUtil.getString(com.yunbao.common.R.string.diamond_record_title),
                WordUtil.getString(com.yunbao.common.R.string.votes_record_title),
        };

        mViewPager = findViewById(R.id.viewPager);
        MagicIndicator indicator = findViewById(R.id.indicator);
        mViewPager.setOffscreenPageLimit(1);

        mViewHolders = new AbsCommonViewHolder[mIndicatorTitles.length];
        mViewList = new ArrayList<>(mIndicatorTitles.length);
        for (int i = 0; i < mIndicatorTitles.length; i++) {
            FrameLayout frameLayout = new FrameLayout(mContext);
            frameLayout.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            mViewList.add(frameLayout);
        }

        ViewPagerAdapter viewPagerAdapter = new ViewPagerAdapter(mViewList, mIndicatorTitles);
        mViewPager.setAdapter(viewPagerAdapter);
        mViewPager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                loadPageData(position);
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
                SimplePagerTitleView titleView = new ColorTransitionPagerTitleView(context);
                titleView.setNormalColor(ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_text_secondary));
                titleView.setSelectedColor(ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_accent));
                titleView.setText(mIndicatorTitles[index]);
                titleView.setTextSize(15);
                titleView.setGravity(Gravity.CENTER);
                Typeface tf = ResourcesCompat.getFont(mContext, R.font.home_title_font);
                titleView.setTypeface(tf, Typeface.NORMAL);
                titleView.setOnClickListener(v -> {
                    if (mViewPager != null) {
                        mViewPager.setCurrentItem(index);
                    }
                });
                return titleView;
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

    private void loadPageData(int position) {
        if (mViewList == null || mViewHolders == null) {
            return;
        }
        AbsCommonViewHolder vh = mViewHolders[position];
        if (vh == null) {
            FrameLayout parent = mViewList.get(position);
            if (position == 0) {
                vh = new DiamondRecordViewHolder(mContext, parent);
            } else {
                vh = new VotesRecordViewHolder(mContext, parent);
            }
            mViewHolders[position] = vh;
            vh.addToParent();
            vh.subscribeActivityLifeCycle();
        }
        vh.loadData();
    }
}


