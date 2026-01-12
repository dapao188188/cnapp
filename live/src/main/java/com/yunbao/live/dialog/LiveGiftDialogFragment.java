package com.yunbao.live.dialog;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.PointF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.viewpager.widget.ViewPager;
import androidx.recyclerview.widget.RecyclerView;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.adapter.ViewPagerAdapter;
import com.yunbao.common.bean.LevelBean;
import com.yunbao.common.bean.LiveGiftBean;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.custom.DrawGiftView;
import com.yunbao.common.dialog.AbsDialogFragment;
import com.yunbao.common.event.CoinChangeEvent;
import com.yunbao.common.event.DelBackPackTotalEvent;
import com.yunbao.common.event.PageGiftTotalChangeEvent;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.ScreenDimenUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.activity.LiveAudienceActivity;
// import com.yunbao.live.adapter.FoodsRewardsRecordsAdapter; // 已删除
import com.yunbao.live.adapter.LiveVoiceGiftAdapter;
import com.yunbao.live.bean.BackPackGiftBean;
import com.yunbao.live.bean.ConsumeProgressBean;
import com.yunbao.live.bean.LevelProgressBean;
import com.yunbao.live.bean.LiveGuardInfo;
import com.yunbao.live.bean.LocalGiftBean;
import com.yunbao.live.event.FreshFoodHistoryEvent;
import com.yunbao.live.event.ReceiveCoinEvent;
import com.yunbao.live.http.LiveHttpConsts;
import com.yunbao.live.http.LiveHttpUtil;
import com.yunbao.live.livegame.luckpan.bean.FoodsGiftRewardsBean;
import com.yunbao.live.utils.NumberUtil;
import com.yunbao.live.views.AbsLiveGiftViewHolder;
import com.yunbao.live.views.LiveGiftDaoViewHolder;
import com.yunbao.live.views.LiveGiftGiftViewHolder;
// import com.yunbao.live.views.LiveGiftHarryViewHolder; // 已删除
import com.yunbao.live.views.LiveGiftPackageViewHolder;
import net.lucode.hackware.magicindicator.MagicIndicator;
import net.lucode.hackware.magicindicator.ViewPagerHelper;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.CommonNavigator;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.abs.CommonNavigatorAdapter;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.abs.IPagerIndicator;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.abs.IPagerTitleView;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.indicators.LinePagerIndicator;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.titles.ColorTransitionPagerTitleView;
import net.lucode.hackware.magicindicator.buildins.commonnavigator.titles.SimplePagerTitleView;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Set;

/**
 * Created by cxf on 2018/10/12.
 * 送礼物的弹窗
 */

public class LiveGiftDialogFragment extends AbsDialogFragment implements View.OnClickListener, AbsLiveGiftViewHolder.ActionListener {

    private int PAGE_COUNT = 2;
    private AbsLiveGiftViewHolder[] mViewHolders;
    private LiveGiftGiftViewHolder mLiveGiftGiftViewHolder;
    //美食礼物和普通礼物合用一个接口，不然冗余代码太多，所以这里暂时不用复制
    //private LiveFoodsGiftViewHolder mLiveFoodsGiftViewHolder;
    // private LiveGiftHarryViewHolder mLiveGiftHarryViewHolder; // 已删除
    private LiveGiftDaoViewHolder mLiveGiftDaoViewHolder;
    private LiveGiftPackageViewHolder mLiveGiftPackageViewHolder;
    private List<FrameLayout> mViewList;
    private ViewPager mViewPager;
    private View mBtnSendLian;
    private LiveGiftBean mLiveGiftBean;
    private String mCount = "1";
    private String mLiveUid;
    private String mStream;
    private Handler mHandler;
    private int mLianCountDownCount;//连送倒计时的数字
    private TextView mLianText;
    private static final int WHAT_LIAN = 100;
    private boolean mShowLianBtn;//是否显示了连送按钮
    private LiveGuardInfo mLiveGuardInfo;
    private View mBtnGiftTip;
    private TextView mTvGiftTip;
    private String mStringTipGift;
    private String mStringTipDao;
    private View mGroupDrawGiftView;
    private View mTipDrawGiftView;
    private DrawGiftView mDrawGiftView;
    private TextView mDrawGiftCount;
    private String mDrawGiftCountString;
    private SpannableStringBuilder mDrawGiftCountSb;
    private ForegroundColorSpan mDrawGiftCountSpan;
    private LiveVoiceGiftAdapter mLiveVoiceGiftAdapter;
    private TextView mTvCoin;
    private TextView tvTotal;
    private LinearLayout llTotalGifts;
    private ImageView level;
    private ProgressBar line_progress;
    private TextView tv_progress;
    private ProgressBar mPbConsume;
    private TextView mTvConsumeProgress;
    private LinearLayout ll_food_records;
    private RecyclerView recycler_view_foods;
    private LinearLayout ll_reward_diamond;
    private TextView tv_reward_diamond;
    private TextView mTvUserNickName;
    private LinearLayout mLlCharge;
    private MediaPlayer mediaPlayer2;
    private ObjectAnimator mRewardDiamondAnimator;
    private AssetFileDescriptor fd;

    @Override
    protected int getLayoutId() {
        return R.layout.dialog_live_gift;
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
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        window.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        window.setAttributes(params);
    }

