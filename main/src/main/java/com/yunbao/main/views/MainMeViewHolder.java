package com.yunbao.main.views;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.StyleSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.HtmlConfig;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.activity.WebViewActivity;
import com.yunbao.common.bean.ConfigBean;
import com.yunbao.common.bean.LevelBean;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.bean.UserItemBean;
import com.yunbao.common.event.LoginChangeEvent;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.CommonIconUtil;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.UmengUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.im.activity.ChatActivity;
import com.yunbao.im.utils.ImMessageUtil;
import com.yunbao.im.utils.ImUnReadCount;
import com.yunbao.live.activity.FeedbackActivity;
import com.yunbao.live.activity.VotesDiamondExchangeRecordActivity;
import com.yunbao.live.activity.LiveRecordActivity;
import com.yunbao.live.activity.LuckPanRecordActivity;
import com.yunbao.live.activity.GiftExchangeListRecordActivity;
import com.yunbao.live.activity.RoomManageActivity;
import com.yunbao.main.R;
import com.yunbao.main.activity.DailyTaskActivity;
import com.yunbao.main.activity.AccountRecordActivity;
import com.yunbao.main.activity.DiamondRecordActivity;
import com.yunbao.main.activity.EditProfileActivity;
import com.yunbao.main.activity.FamilyActivity;
import com.yunbao.main.activity.FansActivity;
import com.yunbao.main.activity.FollowActivity;
import com.yunbao.main.activity.MainActivity;
import com.yunbao.main.activity.MyActiveActivity;
import com.yunbao.main.activity.MyProfitActivity;
import com.yunbao.main.activity.MyVideoActivity;
import com.yunbao.main.activity.SettingActivity;
import com.yunbao.main.activity.TeenagerActivity;
import com.yunbao.main.activity.ThreeDistributActivity;
import com.yunbao.main.adapter.MainMeAdapter;
import com.yunbao.main.adapter.MainMeAdapter2;
import com.yunbao.main.dialog.UserAvatarPreviewDialog;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import com.yunbao.main.bean.IncomeBean;
import com.yunbao.common.utils.JsonUtil;
import com.yunbao.mall.activity.BuyerActivity;
import com.yunbao.mall.activity.GoodsCollectActivity;
import com.yunbao.mall.activity.PayContentActivity1;
import com.yunbao.mall.activity.PayContentActivity2;
import com.yunbao.mall.activity.SellerActivity;
import org.greenrobot.eventbus.EventBus;
import java.util.Arrays;
import java.util.List;

/**
 * Created by cxf on 2018/9/22.
 * 我的
 */

public class MainMeViewHolder extends AbsMainViewHolder implements OnItemClickListener<UserItemBean>, View.OnClickListener {

    //    private AppBarLayout mAppBarLayout;
    private ImageView mAvatar;
    private TextView mName;
    private ImageView mSex;
    private ImageView mLevelAnchor;
    private ImageView mLevel;
    private TextView mID;
    private TextView mFollowNum;
    private TextView mFansNum;
    private TextView mCollectNum;
    private boolean mPaused;
    private RecyclerView mRecyclerView1;
    private RecyclerView mRecyclerView2;

    private MainMeAdapter mAdapter1;
    private MainMeAdapter2 mAdapter2;
    private TextView mRedPoint;//显示未读消息数量的红点
    private TextView mCoin;
    private TextView mTvAnchorVotes;
    private View mGroupAnchorVotes;
    private View mBtnExchangeRecord;
    private View mBtnWithdraw;
    private ImageView mIvWithdraw;
    private TextView mTvWithdrawValue;
    private TextView mTvWithdrawLabel;
    private boolean mIsApprovedAnchor;
    private static final int ID_TRADE_HALL = 88;

    private ImageView mVipImg;
    private TextView mVipTip;
    private TextView mBtnVip;
    private TextView mTvQuit;

    private View mGroupVip;
    private View mGroupCharge;
    private View mGroupMyService;
    private String mAvatarUrl;
    private String mCoinName;

