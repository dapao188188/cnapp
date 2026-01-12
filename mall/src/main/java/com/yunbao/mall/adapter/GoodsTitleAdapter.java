package com.yunbao.mall.adapter;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.viewpager.widget.PagerAdapter;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.VideoView;
import android.media.MediaPlayer;

import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.mall.R;

import java.util.ArrayList;
import java.util.List;

public class GoodsTitleAdapter extends PagerAdapter {

    private List<Vh> mViewList;
    private Context mContext;
    private VideoVh mVideoVh;

    public GoodsTitleAdapter(Context context, String videoUrl, String videoImgUrl, List<String> thumbs) {
        mContext = context;
        mViewList = new ArrayList<>();
        if (!TextUtils.isEmpty(videoUrl)) {
            mVideoVh = new VideoVh(videoUrl, videoImgUrl);
            mViewList.add(mVideoVh);
        }
        for (String thumb : thumbs) {
            mViewList.add(new ImageVh(thumb));
        }
    }

    @Override
    public int getCount() {
        return mViewList.size();
    }

    @Override
    public boolean isViewFromObject(@NonNull View view, @NonNull Object object) {
        return view == object;
    }

    @NonNull
    @Override
    public Object instantiateItem(@NonNull ViewGroup container, int position) {
        Vh vh = mViewList.get(position);
        View view = vh.getView();
        container.addView(view);
        vh.loadData();
        return view;
    }

    @Override
    public void destroyItem(@NonNull ViewGroup container, int position, @NonNull Object object) {
        Vh vh = mViewList.get(position);
        vh.release();
        container.removeView(vh.getView());
        LogUtil.e("GoodsTitleAdapter-----destroyItem----> " + position);
    }

    public void pausePlayVideo() {
        if (mVideoVh != null) {
            mVideoVh.pausePlay();
        }
    }

    public void resumePlayVideo() {
        if (mVideoVh != null) {
            mVideoVh.resumePlay();
        }
    }

    public void release() {
        if (mVideoVh != null) {
            mVideoVh.release();
        }
    }


    interface Vh {
        View getView();

        void loadData();

        void release();
    }

    class ImageVh implements Vh {
        private ImageView mImg;
        private String mImageUrl;

        public ImageVh(String url) {
            mImageUrl = url;
            mImg = new ImageView(mContext);
            mImg.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            mImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        }

        public View getView() {
            return mImg;
        }

        public void loadData() {
            ImgLoader.display(mContext, mImageUrl, mImg);
        }

        @Override
        public void release() {
            if (mImg != null) {
                mImg.setImageDrawable(null);
            }
            mImg = null;
        }

    }


    class VideoVh implements Vh, View.OnClickListener {
        private ImageView mImg;
        private VideoView mVideoView;
        private String mImageUrl;
        private String mVideoUrl;
        private View mView;
        private MediaPlayer mMediaPlayer;
        private View mIconPause;
        private ImageView mImgMute;
        private boolean mClickPaused;
        private boolean mPaused;
        private boolean mMute;


        public VideoVh(String videoUrl, String imageUrl) {
            mImageUrl = imageUrl;
            mVideoUrl = videoUrl;
            View v = LayoutInflater.from(mContext).inflate(R.layout.view_goods_title_video, null);
            mView = v;
            mImg = v.findViewById(R.id.img);
            mIconPause = v.findViewById(R.id.icon_pause);
            mImgMute = v.findViewById(R.id.img_mute);
            v.findViewById(R.id.btn_pause).setOnClickListener(this);
            mImgMute.setOnClickListener(this);
            mVideoView = v.findViewById(R.id.video_view);
            mVideoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mp) {
                    mMediaPlayer = mp;
                    mp.setLooping(true);
                    applyMute();
                    if (mImg != null && mImg.getVisibility() == View.VISIBLE) {
                        mImg.setVisibility(View.INVISIBLE);
                    }
                    if (mPaused && mVideoView != null) {
                        mVideoView.pause();
                    }
                    if (mClickPaused && mVideoView != null) {
                        mVideoView.pause();
                    }
                }
            });
            mVideoView.setOnErrorListener((mp, what, extra) -> {
                return true;
            });
        }


        public View getView() {
            return mView;
        }

        public void loadData() {
            ImgLoader.display(mContext, mImageUrl, mImg);
            if (!TextUtils.isEmpty(mVideoUrl) && mVideoView != null) {
                try {
                    mVideoView.setVideoPath(mVideoUrl);
                    mVideoView.start();
                } catch (Exception ignored) {
                }
            }
        }

        @Override
        public void release() {
            if (mImg != null) {
                mImg.setImageDrawable(null);
            }
            mImg = null;
            if (mVideoView != null) {
                try {
                    mVideoView.stopPlayback();
                } catch (Exception ignored) {
                }
            }
            mVideoView = null;
            mMediaPlayer = null;
        }


        public void pausePlay() {
            if (mClickPaused) {
                return;
            }
            if (!mPaused) {
                mPaused = true;
                if (mVideoView != null && mVideoView.isPlaying()) {
                    mVideoView.pause();
                }
            }

        }

        public void resumePlay() {
            if (mClickPaused) {
                return;
            }
            if (mPaused) {
                mPaused = false;
                if (mVideoView != null) {
                    mVideoView.start();
                }
            }
        }

        @Override
        public void onClick(View v) {
            int id = v.getId();
            if (id == R.id.btn_pause) {
                clickPause();
            } else if (id == R.id.img_mute) {
                clickMute();
            }
        }

        private void clickMute() {
            mMute = !mMute;
            applyMute();
            if (mImgMute != null) {
                mImgMute.setImageResource(mMute ? R.mipmap.icon_mall_voice_0 : R.mipmap.icon_mall_voice_1);
            }
        }

        private void applyMute() {
            if (mMediaPlayer != null) {
                float v = mMute ? 0f : 1f;
                try {
                    mMediaPlayer.setVolume(v, v);
                } catch (Exception ignored) {
                }
            }
        }


        private void clickPause() {
            if (mClickPaused) {
                if (mVideoView != null) {
                    mVideoView.start();
                }
                if (mIconPause != null && mIconPause.getVisibility() == View.VISIBLE) {
                    mIconPause.setVisibility(View.INVISIBLE);
                }
                if (mImgMute != null && mImgMute.getVisibility() != View.VISIBLE) {
                    mImgMute.setVisibility(View.VISIBLE);
                }
                mClickPaused = false;
            } else {
                if (mVideoView != null && mVideoView.isPlaying()) {
                    mVideoView.pause();
                }
                if (mIconPause != null && mIconPause.getVisibility() != View.VISIBLE) {
                    mIconPause.setVisibility(View.VISIBLE);
                }
                if (mImgMute != null && mImgMute.getVisibility() == View.VISIBLE) {
                    mImgMute.setVisibility(View.INVISIBLE);
                }
                mClickPaused = true;
            }
        }


    }
}