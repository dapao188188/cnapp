package com.yunbao.live.dialog;

import android.app.Dialog;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.dialog.AbsDialogFragment;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.adapter.GuardRightAdapter;
import com.yunbao.live.bean.GuardBuyBean;
import com.yunbao.live.bean.GuardRightBean;
import com.yunbao.live.bean.LiveGuardInfo;
import com.yunbao.live.http.LiveHttpConsts;
import com.yunbao.live.http.LiveHttpUtil;

import java.util.List;

/**
 * Created by cxf on 2018/11/6.
 * 直播间购买守护弹窗
 */

public class LiveGuardBuyDialogFragment extends AbsDialogFragment implements View.OnClickListener {

    private RecyclerView mRecyclerView;
    private View[] mPlanViews;
    private ImageView[] mPlanChecks;
    private TextView[] mPlanTitles;
    private TextView[] mPlanSubtitles;
    private TextView[] mPlanPrices;
    private TextView[] mPlanUnits;
    private TextView[] mPlanVotes;
    private TextView mCoinNameTextView;
    private TextView mCoin;
    private String mCoinName;
    private View mBtnBuy;
    private List<GuardRightBean> mRightList;//权限列表
    private List<GuardBuyBean> mBuyList;//商品列表
    private GuardRightAdapter mGuardRightAdapter;
    private long mCoinVal;//余额
    private String mLiveUid;
    private String mStream;
    private LiveGuardInfo mLiveGuardInfo;
    private GuardBuyBean mTargetBuyBean;
    private int mSelectedIndex;

    @Override
    protected int getLayoutId() {
        return R.layout.dialog_guard_buy;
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
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = Gravity.BOTTOM;
        window.setAttributes(params);
    }

