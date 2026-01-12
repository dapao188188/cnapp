package com.yunbao.live.dialog;

import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;
import android.content.res.AssetFileDescriptor;
import android.media.MediaPlayer;
import android.view.ViewGroup;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.dialog.AbsDialogFragment;
import com.yunbao.common.event.CoinChangeEvent;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.activity.LiveAudienceActivity;
import com.yunbao.live.bean.LocalGiftBean;
import com.yunbao.live.event.ReceiveCoinEvent;
import com.yunbao.live.http.LiveHttpUtil;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Set;

/**
 * 幸运哈利（神龙）独立礼物面板：UI独立，但保留原有接口与发送逻辑
 * - 礼物来源：Live.getGiftList -> giftlist1
 * - 发送接口：Live.sendGift
 */
public class LiveHarryGiftDialogFragment extends AbsDialogFragment implements View.OnClickListener {

    private String mLiveUid;
    private String mStream;

    private TextView mCoin;
    private View mBtnCharge;
    private View mBtnClose;

    private RecyclerView mRecycler;
    private HarryGiftAdapter mAdapter;
    private final List<com.yunbao.common.bean.LiveGiftBean> mGifts = new ArrayList<>();

    private TextView[] mCountBtns = new TextView[5];
    private TextView mBtnSend;

    private com.yunbao.common.bean.LiveGiftBean mSelectedGift;
    private int mCount = 1;

    private final Handler mHandler = new Handler();

    /**
     * 连击（快速连点）：
     * 按旧版行为：每次点击立即发一次 Live.sendGift（允许并发），不做队列串行，不置灰按钮。
     * 每次点击都必须捕获当次 gift / count，避免连点中用户切换礼物导致回调引用错对象。
     */

    // 音效：送礼 water.mp3；中奖金币 luckyAnimate_music_500.mp3（老哈利逻辑）
    private AssetFileDescriptor mWaterSoundFd;
    private AssetFileDescriptor mLuckyCoinSoundFd;
    private MediaPlayer mSfxPlayer;

    @Override
    protected int getLayoutId() {
        return R.layout.dialog_live_harry_gift;
    }

    @Override
    protected int getDialogStyle() {
        return R.style.dialog2;
    }

    @Override
    protected boolean canCancel() {
        return true;
    }

