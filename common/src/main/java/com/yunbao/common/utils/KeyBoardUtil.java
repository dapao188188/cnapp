package com.yunbao.common.utils;

import android.app.Activity;
import android.content.Context;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Message;
import android.os.SystemClock;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

public class KeyBoardUtil {

    private static final String TAG = "KeyBoardUtil";
    private View mRootView;
    private Handler mHandler;
    private Rect mRect;
    //初始高度
    private int mOriginHeight;
    //上一次的高度
    private int mLastHeight;
    private KeyBoardHeightListener mKeyBoardHeightListener;

    public KeyBoardUtil(View rootView, KeyBoardHeightListener listener) {
        mRootView = rootView;
        mKeyBoardHeightListener = listener;
        mRect = new Rect();
        mHandler = new Handler() {
            @Override
            public void handleMessage(Message msg) {
                if (mRootView == null || mRect == null) {
                    return;
                }
                mRootView.getWindowVisibleDisplayFrame(mRect);
                int curHeight = mRect.height();
                if (mLastHeight != curHeight) {
                    int keyboardHeight = mOriginHeight - curHeight;
//                    L.e(TAG, "---可视区高度--->" + curHeight + " -----键盘高度-----> " + keyboardHeight);
                    mLastHeight = curHeight;
                    if (mKeyBoardHeightListener != null) {
                        mKeyBoardHeightListener.onKeyBoardHeightChanged(keyboardHeight);
                    }
                }
                next();
            }
        };
        mHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (mRootView == null || mRect == null) {
                    return;
                }
                mRootView.getWindowVisibleDisplayFrame(mRect);
                mOriginHeight = mRect.height();
                mLastHeight = mOriginHeight;
//                L.e(TAG, "---初始高度--->" + mOriginHeight);
                next();
            }
        }, 200);
    }

    private void next() {
        if (mHandler != null) {
            long now = SystemClock.uptimeMillis();
            long next = now + (200 - now % 200);
            mHandler.sendEmptyMessageAtTime(0, next);
        }
    }


    public void release() {
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
        }
        mHandler = null;
        mRootView = null;
        mRect = null;
        mKeyBoardHeightListener = null;
        LogUtil.e(TAG, "---release--->");
    }

    /**
     * 显示键盘
     */
    public static void showKeyBoard(Context context, EditText editText) {
        if (context == null || editText == null) return;
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            editText.requestFocus();
            imm.showSoftInput(editText, InputMethodManager.SHOW_FORCED);
        }
    }

    /**
     * 隐藏键盘
     */
    public static void hideKeyBoard(Context context, EditText editText) {
        if (context == null || editText == null) return;
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && context instanceof Activity) {
            //View curFocus = ((Activity) context).getCurrentFocus();
            imm.hideSoftInputFromWindow(editText.getWindowToken(),0);
            editText.clearFocus();
        }
    }

    /**
     * 切换软键盘的显示状态
     * 这个是让输入法状态发生逆转，如果当前未显示则显示出来。如果显示出来，则隐藏
    */
    public static void toggleSoftInput(Context context, EditText editText) {
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && editText != null) {
            imm.toggleSoftInput(InputMethodManager.SHOW_FORCED | InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
        }
    }

    public interface KeyBoardHeightListener {
        void onKeyBoardHeightChanged(int keyboardHeight);
    }
}
