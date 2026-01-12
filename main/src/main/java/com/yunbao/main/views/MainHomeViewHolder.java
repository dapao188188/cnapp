package com.yunbao.main.views;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Message;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import com.alibaba.fastjson.JSON;
import com.google.android.material.appbar.AppBarLayout;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.bean.ConfigBean;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.custom.MyViewPager;
import com.yunbao.common.event.FollowEvent;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.ScreenDimenUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.im.utils.ImMessageUtil;
import com.yunbao.im.utils.ImUnReadCount;
import com.yunbao.live.bean.SearchUserBean;
import com.yunbao.main.R;
import com.yunbao.main.adapter.SearchAdapter;
import com.yunbao.main.custom.MainHomePageTitleView;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;

import net.lucode.hackware.magicindicator.buildins.commonnavigator.abs.IPagerIndicator;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.abs.IPagerTitleView;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.indicators.LinePagerIndicator;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.titles.SimplePagerTitleView;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Created by cxf on 2018/9/22.
 * MainActivity 首页
 */

public class MainHomeViewHolder extends AbsMainHomeParentViewHolder {

    private MainHomeLiveViewHolder mLiveViewHolder;
    private MainHomeNearViewHolder mNearViewHolder;
    private int mStatusBarHeight;
    private View mAppBarChildView;
    private View mCover;
    private int mChangeHeight;
    private ImageView mBtnSearch;
    private ImageView mBtnMessage;
    private ImageView mBtnRank;
    private MyViewPager mMyViewPager;
    private List<MainHomePageTitleView> mPagerTitleList;
    private LinePagerIndicator mLinePagerIndicator;
    private boolean mIndicatorWhite;
    private int mGlobalColor;
    private boolean mAppBarLayoutScroll = true;
    private boolean mFirstShowed = true;
    private boolean mPaused;

    private EditText mEditText;
    private CommonRefreshView mRefreshView;
    private SearchAdapter mSearchAdapter;
    private InputMethodManager imm;
    private String mKey;
    private MyHandler mHandler;
    private View mBtnClear;

    private int curPosition = 0; //当前position

