package com.yunbao.main.activity;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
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
import com.yunbao.main.views.PropCarViewHolder;
import com.yunbao.main.views.PropLiangViewHolder;
import com.yunbao.main.views.PropVipViewHolder;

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
 * 道具（会员 / 靓号 / 坐骑）原生页
 */
public class PropMallActivity extends AbsActivity {

    private ViewPager mViewPager;
    private List<FrameLayout> mViewList;
    private AbsCommonViewHolder[] mViewHolders;
    private String[] mTitles;

    @Override
    protected boolean isStatusBarWhite() {
        return true;
    }

    @Override
    protected int getLayoutId() {
        return R.layout.activity_prop_mall;
    }

    @Override
    protected void main() {
        setTitle(WordUtil.getString(R.string.prop_shop_title));

        mTitles = new String[]{
                WordUtil.getString(R.string.prop_tab_vip),
                WordUtil.getString(R.string.prop_tab_liang),
                WordUtil.getString(R.string.prop_tab_car),
        };

        mViewPager = findViewById(R.id.viewPager);
        MagicIndicator indicator = findViewById(R.id.indicator);
        mViewPager.setOffscreenPageLimit(mTitles.length);

        mViewHolders = new AbsCommonViewHolder[mTitles.length];
        mViewList = new ArrayList<>(mTitles.length);
        for (int i = 0; i < mTitles.length; i++) {
            FrameLayout frameLayout = new FrameLayout(mContext);
            frameLayout.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));
            mViewList.add(frameLayout);
        }

        ViewPagerAdapter viewPagerAdapter = new ViewPagerAdapter(mViewList, mTitles);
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
                return mTitles.length;
            }

            @Override
            public IPagerTitleView getTitleView(Context context, final int index) {
                SimplePagerTitleView titleView = new ColorTransitionPagerTitleView(context);
                titleView.setNormalColor(ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_text_secondary));
                titleView.setSelectedColor(ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_accent));
                titleView.setText(mTitles[index]);
                titleView.setTextSize(15);
                titleView.setGravity(Gravity.CENTER);
                Typeface tf = ResourcesCompat.getFont(mContext, R.font.home_title_font);
                titleView.setTypeface(tf, Typeface.NORMAL);
                titleView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (mViewPager != null) {
                            mViewPager.setCurrentItem(index);
                        }
                    }
                });
                return titleView;
            }

            @Override
            public IPagerIndicator getIndicator(Context context) {
                LinePagerIndicator line = new LinePagerIndicator(context);
                line.setMode(LinePagerIndicator.MODE_WRAP_CONTENT);
                line.setLineWidth(DpUtil.dp2px(26));
                line.setLineHeight(DpUtil.dp2px(3));
                line.setRoundRadius(DpUtil.dp2px(2));
                line.setColors(
                        ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_accent),
                        ContextCompat.getColor(mContext, com.yunbao.common.R.color.cyber_dialog_accent_purple)
                );
                return line;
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
            switch (position) {
                case 1:
                    vh = new PropLiangViewHolder(mContext, parent);
                    break;
                case 2:
                    vh = new PropCarViewHolder(mContext, parent);
                    break;
                default:
                    vh = new PropVipViewHolder(mContext, parent);
                    break;
            }
            mViewHolders[position] = vh;
            vh.addToParent();
            vh.subscribeActivityLifeCycle();
        }
        vh.loadData();
    }
}


