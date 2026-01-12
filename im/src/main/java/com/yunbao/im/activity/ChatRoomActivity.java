package com.yunbao.im.activity;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.view.ViewGroup;

import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.activity.ChooseVideoActivity;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.interfaces.ActivityResultCallback;
import com.yunbao.common.interfaces.ImageResultCallback;
import com.yunbao.common.interfaces.PermissionCallback;
import com.yunbao.common.utils.ActivityResultUtil;
import com.yunbao.common.utils.FloatWindowHelper;
import com.yunbao.common.utils.KeyBoardUtil;
import com.yunbao.common.utils.MediaUtil;
import com.yunbao.common.utils.PermissionUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.im.R;
import com.yunbao.im.dialog.ChatVoiceInputDialog;
import com.yunbao.im.interfaces.ChatRoomActionListener;
import com.yunbao.im.utils.ImMessageUtil;
import com.yunbao.im.views.ChatRoomViewHolder;

import java.io.File;

/**
 * Created by cxf on 2018/10/24.
 */

public class ChatRoomActivity extends AbsActivity implements KeyBoardUtil.KeyBoardHeightListener {

    public static void forward(Context context, UserBean userBean, boolean following, boolean fromUserHome) {
        Intent intent = new Intent(context, ChatRoomActivity.class);
        intent.putExtra(Constants.USER_BEAN, userBean);
        intent.putExtra(Constants.FOLLOW, following);
        intent.putExtra(Constants.IM_FROM_HOME, fromUserHome);
        context.startActivity(intent);
    }

    private ViewGroup mRoot;
    private ViewGroup mContianer;
    private ChatRoomViewHolder mChatRoomViewHolder;
    private boolean mFromUserHome;
    private KeyBoardUtil mKeyBoardUtil;
    private ImageResultCallback mImageResultCallback = new ImageResultCallback() {
        @Override
        public void beforeCamera() {

        }

        @Override
        public void onSuccess(File file) {
            if (file != null && file.exists() && mChatRoomViewHolder != null) {
                mChatRoomViewHolder.sendImage(file.getAbsolutePath());
            }
        }

        @Override
        public void onFailure() {

        }
    };


    @Override
    protected int getLayoutId() {
        return R.layout.activity_chat_room;
    }