    public MainHomeViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_main_home;
    }

    @Override
    public void init() {
        mGlobalColor = ContextCompat.getColor(mContext, R.color.global);
        mPagerTitleList = new ArrayList<>();
        setStatusHeight();
        super.init();
        mStatusBarHeight = ScreenDimenUtil.getInstance().getStatusBarHeight();
        mAppBarChildView = findViewById(R.id.app_bar_child_view);
        mCover = findViewById(R.id.cover);
        mAppBarLayout.post(new Runnable() {
            @Override
            public void run() {
                mChangeHeight = mAppBarLayout.getHeight() - mStatusBarHeight;
            }
        });
        mBtnSearch = findViewById(R.id.btn_rank);
        mBtnRank = findViewById(R.id.btn_search);
        onRankVisibleChanged();
        mMyViewPager = (MyViewPager) mViewPager;
        if (CommonAppConfig.getInstance().isBaseFunctionMode()) {
            mMyViewPager.setCanScroll(false);
        }

        mBtnMessage = findViewById(R.id.home_header_message);
        ImUnReadCount unReadCount = ImMessageUtil.getInstance().getUnReadMsgCount();
        String totalUnReadCount =
                unReadCount != null ? unReadCount.getTotalUnReadCount() : "0";
        setUnReadCount(totalUnReadCount);

        searchAbout();
    }

    // 搜索
    public void searchAbout() {
        imm = (InputMethodManager) mContext.getSystemService(Context.INPUT_METHOD_SERVICE);
        mBtnClear = findViewById(R.id.btn_clear);
        mBtnClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (mEditText != null) {
                    mEditText.setText(null);
                }
            }
        });
        mEditText = (EditText) findViewById(R.id.edit);
        mEditText.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    search();
                    return true;
                }
                return false;
            }
        });
        mEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                MainHttpUtil.cancel(MainHttpConsts.SEARCH);
                if (mHandler != null) {
                    mHandler.removeCallbacksAndMessages(null);
                }
                if (!TextUtils.isEmpty(s)) {
                    if (mHandler != null) {
                        mHandler.sendEmptyMessageDelayed(0, 500);
                    }
                    if (mBtnClear != null && mBtnClear.getVisibility() != View.VISIBLE) {
                        mBtnClear.setVisibility(View.VISIBLE);
                            mRefreshView.setVisibility(View.VISIBLE);
                    }
                } else {
                    mKey = null;
                    if (mSearchAdapter != null) {
                        mSearchAdapter.clearData();
                    }
                    if (mRefreshView != null && mRefreshView.getVisibility() == View.VISIBLE) {
                        mRefreshView.setVisibility(View.INVISIBLE);
                    }
                    if (mBtnClear != null && mBtnClear.getVisibility() == View.VISIBLE) {
                        mBtnClear.setVisibility(View.INVISIBLE);
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        mRefreshView = findViewById(R.id.refreshView);
        mRefreshView.setEmptyLayoutId(R.layout.view_no_data_search_2);
        mRefreshView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<SearchUserBean>() {
            @Override
            public RefreshAdapter<SearchUserBean> getAdapter() {
                if (mSearchAdapter == null) {
                    mSearchAdapter = new SearchAdapter(mContext, Constants.FOLLOW_FROM_SEARCH);
                    mSearchAdapter.setOnItemClickListener(new OnItemClickListener<SearchUserBean>() {
                        @Override
                        public void onItemClick(SearchUserBean bean, int position) {
                            if (imm != null && mEditText != null) {
                                imm.hideSoftInputFromWindow(mEditText.getWindowToken(), 0);
                                RouteUtil.forwardUserHome(mContext, bean.getId());
                            }
                        }
                    });
                }
                return mSearchAdapter;
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                if (!TextUtils.isEmpty(mKey)) {
                    MainHttpUtil.search(mKey, p, callback);
                }
            }

            @Override
            public List<SearchUserBean> processData(String[] info) {
                return JSON.parseArray(Arrays.toString(info), SearchUserBean.class);
            }

            @Override
            public void onRefreshSuccess(List<SearchUserBean> list, int listCount) {

            }

            @Override
            public void onRefreshFailure() {

            }

            @Override
            public void onLoadMoreSuccess(List<SearchUserBean> loadItemList, int loadItemCount) {

            }

            @Override
            public void onLoadMoreFailure() {

            }
        });
        mHandler = new MyHandler(this);
        EventBus.getDefault().register(this);
    }

    private void search() {
        String key = mEditText.getText().toString().trim();
        if (TextUtils.isEmpty(key)) {
            ToastUtil.show(R.string.content_empty);
            return;
        }
        MainHttpUtil.cancel(MainHttpConsts.SEARCH);
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
        }
        mKey = key;
        mRefreshView.initData();
    }


    @Override
    public void onDestroy() {
        EventBus.getDefault().unregister(this);
        MainHttpUtil.cancel(MainHttpConsts.SEARCH);
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
            mHandler.release();
        }
        mHandler = null;
        super.onDestroy();
    }


    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onFollowEvent(FollowEvent e) {
        if (mSearchAdapter != null) {
            mSearchAdapter.updateItem(e.getToUid(), e.getIsAttention());
        }
    }

    /**
     * 显示未读消息
     */
    public void setUnReadCount(String unReadCount) {
        if (mBtnMessage != null) {
            if ("0".equals(unReadCount)) {
                mBtnMessage.setImageResource(R.mipmap.message_no_icon);
            } else {
                mBtnMessage.setImageResource(R.mipmap.message_have_icon);
            }
        }
    }

    public void onAppBarOffsetChanged(float verticalOffset) {
        if (mChangeHeight != 0 && mCover != null) {
            float rate = verticalOffset / mChangeHeight;
            mCover.setAlpha(rate);
        }
    }

    @Override
    protected void loadPageData(int position) {
        // 去掉对三个tab的tab栏白色特殊处理
//        setIndicatorWhite(position == 1);
        for (int i = 0; i < mPagerTitleList.size(); i++) {
            mPagerTitleList.get(i).updateColor(i == position);
        }
        // 去掉对第二个tab顶部的系统状态栏白色遮盖处理
//        ((MainActivity) mContext).changeStatusBarWhite(position == 1);
        if (mAppBarChildView != null) {
            mAppBarChildView.setMinimumHeight(0); // position == 0 ? 0 : mStatusBarHeight
        }
        // 去掉对第二个tab的特殊滚动隐藏头部的处理，不处理的话，需要手动在对应tab页面里加75dp padding的间高处理
//        setAppBarLayoutScroll(position != 1);
        setAppBarLayoutScroll(true);
//        ((MainActivity) mContext).setBottomVisible(position != 1);
        if (mViewHolders == null) {
            return;
        }
        AbsMainHomeChildViewHolder vh = mViewHolders[position];
        if (vh == null) {
            if (mViewList != null && position < mViewList.size()) {
                FrameLayout parent = mViewList.get(position);
                if (parent == null) {
                    return;
                }
                if (position == 0) {
                    mLiveViewHolder = new MainHomeLiveViewHolder(mContext, parent);
                    vh = mLiveViewHolder;
                } else if (position == 1) {
                    mNearViewHolder = new MainHomeNearViewHolder(mContext, parent);
                    vh = mNearViewHolder;
                }
                if (vh == null) {
                    return;
                }
                mViewHolders[position] = vh;
                vh.addToParent();
                vh.subscribeActivityLifeCycle();
            }
        }
        if (mViewHolders != null) {
            for (int i = 0, length = mViewHolders.length; i < length; i++) {
                AbsMainViewHolder viewHolder = mViewHolders[i];
                if (viewHolder != null) {
                    viewHolder.setShowed(position == i);
                }
            }
        }
        if (vh != null) {
            vh.loadData();
        }
        curPosition = position;
    }

    @Override
    protected int getPageCount() {
        return 2;
    }

    @Override
    protected String[] getTitles() {
        return new String[]{
                WordUtil.getString(R.string.recommend),
                WordUtil.getString(R.string.a_039),
        };
    }

    public void changeToHomePage(){
        if (mViewPager != null) {
            int index = mViewPager.getCurrentItem();
            if (index != 0) {
                mViewPager.setCurrentItem(0, false);
            }
        }
    }

    @Override
    public void loadData() {
        if(mPaused){
            super.loadData();
        }else{
            if (mViewPager != null) {
                int index = mViewPager.getCurrentItem();
                if (index != 0) {
                    mViewPager.setCurrentItem(0, false);
                } else {
                    loadPageData(index);
                }
            }
        }
    }

    private void onRankVisibleChanged() {
        mBtnRank.setVisibility(View.GONE);
        ConfigBean configBean = CommonAppConfig.getInstance().getConfig();
        /*if (configBean != null) {
            if (configBean.getLeaderboard_switch() == 1) {
                if (CommonAppConfig.getInstance().isTeenagerType()) {
                    if (mBtnRank != null && mBtnRank.getVisibility() != View.GONE) {
                        mBtnRank.setVisibility(View.GONE);
                    }
                } else {
                    if (mBtnRank != null && mBtnRank.getVisibility() != View.VISIBLE) {
                        mBtnRank.setVisibility(View.VISIBLE);
                    }
                }
            } else {
                if (mBtnRank != null && mBtnRank.getVisibility() != View.GONE) {
                    mBtnRank.setVisibility(View.GONE);
                }
            }
        }*/
    }

    public void setViewPagerCanScroll(boolean canScroll) {
        if (mMyViewPager != null) {
            mMyViewPager.setCanScroll(canScroll);
        }
    }

    protected IPagerTitleView getIndicatorTitleView(Context context, String[] titles, final int index) {
        MainHomePageTitleView simplePagerTitleView = new MainHomePageTitleView(context);
        simplePagerTitleView.setPadding(DpUtil.dp2px(7), 0, DpUtil.dp2px(7), 0);
        // B：赛博高级风（与底部菜单一致）
        simplePagerTitleView.setNormalColor(ContextCompat.getColor(mContext, R.color.nav_text_normal));
        simplePagerTitleView.setSelectedColor(ContextCompat.getColor(mContext, R.color.nav_text_checked));
        simplePagerTitleView.setText(titles[index]);
        Typeface tf = ResourcesCompat.getFont(mContext, R.font.home_title_font);
        simplePagerTitleView.setTypeface(tf);
        simplePagerTitleView.setTextSize(15);
        simplePagerTitleView.getPaint().setFakeBoldText(true);
        simplePagerTitleView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!CommonAppConfig.getInstance().isBaseFunctionMode()) {
                    if (mViewPager != null) {
                        mViewPager.setCurrentItem(index);
                    }
                }
            }
        });
        mPagerTitleList.add(simplePagerTitleView);
        return simplePagerTitleView;
    }

    protected IPagerIndicator getIndicatorView(Context context) {
        LinePagerIndicator linePagerIndicator = new LinePagerIndicator(context);
        linePagerIndicator.setMode(LinePagerIndicator.MODE_WRAP_CONTENT);
        // 霓虹线：更窄、更亮，带弹性动画
        linePagerIndicator.setLineHeight(DpUtil.dp2px(3));
        linePagerIndicator.setXOffset(DpUtil.dp2px(10));
        linePagerIndicator.setRoundRadius(DpUtil.dp2px(6));
        linePagerIndicator.setStartInterpolator(new AccelerateDecelerateInterpolator());
        linePagerIndicator.setEndInterpolator(new OvershootInterpolator(1.2f));
        // 尝试传入两色形成渐变（库支持多色时会更酷；不支持时会退化为单色）
        linePagerIndicator.setColors(
                ContextCompat.getColor(mContext, R.color.nav_text_checked),
                ContextCompat.getColor(mContext, R.color.nav_neon_purple)
        );
        mLinePagerIndicator = linePagerIndicator;
        return linePagerIndicator;
    }


    private void setIndicatorWhite(boolean white) {
        if (mIndicatorWhite != white) {
            mIndicatorWhite = white;
            SimplePagerTitleView pagerTitleView = null;
            for (int i = 0; i < mPagerTitleList.size(); i++) {
                pagerTitleView = mPagerTitleList.get(i);
                if (white) {
                    pagerTitleView.setNormalColor(0xb3ffffff);
                    pagerTitleView.setSelectedColor(0xffffffff);
                } else {
                    pagerTitleView.setNormalColor(0xff969696);
                    pagerTitleView.setSelectedColor(0xff282828);
                }
            }
            if (mLinePagerIndicator != null) {
                mLinePagerIndicator.setColors(white ? 0xffffffff : mGlobalColor);
            }
            if (mBtnSearch != null) {
                if (white) {
                    mBtnSearch.setColorFilter(0xffffffff);
                } else {
                    mBtnSearch.setColorFilter(0xff7d7d7d);
                }
            }
            if (mBtnRank != null) {
                if (white) {
                    mBtnRank.setColorFilter(0xffffffff);
                } else {
                    mBtnRank.setColorFilter(0xff7d7d7d);
                }
            }
        }
    }

    private void setAppBarLayoutScroll(boolean appBarLayoutScroll) {
        if (mAppBarLayoutScroll != appBarLayoutScroll) {
            mAppBarLayoutScroll = appBarLayoutScroll;
            if (mAppBarChildView != null) {
                AppBarLayout.LayoutParams lp = (AppBarLayout.LayoutParams) mAppBarChildView.getLayoutParams();
                if (appBarLayoutScroll) {
                    lp.setScrollFlags(AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL |
                            AppBarLayout.LayoutParams.SCROLL_FLAG_ENTER_ALWAYS | AppBarLayout.LayoutParams.SCROLL_FLAG_EXIT_UNTIL_COLLAPSED);
                } else {
                    lp.setScrollFlags(AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL);
                }
                mAppBarChildView.setLayoutParams(lp);
            }
            if (mViewPager != null) {
                CoordinatorLayout.LayoutParams lp = (CoordinatorLayout.LayoutParams) mViewPager.getLayoutParams();
                if (appBarLayoutScroll) {
                    lp.setBehavior(new AppBarLayout.ScrollingViewBehavior());
                } else {
                    lp.setBehavior(null);
                }
                mViewPager.setLayoutParams(lp);
            }
        }
    }

    @Override
    public void setShowed(boolean showed) {
        super.setShowed(showed);
        if (mViewHolders != null) {
            for (int i = 0, length = mViewHolders.length; i < length; i++) {
                AbsMainViewHolder viewHolder = mViewHolders[i];
                if (viewHolder != null) {
                    viewHolder.setShowed(0 == i);
                }
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (isShowed()) {
            mPaused = true;
//            if (mVideoViewHolder != null && mVideoViewHolder.isShowed()) {
//                mVideoViewHolder.pausePlay();
//                VideoHttpUtil.endWatchVideo();
//            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isShowed()) {
            if (mPaused) {
//                if (mVideoViewHolder != null && mVideoViewHolder.isShowed()) {
//                    mVideoViewHolder.resumePlay();
//                    VideoHttpUtil.startWatchVideo();
//                }
            }
            mPaused = false;
        }
    }

    public int getCurrentItem() {
        if (mViewPager != null) {
            return mViewPager.getCurrentItem();
        }
        return 0;
    }

    private static class MyHandler extends Handler {
        private WeakReference<MainHomeViewHolder> mViewHolderRef;

        public MyHandler(MainHomeViewHolder viewHolder) {
            mViewHolderRef = new WeakReference<>(viewHolder);
        }

        @Override
        public void handleMessage(Message msg) {
            MainHomeViewHolder viewHolder = mViewHolderRef.get();
            if (viewHolder != null) {
                viewHolder.search();
            }
        }

        public void release() {
            mViewHolderRef.clear();
        }
    }
}