    @Override
    protected void setWindowAttributes(Window window) {
        window.setWindowAnimations(R.style.bottomToTopAnim);
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = Gravity.BOTTOM;
        window.setAttributes(params);
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        EventBus.getDefault().register(this);
        Bundle b = getArguments();
        if (b != null) {
            mLiveUid = b.getString(Constants.LIVE_UID);
            mStream = b.getString(Constants.LIVE_STREAM);
        }

        mCoin = findViewById(R.id.coin);
        mBtnCharge = findViewById(R.id.btn_charge);
        mBtnClose = findViewById(R.id.btn_close);
        mRecycler = findViewById(R.id.recycler_harry_gifts);
        mBtnSend = findViewById(R.id.btn_send);

        if (mBtnCharge != null) mBtnCharge.setOnClickListener(this);
        if (mBtnClose != null) mBtnClose.setOnClickListener(this);
        if (mBtnSend != null) mBtnSend.setOnClickListener(this);

        int[] countIds = {R.id.btn_count_1, R.id.btn_count_10, R.id.btn_count_99, R.id.btn_count_520, R.id.btn_count_999};
        final int[] countValues = {1, 10, 99, 520, 999};
        for (int i = 0; i < mCountBtns.length; i++) {
            mCountBtns[i] = findViewById(countIds[i]);
            final int v = countValues[i];
            if (mCountBtns[i] != null) {
                mCountBtns[i].setOnClickListener(view -> selectCount(v));
            }
        }
        selectCount(1);

        if (mRecycler != null) {
            mRecycler.setLayoutManager(new GridLayoutManager(mContext, 4));
            mRecycler.setNestedScrollingEnabled(false);
            mAdapter = new HarryGiftAdapter();
            mRecycler.setAdapter(mAdapter);
        }

        loadHarryGiftList();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onReceiveCoinEvent(ReceiveCoinEvent event) {
        // 中奖金币/钻石音效（旧版哈利：收到 ReceiveCoinEvent 播放 luckyAnimate_music_500.mp3）
        playSfx("luckyAnimate_music_500.mp3");
    }

    private void selectCount(int count) {
        mCount = count;
        for (TextView tv : mCountBtns) {
            if (tv == null) continue;
            tv.setSelected(String.valueOf(count).contentEquals(tv.getText()));
        }
    }

    private void setSelectedGift(com.yunbao.common.bean.LiveGiftBean bean) {
        mSelectedGift = bean;
        if (mAdapter != null) {
            mAdapter.notifyDataSetChanged();
        }
    }


    private void loadHarryGiftList() {
        LiveHttpUtil.getGiftList(((LiveActivity) mContext).isChatRoom() ? 1 : 0, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info != null && info.length > 0) {
                    try {
                        JSONObject obj = JSON.parseObject(info[0]);
                        String coin = obj.getString("coin");
                        if (!TextUtils.isEmpty(coin) && mCoin != null) {
                            mCoin.setText(coin);
                            EventBus.getDefault().post(new CoinChangeEvent(coin));
                        }
                        // 老版本：giftlist1 = 神龙幸运礼物列表
                        String giftJson = obj.getString("giftlist1");
                        List<com.yunbao.common.bean.LiveGiftBean> list = JSON.parseArray(giftJson, com.yunbao.common.bean.LiveGiftBean.class);
                        mGifts.clear();
                        if (list != null) {
                            mGifts.addAll(list);
                        }
                        swapEnergyBombIfNeeded();
                        if (mAdapter != null) {
                            mAdapter.notifyDataSetChanged();
                        }
                        adjustGiftGridHeight();
                        if (mGifts.isEmpty()) {
                            ToastUtil.show("哈利礼物为空：请后台配置 Live.getGiftList 的 giftlist1");
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        });
    }

    /**
     * UI优化：礼物数量少时不要留大空白；数量多时最多显示两排，超过两排可滚动
     * item_harry_gift.xml 单个格子高度为 120dp
     */
    private void adjustGiftGridHeight() {
        if (mRecycler == null) {
            return;
        }
        int size = mGifts == null ? 0 : mGifts.size();
        int rows = (int) Math.ceil(size / 4f);
        if (rows <= 0) {
            rows = 1;
        }
        int showRows = Math.min(rows, 2);
        int h = DpUtil.dp2px(120 * showRows);
        ViewGroup.LayoutParams lp = mRecycler.getLayoutParams();
        if (lp != null && lp.height != h) {
            lp.height = h;
            mRecycler.setLayoutParams(lp);
        }
    }

    private void onFirePressed() {
        // 允许快速连点：不要禁用按钮，不用 canClick 节流
        if (TextUtils.isEmpty(mLiveUid) || TextUtils.isEmpty(mStream)) {
            return;
        }
        if (mSelectedGift == null) {
            ToastUtil.show("请选择礼物");
            return;
        }
        final com.yunbao.common.bean.LiveGiftBean gift = mSelectedGift;
        final int one = Math.max(1, mCount);
        sendGiftInternal(gift, one);
    }

    /**
     * 真正的发送逻辑：必须捕获 gift/count，避免连击中用户切换礼物导致回调引用错对象
     */
    private void sendGiftInternal(final com.yunbao.common.bean.LiveGiftBean gift, final int sendCount) {
        if (TextUtils.isEmpty(mLiveUid) || TextUtils.isEmpty(mStream)) {
            return;
        }
        final String toUids = mLiveUid;
        final String count = String.valueOf(Math.max(1, sendCount));
        if (TextUtils.isEmpty(toUids)) {
            ToastUtil.show(R.string.a_062);
            return;
        }

        LiveHttpUtil.sendGift(mLiveUid, mStream, toUids, gift.getId(), count, 0, gift.isSticker() ? 1 : 0, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info != null && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    String coin = obj.getString("coin");
                    UserBean u = CommonAppConfig.getInstance().getUserBean();
                    if (u != null) {
                        u.setLevel(obj.getIntValue("level"));
                        u.setCoin(coin);
                    }
                    if (mCoin != null && !TextUtils.isEmpty(coin)) {
                        mCoin.setText(coin);
                    }
                    EventBus.getDefault().post(new CoinChangeEvent(coin));
                    if (mContext instanceof LiveActivity) {
                        ((LiveActivity) mContext).onCoinChanged(coin);
                    }

                    // 发消息（保持原礼物面板逻辑：观众端维护连送计数）
                    if (mContext instanceof LiveAudienceActivity) {
                        LiveAudienceActivity audienceActivity = (LiveAudienceActivity) mContext;
                        Set<Integer> keys = audienceActivity.getMapGiftRecord().keySet();
                        int gid = gift.getId();
                        int c = Integer.parseInt(count);
                        if (keys.contains(gid)) {
                            if (Calendar.getInstance().getTimeInMillis() - audienceActivity.getMapGiftRecord().get(gid).getSendTime() < 3000) {
                                int lianCount = audienceActivity.getMapGiftRecord().get(gid).getLianCount() + c;
                                ((LiveActivity) mContext).sendGiftMessage(gift, obj.getString("gifttoken"), null, 0, 0, lianCount);
                                audienceActivity.getMapGiftRecord().put(gid, new LocalGiftBean(gid, Calendar.getInstance().getTimeInMillis(), lianCount));
                            } else {
                                audienceActivity.getMapGiftRecord().put(gid, new LocalGiftBean(gid, Calendar.getInstance().getTimeInMillis(), c));
                                ((LiveActivity) mContext).sendGiftMessage(gift, obj.getString("gifttoken"), null, 0, 0, c);
                            }
                        } else {
                            audienceActivity.getMapGiftRecord().put(gid, new LocalGiftBean(gid, Calendar.getInstance().getTimeInMillis(), c));
                            ((LiveActivity) mContext).sendGiftMessage(gift, obj.getString("gifttoken"), null, 0, 0, c);
                        }
                    } else if (mContext instanceof LiveActivity) {
                        ((LiveActivity) mContext).sendGiftMessage(gift, obj.getString("gifttoken"), null, 0, 0, Integer.parseInt(count));
                    }

                    // 播放送礼音效（与老版本一致）
                    playSfx("water.mp3");
                } else {
                    ToastUtil.show(msg);
                }
            }

            @Override
            public void onFinish() {
            }
        });
    }

    /**
     * UI要求：把“能量弹”和“爆弹”对调位置（仅影响展示顺序，不改接口/后台配置）
     */
    private void swapEnergyBombIfNeeded() {
        if (mGifts == null || mGifts.size() < 2) {
            return;
        }
        int energy = -1;
        int bomb = -1;
        for (int i = 0; i < mGifts.size(); i++) {
            com.yunbao.common.bean.LiveGiftBean b = mGifts.get(i);
            if (b == null) continue;
            String name = b.getNameTrans();
            if (TextUtils.isEmpty(name)) {
                // 兜底：部分接口可能没下发 trans
                try {
                    name = b.getName();
                } catch (Exception ignored) {
                }
            }
            if (TextUtils.isEmpty(name)) continue;
            if (energy < 0 && name.contains("能量弹")) {
                energy = i;
            } else if (bomb < 0 && name.contains("爆弹")) {
                bomb = i;
            }
        }
        if (energy >= 0 && bomb >= 0 && energy != bomb) {
            com.yunbao.common.bean.LiveGiftBean tmp = mGifts.get(energy);
            mGifts.set(energy, mGifts.get(bomb));
            mGifts.set(bomb, tmp);
        }
    }

    private void playSfx(String assetName) {
        try {
            if (mContext == null) return;
            if ("water.mp3".equals(assetName)) {
                if (mWaterSoundFd == null) {
                    mWaterSoundFd = mContext.getAssets().openFd("water.mp3");
                }
            } else if ("luckyAnimate_music_500.mp3".equals(assetName)) {
                if (mLuckyCoinSoundFd == null) {
                    mLuckyCoinSoundFd = mContext.getAssets().openFd("luckyAnimate_music_500.mp3");
                }
            }
            final AssetFileDescriptor fd =
                    "water.mp3".equals(assetName) ? mWaterSoundFd : mLuckyCoinSoundFd;
            if (fd == null) return;

            mHandler.post(() -> {
                try {
                    if (mSfxPlayer != null) {
                        try {
                            mSfxPlayer.stop();
                        } catch (Exception ignored) {
                        }
                        mSfxPlayer.release();
                        mSfxPlayer = null;
                    }
                    mSfxPlayer = new MediaPlayer();
                    mSfxPlayer.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
                    mSfxPlayer.prepare();
                    mSfxPlayer.start();
                } catch (Exception ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_close) {
            dismiss();
        } else if (id == R.id.btn_charge) {
            if (mContext instanceof LiveActivity) {
                ((LiveActivity) mContext).openChargeWindow();
            }
        } else if (id == R.id.btn_send) {
            onFirePressed();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            EventBus.getDefault().unregister(this);
        } catch (Exception ignored) {
        }
        mHandler.removeCallbacksAndMessages(null);
        try {
            if (mSfxPlayer != null) {
                mSfxPlayer.release();
                mSfxPlayer = null;
            }
        } catch (Exception ignored) {
        }
        try {
            if (mWaterSoundFd != null) {
                mWaterSoundFd.close();
                mWaterSoundFd = null;
            }
        } catch (Exception ignored) {
        }
        try {
            if (mLuckyCoinSoundFd != null) {
                mLuckyCoinSoundFd.close();
                mLuckyCoinSoundFd = null;
            }
        } catch (Exception ignored) {
        }
    }

    private class HarryGiftAdapter extends RecyclerView.Adapter<HarryGiftAdapter.Vh> {

        @Override
        public Vh onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = android.view.LayoutInflater.from(parent.getContext()).inflate(R.layout.item_harry_gift, parent, false);
            return new Vh(view);
        }

        @Override
        public void onBindViewHolder(Vh holder, int position) {
            com.yunbao.common.bean.LiveGiftBean bean = mGifts.get(position);
            holder.bind(bean);
        }

        @Override
        public int getItemCount() {
            return mGifts.size();
        }

        class Vh extends RecyclerView.ViewHolder {
            View root;
            ImageView ivIcon;
            TextView tvName;
            TextView tvPrice;

            Vh(View itemView) {
                super(itemView);
                root = itemView.findViewById(R.id.root);
                ivIcon = itemView.findViewById(R.id.iv_icon);
                tvName = itemView.findViewById(R.id.tv_name);
                tvPrice = itemView.findViewById(R.id.tv_price);
            }

            void bind(com.yunbao.common.bean.LiveGiftBean bean) {
                boolean selected = (mSelectedGift != null && mSelectedGift.getId() == bean.getId());
                root.setSelected(selected);
                // 不做缩放动效：选中只保留高亮（避免和连送“连击感”冲突）
                root.setScaleX(1f);
                root.setScaleY(1f);
                tvName.setText(bean.getNameTrans());
                tvPrice.setText((TextUtils.isEmpty(bean.getPrice()) ? "0" : bean.getPrice()) + "钻石");
                // 统一走现有图片加载逻辑：gift icon url
                try {
                    com.yunbao.common.glide.ImgLoader.display(mContext, bean.getIcon(), ivIcon);
                } catch (Exception ignored) {
                }
                root.setOnClickListener(v -> setSelectedGift(bean));
            }
        }
    }
}


