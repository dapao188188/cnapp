package com.yunbao.main.views;

import android.content.Context;
import android.animation.ObjectAnimator;
import android.animation.AnimatorSet;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.text.TextUtils;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.alibaba.fastjson.JSON;
import com.scwang.smart.refresh.layout.SmartRefreshLayout;
import com.scwang.smart.refresh.layout.api.RefreshLayout;
import com.scwang.smart.refresh.layout.listener.OnRefreshListener;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.custom.MyRadioButton;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.CommonHttpConsts;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.main.R;
import com.yunbao.main.adapter.MainListAdapter;
import com.yunbao.main.bean.ListBean;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Created by cxf on 2019/2/23.
 */

public class MainListChildViewHolder extends AbsMainViewHolder implements View.OnClickListener {
    public static final int TYPE_PROFIT = 1;//收益榜
    public static final int TYPE_CONTRIBUTE = 0;//贡献榜
    private int mType;
    private static final String DAY = "day";
    private static final String WEEK = "week";
    private static final String MONTH = "month";
    private static final String TOTAL = "total";
    private String mDataType = DAY;
    private int mDataTypeInt = 0;
    private boolean mUseIntType;
    private boolean mTriedAltForCurrentType;
    private SmartRefreshLayout mSmartRefreshLayout;
    private ImageView mAvatar1;
    private ImageView mAvatar2;
    private ImageView mAvatar3;
    private TextView mName1;
    private TextView mName2;
    private TextView mName3;
    private TextView mVotes1;
    private TextView mVotes2;
    private TextView mVotes3;
    private View mItem1;
    private View mItem2;
    private View mItem3;
    private View mEmpty1;
    private View mEmpty2;
    private View mEmpty3;
    private MyRadioButton mBtnFollow1;
    private MyRadioButton mBtnFollow2;
    private MyRadioButton mBtnFollow3;
    private View mDataGroup1;
    private View mDataGroup2;
    private View mDataGroup3;
    private RecyclerView mRecyclerView;
    private View mNoDataTip;
    protected MainListAdapter mAdapter;
    private String mCoinName;
    private String mFollow;
    private String mFollowing;
    private ListBean mTop1;
    private ListBean mTop2;
    private ListBean mTop3;
    private ObjectAnimator mTop1Animator;
    private View mStageSweep;
    private View mTop1Glow;
    private AnimatorSet mStageSweepAnimator;

    public MainListChildViewHolder(Context context, ViewGroup parentView, int type) {
        super(context, parentView, type);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_main_list_page;
    }

    @Override
    protected void processArguments(Object... args) {
        mType = (int) args[0];
    }

