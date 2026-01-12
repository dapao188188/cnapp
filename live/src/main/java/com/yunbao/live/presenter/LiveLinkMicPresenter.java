package com.yunbao.live.presenter;

import android.Manifest;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.bean.LevelBean;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.PermissionCallback;
import com.yunbao.common.utils.ClickUtil;
import com.yunbao.common.utils.CommonIconUtil;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.MyCountdown;
import com.yunbao.common.utils.PermissionUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.activity.LiveAnchorActivity;
import com.yunbao.live.activity.LiveAudienceActivity;
import com.yunbao.live.event.LiveMicSeatEvent;
import com.yunbao.live.http.LiveHttpConsts;
import com.yunbao.live.http.LiveHttpUtil;
import com.yunbao.live.interfaces.ILiveLinkMicViewHolder;
import com.yunbao.live.interfaces.LivePushListener;
import com.yunbao.live.socket.SocketClient;
import com.yunbao.live.socket.SocketLinkMicUtil;
import com.yunbao.live.views.AbsLiveLinkMicPlayViewHolder;
import com.yunbao.live.views.AbsLiveLinkMicPushViewHolder;
import com.yunbao.live.views.LiveLinkMicPlayAgoraViewHolder;

import org.greenrobot.eventbus.EventBus;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;

/**
 * Created by cxf on 2018/10/25.
 * 观众和主播连麦的逻辑
 */

public class LiveLinkMicPresenter implements View.OnClickListener {

    private Context mContext;
    private View mRoot;
    private SocketClient mSocketClient;
    private boolean mIsAnchor;//是否是主播
    private String mLiveUid;//主播的uid
    private ViewGroup mSmallContainer;
    private TextView mLinkMicTip;
    private TextView mLinkMicWaitText;
    private String mApplyUid;//正在申请连麦的人的uid
    private String mApplyAvatar;//正在申请连麦的人的头像（用于 UI 入席）
    private String mApplyName;//正在申请连麦的人的昵称（用于广播）
    /**
     * 主播端：已连麦用户集合（最多8人）
     */
    private final LinkedHashSet<String> mAnchorLinkedSet = new LinkedHashSet<>();
    private final LinkedHashMap<String, UserBean> mAnchorLinkedUserMap = new LinkedHashMap<>();
    /**
     * 主播端：申请队列（避免弹窗叠加）
     */
    private final ArrayDeque<UserBean> mAnchorApplyQueue = new ArrayDeque<>();
    private String mLinkMicUid;//已经连麦的人的uid
    private String mLinkMicName;//已经连麦的人的昵称
    private long mLastApplyLinkMicTime;//观众上次申请连麦的时间
    private boolean mIsLinkMic;//是否已经连麦了
    private boolean mIsLinkMicDialogShow;//观众申请连麦的弹窗是否显示了
    private boolean mAcceptLinkMic;//是否接受连麦
    private String mLinkMicWaitString;
    private int mLinkMicWaitCount;//连麦弹窗等待倒计时
    private static final int LINK_MIC_COUNT_MAX = 10;
    private PopupWindow mLinkMicPopWindow;
    private MyCountdown mMyCountdown;
    private AbsLiveLinkMicPlayViewHolder mLiveLinkMicPlayViewHolder;//连麦播放小窗口
    private AbsLiveLinkMicPushViewHolder mLiveLinkMicPushViewHolder;//连麦推流小窗口
    private boolean mPaused;//是否执行了Activity周期的pause

    public LiveLinkMicPresenter(Context context, ILiveLinkMicViewHolder linkMicViewHolder, boolean isAnchor, int liveSdk, View root) {
        mContext = context;
        mRoot = root;
        mIsAnchor = isAnchor;
        mSmallContainer = linkMicViewHolder.getSmallContainer();
       if (!isAnchor && root != null) {
           View btnLinkMic = root.findViewById(R.id.btn_link_mic);
           if (btnLinkMic != null) {
               /*if (!CommonAppConfig.getInstance().isTeenagerType()) {
                   btnLinkMic.setOnClickListener(this);
               }*/
               btnLinkMic.setOnClickListener(this);
               mLinkMicTip = btnLinkMic.findViewById(R.id.link_mic_tip);
           }
       }
        mLinkMicWaitString = WordUtil.getString(R.string.link_mic_wait);

    }

