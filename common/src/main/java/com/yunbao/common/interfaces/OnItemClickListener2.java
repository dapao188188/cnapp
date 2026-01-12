package com.yunbao.common.interfaces;

import android.view.View;

/**
 * Created by cxf on 2017/8/9.
 * RecyclerView的Adapter点击事件
 */

public interface OnItemClickListener2<T> {

    void onItemClick(View view, T bean, int position);

}