    @Override
    public void init() {
        findViewById(R.id.btn_day).setOnClickListener(this);
        findViewById(R.id.btn_week).setOnClickListener(this);
        findViewById(R.id.btn_month).setOnClickListener(this);
        findViewById(R.id.btn_total).setOnClickListener(this);
        mSmartRefreshLayout = (SmartRefreshLayout) findViewById(com.yunbao.common.R.id.refreshLayout);
        mSmartRefreshLayout.setEnableRefresh(true);
        mSmartRefreshLayout.setEnableLoadMore(false);
        mSmartRefreshLayout.setOnRefreshListener(new OnRefreshListener() {
            @Override
            public void onRefresh(@NonNull RefreshLayout refreshLayout) {
                refreshData();
            }
        });
        mItem1 = findViewById(R.id.item_1);
        mItem2 = findViewById(R.id.item_2);
        mItem3 = findViewById(R.id.item_3);
        if (mItem1 != null) mItem1.setOnClickListener(this);
        if (mItem2 != null) mItem2.setOnClickListener(this);
        if (mItem3 != null) mItem3.setOnClickListener(this);
        mAvatar1 = (ImageView) findViewById(R.id.avatar_1);
        mAvatar2 = (ImageView) findViewById(R.id.avatar_2);
        mAvatar3 = (ImageView) findViewById(R.id.avatar_3);
        mName1 = (TextView) findViewById(R.id.name_1);
        mName2 = (TextView) findViewById(R.id.name_2);
        mName3 = (TextView) findViewById(R.id.name_3);
        mVotes1 = (TextView) findViewById(R.id.votes_1);
        mVotes2 = (TextView) findViewById(R.id.votes_2);
        mVotes3 = (TextView) findViewById(R.id.votes_3);
        mBtnFollow1 = (MyRadioButton) findViewById(R.id.btn_follow_1);
        mBtnFollow2 = (MyRadioButton) findViewById(R.id.btn_follow_2);
        mBtnFollow3 = (MyRadioButton) findViewById(R.id.btn_follow_3);
        mBtnFollow1.setOnClickListener(this);
        mBtnFollow2.setOnClickListener(this);
        mBtnFollow3.setOnClickListener(this);
        mDataGroup1 = findViewById(R.id.data_group_1);
        mDataGroup2 = findViewById(R.id.data_group_2);
        mDataGroup3 = findViewById(R.id.data_group_3);
        mEmpty1 = findViewById(R.id.empty_1);
        mEmpty2 = findViewById(R.id.empty_2);
        mEmpty3 = findViewById(R.id.empty_3);
        mNoDataTip = findViewById(R.id.no_data_tip);
        mStageSweep = findViewById(R.id.stage_sweep);
        mTop1Glow = findViewById(R.id.top1_glow);
        mRecyclerView = findViewById(R.id.recyclerView);
        mRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        CommonAppConfig appConfig = CommonAppConfig.getInstance();
        // 产品要求：主播榜 / 用户榜 都按“云票”口径展示
        mCoinName = appConfig.getVotesName();
        mAdapter = new MainListAdapter(mContext, mCoinName);
        mRecyclerView.setAdapter(mAdapter);
        mFollow = WordUtil.getString(R.string.follow);
        mFollowing = WordUtil.getString(R.string.following);

        // Top3 人物区改成无边框悬浮（领奖台为主），不再区分榜单类型
        applyTop3BareStyle();
    }

    private void applyTop3BareStyle() {
        // 仅移除 FrameLayout 背景与多余 padding，内部结构保留（头像/昵称/云票/关注）
        applyBareItem(mItem1);
        applyBareItem(mItem2);
        applyBareItem(mItem3);
    }

    private void applyBareItem(View v) {
        if (v == null) return;
        v.setBackground(null);
        v.setPadding(0, 0, 0, 0);
    }

