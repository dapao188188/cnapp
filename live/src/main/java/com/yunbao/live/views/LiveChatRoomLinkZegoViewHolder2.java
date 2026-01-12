package com.yunbao.live.views;

import static io.agora.rtc2.Constants.VIDEO_MIRROR_MODE_ENABLED;
import static io.agora.rtc2.video.VideoCanvas.RENDER_MODE_HIDDEN;

import android.content.Context;
import android.os.Handler;
import android.text.TextUtils;
import android.util.Log;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.makeramen.roundedimageview.RoundedImageView;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.bean.LiveBean;
import com.yunbao.live.bean.LiveVoiceGiftBean;
import com.yunbao.live.bean.LiveVoiceLinkMicBean;
import com.yunbao.live.bean.LiveVoiceMixUserBean;
import com.yunbao.live.interfaces.LivePushListener;

import java.util.ArrayList;
import java.util.List;

import im.zego.zegoexpress.ZegoExpressEngine;
import io.agora.rtc2.RtcEngine;
import io.agora.rtc2.video.VideoCanvas;

public class LiveChatRoomLinkZegoViewHolder2 extends AbsLiveChatRoomLinkMicViewHolder {

    public static final String TAG = "LiveChatRoomLinkMicAgoraViewHolder2";
    public int mUserCount = 8;
    public List<LiveVoiceLinkMicBean> mList;
    public LivePushListener mLivePushListener;
    public Handler mHandler;
    public boolean mPushMute;
    public boolean mPaused;
    public boolean mPushSucceed;//是否推流成功
    public View mRootContainer;
    public boolean mChatRoomTypeVideo;
    public int mLiveUid;
    public int mUid;
    public boolean mIsAnchor = false;
    public RoundedImageView ivAvatar;
    public TextView tvOnline;

    public void setEngine(ZegoExpressEngine engine) {
        this.engine = engine;
    }

    public ZegoExpressEngine engine;

    public TextureView[] mTextureViewArr;


