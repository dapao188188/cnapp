package com.yunbao.live.views;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.viewpager.widget.ViewPager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import com.chad.library.adapter4.BaseQuickAdapter;
import com.yunbao.common.Constants;
import com.yunbao.common.bean.LiveGiftBean;
import com.yunbao.common.bean.SelectGiftNumBean;
import com.yunbao.common.views.AbsViewHolder;
import com.yunbao.live.R;
import com.yunbao.live.adapter.LiveGiftPagerAdapter;
import com.yunbao.live.adapter.SelectGiftNumAdapter;
import com.yunbao.live.bean.BackPackGiftBean;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by cxf on 2019/8/28.
 */

public abstract class AbsLiveGiftViewHolder extends AbsViewHolder implements View.OnClickListener, LiveGiftPagerAdapter.ActionListener {

    protected boolean mFirstLoadData = true;
    protected ViewPager mViewPager;
    protected RadioGroup mRadioGroup;
    protected View mLoading;
    protected View mBtnSend;
    protected View mBtnSendGroup;
    protected Drawable mDrawable1;
    protected Drawable mDrawable2;
    protected LiveGiftPagerAdapter mLiveGiftPagerAdapter;
    //美食礼物和普通礼物合用一个接口，不然冗余代码太多，所以这里暂时不用复制
    //protected LiveFoodsGiftPagerAdapter mLiveFoodsGiftPagerAdapter;
    protected int mCount = 1;
    protected String mLiveUid;
    protected String mStream;
    protected ActionListener mActionListener;

    public SelectGiftNumAdapter getNumAdapter() {
        return numAdapter;
    }

    public void setNumAdapter(SelectGiftNumAdapter numAdapter) {
        this.numAdapter = numAdapter;
    }

    private SelectGiftNumAdapter numAdapter;
    private Handler mHandler;

    public LiveGiftBean getmCurLiveGiftBean() {
        return mCurLiveGiftBean;
    }

    public void setmCurLiveGiftBean(LiveGiftBean mCurLiveGiftBean) {
        this.mCurLiveGiftBean = mCurLiveGiftBean;
    }

    public LiveGiftBean mCurLiveGiftBean;

    public List<SelectGiftNumBean> getNumList() {
        return numList;
    }

    public void setNumList(List<SelectGiftNumBean> numList) {
        this.numList = numList;
    }

    private List<SelectGiftNumBean> numList=new ArrayList<>();
    public RecyclerView mRecyclerView;

    public AbsLiveGiftViewHolder(Context context, ViewGroup parentView) {
        super(context, parentView);
    }

    public AbsLiveGiftViewHolder(Context context, ViewGroup parentView, Object... args) {
        super(context, parentView, args);
    }

    @Override
    public void onDestroy() {
        mHandler.removeCallbacksAndMessages(null);
        mHandler=null;
        super.onDestroy();
    }


    public void reshowUi(){
        if (mCurLiveGiftBean!=null) {
            onItemChecked(mCurLiveGiftBean);
        }
    }

    @Override
    public void init() {
        mHandler = new Handler();
        mLoading = findViewById(R.id.loading);
        mBtnSend = findViewById(R.id.btn_send);
        mBtnSendGroup = findViewById(R.id.btn_send_group);
        mRecyclerView = findViewById(R.id.recyclerview);
        mDrawable1 = ContextCompat.getDrawable(mContext, R.drawable.bg_live_gift_send_2);
        mDrawable2 = ContextCompat.getDrawable(mContext, R.drawable.bg_live_gift_send_2);
        mViewPager = findViewById(R.id.viewPager);
        mViewPager.setOffscreenPageLimit(5);
        mViewPager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
            }

            @Override
            public void onPageSelected(int position) {
                if (mRadioGroup != null) {
                    RadioButton radioButton = (RadioButton) mRadioGroup.getChildAt(position);
                    if (radioButton != null) {
                        radioButton.setChecked(true);
                    }
                }
            }

