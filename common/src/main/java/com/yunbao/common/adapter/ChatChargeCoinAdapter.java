package com.yunbao.common.adapter;

import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.R;
import com.yunbao.common.bean.CoinBean;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.WordUtil;
import java.util.List;

/**
 * Created by cxf on 2019/4/22.
 */

public class ChatChargeCoinAdapter extends RecyclerView.Adapter {

    private final int ITEM_VIEW_TYPE_1 = 1000;
    private final int ITEM_VIEW_TYPE_2 = 2000;
    private List<CoinBean> mList;
    private LayoutInflater mInflater;
    private String mCoinName;
    private String mGiveString;
    private Drawable mCheckedDrawable;
    private Drawable mUnCheckedDrawable;
    private int mCheckedPosition;
    private View.OnClickListener mOnClickListener;
    private OnItemClickListener<CoinBean> mOnItemClickListener;
    private boolean mIsPaypal;

    public ChatChargeCoinAdapter(Context context, List<CoinBean> list) {
        mInflater = LayoutInflater.from(context);
        // 屏蔽充值时的自定义金额项
        for (int i = 0; i < list.size(); i++) {
            if (Constants.CUSTOM_COIN.equals(list.get(i).getId())) {
                list.remove(i); // 删除匹配的对象
                break; // 如果 id 唯一，可以直接退出循环
            }
        }
        mList = list;
        mCoinName = CommonAppConfig.getInstance().getCoinName();
        mGiveString = WordUtil.getString(R.string.coin_give);
        mOnClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Object tag = v.getTag();
                if (tag == null) {
                    return;
                }
                int positon = (int) tag;
                CoinBean bean = mList.get(positon);
                if (mCheckedPosition != positon) {
                    if (mCheckedPosition >= 0 && mCheckedPosition < mList.size()) {
                        mList.get(mCheckedPosition).setChecked(false);
                        notifyItemChanged(mCheckedPosition, Constants.PAYLOAD);
                    }
                    bean.setChecked(true);
                    notifyItemChanged(positon, Constants.PAYLOAD);
                    mCheckedPosition = positon;
                }
                if (mOnItemClickListener != null) {
                    mOnItemClickListener.onItemClick(bean, positon);
                }
            }
        };
        mCheckedDrawable = ContextCompat.getDrawable(context, R.mipmap.bg_coin_item_1);
        mUnCheckedDrawable = ContextCompat.getDrawable(context, R.mipmap.bg_coin_item_0);
    }

    public void setIsPaypal(boolean isPaypal) {
        if (mIsPaypal == isPaypal) {
            return;
        }
        mIsPaypal = isPaypal;
        notifyDataSetChanged();
    }

    public CoinBean getCheckedBean() {
        if (mList != null && !mList.isEmpty() && mCheckedPosition >= 0) {
            return mList.get(mCheckedPosition);
        }
        return null;
    }

    @Override
    public int getItemViewType(int position) {
        CoinBean coinBean = mList.get(position);
        if (Constants.CUSTOM_COIN.equals(coinBean.getId())) {
            return ITEM_VIEW_TYPE_2;
        }
        return ITEM_VIEW_TYPE_1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == ITEM_VIEW_TYPE_2) {
            return new Vh2(mInflater.inflate(R.layout.item_custom_coin, parent, false));
        } else {
            return new Vh(mInflater.inflate(R.layout.item_coin, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position) {

    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vh, int position, @NonNull List payloads) {
        Object payload = !payloads.isEmpty() ? payloads.get(0) : null;
        if (vh instanceof Vh) {
            ((Vh) vh).setData(mList.get(position), position, payload);
        } else if (vh instanceof Vh2) {
            ((Vh2) vh).setData(mList.get(position), position, payload);
        }
    }

    @Override
    public int getItemCount() {
        return mList.size();
    }

    public void setOnItemClickListener(OnItemClickListener<CoinBean> onItemClickListener) {
        mOnItemClickListener = onItemClickListener;
    }

    class Vh extends RecyclerView.ViewHolder {

        TextView mCoin;
        TextView mMoney;
        TextView mGive;
        View mBg;

        public Vh(View itemView) {
            super(itemView);
            mCoin = itemView.findViewById(R.id.coin);
            mMoney = itemView.findViewById(R.id.money);
            mGive = itemView.findViewById(R.id.give);
            mBg = itemView.findViewById(R.id.bg);
            itemView.setOnClickListener(mOnClickListener);
        }

        void setData(CoinBean bean, int position, Object payload) {
            if (payload == null) {
                itemView.setTag(position);
                //mCoin.setText(mIsPaypal ? bean.getCoinPaypal() : bean.getCoin());
                mCoin.setText(bean.getCoin());
                // 统一人民币展示：￥
                mMoney.setText(StringUtil.contact("￥", bean.getMoney()));
                if (!"0".equals(bean.getGive())) {
                    if (mGive.getVisibility() != View.VISIBLE) {
                        mGive.setVisibility(View.VISIBLE);
                    }
                    mGive.setText(StringUtil.contact(mGiveString, bean.getGive(), mCoinName));
                } else {
                    if (mGive.getVisibility() == View.VISIBLE) {
                        mGive.setVisibility(View.INVISIBLE);
                    }
                }
            }
            mBg.setBackground(bean.isChecked() ? mCheckedDrawable : mUnCheckedDrawable);
        }
    }

    class Vh2 extends RecyclerView.ViewHolder {

        TextView mTvCoin;
        View mClBg;

        public Vh2(@NonNull View itemView) {
            super(itemView);
            mTvCoin = itemView.findViewById(R.id.tv_coin);
            mClBg = itemView.findViewById(R.id.cl_bg);
            itemView.setOnClickListener(mOnClickListener);
        }

        void setData(CoinBean bean, int position, Object payload) {
            if (payload == null) {
                itemView.setTag(position);
                mTvCoin.setText(WordUtil.getString(R.string.custom));
            }
            mClBg.setBackground(bean.isChecked() ? mCheckedDrawable : mUnCheckedDrawable);
        }

    }

}
