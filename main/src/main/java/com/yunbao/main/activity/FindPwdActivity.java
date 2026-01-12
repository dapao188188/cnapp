package com.yunbao.main.activity;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Handler;
import android.os.Message;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.chad.library.adapter4.BaseQuickAdapter;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.custom.ItemDecoration;
import com.yunbao.common.event.LoginChangeEvent;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.UmengUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.im.utils.ImMessageUtil;
import com.yunbao.main.R;
import com.yunbao.main.adapter.CompanyListAdapter;
import com.yunbao.main.bean.CompanyBean;
import com.yunbao.main.event.RegSuccessEvent;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.List;

/**
 * Created by cxf on 2018/9/25.
 */

public class FindPwdActivity extends AbsActivity {

    private FrameLayout mFlRoot;
    private EditText mEditPhone;
    private EditText mEtCompany;
    private volatile RecyclerView mRvCompany;
    private CompanyBean mSelectedCompany;
    private EditText mEditCode;
    private EditText mEditPwd1;
    private EditText mEditPwd2;
    private TextView mBtnCode;
    private View mBtnRegister;
    private Handler mHandler;
    private static final int TOTAL = 60;
    private int mCount = TOTAL;
    private String mGetCode;
    private String mGetCodeAgain;
    private Dialog mDialog;
    private boolean mFirstLogin;//是否是第一次登录
    private TextView mCountryCode;
    private boolean mUseCountryCode;//是否能选择国家代号
    private boolean mFromLogin;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_find_pwd;
    }

    @Override
    protected boolean isStatusBarWhite() {
        // 暗色赛博背景：状态栏图标用浅色
        return true;
    }

    @Override
    protected void main() {
        // 状态栏保持沉浸（AbsActivity 已根据 isStatusBarWhite() 处理图标颜色）
        Window window = getWindow();
        window.setStatusBarColor(Color.TRANSPARENT);

        setTitle(WordUtil.getString(R.string.find_pwd_forget));
        Intent intent=getIntent();
        mUseCountryCode =intent .getBooleanExtra(Constants.TIP, false);
        mFromLogin=intent.getBooleanExtra(Constants.FROM_LOGIN,false);
        mFlRoot = findViewById(R.id.fl_root);
        mEditPhone = findViewById(R.id.edit_phone);
        mEtCompany = findViewById(R.id.et_company);
        mEditCode = findViewById(R.id.edit_code);
        mEditPwd1 = findViewById(R.id.edit_pwd_1);
        mEditPwd2 = findViewById(R.id.edit_pwd_2);
        mBtnCode = findViewById(R.id.btn_code);
        mBtnRegister = findViewById(R.id.btn_register);
        mGetCode = WordUtil.getString(R.string.reg_get_code);
        mGetCodeAgain = WordUtil.getString(R.string.reg_get_code_again);
        mCountryCode = findViewById(R.id.country_code);
        mEditPhone.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
//                if (!TextUtils.isEmpty(s) && s.length() == 11) {
//                    mBtnCode.setEnabled(true);
//                } else {
//                    mBtnCode.setEnabled(false);
//                }
                changeEnable();
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });
        TextWatcher textWatcher = new TextWatcher() {

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                changeEnable();
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        };
        mEditCode.addTextChangedListener(textWatcher);
        mEditPwd1.addTextChangedListener(textWatcher);
        mEditPwd2.addTextChangedListener(textWatcher);
        mEtCompany.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String text = s.toString();
                if (mSelectedCompany == null || !mSelectedCompany.getName().equals(text)) {
                    getCompanyList(text);
                }
                changeEnable();
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });
        mHandler = new Handler() {
            @Override
            public void handleMessage(Message msg) {
                mCount--;
                if (mCount > 0) {
                    mBtnCode.setText(mGetCodeAgain + "(" + mCount + "s)");
                    if (mHandler != null) {
                        mHandler.sendEmptyMessageDelayed(0, 1000);
                    }
                } else {
                    mBtnCode.setText(mGetCode);
                    mCount = TOTAL;
                    if (mBtnCode != null) {
                        mBtnCode.setEnabled(true);
                    }
                }
            }
        };
        mDialog = DialogUitl.loadingDialog(mContext);
        EventBus.getDefault().register(this);
    }

    private void changeEnable() {
        String phone = mEditPhone.getText().toString();
        String code = mEditCode.getText().toString();
        String pwd1 = mEditPwd1.getText().toString();
        String pwd2 = mEditPwd2.getText().toString();
        mBtnRegister.setEnabled(
                !TextUtils.isEmpty(phone) &&
                !TextUtils.isEmpty(code) &&
                !TextUtils.isEmpty(pwd1) &&
                !TextUtils.isEmpty(pwd2)
        );
    }

    public void registerClick(View v) {
        int i = v.getId();
        if (i == R.id.fl_root) {
            if (mRvCompany != null) {
                mFlRoot.removeView(mRvCompany);
                mRvCompany = null;
            }
        } else if (i == R.id.iv_show_company_list) {
            getCompanyList("");
        } else if (i == R.id.btn_code) {
            getCode();
        } else if (i == R.id.btn_register) {
            register();
        } else if (i == R.id.btn_choose_country) {
            if (mUseCountryCode) {
                startActivityForResult(new Intent(mContext, ChooseCountryActivity.class), 101);
            }
        }
    }

    /**
     * 获取企业列表
     */
    private void getCompanyList(String name) {
        LogUtil.e("name: " + name);
        MainHttpUtil.getCompanyList(name, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    List<CompanyBean> companyBeanList = JSON.parseArray(info[0], CompanyBean.class);
                    showCompanyList(mEtCompany, companyBeanList);
                } else {
                    ToastUtil.show(msg);
                }
            }
        });
    }

    /**
     * 展示企业列表
     */
    private void showCompanyList(View view, List<CompanyBean> companyList) {
        if (view == null) {
            return;
        }
        if (mRvCompany == null) {
            mRvCompany = new RecyclerView(mContext);
            FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(
                    view.getWidth(),
                    DpUtil.dp2px(200)
            );
            int[] positions = new int[2];
            view.getLocationOnScreen(positions);
            layoutParams.leftMargin = positions[0];
            layoutParams.topMargin = positions[1] + view.getHeight();
            mFlRoot.addView(mRvCompany, layoutParams);

            mRvCompany.setOverScrollMode(View.OVER_SCROLL_NEVER);
            mRvCompany.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.VERTICAL, false));
            mRvCompany.setBackgroundResource(R.drawable.bg_popwindow_company_list);

            CompanyListAdapter companyListAdapter = new CompanyListAdapter();
            companyListAdapter.setOnItemClickListener(new BaseQuickAdapter.OnItemClickListener<CompanyBean>() {
                @Override
                public void onClick(@NonNull BaseQuickAdapter<CompanyBean, ?> baseQuickAdapter, @NonNull View view, int i) {
                    mSelectedCompany = companyListAdapter.getItem(i);
                    if (mSelectedCompany != null) {
                        mEtCompany.setText(mSelectedCompany.getName());
                        mEtCompany.setSelection(mEtCompany.getText().toString().length());
                        mEtCompany.requestFocus();
                        companyListAdapter.updateUI(i);
                    }
                    if (mRvCompany != null) {
                        mFlRoot.removeView(mRvCompany);
                        mRvCompany = null;
                    }
                }
            });
            companyListAdapter.setItems(companyList);
            mRvCompany.setAdapter(companyListAdapter);
        } else {
            RecyclerView.Adapter adapter = mRvCompany.getAdapter();
            if (adapter instanceof CompanyListAdapter) {
                CompanyListAdapter companyListAdapter = ((CompanyListAdapter) adapter);
                companyListAdapter.setItems(companyList);
                companyListAdapter.notifyDataSetChanged();
            }
        }
    }

    /**
     * 获取验证码
     */
    private void getCode() {
        String phoneNum = mEditPhone.getText().toString().trim();
        if (TextUtils.isEmpty(phoneNum)) {
            ToastUtil.show(R.string.reg_input_phone);
            mEditPhone.requestFocus();
            return;
        }
//        if (!ValidatePhoneUtil.validateMobileNumber(phoneNum)) {
//            mEditPhone.setError(WordUtil.getString(R.string.login_phone_error));
//            mEditPhone.requestFocus();
//            return;
//        }
        mEditCode.requestFocus();
        String countryCode = mCountryCode.getText().toString();
        if (!TextUtils.isEmpty(countryCode) && countryCode.startsWith("+")) {
            countryCode = countryCode.substring(1);
        }
        MainHttpUtil.getFindPwdCode(phoneNum, countryCode, mGetCodeCallback);
    }

    private HttpCallback mGetCodeCallback = new HttpCallback() {
        @Override
        public void onSuccess(int code, String msg, String[] info) {
            if (code == 0) {
                mBtnCode.setEnabled(false);
                if (mHandler != null) {
                    mHandler.sendEmptyMessage(0);
                }
                if (!TextUtils.isEmpty(msg) && msg.contains("123456")) {
                    ToastUtil.show(msg);
                }
            } else {
                ToastUtil.show(msg);
            }

        }
    };

    /**
     * 注册并登陆
     */
    private void register() {
        final String phoneNum = mEditPhone.getText().toString().trim();
        if (TextUtils.isEmpty(phoneNum)) {
            ToastUtil.show(R.string.reg_input_phone);
            mEditPhone.requestFocus();
            return;
        }
//        final String company = mEtCompany.getText().toString().trim();
//        if (TextUtils.isEmpty(company)) {
//            ToastUtil.show(R.string.reg_input_company);
//            mEtCompany.requestFocus();
//            return;
//        }
//        if (!ValidatePhoneUtil.validateMobileNumber(phoneNum)) {
//            mEditPhone.setError(WordUtil.getString(R.string.login_phone_error));
//            mEditPhone.requestFocus();
//            return;
//        }
        String code = mEditCode.getText().toString().trim();
        if (TextUtils.isEmpty(code)) {
            ToastUtil.show(R.string.reg_input_code);
            mEditCode.requestFocus();
            return;
        }
        final String pwd = mEditPwd1.getText().toString().trim();
        if (TextUtils.isEmpty(pwd)) {
            ToastUtil.show(R.string.reg_input_pwd_1);
            mEditPwd1.requestFocus();
            return;
        }
        String pwd2 = mEditPwd2.getText().toString().trim();
        if (TextUtils.isEmpty(pwd2)) {
            ToastUtil.show(R.string.reg_input_pwd_2);
            mEditPwd2.requestFocus();
            return;
        }
//        if (!pwd.equals(pwd2)) {
//            mEditPwd2.setError(WordUtil.getString(R.string.reg_pwd_error));
//            mEditPwd2.requestFocus();
//            return;
//        }
        if (mDialog != null) {
            mDialog.show();
        }
        String countryCode = mCountryCode.getText().toString();
        if (!TextUtils.isEmpty(countryCode) && countryCode.startsWith("+")) {
            countryCode = countryCode.substring(1);
        }
        MainHttpUtil.findPwd(phoneNum, pwd, pwd2, code, countryCode, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    if(mFromLogin){
                        login(phoneNum, pwd);
                    }else{
                        CommonAppConfig.getInstance().clearLoginInfo();
                        //退出IM
                        ImMessageUtil.getInstance().logoutImClient();
                        //友盟统计登出
                        UmengUtil.userLogout();
                        Intent intent = new Intent(mContext, MainActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        ToastUtil.show(msg);
                    }
                } else {
                    if (mDialog != null) {
                        mDialog.dismiss();
                    }
                    ToastUtil.show(msg);
                }
            }

            @Override
            public void onError() {
                if (mDialog != null) {
                    mDialog.dismiss();
                }
            }
        });
    }

    private void login(String phoneNum, String pwd) {
        String countryCode = mCountryCode.getText().toString();
        if (!TextUtils.isEmpty(countryCode) && countryCode.startsWith("+")) {
            countryCode = countryCode.substring(1);
        }
        MainHttpUtil.login(phoneNum, pwd, countryCode, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0) {
                    if (info.length > 0) {
                        JSONObject obj = JSON.parseObject(info[0]);
                        String uid = obj.getString("id");
                        String token = obj.getString("token");
                        mFirstLogin = obj.getIntValue("isreg") == 1;
                        SpUtil.getInstance().setStringValue(SpUtil.TX_IM_USER_SIGN, obj.getString("usersign"));
                        CommonAppConfig.getInstance().setLoginInfo(uid, token, true);
                        getBaseUserInfo();
                    }
                } else {
                    ToastUtil.show(msg);
                }
            }

            @Override
            public void onError() {
                if (mDialog != null) {
                    mDialog.dismiss();
                }
            }
        });
    }

    /**
     * 获取用户信息
     */
    private void getBaseUserInfo() {
        MainHttpUtil.getBaseInfo(new CommonCallback<UserBean>() {
            @Override
            public void callback(UserBean bean) {
                if (mDialog != null) {
                    mDialog.dismiss();
                }
                if (bean != null) {
                    if (mFirstLogin) {
                        RecommendActivity.forward(mContext, mFirstLogin);
                    } else {
                        EventBus.getDefault().post(new LoginChangeEvent(true,mFirstLogin));
                    }
                    EventBus.getDefault().post(new RegSuccessEvent());
                }
            }
        });
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onRegSuccessEvent(RegSuccessEvent e) {
        finish();
    }

    @Override
    protected void onDestroy() {
        EventBus.getDefault().unregister(this);
        MainHttpUtil.cancel(MainHttpConsts.GET_FIND_PWD_CODE);
        MainHttpUtil.cancel(MainHttpConsts.FIND_PWD);
        MainHttpUtil.cancel(MainHttpConsts.LOGIN);
        MainHttpUtil.cancel(MainHttpConsts.GET_BASE_INFO);
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
            mHandler = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 101 && resultCode == RESULT_OK && data != null) {
            String code = data.getStringExtra(Constants.TO_NAME);
            if (mCountryCode != null) {
                mCountryCode.setText(StringUtil.contact("+", code));
            }
        }
    }
}
