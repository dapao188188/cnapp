package com.yunbao.common.pay;

import android.app.Dialog;
import android.text.TextUtils;
import android.util.Log;
import androidx.fragment.app.FragmentActivity;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.R;
import com.yunbao.common.activity.WebViewActivity;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.event.CoinChangeEvent;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.pay.ali.AliPayBuilder;
import com.yunbao.common.pay.paypal.PaypalBuilder;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import org.greenrobot.eventbus.EventBus;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.functions.Consumer;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * Created by cxf on 2019/4/22.
 */

public class PayPresenter {

    private String mAliPartner;// 支付宝商户ID
    private String mAliSellerId; // 支付宝商户收款账号
    private String mAliPrivateKey; // 支付宝商户私钥，pkcs8格式
    private String mAliCallbackUrl;//支付宝充值回调地址
    private String mWxAppID;//微信AppID
    private String mServiceNameAli;
    private String mServiceNameWx;
    private String mServiceNamePaypal;
    private String merchantOrderNo;
    private long mBalanceValue;
    private FragmentActivity mActivity;
    private PayCallback mPayCallback;
    private Dialog mDialog;
    private volatile Disposable mOrderPayStatusDisposable;

    public PayPresenter(FragmentActivity activity) {
        mActivity = new WeakReference<>(activity).get();
    }

    public void setPayCallback(PayCallback callback) {
        mPayCallback = callback;
    }

    public long getBalanceValue() {
        return mBalanceValue;
    }

    public void setBalanceValue(long balanceValue) {
        mBalanceValue = balanceValue;
    }

    public void setAliPartner(String aliPartner) {
        mAliPartner = aliPartner;
    }

    public void setAliSellerId(String aliSellerId) {
        mAliSellerId = aliSellerId;
    }

    public void setAliPrivateKey(String aliPrivateKey) {
        mAliPrivateKey = aliPrivateKey;
    }

    public void setWxAppID(String wxAppID) {
        mWxAppID = wxAppID;
    }


    public void setServiceNameAli(String serviceNameAli) {
        mServiceNameAli = serviceNameAli;
    }

    public void setServiceNameWx(String serviceNameWx) {
        mServiceNameWx = serviceNameWx;
    }

    public void setServiceNamePaypal(String serviceNamePaypal) {
        mServiceNamePaypal = serviceNamePaypal;
    }

    public void setAliCallbackUrl(String aliCallbackUrl) {
        mAliCallbackUrl = aliCallbackUrl;
    }

    public void pay(String payType, String money, String goodsName, Map<String, String> orderParams) {
        if (TextUtils.isEmpty(payType)) {
            ToastUtil.show(R.string.wallet_tip_5);
            return;
        }
        switch (payType) {
            case Constants.PAY_TYPE_ALI://支付宝支付
                aliPay(money, goodsName, orderParams);
                break;
            case Constants.PAY_TYPE_WX://微信支付（已移除微信SDK）
                ToastUtil.show(R.string.pay_wx_not_enable);
                break;
            //case Constants.PAY_TYPE_PAYPAL://paypal支付
                //paypal(money, goodsName, orderParams);
                //break;
            case Constants.PAY_TYPE_PAYPAL1://paypal1支付
                newPaypal(money, goodsName, orderParams);
                break;
            case Constants.PAY_TYPE_QPAY://初遇支付（趣支付）代收
                // 改回 App 内置 WebView 打开
                newPaypal(money, goodsName, orderParams);
                break;
            default:
                // 防止服务端新增通道但客户端没适配导致“点了没反应”
                ToastUtil.show(WordUtil.getString(R.string.pay_failed) + "：" + payType);
                break;
        }
    }

    /**
     * 支付宝支付
     */
    private void aliPay(String money, String goodsName, Map<String, String> orderParams) {
        if (mActivity == null || TextUtils.isEmpty(mServiceNameAli) ||
                orderParams == null || orderParams.size() == 0 || TextUtils.isEmpty(money) || TextUtils.isEmpty(goodsName) ||
                TextUtils.isEmpty(mAliCallbackUrl)) {
            return;
        }
//        if (!CommonAppConfig.isAppExist(Constants.PACKAGE_NAME_ALI)) {
//            ToastUtil.show(R.string.coin_ali_not_install);
//            return;
//        }
        if (TextUtils.isEmpty(mAliPartner) || TextUtils.isEmpty(mAliSellerId) || TextUtils.isEmpty(mAliPrivateKey)) {
            ToastUtil.show(R.string.pay_ali_not_enable);
            return;
        }
        AliPayBuilder builder = new AliPayBuilder(mActivity, mAliPartner, mAliSellerId, mAliPrivateKey);
        builder.setMoney(money);
        builder.setGoodsName(goodsName);
        builder.setCallbackUrl(mAliCallbackUrl);
        builder.setPayCallback(mPayCallback);
        builder.pay(mServiceNameAli, orderParams);
    }

