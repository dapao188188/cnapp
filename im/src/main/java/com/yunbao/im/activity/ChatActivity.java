package com.yunbao.im.activity;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.content.ContextCompat;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.utils.RouteUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.im.R;
import com.yunbao.im.bean.ImConUserBean;
import com.yunbao.im.views.ImConversationViewHolder;

/**
 * Created by cxf on 2018/10/24.
 */

public class ChatActivity extends AbsActivity {

    private ImConversationViewHolder mImConversationViewHolder;

    public static void forward(Context context) {
        context.startActivity(new Intent(context, ChatActivity.class));
    }

    @Override
    protected int getLayoutId() {
        return R.layout.activity_chat_list;
    }

    @Override
    protected void main() {
        // 状态栏字体设置白色
        getWindow().getDecorView().setSystemUiVisibility(View.GONE);
        getWindow().setStatusBarColor(ContextCompat.getColor(mContext, R.color.background_new));
        CommonAppConfig.getInstance().setTopActivityType(Constants.PUSH_TYPE_MESSAGE);
        mImConversationViewHolder = new ImConversationViewHolder(mContext, (ViewGroup) findViewById(R.id.root), ImConversationViewHolder.TYPE_ACTIVITY);
        mImConversationViewHolder.setActionListener(new ImConversationViewHolder.ActionListener() {
            @Override
            public void onCloseClick() {
                onBackPressed();
            }

            @Override
            public void onItemClick(ImConUserBean bean) {
                if (Constants.MALL_GOODS_ORDER.equals(bean.getId())) {
                    //if (CommonAppConfig.getInstance().isTeenagerType()) {
                        //ToastUtil.show(com.yunbao.common.R.string.a_137);
                    //}else{
                        RouteUtil.forward(mContext,"com.yunbao.mall.activity.OrderMessageActivity");
                    //}
                } else if (Constants.TRADE_ORDER.equals(bean.getId())) {
                    // 交易提醒：不进入聊天，直接跳交易大厅
                    RouteUtil.forward(mContext, "com.yunbao.main.activity.TradeHallActivity");
                } else {
                    ChatRoomActivity.forward(mContext, bean, bean.getAttent() == 1, false);
                }
            }
        });
        mImConversationViewHolder.addToParent();
        mImConversationViewHolder.loadData();
    }

    @Override
    protected void onDestroy() {
        CommonAppConfig.getInstance().setTopActivityType(0);
        if (mImConversationViewHolder != null) {
            mImConversationViewHolder.release();
        }
        super.onDestroy();
    }
}