    public void setSocketClient(SocketClient socketClient) {
        mSocketClient = socketClient;
    }

    public void setLiveUid(String liveUid) {
        mLiveUid = liveUid;
    }


    /**
     * 主播收到观众申请连麦的回调
     */
    public void onAudienceApplyLinkMic(UserBean u) {
        if (!mIsAnchor) {
            return;
        }
        if (u == null) {
            return;
        }
        // 主播端允许最多8人音频连麦；不再限制单人
        if (((LiveActivity) mContext).isLinkMicAnchor() || ((LiveActivity) mContext).isGamePlaying()) {
            SocketLinkMicUtil.anchorBusy(mSocketClient, u.getId());
            return;
        }
        if (mAnchorLinkedSet.size() >= 8) {
            SocketLinkMicUtil.anchorBusy(mSocketClient, u.getId());
            return;
        }
        if (mAnchorLinkedSet.contains(u.getId())) {
            return;
        }
        if (!TextUtils.isEmpty(mApplyUid) && mApplyUid.equals(u.getId())) {
            return;
        }
        if (mIsLinkMicDialogShow) {
            // 弹窗正在展示：排队
            mAnchorApplyQueue.offer(u);
            return;
        }
        if (!mIsLinkMicDialogShow) {
            mApplyUid = u.getId();
            showLinkMicDialog(u);
        } else {
            SocketLinkMicUtil.anchorBusy(mSocketClient, u.getId());
        }
    }

    /**
     * 观众收到主播同意连麦的回调
     */
    public void onAnchorAcceptLinkMic(String touid) {
        if (mIsAnchor || TextUtils.isEmpty(touid)) {
            return;
        }
        mLinkMicUid = touid;
        if (touid.equals(CommonAppConfig.getInstance().getUid())) {
            mLastApplyLinkMicTime = 0;
            mIsLinkMic = true;
            // 已移除腾讯相关：连麦统一走声网逻辑（或由业务侧关闭该功能）
            ((LiveAudienceActivity) mContext).toggleLinkMicPushAgora(true);
            // 不依赖 action=4：自己被同意连麦就直接入席
            UserBean me = CommonAppConfig.getInstance().getUserBean();
            if (me != null) {
                EventBus.getDefault().post(new LiveMicSeatEvent(me.getId(), me.getAvatar(), LiveMicSeatEvent.ACTION_JOIN));
            }
        }
    }

    /**
     * 观众收到主播拒绝连麦的回调
     */
    public void onAnchorRefuseLinkMic() {
        mLastApplyLinkMicTime = 0;
        ToastUtil.show(R.string.link_mic_refuse);
    }

    /**
     * 所有人收到连麦观众发过来的播流地址的回调
     *
     * @param playUrl 连麦观众的播放地址
     */
    public void onAudienceSendLinkMicUrl(String uid, String uname, String playUrl) {
        // 现在普通直播连麦仅做“音频+头像席位”，不再走 showVideo / 小窗视频逻辑
    }

    /**
     * 显示连麦的播放窗口
     */
    public void onLinkMicPlay(String uid) {
        mLinkMicUid = uid;
    }

    public String getLinkMicUid() {
        return mLinkMicUid;
    }

