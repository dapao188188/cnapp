package com.yunbao.live.adapter;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.makeramen.roundedimageview.RoundedImageView;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.live.R;
import com.yunbao.live.bean.LiveVoiceLinkMicBean;

import java.util.List;

/**
 * 直播间左下角“上麦头像条”（最多8人，音频-only）
 */
public class LiveMicAvatarAdapter extends RecyclerView.Adapter<LiveMicAvatarAdapter.Vh> {

    private final Context mContext;
    private final List<LiveVoiceLinkMicBean> mList; // 固定 8 个位置（空位 uid 为 null）
    private final boolean mAnchorCanKick;
    private final OnMicUserClickListener mListener;

    public interface OnMicUserClickListener {
        void onClickUser(String uid);
    }

    public LiveMicAvatarAdapter(Context context, List<LiveVoiceLinkMicBean> list) {
        this(context, list, false, null);
    }

    public LiveMicAvatarAdapter(Context context, List<LiveVoiceLinkMicBean> list, boolean anchorCanKick, OnMicUserClickListener listener) {
        mContext = context;
        mList = list;
        mAnchorCanKick = anchorCanKick;
        mListener = listener;
        setHasStableIds(true);
    }

    @Override
    public long getItemId(int position) {
        LiveVoiceLinkMicBean b = mList.get(position);
        String uid = b != null ? b.getUid() : null;
        return uid != null ? uid.hashCode() : (position * 31L);
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(mContext).inflate(R.layout.item_live_mic_avatar, parent, false);
        return new Vh(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        h.bind(mList.get(position), mAnchorCanKick, mListener);
    }

    @Override
    public int getItemCount() {
        return mList == null ? 0 : mList.size();
    }

    public void updateSpeakLevel(String uid, float level) {
        if (uid == null || mList == null) {
            return;
        }
        for (int i = 0; i < mList.size(); i++) {
            LiveVoiceLinkMicBean b = mList.get(i);
            if (b != null && uid.equals(b.getUid())) {
                notifyItemChanged(i, level);
                return;
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull Vh holder, int position, @NonNull List<Object> payloads) {
        if (payloads != null && !payloads.isEmpty() && payloads.get(0) instanceof Float) {
            float level = (Float) payloads.get(0);
            holder.applySpeakLevel(level);
            return;
        }
        super.onBindViewHolder(holder, position, payloads);
    }

    static class Vh extends RecyclerView.ViewHolder {
        RoundedImageView mAvatar;
        View mWave;
        ObjectAnimator mWaveAnim;

        Vh(@NonNull View itemView) {
            super(itemView);
            mAvatar = itemView.findViewById(R.id.iv_avatar);
            mWave = itemView.findViewById(R.id.v_wave);
        }

        void bind(LiveVoiceLinkMicBean bean, boolean anchorCanKick, OnMicUserClickListener listener) {
            if (bean == null || bean.isEmpty()) {
                itemView.setVisibility(View.GONE);
                stopWave();
                return;
            }
            itemView.setVisibility(View.VISIBLE);
            ImgLoader.display(itemView.getContext(), bean.getAvatar(), mAvatar);
            // 默认不说话
            applySpeakLevel(0f);

            if (anchorCanKick && listener != null) {
                final String uid = bean.getUid();
                itemView.setClickable(true);
                itemView.setOnClickListener(v -> listener.onClickUser(uid));
            } else {
                itemView.setClickable(false);
                itemView.setOnClickListener(null);
            }
        }

        void applySpeakLevel(float level) {
            // sound level 经验阈值：> 8 认为在说话（可按效果再调）
            boolean speaking = level > 8f;
            if (speaking) {
                startWave(level);
            } else {
                stopWave();
            }
        }

        private void startWave(float level) {
            if (mWave == null) return;
            mWave.setVisibility(View.VISIBLE);
            // 让强度影响缩放上限（1.15 ~ 1.6）
            float maxScale = 1.15f + Math.min(level, 40f) / 40f * 0.45f;
            if (mWaveAnim == null) {
                mWaveAnim = ObjectAnimator.ofPropertyValuesHolder(
                        mWave,
                        PropertyValuesHolder.ofFloat(View.SCALE_X, 1.0f, maxScale),
                        PropertyValuesHolder.ofFloat(View.SCALE_Y, 1.0f, maxScale),
                        PropertyValuesHolder.ofFloat(View.ALPHA, 0.85f, 0.0f)
                );
                mWaveAnim.setDuration(520);
                mWaveAnim.setRepeatCount(ObjectAnimator.INFINITE);
                mWaveAnim.setRepeatMode(ObjectAnimator.RESTART);
            } else {
                // 更新强度
                PropertyValuesHolder sx = PropertyValuesHolder.ofFloat(View.SCALE_X, 1.0f, maxScale);
                PropertyValuesHolder sy = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1.0f, maxScale);
                PropertyValuesHolder a = PropertyValuesHolder.ofFloat(View.ALPHA, 0.85f, 0.0f);
                mWaveAnim.setValues(sx, sy, a);
            }
            if (!mWaveAnim.isRunning()) {
                mWave.setScaleX(1f);
                mWave.setScaleY(1f);
                mWave.setAlpha(0.85f);
                mWaveAnim.start();
            }
        }

        private void stopWave() {
            if (mWaveAnim != null) {
                mWaveAnim.cancel();
            }
            if (mWave != null) {
                mWave.setVisibility(View.GONE);
                mWave.setAlpha(0f);
                mWave.setScaleX(1f);
                mWave.setScaleY(1f);
            }
        }
    }
}