    public void setLiveGuardInfo(LiveGuardInfo info) {
        mLiveGuardInfo = info;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        mRecyclerView = (RecyclerView) mRootView.findViewById(R.id.recyclerView);
        mRecyclerView.setHasFixedSize(true);
        mRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
        mPlanViews = new View[2];
        mPlanChecks = new ImageView[2];
        mPlanTitles = new TextView[2];
        mPlanSubtitles = new TextView[2];
        mPlanPrices = new TextView[2];
        mPlanUnits = new TextView[2];
        mPlanVotes = new TextView[2];
        mPlanViews[0] = mRootView.findViewById(R.id.plan_1);
        mPlanViews[1] = mRootView.findViewById(R.id.plan_2);
        mPlanChecks[0] = (ImageView) mRootView.findViewById(R.id.plan_1_check);
        mPlanChecks[1] = (ImageView) mRootView.findViewById(R.id.plan_2_check);
        mPlanTitles[0] = (TextView) mRootView.findViewById(R.id.plan_1_title);
        mPlanTitles[1] = (TextView) mRootView.findViewById(R.id.plan_2_title);
        mPlanSubtitles[0] = (TextView) mRootView.findViewById(R.id.plan_1_subtitle);
        mPlanSubtitles[1] = (TextView) mRootView.findViewById(R.id.plan_2_subtitle);
        mPlanPrices[0] = (TextView) mRootView.findViewById(R.id.plan_1_price);
        mPlanPrices[1] = (TextView) mRootView.findViewById(R.id.plan_2_price);
        mPlanUnits[0] = (TextView) mRootView.findViewById(R.id.plan_1_unit);
        mPlanUnits[1] = (TextView) mRootView.findViewById(R.id.plan_2_unit);
        mPlanVotes[0] = (TextView) mRootView.findViewById(R.id.plan_1_votes);
        mPlanVotes[1] = (TextView) mRootView.findViewById(R.id.plan_2_votes);
        mCoinNameTextView = (TextView) mRootView.findViewById(R.id.coin_name);
        mCoin = (TextView) mRootView.findViewById(R.id.coin);
        mBtnBuy = mRootView.findViewById(R.id.btn_buy);
        mPlanViews[0].setOnClickListener(this);
        mPlanViews[1].setOnClickListener(this);
        mBtnBuy.setOnClickListener(this);
        Bundle bundle = getArguments();
        if (bundle != null) {
            mLiveUid = bundle.getString(Constants.LIVE_UID);
            mStream = bundle.getString(Constants.STREAM);
            String coinName = bundle.getString(Constants.COIN_NAME);
            mCoinName = coinName;
            mCoinNameTextView.setText(WordUtil.getString(R.string.guard_my) + coinName + ":");
            for (TextView tv : mPlanUnits) {
                if (tv != null) {
                    tv.setText(coinName);
                }
            }
        }
        LiveHttpUtil.getGuardBuyList(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    mRightList = JSON.parseArray(obj.getString("privilege"), GuardRightBean.class);
                    mBuyList = JSON.parseArray(obj.getString("list"), GuardBuyBean.class);
                    mCoinVal = obj.getLongValue("coin");
                    mCoin.setText(String.valueOf(mCoinVal));
                    renderPlanCards();
                    selectPlan(0);
                } else {
                    ToastUtil.show(msg);
                }
            }
        });
    }


    private void renderPlanCards() {
        if (mBuyList == null) {
            return;
        }
        String votesName = CommonAppConfig.getInstance().getVotesName();
        int buyListSize = mBuyList.size();
        for (int i = 0; i < 2; i++) {
            if (i < buyListSize) {
                GuardBuyBean buyBean = mBuyList.get(i);
                if (mPlanTitles[i] != null) {
                    mPlanTitles[i].setText(!TextUtils.isEmpty(buyBean.getName()) ? buyBean.getName() : buyBean.getShopName());
                }
                if (mPlanSubtitles[i] != null) {
                    mPlanSubtitles[i].setText("30天");
                }
                if (mPlanPrices[i] != null) {
                    mPlanPrices[i].setText(String.valueOf(buyBean.getCoin()));
                }
                if (mPlanUnits[i] != null && !TextUtils.isEmpty(mCoinName)) {
                    mPlanUnits[i].setText(mCoinName);
                }
                if (mPlanVotes[i] != null) {
                    // 守护按固定规则：钻石 * 0.5 = 云票（与后端一致）
                    long votes = (long) Math.floor(buyBean.getCoin() * 0.5d);
                    mPlanVotes[i].setText("预计获得 " + votes + " " + votesName);
                }
            }
        }
    }

    private void selectPlan(int index) {
        mSelectedIndex = index;
        for (int i = 0; i < 2; i++) {
            if (mPlanViews[i] != null) {
                mPlanViews[i].setSelected(i == index);
                animatePlanSelected(mPlanViews[i], i == index);
            }
            if (mPlanChecks[i] != null) {
                mPlanChecks[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
                if (i == index) {
                    mPlanChecks[i].setAlpha(0f);
                    mPlanChecks[i].animate().alpha(1f).setDuration(160).start();
                } else {
                    mPlanChecks[i].animate().cancel();
                    mPlanChecks[i].setAlpha(1f);
                }
            }
        }
        if (mRightList != null && mBuyList != null) {
            for (GuardRightBean rightBean : mRightList) {
                rightBean.setChecked(false);
            }
            if (mBuyList.size() > index) {
                GuardBuyBean buyBean = mBuyList.get(index);
                mTargetBuyBean = buyBean;
                int[] privilege = buyBean.getPrivilege();
                for (int i : privilege) {
                    if (mRightList.size() > i) {
                        GuardRightBean rightBean = mRightList.get(i);
                        rightBean.setChecked(true);
                    }
                }
                if (mGuardRightAdapter == null) {
                    mGuardRightAdapter = new GuardRightAdapter(mContext, mRightList);
                    mRecyclerView.setAdapter(mGuardRightAdapter);
                } else {
                    mGuardRightAdapter.notifyDataSetChanged();
                }
                mBtnBuy.setEnabled(mCoinVal >= buyBean.getCoin());
            }
        }
    }

    private void animatePlanSelected(View planView, boolean selected) {
        if (planView == null) return;
        planView.animate().cancel();
        float targetScale = selected ? 1.03f : 1.0f;
        planView.animate()
                .scaleX(targetScale)
                .scaleY(targetScale)
                .setDuration(180)
                .start();
    }


    @Override
    public void onClick(View view) {
        int i = view.getId();
        if (i == R.id.plan_1) {
            selectPlan(0);
        } else if (i == R.id.plan_2) {
            selectPlan(1);
        } else if (i == R.id.btn_buy) {
            clickBuyGuard();

        }
//        else if (i == R.id.coin) {
//            forwardMyCoin();
//
//        }
    }

    /**
     * 跳转到我的钻石
     */
    private void forwardMyCoin() {
        dismiss();
        RouteUtil.forwardMyCoin(mContext);
    }

    /**
     * 点击购买守护按钮
     */
    private void clickBuyGuard() {
        if (TextUtils.isEmpty(mLiveUid) || TextUtils.isEmpty(mStream) || mLiveGuardInfo == null || mTargetBuyBean == null) {
            return;
        }
        if (mLiveGuardInfo.getMyGuardType() > mTargetBuyBean.getType()) {
            DialogUitl.showSimpleTipDialog(mContext, WordUtil.getString(R.string.guard_buy_tip));
            return;
        } else {
            if (mLiveGuardInfo.getMyGuardType() == Constants.GUARD_TYPE_MONTH
                    && mTargetBuyBean.getType() == Constants.GUARD_TYPE_YEAR) {
                DialogUitl.showSimpleDialog(mContext, WordUtil.getString(R.string.guard_buy_tip_2), new DialogUitl.SimpleCallback() {
                    @Override
                    public void onConfirmClick(Dialog dialog, String content) {
                        doBuyGuard();
                    }
                });
                return;
            }
        }
        buyGuard();
    }

    /**
     * 购买守护
     */
    private void buyGuard() {
        if (mTargetBuyBean == null) {
            return;
        }
        DialogUitl.showSimpleDialog(mContext,
                String.format(WordUtil.getString(R.string.guard_buy_tip_3), mTargetBuyBean.getCoin(), mCoinName, StringUtil.contact(mTargetBuyBean.getShopName(), "（1个月）")),
                new DialogUitl.SimpleCallback() {

                    @Override
                    public void onConfirmClick(Dialog dialog, String content) {
                        doBuyGuard();
                    }
                });
    }

    /**
     * 购买守护
     */
    private void doBuyGuard() {
        if (mTargetBuyBean == null) {
            return;
        }
        LiveHttpUtil.buyGuard(mLiveUid, mStream, mTargetBuyBean.getId(), new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    int guardNum = obj.getIntValue("guard_nums");//主播当前的守护人数
                    int guardType = obj.getIntValue("type");
                    if (mLiveGuardInfo != null) {
                        mLiveGuardInfo.setMyGuardType(guardType);
                        mLiveGuardInfo.setMyGuardEndTime(obj.getString("endtime"));
                        mLiveGuardInfo.setGuardNum(guardNum);
                    }
                    mCoinVal = obj.getLongValue("coin");
                    String coinString = String.valueOf(mCoinVal);
                    mCoin.setText(coinString);
                    UserBean u = CommonAppConfig.getInstance().getUserBean();
                    if (u != null) {
                        u.setCoin(coinString);
                        u.setLevel(obj.getIntValue("level"));
                    }
                    // 关键修复：
                    // 线上发现 Guard.BuyGuard 返回的 votestotal 口径可能不是“主播累计云票”，
                    // 会导致直播间“今日云票/贡献榜”出现离谱数值（如 914451、200000）。
                    // 这里改为：从 Live.getUserLists 再取一次直播间的 votestotal 作为权威值。
                    final String fallbackVotesTotal = obj.getString("votestotal");
                    LiveHttpUtil.getUserList(mLiveUid, mStream, new HttpCallback() {
                        @Override
                        public void onSuccess(int code2, String msg2, String[] info2) {
                            String votesTotal = fallbackVotesTotal;
                            if (code2 == 0 && info2 != null && info2.length > 0) {
                                try {
                                    JSONObject o2 = JSON.parseObject(info2[0]);
                                    String v2 = o2.getString("votestotal");
                                    if (!TextUtils.isEmpty(v2)) {
                                        votesTotal = v2;
                                    }
                                } catch (Exception ignore) {
                                }
                            }
                            try {
                                ((LiveActivity) mContext).sendBuyGuardMessage(votesTotal, guardNum, guardType);
                            } catch (Exception ignore) {
                            }
                            dismiss();
                        }
                    });
                    return;
                }
                ToastUtil.show(msg);
            }
        });
    }


    @Override
    public void onDestroy() {
        mLiveGuardInfo = null;
        LiveHttpUtil.cancel(LiveHttpConsts.GET_GUARD_BUY_LIST);
        super.onDestroy();
    }
}
