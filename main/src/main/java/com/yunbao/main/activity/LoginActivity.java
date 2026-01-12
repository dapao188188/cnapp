package com.yunbao.main.activity;

import android.app.Dialog;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.View;
import android.view.Window;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.chad.library.adapter4.BaseQuickAdapter;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.activity.WebViewActivity;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.custom.ItemDecoration;
import com.yunbao.common.event.LoginChangeEvent;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.CommonHttpConsts;
import com.yunbao.common.http.CommonHttpUtil;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.CommonCallback;
import com.yunbao.common.interfaces.OnItemClickListener;
import com.yunbao.common.mob.LoginData;
import com.yunbao.common.mob.MobBean;
import com.yunbao.common.mob.MobCallback;
import com.yunbao.common.mob.MobLoginUtil;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.LogUtil;
import com.yunbao.common.utils.SpUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.UmengUtil;
import com.yunbao.main.R;
import com.yunbao.main.adapter.CompanyListAdapter;
import com.yunbao.main.adapter.LoginTypeAdapter;
import com.yunbao.main.bean.CompanyBean;
import com.yunbao.main.dialog.LoginForbiddenDialogFragment;
import com.yunbao.main.event.RegSuccessEvent;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import java.util.List;

/**
 * Created by cxf on 2018/9/17.
 */
public class LoginActivity extends AbsActivity implements OnItemClickListener<MobBean> {

    private FrameLayout mFlRoot;
    private EditText mEditPhone;
    private EditText mEtCompany;
    private volatile RecyclerView mRvCompany;
    private CompanyBean mSelectedCompany;
    private EditText mEditPwd;
    private View mBtnLogin;
    private RecyclerView mRecyclerView;
    private MobLoginUtil mLoginUtil;
    private boolean mFirstLogin;//是否是第一次登录
    private String mLoginType = Constants.MOB_PHONE;//登录方式
    private TextView mCountryCode;
    private boolean mUseCountryCode;//是否能选择国家代号
    private ImageView mLoginCheckBox;
    private boolean mChecked;
    private Drawable mCheckedDrawable;
    private Drawable mUnCheckedDrawable;
    private ImageView mImgAppName;
    private AnimatorSet mLogoAnim;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_login;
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

        // 兼容不同版本登录布局：旧版才有 app_icon（不要覆盖新版的品牌 LOGO：app_logo）
        ImageView appIcon = findViewById(R.id.app_icon);
        if (appIcon != null) {
            int resId = CommonAppConfig.getInstance().getAppIconRes();
            if (resId != 0) {
                appIcon.setImageResource(resId);
            }
        }

        startLogoAnim();
//        TextView appName = findViewById(R.id.app_name);
//        appName.setText(CommonAppConfig.getInstance().getAppName());

