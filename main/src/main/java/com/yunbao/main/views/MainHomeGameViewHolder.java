package com.yunbao.main.views;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.scwang.smart.refresh.layout.SmartRefreshLayout;
import com.scwang.smart.refresh.layout.api.RefreshLayout;
import com.scwang.smart.refresh.layout.listener.OnLoadMoreListener;
import com.scwang.smart.refresh.layout.listener.OnRefreshListener;
import com.youth.banner.Banner;
import com.youth.banner.listener.OnBannerListener;
import com.youth.banner.loader.ImageLoader;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.activity.GameWebViewActivity;
import com.yunbao.common.activity.WebViewActivity;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.QiniuUrlUtil;
import com.yunbao.live.bean.HomeGameBean;
import com.yunbao.main.R;
import com.yunbao.main.adapter.MainHomeGameRecomAdapter;
import com.yunbao.main.adapter.MainHomeGameClassAdapter;
import com.yunbao.main.bean.BannerBean;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import com.yunbao.main.utils.BannerJumpUtil;
import com.yunbao.main.utils.BannerParseUtil;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by cxf on 2018/9/22.
 * MainActivity 首页 游戏
 */

public class MainHomeGameViewHolder extends AbsMainHomeChildViewHolder implements OnItemClickListener<HomeGameBean>, View.OnClickListener {
    private SmartRefreshLayout mSmartRefreshLayout;

    private Banner mBanner;
    private boolean mBannerNeedUpdate;
    private List<BannerBean> mBannerList;
    
    private RecyclerView mGameClassRV;
    private MainHomeGameClassAdapter mGameClassAdapter;
    private View mGameClassEmptyTip;
    
    private RecyclerView mGameDetailRV;
    private MainHomeGameRecomAdapter mGameDetailAdapter;
    private View mGameDetailEmptyTip;

    private List<HomeGameBean> gameDetailList = new ArrayList<>();;
    private int page = 1;
    private String gameCategoryCode;
    private String searchName = "";

