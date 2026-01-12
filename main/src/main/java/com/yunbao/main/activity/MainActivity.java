package com.yunbao.main.activity;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;

import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.viewpager.widget.ViewPager;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.fm.openinstall.OpenInstall;
import com.fm.openinstall.listener.AppInstallAdapter;
import com.fm.openinstall.model.AppData;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.adapter.ViewPagerAdapter;
import com.yunbao.common.bean.ConfigBean;
import com.yunbao.common.custom.TabButtonGroup;
import com.yunbao.common.dialog.NotCancelableInputDialog;
import com.yunbao.common.event.CloseFloatWindowEvent;
import com.yunbao.common.event.LoginChangeEvent;
import com.yunbao.common.http.CommonHttpConsts;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.interfaces.PermissionCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.FloatWindowHelper;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.LocationUtil;
import com.yunbao.common.utils.PermissionUtil;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.VersionUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.im.activity.ChatActivity;
import com.yunbao.im.activity.ChatRoomActivity;
import com.yunbao.im.bean.ImConUserBean;
import com.yunbao.im.event.ImUnReadCountEvent;
import com.yunbao.im.event.NotificiationClickEvent;
import com.yunbao.im.utils.ImMessageUtil;
import com.yunbao.im.utils.ImUnReadCount;
import com.yunbao.im.utils.NotificationUtil;
import com.yunbao.im.views.ImConversationViewHolder;
import com.yunbao.live.activity.LiveAnchorActivity;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.live.bean.LiveConfigBean;
import com.yunbao.live.event.LiveAudienceChatRoomExitEvent;
import com.yunbao.live.event.LiveFloatWindowEvent;
import com.yunbao.live.floatwindow.FloatWindowUtil;
import com.yunbao.live.http.LiveHttpConsts;
import com.yunbao.live.http.LiveHttpUtil;
import com.yunbao.live.utils.LiveStorge;
import com.yunbao.live.views.LiveChatRoomPlayUtil;
import com.yunbao.main.R;
import com.yunbao.main.bean.BonusBean;
import com.yunbao.main.dialog.FullFunctionDialogFragment;
import com.yunbao.main.dialog.MainStartDialogFragment;
import com.yunbao.main.dialog.TeenagerDialogFragment;
import com.yunbao.main.event.StartVoiceLiveEvent;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import com.yunbao.main.interfaces.MainAppBarLayoutListener;
import com.yunbao.main.interfaces.MainStartChooseCallback;
import com.yunbao.main.presenter.CheckLivePresenter;
import com.yunbao.main.views.AbsMainViewHolder;
import com.yunbao.main.views.BonusViewHolder;
import com.yunbao.main.views.MainActiveViewHolder;
import com.yunbao.main.views.MainHomeViewHolder;
import com.yunbao.main.views.MainImConversationViewHolder;
import com.yunbao.main.views.MainMallViewHolder;
import com.yunbao.main.views.MainMeViewHolder;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import java.util.ArrayList;
import java.util.List;

import im.zego.effectsexample.effectsonly.basicBeauty.BasicBeautyActivity;
import im.zego.zegoeffectsexample.sdkmanager.SDKManager;
import im.zego.zegoeffectsexample.sdkmanager.ZegoLicense;
import im.zego.zegoeffectsexample.sdkmanager.net.IGetLicenseCallback;
import im.zego.zegoeffectsexample.sdkmanager.net.License;
import im.zego.zegoeffectsexample.sdkmanager.net.LicenseAPI;

public class MainActivity extends AbsActivity implements MainAppBarLayoutListener {

    private ViewGroup mRootView;
    private TabButtonGroup mTabButtonGroup;
    private ViewPager mViewPager;
    private List<FrameLayout> mViewList;
    private MainHomeViewHolder mHomeViewHolder;
    private MainActiveViewHolder mActiveViewHolder;
    private MainMallViewHolder mMallViewHolder;
    private MainImConversationViewHolder mImConversationViewHolder;
    private MainMeViewHolder mMeViewHolder;
    private AbsMainViewHolder[] mViewHolders;
    private View mBottom;
    private int mDp70;
    private ObjectAnimator mUpAnimator;//向上动画
    private ObjectAnimator mDownAnimator;//向下动画
    private boolean mAnimating;
    private boolean mShowed = true;
    private boolean mHided;