            @Override
            public void onPageScrollStateChanged(int state) {

            }
        });
        mRadioGroup = (RadioGroup) findViewById(R.id.radio_group);
        mBtnSend.setOnClickListener(this);

    }

    public abstract void loadData();

    @Override
    public void onClick(View v) {
        int i = v.getId();
        if (i == R.id.btn_send) {
            if (mActionListener != null) {
                ObjectAnimator mPlayBtnAnimator = ObjectAnimator.ofPropertyValuesHolder(mBtnSend,
                        PropertyValuesHolder.ofFloat("scaleX", 1.2f,0.9f, 1f),
                        PropertyValuesHolder.ofFloat("scaleY", 1.2f,0.9f, 1f));
                mPlayBtnAnimator.setDuration(150);
                mPlayBtnAnimator.setInterpolator(new AccelerateInterpolator());
                mPlayBtnAnimator.start();

                mActionListener.onSendClick();
            }
        } /*else if (i == R.id.btn_choose) {
            showGiftCount();
        }*/
        else if (i == R.id.btn_charge) {
            if (mActionListener != null) {
                mActionListener.onCoinClick();
            }
        }
    }

    public LiveGiftBean getCurLiveGiftBean() {
        return mCurLiveGiftBean;
    }

    @Override
    public void onItemChecked(LiveGiftBean bean) {
        mCurLiveGiftBean = bean;
        //改为按上一次选中的礼物数量
        //mCount = 1;
        if (mActionListener != null) {
            mActionListener.onCountChanged(mCount + "");
        }
        if (numList != null && !numList.isEmpty()) {
            for (int i = 0; i < numList.size(); i++){
                if (String.valueOf(numList.get(i).getNum()).equals(mCount + "")){
                    numList.get(i).setSelecetd(true);
                }else {
                    numList.get(i).setSelecetd(false);
                }
                numAdapter.notifyItemChanged(i);
            }
        }
        if (mActionListener != null) {
            mActionListener.onGiftChanged(bean);
        }
        mBtnSend.setEnabled(true);
        if (getGiftType() == Constants.GIFT_TYPE_NORMAL || getGiftType() == Constants.GIFT_TYPE_HARRY) {
            if (bean.getMark() != LiveGiftBean.MARK_LUCK) {
                mRecyclerView.setVisibility(View.INVISIBLE);
                //改为按上一次选中的礼物数量
                //mCount = 1;
                numList.clear();
                mBtnSend.setBackgroundDrawable(mDrawable2);
            } else {
                //第一个页面的幸运礼物分价格
                resetGiftNumList(true);
                mRecyclerView.setVisibility(View.VISIBLE);
                mBtnSend.setBackgroundDrawable(mDrawable2);
            }
        } else if (getGiftType()==Constants.GIFT_TYPE_PACK){
            if (bean.getType()==LiveGiftBean.TYPE_DRAW){
                mRecyclerView.setVisibility(View.INVISIBLE);
            }else {
                if (bean.getMark() == LiveGiftBean.MARK_LUCK) {
                    //背包里的幸运礼物分价格
                    resetGiftNumList(true);
                    mRecyclerView.setVisibility(View.VISIBLE);
                    mBtnSend.setBackgroundDrawable(mDrawable2);
                } else {
                    //普通礼物固定写死
                    resetGiftNumList(false);
                    mRecyclerView.setVisibility(View.VISIBLE);
                    mBtnSend.setBackgroundDrawable(mDrawable2);
                }
            }
        }else if (getGiftType() == Constants.GIFT_TYPE_DAO){
            resetGiftNumList(false);
            mRecyclerView.setVisibility(View.VISIBLE);
            mBtnSend.setBackgroundDrawable(mDrawable2);
        }else if (getGiftType()==Constants.GIFT_TYPE_FOODS){
            resetGiftNumList(false);
            mRecyclerView.setVisibility(View.VISIBLE);
            mBtnSend.setBackgroundDrawable(mDrawable2);
        }
    }

    private void resetGiftNumList(boolean isLuck){
        int num[] = new int[]{1};
        if (getGiftType() == Constants.GIFT_TYPE_DAO||getGiftType()==Constants.GIFT_TYPE_FOODS){
            //美食
            // 需求：1 10 52 99 520（把 199 改成 520）
            num = new int[]{1,10,52,99,520};
        }else {
            if (isLuck) {
                /*switch (Integer.parseInt(mCurLiveGiftBean.getPrice())) {
                    case 50:
                    case 100:
                    case 200:
                        num = new int[]{1, 10, 99, 520, 999};
                        break;
                    case 500:
                    case 1000:
                        num = new int[]{1, 10, 99, 252, 520};
                        break;
                    case 2000:
                        num = new int[]{1, 10, 99, 252};
                        break;
                    default:
                        break;
                }*/
                //改为幸运礼物都是显示这几个选项
                // 需求：1 10 99 520 999
                num = new int[]{1, 10, 99, 520, 999};
            } else {
                if (getGiftType() == Constants.GIFT_TYPE_PACK) {
                    //num = new int[]{1, 10, 99, -1};
                    num = new int[]{1, -1};
                } else {
                    num = new int[]{1, 10, 99, 520, 999};
                }
            }
        }
        numList.clear();
        for (int i = 0;i < num.length; i++){
            if (num[i] == mCount){
                numList.add(new SelectGiftNumBean(num[i], true));
            } else {
                numList.add(new SelectGiftNumBean(num[i], false));
            }
        }
        showGiftCount();
    }

    /**
     * 显示分组数量
     */
    private void showGiftCount() {
        mRecyclerView.setHasFixedSize(true);
        mRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.HORIZONTAL, false));
        numAdapter = new SelectGiftNumAdapter();
        numAdapter.setOnItemClickListener(new BaseQuickAdapter.OnItemClickListener<SelectGiftNumBean>() {
            @Override
            public void onClick(@NonNull BaseQuickAdapter<SelectGiftNumBean, ?> baseQuickAdapter, @NonNull View view, int i) {

                for (int z = 0;z < numList.size(); z++){
                    if (z == i){
                        numList.get(z).setSelecetd(true);
                    }else {
                        numList.get(z).setSelecetd(false);
                    }
                    numAdapter.notifyItemChanged(z);
                }

                mCount = numList.get(i).getNum();
                if (mCount == -1){
                    if (mCurLiveGiftBean instanceof BackPackGiftBean) {
                        mCount = ((BackPackGiftBean)mCurLiveGiftBean).getNums();
                    }
                }
                if (mActionListener != null) {
                    mActionListener.onCountChanged(numList.get(i).getNum() + "");
                }
            }
        });
        numAdapter.setItems(numList);
        mRecyclerView.setAdapter(numAdapter);

    }

    public abstract int getGiftType();

    /**
     * 隐藏分组数量
     */
    private void hideGiftCount() {

    }

    protected <T extends LiveGiftBean> void showGiftList(List<T> list) {
        mLiveGiftPagerAdapter = new LiveGiftPagerAdapter(mContext, list, getGiftType());
        mLiveGiftPagerAdapter.setActionListener(this);
        mViewPager.setAdapter(mLiveGiftPagerAdapter);
        LayoutInflater inflater = LayoutInflater.from(mContext);
        for (int i = 0, size = mLiveGiftPagerAdapter.getCount(); i < size; i++) {
            RadioButton radioButton = (RadioButton) inflater.inflate(R.layout.view_gift_indicator, mRadioGroup, false);
            radioButton.setId(i + 10000);
            if (i == 0) {
                radioButton.setChecked(true);
            }
            mRadioGroup.addView(radioButton);
        }
    }

    protected <T extends LiveGiftBean> void refreshGiftList(List<T> list) {
        mLiveGiftPagerAdapter = new LiveGiftPagerAdapter(mContext, list, getGiftType());
        mLiveGiftPagerAdapter.setActionListener(this);
        mViewPager.setAdapter(mLiveGiftPagerAdapter);
        LayoutInflater inflater = LayoutInflater.from(mContext);
        if (mRadioGroup.getChildCount() > 0) {
            ((RadioButton) mRadioGroup.getChildAt(0)).setChecked(true);
        }
    }

    // 美食礼物和普通礼物合用一个接口，不然冗余代码太多