    public LiveChatRoomLinkZegoViewHolder2(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    public Boolean getAnchor() {
        return mIsAnchor;
    }

    @Override
    public void setAnchor(Boolean anchor) {
        mIsAnchor = anchor;

    }

    @Override
    public TextureView getFirstPreview() {
        return mTextureViewArr[0];
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_live_chatroom_link_mic_agora2;
    }

    @Override
    public void setLiveBean(LiveBean liveBean) {
        if (liveBean != null) {
            ImgLoader.display(mContext, liveBean.getAvatar(), ivAvatar);
        }
    }

    @Override
    public void setIsOnline(boolean isOnline) {
        if (isOnline) {
            tvOnline.setVisibility(View.GONE);
        } else {
            tvOnline.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void init() {
        Log.e("liveChatRoomLinkss", "init: " );
        mUid = Integer.parseInt(CommonAppConfig.getInstance().getUid());
        tvOnline = findViewById(R.id.tv_online);
        ivAvatar = findViewById(R.id.avatar);

        mList = new ArrayList<>();
        mRootContainer = findViewById(R.id.voice_link_mic_container);
        if (mIsAnchor) {
            mLiveUid = mUid;
        } else {

        }

        mTextureViewArr = new TextureView[6];
        mTextureViewArr[0] = findViewById(R.id.camera_preview_0);
        mTextureViewArr[1] = findViewById(R.id.camera_preview_1);
        mTextureViewArr[2] = findViewById(R.id.camera_preview_2);
        mTextureViewArr[3] = findViewById(R.id.camera_preview_3);
        mTextureViewArr[4] = findViewById(R.id.camera_preview_4);
        mTextureViewArr[5] = findViewById(R.id.camera_preview_5);

        mHandler = new Handler();

    }

    public void setChatRoomType(int chatRoomType, UserBean anchorInfo) {
        Log.e("liveChatRoomLinkss", "setChatRoomType: " );

        mChatRoomTypeVideo = chatRoomType == Constants.CHAT_ROOM_TYPE_VIDEO;


        //重要
        LiveChatRoomPlayUtil.getInstance().setZegoEngine(!mIsAnchor && !mChatRoomTypeVideo ? engine : null);


        mUserCount = 8;
        for (int i = 0; i < mUserCount; i++) {
            mList.add(new LiveVoiceLinkMicBean());
        }


    }


    /**
     * 用户上麦
     *
     * @param toUid    上麦人员的uid
     * @param toName   上麦人员的name
     * @param toAvatar 上麦人员的头像
     * @param position 上麦人员的位置
     */
    public void onUserUpMic(String toUid, String toName, String toAvatar, int position,int usertype) {
        Log.e("liveChatRoomLinkss", "onUserUpMic: " );

        if (TextUtils.isEmpty(toUid)) {
            return;
        }
        LiveVoiceLinkMicBean bean = mList.get(position);
        bean.setUid(toUid);
        bean.setUserName(toName);
        bean.setUsertype(usertype);
        bean.setAvatar(toAvatar);
        bean.setStatus(Constants.VOICE_CTRL_OPEN);
        bean.setFaceIndex(-1);
        bean.setUserStream(null);

        if (mHandler != null) {
            mHandler.removeMessages(position);
        }
    }


    /**
     * 用户下麦
     *
     * @param uid 下麦人员的uid
     */
    public void onUserDownMic(String uid) {
        onUserDownMic(getUserPosition(uid));
        Log.e("liveChatRoomLinkss", "onUserDownMic: " );

    }

    /**
     * 用户下麦
     *
     * @param position 下麦人员的position
     */
    public void onUserDownMic(int position) {
        Log.e("liveChatRoomLinkss", "onUserDownMic: " );

        if (position >= 0 && position < mUserCount) {
            LiveVoiceLinkMicBean bean = mList.get(position);
            bean.setUid(null);
            bean.setUserName(null);
            bean.setAvatar(null);
            bean.setStatus(Constants.VOICE_CTRL_EMPTY);
            bean.setFaceIndex(-1);
            bean.setUserStream(null);
            //  if (mAdapter != null) {
            //      mAdapter.notifyItemChanged(position);
            //  }
            if (mHandler != null) {
                mHandler.removeMessages(position);
            }
            //  setVideoCoversVisible();
        }
    }


    /**
     * 语音聊天室--主播控制麦位 闭麦开麦禁麦等
     *
     * @param position 麦位
     * @param status   麦位的状态 -1 关麦；  0无人； 1开麦 ； 2 禁麦；
     */
    public void onControlMicPosition(int position, int status) {
        Log.e("liveChatRoomLinkss", "onControlMicPosition: " );

        LiveVoiceLinkMicBean bean = mList.get(position);
        bean.setStatus(status);
        //  if (mAdapter != null) {
        //      mAdapter.notifyItemChanged(position, Constants.PAYLOAD);
        //  }
    }

    /**
     * 语音聊天室--收到上麦观众发送表情的消息
     *
     * @param uid       上麦观众的uid
     * @param faceIndex 表情标识
     */
    public void onVoiceRoomFace(String uid, int faceIndex) {
        Log.e("liveChatRoomLinkss", "onVoiceRoomFace: " );

        //int position = getUserPosition(uid);
        //if (position >= 0 && position < mUserCount) {
        //    LiveVoiceLinkMicBean bean = mList.get(position);
        //    bean.setFaceIndex(faceIndex);
        //    if (mAdapter != null) {
        //        mAdapter.notifyItemChanged(position, Constants.VOICE_FACE);
        //    }
        //    if (mHandler == null) {
        //        mHandler = new Handler() {
        //            @Override
        //            public void handleMessage(Message msg) {
        //                int pos = msg.what;
        //                LiveVoiceLinkMicBean bean0 = mList.get(pos);
        //                bean0.setFaceIndex(-1);
        //                if (mAdapter != null) {
        //                    mAdapter.notifyItemChanged(pos, Constants.VOICE_FACE);
        //                }
        //            }
        //        };
        //    } else {
        //        mHandler.removeMessages(position);
        //    }
        //    mHandler.sendEmptyMessageDelayed(position, 5000);
        //}
    }

    /**
     * 设置静音
     */
    public void setPushMute(boolean pushMute) {
        Log.e("liveChatRoomLinkss", "setPushMute: " );

        if (mPushMute != pushMute) {
            mPushMute = pushMute;
            setMute(pushMute);
        }
    }

    /**
     * 设置推流静音
     */
    private void setMute(boolean pushMute) {
        Log.e("liveChatRoomLinkss", "setMute: " );

        if (pushMute){
            ImgLoader.display(mContext, R.drawable.ic_live_mic_off, btnMic);
        }else {
            ImgLoader.display(mContext, R.drawable.ic_live_mic_on, btnMic);
        }

        if (engine != null) {
            engine.muteMicrophone(pushMute);
        }
    }


    /**
     * 开始推流
     */
    public void startPush(String pushUrl, LivePushListener pushListener) {
        Log.e("liveChatRoomLinkss", "startPush: " );

        mLivePushListener = pushListener;
        mPushSucceed = false;
        mPushMute=false;
        if (btnMic!=null){
            btnMic.setVisibility(View.VISIBLE);
            btnMic.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    setPushMute(!mPushMute);
                }
            });
        }
        if (engine != null) {
            // if (mChatRoomTypeVideo) {
            Log.e("IRtcEngineEventHandler", " mTextureViewArr:  " + mTextureViewArr.length);
            TextureView textureView = mTextureViewArr[0];
            VideoCanvas videoCanvas = new VideoCanvas(textureView, RENDER_MODE_HIDDEN, mUid);
            videoCanvas.mirrorMode = VIDEO_MIRROR_MODE_ENABLED;
            engine.startPreview();
            mPushMute = false;
            setMute(false);
            engine.startPublishingStream(CommonAppConfig.getInstance().getUid());
            Log.e("IRtcEngineEventHandler", "  rnmmp2  ");

        }
    }