    /**
     * 关闭连麦
     */
    private void closeLinkMic(String uid, String uname) {
        if (TextUtils.isEmpty(uid)) {
            return;
        }
        // 主播端：不限制单人，任意 uid 离开都要处理
        if (mIsAnchor) {
            mAnchorLinkedSet.remove(uid);
            mAnchorLinkedUserMap.remove(uid);
        }
        if (!mIsAnchor && uid.equals(mLinkMicUid)) {
            if (!"undefined".equals(uname)) {
                ToastUtil.show(uname + WordUtil.getString(R.string.link_mic_exit));
            }
            if (mIsAnchor) {
                if (mLiveLinkMicPlayViewHolder != null) {
                    mLiveLinkMicPlayViewHolder.release();
                    mLiveLinkMicPlayViewHolder.removeFromParent();
                }
                mLiveLinkMicPlayViewHolder = null;
            } else {
                if (!TextUtils.isEmpty(mLinkMicUid) && mLinkMicUid.equals(CommonAppConfig.getInstance().getUid())) {//参与连麦的是自己
                    ((LiveAudienceActivity) mContext).toggleLinkMicPushAgora(false);
                }
            }
        }
        mIsLinkMic = false;
        mLinkMicUid = null;
        mLinkMicName = null;
        mApplyUid = null;
        mApplyAvatar = null;
        mApplyName = null;
        // 不依赖 action=4：断开连麦就直接离席
        EventBus.getDefault().post(new LiveMicSeatEvent(uid, null, LiveMicSeatEvent.ACTION_LEAVE));
    }

    /**
     * 所有人收到主播关闭连麦的回调
     */
    public void onAnchorCloseLinkMic(String uid, String uname) {
        closeLinkMic(uid, uname);
    }

    /**
     * 所有人收到已连麦观众关闭连麦的回调
     */
    public void onAudienceCloseLinkMic(String uid, String uname) {
        closeLinkMic(uid, uname);
    }

    /**
     * 观众申请连麦时，收到主播无响应的回调
     */
    public void onAnchorNotResponse() {
        mLastApplyLinkMicTime = 0;
        ToastUtil.show(R.string.link_mic_anchor_not_response);
    }

    /**
     * 观众申请连麦时，收到主播正在忙的回调
     */
    public void onAnchorBusy() {
        mLastApplyLinkMicTime = 0;
        ToastUtil.show(R.string.link_mic_anchor_busy);
    }

    /**
     * 已连麦用户退出直播间的回调
     */
    public void onAudienceLinkMicExitRoom(String touid) {

    }

    /**
     * 观众退出直播间回调
     */
    public void onAudienceLeaveRoom(UserBean bean) {
        if (bean != null) {
            String uid = bean.getId();
            if (!TextUtils.isEmpty(uid)) {
                if (uid.equals(mApplyUid)) {
                    if (mMyCountdown != null) {
                        mMyCountdown.release();
                    }
                    if (mLinkMicPopWindow != null) {
                        mLinkMicPopWindow.dismiss();
                    }
                    mIsLinkMic = false;
                    mApplyUid = null;
                }
                if (uid.equals(mLinkMicUid)) {
                    closeLinkMic(uid, bean.getUserNiceName());
                }
            }
        }
    }

    @Override
    public void onClick(View v) {
        if (!ClickUtil.canClick()) {
            return;
        }
        int i = v.getId();
        if (i == R.id.btn_link_mic) {
            onLinkMicBtnClick();

        } else if (i == R.id.btn_refuse) {
            anchorRefuseLinkMicApply();

        } else if (i == R.id.btn_accept) {
            anchorAcceptLinkMicApply();

        } else if (i == R.id.btn_close_link_mic) {
            anchorCloseLinkMic();

        }
    }

    public void onLinkMicBtnClick() {
        if (!((AbsActivity) mContext).checkLogin()) {
            return;
        }
        if (((LiveActivity) mContext).isGamePlaying()) {
            ToastUtil.show(R.string.live_game_cannot_link_mic);
            return;
        }
        if (((LiveActivity) mContext).isLinkMicAnchor()) {
            ToastUtil.show(R.string.live_link_mic_cannot_link);
            return;
        }
        if (mIsLinkMic) {
            SocketLinkMicUtil.audienceCloseLinkMic(mSocketClient);
        } else {
            checkLinkMicEnable();
        }
    }

