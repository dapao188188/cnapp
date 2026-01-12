package com.yunbao.main.custom;

import android.content.Context;
import android.graphics.Color;

import net.lucode.hackware.magicindicator.buildins.commonnavigator.titles.ColorTransitionPagerTitleView;

/**
 * Created by http://www.yunbaokj.com on 2023/10/28.
 */
public class MainHomePageTitleView extends ColorTransitionPagerTitleView {

    private int mColor;
    private float mMaxScale = 1.12f;

    public MainHomePageTitleView(Context context) {
        super(context);
        setIncludeFontPadding(false);
    }

    @Override
    public void setTextColor(int color) {
        mColor = color;
        super.setTextColor(color);
    }

    public void updateColor(boolean checked) {
        int color = checked ? mSelectedColor : mNormalColor;
        if (mColor != color) {
            setTextColor(color);
        }
    }

    @Override
    public void onEnter(int index, int totalCount, float enterPercent, boolean leftToRight) {
        super.onEnter(index, totalCount, enterPercent, leftToRight);
        applyCyberAnim(enterPercent);
    }

    @Override
    public void onLeave(int index, int totalCount, float leavePercent, boolean leftToRight) {
        super.onLeave(index, totalCount, leavePercent, leftToRight);
        float selectedness = 1f - leavePercent;
        applyCyberAnim(selectedness);
    }

    @Override
    public void onSelected(int index, int totalCount) {
        super.onSelected(index, totalCount);
        applyCyberAnim(1f);
    }

    @Override
    public void onDeselected(int index, int totalCount) {
        super.onDeselected(index, totalCount);
        applyCyberAnim(0f);
    }

    /**
     * selectedness: 0(未选中) -> 1(选中)
     */
    private void applyCyberAnim(float selectedness) {
        // 选中缩放 + 透明度
        float scale = 1f + (mMaxScale - 1f) * selectedness;
        setScaleX(scale);
        setScaleY(scale);
        setAlpha(0.78f + 0.22f * selectedness);

        // 霓虹文字发光（shadow）
        int glowColor = adjustAlpha(mSelectedColor, 0.42f * selectedness);
        float blur = dp(10f) * selectedness;
        setShadowLayer(blur, 0f, 0f, glowColor);
    }

    private int adjustAlpha(int color, float alpha) {
        int a = Math.min(255, Math.max(0, (int) (alpha * 255)));
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color));
    }

    private float dp(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }
}