    private void startTop1BreathAnim() {
        stopTop1BreathAnim();
        if (mItem1 == null) return;
        mItem1.setScaleX(1f);
        mItem1.setScaleY(1f);
        PropertyValuesHolder sx = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.02f);
        PropertyValuesHolder sy = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.02f);
        mTop1Animator = ObjectAnimator.ofPropertyValuesHolder(mItem1, sx, sy);
        mTop1Animator.setDuration(1200);
        mTop1Animator.setRepeatMode(ValueAnimator.REVERSE);
        mTop1Animator.setRepeatCount(ValueAnimator.INFINITE);
        mTop1Animator.setInterpolator(new AccelerateDecelerateInterpolator());
        mTop1Animator.start();
    }

    private void stopTop1BreathAnim() {
        if (mTop1Animator != null) {
            mTop1Animator.cancel();
            mTop1Animator = null;
        }
        if (mItem1 != null) {
            mItem1.setScaleX(1f);
            mItem1.setScaleY(1f);
        }
    }

    private void startStageSweepAnim() {
        stopStageSweepAnim();
        if (mStageSweep == null) return;
        // 只做非常轻的“光扫”，不影响点击，不跑位
        mStageSweep.setVisibility(View.VISIBLE);
        mStageSweep.setAlpha(0.0f);
        mStageSweep.post(new Runnable() {
            @Override
            public void run() {
                if (mStageSweep == null || mContentView == null) return;
                float w = mContentView.getWidth();
                if (w <= 0) {
                    w = 720f;
                }
                float start = -w;
                float end = w;
                mStageSweep.setTranslationX(start);
                ObjectAnimator move = ObjectAnimator.ofFloat(mStageSweep, View.TRANSLATION_X, start, end);
                move.setDuration(1800);
                move.setRepeatCount(ValueAnimator.INFINITE);
                move.setRepeatMode(ValueAnimator.RESTART);
                move.setInterpolator(new AccelerateDecelerateInterpolator());

                ObjectAnimator fade = ObjectAnimator.ofFloat(mStageSweep, View.ALPHA, 0.0f, 0.45f, 0.0f);
                fade.setDuration(1800);
                fade.setRepeatCount(ValueAnimator.INFINITE);
                fade.setRepeatMode(ValueAnimator.RESTART);
                fade.setInterpolator(new AccelerateDecelerateInterpolator());

                mStageSweepAnimator = new AnimatorSet();
                mStageSweepAnimator.playTogether(move, fade);
                mStageSweepAnimator.start();
            }
        });
    }

    private void stopStageSweepAnim() {
        if (mStageSweepAnimator != null) {
            mStageSweepAnimator.cancel();
            mStageSweepAnimator = null;
        }
        if (mStageSweep != null) {
            mStageSweep.setTranslationX(0f);
            mStageSweep.setAlpha(0f);
            mStageSweep.setVisibility(View.GONE);
        }
    }

    private void showTop() {
        if (mTop1 != null) {
            if (mItem1 != null && mItem1.getVisibility() != View.VISIBLE) {
                mItem1.setVisibility(View.VISIBLE);
            }
            if (mDataGroup1 != null && mDataGroup1.getVisibility() != View.VISIBLE) {
                mDataGroup1.setVisibility(View.VISIBLE);
            }
            if (mEmpty1 != null && mEmpty1.getVisibility() != View.GONE) {
                mEmpty1.setVisibility(View.GONE);
            }
            if (mAvatar1 != null) {
                ImgLoader.display(mContext, mTop1.getAvatarThumb(), mAvatar1);
            }
            if (mName1 != null) {
                mName1.setText(mTop1.getUserNiceName());
            }
            if (mVotes1 != null) {
                mVotes1.setText(StringUtil.contact(mTop1.getTotalCoinFormat(), " ", mCoinName));
            }
            if (mBtnFollow1 != null) {
                if (mTop1.getAttention() == 1) {
                    mBtnFollow1.doChecked(true);
                    mBtnFollow1.setText(mFollowing);
                } else {
                    mBtnFollow1.doChecked(false);
                    mBtnFollow1.setText(mFollow);
                }
            }
            // NO.1 轻呼吸：只在有第一名数据时启用
            startTop1BreathAnim();
            if (mTop1Glow != null) {
                mTop1Glow.setVisibility(View.VISIBLE);
            }
            startStageSweepAnim();
        } else {
            if (mDataGroup1 != null && mDataGroup1.getVisibility() != View.GONE) {
                mDataGroup1.setVisibility(View.GONE);
            }
            if (mEmpty1 != null && mEmpty1.getVisibility() != View.VISIBLE) {
                mEmpty1.setVisibility(View.VISIBLE);
            }
            stopTop1BreathAnim();
            if (mTop1Glow != null) {
                mTop1Glow.setVisibility(View.GONE);
            }
            stopStageSweepAnim();
        }
        if (mTop2 != null) {
            if (mItem2 != null && mItem2.getVisibility() != View.VISIBLE) {
                mItem2.setVisibility(View.VISIBLE);
            }
            if (mDataGroup2 != null && mDataGroup2.getVisibility() != View.VISIBLE) {
                mDataGroup2.setVisibility(View.VISIBLE);
            }
            if (mEmpty2 != null && mEmpty2.getVisibility() != View.GONE) {
                mEmpty2.setVisibility(View.GONE);
            }
            if (mAvatar2 != null) {
                ImgLoader.display(mContext, mTop2.getAvatarThumb(), mAvatar2);
            }
            if (mName2 != null) {
                mName2.setText(mTop2.getUserNiceName());
            }
            if (mVotes2 != null) {
                mVotes2.setText(StringUtil.contact(mTop2.getTotalCoinFormat(), " ", mCoinName));
            }
            if (mBtnFollow2 != null) {
                if (mTop2.getAttention() == 1) {
                    mBtnFollow2.doChecked(true);
                    mBtnFollow2.setText(mFollowing);
                } else {
                    mBtnFollow2.doChecked(false);
                    mBtnFollow2.setText(mFollow);
                }
            }
        } else {
            if (mDataGroup2 != null && mDataGroup2.getVisibility() != View.GONE) {
                mDataGroup2.setVisibility(View.GONE);
            }
            if (mEmpty2 != null && mEmpty2.getVisibility() != View.VISIBLE) {
                mEmpty2.setVisibility(View.VISIBLE);
            }
        }

        if (mTop3 != null) {
            if (mItem3 != null && mItem3.getVisibility() != View.VISIBLE) {
                mItem3.setVisibility(View.VISIBLE);
            }
            if (mDataGroup3 != null && mDataGroup3.getVisibility() != View.VISIBLE) {
                mDataGroup3.setVisibility(View.VISIBLE);
            }
            if (mEmpty3 != null && mEmpty3.getVisibility() != View.GONE) {
                mEmpty3.setVisibility(View.GONE);
            }
            if (mAvatar3 != null) {
                ImgLoader.display(mContext, mTop3.getAvatarThumb(), mAvatar3);
            }
            if (mName3 != null) {
                mName3.setText(mTop3.getUserNiceName());
            }
            if (mVotes3 != null) {
                mVotes3.setText(StringUtil.contact(mTop3.getTotalCoinFormat(), " ", mCoinName));
            }
            if (mBtnFollow3 != null) {
                if (mTop3.getAttention() == 1) {
                    mBtnFollow3.doChecked(true);
                    mBtnFollow3.setText(mFollowing);
                } else {
                    mBtnFollow3.doChecked(false);
                    mBtnFollow3.setText(mFollow);
                }
            }
        } else {
            // 没有第三名就不要显示“空灰卡”
            if (mItem3 != null && mItem3.getVisibility() != View.GONE) {
                mItem3.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public void loadData() {
        if (!isFirstLoadData()) {
            return;
        }
        refreshData();
    }

    private void refreshData() {
        // 每次刷新都先按当前选中的类型请求；如果返回空且服务端参数口径不一致，再自动尝试一次 int 版本
        mTriedAltForCurrentType = false;
        requestRank(false);
    }

    private void requestRank(final boolean useIntType) {
        HttpCallback httpCallback = new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    List<ListBean> list = JSON.parseArray(Arrays.toString(info), ListBean.class);
                    if (list == null || list.size() == 0) {
                        if (mNoDataTip != null && mNoDataTip.getVisibility() != View.VISIBLE) {
                            mNoDataTip.setVisibility(View.VISIBLE);
                        }
                        // 自动兼容：如果榜单为空，且尚未尝试过 int 口径，则再试一次（0/1/2/3）
                        if (!useIntType && !mTriedAltForCurrentType) {
                            mTriedAltForCurrentType = true;
                            requestRank(true);
                            return;
                        }
                    } else {
                        if (mNoDataTip != null && mNoDataTip.getVisibility() != View.INVISIBLE) {
                            mNoDataTip.setVisibility(View.INVISIBLE);
                        }
                        // 一旦 int 口径拿到数据，后续都用 int 口径，避免每次双请求
                        if (useIntType) {
                            mUseIntType = true;
                        }
                    }
                    int size = list.size();
                    if (size > 0) {
                        mTop1 = list.get(0);
                    } else {
                        mTop1 = null;
                    }
                    if (size > 1) {
                        mTop2 = list.get(1);
                    } else {
                        mTop2 = null;
                    }
                    if (size > 2) {
                        mTop3 = list.get(2);
                    } else {
                        mTop3 = null;
                    }
                    showTop();
                    if (size > 3) {
                        List<ListBean> list2 = list.subList(3, list.size());
                        if (mAdapter != null) {
                            mAdapter.refreshData(list2);
                        }
                    } else {
                        if (mAdapter != null) {
                            mAdapter.clearData();
                        }
                    }
                } else {
                    // 之前这里没有任何提示，导致看起来像“没数据”
                    if (mNoDataTip != null && mNoDataTip.getVisibility() != View.VISIBLE) {
                        mNoDataTip.setVisibility(View.VISIBLE);
                    }
                    if (!TextUtils.isEmpty(msg)) {
                        ToastUtil.show(msg);
                    }
                }
            }

            @Override
            public void onFinish() {
                if (mSmartRefreshLayout != null) {
                    mSmartRefreshLayout.finishRefresh(true);
                }
            }

            @Override
            public void onError() {
                super.onError();
                if (mNoDataTip != null && mNoDataTip.getVisibility() != View.VISIBLE) {
                    mNoDataTip.setVisibility(View.VISIBLE);
                }
                ToastUtil.show("网络异常，请稍后重试");
            }
        };
        if (mType == TYPE_PROFIT) {
            if (useIntType || mUseIntType) {
                MainHttpUtil.profitList(mDataTypeInt, 1, httpCallback);
            } else {
                MainHttpUtil.profitList(mDataType, 1, httpCallback);
            }
        } else {
            if (useIntType || mUseIntType) {
                MainHttpUtil.consumeList(mDataTypeInt, 1, httpCallback);
            } else {
                MainHttpUtil.consumeList(mDataType, 1, httpCallback);
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        MainHttpUtil.cancel(MainHttpConsts.PROFIT_LIST);
        MainHttpUtil.cancel(MainHttpConsts.CONSUME_LIST);
        CommonHttpUtil.cancel(CommonHttpConsts.SET_ATTENTION);
        stopTop1BreathAnim();
        stopStageSweepAnim();
    }

    private boolean isFollowChanged(ListBean bean, MyRadioButton radioButton, String touid, int isAttention) {
        if (bean != null && touid.equals(bean.getUid())) {
            bean.setAttention(isAttention);
            if (radioButton != null) {
                if (isAttention == 1) {
                    radioButton.doChecked(true);
                    radioButton.setText(mFollowing);
                } else {
                    radioButton.doChecked(false);
                    radioButton.setText(mFollow);
                }
            }
            return true;
        }
        return false;
    }

    public void onFollowEvent(String touid, int isAttention) {
        if (TextUtils.isEmpty(touid)) {
            return;
        }
        if (isFollowChanged(mTop1, mBtnFollow1, touid, isAttention)) {
            return;
        }
        if (isFollowChanged(mTop2, mBtnFollow2, touid, isAttention)) {
            return;
        }
        if (isFollowChanged(mTop3, mBtnFollow3, touid, isAttention)) {
            return;
        }
        if (mAdapter != null) {
            mAdapter.updateItem(touid, isAttention);
        }
    }

    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.btn_day) {
            toggleDataType(DAY);
        } else if (i == R.id.btn_week) {
            toggleDataType(WEEK);
        } else if (i == R.id.btn_month) {
            toggleDataType(MONTH);
        } else if (i == R.id.btn_total) {
            toggleDataType(TOTAL);
        } else if (i == R.id.item_1) {
            forwardHome(mTop1);
        } else if (i == R.id.item_2) {
            forwardHome(mTop2);
        } else if (i == R.id.item_3) {
            forwardHome(mTop3);
        } else if (i == R.id.btn_follow_1) {
            follow(mTop1);
        } else if (i == R.id.btn_follow_2) {
            follow(mTop2);
        } else if (i == R.id.btn_follow_3) {
            follow(mTop3);
        }
    }

    private void toggleDataType(String dataType) {
        if (!TextUtils.isEmpty(dataType) && !dataType.equals(mDataType)) {
            mDataType = dataType;
            if (DAY.equals(dataType)) {
                mDataTypeInt = 0;
            } else if (WEEK.equals(dataType)) {
                mDataTypeInt = 1;
            } else if (MONTH.equals(dataType)) {
                mDataTypeInt = 2;
            } else {
                mDataTypeInt = 3;
            }
            refreshData();
        }
    }

    private void forwardHome(ListBean bean) {
        if (bean != null) {
            if (canClick()) {
                RouteUtil.forwardUserHome(mContext, bean.getUid());
            }
        }
    }

    private void follow(ListBean bean) {
        if (bean != null) {
            if (canClick()) {
                CommonHttpUtil.setAttention(bean.getUid(), null);
            }
        }
    }


}
