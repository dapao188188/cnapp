package com.yunbao.main.views;

import android.content.Context;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.youth.banner.Banner;
import com.youth.banner.listener.OnBannerListener;
import com.youth.banner.loader.ImageLoader;
import com.yunbao.beauty.utils.DensityUtils;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.WebViewActivity;
import com.yunbao.common.adapter.RefreshAdapter;
import com.yunbao.common.bean.LiveClassBean;
import com.yunbao.common.custom.CommonRefreshView;
import com.yunbao.common.custom.ItemDecoration;
import com.yunbao.common.event.LocationEvent;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.ScreenDimenUtil;
import com.yunbao.common.utils.QiniuUrlUtil;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.live.utils.LiveStorge;
import com.yunbao.main.R;
import com.yunbao.main.adapter.MainHomeNearAdapter;
import com.yunbao.main.adapter.MainLiveClassAdapter;
import com.yunbao.main.bean.BannerBean;
import com.yunbao.main.event.StartVoiceLiveEvent;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import com.yunbao.main.utils.BannerJumpUtil;
import com.yunbao.main.utils.BannerParseUtil;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by cxf on 2018/9/22.
 * 首页 附近
 */

public class MainHomeNearViewHolder extends AbsMainHomeChildViewHolder implements OnItemClickListener<LiveBean> {

    private int currentPage;
    // 目前配置是 直播id为0 聊天室id为1
    private int mLiveClassId;
    private boolean mBannerNeedUpdate;

    private CommonRefreshView mRefreshView;
    private MainHomeNearAdapter mAdapter;
    private Banner mBanner;
    private List<BannerBean> mBannerList;

    public MainHomeNearViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_main_home_near;
    }

    @Override
    public void init() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        RecyclerView classRecyclerView = findViewById(R.id.recyclerView_class);
        classRecyclerView.setHasFixedSize(true);
        classRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.HORIZONTAL, false));
        MainLiveClassAdapter classAdapter = new MainLiveClassAdapter(mContext);
        classAdapter.setOnItemClickListener(new OnItemClickListener<LiveClassBean>() {
            @Override
            public void onItemClick(LiveClassBean bean, int position) {
                //mLiveClassId = bean.getId();
                if (mRefreshView != null) {
                    mRefreshView.initData();
                }
            }
        });
        classRecyclerView.setAdapter(classAdapter);
        mAdapter = new MainHomeNearAdapter(mContext);
        mAdapter.setOnItemClickListener(this);

        View headView = mAdapter.getHeadView();

        mRefreshView = findViewById(R.id.refreshView);
        mRefreshView.setEmptyLayoutId(R.layout.view_no_data_live_near);
        mRefreshView.setLayoutManager(new LinearLayoutManager(mContext,  GridLayoutManager.VERTICAL, false));
        ItemDecoration decoration = new ItemDecoration(mContext, 0x00000000, 7, 0);
        decoration.setOnlySetItemOffsetsButNoDraw(true);
        mRefreshView.setItemDecoration(decoration);
        mRefreshView.setLoadMoreEnable(true);
        mRefreshView.setRecyclerViewAdapter(mAdapter);
        mRefreshView.setDataHelper(new CommonRefreshView.DataHelper<LiveBean>() {
            @Override
            public RefreshAdapter<LiveBean> getAdapter() {
                return null;
            }

            @Override
            public void loadData(int p, HttpCallback callback) {
                currentPage = p;
                mLiveClassId = 1; // 固定为1，没有直播，只有聊天室
                MainHttpUtil.getNear(p, mLiveClassId, callback);
            }

            @Override
            public List<LiveBean> processData(String[] info) {
                List<LiveBean> list = new ArrayList<>();
                if (currentPage == 1) {
                    LiveBean liveBean = new LiveBean();
                    liveBean.setMySelf(true);
                    liveBean.setIsVoice(1);
                    list.add(liveBean);
                    list.add(liveBean);

                    JSONObject obj = JSON.parseObject(info[0]);
                    mBannerNeedUpdate = false;
                    List<BannerBean> bannerList = BannerParseUtil.parse(obj);
                    if (bannerList != null && !bannerList.isEmpty()) {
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
                    List<LiveBean> liveList = JSON.parseArray(obj.getString("list"), LiveBean.class);
                    list.addAll(liveList);
                }else {
                    JSONObject obj = JSON.parseObject(info[0]);
                    List<LiveBean> liveList = JSON.parseArray(obj.getString("list"), LiveBean.class);
                    list.addAll(liveList);
                }
                return list;
            }

            @Override
            public void onRefreshSuccess(List<LiveBean> list, int count) {
                if (CommonAppConfig.LIVE_ROOM_SCROLL) {
                    LiveStorge.getInstance().put(Constants.LIVE_NEAR, list);
                }
                showBanner();
            }

            @Override
            public void onRefreshFailure() {

            }

            @Override
            public void onLoadMoreSuccess(List<LiveBean> loadItemList, int loadItemCount) {

            }

            @Override
            public void onLoadMoreFailure() {

            }
        });
        mBanner = headView.findViewById(R.id.banner);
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

        // 默认加载聊天室数据
        mRefreshView.initData();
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

    private void showBanner() {
        if (mBanner == null) {
            return;
        }
        if (mBannerList != null && !mBannerList.isEmpty()) {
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

    @Override
    public void loadData() {
        //关闭定位 直接获取聊天室
        /*if (CommonAppConfig.getInstance().getLat() == 0 || CommonAppConfig.getInstance().getLng() == 0) {
            if (!EventBus.getDefault().isRegistered(this)) {
                EventBus.getDefault().register(this);
            }
            if (((AbsActivity) mContext).hasLocationPermission()) {
                LocationUtil.getInstance().startLocation();
            } else {
                ((AbsActivity) mContext).checkLocationPermission(new Runnable() {
                    @Override
                    public void run() {
                        LocationUtil.getInstance().startLocation();
                    }
                });
            }
        } else {
            if (mRefreshView != null) {
                mRefreshView.initData();
            }
        }*/
        if (mRefreshView != null) {
            mRefreshView.initData();
        }
    }

    @Override
    public void onItemClick(LiveBean bean, int position) {
        /*if(CommonAppConfig.getInstance().isBaseFunctionMode()){
            return;
        }*/
        if (bean.isMySelf()) {
            EventBus.getDefault().post(new StartVoiceLiveEvent());
        } else {
            watchLive(bean, Constants.LIVE_NEAR, position);
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onLocationEvent(LocationEvent e) {
        if (mRefreshView != null) {
            mRefreshView.initData();
        }
    }

    @Override
    public void release() {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        MainHttpUtil.cancel(MainHttpConsts.GET_NEAR);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        release();
    }

}