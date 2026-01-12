package com.yunbao.live.adapter;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.fragment.app.FragmentActivity;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.LiveGiftBean;
import com.yunbao.common.custom.MyRadioButton;
import com.yunbao.common.event.DelBackPackTotalEvent;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.live.R;
import com.yunbao.live.activity.LiveActivity;
import com.yunbao.live.dialog.LiveBamenRewardDialogFragment;
import com.yunbao.live.bean.BackPackGiftBean;
import org.greenrobot.eventbus.EventBus;
import java.util.List;

/**
 * Created by cxf on 2018/10/12.
 */

public class LiveGiftAdapter extends RecyclerView.Adapter<LiveGiftAdapter.Vh> {

    private Context mContext;
    private List<LiveGiftBean> mList;
    private LayoutInflater mInflater;
    private String mCoinName;
    private View.OnClickListener mOnClickListener;
    private ActionListener mActionListener;
    private int mCheckedPosition = -1;
    private ScaleAnimation mAnimation;
    private View mAnimView;
    private String mGe;
    private int mGiftType;//礼物类型  0普通礼物  1道具  2背包
    private Drawable mDrawableHot;
    private Drawable mDrawableGuard;
    private Drawable mDrawableLuck;
    private Drawable mDrawableGlobal;
    private Drawable mDrawableTu;
    private Drawable mDrawableHao;