    /**
     * paypal支付
     */
    private void paypal(final String money, final String goodsName, final Map<String, String> orderParams) {
        if (mActivity == null || TextUtils.isEmpty(mServiceNamePaypal) ||
                orderParams == null || orderParams.isEmpty() || TextUtils.isEmpty(money) || TextUtils.isEmpty(goodsName)) {
            return;
        }

        CommonHttpUtil.getBraintreeToken(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    if (info.length > 0) {
                        JSONObject obj = JSON.parseObject(info[0]);
                        PaypalBuilder builder = new PaypalBuilder(mActivity);
                        builder.setMoney(money);
                        builder.setGoodsName(goodsName);
                        builder.setBraintreeToken(obj.getString("braintreeToken"));
                        builder.setPayCallback(mPayCallback);
                        if (Constants.PAY_BUY_COIN_PAYPAL.equals(mServiceNamePaypal)) {
                            builder.setBuyType("coin_charge");
                        } else if (Constants.MALL_PAY_GOODS_ORDER.equals(mServiceNamePaypal)) {
                            builder.setBuyType("order_pay");
                        } else if (Constants.MALL_PAY_CONTENT_PAYPAL.equals(mServiceNamePaypal)) {
                            builder.setBuyType("paidprogram_pay");
                        }
                        builder.pay(mServiceNamePaypal, orderParams);
                    }
                } else {
                    ToastUtil.show(msg);
                }
            }

            @Override
            public boolean showLoadingDialog() {
                return true;
            }

            @Override
            public Dialog createLoadingDialog() {
                return DialogUitl.loadingDialog(mActivity);
            }
        });
    }

    /**
     * paypal支付
     */
    private void newPaypal(final String money, final String goodsName, final Map<String, String> orderParams) {
        if (mActivity == null || TextUtils.isEmpty(mServiceNamePaypal) ||
                orderParams == null || orderParams.isEmpty() || TextUtils.isEmpty(money) || TextUtils.isEmpty(goodsName)) {
            return;
        }
        String coin = orderParams.get("coin");
        if (TextUtils.isEmpty(coin)) {
            return;
        }
        showLoadingDialog();
        CommonHttpUtil.createPayment(orderParams, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    String paymentInfo = obj.getString("pay_url");
                    merchantOrderNo = obj.getString("orderid");
                    if (!TextUtils.isEmpty(paymentInfo)) {
                        WebViewActivity.forward(mActivity, paymentInfo);
                        dismissLoadingDialog();
                        // startCheckOrderPayStatus();
                    } else {
                        ToastUtil.show(msg);
                        dismissLoadingDialog();
                    }
                } else {
                    // 失败时优先展示服务端 msg，避免只有“支付失败”无法定位
                    if (!TextUtils.isEmpty(msg)) {
                        ToastUtil.show(msg);
                    } else {
                        ToastUtil.show(WordUtil.getString(R.string.pay_failed));
                    }
                    dismissLoadingDialog();
                }
            }

            @Override
            public void onError() {
                dismissLoadingDialog();
            }
        });
    }

    private void showLoadingDialog() {
        dismissLoadingDialog();
        mDialog = DialogUitl.loadingDialog(mActivity, WordUtil.getString(R.string.dialog_waiting));
        mDialog.show();
    }

    private void dismissLoadingDialog() {
        if (mDialog != null && mDialog.isShowing()) {
            mDialog.dismiss();
            mDialog = null;
        }
    }

    /**
     * 检查支付结果
     */
    public void checkPayResult() {
        CommonHttpUtil.getBalance(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    String coin = obj.getString("coin");
                    long balanceValue = Long.parseLong(coin);
                    if (balanceValue > mBalanceValue) {
                        mBalanceValue = balanceValue;
                        ToastUtil.show(R.string.coin_charge_success);
                        UserBean u = CommonAppConfig.getInstance().getUserBean();
                        if (u != null) {
                            u.setCoin(coin);
                        }
                        EventBus.getDefault().post(new CoinChangeEvent(coin, true));
                    }
                }
            }
        });
    }

    /**
     * 开始检查订单支付状态
     */
    private void startCheckOrderPayStatus() {
        stopCheckOrderPayStatus();
        if (mOrderPayStatusDisposable == null) {
            mOrderPayStatusDisposable = Observable.interval(1000, 2000, TimeUnit.MILLISECONDS)
                    .subscribeOn(Schedulers.computation())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(new Consumer<Long>() {
                        @Override
                        public void accept(Long aLong) throws Throwable {
                            //Log.e("mixin", "开始订单状态轮询...");
                            CommonHttpUtil.createPaymentCallback(merchantOrderNo, "coin_charge", new HttpCallback() {
                                @Override
                                public void onSuccess(int code, String msg, String[] info) {
                                    if (code == 0 && info.length > 0) {
                                        JSONObject obj = JSON.parseObject(info[0]);
                                        String orderStatus = obj.getString("orderStatus");
                                        //CREATED 初始化 FAILED失败 ARRIVED 系统已到账 SUCCESS 成功 CLEARED商户清算完成
                                        if ("CREATED".equals(orderStatus)) {
                                            return;
                                        }
                                        if ("FAILED".equals(orderStatus)) {
                                            stopCheckOrderPayStatus();
                                            ToastUtil.show(WordUtil.getString(R.string.pay_failed));
                                        } else {
                                            stopCheckOrderPayStatus();
                                            ToastUtil.show(WordUtil.getString(R.string.pay_success));
                                            if (mPayCallback != null) {
                                                mPayCallback.onSuccess();
                                            }
                                        }
                                    } else {
                                        dismissLoadingDialog();
                                    }
                                }

                                @Override
                                public void onError() {
                                    dismissLoadingDialog();
                                }
                            });
                        }
                    });
        }
    }

    /**
     * 停止检查订单支付状态
     */
    private void stopCheckOrderPayStatus() {
        if (mOrderPayStatusDisposable != null) {
            //Log.e("mixin", "取消订单状态轮询...");
            mOrderPayStatusDisposable.dispose();
            mOrderPayStatusDisposable = null;
            dismissLoadingDialog();
        }
    }

    public void release() {
        mActivity = null;
        mPayCallback = null;
        stopCheckOrderPayStatus();
    }
}
