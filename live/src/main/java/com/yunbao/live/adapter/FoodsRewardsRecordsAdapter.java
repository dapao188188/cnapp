package com.yunbao.live.adapter;

import androidx.recyclerview.widget.RecyclerView;
import android.view.ViewGroup;

/**
 * Food礼物奖励适配器（已废弃，保留以兼容旧代码）
 */
public class FoodsRewardsRecordsAdapter extends RecyclerView.Adapter {
    // 保留空类以避免编译错误
    // 原游戏功能已移除
    
    public void setItems(Object items) {}
    
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        return null;
    }
    
    @Override
    public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {}
    
    @Override
    public int getItemCount() {
        return 0;
    }
}