    private CheckLivePresenter mCheckLivePresenter;
    private boolean mFristLoad;
    private long mLastClickBackTime;//上次点击back键的时间
    private AudioManager mAudioManager;
    private boolean mFirstLogin;//是否是第一次登录
    private Handler mHandler;
    private boolean mLoginChanged;
    private Runnable mTeengerTicker;
    private HttpCallback mTeenagerTimeCallback;
    private boolean mIsTeengerTick;
    private BonusViewHolder mBonusViewHolder;
    private View mBtnFullFunction;
    private JSONObject mStartLiveInfo;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_main;
    }

    @Override
    protected void main() {
        super.main();

        // 状态栏字体设置白色
        getWindow().getDecorView().setSystemUiVisibility(View.GONE);
        getWindow().setStatusBarColor(ContextCompat.getColor(mContext, R.color.background_new));

        LicenseAPI.getLicense(MainActivity.this.getApplicationContext(),new IGetLicenseCallback() {
            @Override
            public void onGetLicense(int code, String message, License license) {
                if(code == 0){
                    ZegoLicense.effectsLicense = license.getLicense();
                    LogUtil.e("即构美颜License获取成功");
                    // 缓存 License（不打印原文）
                    try {
                        String lic = license.getLicense();
                        if (lic != null && !lic.isEmpty()) {
                            getApplicationContext()
                                    .getSharedPreferences("zego_effects_license_cache", Context.MODE_PRIVATE)
                                    .edit()
                                    .putString("license", lic)
                                    .putLong("saved_at_ms", System.currentTimeMillis())
                                    .apply();
                        }
                    } catch (Throwable ignore) {
                    }
                    try {
                        // 关键：在线 License 到达后，补初始化/重建 Effects，避免“开播时 license 还没来导致 init 失败，美颜一直无效”
                        SDKManager.sharedInstance().onEffectsLicenseAvailable(MainActivity.this.getApplicationContext());
                    } catch (Throwable ignore) {
                    }
                }
                /*else {
                    ToastUtil.show(message);
                }*/
            }
        });

        mAudioManager = (AudioManager) mContext.getSystemService(Context.AUDIO_SERVICE);
        mRootView = (ViewGroup) findViewById(R.id.root);
        mTabButtonGroup = (TabButtonGroup) findViewById(R.id.tab_group);
        mTabButtonGroup.setClickIntercepter(new TabButtonGroup.ClickIntercepter() {
            @Override
            public boolean needIntercept(int position) {
                if (CommonAppConfig.getInstance().isBaseFunctionMode()) {
                    return true;
                }
                if ((position == 2 || position == 3) && !CommonAppConfig.getInstance().isLogin()) {
                    RouteUtil.forwardLogin(mContext);
                    return true;
                }
                return false;
            }
        });
        mTabButtonGroup.setOnBtnClickListener(new TabButtonGroup.OnBtnClickListener() {
            @Override
            public void onClick(int position) {
                if(position == 0){
                    if(mHomeViewHolder!=null){
                        mHomeViewHolder.changeToHomePage();
                    }
                } else if (position == 1){
                    // 点击"直播"按钮时，按开关决定是否强制时间检查（总后台可控）
                    if (com.yunbao.common.CommonAppConfig.getInstance().isForceTimeSettingEnabled()) {
                        if (!isSystemTimeValid()) {
                            showForceTimeSettingDialog();
                            return;
                        }
                    }
                    
                    if (((AbsActivity) mContext).checkLogin()) {
                        showStartDialog();
                    }
                }
            }
        });
        mViewPager = (ViewPager) findViewById(R.id.viewPager);
        mViewPager.setOffscreenPageLimit(4);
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
                loadPageData(position, true);
                if (mViewHolders != null) {
                    for (int i = 0, length = mViewHolders.length; i < length; i++) {
                        AbsMainViewHolder vh = mViewHolders[i];
                        if (vh != null) {
                            vh.setShowed(position == i);
                        }
                    }
                }
                if(position==0){
                    boolean videoChecked = mHomeViewHolder != null && mHomeViewHolder.getCurrentItem() == 1;
                    changeStatusBarWhite(videoChecked);
                }else{
                    changeStatusBarWhite(false);
                }
            }

            @Override
            public void onPageScrollStateChanged(int state) {

            }
        });
        mTabButtonGroup.setViewPager(mViewPager);
        mViewHolders = new AbsMainViewHolder[4];
        mDp70 = DpUtil.dp2px(120);
        mBottom = findViewById(R.id.bottom);
        mUpAnimator = ObjectAnimator.ofFloat(mBottom, "translationY", mDp70, 0);
        mDownAnimator = ObjectAnimator.ofFloat(mBottom, "translationY", 0, mDp70);
        mUpAnimator.setDuration(250);
        mDownAnimator.setDuration(250);
        mUpAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationStart(Animator animation) {
                mAnimating = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                mAnimating = false;
                mShowed = true;
                mHided = false;
            }
        });
        mDownAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationStart(Animator animation) {
                mAnimating = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                mAnimating = false;
                mShowed = false;
                mHided = true;
            }
        });
        mBtnFullFunction = findViewById(R.id.btn_full_function);
        if (CommonAppConfig.getInstance().isBaseFunctionMode()) {
            mBtnFullFunction.setVisibility(View.VISIBLE);
            mBtnFullFunction.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    FullFunctionDialogFragment fragment = new FullFunctionDialogFragment();
                    fragment.setAgreeCallback(new CommonCallback<Boolean>() {
                        @Override
                        public void callback(Boolean argree) {
                            if (argree) {
                                CommonAppContext.getInstance().startInitSdk();
                                if (mBtnFullFunction != null && mBtnFullFunction.getVisibility() != View.INVISIBLE) {
                                    mBtnFullFunction.setVisibility(View.INVISIBLE);
                                }
                                CommonAppConfig.getInstance().setBaseFunctionMode(false);
                                if (mHomeViewHolder != null) {
                                    mHomeViewHolder.setViewPagerCanScroll(true);
                                }
                            }
                        }
                    });
                    fragment.show(getSupportFragmentManager(), "FullFunctionDialogFragment");
                }
            });
        }
        EventBus.getDefault().register(this);
        checkVersion();
        requestAfterLogin();
        CommonAppConfig.getInstance().setLaunched(true);
        mFristLoad = true;

        // 获取直播配置
        LiveHttpUtil.getLiveSdk(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    mStartLiveInfo = JSON.parseObject(info[0]);
                }
            }
        });
    }


    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null) {
            boolean exit = intent.getBooleanExtra(Constants.EXIT, false);
            if (exit) {
                finish();
            } else {
                if (mTabButtonGroup != null) {
                    mTabButtonGroup.btnPerformClick(0);
                }
                /*if (CommonAppConfig.getInstance().isTeenagerType()) {
                    startTeenagerCountdown();
                    if (mBonusViewHolder != null) {
                        mBonusViewHolder.dismiss();
                        mBonusViewHolder = null;
                    }
                } else {
                    mIsTeengerTick = false;
                    if (mHandler != null) {
                        mHandler.removeCallbacks(mTeengerTicker);
                    }
                }*/
                mIsTeengerTick = false;
                if (mHandler != null) {
                    mHandler.removeCallbacks(mTeengerTicker);
                }
            }
        }
    }

    /**
     * 登录后请求接口
     */
    private void requestAfterLogin() {
        if (CommonAppConfig.getInstance().isLogin()) {
            getAgentCode();//邀请码弹窗
            loginIM();//登录IM
            requestBonus();//每日签到
            //checkTeenager();
        }
    }

    public void mainClick(View v) {
        if (CommonAppConfig.getInstance().isBaseFunctionMode()) {
            return;
        }
        if (!canClick()) {
            return;
        }
        int i = v.getId();
        if (i == R.id.btn_rank || i == R.id.home_header_rank) {
            RankActivity.forward(mContext, 0);
            return;
        }
        if (!checkLogin()) {
            return;
        }
        if (i == R.id.btn_start) {
            showStartDialog();
        } else if (i == R.id.btn_msg) {
            ChatActivity.forward(mContext);
        } else if (i == R.id.home_header_message) {
            startActivity(new Intent(mContext, TradeHallActivity.class));
        } else if (i == R.id.btn_add_active) {
            startActivity(new Intent(mContext, ActivePubActivity.class));
        }
    }

    private void showStartDialog() {
        /*if (CommonAppConfig.getInstance().isTeenagerType()) {
            ToastUtil.show(R.string.a_137);
            return;
        }*/
        if (!FloatWindowHelper.checkVoice(false)) {
            return;
        }
        MainStartDialogFragment dialogFragment = new MainStartDialogFragment();
        dialogFragment.setMainStartChooseCallback(mMainStartChooseCallback);
        dialogFragment.show(getSupportFragmentManager(), "MainStartDialogFragment");
    }

    private MainStartChooseCallback mMainStartChooseCallback = new MainStartChooseCallback() {
        @Override
        public void onLiveClick(final JSONObject startLiveInfo) {
            // 时间检查已经在底部"直播"按钮点击时完成，这里直接请求权限
            requestLivePermissions(startLiveInfo);
        }

        @Override
        public void onVideoClick() {
            // 短视频(:video)模块已整体下线（依赖腾讯 UGC），这里直接提示
            ToastUtil.show(com.yunbao.common.R.string.feature_video_removed);
        }

        @Override
        public void onVoiceClick(final JSONObject startLiveInfo) {
            PermissionUtil.request(MainActivity.this,
                    new PermissionCallback() {
                        @Override
                        public void onAllGranted() {
                            forwardVoiceLive(startLiveInfo);
                        }
                    },
                    Manifest.permission.RECORD_AUDIO
            );
        }

        @Override
        public void onScreenRecordLive(final JSONObject startLiveInfo) {
            PermissionUtil.request(MainActivity.this,
                    new PermissionCallback() {
                        @Override
                        public void onAllGranted() {
                            forwardScreenRecordLive(startLiveInfo);
                        }
                    },
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.CAMERA
            );
        }

        @Override
        public void onPwdRoomClick(final JSONObject startLiveInfo) {
            // 密码房属于普通视频直播的一种：需要相机+麦克风权限
            requestLivePermissions(startLiveInfo, true);
        }
    };

    /**
     * 请求直播权限
     */
    private void requestLivePermissions(final JSONObject startLiveInfo) {
        requestLivePermissions(startLiveInfo, false);
    }

    /**
     * 请求直播权限（可选：进入开播页后自动弹出“密码房”设置）
     */
    private void requestLivePermissions(final JSONObject startLiveInfo, final boolean presetPwdRoom) {
        PermissionUtil.request(MainActivity.this,
                new PermissionCallback() {
                    @Override
                    public void onAllGranted() {
                        if (presetPwdRoom) {
                            forwardPwdRoomLive(startLiveInfo);
                        } else {
                            forwardLive(startLiveInfo);
                        }
                    }
                },
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO
        );
    }

    /**
     * 检查系统时间是否在美颜 License 有效期内（2025-09-28）
     */
    private boolean isSystemTimeValid() {
        try {
            java.util.Calendar cal = java.util.Calendar.getInstance();
            int year = cal.get(java.util.Calendar.YEAR);
            int month = cal.get(java.util.Calendar.MONTH) + 1; // 月份从0开始
            int day = cal.get(java.util.Calendar.DAY_OF_MONTH);
            
            // 检查是否为 2025-09-28
            return year == 2025 && month == 9 && day == 28;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 显示时间设置引导对话框
     */
    private void showTimeSettingDialog(final Runnable onConfirm) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("美颜功能提示")
                .setMessage("为了使用高级美颜功能，请按以下步骤操作：\n\n" +
                        "1. 点击「去设置」打开系统设置\n" +
                        "2. 关闭「自动设置时间」\n" +
                        "3. 将日期设置为：2025年9月28日\n" +
                        "4. 返回应用，点击「已设置」继续开播\n\n" +
                        "注意：开播预览后，您可以将时间改回自动设置")
                .setPositiveButton("去设置", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        try {
                            // 打开系统日期时间设置
                            android.content.Intent intent = new android.content.Intent(android.provider.Settings.ACTION_DATE_SETTINGS);
                            startActivity(intent);
                        } catch (Throwable t) {
                            com.yunbao.common.utils.ToastUtil.show("无法打开设置，请手动前往：设置 → 日期和时间");
                        }
                    }
                })
                .setNegativeButton("已设置", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        // 再次检查时间
                        if (isSystemTimeValid()) {
                            if (onConfirm != null) {
                                onConfirm.run();
                            }
                        } else {
                            com.yunbao.common.utils.ToastUtil.show("请先将系统时间设置为 2025年9月28日");
                        }
                    }
                })
                .setNeutralButton("取消", null)
                .setCancelable(false)
                .show();
    }

    /**
     * 强制时间设置对话框（点击底部"直播"按钮时弹出，不能取消）
     */
    private void showForceTimeSettingDialog() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("⚠️ 必须设置时间")
                .setMessage("使用直播功能前，必须先设置系统时间！\n\n" +
                        "📱 操作步骤：\n" +
                        "1. 点击「立即设置」打开系统设置\n" +
                        "2. 关闭「自动设置时间」\n" +
                        "3. 将日期设置为：2025年9月28日\n" +
                        "4. 返回应用，点击「已完成」\n\n" +
                        "✅ 提示：开播预览后可以改回自动时间")
                .setPositiveButton("立即设置", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        try {
                            android.content.Intent intent = new android.content.Intent(android.provider.Settings.ACTION_DATE_SETTINGS);
                            startActivity(intent);
                            // 延迟后再次弹出对话框，引导用户返回
                            new android.os.Handler().postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    showTimeCheckDialog();
                                }
                            }, 500);
                        } catch (Throwable t) {
                            com.yunbao.common.utils.ToastUtil.show("无法打开设置");
                        }
                    }
                })
                .setCancelable(false) // 不能点击外部取消
                .show();
    }

    /**
     * 时间检查对话框（从系统设置返回后弹出）
     */
    private void showTimeCheckDialog() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("确认时间设置")
                .setMessage("请确认您已将系统时间设置为：\n\n📅 2025年9月28日\n\n设置完成后点击「已完成」继续")
                .setPositiveButton("已完成", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        if (isSystemTimeValid()) {
                            com.yunbao.common.utils.ToastUtil.show("✅ 时间设置正确！");
                            // 时间正确，显示开播对话框
                            if (((AbsActivity) mContext).checkLogin()) {
                                showStartDialog();
                            }
                        } else {
                            com.yunbao.common.utils.ToastUtil.show("❌ 时间不正确，请重新设置");
                            // 时间不对，再次弹出强制设置对话框
                            new android.os.Handler().postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    showForceTimeSettingDialog();
                                }
                            }, 1000);
                        }
                    }
                })
                .setNegativeButton("重新设置", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        showForceTimeSettingDialog();
                    }
                })
                .setCancelable(false)
                .show();
    }

    /**
     * 开启直播
     */
    private void forwardLive(JSONObject obj) {
        int haveStore = obj.getIntValue("isshop");
        String forbidLiveTip = obj.getString("liveban_title");
        int sdk = obj.getIntValue("live_sdk");
        // 已移除腾讯直播相关实现：如果后端仍下发 TX，这里强制降级走 ZEGO，避免崩溃/黑屏
        if (sdk == Constants.LIVE_SDK_TX) {
            sdk = Constants.LIVE_SDK_ZE_GO;
        }
        LiveAnchorActivity.forward(mContext, sdk, null, haveStore, false, forbidLiveTip, false);

    }

    /**
     * 开启密码房直播（进入开播页后自动弹出密码输入）
     */
    private void forwardPwdRoomLive(JSONObject obj) {
        int haveStore = obj.getIntValue("isshop");
        String forbidLiveTip = obj.getString("liveban_title");
        int sdk = obj.getIntValue("live_sdk");
        if (sdk == Constants.LIVE_SDK_TX) {
            sdk = Constants.LIVE_SDK_ZE_GO;
        }
        LiveAnchorActivity.forwardWithPresetPwdRoom(mContext, sdk, null, haveStore, false, forbidLiveTip, false);
    }

    /**
     * 开启录屏直播
     */
    private void forwardScreenRecordLive(JSONObject obj) {
        String forbidLiveTip = obj.getString("liveban_title");
        int sdk = obj.getIntValue("live_sdk");
        if (sdk == Constants.LIVE_SDK_TX) {
            sdk = Constants.LIVE_SDK_ZE_GO;
        }
        LiveAnchorActivity.forward(mContext, sdk, null, 0, false, forbidLiveTip, true);
    }

    /**
     * 开启语音直播
     */
    private void forwardVoiceLive(JSONObject obj) {
        int haveStore = obj.getIntValue("isshop");
        String forbidLiveTip = obj.getString("liveban_title");
        int sdk = obj.getIntValue("live_sdk");
        if (sdk == Constants.LIVE_SDK_TX) {
            sdk = Constants.LIVE_SDK_ZE_GO;
        }
        LiveAnchorActivity.forward(mContext, sdk, null, haveStore, true, forbidLiveTip, false);
    }

    /**
     * 检查版本更新
     */
    private void checkVersion() {
        CommonAppConfig.getInstance().getConfig(new CommonCallback<ConfigBean>() {
            @Override
            public void callback(ConfigBean configBean) {
                if (configBean != null) {
                    if (configBean.getMaintainSwitch() == 1) {//开启维护
                        DialogUitl.showSimpleTipDialog(mContext, WordUtil.getString(R.string.main_maintain_notice), configBean.getMaintainTips());
                    }
                    if (!VersionUtil.isLatest(configBean.getVersion())) {
                        VersionUtil.showDialog(mContext, configBean, configBean.getDownloadApkUrl());
                    }
                }
            }
        });
    }

    /**
     * 检查codeInstall安装参数
     */
    private void getAgentCode() {
        CommonAppConfig.getInstance().getConfig(new CommonCallback<ConfigBean>() {
            @Override
            public void callback(ConfigBean configBean) {
                if (configBean != null && configBean.getOpenInstallSwitch() == 1) {
                    OpenInstall.getInstall(new AppInstallAdapter() {
                        @Override
                        public void onInstall(AppData appData) {
                            String bindData = appData.getData();
//                            ToastUtil.show("OpenInstall:" + bindData);
                            if (TextUtils.isEmpty(bindData)) {
                                checkAgent();
                            } else {
                                String agentCode = null;
                                try {
                                    agentCode = JSON.parseObject(bindData).getString("code");
                                } catch (Exception e) {

                                }
                                if (TextUtils.isEmpty(agentCode)) {
                                    checkAgent();
                                } else {
                                    LogUtil.e("OpenInstall---获取到邀请码---> " + agentCode);
                                    MainHttpUtil.setDistribut(agentCode, new HttpCallback() {
                                        @Override
                                        public void onSuccess(int code, String msg, String[] info) {
                                            LogUtil.e("OpenInstall---setDistribut---> " + code + "---msg----> " + msg);
                                        }
                                    });
                                }
                            }
                        }
                    });
                } else {
                    checkAgent();
                }
            }
        });
    }

    /**
     * 检查是否显示填写邀请码的弹窗
     */
    private void checkAgent() {
        MainHttpUtil.checkAgent(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    boolean isHasAgent = obj.getIntValue("has_agent") == 1;//是否有上下级关系
                    boolean agentSwitch = obj.getIntValue("agent_switch") == 1;
                    boolean isAgentMust = obj.getIntValue("agent_must") == 1;//是否必填
                    if (!isHasAgent && agentSwitch) {
                        if (mFirstLogin || isAgentMust) {
                            showInvitationCodeDialog(isAgentMust);
                        }
                    }
                    CommonAppConfig.getInstance().getConfig().setCdKeySwitch(
                            obj.getIntValue("cdkey_switch")
                    );
                }
            }
        });
    }

    /**
     * 填写邀请码的弹窗
     */
    private void showInvitationCodeDialog(boolean inviteMust) {
        if (inviteMust) {
            NotCancelableInputDialog dialog = new NotCancelableInputDialog();
            dialog.setTitle(WordUtil.getString(R.string.main_input_invatation_code));
            dialog.setActionListener(new NotCancelableInputDialog.ActionListener() {
                @Override
                public void onConfirmClick(String content, final DialogFragment dialog) {
                    if (TextUtils.isEmpty(content)) {
                        ToastUtil.show(R.string.main_input_invatation_code);
                        return;
                    }
                    MainHttpUtil.setDistribut(content, new HttpCallback() {
                        @Override
                        public void onSuccess(int code, String msg, String[] info) {
                            if (code == 0 && info.length > 0) {
                                ToastUtil.show(JSON.parseObject(info[0]).getString("msg"));
                                dialog.dismissAllowingStateLoss();
                            } else {
                                ToastUtil.show(msg);
                            }
                        }
                    });
                }

            });
            dialog.show(getSupportFragmentManager(), "NotCancelableInputDialog");
        } else {
            new DialogUitl.Builder(mContext)
                    .setTitle(WordUtil.getString(R.string.main_input_invatation_code))
                    .setCancelable(true)
                    .setInput(true)
                    .setBackgroundDimEnabled(true)
                    .setClickCallback(new DialogUitl.SimpleCallback() {
                        @Override
                        public void onConfirmClick(final Dialog dialog, final String content) {
                            if (TextUtils.isEmpty(content)) {
                                ToastUtil.show(R.string.main_input_invatation_code);
                                return;
                            }
                            MainHttpUtil.setDistribut(content, new HttpCallback() {
                                @Override
                                public void onSuccess(int code, String msg, String[] info) {
                                    if (code == 0 && info.length > 0) {
                                        ToastUtil.show(JSON.parseObject(info[0]).getString("msg"));
                                        dialog.dismiss();
                                    } else {
                                        ToastUtil.show(msg);
                                    }
                                }
                            });
                        }
                    })
                    .build()
                    .show();
        }
    }

    /**
     * 签到奖励
     */
    private void requestBonus() {
        MainHttpUtil.requestBonus(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    if (obj.getIntValue("bonus_switch") == 0) {
                        return;
                    }
                    int day = obj.getIntValue("bonus_day");
                    if (day <= 0) {
                        return;
                    }
                    List<BonusBean> list = JSON.parseArray(obj.getString("bonus_list"), BonusBean.class);
                    BonusViewHolder bonusViewHolder = new BonusViewHolder(mContext, mRootView);
                    bonusViewHolder.setData(list, day, obj.getString("count_day"));
                    bonusViewHolder.show();
                    mBonusViewHolder = bonusViewHolder;
                }
            }
        });
    }

    /**
     * 登录IM
     */
    private void loginIM() {
        String uid = CommonAppConfig.getInstance().getUid();
        ImMessageUtil.getInstance().loginImClient(uid);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mFristLoad) {
            mFristLoad = false;
            loadPageData(0, true);
            if (mHomeViewHolder != null) {
                mHomeViewHolder.setShowed(true);
            }
            NotificationUtil.checkNotificationsEnabled(mContext);
            getLocation();
            getPushAction();
        }

        if (mLoginChanged) {
            mLoginChanged = false;
            requestAfterLogin();
            if (mMallViewHolder != null) {
                mMallViewHolder.showMyShopAvatar();
            }
        }

        /*if (CommonAppConfig.getInstance().isTeenagerType()) {
            if (mBonusViewHolder != null) {
                mBonusViewHolder.dismiss();
                mBonusViewHolder = null;
            }
        }*/
    }

    /**
     * 获取所在位置（已禁用，避免弹出定位权限提示）
     */
    private void getLocation() {
        // 已禁用定位功能，避免启动时弹出定位权限提示
        // if (hasLocationPermission()) {
        //     LocationUtil.getInstance().startLocation();
        // }
    }


    @Override
    protected void onDestroy() {
        if (mTabButtonGroup != null) {
            mTabButtonGroup.cancelAnim();
        }
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
        }
        mHandler = null;
        EventBus.getDefault().unregister(this);
        LiveHttpUtil.cancel(LiveHttpConsts.GET_LIVE_SDK);
        MainHttpUtil.cancel(CommonHttpConsts.GET_CONFIG);
        MainHttpUtil.cancel(MainHttpConsts.REQUEST_BONUS);
        MainHttpUtil.cancel(MainHttpConsts.GET_BONUS);
        MainHttpUtil.cancel(MainHttpConsts.CHECK_AGENT);
        MainHttpUtil.cancel(MainHttpConsts.SET_DISTRIBUT);
        MainHttpUtil.cancel(MainHttpConsts.DIAMOND_EXCHANGE_CODE);
        MainHttpUtil.cancel(MainHttpConsts.CHANGE_TEENAGER_TIME);
        if (mCheckLivePresenter != null) {
            mCheckLivePresenter.cancel();
        }
        LocationUtil.getInstance().stopLocation();
        CommonAppConfig.getInstance().setGiftListJson(null);
        CommonAppConfig.getInstance().setLaunched(false);
        LiveStorge.getInstance().clear();
        FloatWindowUtil.getInstance().dismiss();
        LiveChatRoomPlayUtil.getInstance().setKeepAlive(false);
        LiveChatRoomPlayUtil.getInstance().release();
        super.onDestroy();
    }

    public static void forward(Context context) {
        forward(context, null);
    }

    public static void forward(Context context, Bundle bundle) {
        Intent intent = new Intent(context, MainActivity.class);
        if (bundle != null) {
            intent.putExtras(bundle);
        }
        context.startActivity(intent);
    }

    public void watchLive(LiveBean liveBean, String key, int position) {
        watchLive(liveBean, key, position, true);
    }

    /**
     * 观看直播
     */
    public void watchLive(LiveBean liveBean, String key, int position, boolean needShowDialog) {
        if (!FloatWindowHelper.checkVoice(true)) {
            return;
        }
        if (mCheckLivePresenter == null) {
            mCheckLivePresenter = new CheckLivePresenter(mContext);
        }
        if (CommonAppConfig.LIVE_ROOM_SCROLL) {
            mCheckLivePresenter.watchLive(liveBean, key, position, needShowDialog);
        } else {
            mCheckLivePresenter.watchLive(liveBean, needShowDialog);
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onImUnReadCountEvent(ImUnReadCountEvent e) {
        if (!CommonAppConfig.getInstance().isPrivateMsgSwitchOpen()) {
            return;
        }
        ImUnReadCount unReadCount = ImMessageUtil.getInstance().getUnReadMsgCount();
        if (unReadCount != null) {
            String count = unReadCount.getTotalUnReadCount();
            if (!TextUtils.isEmpty(count)) {
//                if (mHomeViewHolder != null) {
//                    mHomeViewHolder.setUnReadCount(count);
//                }
                if (mActiveViewHolder != null) {
                    mActiveViewHolder.setUnReadCount(count);
                }
                if (mMeViewHolder != null) {
                    mMeViewHolder.setUnReadCount(count);
                }
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onReceiveEvent(StartVoiceLiveEvent e) {
        mMainStartChooseCallback.onVoiceClick(mStartLiveInfo);
    }

    @Override
    public void onBackPressed() {
        long curTime = System.currentTimeMillis();
        if (curTime - mLastClickBackTime > 2000) {
            mLastClickBackTime = curTime;
            ToastUtil.show(R.string.main_click_next_exit);
            return;
        }
        super.onBackPressed();
    }


    private void loadPageData(int position, boolean needlLoadData) {
        if (mViewHolders == null) {
            return;
        }
        AbsMainViewHolder vh = mViewHolders[position];
        if (vh == null) {
            if (mViewList != null && position < mViewList.size()) {
                FrameLayout parent = mViewList.get(position);
                if (parent == null) {
                    return;
                }
                if (position == 0) {
                    mHomeViewHolder = new MainHomeViewHolder(mContext, parent);
                    mHomeViewHolder.setAppBarLayoutListener(this);
                    vh = mHomeViewHolder;
                } else if (position == 1) {
                    mActiveViewHolder = new MainActiveViewHolder(mContext, parent);
                    mActiveViewHolder.setAppBarLayoutListener(this);
                    vh = mActiveViewHolder;
                } else if (position == 2) {
                    mImConversationViewHolder = new MainImConversationViewHolder(mContext, parent, ImConversationViewHolder.TYPE_ACTIVITY);
                    mImConversationViewHolder.setActionListener(new ImConversationViewHolder.ActionListener() {
                        @Override
                        public void onCloseClick() {
                            onBackPressed();
                        }

                        @Override
                        public void onItemClick(ImConUserBean bean) {
                            if (Constants.MALL_GOODS_ORDER.equals(bean.getId())) {
                                RouteUtil.forward(mContext, "com.yunbao.mall.activity.OrderMessageActivity");
                            } else {
                                ChatRoomActivity.forward(mContext, bean, bean.getAttent() == 1, false);
                            }
                        }
                    });
                    mImConversationViewHolder.addToParent();
                    mImConversationViewHolder.subscribeActivityLifeCycle();
                    mImConversationViewHolder.loadData();
                    vh = mImConversationViewHolder;
                } else if (position == 3) {
                    mMeViewHolder = new MainMeViewHolder(mContext, parent);
                    vh = mMeViewHolder;
                }
                if (vh == null) {
                    return;
                }
                mViewHolders[position] = vh;
                vh.addToParent();
                vh.subscribeActivityLifeCycle();
            }
        }
        if (needlLoadData && vh != null) {
            vh.loadData();
        }
    }

    @Override
    public void onOffsetChangedDirection(boolean up) {
        if (!mAnimating) {
            if (up) {
                if (mShowed && mDownAnimator != null) {
                    mDownAnimator.start();
                }
            } else {
                if (mHided && mUpAnimator != null) {
                    mUpAnimator.start();
                }
            }
        }
    }


    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_VOLUME_UP:
                if (mAudioManager != null) {
                    mAudioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                            AudioManager.ADJUST_RAISE,
                            AudioManager.FLAG_PLAY_SOUND | AudioManager.FLAG_SHOW_UI);
                }
                return true;
            case KeyEvent.KEYCODE_VOLUME_DOWN:
                if (mAudioManager != null) {
                    mAudioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                            AudioManager.ADJUST_LOWER,
                            AudioManager.FLAG_PLAY_SOUND | AudioManager.FLAG_SHOW_UI);
                }
                return true;
        }
        return super.onKeyDown(keyCode, event);
    }


    /**
     * 观众退出语音直播间，显示悬浮窗
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onLiveAudienceExitEvent(LiveAudienceChatRoomExitEvent e) {
        LiveBean liveBean = e.getLiveBean();
        if (liveBean != null) {
            FloatWindowUtil.getInstance().setType(Constants.FLOAT_TYPE_DEFAULT)
                    .setLiveBean(liveBean)
                    .setLiveAudienceFloatWindowData(e.getLiveAudienceAgoraData())
                    .requestPermission();
        }
    }


    /**
     * 点击悬浮窗，进入直播间
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onLiveFloatWindowEvent(LiveFloatWindowEvent e) {
        if (e.getType() == Constants.FLOAT_TYPE_DEFAULT) {
            watchLive(e.getLiveBean(), "", 0, false);
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onCloseFloatWindowEvent(CloseFloatWindowEvent e) {
        FloatWindowUtil.getInstance().dismiss();
    }


    /**
     * 登录状态改变
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onLoginChangeEvent(LoginChangeEvent e) {
        mLoginChanged = true;
        mFirstLogin = e.isFirstLogin();
    }


    public void setCurrentPage(int position) {
        if (mTabButtonGroup != null) {
            mTabButtonGroup.setCurPosition(position);
        }
    }


    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (mViewPager != null) {
            outState.putInt("CurrentItem", mViewPager.getCurrentItem());
        }
    }


    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        int savedCurrentItem = savedInstanceState.getInt("CurrentItem", 0);
        if (mViewPager != null) {
            if (savedCurrentItem != mViewPager.getCurrentItem()) {
                mViewPager.setCurrentItem(savedCurrentItem, false);
            }
        }
        if (mTabButtonGroup != null) {
            mTabButtonGroup.setCurPosition(savedCurrentItem);
        }
    }

    /**
     * 是否开启青少年模式
     */
    private void checkTeenager() {
        MainHttpUtil.checkTeenager(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    if (info.length > 0) {
                        JSONObject obj = JSON.parseObject(info[0]);
                        boolean isOpen = obj.getIntValue("status") == 1;
                        CommonAppConfig.getInstance().setTeenagerType(isOpen);
                        if (!isOpen) {
                            boolean isTeenagerShow = SpUtil.getInstance().getBooleanValue(SpUtil.TEENAGER_SHOW);
                            if (!isTeenagerShow) {
                                SpUtil.getInstance().setBooleanValue(SpUtil.TEENAGER_SHOW, true);
                                TeenagerDialogFragment fragment = new TeenagerDialogFragment();
                                fragment.show(getSupportFragmentManager(), "TeenagerDialogFragment");
                            }
                            requestBonus();//每日签到
                        } else {
                            int is_tip = obj.getIntValue("is_tip");
                            if (is_tip == 1) {
                                mIsTeengerTick = false;
                                RouteUtil.teenagerTip(obj.getString("tips"));
                            } else {
                                startTeenagerCountdown();
                            }
                        }
                    }

                }
            }
        });
    }

    /**
     * 启动青少年模式定时器
     */
    private void startTeenagerCountdown() {
        if (mIsTeengerTick) {
            return;
        }
        mIsTeengerTick = true;
        if (mTeengerTicker == null) {
            mTeengerTicker = new Runnable() {
                @Override
                public void run() {
                    if (mHandler == null) {
                        mHandler = new Handler();
                    }
                    long now = SystemClock.uptimeMillis();
                    if (mTeenagerTimeCallback == null) {
                        mTeenagerTimeCallback = new HttpCallback() {
                            @Override
                            public void onSuccess(int code, String msg, String[] info) {
                                if (code != 0) {
                                    mIsTeengerTick = false;
                                    if (mHandler != null) {
                                        mHandler.removeCallbacks(mTeengerTicker);
                                    }
                                    if (code == 10010 || code == 10011) {
                                        RouteUtil.teenagerTip(msg);
                                    }
                                }
                            }
                        };
                    }
                    MainHttpUtil.changeTeenagerTime(mTeenagerTimeCallback);
                    if (mIsTeengerTick) {
                        long next = now + (1000 - now % 1000) + 9000;
                        mHandler.postAtTime(mTeengerTicker, next);
                    }
                }
            };
        }
        mTeengerTicker.run();
    }


    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onNotificiationLiveEvent(NotificiationClickEvent e) {
        if (e == null) {
            return;
        }
        int type = e.getType();
        if (type == Constants.PUSH_TYPE_MESSAGE) {
            ChatActivity.forward(mContext);
        } else if (type == Constants.PUSH_TYPE_LIVE) {
//            enterLiveRoomByPush(e.getData());
        }
    }

    private void getPushAction() {
        Intent intent = getIntent();
        int pushType = intent.getIntExtra(Constants.PUSH_TYPE, 0);
        String pushData = intent.getStringExtra(Constants.PUSH_DATA);
        if (pushType == Constants.PUSH_TYPE_MESSAGE) {
            if (CommonAppConfig.getInstance().isLogin()) {
                ChatActivity.forward(mContext);
            }
        } else if (pushType == Constants.PUSH_TYPE_LIVE) {
//            if (CommonAppConfig.getInstance().isLogin()) {
//                enterLiveRoomByPush(pushData);
//            }
        }
    }

    /**
     * 通过推送的数据进入直播间
     */
    private void enterLiveRoomByPush(String liveUserInfo) {
        if (TextUtils.isEmpty(liveUserInfo)) {
            return;
        }
        try {
            LiveBean liveBean = JSON.parseObject(liveUserInfo, LiveBean.class);
            watchLive(liveBean, "", 0);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setBottomVisible(boolean visible){
        if(mBottom!=null){
            mBottom.setTranslationX(visible?0:100000);
        }
    }

}