//    protected <T extends LiveFoodGiftBean> void showFoodsGiftList(List<T> list) {
//        mLiveFoodsGiftPagerAdapter = new LiveFoodsGiftPagerAdapter(mContext, list, getGiftType());
////        mLiveFoodsGiftPagerAdapter.setActionListener(this);
//        mViewPager.setAdapter(mLiveFoodsGiftPagerAdapter);
//        LayoutInflater inflater = LayoutInflater.from(mContext);
//        for (int i = 0, size = mLiveFoodsGiftPagerAdapter.getCount(); i < size; i++) {
//            RadioButton radioButton = (RadioButton) inflater.inflate(R.layout.view_gift_indicator, mRadioGroup, false);
//            radioButton.setId(i + 10000);
//            if (i == 0) {
//                radioButton.setChecked(true);
//            }
//            mRadioGroup.addView(radioButton);
//        }
//    }

    public void setVisibleSendGroup(boolean visible) {
        if (mBtnSendGroup != null) {
            /*if (visible) {
                if (mBtnSendGroup.getVisibility() != View.VISIBLE) {
                    mBtnSendGroup.setVisibility(View.VISIBLE);
                }
            } else {
                if (mBtnSendGroup.getVisibility() == View.VISIBLE) {
                    mBtnSendGroup.setVisibility(View.INVISIBLE);
                }
            }*/
        }
    }

    protected boolean isFirstLoadData() {
        if (mFirstLoadData) {
            mFirstLoadData = false;
            return true;
        }
        return false;
    }

    public void setActionListener(ActionListener actionListener) {
        mActionListener = actionListener;
    }

    public interface ActionListener {
        void onCountChanged(String count);

        void onGiftChanged(LiveGiftBean bean);

        void onSendClick();

        void onCoinClick();
    }

}