    public LiveGiftAdapter(Context context, LayoutInflater inflater, List<LiveGiftBean> list, String coinName, int giftType) {
        mContext = context;
        mGiftType = giftType;
        mInflater = inflater;
        mList = list;
        mCoinName = coinName;
        mOnClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Object tag = v.getTag();
                if (tag != null) {
                    int position = (int) tag;
                    LiveGiftBean bean = mList.get(position);
                    if (!bean.isChecked()) {
                        for (int z=0;z<mList.size();z++){
                            if (z!=position&&mList.get(z).isChecked()){
                                mList.get(z).setChecked(false);
                                try {
                                    mList.get(z).getView().clearAnimation();
                                }catch (Exception e){}
                                notifyItemChanged(z);
                            }
                        }
                        if (!cancelChecked()) {
                            if (mActionListener != null) {
                                mActionListener.onCancel();
                            }
                        }
                        bean.setChecked(true);
                        notifyItemChanged(position, Constants.PAYLOAD);
                        View view = bean.getView();
                        if (view != null) {
                            view.startAnimation(mAnimation);
                            mAnimView = view;
                        }
                        mCheckedPosition = position;
                        if (mActionListener != null) {
                            mActionListener.onItemChecked(bean);
                        }
                    }
                    if (bean.isFood() && bean.getBaoxian() == 1) {
                        //中宝箱了
                        // 弹出领取弹窗（与押八门面板一致），领取成功后会触发 FreshFoodGiftEvent 刷新列表
                        try {
                            String stream = "";
                            if (mContext instanceof LiveActivity) {
                                stream = ((LiveActivity) mContext).getStream();
                            }
                            if (mContext instanceof FragmentActivity) {
                                LiveBamenRewardDialogFragment dialog = LiveBamenRewardDialogFragment.newInstance(
                                        bean.getGiftid(),
                                        bean.getNameTrans(),
                                        "", // 礼物面板无 lun，服务端支持不传 lun 领取
                                        stream
                                );
                                dialog.show(((FragmentActivity) mContext).getSupportFragmentManager(),
                                        "LiveBamenRewardDialogFragment_food_" + bean.getGiftid());
                            }
                        } catch (Exception ignored) {
                        }
                    }
                }
            }
        };
        mAnimation = new ScaleAnimation(0.9f, 1.1f, 0.9f, 1.1f, Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
        mAnimation.setInterpolator(new AccelerateDecelerateInterpolator());
        mAnimation.setDuration(400);
        mAnimation.setRepeatMode(Animation.REVERSE);
        mAnimation.setRepeatCount(-1);
        mGe = WordUtil.getString(R.string.ge);
        mDrawableHot = ContextCompat.getDrawable(mContext, R.mipmap.icon_live_gift_hot);
        mDrawableGuard = ContextCompat.getDrawable(mContext, R.mipmap.icon_live_gift_guard);
        mDrawableLuck = ContextCompat.getDrawable(mContext, R.mipmap.icon_live_gift_luck);
        mDrawableGlobal = ContextCompat.getDrawable(mContext, R.mipmap.icon_live_gift_global);
        mDrawableTu = ContextCompat.getDrawable(mContext, R.mipmap.icon_live_gift_tu);
        //  mDrawableHao = ContextCompat.getDrawable(mContext, R.mipmap.icon_live_gift_hao);
        mDrawableHao = null;
    }


    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(mInflater.inflate(R.layout.item_live_gift, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh holder, int position) {

    }

    public void onBindViewHolder(@NonNull Vh holder, int position, @NonNull List<Object> payloads) {
        super.onBindViewHolder(holder, position, payloads);
        Object payload = payloads.size() > 0 ? payloads.get(0) : null;
        holder.setData(mList.get(position), position, payload);
    }

    @Override
    public int getItemCount() {
        return mList.size();
    }

    /**
     * 取消选中
     */
    public boolean cancelChecked() {
        if (mCheckedPosition >= 0 && mCheckedPosition < mList.size()) {
            LiveGiftBean bean = mList.get(mCheckedPosition);
            if (bean.isChecked()) {
                View view = bean.getView();
                if (mAnimView == view) {
                    mAnimView.clearAnimation();
                } else {
                    if (view != null) {
                        view.clearAnimation();
                    }
                }
                mAnimView = null;
                bean.setChecked(false);
                notifyItemChanged(mCheckedPosition, Constants.PAYLOAD);
            }
            mCheckedPosition = -1;
            return true;
        }
        return false;
    }

    public void setActionListener(ActionListener actionListener) {
        mActionListener = actionListener;
    }

    public void release() {
        if (mAnimView != null) {
            mAnimView.clearAnimation();
        }
        if (mList != null) {
            mList.clear();
        }
        mOnClickListener = null;
        mActionListener = null;
    }

    class Vh extends RecyclerView.ViewHolder {

        ImageView mIcon;
        TextView mName;
        TextView mPrice;
        MyRadioButton mRadioButton;
        ImageView mMarkLeft;
        ImageView mMarkRight;
        TextView tv_num_pack;
        ImageView ivBaoxiang;

        public Vh(View itemView) {
            super(itemView);
            tv_num_pack = itemView.findViewById(R.id.tv_num_pack);
            mMarkLeft = itemView.findViewById(R.id.mark_1);
            mMarkRight = itemView.findViewById(R.id.mark_2);
            mIcon = itemView.findViewById(R.id.icon);
            mName = itemView.findViewById(R.id.name);
            mPrice = itemView.findViewById(R.id.price);
            mRadioButton = itemView.findViewById(R.id.radioButton);
            mRadioButton.setOnClickListener(mOnClickListener);
            ivBaoxiang= itemView.findViewById(R.id.iv_baoxiang);
        }

        void setData(LiveGiftBean bean, int position, Object payload) {
            if (payload == null) {
                // 避免图片加载失败/URL 为空时 RecyclerView 复用导致“显示上一格的旧图标”
                //（表现：背包里的幸运礼物偶发显示成其他礼物/小人图）
                mIcon.setImageDrawable(null);
                ImgLoader.display(mContext, bean.getIcon(), mIcon);

                if (bean.isFood()){
                    bean.setView(ivBaoxiang);
                }else {
                    bean.setView(mIcon);
                }
                mName.setText(bean.getNameTrans());

                int mark = bean.getMark();

                if (bean.isGlobal()) {
                    if (mark == LiveGiftBean.MARK_HOT) {
                        mMarkLeft.setImageDrawable(mDrawableHot);
                        mMarkRight.setImageDrawable(mDrawableGlobal);
                    } else if (mark == LiveGiftBean.MARK_GUARD) {
                        mMarkLeft.setImageDrawable(mDrawableGuard);
                        mMarkRight.setImageDrawable(mDrawableGlobal);
                    } else if (mark == LiveGiftBean.MARK_LUCK) {
                        mMarkLeft.setImageDrawable(mDrawableLuck);
                        mMarkRight.setImageDrawable(mDrawableGlobal);
                    } else {
                        mMarkLeft.setImageDrawable(null);
                        mMarkRight.setImageDrawable(mDrawableGlobal);
                    }
                } else if (bean.getType() == LiveGiftBean.TYPE_DRAW) {
                    if (mark == LiveGiftBean.MARK_HOT) {
                        mMarkLeft.setImageDrawable(mDrawableHot);
                        mMarkRight.setImageDrawable(mDrawableTu);
                    } else if (mark == LiveGiftBean.MARK_GUARD) {
                        mMarkLeft.setImageDrawable(mDrawableGuard);
                        mMarkRight.setImageDrawable(mDrawableTu);
                    } else if (mark == LiveGiftBean.MARK_LUCK) {
                        mMarkLeft.setImageDrawable(mDrawableLuck);
                        mMarkRight.setImageDrawable(mDrawableTu);
                    } else {
                        mMarkLeft.setImageDrawable(null);
                        mMarkRight.setImageDrawable(mDrawableTu);
                    }
                } else if (bean.getType() == LiveGiftBean.TYPE_DELUXE) {
                    if (mark == LiveGiftBean.MARK_HOT) {
                        mMarkLeft.setImageDrawable(mDrawableHot);
                        mMarkRight.setImageDrawable(mDrawableHao);
                    } else if (mark == LiveGiftBean.MARK_GUARD) {
                        mMarkLeft.setImageDrawable(mDrawableGuard);
                        mMarkRight.setImageDrawable(mDrawableHao);
                    } else if (mark == LiveGiftBean.MARK_LUCK) {
                        mMarkLeft.setImageDrawable(mDrawableLuck);
                        mMarkRight.setImageDrawable(mDrawableHao);
                    } else {
                        mMarkLeft.setImageDrawable(null);
                        mMarkRight.setImageDrawable(mDrawableHao);
                    }
                } else {
                    if (mark == LiveGiftBean.MARK_HOT) {
                        mMarkLeft.setImageDrawable(mDrawableHot);
                        mMarkRight.setImageDrawable(null);
                    } else if (mark == LiveGiftBean.MARK_GUARD) {
                        mMarkLeft.setImageDrawable(mDrawableGuard);
                        mMarkRight.setImageDrawable(null);
                    } else if (mark == LiveGiftBean.MARK_LUCK) {
                        mMarkLeft.setImageDrawable(mDrawableLuck);
                        mMarkRight.setImageDrawable(null);
                    } else {
                        mMarkLeft.setImageDrawable(null);
                        mMarkRight.setImageDrawable(null);
                    }
                }

                if (
                    mGiftType == Constants.GIFT_TYPE_NORMAL ||
                    mGiftType == Constants.GIFT_TYPE_HARRY ||
                    mGiftType == Constants.GIFT_TYPE_DAO
                ) {
                    mPrice.setText(StringUtil.contact(bean.getPrice(), mCoinName));
                }
            }

            if (bean.isFood()) {
                mPrice.setText(StringUtil.contact(bean.getPrice(), mCoinName));
                mName.setText(bean.getName());
                if (bean.getBaoxian() == 1) {
                    bean.setView(ivBaoxiang);
                    ivBaoxiang.setVisibility(View.VISIBLE);
                    mIcon.setVisibility(View.INVISIBLE);
                    // 礼物面板宝箱图标替换为坦克
                    ImgLoader.display(mContext, R.drawable.bamen_tank, ivBaoxiang);
                    try {
                        ivBaoxiang.clearAnimation();
                    }catch (Exception e){
                        LogUtil.e(e.getMessage());
                    }
                    ivBaoxiang.startAnimation(mAnimation);
                } else {
                    bean.setView(mIcon);
                    mIcon.setVisibility(View.VISIBLE);
                    ivBaoxiang.setVisibility(View.INVISIBLE);

                    ImgLoader.display(mContext, bean.getIcon(), mIcon);
                }
            }

            mRadioButton.setTag(position);
            mRadioButton.doChecked(bean.isChecked());
            if (mGiftType == Constants.GIFT_TYPE_PACK) {
                // 背包礼物接口可能返回简化条目（缺 needcoin），避免显示 "nullXXX"
                String price = bean.getPrice();
                if (TextUtils.isEmpty(price)) {
                    mPrice.setText("");
                } else {
                    mPrice.setText(StringUtil.contact(price, mCoinName));
                }
                if (bean instanceof BackPackGiftBean) {
                    tv_num_pack.setText("x" + String.valueOf(((BackPackGiftBean) bean).getNums()));
                }
            }
        }
    }


    public interface ActionListener {
        void onCancel();

        void onItemChecked(LiveGiftBean bean);
    }

    public boolean reducePackageCount(int giftId, int count,int allMoney) {
        EventBus.getDefault().post(new DelBackPackTotalEvent(allMoney));
        for (int i = 0, size = mList.size(); i < size; i++) {
            LiveGiftBean bean = mList.get(i);
            if (bean.getId() == giftId) {
                if (bean instanceof BackPackGiftBean) {
                    BackPackGiftBean backBean = (BackPackGiftBean) bean;
                    if (count!=0) {
                        backBean.setNums(count);
                        notifyItemChanged(i, Constants.PAYLOAD);
                    }else {
                        mList.remove(i);
                        notifyDataSetChanged();
                    }
                    return true;
                }
            }
        }
        return false;
    }
}