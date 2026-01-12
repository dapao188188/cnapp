package com.yunbao.live.floatwindow;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.FloatWindowHelper;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.ScreenDimenUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.live.R;
import com.yunbao.live.bean.LiveAudienceFloatWindowData;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.live.event.LiveFloatWindowEvent;
import com.yunbao.live.views.LiveChatRoomPlayUtil;

import org.greenrobot.eventbus.EventBus;


public class FloatWindowUtil implements FloatWindowHelper.ActionListener {

    private static final String TAG = "float";
    private static FloatWindowUtil sInstance;

    private FloatWindow mFloatWindow;
    private LiveBean mLiveBean;
    private LiveAudienceFloatWindowData mLiveAudienceFloatWindowData;
    private int mType = Constants.FLOAT_TYPE_DEFAULT;

    private FloatWindowUtil() {
        FloatWindowHelper.setActionListener(this);
    }

    public static FloatWindowUtil getInstance() {
        if (sInstance == null) {
            synchronized (FloatWindowUtil.class) {
                if (sInstance == null) {
                    sInstance = new FloatWindowUtil();
                }
            }
        }
        return sInstance;
    }

    public FloatWindowUtil setType(int type) {
        mType = type;
        return this;
    }

    public FloatWindowUtil setLiveBean(LiveBean liveBean) {
        mLiveBean = liveBean;
        return this;
    }

    public FloatWindowUtil setLiveAudienceFloatWindowData(LiveAudienceFloatWindowData liveAudienceFloatWindowData) {
        mLiveAudienceFloatWindowData = liveAudienceFloatWindowData;
        return this;
    }

    public void requestPermission() {
        FloatWindowPermission.getInstance().requestPermission();
    }

    /**
     * 显示悬浮窗
     */
    public void show() {
        if (mLiveBean == null) {
            LogUtil.e(TAG, "----show---->mLiveBean==null");
            return;
        }
        // 已移除腾讯播放器/短视频等：悬浮窗仅保留“返回直播间”的入口，不再在悬浮窗内播放视频
        View v = LayoutInflater.from(CommonAppContext.getInstance()).inflate(R.layout.view_float_window_voice, null);
        ImageView avatar = v.findViewById(R.id.avatar);
        ImgLoader.displayAvatar(CommonAppContext.getInstance(), mLiveBean.getThumb(), avatar);
        TextView name = v.findViewById(R.id.name);
        name.setText(mLiveBean.getUserNiceName());
        TextView idVal = v.findViewById(R.id.id_val);
        idVal.setText(StringUtil.contact("ID:", mLiveBean.getUid()));
        v.measure(0, 0);
        ScreenDimenUtil screenDimenUtil = ScreenDimenUtil.getInstance();
        int screenW = screenDimenUtil.getScreenWidth();
        int screenH = screenDimenUtil.getScreenHeight();
        int w = v.getMeasuredWidth();
        int h = DpUtil.dp2px(40);
        int x = screenW - w;
        int y = screenH - h - DpUtil.dp2px(150);
        FloatWindow window = new FloatWindow();
        window.setWidth(w);
        window.setHeight(h);
        window.setX(x);
        window.setY(y);
        window.setView(v);
        window.setClickWindowCallback(new Runnable() {
            @Override
            public void run() {
                if (mLiveBean != null) {
                    EventBus.getDefault().post(new LiveFloatWindowEvent(mLiveBean, mType));
                }
                dismiss();
            }
        });
        boolean res = window.show();
        if (res) {
            mFloatWindow = window;
        }
    }


    /**
     * 是否可以播放声音
     */
    @Override
    public boolean checkVoice(boolean enterLive) {
        if (enterLive) {
            LiveChatRoomPlayUtil.getInstance().setKeepAlive(false);
            LiveChatRoomPlayUtil.getInstance().release();
            dismiss();
            return true;
        } else {
            // 只要当前存在直播悬浮窗，就视为“直播间开启期间”，拦截并提示
            if (mFloatWindow != null) {
                // 注意：a_059 定义在 common 模块，必须使用 common.R，否则可能资源ID不匹配导致闪退
                ToastUtil.show(com.yunbao.common.R.string.a_059);
                return false;
            }
        }
        return true;
    }

    /**
     * 设置隐藏和显示
     */
    @Override
    public void setFloatWindowVisible(boolean visible) {
        if (mFloatWindow != null) {
            mFloatWindow.setVisible(visible);
        }
    }

    /**
     * 隐藏悬浮窗
     */
    public void dismiss() {
        LogUtil.e(TAG, "----dismiss---->");
        if (mFloatWindow != null) {
            mFloatWindow.dismiss();
        }
        mFloatWindow = null;
        mLiveBean = null;
    }


    public void release() {
        LiveChatRoomPlayUtil.getInstance().setKeepAlive(false);
        LiveChatRoomPlayUtil.getInstance().release();
        dismiss();
    }
}
