package com.yunbao.live.dialog;

import android.os.Bundle;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.dialog.AbsDialogFragment;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.live.R;
import com.yunbao.live.adapter.FoodsRewardsRecordsAdapter;
import com.yunbao.live.http.LiveHttpUtil;
import com.yunbao.live.livegame.luckpan.bean.FoodsGiftRewardsBean;
import java.util.List;

public class GiftJianglinRecordsDialog extends AbsDialogFragment {

    @Override
    protected int getLayoutId() {
        return  R.layout.dialog_gift_jianglin_record;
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
        params.gravity = Gravity.CENTER;
        window.setAttributes(params);
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
       RecyclerView recycler_view_foods= findViewById(R.id.recycler_view_foods);

        LiveHttpUtil.getFoodsRecords(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {

                    JSONObject parse = JSON.parseObject(info[0]);
                    List<FoodsGiftRewardsBean> foodsGiftRewardsBeans = JSON.parseArray(parse.getString("data"), FoodsGiftRewardsBean.class);
                    recycler_view_foods.setLayoutManager(new GridLayoutManager(mContext,6));
                    FoodsRewardsRecordsAdapter adapter=new FoodsRewardsRecordsAdapter();
                    adapter.setItems(foodsGiftRewardsBeans);
                    recycler_view_foods.setAdapter(adapter);
                }
            }
        });
    }
}
