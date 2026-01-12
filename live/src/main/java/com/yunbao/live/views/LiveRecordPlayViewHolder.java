package com.yunbao.live.views;

import android.content.Context;
import android.media.MediaPlayer;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.widget.VideoView;

import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.views.AbsViewHolder;
import com.yunbao.live.R;

/**
 * 直播回放播放（已移除腾讯 TXVodPlayer，改用系统 VideoView）
 * 注意：VideoView 对 rtmp/flv 等协议支持有限，建议回放地址使用 mp4/hls。
 */
public class LiveRecordPlayViewHolder extends AbsViewHolder {

    private static final String TAG = "LiveRecordPlayViewHolder";

    private VideoView mVideoView;
    private View mLoading;
    private boolean mClickPaused;
    private boolean mPaused;
    private boolean mStarted;
    private boolean mEnd;
    private long mDuration;
    private long mCurTime;
    private int mProgress;
    private ActionListener mActionListener;

    private final Handler mHandler = new Handler();
    private final Runnable mProgressRunnable = new Runnable() {
        @Override
        public void run() {
            if (mEnd || mVideoView == null || !mStarted) {
                return;
            }
            try {
                int dur = mVideoView.getDuration();
                int cur = mVideoView.getCurrentPosition();
                if (dur > 0) {
                    if (mDuration != dur) {
                        mDuration = dur;
                        if (mActionListener != null) {
                            mActionListener.onDuration(dur);
                        }
                    }
                    if (mCurTime != cur) {
                        mCurTime = cur;
                        if (mActionListener != null) {
                            mActionListener.onCurTime(cur);
                        }
                    }
                    int progress = (int) (cur * 100L / dur);
                    if (mProgress != progress) {
                        mProgress = progress;
                        if (mActionListener != null) {
                            mActionListener.onProgress(progress);
                        }
                    }
                }
            } catch (Exception ignored) {
            }
            mHandler.postDelayed(this, 500);
        }
    };

    public LiveRecordPlayViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.view_live_record_play;
    }

    @Override
    public void init() {
        mLoading = findViewById(R.id.loading);
        mVideoView = (VideoView) findViewById(R.id.video_view);
        mVideoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            @Override
            public void onPrepared(MediaPlayer mp) {
                mp.setLooping(true);
                if (mLoading != null && mLoading.getVisibility() == View.VISIBLE) {
                    mLoading.setVisibility(View.INVISIBLE);
                }
                mHandler.removeCallbacks(mProgressRunnable);
                mHandler.post(mProgressRunnable);
            }
        });
        mVideoView.setOnErrorListener((mp, what, extra) -> {
            ToastUtil.show(mContext.getString(R.string.live_play_error));
            return true;
        });
        mVideoView.setOnCompletionListener(mp -> onReplay());
    }

    private void onReplay() {
        if (!mEnd && mStarted && mVideoView != null) {
            try {
                mVideoView.seekTo(0);
                mVideoView.start();
            } catch (Exception ignored) {
            }
        }
    }

    public void play(String url) {
        if (mEnd || mVideoView == null) {
            return;
        }
        try {
            if (mLoading != null && mLoading.getVisibility() != View.VISIBLE) {
                mLoading.setVisibility(View.VISIBLE);
            }
            mVideoView.setVideoPath(url);
            mVideoView.start();
            mStarted = true;
            LogUtil.e(TAG, "play--->" + url);
        } catch (Exception e) {
            ToastUtil.show(mContext.getString(R.string.live_play_error));
        }
    }

    public void release() {
        mActionListener = null;
        mEnd = true;
        mHandler.removeCallbacksAndMessages(null);
        if (mVideoView != null) {
            try {
                mVideoView.stopPlayback();
            } catch (Exception ignored) {
            }
        }
        mVideoView = null;
        LogUtil.e(TAG, "release------->");
    }

    public void clickPause() {
        mClickPaused = true;
        if (!mEnd && mVideoView != null) {
            try {
                mVideoView.pause();
            } catch (Exception ignored) {
            }
        }
        if (mActionListener != null) {
            mActionListener.onClickPause();
        }
    }

    public void clickResume() {
        if (mClickPaused) {
            mClickPaused = false;
            if (!mEnd && mVideoView != null) {
                try {
                    mVideoView.start();
                } catch (Exception ignored) {
                }
            }
            if (mActionListener != null) {
                mActionListener.onClickResume();
            }
        }
    }

    /**
     * @param time 秒（兼容旧接口：float）
     */
    public void seekTo(float time) {
        if (!mEnd && mVideoView != null) {
            try {
                mVideoView.seekTo((int) (time * 1000f));
            } catch (Exception ignored) {
            }
        }
    }

    public void setActionListener(ActionListener actionListener) {
        mActionListener = actionListener;
    }

    public interface ActionListener {
        void onProgress(int progress);
        void onDuration(long duration);
        void onCurTime(long curTime);
        void onClickPause();
        void onClickResume();
    }

    @Override
    public void onPause() {
        mPaused = true;
        if (!mEnd && !mClickPaused && mVideoView != null) {
            try {
                mVideoView.pause();
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void onResume() {
        if (mPaused) {
            mPaused = false;
            if (!mEnd && !mClickPaused && mVideoView != null) {
                try {
                    mVideoView.start();
                } catch (Exception ignored) {
                }
            }
        }
    }
}