        mFlRoot = findViewById(R.id.fl_root);
        mImgAppName = findViewById(R.id.app_name);
        mCheckedDrawable = ContextCompat.getDrawable(mContext, R.mipmap.bg_login_check_1);
        mUnCheckedDrawable = ContextCompat.getDrawable(mContext, R.mipmap.bg_login_check_0);
        mLoginCheckBox = findViewById(R.id.btn_login_check);
        mLoginCheckBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mChecked = !mChecked;
                mLoginCheckBox.setImageDrawable(mChecked ? mCheckedDrawable : mUnCheckedDrawable);
            }
        });
        mCountryCode = findViewById(R.id.country_code);
        mEditPhone = findViewById(R.id.edit_phone);
        mEtCompany = findViewById(R.id.et_company);
        mEditPwd = findViewById(R.id.edit_pwd);
        mBtnLogin = findViewById(R.id.btn_login);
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
        mEditPhone.addTextChangedListener(textWatcher);
        mEditPwd.addTextChangedListener(textWatcher);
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
        String tip = getIntent().getStringExtra(Constants.TIP);
        if (!TextUtils.isEmpty(tip)) {
            DialogUitl.showSimpleTipDialog(mContext, tip);
        }
        EventBus.getDefault().register(this);
        MainHttpUtil.getLoginInfo(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code == 0 && info.length > 0) {
                    JSONObject obj = JSON.parseObject(info[0]);
                    if (mImgAppName != null) {
                        ImgLoader.display(mContext, obj.getString("login_img"), mImgAppName);
                    }
                    mUseCountryCode = obj.getIntValue("sendcode_type") == 1;
                    String[] loginTypeArray = JSON.parseObject(obj.getString("login_type"), String[].class);
                    if (loginTypeArray != null && loginTypeArray.length > 0) {
                        List<MobBean> list = MobBean.getLoginTypeList(loginTypeArray);
                        mRecyclerView = (RecyclerView) findViewById(R.id.recyclerView);
                        mRecyclerView.setLayoutManager(new LinearLayoutManager(mContext, LinearLayoutManager.HORIZONTAL, false));
                        ItemDecoration decoration = new ItemDecoration(mContext, 0x00000000, 20, 0);
                        decoration.setOnlySetItemOffsetsButNoDraw(true);
                        mRecyclerView.addItemDecoration(decoration);
                        LoginTypeAdapter adapter = new LoginTypeAdapter(mContext, list);
                        adapter.setOnItemClickListener(LoginActivity.this);
                        mRecyclerView.setAdapter(adapter);
                        mLoginUtil = new MobLoginUtil();
                    }
                    TextView loginTipTextView = findViewById(R.id.login_tip);
                    if (loginTipTextView != null) {
                        JSONObject loginInfo = obj.getJSONObject("login_alert");
                        String loginTip = loginInfo.getString("login_title");
                        if (TextUtils.isEmpty(loginTip)) {
                            return;
                        }
                        SpannableString spannableString = new SpannableString(loginTip);
                        JSONArray msgArray = JSON.parseArray(loginInfo.getString("message"));
                        for (int i = 0, size = msgArray.size(); i < size; i++) {
                            final JSONObject msgItem = msgArray.getJSONObject(i);
                            String title = msgItem.getString("title");
                            int startIndex = loginTip.indexOf(title);
                            if (startIndex >= 0) {
                                ClickableSpan clickableSpan = new ClickableSpan() {

                                    @Override
                                    public void updateDrawState(TextPaint ds) {
                                        super.updateDrawState(ds);
                                        ds.setColor(0xff33B0F6);
                                        ds.setUnderlineText(false);
                                    }

                                    @Override
                                    public void onClick(View widget) {
                                        // 登录页协议/隐私：用赛博暗色 WebView 承载，保持风格一致
                                        WebViewActivity.forward(mContext, msgItem.getString("url"), true);
                                    }
                                };
                                int endIndex = startIndex + title.length();
                                spannableString.setSpan(clickableSpan, startIndex, endIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                            }
                        }
                        loginTipTextView.setText(spannableString);
                        loginTipTextView.setMovementMethod(LinkMovementMethod.getInstance());//不设置 没有点击事件
                        loginTipTextView.setHighlightColor(Color.TRANSPARENT); //设置点击后的颜色为透明
                    }
                }
            }
        });
    }

    private void changeEnable() {
        String phone = mEditPhone.getText().toString();
        String pwd = mEditPwd.getText().toString();
        mBtnLogin.setEnabled(
            !TextUtils.isEmpty(phone) &&
            !TextUtils.isEmpty(pwd)
        );
    }

    /**
     * 获取企业列表
     */
    private void getCompanyList(String name) {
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

    public void loginClick(View v) {
        int i = v.getId();
        if (i == R.id.fl_root) {
            if (mRvCompany != null) {
                mFlRoot.removeView(mRvCompany);
                mRvCompany = null;
            }
        } else if (i == R.id.iv_show_company_list) {
            getCompanyList("");
        } else if (i == R.id.btn_login) {
            login();
        } else if (i == R.id.btn_register) {
            register();
        } else if (i == R.id.btn_forget_pwd) {
            forgetPwd();
        } else if (i == R.id.btn_choose_country) {
            chooseCountryCode();
        }
    }

    //注册
    private void register() {
        Intent intent = new Intent(mContext, RegisterActivity.class);
        intent.putExtra(Constants.TIP, mUseCountryCode);
        startActivity(intent);
    }

    //忘记密码
    private void forgetPwd() {
        Intent intent = new Intent(mContext, FindPwdActivity.class);
        intent.putExtra(Constants.FROM_LOGIN, true);
        intent.putExtra(Constants.TIP, mUseCountryCode);
        startActivity(intent);
    }

    //选择国家代号
    private void chooseCountryCode() {
        if (mUseCountryCode) {
            startActivityForResult(new Intent(mContext, ChooseCountryActivity.class), 101);
        }
    }

    //手机号密码登录
    private void login() {
        if (!mChecked) {
            ToastUtil.show(R.string.login_check_tip);
            return;
        }
        String phoneNum = mEditPhone.getText().toString().trim();
        if (TextUtils.isEmpty(phoneNum)) {
            ToastUtil.show(R.string.login_input_phone);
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
        String pwd = mEditPwd.getText().toString().trim();
        if (TextUtils.isEmpty(pwd)) {
            ToastUtil.show(R.string.login_input_pwd);
            mEditPwd.requestFocus();
            return;
        }
        mLoginType = Constants.MOB_PHONE;
        String countryCode = mCountryCode.getText().toString();
        if (!TextUtils.isEmpty(countryCode) && countryCode.startsWith("+")) {
            countryCode = countryCode.substring(1);
        }
        MainHttpUtil.login(phoneNum, pwd, countryCode, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                onLoginSuccess(code, msg, info);
            }
        });
    }

    //登录即代表同意服务和隐私条款
    private void forwardTip() {
//        WebViewActivity.forward(mContext, HtmlConfig.LOGIN_PRIVCAY);
    }

    //登录成功！
    private void onLoginSuccess(int code, String msg, String[] info) {
        if (code == 0) {
            if (info.length > 0) {
                JSONObject obj = JSON.parseObject(info[0]);
                String uid = obj.getString("id");
                String token = obj.getString("token");
                mFirstLogin = obj.getIntValue("isreg") == 1;
                SpUtil.getInstance().setStringValue(SpUtil.TX_IM_USER_SIGN, obj.getString("usersign"));
                CommonAppConfig.getInstance().setLoginInfo(uid, token, true);
                getBaseUserInfo();
                //友盟统计登录
                UmengUtil.userLogin(mLoginType, uid);
            }
        } else if (code == 1002) {
            if (info.length > 0) {
                LoginForbiddenDialogFragment fragment = new LoginForbiddenDialogFragment();
                JSONObject obj = JSON.parseObject(info[0]);
                Bundle bundle = new Bundle();
                bundle.putString(Constants.TIP, obj.getString("ban_reason"));
                bundle.putString(Constants.UID, obj.getString("ban_tip"));
                fragment.setArguments(bundle);
                fragment.show(getSupportFragmentManager(), "LoginForbiddenDialogFragment");
            }
        } else {
            ToastUtil.show(msg);
        }
    }

    /**
     * 获取用户信息
     */
    private void getBaseUserInfo() {
        MainHttpUtil.getBaseInfo(new CommonCallback<UserBean>() {
            @Override
            public void callback(UserBean bean) {
                if (mFirstLogin) {
                    RecommendActivity.forward(mContext, mFirstLogin);
                } else {
                    EventBus.getDefault().post(new LoginChangeEvent(true, false));
                }
                finish();
            }
        });
    }

    /**
     * 三方登录
     */
    private void loginBuyThird(LoginData data) {
        if (!mChecked) {
            ToastUtil.show(R.string.login_check_tip);
            return;
        }
        mLoginType = data.getType();
        MainHttpUtil.loginByThird(
                data.getOpenID(),
                data.getAccessToken(),
                data.getNickName(),
                data.getAvatar(),
                data.getType(),
                new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                onLoginSuccess(code, msg, info);
            }
        });
    }

    @Override
    public void onItemClick(MobBean bean, int position) {
        if (mLoginUtil == null) {
            return;
        }
        if (!mChecked) {
            ToastUtil.show(R.string.login_check_tip);
            return;
        }
        final Dialog dialog = DialogUitl.loginAuthDialog(mContext);
        dialog.show();
        mLoginUtil.execute(bean.getType(), new MobCallback() {
            @Override
            public void onSuccess(Object data) {
                if (data != null) {
                    loginBuyThird((LoginData) data);
                }
            }

            @Override
            public void onError() {

            }

            @Override
            public void onCancel() {

            }

            @Override
            public void onFinish() {
                if (dialog != null) {
                    dialog.dismiss();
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
        if (mLogoAnim != null) {
            mLogoAnim.cancel();
            mLogoAnim = null;
        }
        EventBus.getDefault().unregister(this);
        MainHttpUtil.cancel(MainHttpConsts.LOGIN);
        CommonHttpUtil.cancel(CommonHttpConsts.GET_QQ_LOGIN_UNION_ID);
        MainHttpUtil.cancel(MainHttpConsts.LOGIN_BY_THIRD);
        MainHttpUtil.cancel(MainHttpConsts.GET_BASE_INFO);
        MainHttpUtil.cancel(MainHttpConsts.GET_LOGIN_INFO);
        if (mLoginUtil != null) {
            mLoginUtil.release();
        }
        super.onDestroy();
    }

    private void startLogoAnim() {
        try {
            View logo = findViewById(R.id.app_logo);
            if (logo == null) {
                return;
            }
            if (mLogoAnim != null) {
                mLogoAnim.cancel();
            }
            // 等待测量完成，否则扫光宽度/位移不准确
            logo.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        View sweep = findViewById(R.id.app_logo_sweep);
                        int w = logo.getWidth();
                        if (w <= 0) {
                            w = DpUtil.dp2px(120);
                        }

                        float dy = -DpUtil.dp2px(6);
                        ObjectAnimator floatY = ObjectAnimator.ofFloat(logo, "translationY", 0f, dy, 0f);
                        floatY.setDuration(2400);
                        floatY.setRepeatCount(ObjectAnimator.INFINITE);

                        ObjectAnimator sx = ObjectAnimator.ofFloat(logo, "scaleX", 1f, 1.03f, 1f);
                        sx.setDuration(2400);
                        sx.setRepeatCount(ObjectAnimator.INFINITE);

                        ObjectAnimator sy = ObjectAnimator.ofFloat(logo, "scaleY", 1f, 1.03f, 1f);
                        sy.setDuration(2400);
                        sy.setRepeatCount(ObjectAnimator.INFINITE);

                        AnimatorSet set = new AnimatorSet();
                        set.setInterpolator(new AccelerateDecelerateInterpolator());
                        set.playTogether(floatY, sx, sy);

                        // 扫光：从左外侧扫到右外侧，并带一点淡入淡出
                        if (sweep != null) {
                            float startX = -w * 1.2f;
                            float endX = w * 1.2f;
                            ObjectAnimator sweepX = ObjectAnimator.ofFloat(sweep, "translationX", startX, endX);
                            sweepX.setDuration(1800);
                            sweepX.setRepeatCount(ObjectAnimator.INFINITE);
                            sweepX.setStartDelay(400);

                            ObjectAnimator sweepA = ObjectAnimator.ofFloat(sweep, "alpha", 0f, 0.75f, 0f);
                            sweepA.setDuration(1800);
                            sweepA.setRepeatCount(ObjectAnimator.INFINITE);
                            sweepA.setStartDelay(400);

                            set.playTogether(sweepX, sweepA);
                        }

                        set.start();
                        mLogoAnim = set;
                    } catch (Throwable ignore) {
                    }
                }
            });
        } catch (Throwable ignore) {
        }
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
