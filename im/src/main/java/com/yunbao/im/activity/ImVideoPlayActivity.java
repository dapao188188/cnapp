package com.yunbao.im.activity;

import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.text.TextUtils;
import android.widget.MediaController;
import android.widget.VideoView;

import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.im.R;

/**
 * IM 视频播放页（用于客服聊天视频消息）
 */
public class ImVideoPlayActivity extends AbsActivity {

    private VideoView mVideoView;

    public static void forward(Context context, String urlOrPath) {
        if (context == null) return;
        Intent intent = new Intent(context, ImVideoPlayActivity.class);
        intent.putExtra(Constants.URL, urlOrPath);
        context.startActivity(intent);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.activity_im_video_play;
    }

    @Override
    protected void main() {
        setTitle("视频");
        mVideoView = findViewById(R.id.video_view);
        String url = getIntent().getStringExtra(Constants.URL);
        if (TextUtils.isEmpty(url)) {
            finish();
            return;
        }
        MediaController controller = new MediaController(mContext);
        controller.setAnchorView(mVideoView);
        mVideoView.setMediaController(controller);
        mVideoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            @Override
            public void onPrepared(MediaPlayer mp) {
                mp.setLooping(false);
                mVideoView.start();
            }
        });
        mVideoView.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            @Override
            public boolean onError(MediaPlayer mp, int what, int extra) {
                finish();
                return true;
            }
        });
        mVideoView.setVideoURI(Uri.parse(url));
        mVideoView.requestFocus();
    }

    @Override
    protected void onDestroy() {
        try {
            if (mVideoView != null) {
                mVideoView.stopPlayback();
            }
        } catch (Exception ignore) {
        }
        super.onDestroy();
    }
}


