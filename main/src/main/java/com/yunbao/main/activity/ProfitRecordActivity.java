package com.yunbao.main.activity;

import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.viewpager.widget.ViewPager;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.adapter.ViewPagerAdapter;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.views.AbsCommonViewHolder;
import com.yunbao.main.R;
import com.yunbao.main.views.ExchangeRecordViewHolder;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by cxf on 2018/10/20.
 */

/**
 * 收益记录
 */
public class ProfitRecordActivity extends AbsActivity implements View.OnClickListener {

    private int mIncomeType;
    private List<FrameLayout> mViewList;
    private AbsCommonViewHolder[] mViewHolders;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_profit_record;
    }

    @Override
    protected boolean isStatusBarWhite() {
        return true;
    }

    @Override
    protected void main() {
        mIncomeType = getIntent().getIntExtra(Constants.INCOME_TYPE, 0);
        if (mIncomeType == 0) {
            setTitle(WordUtil.getString(R.string.exchange_records));
        } else {
            setTitle(WordUtil.getString(R.string.invitation_records));
        }

        ViewPager mViewPager = findViewById(R.id.viewPager);
        mViewPager.setOffscreenPageLimit(1);
        mViewHolders = new AbsCommonViewHolder[1];
        mViewList = new ArrayList<>(1);
        for (int i = 0; i < 1; i++) {
            FrameLayout frameLayout = new FrameLayout(mContext);
            frameLayout.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            mViewList.add(frameLayout);
        }
        ViewPagerAdapter viewPagerAdapter = new ViewPagerAdapter(mViewList);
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

        loadPageData(0);
    }

    private void loadPageData(int position) {
        if (mViewList == null || mViewHolders == null) {
            return;
        }
        AbsCommonViewHolder vh = mViewHolders[position];
        if (vh == null) {
            FrameLayout parent = mViewList.get(position);
            if (mIncomeType == 0) {
                vh = new ExchangeRecordViewHolder(mContext, parent);
            } else {
//                vh = new InvitationRecordViewHolder(mContext, parent);
            }
            mViewHolders[position] = vh;
            vh.addToParent();
            vh.subscribeActivityLifeCycle();
        }
        vh.loadData();
    }

    @Override
    public void onClick(View v) {

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }
}
