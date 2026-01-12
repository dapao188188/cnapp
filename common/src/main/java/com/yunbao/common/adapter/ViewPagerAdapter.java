package com.yunbao.common.adapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager.widget.PagerAdapter;
import android.view.View;
import android.view.ViewGroup;
import java.util.List;

/**
 * Created by cxf on 2018/9/22.
 */

public class ViewPagerAdapter extends PagerAdapter {

    private String[] mTitles;
    private List<? extends View> mViewList;

    public ViewPagerAdapter(List<? extends View> list) {
        mViewList = list;
    }

    public ViewPagerAdapter(List<? extends View> list, String[] titles) {
        mViewList = list;
        mTitles = titles;
    }

    @Override
    public int getCount() {
        return mViewList.size();
    }

    @Override
    public boolean isViewFromObject(@NonNull View view, @NonNull Object object) {
        return view == object;
    }

    @NonNull
    @Override
    public Object instantiateItem(@NonNull ViewGroup container, int position) {
        View view = mViewList.get(position);
        container.addView(view);
        return view;
    }

    @Override
    public void destroyItem(@NonNull ViewGroup container, int position, @NonNull Object object) {
        container.removeView(mViewList.get(position));
    }

    @Nullable
    @Override
    public CharSequence getPageTitle(int position) {
        return mTitles == null ? "" : mTitles[position];
    }
}