    @Override
    protected void main() {
        Intent intent = getIntent();
        UserBean userBean = intent.getParcelableExtra(Constants.USER_BEAN);
        if (userBean == null) {
            return;
        }
        // 未注册/未登录：禁止进入聊天页，只提示去注册/登录
        try {
            String myUid = com.yunbao.common.CommonAppConfig.getInstance().getUid();
            String myToken = com.yunbao.common.CommonAppConfig.getInstance().getToken();
            if (TextUtils.isEmpty(myUid) || "0".equals(myUid) || TextUtils.isEmpty(myToken)) {
                ToastUtil.show("请先注册/登录后再私信");
                RouteUtil.forwardLogin(mContext, "请先注册/登录后再私信");
                finish();
                return;
            }
        } catch (Exception ignore) {
        }
        // 兜底：避免从“脏会话（空 uid）”进入聊天导致无法发送
        if (TextUtils.isEmpty(userBean.getId()) || "0".equals(userBean.getId())) {
            ToastUtil.show("对方信息异常，请返回刷新消息列表");
            finish();
            return;
        }
        boolean following = intent.getBooleanExtra(Constants.FOLLOW, false);
        mFromUserHome = intent.getBooleanExtra(Constants.IM_FROM_HOME, false);
        mRoot = (ViewGroup) findViewById(R.id.root);
        mContianer = (ViewGroup) findViewById(R.id.container);
        mChatRoomViewHolder = new ChatRoomViewHolder(mContext, mContianer, userBean, following);
        mChatRoomViewHolder.setActionListener(new ChatRoomActionListener() {
            @Override
            public void onCloseClick() {
                superBackPressed();
            }

            @Override
            public void onChooseImageClick() {
                PermissionUtil.request(ChatRoomActivity.this,
                        new PermissionCallback() {
                            @Override
                            public void onAllGranted() {
                                forwardChooseImage();
                            }
                        },
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }

            @Override
            public void onCameraClick() {
                MediaUtil.getImageByCamera(ChatRoomActivity.this, false, mImageResultCallback);
            }

            @Override
            public void onVoiceInputClick() {
                if (!FloatWindowHelper.checkVoice(false)) {
                    return;
                }
                PermissionUtil.request(ChatRoomActivity.this, new PermissionCallback() {
                            @Override
                            public void onAllGranted() {
                                openVoiceInputDialog();
                            }
                        },
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                        Manifest.permission.RECORD_AUDIO
                );
            }

            @Override
            public void onLocationClick() {
                PermissionUtil.request(ChatRoomActivity.this, new PermissionCallback() {
                    @Override
                    public void onAllGranted() {
                        forwardLocation();
                    }
                }, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION);
            }

            @Override
            public void onChooseVideoClick() {
                PermissionUtil.request(ChatRoomActivity.this,
                        new PermissionCallback() {
                            @Override
                            public void onAllGranted() {
                                forwardChooseVideo();
                            }
                        },
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                        Manifest.permission.CAMERA);
            }

            @Override
            public ViewGroup getImageParentView() {
                return mRoot;
            }


        });
        mChatRoomViewHolder.addToParent();
        mChatRoomViewHolder.loadData();
        mKeyBoardUtil = new KeyBoardUtil(mRoot, this);
        ImMessageUtil.getInstance().setOpenChatActivity(true);
    }

    @Override
    public void onKeyBoardHeightChanged(int keyboardHeight) {
        if (mChatRoomViewHolder != null) {
            mChatRoomViewHolder.onKeyBoardHeightChanged(keyboardHeight);
        }
    }

    @Override
    public void onBackPressed() {
        if (mChatRoomViewHolder != null) {
            mChatRoomViewHolder.back();
        } else {
            superBackPressed();
        }
    }

    private void release() {
        if (mKeyBoardUtil != null) {
            mKeyBoardUtil.release();
        }
        mKeyBoardUtil = null;
        if (mChatRoomViewHolder != null) {
            mChatRoomViewHolder.release();
        }
        mChatRoomViewHolder = null;
        ImMessageUtil.getInstance().setOpenChatActivity(false);
    }

    public void superBackPressed() {
        release();
        super.onBackPressed();
    }


    @Override
    protected void onDestroy() {
        release();
        super.onDestroy();
    }


    /**
     * 前往选择图片页面
     */
    private void forwardChooseImage() {
        ActivityResultUtil.startActivityForResult(this, new Intent(mContext, ChatChooseImageActivity.class), new ActivityResultCallback() {
            @Override
            public void onSuccess(Intent intent) {
                if (intent != null) {
                    String imagePath = intent.getStringExtra(Constants.SELECT_IMAGE_PATH);
                    if (mChatRoomViewHolder != null) {
                        mChatRoomViewHolder.sendImage(imagePath);
                    }
                }
            }
        });
//        MediaUtil.getImageByAlumb(this, false, mImageResultCallback);
    }

    /**
     * 前往选择视频页面（系统相册 / 录制）
     */
    private void forwardChooseVideo() {
        Intent intent = new Intent(mContext, ChooseVideoActivity.class);
        intent.putExtra(Constants.USE_CAMERA, true);
        intent.putExtra(Constants.USE_PREVIEW, true);
        ActivityResultUtil.startActivityForResult(this, intent, new ActivityResultCallback() {
            @Override
            public void onSuccess(Intent intent) {
                if (intent != null) {
                    String videoPath = intent.getStringExtra(Constants.VIDEO_PATH);
                    long durationMs = intent.getLongExtra(Constants.VIDEO_DURATION, 0);
                    int durationSec = durationMs > 0 ? (int) Math.max(1, durationMs / 1000) : 0;
                    if (mChatRoomViewHolder != null && !TextUtils.isEmpty(videoPath)) {
                        mChatRoomViewHolder.sendVideo(videoPath, durationSec);
                    }
                }
            }
        });
    }


    /**
     * 前往发送位置页面
     */
    private void forwardLocation() {
        ActivityResultUtil.startActivityForResult(this, new Intent(mContext, LocationActivity.class), new ActivityResultCallback() {
            @Override
            public void onSuccess(Intent intent) {
                if (intent != null) {
                    double lat = intent.getDoubleExtra(Constants.LAT, 0);
                    double lng = intent.getDoubleExtra(Constants.LNG, 0);
                    String address = intent.getStringExtra(Constants.ADDRESS);
                    if (lat > 0 && lng > 0 && !TextUtils.isEmpty(address)) {
                        if (mChatRoomViewHolder != null) {
                            mChatRoomViewHolder.sendLocation(lat, lng, address);
                        }
                    } else {
                        ToastUtil.show(WordUtil.getString(R.string.im_get_location_failed));
                    }
                }
            }
        });
    }


    /**
     * 打开语音输入窗口
     */
    private void openVoiceInputDialog() {
        ChatVoiceInputDialog fragment = new ChatVoiceInputDialog();
        fragment.setChatRoomViewHolder(mChatRoomViewHolder);
        fragment.show(getSupportFragmentManager(), "ChatVoiceInputDialog");
    }


    @Override
    protected void onPause() {
        super.onPause();
        if (mChatRoomViewHolder != null) {
            mChatRoomViewHolder.onPause();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mChatRoomViewHolder != null) {
            mChatRoomViewHolder.onResume();
        }
    }

    public boolean isFromUserHome() {
        return mFromUserHome;
    }
}