    public MainHomeGameViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_main_home_game;
    }

    @Override
    public void init() {
        getBanner();
        setGameClassUI();
        
        mSmartRefreshLayout = findViewById(com.yunbao.common.R.id.refreshLayout);
        mSmartRefreshLayout.setEnableRefresh(true);
        mSmartRefreshLayout.setEnableLoadMore(true);
        mSmartRefreshLayout.setOnRefreshListener(new OnRefreshListener() {
            @Override
            public void onRefresh(@NonNull RefreshLayout refreshLayout) {
                getBanner();
                setGameClassUI();
            }
        });
        mSmartRefreshLayout.setOnLoadMoreListener(new OnLoadMoreListener() {
            @Override
            public void onLoadMore(@NonNull RefreshLayout refreshlayout) {
                page++;
                setGameDetailUI(page);
            }
        });

        mGameClassEmptyTip = findViewById(R.id.class_empty_tip);
        mGameClassRV = findViewById(R.id.recyclerView_game_icon);
        mGameClassRV.setHasFixedSize(true);
        mGameClassRV.setLayoutManager(new LinearLayoutManager(mContext, GridLayoutManager.HORIZONTAL, false));

        mGameDetailEmptyTip = findViewById(R.id.game_empty_tip);
        mGameDetailRV = findViewById(R.id.recyclerView_game_detail);
        mGameDetailRV.setLayoutManager(new GridLayoutManager(mContext, 2, GridLayoutManager.VERTICAL, false));

        mBanner = (Banner)findViewById(R.id.banner);
        mBanner.setImageLoader(new ImageLoader() {
            @Override
            public void displayImage(Context context, Object path, ImageView imageView) {
                ImgLoader.display(mContext, ((BannerBean) path).getImageUrl(), imageView);
            }
        });
        mBanner.setOnBannerListener(new OnBannerListener() {
            @Override
            public void OnBannerClick(int p) {
                if(CommonAppConfig.getInstance().isBaseFunctionMode()){
                    return;
                }
                if (mBannerList != null) {
                    if (p >= 0 && p < mBannerList.size()) {
                        BannerBean bean = mBannerList.get(p);
                        if (bean != null) {
                            String link = bean.getLink();
                            if (!TextUtils.isEmpty(link)) {
                                BannerJumpUtil.jump(mContext, link);
                            }
                        }
                    }
                }
            }
        });
        applyCyberBannerAnim(mBanner);
    }

    /**
     * 轮播酷炫动效：用反射调用 Banner 1.x 的 setBannerAnimation(Transformer)，避免依赖具体API差异导致编译/运行问题。
     */
    private void applyCyberBannerAnim(Banner banner) {
        if (banner == null) {
            return;
        }
        try {
            Method mDelay = banner.getClass().getMethod("setDelayTime", int.class);
            mDelay.invoke(banner, 3200);
        } catch (Throwable ignore) {
        }
        try {
            Class<?> transformerCls = Class.forName("com.youth.banner.Transformer");
            @SuppressWarnings("unchecked")
            Object transformer = Enum.valueOf((Class<? extends Enum>) transformerCls, "ZoomOutSlide");
            Method m = banner.getClass().getMethod("setBannerAnimation", transformerCls);
            m.invoke(banner, transformer);
        } catch (Throwable ignore) {
        }
    }

    private void getBanner() {
        MainHttpUtil.getHot(1, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                JSONObject obj = JSON.parseObject(info[0]);
                mBannerNeedUpdate = false;
                List<BannerBean> bannerList = BannerParseUtil.parse(obj);
                if (bannerList != null && bannerList.size() > 0) {
                    if (mBannerList == null || mBannerList.size() != bannerList.size()) {
                        mBannerNeedUpdate = true;
                    } else {
                        for (int i = 0; i < mBannerList.size(); i++) {
                            BannerBean bean = mBannerList.get(i);
                            if (bean == null || !bean.isEqual(bannerList.get(i))) {
                                mBannerNeedUpdate = true;
                                break;
                            }
                        }
                    }
                }
                mBannerList = bannerList;
                showBanner();
                finishRefresh();
            }
        });
    }

    // 游戏类别
    private void setGameClassUI() {
        MainHttpUtil.getGameCategorys(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                JSONObject obj = JSON.parseObject(info[0]);
                List<HomeGameBean> gameClassList = JSON.parseArray(obj.getString("list"), HomeGameBean.class);
                if (gameClassList != null && !gameClassList.isEmpty()) {
                    int refresIndex = 0;
                    if (mGameClassAdapter != null) {
                        refresIndex = mGameClassAdapter.selectedPosition;
                    }
                    gameCategoryCode = gameClassList.get(refresIndex).getCategory();
                    page = 1;
                    setGameDetailUI(page);
                    if (mGameClassEmptyTip != null && mGameClassEmptyTip.getVisibility() != View.GONE) {
                        mGameClassEmptyTip.setVisibility(View.GONE);
                    }
                    if (mGameClassRV != null) {
                        if (mGameClassRV.getVisibility() != View.VISIBLE) {
                            mGameClassRV.setVisibility(View.VISIBLE);
                        }
                        if (mGameClassAdapter == null) {
                            mGameClassAdapter = new MainHomeGameClassAdapter(mContext, gameClassList);
                            mGameClassAdapter.setOnItemClickListener(new OnItemClickListener<HomeGameBean>() {
                                @Override
                                public void onItemClick(HomeGameBean bean, int position) {
                                    if(CommonAppConfig.getInstance().isBaseFunctionMode()){
                                        return;
                                    }
                                    gameCategoryCode = bean.getCategory();
                                    page = 1;
                                    setGameDetailUI(page);
                                }
                            });
                            mGameClassRV.setAdapter(mGameClassAdapter);
                        } else {
                            mGameClassAdapter.refreshData(gameClassList);
                        }
                    }
                } else {
                    if (mGameClassRV != null && mGameClassRV.getVisibility() != View.GONE) {
                        mGameClassRV.setVisibility(View.GONE);
                    }
                    if (mGameClassEmptyTip != null && mGameClassEmptyTip.getVisibility() != View.VISIBLE) {
                        mGameClassEmptyTip.setVisibility(View.VISIBLE);
                    }

                }
            }
        });
    }

    public void setSearchName(String searchName) {
        this.searchName = searchName;
    }

    public void loadData() {
        setGameDetailUI(page);
    }

    // 游戏列表
    private void setGameDetailUI(int pageNum) {
        MainHttpUtil.getGameList(searchName, gameCategoryCode, pageNum, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                JSONObject obj = JSON.parseObject(info[0]);

                int pageSize = Integer.parseInt(obj.getString("page_size"));
                int total = Integer.parseInt(obj.getString("total"));
                setMoreUI(total, pageNum, pageSize);
                if (pageNum == 1 && gameDetailList != null) {
                    gameDetailList.clear();
                }

                List<HomeGameBean> dataList = JSON.parseArray(obj.getString("list"), HomeGameBean.class);
                gameDetailList.addAll(dataList);
                page = pageNum;
                if (gameDetailList != null && !gameDetailList.isEmpty()) {
                    if (mGameDetailEmptyTip != null && mGameDetailEmptyTip.getVisibility() != View.GONE) {
                        mGameDetailEmptyTip.setVisibility(View.GONE);
                    }
                    if (mGameDetailRV != null) {
                        if (mGameDetailRV.getVisibility() != View.VISIBLE) {
                            mGameDetailRV.setVisibility(View.VISIBLE);
                        }
                        if (mGameDetailAdapter == null) {
                            mGameDetailAdapter = new MainHomeGameRecomAdapter(mContext, gameDetailList);
                            mGameDetailAdapter.setOnItemClickListener(new OnItemClickListener<HomeGameBean>() {
                                @Override
                                public void onItemClick(HomeGameBean bean, int position) {
                                    if(CommonAppConfig.getInstance().isBaseFunctionMode()){
                                        return;
                                    }
                                    jumpGameUrl(bean.getCode());
                                }
                            });
                            mGameDetailRV.setAdapter(mGameDetailAdapter);
                        } else {
                            mGameDetailAdapter.refreshData1(gameDetailList);
                        }
                    }
                } else {
                    if (mGameDetailRV != null && mGameDetailRV.getVisibility() != View.GONE) {
                        mGameDetailRV.setVisibility(View.GONE);
                    }
                    if (mGameDetailEmptyTip != null && mGameDetailEmptyTip.getVisibility() != View.VISIBLE) {
                        mGameDetailEmptyTip.setVisibility(View.VISIBLE);
                    }

                }
            }
        });
    }

    private void setMoreUI(int total, int pageNum, int pagesize) {
        boolean hasNextData = (pageNum * pagesize) < total;
        if (mSmartRefreshLayout != null) {
            mSmartRefreshLayout.finishRefresh(true);
            if (!hasNextData) {
                mSmartRefreshLayout.setNoMoreData(true);
                mSmartRefreshLayout.finishLoadMoreWithNoMoreData();
            } else {
                mSmartRefreshLayout.setNoMoreData(false);
                mSmartRefreshLayout.finishLoadMore(true);
            }
        }
    }

    private void jumpGameUrl(String code) {
        MainHttpUtil.getGameUrl(code, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    if (info.length > 0) {
                        JSONObject obj = JSON.parseObject(info[0]);
                        String urlStr = obj.getString("url");
                        if (!TextUtils.isEmpty(urlStr)) {
                            String hint = obj.getString("hint");
                            GameWebViewActivity.forward(mContext, urlStr, hint);
                        }
                    }
                } else {
                    ToastUtil.show(msg);
                }
            }
        });
    }

    private void showBanner() {
        if (mBanner == null) {
            return;
        }
        if (mBannerList != null && mBannerList.size() > 0) {
            if (mBanner.getVisibility() != View.VISIBLE) {
                mBanner.setVisibility(View.VISIBLE);
            }
            if (mBannerNeedUpdate) {
                mBanner.update(mBannerList);
            }
        } else {
            if (mBanner.getVisibility() != View.GONE) {
                mBanner.setVisibility(View.GONE);
            }
        }
    }

    public void finishRefresh() {
        if (mSmartRefreshLayout != null) {
            mSmartRefreshLayout.finishRefresh(true);
        }
    }


    @Override
    public void onItemClick(HomeGameBean bean, int position) {
        if(CommonAppConfig.getInstance().isBaseFunctionMode()){
            return;
        }
//        watchLive(bean, Constants.LIVE_HOME, position);
    }

    @Override
    public void release() {
        MainHttpUtil.cancel(MainHttpConsts.GET_HOT);
        MainHttpUtil.cancel(MainHttpConsts.PG_GAME_GET_CATEGORY);
        MainHttpUtil.cancel(MainHttpConsts.PG_GAME_GET_LIST);
        MainHttpUtil.cancel(MainHttpConsts.PG_GAME_GET_GAME_URL);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        release();
    }

    @Override
    public void onClick(View v) {
        if(CommonAppConfig.getInstance().isBaseFunctionMode()){
            return;
        }
        int id = v.getId();
    }
}