    public MainMeViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_main_me;
    }

    @Override
    public void init() {
        setStatusHeight();
        mAvatar = (ImageView) findViewById(R.id.avatar);
        mAvatar.setOnClickListener(this);
        mName = (TextView) findViewById(R.id.name);
        mSex = (ImageView) findViewById(R.id.sex);
        mLevelAnchor = (ImageView) findViewById(R.id.level_anchor);
        mLevel = (ImageView) findViewById(R.id.level);
        mID = (TextView) findViewById(R.id.id_val);
        mFollowNum = findViewById(R.id.follow_num);
        mFansNum = findViewById(R.id.fans_num);
        mCollectNum = findViewById(R.id.collect_num);
        mRedPoint = (TextView) findViewById(R.id.red_point);
        mCoin = (TextView) findViewById(R.id.coin);
        mTvAnchorVotes = findViewById(R.id.tv_anchor_votes);
        mGroupAnchorVotes = findViewById(R.id.group_anchor_votes);
        mBtnExchangeRecord = findViewById(R.id.btn_exchange_record);
        if (mBtnExchangeRecord != null) {
            mBtnExchangeRecord.setOnClickListener(this);
        }
        mTvQuit = findViewById(R.id.tv_quit);
        mTvQuit.setOnClickListener(this);

        ConfigBean configBean = CommonAppConfig.getInstance().getConfig();
        if (configBean != null) {
            mCoinName=configBean.getCoinName();
        }
        findViewById(R.id.btn_follow).setOnClickListener(this);
        findViewById(R.id.btn_fans).setOnClickListener(this);
        findViewById(R.id.btn_collect).setOnClickListener(this);
        findViewById(R.id.btn_edit).setOnClickListener(this);
        findViewById(R.id.btn_msg).setOnClickListener(this);
        findViewById(R.id.btn_wallet).setOnClickListener(this);
        findViewById(R.id.btn_detail).setOnClickListener(this);
        findViewById(R.id.btn_setting).setOnClickListener(this);
        mBtnWithdraw = findViewById(R.id.btn_withdraw);
        if (mBtnWithdraw != null) {
            mBtnWithdraw.setOnClickListener(this);
        }
        mIvWithdraw = findViewById(R.id.iv_withdraw);
        mTvWithdrawValue = findViewById(R.id.tv_withdraw_value);
        mTvWithdrawLabel = findViewById(R.id.tv_withdraw_label);
        mBtnVip = findViewById(R.id.btn_vip);
        mBtnVip.setOnClickListener(this);

        mVipImg = findViewById(R.id.vip_img);
        mVipTip = findViewById(R.id.vip_tip);

        mRecyclerView1 = findViewById(R.id.recyclerView1);
        mRecyclerView1.setLayoutManager(new GridLayoutManager(mContext, 4, GridLayoutManager.VERTICAL, false));
        mRecyclerView2 = findViewById(R.id.recyclerView2);
        mRecyclerView2.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));

        mGroupVip = findViewById(R.id.group_vip);
        mGroupCharge = findViewById(R.id.group_charge);
        mGroupMyService = findViewById(R.id.group_my_service);

        ImUnReadCount unReadCount = ImMessageUtil.getInstance().getUnReadMsgCount();
        String totalUnReadCount =
                unReadCount != null ? unReadCount.getTotalUnReadCount() : "0";
        setUnReadCount(totalUnReadCount);
    }

    @Override
    public void onPause() {
        super.onPause();
        mPaused = true;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isShowed() && mPaused) {
            loadData();
        }
        mPaused = false;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        MainHttpUtil.cancel(MainHttpConsts.GET_BASE_INFO);
        MainHttpUtil.cancel(MainHttpConsts.GET_DATA_BY_FAQ);
    }

    @Override
    public void loadData() {
        if (CommonAppConfig.getInstance().isLogin()) {
            if (isFirstLoadData()) {
                showData1();
            }
            MainHttpUtil.getBaseInfo(mCallback);
        } else {
            if (mContext != null) {
                ((MainActivity) mContext).setCurrentPage(0);
            }
        }
    }

    private CommonCallback<UserBean> mCallback = new CommonCallback<UserBean>() {
        @Override
        public void callback(UserBean bean) {
            showData();
        }
    };

    private void showData1() {
        String userBeanJson = SpUtil.getInstance().getStringValue(SpUtil.USER_INFO);
        if (TextUtils.isEmpty(userBeanJson)) {
            return;
        }
        JSONObject obj = JSON.parseObject(userBeanJson);
        UserBean u = JSON.toJavaObject(obj, UserBean.class);
        mAvatarUrl = u.getAvatar();
        ImgLoader.displayAvatar(mContext, mAvatarUrl, mAvatar);
        mName.setText(u.getUserNiceName());
        mSex.setImageResource(CommonIconUtil.getSexIcon(u.getSex()));
        CommonAppConfig appConfig = CommonAppConfig.getInstance();
        LevelBean anchorLevelBean = appConfig.getAnchorLevel(u.getLevelAnchor());
        if (anchorLevelBean != null) {
            ImgLoader.display(mContext, anchorLevelBean.getThumb(), mLevelAnchor);
        }
        LevelBean levelBean = appConfig.getLevel(u.getLevel());
        if (levelBean != null) {
            ImgLoader.display(mContext, levelBean.getThumb(), mLevel);
        }
        mID.setText(u.getLiangNameTip());
        mFollowNum.setText(StringUtil.toWan(u.getFollows()));
        mFansNum.setText(StringUtil.toWan(u.getFans()));
        mCollectNum.setText(StringUtil.toWan(obj.getIntValue("goods_collect_nums")));
    }

    private void showData() {
        String userBeanJson = SpUtil.getInstance().getStringValue(SpUtil.USER_INFO);
        if (TextUtils.isEmpty(userBeanJson)) {
            return;
        }
        JSONObject obj = JSON.parseObject(userBeanJson);
        UserBean u = JSON.toJavaObject(obj, UserBean.class);
        mAvatarUrl = u.getAvatar();
        ImgLoader.displayAvatar(mContext, mAvatarUrl, mAvatar);
        mName.setText(u.getUserNiceName());
        mSex.setImageResource(CommonIconUtil.getSexIcon(u.getSex()));
        CommonAppConfig appConfig = CommonAppConfig.getInstance();
        LevelBean anchorLevelBean = appConfig.getAnchorLevel(u.getLevelAnchor());
        if (anchorLevelBean != null) {
            ImgLoader.display(mContext, anchorLevelBean.getThumb(), mLevelAnchor);
        }
        LevelBean levelBean = appConfig.getLevel(u.getLevel());
        if (levelBean != null) {
            ImgLoader.display(mContext, levelBean.getThumb(), mLevel);
        }
        mID.setText(u.getLiangNameTip());
        mFollowNum.setText(StringUtil.toWan(u.getFollows()));
        mFansNum.setText(StringUtil.toWan(u.getFans()));
        mCollectNum.setText(StringUtil.toWan(obj.getIntValue("goods_collect_nums")));

        // 服务端 getBaseInfo 明确返回 isauth：1=认证通过主播
        mIsApprovedAnchor = isApprovedAnchorUser(obj);

        // 普通用户：隐藏“提现”，用“云票(数量)”卡片占位显示
        updateWithdrawCard(mIsApprovedAnchor, u);

        // 仅认证主播显示“当前云票”（以收益口径为准：当前持有数量）
        if (mTvAnchorVotes != null) {
            if (mIsApprovedAnchor) {
                if (mGroupAnchorVotes != null) {
                    mGroupAnchorVotes.setVisibility(View.VISIBLE);
                } else {
                    mTvAnchorVotes.setVisibility(View.VISIBLE);
                }
                mTvAnchorVotes.setText("当前云票：--");
                requestAnchorVotesFromIncomeApi();
            } else {
                if (mGroupAnchorVotes != null) {
                    mGroupAnchorVotes.setVisibility(View.GONE);
                } else {
                    mTvAnchorVotes.setVisibility(View.GONE);
                }
            }
        }

        JSONArray arr = obj.getJSONArray("list");

        /*if (CommonAppConfig.getInstance().isTeenagerType()) {
            if (mGroupVip.getVisibility() != View.GONE) {
                mGroupVip.setVisibility(View.GONE);
            }
            if (mGroupCharge.getVisibility() != View.GONE) {
                mGroupCharge.setVisibility(View.GONE);
            }
            if (mGroupMyService.getVisibility() != View.GONE) {
                mGroupMyService.setVisibility(View.GONE);
            }

            JSONObject obj2 = arr.getJSONObject(0);
            List<UserItemBean> list2 = JSON.parseArray(obj2.getString("list"), UserItemBean.class);
            if (mAdapter2 == null) {
                mAdapter2 = new MainMeAdapter2(mContext, list2);
                mAdapter2.setOnItemClickListener(this);
                mRecyclerView2.setAdapter(mAdapter2);
            } else {
                mAdapter2.setList(list2);
            }

        } else {*/
            if (mGroupVip.getVisibility() != View.VISIBLE) {
                mGroupVip.setVisibility(View.VISIBLE);
            }
            if (mGroupCharge.getVisibility() != View.VISIBLE) {
                mGroupCharge.setVisibility(View.VISIBLE);
            }
            if (mGroupMyService.getVisibility() != View.VISIBLE) {
                mGroupMyService.setVisibility(View.VISIBLE);
            }
            String coin=u.getCoin();
            String content=coin+mCoinName;
            SpannableString spannableString = new SpannableString(content);
            spannableString.setSpan(new StyleSpan(Typeface.BOLD), 0, coin.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            mCoin.setText(spannableString);

            JSONObject vipInfo = obj.getJSONObject("vip");
            if (vipInfo.getIntValue("type") != 0) {
                if (mBtnVip != null) {
                    mBtnVip.setText(R.string.a_113);
                }
                if (mVipTip != null) {
                    mVipTip.setText(String.format(WordUtil.getString(R.string.a_114), vipInfo.getString("endtime")));
                }
                if (mVipImg != null) {
                    mVipImg.setImageResource(R.mipmap.icon_main_me_vip_4);
                }
            } else {
                if (mBtnVip != null) {
                    mBtnVip.setText(R.string.guard_buy);
                }
                if (mVipTip != null) {
                    mVipTip.setText(R.string.a_115);
                }
                if (mVipImg != null) {
                    mVipImg.setImageResource(R.mipmap.icon_main_me_vip_3);
                }
            }

            JSONObject obj1 = arr.getJSONObject(0);
            List<UserItemBean> list1 = JSON.parseArray(obj1.getString("list"), UserItemBean.class);
            // 认证主播：把“认证管理(id=30)”入口替换为“直播记录”
            replaceAuthManageToLiveRecord(list1);
            // “明细”和“记录”是同一页：删除服务宫格里的“记录”入口，避免重复
            removeRedundantRecordEntry(list1);
            // 每日任务：客户端兜底追加入口（仅认证主播可见）
            ensureDailyTaskEntry(list1);
            // 交易大厅：追加一个入口（所有用户可见）
            ensureTradeHallEntry(list1);
            if (mAdapter1 == null) {
                mAdapter1 = new MainMeAdapter(mContext, list1);
                mAdapter1.setOnItemClickListener(this);
                mRecyclerView1.setAdapter(mAdapter1);
            } else {
                mAdapter1.setList(list1);
            }
            JSONObject obj2 = arr.getJSONObject(1);
            List<UserItemBean> list2 = JSON.parseArray(obj2.getString("list"), UserItemBean.class);
            // 认证主播：把“认证管理(id=30)”入口替换为“直播记录”
            replaceAuthManageToLiveRecord(list2);
            // “明细”和“记录”是同一页：删除服务列表里的“记录”入口，避免重复
            removeRedundantRecordEntry(list2);
            // 每日任务：客户端兜底追加入口（仅认证主播可见）
            ensureDailyTaskEntry(list2);
            // 交易大厅：避免后端下发重复入口
            ensureTradeHallEntry(list2);
            if (mAdapter2 == null) {
                mAdapter2 = new MainMeAdapter2(mContext, list2);
                mAdapter2.setOnItemClickListener(this);
                mRecyclerView2.setAdapter(mAdapter2);
            } else {
                mAdapter2.setList(list2);
            }

        //}
    }

    /**
     * 判定是否“认证主播”（兼容不同后端字段名），与直播间功能面板保持一致
     */
    private boolean isApprovedAnchorUser(JSONObject obj) {
        if (obj == null) {
            return false;
        }
        // 服务端 getBaseInfo 明确返回 isauth：1=认证通过主播
        return obj.getIntValue("isauth") == 1;
    }

    /**
     * 认证主播：把“认证管理(id=30)”入口改成“直播记录”
     * - 后端可能固定返回 id=30 name=认证管理 href=Auth/index
     * - 我们只在 isauth=1 场景替换文案与跳转（跳转走原生 LiveRecordActivity）
     */
    private void replaceAuthManageToLiveRecord(List<UserItemBean> list) {
        if (!mIsApprovedAnchor || list == null || list.isEmpty()) {
            return;
        }
        for (UserItemBean b : list) {
            if (b == null) continue;
            if (b.getId() == 30) {
                b.setName("直播记录");
                b.setHref(""); // 走原生跳转，避免落到 H5
            }
        }
    }

    /**
     * 个人中心“我的服务”里，有的后端会同时下发“明细”和“记录”入口，但客户端这里
     * “明细”已经固定入口（btn_detail），所以把“记录”项删掉，避免重复与风格不一致。
     */
    private void removeRedundantRecordEntry(List<UserItemBean> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        for (java.util.Iterator<UserItemBean> it = list.iterator(); it.hasNext(); ) {
            UserItemBean b = it.next();
            if (b == null) {
                continue;
            }
            String name = b.getName();
            if ("记录".equals(name) || "Record".equalsIgnoreCase(name)) {
                it.remove();
            }
        }
    }

    /**
     * 交易大厅入口（客户端兜底追加），避免需要改后端配置才能显示
     */
    private void ensureTradeHallEntry(List<UserItemBean> list) {
        if (list == null) {
            return;
        }
        for (UserItemBean b : list) {
            if (b == null) continue;
            if (b.getId() == ID_TRADE_HALL) {
                return;
            }
            String n = b.getName();
            if (n != null && n.contains("交易大厅")) {
                return;
            }
        }
        UserItemBean item = new UserItemBean();
        item.setId(ID_TRADE_HALL);
        item.setName("交易大厅");
        item.setThumb("");
        item.setHref("");
        list.add(item);
    }

    /**
     * 每日任务入口（客户端兜底追加）
     * - 只对“认证主播”展示：任务逻辑与主播收益/开播相关
     */
    private void ensureDailyTaskEntry(List<UserItemBean> list) {
        if (!mIsApprovedAnchor || list == null) {
            return;
        }
        for (UserItemBean b : list) {
            if (b == null) continue;
            if (b.getId() == 25) {
                return;
            }
            String n = b.getName();
            if (n != null && (n.contains("每日任务") || n.toLowerCase().contains("daily"))) {
                return;
            }
        }
        UserItemBean item = new UserItemBean();
        item.setId(25);
        item.setName(WordUtil.getString(com.yunbao.common.R.string.daily_task));
        item.setThumb("");
        item.setHref("");
        list.add(item);
    }

    /**
     * 第三个卡片：认证主播显示“提现”；普通用户显示“云票(数量)”占位
     */
    private void updateWithdrawCard(boolean isApprovedAnchor, UserBean u) {
        if (mIvWithdraw == null || mTvWithdrawLabel == null || mTvWithdrawValue == null) {
            return;
        }
        if (isApprovedAnchor) {
            mIvWithdraw.setImageResource(R.drawable.ic_me_withdraw);
            mTvWithdrawLabel.setText(WordUtil.getString(R.string.withdraw));
            mTvWithdrawValue.setVisibility(View.GONE);
        } else {
            mIvWithdraw.setImageResource(R.drawable.ic_me_ticket);
            mTvWithdrawLabel.setText("云票");
            mTvWithdrawValue.setVisibility(View.VISIBLE);
            mTvWithdrawValue.setText(parseVotesToLong(u != null ? u.getVotes() : null) + "云票");
        }
    }

    private long parseVotesToLong(String votesStr) {
        if (TextUtils.isEmpty(votesStr)) {
            return 0;
        }
        try {
            int dot = votesStr.indexOf('.');
            String s = dot >= 0 ? votesStr.substring(0, dot) : votesStr;
            if (TextUtils.isEmpty(s)) {
                return 0;
            }
            return Long.parseLong(s);
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 使用“我的收益-直播云票”同口径接口获取当前云票持有数量
     * list[1]：当前云票持有数量（见 CloudTicketIncomeViewHolder）
     */
    private void requestAnchorVotesFromIncomeApi() {
        if (mTvAnchorVotes == null) {
            return;
        }
        MainHttpUtil.getDataByfaq(Constants.WITHDRAWAL_CLOUD_TICKET, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code != 0 || info == null || info.length == 0) {
                    return;
                }
                try {
                    List<IncomeBean> list = JsonUtil.getJsonToList(Arrays.toString(info), IncomeBean.class);
                    if (list != null && list.size() > 1) {
                        String v = String.valueOf((long) list.get(1).getNumber());
                        mTvAnchorVotes.setText("当前云票：" + v);
                    }
                } catch (Exception ignore) {
                }
            }
        });
    }


    @Override
    public void onItemClick(UserItemBean bean, int position) {
        // 认证主播：将“认证管理(id=30)”改成“直播记录”
        if (bean != null && bean.getId() == 30 && mIsApprovedAnchor) {
            UserBean u = CommonAppConfig.getInstance().getUserBean();
            if (u != null) {
                LiveRecordActivity.forward(mContext, u);
            }
            return;
        }
        if (bean.getId() == 22) {//我的小店
            forwardMall();
            return;
        } else if (bean.getId() == 24) {//付费内容
            //forwardPayContent();
            //改为钻石兑换劵
            boolean cdkey_switch = CommonAppConfig.getInstance().getConfig().getCdKeySwitch() == 1;
            if (cdkey_switch) {
                showDiamondExchangeCodeDialog();
            }
            return;
        }
        String url = bean.getHref();
        if (TextUtils.isEmpty(url)) {
            switch (bean.getId()) {
                case 1:
                    forwardProfit();
                    break;
                case 2:
                    forwardCoin();
                    break;
                case 13:
                    forwardSetting();
                    break;
                case 19:
                    forwardMyVideo();
                    break;
                case 20:
                    forwardRoomManage();
                    break;
                case 23://我的动态
                    mContext.startActivity(new Intent(mContext, MyActiveActivity.class));
                    break;
                case 25://每日任务
                    mContext.startActivity(new Intent(mContext, DailyTaskActivity.class));
                    break;
                case 26://幸运大转盘中奖记录
                    mContext.startActivity(new Intent(mContext, LuckPanRecordActivity.class));
                    break;
                case 27://青少年模式
                    TeenagerActivity.forward(mContext);
                    break;
                case 28://礼物兑换列表
                    mContext.startActivity(new Intent(mContext, GiftExchangeListRecordActivity.class));
                    break;
                case ID_TRADE_HALL://交易大厅
                    mContext.startActivity(new Intent(mContext, com.yunbao.main.activity.TradeHallActivity.class));
                    break;
            }
        } else {
            if (bean.getId() == 8) {//三级分销
                ThreeDistributActivity.forward(mContext, bean.getName(), url);
            } else if (bean.getId() == 6) {//家族中心
                // 家族中心原生化：H5 只作为兜底（详情等）
                mContext.startActivity(new Intent(mContext, com.yunbao.main.activity.FamilyCenterActivity.class));
            } else if (bean.getId() == 21) {
                //客服
                mContext.startActivity(new Intent(mContext, FeedbackActivity.class));
            } else {
                // 道具商城：从 H5 切到原生页
                String u = url.toLowerCase();
                if (u.contains("/appapi/mall/index")) {
                    mContext.startActivity(new Intent(mContext, com.yunbao.main.activity.PropMallActivity.class));
                    return;
                }
                // 我的等级：从 H5 切到原生页
                if (u.contains("/appapi/level/index")) {
                    com.yunbao.common.utils.RouteUtil.forwardMyLevel(mContext);
                    return;
                }
                WebViewActivity.forward(mContext, url);
            }
        }
    }

    /**
     * 我的小店 商城
     */
    private void forwardMall() {
        UserBean u = CommonAppConfig.getInstance().getUserBean();
        if (u != null) {
            if (u.getIsOpenShop() == 0) {
                BuyerActivity.forward(mContext);
            } else {
                SellerActivity.forward(mContext);
            }
        }

    }

    /**
     * 付费内容
     */
    private void forwardPayContent() {
        UserBean u = CommonAppConfig.getInstance().getUserBean();
        if (u != null) {
            if (u.getIsOpenPayContent() == 0) {
                PayContentActivity1.forward(mContext);
            } else {
                PayContentActivity2.forward(mContext);
            }
        }
    }

    /**
     * 钻石兑换码的弹窗
     */
    private void showDiamondExchangeCodeDialog() {
        new DialogUitl.Builder(mContext)
                .setTitle(WordUtil.getString(R.string.diamond_exchange_code_tip))
                .setCancelable(true)
                .setInput(true)
                .setBackgroundDimEnabled(true)
                .setClickCallback(new DialogUitl.SimpleCallback() {
                    @Override
                    public void onConfirmClick(final Dialog dialog, final String content) {
                        if (TextUtils.isEmpty(content)) {
                            ToastUtil.show(R.string.diamond_exchange_code_tip);
                            return;
                        }
                        MainHttpUtil.diamondExchangeCode(content, new HttpCallback() {
                            @Override
                            public void onSuccess(int code, String msg, String[] info) {
                                ToastUtil.show(msg);
                                if (code == 0) {
                                    dialog.dismiss();
                                }
                            }
                        });
                    }
                })
                .build()
                .show();
    }

    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.btn_exchange_record) {
            try {
                mContext.startActivity(new Intent(mContext, VotesDiamondExchangeRecordActivity.class));
            } catch (Throwable ignore) {
            }
            return;
        } else if (i == R.id.btn_edit) {
            RouteUtil.forwardUserHome(mContext, CommonAppConfig.getInstance().getUid());
        } else if (i == R.id.btn_follow) {
            forwardFollow();

        } else if (i == R.id.btn_fans) {
            forwardFans();

        } else if (i == R.id.btn_collect) {
            //if (CommonAppConfig.getInstance().isTeenagerType()) {
                //ToastUtil.show(com.yunbao.common.R.string.a_137);
            //} else {
                mContext.startActivity(new Intent(mContext, GoodsCollectActivity.class));
            //}

        } else if (i == R.id.btn_msg) {
            ChatActivity.forward(mContext);
        } else if (i == R.id.btn_wallet) {
            RouteUtil.forwardMyCoin(mContext);
        } else if (i == R.id.btn_detail) {
            AccountRecordActivity.forward(mContext);
        } else if (i == R.id.btn_vip) {
            mContext.startActivity(new Intent(mContext, com.yunbao.main.activity.PropMallActivity.class));
        } else if (i == R.id.btn_setting) {
            forwardSetting();
        } else if (i == R.id.btn_withdraw) {
            if (!mIsApprovedAnchor) {
                // 普通用户这里展示云票占位，不允许提现
                return;
            }
            RouteUtil.forwardWithdrawalInfo(mContext);
        } else if (i == R.id.avatar) {
            showAvatarDialog();
        } else if (i == R.id.tv_quit) {
            new DialogUitl.Builder(mContext)
                    .setContent(WordUtil.getString(R.string.logout_confirm))
                    .setConfrimString(WordUtil.getString(R.string.logout_confirm_2))
                    .setCancelable(true)
                    .setIsHideTitle(true)
                    .setBackgroundDimEnabled(true)
                    .setClickCallback(new DialogUitl.SimpleCallback() {
                        @Override
                        public void onConfirmClick(Dialog dialog, String content) {
                            logout();
                        }
                    })
                    .build()
                    .show();
        }
    }

    private void showAvatarDialog() {
        UserAvatarPreviewDialog dialog = new UserAvatarPreviewDialog();
        Bundle bundle = new Bundle();
        bundle.putString(Constants.URL, mAvatarUrl);
        dialog.setArguments(bundle);
        dialog.show(((AbsActivity) mContext).getSupportFragmentManager(), "UserAvatarPreviewDialog");
    }

    /**
     * 编辑个人资料
     */
    private void forwardEditProfile() {
        mContext.startActivity(new Intent(mContext, EditProfileActivity.class));
    }

    /**
     * 我的关注
     */
    private void forwardFollow() {
        FollowActivity.forward(mContext, CommonAppConfig.getInstance().getUid());
    }

    /**
     * 我的粉丝
     */
    private void forwardFans() {
        FansActivity.forward(mContext, CommonAppConfig.getInstance().getUid());
    }

    /**
     * 直播记录
     */
    private void forwardLiveRecord() {
        LiveRecordActivity.forward(mContext, CommonAppConfig.getInstance().getUserBean());
    }

    /**
     * 我的收益
     */
    private void forwardProfit() {
//        if (CommonAppConfig.getInstance().getUserBean().isHasTxPass()) {
//            // 跳转提现信息页面
            mContext.startActivity(new Intent(mContext, MyProfitActivity.class));
//        } else {
//            // 若提现密码未设置，则跳转提现密码设置页面
//            RouteUtil.forwardWithdrawalPassword(mContext, false);
//        }
    }

    /**
     * 我的钻石
     */
    private void forwardCoin() {
        RouteUtil.forwardMyCoin(mContext);
    }

    /**
     * 设置
     */
    private void forwardSetting() {
        mContext.startActivity(new Intent(mContext, SettingActivity.class));
    }

    /**
     * 我的视频
     */
    private void forwardMyVideo() {
        // 短视频(:video)模块已整体下线（依赖腾讯 UGC）
        ToastUtil.show(com.yunbao.common.R.string.feature_video_removed);
    }

    /**
     * 房间管理
     */
    private void forwardRoomManage() {
        mContext.startActivity(new Intent(mContext, RoomManageActivity.class));
    }

    /**
     * 显示未读消息
     */
    public void setUnReadCount(String unReadCount) {
        if (mRedPoint != null) {
            if ("0".equals(unReadCount)) {
                if (mRedPoint.getVisibility() == View.VISIBLE) {
                    mRedPoint.setVisibility(View.INVISIBLE);
                }
            } else {
                if (mRedPoint.getVisibility() != View.VISIBLE) {
                    mRedPoint.setVisibility(View.VISIBLE);
                }
                mRedPoint.setText(unReadCount);
            }
        }
    }

    /**
     * 退出登录
     */
    private void logout() {
        CommonAppConfig.getInstance().clearLoginInfo();
        //退出IM
        ImMessageUtil.getInstance().logoutImClient();
        // 清理“交易提醒”本地未处理计数（避免退出后仍提示）
        try {
            com.yunbao.im.utils.TradeReminderManager.clearPending();
        } catch (Exception ignore) {
        }
        //友盟统计登出
        UmengUtil.userLogout();
        EventBus.getDefault().post(new LoginChangeEvent(false, false));
        RouteUtil.forwardLogin(mContext);
    }

}