    public void setLiveGuardInfo(LiveGuardInfo liveGuardInfo) {
        mLiveGuardInfo = liveGuardInfo;
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onSendPackGiftEvent(DelBackPackTotalEvent event) {
        try {
            tvTotal.setText(NumberUtil.formatNumber1(event.getTotal()+""));
        } catch (Exception e) {
        }
        getLevelProgress();
        getConsumeProgress();
    }

    private void getLevelProgress() {
        LiveHttpUtil.getLevelProgress(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    LevelProgressBean levelProgressBean = JSON.parseObject(info[0], LevelProgressBean.class);
                    String progressString = WordUtil.getString(R.string.next_level_progress);
                    line_progress.setVisibility(View.VISIBLE);
                    tv_progress.setVisibility(View.VISIBLE);
                    if (levelProgressBean.getNext_level().getLevelid() == 0) {
                        tv_progress.setText(WordUtil.getString(R.string.reached_full_level));
                        line_progress.setMax(100);
                        line_progress.setProgress(100);
                    } else {
                        long total = levelProgressBean.getNext_level().getLevel_up();
                        long progress = levelProgressBean.getProgress();
                        tv_progress.setText(String.format(progressString, levelProgressBean.getNext_level().getLevelid(), total - progress));
                        if (total<Integer.MAX_VALUE) {
                            line_progress.setMax((int)total);
                            line_progress.setProgress((int)progress);
                        }else {
                            line_progress.setMax((int)(total/1000000));
                            line_progress.setProgress((int)(progress/1000000));
                        }
                    }
                    LevelBean levelBean = CommonAppConfig.getInstance().getLevel(levelProgressBean.getUser_level().getLevelid());
                    if (levelBean != null) {
                        level.setVisibility(View.VISIBLE);
                        ImgLoader.display(mContext, levelBean.getThumb(), level);
                    }
                    mTvUserNickName.setVisibility(View.VISIBLE);
                    mTvUserNickName.setText(CommonAppConfig.getInstance().getUserBean().getUserNiceName());
                }
            }

            @Override
            public void onFinish() {

            }
        });
    }

    // 打满量
    private void getConsumeProgress() {
        LiveHttpUtil.getConsumeProgress(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    ConsumeProgressBean consumeProgressBean = JSON.parseObject(info[0], ConsumeProgressBean.class);
                    mPbConsume.setVisibility(View.VISIBLE);
                    mTvConsumeProgress.setVisibility(View.VISIBLE);
                    if (consumeProgressBean.getConsume() == 0 && consumeProgressBean.getConsumption() == 0) {
                        mTvConsumeProgress.setText(WordUtil.getString(R.string.not_consume));
                        mPbConsume.setMax(100);
                        mPbConsume.setProgress(0);
                    } else {
                        if (consumeProgressBean.getConsumption() >= consumeProgressBean.getConsume()) {
                            mTvConsumeProgress.setText(WordUtil.getString(R.string.fully_consume));
                            mPbConsume.setMax(100);
                            mPbConsume.setProgress(100);
                        } else {
                            long total = consumeProgressBean.getConsume();
                            long progress = consumeProgressBean.getConsumption();
                            String progressString = WordUtil.getString(R.string.consume_progress);
                            mTvConsumeProgress.setText(String.format(progressString, total - progress));
                            if (total < Integer.MAX_VALUE) {
                                mPbConsume.setMax((int) total);
                                mPbConsume.setProgress((int) progress);
                            }else {
                                mPbConsume.setMax((int)(total / 1000000));
                                mPbConsume.setProgress((int)(progress / 1000000));
                            }
                        }
                    }
                }
            }

            @Override
            public void onFinish() {

            }
        });
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onFollowEvent(CoinChangeEvent event) {
        getLevelProgress();
        getConsumeProgress();
        ll_reward_diamond.setVisibility(View.GONE);
        if (mRewardDiamondAnimator != null) {
            if (mRewardDiamondAnimator.isRunning()) {
                mLlCharge.setVisibility(View.GONE);
            } else {
                mLlCharge.setVisibility(View.VISIBLE);
            }
        } else {
            mLlCharge.setVisibility(View.VISIBLE);
        }
        mTvCoin.setText(NumberUtil.formatNumber1(event.getCoin()));
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onFollowEvent(PageGiftTotalChangeEvent event) {
        tvTotal.setText(NumberUtil.formatNumber1(event.getTotal()));
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onFollowEvent(FreshFoodHistoryEvent event) {
        if (ll_food_records.getVisibility() == View.VISIBLE) {
            LiveHttpUtil.getFoodsRecords(new HttpCallback() {
                @Override
                public void onSuccess(int code, String msg, String[] info) {
                    if (code == 0 && info.length > 0) {
                        // JSONObject parse = JSON.parseObject(info[0]); // 已删除相关适配器
                        // List<FoodsGiftRewardsBean> foodsGiftRewardsBeans = JSON.parseArray(parse.getString("data"), FoodsGiftRewardsBean.class);
                        // recycler_view_foods.setLayoutManager(new GridLayoutManager(mContext, 6));
                        // FoodsRewardsRecordsAdapter adapter = new FoodsRewardsRecordsAdapter();
                        // adapter.setItems(foodsGiftRewardsBeans);
                        // recycler_view_foods.setAdapter(adapter);
                    }
                }
            });
        }


    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onReceiveCoinEvent(ReceiveCoinEvent event) {
        try {
            if (mRewardDiamondAnimator != null) {
                mRewardDiamondAnimator.cancel();
                mRewardDiamondAnimator = null;
            }
        }catch (Exception e){
            e.printStackTrace();
        }

        AssetFileDescriptor fd;
        try {
            fd = getContext().getAssets().openFd("luckyAnimate_music_500.mp3");
            if (mediaPlayer2 != null) {
                mediaPlayer2.release();
                mediaPlayer2 = null;
            }
            mediaPlayer2 = new MediaPlayer();
            mediaPlayer2.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
            mediaPlayer2.prepare();
            mediaPlayer2.start();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        mLlCharge.setVisibility(View.GONE);
        mRewardDiamondAnimator = ObjectAnimator.ofFloat(ll_reward_diamond, "alpha", 1f, 0.5f, 1f, 0f);
        mRewardDiamondAnimator.setDuration(500);
        mRewardDiamondAnimator.addListener(new Animator.AnimatorListener() {
            @Override
            public void onAnimationStart(@NonNull Animator animator) {
                ll_reward_diamond.setVisibility(View.VISIBLE);
                tv_reward_diamond.setText(
                        String.format(WordUtil.getString(R.string.congratulations_on_obtaining), NumberUtil.formatNumber1(event.getCoin()))
                );
            }

            @Override
            public void onAnimationEnd(@NonNull Animator animator) {
                ll_reward_diamond.setVisibility(View.GONE);
                mLlCharge.setVisibility(View.VISIBLE);
                mRewardDiamondAnimator = null;
            }

            @Override
            public void onAnimationCancel(@NonNull Animator animator) {

            }

            @Override
            public void onAnimationRepeat(@NonNull Animator animator) {

            }
        });
        mRewardDiamondAnimator.setRepeatCount(0);
        mRewardDiamondAnimator.start();
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        EventBus.getDefault().register(this);
        mViewPager = findViewById(R.id.viewPager);
        tv_reward_diamond = findViewById(R.id.tv_reward_diamond);
        ViewGroup.LayoutParams params = mViewPager.getLayoutParams();
        ll_food_records = findViewById(R.id.ll_food_records);
        recycler_view_foods = findViewById(R.id.recycler_view_foods);
        ll_reward_diamond = findViewById(R.id.ll_reward_diamond);
        mTvUserNickName = findViewById(R.id.tv_user_nick_name);

        params.height = ScreenDimenUtil.getInstance().getScreenWidth() / 2 + DpUtil.dp2px(65);
        mViewPager.requestLayout();
        /*if (!((LiveActivity) mContext).isChatRoom() && CommonAppConfig.getInstance().isMhBeautyEnable()) {
            PAGE_COUNT = 3;
        }*/
        if (PAGE_COUNT > 1) {
            mViewPager.setOffscreenPageLimit(PAGE_COUNT - 1);
        }
        mViewHolders = new AbsLiveGiftViewHolder[4];
        mViewList = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            FrameLayout frameLayout = new FrameLayout(mContext);
            frameLayout.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            mViewList.add(frameLayout);
        }
        mViewPager.setAdapter(new ViewPagerAdapter(mViewList));
        mViewPager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {

            }

            @Override
            public void onPageSelected(int position) {
                // “突击”(原动物/美食)页不再在礼物面板内展示：滑动到该页直接打开押八门游戏面板
                if (PAGE_COUNT != 3 && position == 1) {
                    try {
                        if (mContext instanceof LiveActivity) {
                            ((LiveActivity) mContext).openBamenGameWindow();
                        }
                    } catch (Exception ignored) {
                    }
                    dismiss();
                    return;
                }
                // “哈利”页不在礼物面板内展示：滑动到该页直接打开幸运哈利独立面板
                if (position == 2) {
                    try {
                        if (mContext instanceof LiveActivity) {
                            ((LiveActivity) mContext).openGiftHarryWindow();
                        }
                    } catch (Exception ignored) {
                    }
                    dismiss();
                    return;
                }
                loadPageData(position);
                hideLianBtn();
                if (position == 3) {
                    llTotalGifts.setVisibility(View.VISIBLE);
                } else {
                    llTotalGifts.setVisibility(View.GONE);
                }

                if (position == 1) {
                    ll_food_records.setVisibility(View.VISIBLE);
                    LiveHttpUtil.getFoodsRecords(new HttpCallback() {
                        @Override
                        public void onSuccess(int code, String msg, String[] info) {
                            if (code == 0 && info.length > 0) {
                                // JSONObject parse = JSON.parseObject(info[0]); // 已删除相关适配器
                                // List<FoodsGiftRewardsBean> foodsGiftRewardsBeans = JSON.parseArray(parse.getString("data"), FoodsGiftRewardsBean.class);
                                // recycler_view_foods.setLayoutManager(new GridLayoutManager(mContext, 6));
                                // FoodsRewardsRecordsAdapter adapter = new FoodsRewardsRecordsAdapter();
                                // adapter.setItems(foodsGiftRewardsBeans);
                                // recycler_view_foods.setAdapter(adapter);
                            }
                        }
                    });
                } else {
                    ll_food_records.setVisibility(View.GONE);
                }

                if (mBtnGiftTip != null && mTvGiftTip != null) {
                    if (CommonAppConfig.getInstance().isMhBeautyEnable()) {
                        if (PAGE_COUNT == 3) {
                            if (position == 2) {
                                /*if (mBtnGiftTip.getVisibility() == View.VISIBLE) {
                                    mBtnGiftTip.setVisibility(View.INVISIBLE);
                                }*/
                            } else {
                                /*if (mBtnGiftTip.getVisibility() != View.VISIBLE) {
                                    mBtnGiftTip.setVisibility(View.VISIBLE);
                                }*/
                                if (position == 0) {
                                    mTvGiftTip.setText(mStringTipGift);
                                } else if (position == 1) {
                                    mTvGiftTip.setText(mStringTipDao);
                                }
                            }
                        }
                    } else {
                        if (PAGE_COUNT == 2) {
                            /*if (position == 0) {
                                if (mBtnGiftTip.getVisibility() != View.VISIBLE) {
                                    mBtnGiftTip.setVisibility(View.VISIBLE);
                                }
                            } else if (position == 1) {
                                if (mBtnGiftTip.getVisibility() == View.VISIBLE) {
                                    mBtnGiftTip.setVisibility(View.INVISIBLE);
                                }
                            }*/
                        }
                    }
                }

                if (mViewHolders != null && mViewHolders.length > 0) {
                    AbsLiveGiftViewHolder vh = mViewHolders[0];
                    if (vh != null) {
                        LiveGiftBean bean = vh.getCurLiveGiftBean();
                        if (bean != null && bean.getType() == LiveGiftBean.TYPE_DRAW) {
                            if (position == 0) {
                                if (mGroupDrawGiftView.getVisibility() != View.VISIBLE) {
                                    mGroupDrawGiftView.setVisibility(View.VISIBLE);
                                }
                            } else {
                                if (mGroupDrawGiftView.getVisibility() == View.VISIBLE) {
                                    mGroupDrawGiftView.setVisibility(View.INVISIBLE);
                                }
                            }
                        }
                    }
                }

                if (position == 0) {
                    if (mLiveGiftGiftViewHolder != null) {
                        mLiveGiftGiftViewHolder.reshowUi();
                    }
                } else if (position == 1) {
                    if (PAGE_COUNT == 3) {
                        if (mLiveGiftDaoViewHolder != null) {
                            mLiveGiftDaoViewHolder.reshowUi();
                        }
                    } else {
                        if (mLiveGiftGiftViewHolder != null) {
                            mLiveGiftGiftViewHolder.reshowUi();
                        }
                    }
                } else if (position == 2) {
                    // if (mLiveGiftHarryViewHolder != null) { // 已删除
                    //     mLiveGiftHarryViewHolder.reshowUi();
                    // }
                } else if (position == 3) {
                    if (mLiveGiftPackageViewHolder != null) {
                        mLiveGiftPackageViewHolder.reshowUi();
                    }
                }
            }

            @Override
            public void onPageScrollStateChanged(int state) {

            }
        });
        MagicIndicator indicator = findViewById(R.id.indicator);
        final String[] titles = PAGE_COUNT == 3 ?
                new String[]{
                        WordUtil.getString(R.string.live_send_gift),
                        WordUtil.getString(R.string.live_send_gift_5),
                        WordUtil.getString(R.string.live_send_harrys),
                        WordUtil.getString(R.string.live_send_gift_4)}
                :
                new String[]{
                        WordUtil.getString(R.string.live_send_gift),
                        WordUtil.getString(R.string.live_send_foods),
                        WordUtil.getString(R.string.live_send_harrys),
                        WordUtil.getString(R.string.live_send_gift_4)};
        CommonNavigator commonNavigator = new CommonNavigator(mContext);
        commonNavigator.setAdapter(new CommonNavigatorAdapter() {

            @Override
            public int getCount() {
                return titles.length;
            }

            @Override
            public IPagerTitleView getTitleView(Context context, final int index) {
                SimplePagerTitleView simplePagerTitleView = new ColorTransitionPagerTitleView(context);
                simplePagerTitleView.setNormalColor(ContextCompat.getColor(mContext, R.color.live_gift_text_muted));
                simplePagerTitleView.setSelectedColor(ContextCompat.getColor(mContext, R.color.live_gift_neon));
                simplePagerTitleView.setText(titles[index]);
                simplePagerTitleView.setTextSize(13);
                simplePagerTitleView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        // “突击”(原动物/美食)页点击直接打开押八门游戏面板，避免双入口下注导致状态问题
                        if (PAGE_COUNT != 3 && index == 1) {
                            try {
                                if (mContext instanceof LiveActivity) {
                                    ((LiveActivity) mContext).openBamenGameWindow();
                                }
                            } catch (Exception ignored) {
                            }
                            dismiss();
                            return;
                        }
                        // “哈利”页点击直接打开幸运哈利独立面板
                        if (index == 2) {
                            try {
                                if (mContext instanceof LiveActivity) {
                                    ((LiveActivity) mContext).openGiftHarryWindow();
                                }
                            } catch (Exception ignored) {
                            }
                            dismiss();
                            return;
                        }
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
                linePagerIndicator.setXOffset(DpUtil.dp2px(5));
                linePagerIndicator.setRoundRadius(DpUtil.dp2px(2));
                linePagerIndicator.setColors(ContextCompat.getColor(mContext, R.color.live_gift_neon));
                return linePagerIndicator;
            }

        });
        indicator.setNavigator(commonNavigator);
        ViewPagerHelper.bind(indicator, mViewPager);

        mBtnSendLian = mRootView.findViewById(R.id.btn_send_lian);
        mLlCharge = mRootView.findViewById(R.id.ll_charge);
        mLlCharge.setOnClickListener(this);
        tv_progress = mRootView.findViewById(R.id.tv_progress);
        mTvConsumeProgress = mRootView.findViewById(R.id.tv_consume_progress);
        level = mRootView.findViewById(R.id.level);
        line_progress = mRootView.findViewById(R.id.line_progress);
        mPbConsume = mRootView.findViewById(R.id.pb_consume);
        mBtnSendLian.setOnClickListener(this);
        mLianText = mRootView.findViewById(R.id.lian_text);
        mBtnGiftTip = mRootView.findViewById(R.id.btn_luck_gift_tip);
        mBtnGiftTip.setOnClickListener(this);
        mTvGiftTip = mRootView.findViewById(R.id.gift_tip);
        mStringTipGift = WordUtil.getString(R.string.live_gift_luck_tip_2);
        mStringTipDao = WordUtil.getString(R.string.live_gift_luck_tip_3);
        mTvCoin = mRootView.findViewById(R.id.coin);
        tvTotal = mRootView.findViewById(R.id.coin_total_worth);
        llTotalGifts = mRootView.findViewById(R.id.ll_total_gifts_worth);
        mRootView.findViewById(R.id.btn_close).setOnClickListener(this);
        mRootView.findViewById(R.id.btn_close_2).setOnClickListener(this);
        mRootView.findViewById(R.id.btn_draw_back).setOnClickListener(this);
        mRootView.findViewById(R.id.btn_draw_delete).setOnClickListener(this);
        mGroupDrawGiftView = findViewById(R.id.group_draw_gift);
        mTipDrawGiftView = findViewById(R.id.tip_draw_gift);
        mDrawGiftCount = findViewById(R.id.draw_gift_count);
        mDrawGiftCountString = WordUtil.getString(R.string.gift_draw_03);
        mDrawGiftCountSb = new SpannableStringBuilder();
        mDrawGiftCountSpan = new ForegroundColorSpan(ContextCompat.getColor(mContext, R.color.global));
        mDrawGiftView = findViewById(R.id.draw_gift);
        mDrawGiftView.setActionListener(new DrawGiftView.ActionListener() {
            @Override
            public void onDrawCountChanged(int count) {
                showDrawGiftCount(count);
                if (count > 0) {
                    if (mTipDrawGiftView != null && mTipDrawGiftView.getVisibility() == View.VISIBLE) {
                        mTipDrawGiftView.setVisibility(View.INVISIBLE);
                    }
                } else {
                    if (mTipDrawGiftView != null && mTipDrawGiftView.getVisibility() != View.VISIBLE) {
                        mTipDrawGiftView.setVisibility(View.VISIBLE);
                    }
                }
            }
        });
        mHandler = new Handler() {
            @Override
            public void handleMessage(Message msg) {
                mLianCountDownCount--;
                if (mLianCountDownCount == 0) {
                    hideLianBtn();
                } else {
                    if (mLianText != null) {
                        mLianText.setText(mLianCountDownCount + "s");
                        if (mHandler != null) {
                            mHandler.sendEmptyMessageDelayed(WHAT_LIAN, 1000);
                        }
                    }
                }
            }
        };
        Bundle bundle = getArguments();
        boolean openPack = false;
        boolean openfood = false;
        if (bundle != null) {
            mLiveUid = bundle.getString(Constants.LIVE_UID);
            mStream = bundle.getString(Constants.LIVE_STREAM);
            openPack = bundle.getBoolean(Constants.OPEN_PACK, false);
            openfood = bundle.getBoolean(Constants.OPEN_FOOD, false);
            boolean openHarry = bundle.getBoolean(Constants.OPEN_HARRY, false);

            if (openHarry) {
                // “哈利”页不在礼物面板内展示：直接打开幸运哈利独立面板
                try {
                    if (mContext instanceof LiveActivity) {
                        ((LiveActivity) mContext).openGiftHarryWindow();
                    }
                } catch (Exception ignored) {
                }
                dismiss();
                return;
            }
        }
        // if (((LiveActivity) mContext).isChatRoom()) {
        //     RecyclerView recyclerView = findViewById(R.id.voice_recyclerView);
        //     recyclerView.setVisibility(View.VISIBLE);
        //     recyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.HORIZONTAL, false));
        //     List<LiveVoiceGiftBean> giftUserList = ((LiveActivity) mContext).getVoiceGiftUserList();
        //     mLiveVoiceGiftAdapter = new LiveVoiceGiftAdapter(mContext, giftUserList);
        //     recyclerView.setAdapter(mLiveVoiceGiftAdapter);
        // }
        if (openPack) {
            mViewPager.setCurrentItem(3);
        } else if (openfood) {
            // “突击”(原动物/美食)不再在礼物面板内打开，直接打开押八门游戏面板
            try {
                if (mContext instanceof LiveActivity) {
                    ((LiveActivity) mContext).openBamenGameWindow();
                }
            } catch (Exception ignored) {
            }
            dismiss();
        } else {
            loadPageData(0);
        }
    }

    private void showDrawGiftCount(int count) {
        if (mDrawGiftCount != null && mDrawGiftCountSb != null) {
            String countStr = String.valueOf(count);
            String s = String.format(mDrawGiftCountString, countStr);
            mDrawGiftCountSb.clear();
            mDrawGiftCountSb.append(s);
            int index = s.indexOf(countStr);
            mDrawGiftCountSb.setSpan(mDrawGiftCountSpan, index, index + countStr.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            mDrawGiftCount.setText(mDrawGiftCountSb);
        }
    }

    private void loadPageData(int position) {
        if (mViewHolders == null) {
            return;
        }
        AbsLiveGiftViewHolder vh = mViewHolders[position];
        if (vh == null) {
            if (mViewList != null && position < mViewList.size()) {
                FrameLayout parent = mViewList.get(position);
                if (parent == null) {
                    return;
                }
                if (position == 0) {
                    mLiveGiftGiftViewHolder = new LiveGiftGiftViewHolder(mContext, parent, mLiveUid, mStream, false);
                    mLiveGiftGiftViewHolder.setActionListener(LiveGiftDialogFragment.this);
                    vh = mLiveGiftGiftViewHolder;
                } else if (position == 1) {
                    if (PAGE_COUNT == 3) {
                        mLiveGiftDaoViewHolder = new LiveGiftDaoViewHolder(mContext, parent, mLiveUid, mStream);
                        mLiveGiftDaoViewHolder.setActionListener(LiveGiftDialogFragment.this);
                        vh = mLiveGiftDaoViewHolder;
                    } else {
//                        mLiveGiftPackageViewHolder = new LiveGiftPackageViewHolder(mContext, parent, mLiveUid, mStream);
//                        mLiveGiftPackageViewHolder.setActionListener(LiveGiftDialogFragment.this);
//                        vh = mLiveGiftPackageViewHolder;


//                        mLiveFoodsGiftViewHolder = new LiveFoodsGiftViewHolder(mContext, parent, mLiveUid, mStream);
//                        mLiveFoodsGiftViewHolder.setActionListener(LiveGiftDialogFragment.this);
//                        vh = mLiveFoodsGiftViewHolder;

                        mLiveGiftGiftViewHolder = new LiveGiftGiftViewHolder(mContext, parent, mLiveUid, mStream, true);
                        mLiveGiftGiftViewHolder.setActionListener(LiveGiftDialogFragment.this);
                        vh = mLiveGiftGiftViewHolder;
                    }
                } else if (position == 2) {
                    // 哈利礼物页：只显示mark=3的神龙礼物
                    mLiveGiftGiftViewHolder = new LiveGiftGiftViewHolder(mContext, parent, mLiveUid, mStream, false, 3);
                    mLiveGiftGiftViewHolder.setActionListener(LiveGiftDialogFragment.this);
                    vh = mLiveGiftGiftViewHolder;
                } else if (position == 3) {
                    mLiveGiftPackageViewHolder = new LiveGiftPackageViewHolder(mContext, parent, mLiveUid, mStream);
                    mLiveGiftPackageViewHolder.setActionListener(LiveGiftDialogFragment.this);
                    vh = mLiveGiftPackageViewHolder;
                }
                if (vh == null) {
                    return;
                }
                mViewHolders[position] = vh;
                vh.addToParent();
            }
        }

        if (vh != null) {
            vh.loadData();
        }
    }


    @Override
    public void onDestroy() {
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
        }
        mHandler = null;
        EventBus.getDefault().unregister(this);
        LiveHttpUtil.cancel(LiveHttpConsts.GET_GIFT_LIST);
        LiveHttpUtil.cancel(LiveHttpConsts.GET_COIN);
        LiveHttpUtil.cancel(LiveHttpConsts.SEND_GIFT);
        super.onDestroy();
    }

    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.btn_send_lian) {
            sendGift();
        } else if (i == R.id.btn_luck_gift_tip) {
            dismiss();
            if (mTvGiftTip != null) {
                String s = mTvGiftTip.getText().toString();
                if (!TextUtils.isEmpty(s)) {
                    if (s.equals(mStringTipGift)) {
                        ((LiveActivity) mContext).openLuckGiftTip();
                    } else {
                        ((LiveActivity) mContext).openDaoGiftTip();
                    }
                }
            }
        } else if (i == R.id.btn_close || i == R.id.btn_close_2) {
            dismiss();

        } else if (i == R.id.btn_draw_back) {
            if (mDrawGiftView != null) {
                mDrawGiftView.drawBack();
            }
        } else if (i == R.id.btn_draw_delete) {
            if (mDrawGiftView != null) {
                mDrawGiftView.clear();
            }
        } else if (i == R.id.ll_charge) {
            forwardMyCoin();
        }
    }

    /**
     * 跳转到我的钻石
     */
    private void forwardMyCoin() {
        dismiss();
//        RouteUtil.forwardMyCoin(mContext);
        ((LiveActivity) mContext).openChargeWindow();
    }


    /**
     * 赠送礼物
     */
    public void sendGift() {
        fd = null;
        try {
            if (fd ==null) {
                fd = mContext.getAssets().openFd("water.mp3");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        AbsLiveGiftViewHolder vh = mViewHolders[mViewPager.getCurrentItem()];
        if (vh == null) {
            return;
        }
        mLiveGiftBean = vh.getCurLiveGiftBean();
        if (TextUtils.isEmpty(mLiveUid) || TextUtils.isEmpty(mStream) || mLiveGiftBean == null) {
            return;
        }
        if (mLiveGuardInfo != null) {
            if (mLiveGiftBean.getMark() == LiveGiftBean.MARK_GUARD && mLiveGuardInfo.getMyGuardType() != Constants.GUARD_TYPE_YEAR) {
                ToastUtil.show(R.string.guard_gift_tip);
                return;
            }
        }
        if (mLiveGiftBean.getType() == LiveGiftBean.TYPE_DRAW) {
            if (mDrawGiftView != null) {
                List<PointF> pointList = mDrawGiftView.getPointList();
                if (pointList != null) {
                    if (pointList.size() < 10) {
                        ToastUtil.show(R.string.gift_draw_02);
                        return;
                    }
                    mCount = String.valueOf(pointList.size());
                }
            }
        }
        String toUids = null;
        int userCount = 1;
        //  if (((LiveActivity) mContext).isChatRoom()) {
        //      if (mLiveVoiceGiftAdapter != null) {
        //          Object[] arr = mLiveVoiceGiftAdapter.getCheckedUids();
        //          toUids = (String) arr[0];
        //          userCount = (int) arr[1];
        //      }
        //  } else {
        //      toUids = mLiveUid;
        //      userCount = 1;
        //  }
        toUids = mLiveUid;
        userCount = 1;
        if (TextUtils.isEmpty(toUids)) {
            ToastUtil.show(R.string.a_062);
            return;
        }
        final int finalUserCount = userCount;
        int trueCount=Integer.parseInt(mCount);
        if (trueCount==-1){
            if (mLiveGiftBean instanceof BackPackGiftBean){
                mCount=((BackPackGiftBean) mLiveGiftBean).getNums()+"";
            }
        }
        LiveHttpUtil.sendGift(mLiveUid,
                mStream,
                toUids,
                mLiveGiftBean.getId(),
                mCount,
                mLiveGiftBean instanceof BackPackGiftBean ? 1 : 0,
                mLiveGiftBean.isSticker() ? 1 : 0,
                new HttpCallback() {
                    @Override
                    public void onSuccess(int code, String msg, String[] info) {
                        if (code == 0) {
                            if (info.length > 0) {
                                JSONObject obj = JSON.parseObject(info[0]);
                                String coin = obj.getString("coin");
                                UserBean u = CommonAppConfig.getInstance().getUserBean();
                                if (u != null) {
                                    u.setLevel(obj.getIntValue("level"));
                                    u.setCoin(coin);
                                }
                                if (mLiveGiftGiftViewHolder != null) {
                                    mLiveGiftGiftViewHolder.setCoinString(coin);
                                }
                                if (mLiveGiftDaoViewHolder != null) {
                                    mLiveGiftDaoViewHolder.setCoinString(coin);
                                }
                                EventBus.getDefault().post(new CoinChangeEvent(coin));
                                ((LiveActivity) mContext).onCoinChanged(coin);
                                if (mContext != null && mLiveGiftBean != null) {

                                    if (mLiveGiftBean.isFood()){
                                        //是美食
                                        mHandler.post(new Runnable() {
                                            @Override
                                            public void run() {
                                                try {
                                                    if (mediaPlayer2 != null) {
                                                        mediaPlayer2.release();
                                                        mediaPlayer2 = null;
                                                    }

                                                    mediaPlayer2 = new MediaPlayer();
                                                    mediaPlayer2.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
                                                    mediaPlayer2.prepare();
                                                    mediaPlayer2.start();
                                                } catch (IOException e) {
                                                    throw new RuntimeException(e);
                                                }
                                            }
                                        });
                                    }
                                    if (mLiveGiftBean.getType() == LiveGiftBean.TYPE_DRAW) {
                                        if (mDrawGiftView != null) {
                                            List<PointF> pointList = mDrawGiftView.getPointList();
                                            ((LiveActivity) mContext).sendGiftMessage(mLiveGiftBean, obj.getString("gifttoken"), JSON.toJSONString(pointList), mDrawGiftView.getWidth(), mDrawGiftView.getHeight(),Integer.parseInt(mCount));
                                        }
                                        dismiss();
                                    } else {
                                        // 观众端：需要连送计数；主播端：不维护连送记录，直接发消息即可
                                        if (mContext instanceof LiveAudienceActivity) {
                                            LiveAudienceActivity audienceActivity = (LiveAudienceActivity) mContext;
                                            Set<Integer> strings = audienceActivity.getMapGiftRecord().keySet();
                                            if (strings.contains(mLiveGiftBean.getId())) {
                                                if (Calendar.getInstance().getTimeInMillis() - audienceActivity.getMapGiftRecord().get(mLiveGiftBean.getId()).getSendTime() < 3000) {
                                                    ((LiveActivity) mContext).sendGiftMessage(mLiveGiftBean, obj.getString("gifttoken"), null, 0, 0, audienceActivity.getMapGiftRecord().get(mLiveGiftBean.getId()).getLianCount() + Integer.parseInt(mCount));
                                                    audienceActivity.getMapGiftRecord().put(mLiveGiftBean.getId(), new LocalGiftBean(mLiveGiftBean.getId(), Calendar.getInstance().getTimeInMillis(), audienceActivity.getMapGiftRecord().get(mLiveGiftBean.getId()).getLianCount() + Integer.parseInt(mCount)));

                                                } else {
                                                    audienceActivity.getMapGiftRecord().put(mLiveGiftBean.getId(), new LocalGiftBean(mLiveGiftBean.getId(), Calendar.getInstance().getTimeInMillis(), Integer.parseInt(mCount)));
                                                    ((LiveActivity) mContext).sendGiftMessage(mLiveGiftBean, obj.getString("gifttoken"), null, 0, 0, Integer.parseInt(mCount));

                                                }
                                            } else {
                                                audienceActivity.getMapGiftRecord().put(mLiveGiftBean.getId(), new LocalGiftBean(mLiveGiftBean.getId(), Calendar.getInstance().getTimeInMillis(), Integer.parseInt(mCount)));
                                                ((LiveActivity) mContext).sendGiftMessage(mLiveGiftBean, obj.getString("gifttoken"), null, 0, 0, Integer.parseInt(mCount));
                                            }
                                        } else {
                                            ((LiveActivity) mContext).sendGiftMessage(mLiveGiftBean, obj.getString("gifttoken"), null, 0, 0, Integer.parseInt(mCount));
                                        }
                                        if (mLiveGiftBean.isSticker()) {
                                            String tip = String.format("发送了%1$s道具礼物", mLiveGiftBean.getName());
                                            String tipEn = String.format("Sent %1$s prop gift", mLiveGiftBean.getNameEn());
                                            ((LiveActivity) mContext).sendChatMessage(tip, tipEn, false);
                                        }
                                        if (mLiveGiftBean.getType() == LiveGiftBean.TYPE_NORMAL) {
                                            showLianBtn();
                                        }
                                        if (mLiveGiftBean instanceof BackPackGiftBean && mLiveGiftPackageViewHolder != null) {
                                            mLiveGiftPackageViewHolder.reducePackageCount(obj.getInteger("giftid"), obj.getInteger("nums"),obj.getInteger("pack_total"));
                                        }
                                    }
                                }
                            }
                        } else {
                            hideLianBtn();
                            ToastUtil.show(msg);
                        }
                    }
                });
    }

    /**
     * 隐藏连送按钮
     */
    private void hideLianBtn() {
        mShowLianBtn = false;
        if (mHandler != null) {
            mHandler.removeMessages(WHAT_LIAN);
        }
        if (mBtnSendLian != null && mBtnSendLian.getVisibility() == View.VISIBLE) {
            mBtnSendLian.setVisibility(View.INVISIBLE);
        }
        if (mViewPager != null) {
            AbsLiveGiftViewHolder vh = mViewHolders[mViewPager.getCurrentItem()];
            if (vh != null) {
                vh.setVisibleSendGroup(true);
            }
        }
    }

    /**
     * 显示连送按钮
     */
    private void showLianBtn() {
        if (mLianText != null) {
            mLianText.setText("3s");
        }
        mLianCountDownCount = 3;
        if (mHandler != null) {
            mHandler.removeMessages(WHAT_LIAN);
            mHandler.sendEmptyMessageDelayed(WHAT_LIAN, 1000);
        }
        if (mShowLianBtn) {
            return;
        }
        mShowLianBtn = true;
        if (mViewPager != null) {
            AbsLiveGiftViewHolder vh = mViewHolders[mViewPager.getCurrentItem()];
            if (vh != null) {
                vh.setVisibleSendGroup(false);
            }
        }
        if (mBtnSendLian != null && mBtnSendLian.getVisibility() != View.VISIBLE) {
            mBtnSendLian.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onCountChanged(String count) {
        mCount = count;
    }

    @Override
    public void onGiftChanged(LiveGiftBean bean) {
        hideLianBtn();
        if (bean.getType() == LiveGiftBean.TYPE_DRAW) {
            if (mDrawGiftView != null) {
                mDrawGiftView.clear();
            }
            if (mGroupDrawGiftView.getVisibility() != View.VISIBLE) {
                mGroupDrawGiftView.setVisibility(View.VISIBLE);
            }
            ImgLoader.displayDrawable(mContext, bean.getIcon(), new ImgLoader.DrawableCallback() {
                @Override
                public void onLoadSuccess(Drawable drawable) {
                    if (drawable instanceof BitmapDrawable) {
                        Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
                        if (mDrawGiftView != null) {
                            mDrawGiftView.setBitmap(bitmap);
                        }
                    }
                }

                @Override
                public void onLoadFailed() {

                }

            });
        } else {
            if (mDrawGiftView != null) {
                mDrawGiftView.clear();
            }
            if (mGroupDrawGiftView.getVisibility() == View.VISIBLE) {
                mGroupDrawGiftView.setVisibility(View.INVISIBLE);
            }
        }
    }

    @Override
    public void onSendClick() {
        sendGift();
    }

    @Override
    public void onCoinClick() {
        forwardMyCoin();
    }

}