    /**
     * 停止推流
     */
    public void stopPush() {
        Log.e("liveChatRoomLinkss", "stopPush: " );
        if (btnMic!=null){
            btnMic.setVisibility(View.GONE);
        }
        if (engine != null) {
                engine.stopPublishingStream();
        }
    }

    /**
     * 语音聊天室--观众下麦
     *
     * @param uid 下麦观众的uid
     */
    @Override
    public void stopPlay(String uid) {
        Log.e("liveChatRoomLinkss", "stopPlay: " );

        if (mChatRoomTypeVideo) {
            engine.stopPlayingStream(uid);
        }
    }

    public ImageView getBtnMic() {
        return btnMic;
    }

    public void setBtnMic(ImageView btnMic) {
        this.btnMic = btnMic;
    }

    private ImageView btnMic;

    @Override
    public void stopPlay(int position) {
        Log.e("liveChatRoomLinkss", "stopPlay: " );

    }

    /**
     * 语音聊天室--观众上麦
     *
     * @param uid 上麦观众的uid
     */
    public void playAccStream(String uid, String pull, String userStream) {
        Log.e("liveChatRoomLinkss", "playAccStream: " );

        /*if (mEngine != null) {
            TextureView textureView = getPlayView(uid);
            if (textureView != null) {
                VideoCanvas remote = new VideoCanvas(textureView, RENDER_MODE_HIDDEN, Integer.parseInt(uid));
                mEngine.setupRemoteVideo(remote);
            }
        }*/
    }


    /**
     * 获取用户在麦上的位置
     */
    public int getUserPosition(String uid) {
        Log.e("liveChatRoomLinkss", "getUserPosition: " );

        if (!TextUtils.isEmpty(uid)) {
            for (int i = 0; i < mUserCount; i++) {
                LiveVoiceLinkMicBean bean = mList.get(i);
                if (uid.equals(bean.getUid())) {
                    return i;
                }
            }
        }
        return -1;
    }


    /**
     * 获取用户
     */
    public LiveVoiceLinkMicBean getUserBean(int position) {
        Log.e("liveChatRoomLinkss", "position: " );

        if (position >= 0 && position < mUserCount) {
            return mList.get(position);
        }
        return null;
    }


    /**
     * 获取用户
     */
    public LiveVoiceLinkMicBean getUserBean(String toUid) {
        Log.e("liveChatRoomLinkss", "getUserBean: " );
        return getUserBean(getUserPosition(toUid));

    }


    /**
     * 主播混流时候获取上麦用户的Stream
     */
    public List<LiveVoiceMixUserBean> getUserStreamForMix() {
        Log.e("liveChatRoomLinkss", "getUserStreamForMix: " );

        return null;
    }

