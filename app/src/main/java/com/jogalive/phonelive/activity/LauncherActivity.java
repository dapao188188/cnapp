package com.jogalive.phonelive.activity;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.view.TextureView;
import android.view.TextureView.SurfaceTextureListener;
import android.graphics.SurfaceTexture;
import android.view.Surface;
import android.net.Uri;
import android.media.MediaPlayer;
import android.graphics.Matrix;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.AdBean;
import com.yunbao.common.bean.ConfigBean;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.custom.CircleProgress;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.CommonHttpConsts;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.LanguageUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.views.LauncherAdViewHolder;
import com.yunbao.main.activity.MainActivity;
import com.yunbao.main.dialog.OnShelfLoginTipDialogFragment;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import com.jogalive.phonelive.AppContext;
import com.jogalive.phonelive.R;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by cxf on 2018/9/17.
 */
public class LauncherActivity extends AppCompatActivity implements View.OnClickListener {

    private static final String TAG = "LauncherActivity";
    private static final int WHAT_GET_CONFIG = 0;
    private static final int WHAT_COUNT_DOWN = 1;
    private Handler mHandler;
    protected Context mContext;
    private ViewGroup mRoot;
    private ImageView mCover;
    private TextureView mVideoSplash;
    private MediaPlayer mMediaPlayer;
    private ViewGroup mContainer;
    private CircleProgress mCircleProgress;
    private List<AdBean> mAdList;
    private List<ImageView> mImageViewList;
    private int mMaxProgressVal;
    private int mCurProgressVal;
    private int mAdIndex;
    private int mInterval = 2000;
    private View mBtnSkipImage;
    private View mBtnSkipVideo;
    private LauncherAdViewHolder mLauncherAdViewHolder;
    private boolean mForward;
    private View mAdTip;
    private boolean mGetConfig;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LanguageUtil.attachBaseContext(newBase));
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //下面的代码是为了防止一个bug:
        // 收到极光通知后，点击通知，如果没有启动app,则启动app。然后切后台，再次点击桌面图标，app会重新启动，而不是回到前台。
        Intent intent = getIntent();
        if (!isTaskRoot()
                && intent != null
                && intent.hasCategory(Intent.CATEGORY_LAUNCHER)
                && intent.getAction() != null
                && intent.getAction().equals(Intent.ACTION_MAIN)) {
            finish();
            return;
        }
        setStatusBar();
        setContentView(R.layout.activity_launcher);
        if (android.os.Build.VERSION.SDK_INT != Build.VERSION_CODES.O) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        }
        mContext = this;
        mRoot = findViewById(R.id.root);
        mCover = findViewById(R.id.cover);
        mVideoSplash = findViewById(R.id.video_splash);
        mCircleProgress = findViewById(R.id.progress);
        mContainer = findViewById(R.id.container);
        mBtnSkipImage = findViewById(R.id.btn_skip_img);
        mBtnSkipVideo = findViewById(R.id.btn_skip_video);
        mBtnSkipImage.setOnClickListener(this);
        mBtnSkipVideo.setOnClickListener(this);
        mAdTip = findViewById(R.id.ad_tip);
        
        // 尝试播放启动视频
        playSplashVideo();
        mHandler = new Handler() {
            @Override
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case WHAT_GET_CONFIG:
                        getConfig();
                        break;
                    case WHAT_COUNT_DOWN:
                        updateCountDown();
                        break;
                }
            }
        };
        boolean baseFunctionMode = CommonAppConfig.getInstance().isBaseFunctionMode();
        //已登录，显示引导页
        if (!baseFunctionMode) {
            AppContext.initSdk();
            mHandler.sendEmptyMessageDelayed(WHAT_GET_CONFIG, 1000);
        } else {
            //未登录，显示隐私条款
            OnShelfLoginTipDialogFragment fragment = new OnShelfLoginTipDialogFragment();
            fragment.setAgreeCallback(new CommonCallback<Boolean>() {
                @Override
                public void callback(Boolean argree) {
                    if (argree) {
                        AppContext.initSdk();
                        CommonAppConfig.getInstance().setBaseFunctionMode(false);
                    }
                    mHandler.sendEmptyMessageDelayed(WHAT_GET_CONFIG, 1000);
                }
            });
            fragment.show(getSupportFragmentManager(), "LoginTipDialogFragment");
        }
    }

    /**
     * 播放启动视频
     * 支持从以下位置加载视频：
     * 1. assets/splash_video.mp4
     * 2. raw/splash_video.mp4 (需要在res/raw目录下放置)
     * 如果视频不存在，则显示静态图片
     * 视频会铺满屏幕，保持宽高比，两侧裁剪（centerCrop效果）
     */
    private void playSplashVideo() {
        try {
            final String[] videoPath = {null};
            final Uri[] videoUri = {null};
            
            // 方法1: 从assets目录加载（推荐，不占用APK资源）
            try {
                String assetPath = "splash_video.mp4";
                java.io.InputStream inputStream = getAssets().open(assetPath);
                File videoFile = new File(getCacheDir(), assetPath);
                java.io.FileOutputStream outputStream = new java.io.FileOutputStream(videoFile);
                byte[] buffer = new byte[8192];
                int length;
                while ((length = inputStream.read(buffer)) > 0) {
                    outputStream.write(buffer, 0, length);
                }
                outputStream.close();
                inputStream.close();
                videoPath[0] = videoFile.getAbsolutePath();
                LogUtil.e(TAG, "从assets加载视频成功");
            } catch (Exception e) {
                LogUtil.e(TAG, "从assets加载视频失败，尝试从raw加载: " + e.getMessage());
            }
            
            // 方法2: 从raw目录加载
            if (videoPath[0] == null) {
                try {
                    int rawId = getResources().getIdentifier("splash_video", "raw", getPackageName());
                    if (rawId != 0) {
                        videoUri[0] = Uri.parse("android.resource://" + getPackageName() + "/" + rawId);
                        LogUtil.e(TAG, "从raw加载视频成功");
                    }
                } catch (Exception e) {
                    LogUtil.e(TAG, "从raw加载视频失败: " + e.getMessage());
                }
            }
            
            // 如果视频不存在，使用静态图片
            if (videoPath[0] == null && videoUri[0] == null) {
                onVideoError();
                return;
            }
            
            // 设置TextureView可见
            mVideoSplash.setVisibility(View.VISIBLE);
            mCover.setVisibility(View.GONE);
            findViewById(R.id.cover_center).setVisibility(View.GONE);
            
            // 设置SurfaceTexture监听
            mVideoSplash.setSurfaceTextureListener(new SurfaceTextureListener() {
                // 保存TextureView的尺寸
                private int mViewWidth = 0;
                private int mViewHeight = 0;
                
                /**
                 * 计算并应用视频缩放（centerCrop效果）
                 */
                private void applyVideoTransform(int viewWidth, int viewHeight) {
                    if (mMediaPlayer == null) {
                        return;
                    }
                    
                    int videoWidth = mMediaPlayer.getVideoWidth();
                    int videoHeight = mMediaPlayer.getVideoHeight();
                    
                    if (videoWidth > 0 && videoHeight > 0 && viewWidth > 0 && viewHeight > 0) {
                        // 计算缩放比例（centerCrop效果：铺满屏幕，保持宽高比，两侧裁剪）
                        float scaleX = (float) viewWidth / videoWidth;
                        float scaleY = (float) viewHeight / videoHeight;
                        float scale = Math.max(scaleX, scaleY); // 取较大值，确保铺满屏幕
                        
                        // 计算缩放后的尺寸
                        float scaledWidth = videoWidth * scale;
                        float scaledHeight = videoHeight * scale;
                        
                        // 计算偏移量（居中）
                        float dx = (viewWidth - scaledWidth) / 2f;
                        float dy = (viewHeight - scaledHeight) / 2f;
                        
                        // 应用Matrix变换（centerCrop效果）
                        // 使用setScale和postTranslate，更简单直接
                        Matrix matrix = new Matrix();
                        // 重置Matrix
                        matrix.reset();
                        // 先缩放（从左上角(0,0)开始）
                        matrix.setScale(scale, scale);
                        // 然后平移到中心（在缩放后的坐标系中）
                        matrix.postTranslate(dx, dy);
                        mVideoSplash.setTransform(matrix);
                        
                        LogUtil.e(TAG, "视频缩放应用: view=" + viewWidth + "x" + viewHeight + 
                                ", video=" + videoWidth + "x" + videoHeight + 
                                ", scale=" + scale + ", offset=(" + dx + "," + dy + ")");
                    }
                }
                
                @Override
                public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
                    mViewWidth = width;
                    mViewHeight = height;
                    
                    try {
                        // 创建MediaPlayer
                        mMediaPlayer = new MediaPlayer();
                        Surface videoSurface = new Surface(surface);
                        mMediaPlayer.setSurface(videoSurface);
                        
                        // 设置数据源
                        if (videoPath[0] != null) {
                            mMediaPlayer.setDataSource(videoPath[0]);
                        } else if (videoUri[0] != null) {
                            mMediaPlayer.setDataSource(mContext, videoUri[0]);
                        }
                        
                        // 设置循环播放（可选）
                        mMediaPlayer.setLooping(false);
                        
                        // 准备播放
                        mMediaPlayer.prepareAsync();
                        
                        // 准备完成回调
                        mMediaPlayer.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                            @Override
                            public void onPrepared(MediaPlayer mp) {
                                // 开始播放
                                mp.start();
                                
                                // 延迟应用变换，确保视频已经开始渲染
                                mVideoSplash.postDelayed(new Runnable() {
                                    @Override
                                    public void run() {
                                        // 使用保存的TextureView尺寸计算缩放
                                        int viewW = mViewWidth > 0 ? mViewWidth : mVideoSplash.getWidth();
                                        int viewH = mViewHeight > 0 ? mViewHeight : mVideoSplash.getHeight();
                                        
                                        if (viewW > 0 && viewH > 0) {
                                            applyVideoTransform(viewW, viewH);
                                        } else {
                                            // 如果尺寸仍为0，再延迟一帧
                                            mVideoSplash.post(new Runnable() {
                                                @Override
                                                public void run() {
                                                    int w = mVideoSplash.getWidth();
                                                    int h = mVideoSplash.getHeight();
                                                    if (w > 0 && h > 0) {
                                                        applyVideoTransform(w, h);
                                                    }
                                                }
                                            });
                                        }
                                    }
                                }, 50); // 延迟50ms，确保视频开始渲染
                                
                                LogUtil.e(TAG, "启动视频播放成功");
                            }
                        });
                        
                        // 播放完成回调
                        mMediaPlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                            @Override
                            public void onCompletion(MediaPlayer mp) {
                                onVideoFinished();
                            }
                        });
                        
                        // 错误回调
                        mMediaPlayer.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                            @Override
                            public boolean onError(MediaPlayer mp, int what, int extra) {
                                LogUtil.e(TAG, "视频播放错误: what=" + what + ", extra=" + extra);
                                onVideoError();
                                return true;
                            }
                        });
                        
                    } catch (Exception e) {
                        LogUtil.e(TAG, "播放视频异常: " + e.getMessage());
                        onVideoError();
                    }
                }
                
                @Override
                public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int width, int height) {
                    mViewWidth = width;
                    mViewHeight = height;
                    
                    // 尺寸改变时重新计算缩放（如果视频已准备好）
                    if (mMediaPlayer != null) {
                        try {
                            int videoWidth = mMediaPlayer.getVideoWidth();
                            int videoHeight = mMediaPlayer.getVideoHeight();
                            if (videoWidth > 0 && videoHeight > 0) {
                                applyVideoTransform(width, height);
                            }
                        } catch (Exception e) {
                            LogUtil.e(TAG, "重新计算视频缩放异常: " + e.getMessage());
                        }
                    }
                }
                
                @Override
                public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
                    // 释放MediaPlayer
                    releaseMediaPlayer();
                    return false;
                }
                
                @Override
                public void onSurfaceTextureUpdated(SurfaceTexture surface) {
                    // 不需要处理
                }
            });
            
        } catch (Exception e) {
            LogUtil.e(TAG, "播放启动视频异常: " + e.getMessage());
            onVideoError();
        }
    }
    
    /**
     * 释放MediaPlayer资源
     */
    private void releaseMediaPlayer() {
        if (mMediaPlayer != null) {
            try {
                mMediaPlayer.stop();
                mMediaPlayer.release();
            } catch (Exception e) {
                LogUtil.e(TAG, "释放MediaPlayer异常: " + e.getMessage());
            }
            mMediaPlayer = null;
        }
    }
    
    /**
     * 视频播放完成
     */
    private void onVideoFinished() {
        releaseMediaPlayer();
        mVideoSplash.setVisibility(View.GONE);
        // 继续正常的启动流程
        if (!mGetConfig) {
            mHandler.sendEmptyMessageDelayed(WHAT_GET_CONFIG, 100);
        }
    }
    
    /**
     * 视频播放出错或不存在，回退到静态图片
     */
    private void onVideoError() {
        releaseMediaPlayer();
        mVideoSplash.setVisibility(View.GONE);
        mCover.setVisibility(View.VISIBLE);
        // 继续正常的启动流程
        if (!mGetConfig) {
            mHandler.sendEmptyMessageDelayed(WHAT_GET_CONFIG, 100);
        }
    }

    private void checkHasAdLink(int index) {
        if (index >= 0 && index < mAdList.size()) {
            AdBean adBean = mAdList.get(index);
            if (adBean != null && !TextUtils.isEmpty(adBean.getLink())) {
                if (mAdTip.getVisibility() != View.VISIBLE) {
                    mAdTip.setVisibility(View.VISIBLE);
                }
            } else {
                if (mAdTip.getVisibility() == View.VISIBLE) {
                    mAdTip.setVisibility(View.INVISIBLE);
                }
            }
        }
    }

    /**
     * 图片倒计时
     */
    private void updateCountDown() {
        mCurProgressVal += 100;
        if (mCurProgressVal > mMaxProgressVal) {
            return;
        }
        if (mCircleProgress != null) {
            mCircleProgress.setCurProgress(mCurProgressVal);
        }
        int index = mCurProgressVal / mInterval;
        if (index < mAdList.size() && mAdIndex != index) {
            View v = mImageViewList.get(mAdIndex);
            if (v != null && v.getVisibility() == View.VISIBLE) {
                v.setVisibility(View.INVISIBLE);
            }
            mAdIndex = index;
            checkHasAdLink(index);
        }
        if (mCurProgressVal < mMaxProgressVal) {
            if (mHandler != null) {
                mHandler.sendEmptyMessageDelayed(WHAT_COUNT_DOWN, 100);
            }
        } else if (mCurProgressVal == mMaxProgressVal) {
            checkUidAndToken();
        }
    }


    /**
     * 获取Config信息
     */

    private void getConfig() {
                if (mGetConfig) {
                    return;
                }
        // 标记已发起请求（防止重复调用），无论成功/失败都必须保证最终会进入主界面，避免卡在启动页
                mGetConfig = true;

        final boolean[] success = {false};
        CommonHttpUtil.getConfig(new com.yunbao.common.http.HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                success[0] = true;
                if (code == 0 && info != null && info.length > 0) {
                    try {
                        JSONObject obj = JSON.parseObject(info[0]);
                        ConfigBean bean = JSON.toJavaObject(obj, ConfigBean.class);
                        CommonAppConfig.getInstance().setConfig(bean);
                        CommonAppConfig.getInstance().setLevel(obj.getString("level"));
                        CommonAppConfig.getInstance().setAnchorLevel(obj.getString("levelanchor"));
                        SpUtil.getInstance().setStringValue(SpUtil.CONFIG, info[0]);
                    ((AppContext) CommonAppContext.getInstance()).initBeautySdk(bean.getBeautyAppId(), bean.getBeautyKey());

                    String adInfo = bean.getAdInfo();
                    if (!TextUtils.isEmpty(adInfo)) {
                            JSONObject adObj = JSON.parseObject(adInfo);
                            if (adObj.getIntValue("switch") == 1) {
                                List<AdBean> list = JSON.parseArray(adObj.getString("list"), AdBean.class);
                            if (list != null && list.size() > 0) {
                                mAdList = list;
                                    mInterval = adObj.getIntValue("time") * 1000;
                                if (mContainer != null) {
                                    mContainer.setOnClickListener(LauncherActivity.this);
                                }
                                    playAD(adObj.getIntValue("type") == 0);
                                    return;
                                }
                            }
                        }
                    } catch (Exception e) {
                        // 解析失败走兜底
                        LogUtil.e(TAG, "getConfig parse error: " + e.getMessage());
                    }
                }
                // code != 0 / 数据异常：走兜底
                                checkUidAndToken();
                            }

            @Override
            public void onFinish() {
                // FuelRequest 在 ret!=200 时只会 onFinish 不会 onSuccess，这里兜底避免卡启动页
                if (!success[0]) {
                    try {
                        String cache = SpUtil.getInstance().getStringValue(SpUtil.CONFIG);
                        if (!TextUtils.isEmpty(cache)) {
                            JSONObject obj = JSON.parseObject(cache);
                            ConfigBean bean = JSON.toJavaObject(obj, ConfigBean.class);
                            CommonAppConfig.getInstance().setConfig(bean);
                        }
                    } catch (Exception ignored) {
                    }
                        checkUidAndToken();
                }
            }
        });
    }

    /**
     * 检查uid和token是否存在
     */
    private void checkUidAndToken() {
        if (mForward) {
            return;
        }
        mForward = true;
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
            mHandler = null;
        }
        String[] uidAndToken = SpUtil.getInstance().getMultiStringValue(
                new String[]{SpUtil.UID, SpUtil.TOKEN});
        final String uid = uidAndToken[0];
        final String token = uidAndToken[1];
        if (!TextUtils.isEmpty(uid) && !TextUtils.isEmpty(token)) {
            if (CommonAppConfig.getInstance().isLogin()) {
                MainHttpUtil.getBaseInfo(uid, token, new CommonCallback<UserBean>() {
                    @Override
                    public void callback(UserBean bean) {
                        if (bean != null) {
                            CommonAppConfig.getInstance().setLoginInfo(uid, token, false);
                            forwardMainActivity();
                        }
                    }
                }, new Runnable() {
                    @Override
                    public void run() {
                        CommonAppConfig.getInstance().clearLoginInfo();
                        // 兜底：清理 IM 连接/缓存，避免切换账号后仍展示旧会话
                        try {
                            com.yunbao.im.utils.ImMessageUtil.getInstance().logoutImClient();
                        } catch (Exception ignore) {
                        }
                        forwardMainActivity();
                    }
                });
            } else {
                forwardMainActivity();
            }
        } else {
            CommonAppConfig.getInstance().setLoginInfo(Constants.NOT_LOGIN_UID, Constants.NOT_LOGIN_TOKEN, false);
            forwardMainActivity();
        }
    }


    /**
     * 跳转到首页
     */
    private void forwardMainActivity() {
        releaseVideo();
        MainActivity.forward(mContext, getIntent().getExtras());
        finish();
    }

    @Override
    public void onBackPressed() {
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
            mHandler = null;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
            mHandler = null;
        }
        MainHttpUtil.cancel(MainHttpConsts.GET_BASE_INFO);
        CommonHttpUtil.cancel(CommonHttpConsts.GET_CONFIG);
        releaseVideo();
        releaseMediaPlayer(); // 释放视频播放器资源
        if (mLauncherAdViewHolder != null) {
            mLauncherAdViewHolder.release();
        }
        mLauncherAdViewHolder = null;
        super.onDestroy();
        LogUtil.e(TAG, "----------> onDestroy");
    }

    /**
     * 设置透明状态栏
     */
    private void setStatusBar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow();
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
            // 启动页：沉浸式铺满（不强制 LIGHT_STATUS_BAR，避免透明状态栏下图标颜色在不同机型异常）
            window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            );
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(0);
        }
    }

    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.btn_skip_img || i == R.id.btn_skip_video) {
            if (mBtnSkipImage != null) {
                mBtnSkipImage.setClickable(false);
            }
            if (mBtnSkipVideo != null) {
                mBtnSkipVideo.setClickable(false);
            }
            checkUidAndToken();
        } else if (i == R.id.container) {
            clickAD();
        }
    }

    /**
     * 点击广告
     */
    private void clickAD() {
        if (mAdList != null && mAdList.size() > mAdIndex) {
            AdBean adBean = mAdList.get(mAdIndex);
            if (adBean != null) {
                String link = adBean.getLink();
                if (!TextUtils.isEmpty(link)) {
                    if (mHandler != null) {
                        mHandler.removeCallbacksAndMessages(null);
                    }
                    if (mContainer != null) {
                        mContainer.setClickable(false);
                    }
                    releaseVideo();
                    if (mLauncherAdViewHolder == null) {
                        mLauncherAdViewHolder = new LauncherAdViewHolder(mContext, mRoot, link);
                        mLauncherAdViewHolder.addToParent();
                        mLauncherAdViewHolder.loadData();
                        mLauncherAdViewHolder.show();
                        mLauncherAdViewHolder.setActionListener(new LauncherAdViewHolder.ActionListener() {
                            @Override
                            public void onHideClick() {
                                checkUidAndToken();
                            }
                        });
                    }
                }
            }
        }
    }

    private void releaseVideo() {
        // 已移除腾讯 VOD 播放器，视频广告不再播放
    }


    /**
     * 播放广告
     */
    private void playAD(boolean isImage) {
        if (mContainer == null) {
            return;
        }
        if (isImage) {
            int imgSize = mAdList.size();
            if (imgSize > 0) {
                mImageViewList = new ArrayList<>();
                for (int i = 0; i < imgSize; i++) {
                    final ImageView imageView = new ImageView(mContext);
                    imageView.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    imageView.setBackgroundColor(0xffffffff);
                    mImageViewList.add(imageView);
                    ImgLoader.displayDrawable(mContext, mAdList.get(i).getUrl(), new ImgLoader.DrawableCallback() {
                        @Override
                        public void onLoadSuccess(Drawable drawable) {
                            imageView.setImageDrawable(drawable);
                            if (mCover != null && mCover.getVisibility() == View.VISIBLE) {
                                mCover.setVisibility(View.INVISIBLE);
                            }
                        }

                        @Override
                        public void onLoadFailed() {

                        }
                    });
                }
                for (int i = imgSize - 1; i >= 0; i--) {
                    mContainer.addView(mImageViewList.get(i));
                }
                if (mBtnSkipImage != null && mBtnSkipImage.getVisibility() != View.VISIBLE) {
                    mBtnSkipImage.setVisibility(View.VISIBLE);
                }
                mMaxProgressVal = imgSize * mInterval;
                if (mCircleProgress != null) {
                    mCircleProgress.setMaxProgress(mMaxProgressVal);
                }
                if (mHandler != null) {
                    mHandler.sendEmptyMessageDelayed(WHAT_COUNT_DOWN, 100);
                }
                checkHasAdLink(0);
            } else {
                checkUidAndToken();
            }
        } else {
            // 已移除腾讯 VOD：视频广告不播放，直接进入下一步
            checkUidAndToken();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
    }
}
