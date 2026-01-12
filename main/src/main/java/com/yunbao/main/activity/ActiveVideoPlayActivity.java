package com.yunbao.main.activity;

import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.VideoView;

import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.main.R;

/**
 * 动态/商城视频播放（替代腾讯 VOD：使用系统 VideoView，避免引入腾讯 SDK）
 */
public class ActiveVideoPlayActivity extends AbsActivity {

    private VideoView mVideoView;
    private ProgressBar mLoading;
    private ImageView mCover;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_active_video_play;
    }

    @Override
    protected void main() {
        String videoUrl = getIntent().getStringExtra(Constants.VIDEO_PATH);
        String coverUrl = getIntent().getStringExtra(Constants.URL);
        if (TextUtils.isEmpty(videoUrl)) {
            ToastUtil.show(com.yunbao.common.R.string.video_record_tip_3);
            finish();
            return;
        }

        mVideoView = findViewById(R.id.video_view);
        mLoading = findViewById(R.id.loading);
        mCover = findViewById(R.id.cover);
        ImageView btnClose = findViewById(R.id.btn_close);
        if (btnClose != null) {
            btnClose.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            });
        }

        if (mCover != null && !TextUtils.isEmpty(coverUrl)) {
            ImgLoader.display(mContext, coverUrl, mCover);
        }

        if (mLoading != null) {
            mLoading.setVisibility(View.VISIBLE);
        }

        mVideoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            @Override
            public void onPrepared(MediaPlayer mp) {
                try {
                    mp.setLooping(true);
                } catch (Exception ignore) {
                }
                if (mLoading != null) {
                    mLoading.setVisibility(View.GONE);
                }
                if (mCover != null) {
                    mCover.setVisibility(View.GONE);
                }
                mVideoView.start();
            }
        });
        mVideoView.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            @Override
            public boolean onError(MediaPlayer mp, int what, int extra) {
                ToastUtil.show(com.yunbao.common.R.string.video_download_failed);
                finish();
                return true;
            }
        });

        try {
            mVideoView.setVideoURI(Uri.parse(videoUrl));
            mVideoView.requestFocus();
            mVideoView.start();
        } catch (Exception e) {
            ToastUtil.show(com.yunbao.common.R.string.video_download_failed);
            finish();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mVideoView != null) {
            try {
                mVideoView.pause();
            } catch (Exception ignore) {
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (mVideoView != null) {
            try {
                mVideoView.stopPlayback();
            } catch (Exception ignore) {
            }
        }
        super.onDestroy();
    }
}