    /**
     * 显示房间用户数据
     */
    public void showUserList(JSONArray arr) {
        Log.e("liveChatRoomLinkss", "showUserList: " );

        for (int i = 0; i < mUserCount; i++) {
            LiveVoiceLinkMicBean bean = mList.get(i);
            JSONObject obj = arr.getJSONObject(i);
            bean.setUid(obj.getString("id"));
            bean.setUserName(obj.getString("user_nickname"));
            bean.setAvatar(obj.getString("avatar"));
            bean.setStatus(obj.getIntValue("mic_status"));
        }
        //  if (mAdapter != null) {
        //      mAdapter.notifyDataSetChanged();
        //  }
        //  setVideoCoversVisible();
    }


    public List<LiveVoiceGiftBean> getVoiceGiftUserList() {
        Log.e("liveChatRoomLinkss", "getVoiceGiftUserList: " );

        List<LiveVoiceGiftBean> list = null;
        int startIndex = ((LiveActivity) mContext).isChatRoomTypeVideo() ? 1 : 0;
        for (int i = startIndex; i < mUserCount; i++) {
            LiveVoiceLinkMicBean bean = mList.get(i);
            if (!bean.isEmpty()) {
                LiveVoiceGiftBean giftUserBean = new LiveVoiceGiftBean();
                giftUserBean.setUid(bean.getUid());
                giftUserBean.setAvatar(bean.getAvatar());
                giftUserBean.setType(i);
                if (list == null) {
                    list = new ArrayList<>();
                }
                list.add(giftUserBean);
            }
        }
        return list;
    }


    @Override
    public void release() {
        mLivePushListener = null;
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
        }
        if (!mIsAnchor) {
            if (engine != null) {
                engine.setEventHandler(null);
                engine.logoutRoom();
                if (mChatRoomTypeVideo) {
                 //   mEngine.stopPreview();
                }
                if (!LiveChatRoomPlayUtil.getInstance().isKeepAlive()) {
                   // mEngine.leaveChannel();
                    if (mHandler != null) {
                        mHandler.post(RtcEngine::destroy);
                    }
                }
            }
            engine = null;
        }
        mHandler = null;
        super.release();
    }

    @Override
    public void onPause() {
        if (!mPushMute) {
            setMute(true);
        }
        if (engine != null) {
            engine.muteAllPlayAudioStreams(true);
        }
        mPaused = true;
    }

    @Override
    public void onResume() {
        if (mPaused) {
            if (!mPushMute) {
                setMute(false);
            }
        }
        if (engine != null) {
            engine.muteAllPlayAudioStreams(false);
        }
        mPaused = false;
    }

    private TextureView getPlayView(String uid) {
        int index = getUserPosition(uid);
        if (index >= 0 && index < mTextureViewArr.length) {
            return mTextureViewArr[index];
        }
        return null;
    }

    public void leaveChannel() {
        if (!mIsAnchor && LiveChatRoomPlayUtil.getInstance().isKeepAlive()) {
            return;
        }
        if (engine != null) {
            engine.setEventHandler(null);
            engine.logoutRoom();

        }
    }

    public void audienceJoinChannel(String agoraToken, String channelId, int liveUid) {
        Log.e("liveChatRoomLinkss", "audienceJoinChannel: " );


        if (!mIsAnchor && LiveChatRoomPlayUtil.getInstance().isKeepAlive()) {
            return;
        }
        mLiveUid = liveUid;
     //  if (mEngine != null) {
     //      Log.e(TAG, "onVoiceRoomHandleApply2: 这里");
     //      ChannelMediaOptions option = new ChannelMediaOptions();
     //      option.channelProfile = CHANNEL_PROFILE_LIVE_BROADCASTING;
     //      option.clientRoleType = CLIENT_ROLE_AUDIENCE;
     //      option.autoSubscribeAudio = true;
     //      option.publishMicrophoneTrack = true;
     //      if (mChatRoomTypeVideo) {
     //          option.autoSubscribeVideo = true;
     //          option.publishCameraTrack = true;
     //      }
     //      mEngine.joinChannel(agoraToken, channelId, mUid, option);
     //  }
    }
}
