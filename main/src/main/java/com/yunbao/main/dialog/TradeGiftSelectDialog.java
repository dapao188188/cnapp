package com.yunbao.main.dialog;

import android.app.Dialog;
import android.content.Context;
import android.view.View;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.yunbao.main.R;
import com.yunbao.main.adapter.TradeGiftSelectAdapter;
import com.yunbao.main.bean.TradeGiftSelectItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 交易大厅：礼物多选弹窗
 */
public class TradeGiftSelectDialog extends Dialog {

    public interface Callback {
        void onConfirm(List<TradeGiftSelectItem> selected);
    }

    private TradeGiftSelectAdapter mAdapter;

    public TradeGiftSelectDialog(Context context, List<TradeGiftSelectItem> list, final Callback callback) {
        super(context, R.style.dialog);
        setContentView(R.layout.dialog_trade_gift_select);
        setCancelable(true);
        setCanceledOnTouchOutside(true);

        RecyclerView rv = findViewById(R.id.recyclerView);
        rv.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        mAdapter = new TradeGiftSelectAdapter(context);
        rv.setAdapter(mAdapter);
        mAdapter.setList(list);

        View btnCancel = findViewById(R.id.btn_cancel);
        View btnConfirm = findViewById(R.id.btn_confirm);
        if (btnCancel != null) {
            btnCancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dismiss();
                }
            });
        }
        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dismiss();
                    if (callback != null) {
                        callback.onConfirm(pickSelected(mAdapter.getList()));
                    }
                }
            });
        }
    }

    private List<TradeGiftSelectItem> pickSelected(List<TradeGiftSelectItem> list) {
        List<TradeGiftSelectItem> out = new ArrayList<>();
        if (list == null) return out;
        for (TradeGiftSelectItem it : list) {
            if (it != null && it.getSelected() > 0) {
                out.add(it);
            }
        }
        return out;
    }
}