    /**
     * 观众检查主播是否允许连麦
     */
    private void checkLinkMicEnable() {
        LiveHttpUtil.checkLinkMicEnable(mLiveUid, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    audienceApplyLinkMic();
                } else {
                    ToastUtil.show(msg);
                }
            }
        });
    }

    /**
     * 观众发起连麦请求
     */
    private void audienceApplyLinkMic() {
        final long curTime = System.currentTimeMillis();
        if (curTime - mLastApplyLinkMicTime < 11000) {//时间间隔11秒
            ToastUtil.show(R.string.link_mic_apply_waiting);
        } else {
            //请求权限
            PermissionUtil.request((AbsActivity) mContext, new PermissionCallback() {
                        @Override
                        public void onAllGranted() {
                            mLastApplyLinkMicTime = curTime;
                            SocketLinkMicUtil.audienceApplyLinkMic(mSocketClient);

//                            LiveHttpUtil.applyVoiceLiveMic(((LiveAudienceActivity) mContext).getStream(), new HttpCallback() {
//                                @Override
//                                public void onSuccess(int code, String msg, String[] info) {
//                                    if (code == 0) {
//                                            ((LiveAudienceActivity) mContext).applyMicUp();
//                                    }
//                                    ToastUtil.show(msg);
//                                }
//                            });

                            ToastUtil.show(R.string.link_mic_apply);
                        }
                    },
                    Manifest.permission.CAMERA,
                    Manifest.permission.RECORD_AUDIO
            );
        }
    }


    /**
     * 主播显示连麦的弹窗
     */
    private void showLinkMicDialog(UserBean u) {
        if (mIsAnchor) {
            ((LiveAnchorActivity) mContext).hideLinkMicAnchorWindow();
        }
        mIsLinkMicDialogShow = true;
        mAcceptLinkMic = false;
        // 记住头像，等主播同意时直接入席（不依赖 action=4）
        mApplyAvatar = u != null ? u.getAvatar() : null;
        mApplyName = u != null ? u.getUserNiceName() : null;
        View v = LayoutInflater.from(mContext).inflate(R.layout.dialog_link_mic_wait, null);
        ImageView avatar = (ImageView) v.findViewById(R.id.avatar);
        TextView name = (TextView) v.findViewById(R.id.name);
        ImageView sex = (ImageView) v.findViewById(R.id.sex);
        ImageView level = (ImageView) v.findViewById(R.id.level);
        mLinkMicWaitText = v.findViewById(R.id.wait_text);
        v.findViewById(R.id.btn_refuse).setOnClickListener(this);
        v.findViewById(R.id.btn_accept).setOnClickListener(this);
        ImgLoader.display(mContext, u.getAvatar(), avatar);
        name.setText(u.getUserNiceName());
        sex.setImageResource(CommonIconUtil.getSexIcon(u.getSex()));
        LevelBean levelBean = CommonAppConfig.getInstance().getLevel(u.getLevel());
        if (levelBean != null) {
            ImgLoader.display(mContext, levelBean.getThumb(), level);
        }
        mLinkMicWaitCount = LINK_MIC_COUNT_MAX;
        mLinkMicPopWindow = new PopupWindow(v, DpUtil.dp2px(280), ViewGroup.LayoutParams.WRAP_CONTENT, true);
        mLinkMicPopWindow.setBackgroundDrawable(new ColorDrawable());
        mLinkMicPopWindow.setOutsideTouchable(false);
        mLinkMicPopWindow.setFocusable(false);
        mLinkMicPopWindow.setOnDismissListener(new PopupWindow.OnDismissListener() {
            @Override
            public void onDismiss() {
                if (mMyCountdown != null) {
                    mMyCountdown.stop();
                }
                if (mAcceptLinkMic) {
                    if (((LiveActivity) mContext).isGamePlaying()) {
                        ToastUtil.show(R.string.live_game_cannot_link_mic);
                        SocketLinkMicUtil.anchorRefuseLinkMic(mSocketClient, mApplyUid);
                        return;
                    }
                    if (((LiveActivity) mContext).isLinkMicAnchor()) {
                        ToastUtil.show(R.string.live_link_mic_cannot_link_2);
                        return;
                    }
                    // 主播端支持多人：不再用 mIsLinkMic 作为单人开关
                    if (mIsAnchor && !TextUtils.isEmpty(mApplyUid)) {
                        mAnchorLinkedSet.add(mApplyUid);
                        // 记录该用户信息，用于同步给所有观众“当前所有连麦头像”
                        UserBean linked = new UserBean();
                        linked.setId(mApplyUid);
                        linked.setUserNiceName(mApplyName);
                        linked.setAvatar(mApplyAvatar);
                        mAnchorLinkedUserMap.put(mApplyUid, linked);
                    } else {
                        mIsLinkMic = true;
                    }
                    mLinkMicUid = mApplyUid;
                    SocketLinkMicUtil.anchorAcceptLinkMic(mSocketClient, mApplyUid);
                    // 不依赖 action=4：主播同意连麦后立刻入席（至少主播端必显示）
                    if (!TextUtils.isEmpty(mApplyUid)) {
                        EventBus.getDefault().post(new LiveMicSeatEvent(mApplyUid, mApplyAvatar, LiveMicSeatEvent.ACTION_JOIN));
                    }
                    // 给所有观众同步“当前所有连麦用户”（避免观众只看到自己）
                    if (mIsAnchor) {
                        for (UserBean ub : mAnchorLinkedUserMap.values()) {
                            if (ub != null && !TextUtils.isEmpty(ub.getId())) {
                                SocketLinkMicUtil.anchorBroadcastLinkMicJoin(mSocketClient, ub.getId(), ub.getUserNiceName(), ub.getAvatar());
                            }
                        }
                    }
                } else {
                    if (mLinkMicWaitCount == 0) {
                        SocketLinkMicUtil.anchorNotResponse(mSocketClient, mApplyUid);
                    } else {
                        SocketLinkMicUtil.anchorRefuseLinkMic(mSocketClient, mApplyUid);
                    }
                    mApplyUid = null;
                    mApplyAvatar = null;
                    mApplyName = null;
                }
                mIsLinkMicDialogShow = false;
                mLinkMicWaitText = null;
                mLinkMicPopWindow = null;
                // 主播端：弹窗关闭后处理队列
                if (mIsAnchor && !mIsLinkMicDialogShow) {
                    UserBean next = mAnchorApplyQueue.poll();
                    if (next != null) {
                        mApplyUid = next.getId();
                        showLinkMicDialog(next);
                    }
                }
            }
        });
        mLinkMicPopWindow.showAtLocation(mRoot, Gravity.CENTER, 0, 0);
        if (mMyCountdown == null) {
            mMyCountdown = new MyCountdown();
            mMyCountdown.setCallback(new MyCountdown.ActionListener2() {
                @Override
                public void onTimeSecondChanged(int secondCount) {
                    mLinkMicWaitCount = secondCount;
                    if (mLinkMicWaitText != null) {
                        mLinkMicWaitText.setText(mLinkMicWaitString + "(" + secondCount + "s)...");
                    }
                }

                @Override
                public void onTimeChanged(String timeStr) {

                }

                @Override
                public void onTimeEnd() {
                    if (mLinkMicPopWindow != null) {
                        mLinkMicPopWindow.dismiss();
                    }
                }
            });
        }
        mMyCountdown.setTotalSecond(LINK_MIC_COUNT_MAX).start();
    }

    /**
     * 主播拒绝连麦申请
     */
    private void anchorRefuseLinkMicApply() {
        if (mLinkMicPopWindow != null) {
            mLinkMicPopWindow.dismiss();
        }
    }

    /**
     * 主播接受连麦申请
     */
    private void anchorAcceptLinkMicApply() {
        if (((LiveAnchorActivity) mContext).isBgmPlaying()) {
            DialogUitl.showSimpleDialog(mContext, WordUtil.getString(R.string.link_mic_close_bgm), new DialogUitl.SimpleCallback() {
                @Override
                public void onConfirmClick(Dialog dialog, String content) {
                    ((LiveAnchorActivity) mContext).stopBgm();
                    mAcceptLinkMic = true;
                    if (mLinkMicPopWindow != null) {
                        mLinkMicPopWindow.dismiss();
                    }
                }
            });
        } else {
            mAcceptLinkMic = true;
            if (mLinkMicPopWindow != null) {
                mLinkMicPopWindow.dismiss();
            }
        }
    }

    /**
     * 主播断开 已连麦观众 的连麦
     */
    private void anchorCloseLinkMic() {
        SocketLinkMicUtil.anchorCloseLinkMic(mSocketClient, mLinkMicUid, mLinkMicName);
    }

    public void release() {
        LiveHttpUtil.cancel(LiveHttpConsts.GET_TX_LINK_MIC_ACC_URL);
        LiveHttpUtil.cancel(LiveHttpConsts.GET_LINK_MIC_STREAM);
        LiveHttpUtil.cancel(LiveHttpConsts.LINK_MIC_SHOW_VIDEO);
        if (mMyCountdown != null) {
            mMyCountdown.release();
        }
        mMyCountdown = null;
        mSocketClient = null;
        if (mLiveLinkMicPushViewHolder != null) {
            mLiveLinkMicPushViewHolder.release();
        }
        if (mLiveLinkMicPlayViewHolder != null) {
            mLiveLinkMicPlayViewHolder.release();
        }
        mLiveLinkMicPushViewHolder = null;
        mLiveLinkMicPlayViewHolder = null;
    }

    public void pause() {
        mPaused = true;
        if (mLiveLinkMicPushViewHolder != null) {
            mLiveLinkMicPushViewHolder.pause();
        }
        if (mLiveLinkMicPlayViewHolder != null) {
            mLiveLinkMicPlayViewHolder.pause();
        }
    }

    public void resume() {
        if (mPaused) {
            mPaused = false;
            if (mLiveLinkMicPushViewHolder != null) {
                mLiveLinkMicPushViewHolder.resume();
            }
            if (mLiveLinkMicPlayViewHolder != null) {
                mLiveLinkMicPlayViewHolder.resume();
            }
        }
    }

    public boolean isLinkMic() {
        return mIsLinkMic;
    }


    public void clearData() {
        LiveHttpUtil.cancel(LiveHttpConsts.CHECK_LINK_MIC_ENABLE);
        mIsLinkMic = false;
        mIsLinkMicDialogShow = false;
        mAcceptLinkMic = false;
        mLastApplyLinkMicTime = 0;
        mApplyUid = null;
        mLinkMicUid = null;
        mLinkMicName = null;
        mLinkMicPopWindow = null;
        if (mMyCountdown != null) {
            mMyCountdown.release();
        }
        if (mLiveLinkMicPlayViewHolder != null) {
            mLiveLinkMicPlayViewHolder.release();
            mLiveLinkMicPlayViewHolder.removeFromParent();
        }
        mLiveLinkMicPlayViewHolder = null;
        if (mLiveLinkMicPushViewHolder != null) {
            mLiveLinkMicPushViewHolder.release();
            mLiveLinkMicPushViewHolder.removeFromParent();
        }
        mLiveLinkMicPushViewHolder = null;
       if (mLinkMicTip != null) {
           mLinkMicTip.setText(R.string.live_link_mic_2);
       }
        if (mSmallContainer != null && mSmallContainer.getChildCount() > 0) {
            mSmallContainer.removeAllViews();
        }
    }

}
