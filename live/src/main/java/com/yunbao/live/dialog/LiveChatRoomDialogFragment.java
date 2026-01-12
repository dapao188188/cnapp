package com.yunbao.live.dialog;

import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import com.yunbao.common.Constants;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.dialog.AbsDialogFragment;
import com.yunbao.im.interfaces.ChatRoomActionListener;
import com.yunbao.im.views.ChatRoomDialogViewHolder;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;

/**
 * Created by cxf on 2018/10/24.
 * 直播间私信聊天窗口
 */

public class LiveChatRoomDialogFragment extends AbsDialogFragment {

    private ChatRoomDialogViewHolder mChatRoomViewHolder;
    public static final String KEY_CENTER_MODE = "center_mode";
    private boolean mCenterMode;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        mCenterMode = args != null && args.getBoolean(KEY_CENTER_MODE, false);
    }

    @Override
    protected int getLayoutId() {
        return mCenterMode ? R.layout.dialog_chat_room_center : R.layout.dialog_chat_room;
    }

    @Override
    protected int getDialogStyle() {
        return mCenterMode ? R.style.dialog : R.style.dialog2;
    }

    @Override
    protected boolean canCancel() {
        return true;
    }


    @Override
    protected void setWindowAttributes(Window window) {
        WindowManager.LayoutParams params = window.getAttributes();
        if (mCenterMode) {
            int screenW = getResources().getDisplayMetrics().widthPixels;
            int screenH = getResources().getDisplayMetrics().heightPixels;
            params.width = (int) (screenW * 0.90f);
            params.height = (int) (screenH * 0.78f);
            params.gravity = Gravity.CENTER;
            window.setAttributes(params);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        } else {
            window.setWindowAnimations(R.style.leftToRightAnim);
            params.width = WindowManager.LayoutParams.MATCH_PARENT;
            params.height = WindowManager.LayoutParams.WRAP_CONTENT;
            params.gravity = Gravity.BOTTOM;
            window.setAttributes(params);
        }
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        ((LiveActivity) mContext).setChatRoomOpened(this, true);
        Bundle bundle = getArguments();
        if (bundle == null) {
            return;
        }
        UserBean userBean = bundle.getParcelable(Constants.USER_BEAN);
        if (userBean == null) {
            return;
        }
        boolean following = bundle.getBoolean(Constants.FOLLOW);
        ViewGroup parent = (ViewGroup) mRootView;
        if (mCenterMode) {
            ViewGroup c = findViewById(R.id.content_container);
            if (c != null) {
                parent = c;
            }
        }
        mChatRoomViewHolder = new ChatRoomDialogViewHolder(mContext, parent, userBean, following);
        mChatRoomViewHolder.setActionListener(new ChatRoomActionListener() {
            @Override
            public void onCloseClick() {
                dismiss();
            }


            @Override
            public void onChooseImageClick() {
            }

            @Override
            public void onCameraClick() {
            }

            @Override
            public void onVoiceInputClick() {
            }

            @Override
            public void onLocationClick() {
            }

            @Override
            public void onChooseVideoClick() {
            }


            @Override
            public ViewGroup getImageParentView() {
                return ((LiveActivity) mContext).getPageContainer();
            }

        });
        mChatRoomViewHolder.addToParent();
        mChatRoomViewHolder.loadData();
    }


    @Override
    public void onDestroy() {
        ((LiveActivity) mContext).setChatRoomOpened(null, false);
        if (mChatRoomViewHolder != null) {
            mChatRoomViewHolder.release();
        }
        super.onDestroy();
    }


    public void onKeyBoardHeightChanged(int keyboardHeight) {
        if (mChatRoomViewHolder != null) {
            mChatRoomViewHolder.onKeyBoardHeightChanged(keyboardHeight);
        }
    }




    @Override
    public void onPause() {
        super.onPause();
        if (mChatRoomViewHolder != null) {
            mChatRoomViewHolder.onPause();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mChatRoomViewHolder != null) {
            mChatRoomViewHolder.onResume();
        }
    }
}
