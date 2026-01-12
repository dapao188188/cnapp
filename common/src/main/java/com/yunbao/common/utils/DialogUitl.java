package com.yunbao.common.utils;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import com.yunbao.common.R;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import cn.qqtheme.framework.entity.Province;
import cn.qqtheme.framework.entity.City;
import cn.qqtheme.framework.entity.County;
import cn.qqtheme.framework.picker.AddressPicker;

/**
 * Created by cxf on 2017/8/8.
 */

public class DialogUitl {
    public static final int INPUT_TYPE_TEXT = 0;
    public static final int INPUT_TYPE_NUMBER = 1;
    public static final int INPUT_TYPE_NUMBER_PASSWORD = 2;
    public static final int INPUT_TYPE_TEXT_PASSWORD = 3;

    //第三方登录的时候用显示的dialog
    public static Dialog loginAuthDialog(Context context) {
        Dialog dialog = new Dialog(context, R.style.dialog);
        dialog.setContentView(R.layout.dialog_login_loading);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        return dialog;
    }

    /**
     * 用于网络请求等耗时操作的LoadingDialog
     */
    public static Dialog loadingDialog(Context context, String text) {
        Dialog dialog = new Dialog(context, R.style.dialog);
        dialog.setContentView(R.layout.dialog_loading);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        if (!TextUtils.isEmpty(text)) {
            TextView titleView = (TextView) dialog.findViewById(R.id.text);
            if (titleView != null) {
                titleView.setText(text);
            }
        }
        return dialog;
    }


    public static Dialog loadingDialog(Context context) {
        return loadingDialog(context, "");
    }

    public static void showSimpleTipDialog(Context context, String content) {
        showSimpleTipDialog(context, null, content, false);
    }

    public static void showSimpleTipDialog(Context context, String content, boolean dark) {
        showSimpleTipDialog(context, null, content, dark);
    }


    public static void showSimpleTipDialog(Context context, String title, String content) {
        showSimpleTipDialog(context, title, content, false);
    }

    public static void showSimpleTipDialog(Context context, String title, String content, boolean dark) {
        showSimpleTipDialog(context, title, false, content, dark);
    }

    public static void showSimpleTipDialog(Context context, String title, boolean hideTitle, String content, boolean dark) {
        final Dialog dialog = new Dialog(context, dark ? R.style.dialog : R.style.dialog2);
        dialog.setContentView(R.layout.dialog_simple_tip);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        TextView titleView = (TextView) dialog.findViewById(R.id.title);
        if (hideTitle) {
            titleView.setVisibility(View.GONE);
        } else {
            if (!TextUtils.isEmpty(title)) {
                titleView.setText(title);
            }
        }
        if (!TextUtils.isEmpty(content)) {
            TextView contentTextView = (TextView) dialog.findViewById(R.id.content);
            contentTextView.setText(content);
        }
        dialog.findViewById(R.id.btn_confirm).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        dialog.show();
    }

    public static void showSimpleDialogDark(Context context, String content, SimpleCallback callback) {
        new Builder(context)
                .setContent(content)
                .setBackgroundDimEnabled(true)
                .setCancelable(true)
                .setClickCallback(callback)
                .build()
                .show();
    }

    public static void showSimpleDialogDark(boolean b,Context context, String content, SimpleCallback callback) {
        new Builder(context)
                .setContent(content)
                .setBackgroundDimEnabled(true)
                .setCancelable(b)
                .setClickCallback(callback)
                .build()
                .show();
    }

    public static void showSimpleDialog(Context context, String content, SimpleCallback callback) {
        showSimpleDialog(context, content, true, callback);
    }

    public static void showSimpleDialog(Context context, String content, boolean cancelable, SimpleCallback callback) {
        showSimpleDialog(context, null, content, cancelable, callback);
    }

    public static void showSimpleDialog(Context context, String title, String content, boolean cancelable, SimpleCallback callback) {
        new Builder(context)
                .setTitle(title)
                .setContent(content)
                .setCancelable(cancelable)
                .setClickCallback(callback)
                .build()
                .show();
    }


    public static void showSimpleInputDialog(Context context, String title, String hint, int inputType, int length, SimpleCallback callback) {
        new Builder(context).setTitle(title)
                .setCancelable(true)
                .setInput(true)
                .setHint(hint)
                .setInputType(inputType)
                .setLength(length)
                .setClickCallback(callback)
                .build()
                .show();
    }


    public static void showSimpleInputDialog(Context context, String title, int inputType, int length, SimpleCallback callback) {
        showSimpleInputDialog(context, title, null, inputType, length, callback);
    }

    public static void showSimpleInputDialog(Context context, String title, int inputType, SimpleCallback callback) {
        showSimpleInputDialog(context, title, inputType, 0, callback);
    }

    public static void showSimpleInputDialog(Context context, String title, SimpleCallback callback) {
        showSimpleInputDialog(context, title, INPUT_TYPE_TEXT, callback);
    }


    public static void showStringArrayDialog(Context context, Integer[] array, final StringArrayDialogCallback callback) {
        final Dialog dialog = new Dialog(context, R.style.dialog);
        dialog.setContentView(R.layout.dialog_string_array);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        Window window = dialog.getWindow();
        window.setWindowAnimations(R.style.bottomToTopAnim);
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = Gravity.BOTTOM;
        window.setAttributes(params);
        LinearLayout container = (LinearLayout) dialog.findViewById(R.id.container);
        final int itemTextColor = ContextCompat.getColor(context, R.color.cyber_dialog_text_primary);
        final int dividerColor = ContextCompat.getColor(context, R.color.cyber_dialog_divider);
        View.OnClickListener itemListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextView textView = (TextView) v;
                if (callback != null) {
                    callback.onItemClick(textView.getText().toString(), (int) v.getTag());
                }
                dialog.dismiss();
            }
        };
        for (int i = 0, length = array.length; i < length; i++) {
            TextView textView = new TextView(context);
            textView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, DpUtil.dp2px(50)));
            textView.setTextColor(itemTextColor);
            textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            textView.setGravity(Gravity.CENTER);
            textView.setBackgroundResource(R.drawable.bg_cyber_action_item);
            textView.setText(array[i]);
            textView.setTag(array[i]);
            textView.setOnClickListener(itemListener);
            container.addView(textView);
            if (i != length - 1) {
                View v = new View(context);
                v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, DpUtil.dp2px(1)));
                v.setBackgroundColor(dividerColor);
                container.addView(v);
            }
        }
        dialog.findViewById(R.id.btn_cancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        dialog.show();
    }

    public static void showStringArrayDialog(Context context, Integer[][] array, final StringArrayDialogCallback callback) {
        final Dialog dialog = new Dialog(context, R.style.dialog);
        dialog.setContentView(R.layout.dialog_string_array);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        Window window = dialog.getWindow();
        window.setWindowAnimations(R.style.bottomToTopAnim);
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = Gravity.BOTTOM;
        window.setAttributes(params);
        LinearLayout container = (LinearLayout) dialog.findViewById(R.id.container);
        final int dividerColor = ContextCompat.getColor(context, R.color.cyber_dialog_divider);
        View.OnClickListener itemListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextView textView = (TextView) v;
                if (callback != null) {
                    callback.onItemClick(textView.getText().toString(), (int) v.getTag());
                }
                dialog.dismiss();
            }
        };
        for (int i = 0, length = array.length; i < length; i++) {
            TextView textView = new TextView(context);
            textView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, DpUtil.dp2px(50)));
            textView.setTextColor(array[i][1]);
            textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            textView.setGravity(Gravity.CENTER);
            textView.setBackgroundResource(R.drawable.bg_cyber_action_item);
            textView.setText(array[i][0]);
            textView.setTag(array[i][0]);
            textView.setOnClickListener(itemListener);
            container.addView(textView);
            if (i != length - 1) {
                View v = new View(context);
                v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, DpUtil.dp2px(1)));
                v.setBackgroundColor(dividerColor);
                container.addView(v);
            }
        }
        dialog.findViewById(R.id.btn_cancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        dialog.show();
    }

    public static void showStringArrayDialog(Context context, String[] array, final StringArrayDialogCallback callback) {
        final Dialog dialog = new Dialog(context, R.style.dialog);
        dialog.setContentView(R.layout.dialog_string_array);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        Window window = dialog.getWindow();
        window.setWindowAnimations(R.style.bottomToTopAnim);
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = Gravity.BOTTOM;
        window.setAttributes(params);
        LinearLayout container = (LinearLayout) dialog.findViewById(R.id.container);
        final int itemTextColor = ContextCompat.getColor(context, R.color.cyber_dialog_text_primary);
        final int dividerColor = ContextCompat.getColor(context, R.color.cyber_dialog_divider);
        View.OnClickListener itemListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextView textView = (TextView) v;
                if (callback != null) {
                    callback.onItemClick(textView.getText().toString(), 0);
                }
                dialog.dismiss();
            }
        };
        for (int i = 0, length = array.length; i < length; i++) {
            TextView textView = new TextView(context);
            textView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, DpUtil.dp2px(50)));
            textView.setTextColor(itemTextColor);
            textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            textView.setGravity(Gravity.CENTER);
            textView.setBackgroundResource(R.drawable.bg_cyber_action_item);
            textView.setText(array[i]);
            textView.setTag(array[i]);
            textView.setOnClickListener(itemListener);
            container.addView(textView);
            if (i != length - 1) {
                View v = new View(context);
                v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, DpUtil.dp2px(1)));
                v.setBackgroundColor(dividerColor);
                container.addView(v);
            }
        }
        dialog.findViewById(R.id.btn_cancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        dialog.show();
    }

    public static void showDatePickerDialog(Context context, final DataPickerCallback callback) {
        final Dialog dialog = new Dialog(context, R.style.dialog);
        dialog.setContentView(R.layout.dialog_date_picker);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        DatePicker datePicker = (DatePicker) dialog.findViewById(R.id.datePicker);
        applyCyberDatePickerStyle(context, datePicker);
        final Calendar c = Calendar.getInstance();
        datePicker.init(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH), new DatePicker.OnDateChangedListener() {

            @Override
            public void onDateChanged(DatePicker view, int year, int month, int dayOfMonth) {
                c.set(year, month, dayOfMonth);
            }
        });
        View.OnClickListener listener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (v.getId() == R.id.btn_confirm) {
                    if (callback != null) {
                        if (c.getTime().getTime() > new Date().getTime()) {
                            ToastUtil.show(WordUtil.getString(R.string.edit_profile_right_date));
                        } else {
                            String result = DateFormat.format("yyyy-MM-dd", c).toString();
                            callback.onConfirmClick(result);
                            dialog.dismiss();
                        }
                    }
                } else {
                    dialog.dismiss();
                }
            }
        };
        dialog.findViewById(R.id.btn_cancel).setOnClickListener(listener);
        dialog.findViewById(R.id.btn_confirm).setOnClickListener(listener);
        dialog.show();
    }

    /**
     * DatePicker 在暗色弹窗里默认深色数字会看不清；
     * 这里把内部 NumberPicker 的文字/分割线统一成亮色霓虹。
     */
    private static void applyCyberDatePickerStyle(Context context, DatePicker datePicker) {
        if (context == null || datePicker == null) {
            return;
        }
        final int textColor = ContextCompat.getColor(context, R.color.cyber_dialog_text_primary);
        final int dividerColor = ContextCompat.getColor(context, R.color.cyber_dialog_divider);
        try {
            // 尝试按常见层级找到 NumberPicker
            ViewGroup root = (ViewGroup) datePicker.getChildAt(0);
            if (root == null) {
                return;
            }
            applyCyberDatePickerStyleDeep(root, textColor, dividerColor);
        } catch (Exception ignore) {
        }
    }

    private static void applyCyberDatePickerStyleDeep(ViewGroup root, int textColor, int dividerColor) {
        if (root == null) return;
        for (int i = 0; i < root.getChildCount(); i++) {
            View v = root.getChildAt(i);
            if (v instanceof NumberPicker) {
                NumberPicker np = (NumberPicker) v;
                setNumberPickerTextColor(np, textColor);
                setNumberPickerDividerColor(np, dividerColor);
            } else if (v instanceof ViewGroup) {
                applyCyberDatePickerStyleDeep((ViewGroup) v, textColor, dividerColor);
            }
        }
    }

    private static void setNumberPickerTextColor(NumberPicker numberPicker, int color) {
        if (numberPicker == null) return;
        try {
            // 1) EditText（当前选中值）
            for (int i = 0; i < numberPicker.getChildCount(); i++) {
                View child = numberPicker.getChildAt(i);
                if (child instanceof EditText) {
                    ((EditText) child).setTextColor(color);
                    ((EditText) child).setHintTextColor(color);
                }
            }
            // 2) 轮子画笔（反射，兼容更多机型）
            Field selectorWheelPaintField = NumberPicker.class.getDeclaredField("mSelectorWheelPaint");
            selectorWheelPaintField.setAccessible(true);
            Object paintObj = selectorWheelPaintField.get(numberPicker);
            if (paintObj instanceof android.graphics.Paint) {
                ((android.graphics.Paint) paintObj).setColor(color);
            }
            numberPicker.invalidate();
        } catch (Exception ignore) {
        }
    }

    private static void setNumberPickerDividerColor(NumberPicker numberPicker, int color) {
        if (numberPicker == null) return;
        try {
            Field selectionDividerField = NumberPicker.class.getDeclaredField("mSelectionDivider");
            selectionDividerField.setAccessible(true);
            selectionDividerField.set(numberPicker, new ColorDrawable(color));
            numberPicker.invalidate();
        } catch (Exception ignore) {
        }
    }

    public static class Builder {

        private Context mContext;
        private String mTitle;
        private String mContent;
        private String mConfirmString;
        private String mCancelString;
        private boolean mIsHideTitle;
        private int mConfirmColor;
        private int mCancelColor;
        private boolean mCancelable;
        private boolean mBackgroundDimEnabled;//显示区域以外是否使用黑色半透明背景
        private boolean mInput;//是否是输入框的
        private boolean mGravityCenter = true;
        private String mHint;
        private int mInputType;
        private int mLength;
        private SimpleCallback mClickCallback;

        public Builder(Context context) {
            mContext = context;
        }

        public Builder setTitle(String title) {
            mTitle = title;
            return this;
        }

        public Builder setContent(String content) {
            mContent = content;
            return this;
        }

        public Builder setConfrimString(String confirmString) {
            mConfirmString = confirmString;
            return this;
        }

        public Builder setCancelString(String cancelString) {
            mCancelString = cancelString;
            return this;
        }

        public Builder setIsHideTitle(boolean isHideTitle) {
            mIsHideTitle = isHideTitle;
            return this;
        }

        public Builder setConfirmColor(int confirmColor) {
            mConfirmColor = confirmColor;
            return this;
        }

        public Builder setCancelColor(int cancelColor) {
            mCancelColor = cancelColor;
            return this;
        }

        public Builder setCancelable(boolean cancelable) {
            mCancelable = cancelable;
            return this;
        }

        public Builder setBackgroundDimEnabled(boolean backgroundDimEnabled) {
            mBackgroundDimEnabled = backgroundDimEnabled;
            return this;
        }

        public Builder setInput(boolean input) {
            mInput = input;
            return this;
        }

        public Builder setGravityCenter(boolean gravityCenter) {
            mGravityCenter = gravityCenter;
            return this;
        }

        public Builder setHint(String hint) {
            mHint = hint;
            return this;
        }

        public Builder setInputType(int inputType) {
            mInputType = inputType;
            return this;
        }

        public Builder setLength(int length) {
            mLength = length;
            return this;
        }

        public Builder setClickCallback(SimpleCallback clickCallback) {
            mClickCallback = clickCallback;
            return this;
        }

        public Dialog build() {
            final Dialog dialog = new Dialog(mContext, mBackgroundDimEnabled ? R.style.dialog : R.style.dialog2);
            dialog.setContentView(mInput ? R.layout.dialog_input : R.layout.dialog_simple);
            dialog.setCancelable(mCancelable);
            dialog.setCanceledOnTouchOutside(mCancelable);
            TextView titleView = (TextView) dialog.findViewById(R.id.title);
            if (mIsHideTitle) {
                titleView.setVisibility(View.GONE);
            } else {
                if (!TextUtils.isEmpty(mTitle)) {
                    titleView.setText(mTitle);
                }
            }
            final TextView content = (TextView) dialog.findViewById(R.id.content);
            if (!TextUtils.isEmpty(mHint)) {
                content.setHint(mHint);
            }
            if (!TextUtils.isEmpty(mContent)) {
                content.setText(mContent);
                if (!mGravityCenter) {
                    content.setGravity(Gravity.LEFT);
                }
            }
            if (mInputType == INPUT_TYPE_NUMBER) {
                content.setInputType(InputType.TYPE_CLASS_NUMBER);
            } else if (mInputType == INPUT_TYPE_NUMBER_PASSWORD) {
                content.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            } else if (mInputType == INPUT_TYPE_TEXT_PASSWORD) {
                content.setInputType(InputType.TYPE_TEXT_VARIATION_PASSWORD);
            }
            if (mLength > 0 && content instanceof EditText) {
                content.setFilters(new InputFilter[]{new InputFilter.LengthFilter(mLength)});
            }
            TextView btnConfirm = (TextView) dialog.findViewById(R.id.btn_confirm);
            if (!TextUtils.isEmpty(mConfirmString)) {
                btnConfirm.setText(mConfirmString);
            }
            if (mConfirmColor != 0) {
                btnConfirm.setTextColor(mConfirmColor);
            }
            TextView btnCancel = (TextView) dialog.findViewById(R.id.btn_cancel);
            if (!TextUtils.isEmpty(mCancelString)) {
                btnCancel.setText(mCancelString);
            }
            if (mCancelColor != 0) {
                btnCancel.setTextColor(mCancelColor);
            }
            View.OnClickListener listener = new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (v.getId() == R.id.btn_confirm) {
                        if (mClickCallback != null) {
                            if (mInput) {
                                mClickCallback.onConfirmClick(dialog, content.getText().toString());
                            } else {
                                dialog.dismiss();
                                mClickCallback.onConfirmClick(dialog, "");
                            }
                        } else {
                            dialog.dismiss();
                        }
                    } else {
                        dialog.dismiss();
                        if (mClickCallback instanceof SimpleCallback2) {
                            ((SimpleCallback2) mClickCallback).onCancelClick();
                        }
                    }
                }
            };
            btnConfirm.setOnClickListener(listener);
            btnCancel.setOnClickListener(listener);
            return dialog;
        }

    }

    public interface DataPickerCallback {
        void onConfirmClick(String date);
    }

    public interface StringArrayDialogCallback {
        void onItemClick(String text, int tag);
    }

    public interface SimpleCallback {
        void onConfirmClick(Dialog dialog, String content);
    }

    public interface SimpleCallback2 extends SimpleCallback {
        void onCancelClick();
    }

    /**
     * 城市选择
     */
    public static void showCityChooseDialog(Activity activity, ArrayList<Province> list,
                                            String province, String city, String district, AddressPicker.OnAddressPickListener listener) {
        showCityChooseDialogCyber(activity, list, province, city, district, listener);
    }

    private static void showCityChooseDialogCyber(Activity activity,
                                                  ArrayList<Province> list,
                                                  String province,
                                                  String city,
                                                  String district,
                                                  final AddressPicker.OnAddressPickListener listener) {
        if (activity == null || list == null || list.isEmpty()) {
            return;
        }
        if (TextUtils.isEmpty(province)) {
            province = "北京市";
        }
        if (TextUtils.isEmpty(city)) {
            city = "北京市";
        }
        if (TextUtils.isEmpty(district)) {
            district = "东城区";
        }

        final Dialog dialog = new Dialog(activity, R.style.dialog);
        dialog.setContentView(R.layout.dialog_address_picker_cyber);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setWindowAnimations(R.style.bottomToTopAnim);
            WindowManager.LayoutParams params = window.getAttributes();
            params.width = WindowManager.LayoutParams.MATCH_PARENT;
            params.height = WindowManager.LayoutParams.WRAP_CONTENT;
            params.gravity = Gravity.BOTTOM;
            window.setAttributes(params);
        }

        final NumberPicker npProvince = dialog.findViewById(R.id.picker_province);
        final NumberPicker npCity = dialog.findViewById(R.id.picker_city);
        final NumberPicker npDistrict = dialog.findViewById(R.id.picker_district);
        if (npProvince == null || npCity == null || npDistrict == null) {
            dialog.show();
            return;
        }

        // 省份列表
        final String[] provinceNames = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            provinceNames[i] = safeName(list.get(i));
        }
        setupNumberPicker(npProvince, provinceNames);
        setupNumberPicker(npCity, new String[]{""});
        setupNumberPicker(npDistrict, new String[]{""});

        final int[] selectedProvinceIndex = {indexOf(provinceNames, province)};
        if (selectedProvinceIndex[0] < 0) selectedProvinceIndex[0] = 0;
        npProvince.setValue(selectedProvinceIndex[0]);

        // 初始化城市/区县
        refreshCityAndDistrict(list, npCity, npDistrict, selectedProvinceIndex[0], city, district);

        npProvince.setOnValueChangedListener(new NumberPicker.OnValueChangeListener() {
            @Override
            public void onValueChange(NumberPicker picker, int oldVal, int newVal) {
                selectedProvinceIndex[0] = newVal;
                refreshCityAndDistrict(list, npCity, npDistrict, newVal, null, null);
            }
        });

        npCity.setOnValueChangedListener(new NumberPicker.OnValueChangeListener() {
            @Override
            public void onValueChange(NumberPicker picker, int oldVal, int newVal) {
                refreshDistrictOnly(list, npCity, npDistrict, selectedProvinceIndex[0], newVal, null);
            }
        });

        // 统一赛博滚轮样式（亮字+霓虹分割线）
        int textColor = ContextCompat.getColor(activity, R.color.cyber_dialog_text_primary);
        int dividerColor = ContextCompat.getColor(activity, R.color.cyber_dialog_divider);
        setNumberPickerTextColor(npProvince, textColor);
        setNumberPickerTextColor(npCity, textColor);
        setNumberPickerTextColor(npDistrict, textColor);
        setNumberPickerDividerColor(npProvince, dividerColor);
        setNumberPickerDividerColor(npCity, dividerColor);
        setNumberPickerDividerColor(npDistrict, dividerColor);

        View cancel = dialog.findViewById(R.id.btn_cancel);
        View confirm = dialog.findViewById(R.id.btn_confirm);
        if (cancel != null) {
            cancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
        }
        if (confirm != null) {
            confirm.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int pIndex = npProvince.getValue();
                    Province p = safeGetProvince(list, pIndex);
                    City c = safeGetCity(p, npCity.getValue());
                    County d = safeGetCounty(c, npDistrict.getValue());
                    if (listener != null && p != null && c != null && d != null) {
                        listener.onAddressPicked(p, c, d);
                    }
                    dialog.dismiss();
                }
            });
        }
        dialog.show();
    }

    private static void setupNumberPicker(NumberPicker np, String[] values) {
        if (np == null) return;
        np.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);
        np.setWrapSelectorWheel(false);
        if (values == null || values.length == 0) {
            values = new String[]{""};
        }
        np.setMinValue(0);
        np.setMaxValue(values.length - 1);
        np.setDisplayedValues(values);
    }

    private static void refreshCityAndDistrict(ArrayList<Province> provinces,
                                               NumberPicker npCity,
                                               NumberPicker npDistrict,
                                               int provinceIndex,
                                               String preferredCity,
                                               String preferredDistrict) {
        Province p = safeGetProvince(provinces, provinceIndex);
        List<City> cities = p != null ? p.getCities() : null;
        if (cities == null || cities.isEmpty()) {
            setupNumberPicker(npCity, new String[]{""});
            setupNumberPicker(npDistrict, new String[]{""});
            return;
        }
        String[] cityNames = new String[cities.size()];
        for (int i = 0; i < cities.size(); i++) {
            cityNames[i] = safeName(cities.get(i));
        }
        setupNumberPicker(npCity, cityNames);
        int cityIndex = preferredCity != null ? indexOf(cityNames, preferredCity) : 0;
        if (cityIndex < 0) cityIndex = 0;
        npCity.setValue(cityIndex);
        refreshDistrictOnly(provinces, npCity, npDistrict, provinceIndex, cityIndex, preferredDistrict);
    }

    private static void refreshDistrictOnly(ArrayList<Province> provinces,
                                            NumberPicker npCity,
                                            NumberPicker npDistrict,
                                            int provinceIndex,
                                            int cityIndex,
                                            String preferredDistrict) {
        Province p = safeGetProvince(provinces, provinceIndex);
        City c = safeGetCity(p, cityIndex);
        List<County> counties = c != null ? c.getCounties() : null;
        if (counties == null || counties.isEmpty()) {
            setupNumberPicker(npDistrict, new String[]{""});
            npDistrict.setValue(0);
            return;
        }
        String[] districtNames = new String[counties.size()];
        for (int i = 0; i < counties.size(); i++) {
            districtNames[i] = safeName(counties.get(i));
        }
        setupNumberPicker(npDistrict, districtNames);
        int dIndex = preferredDistrict != null ? indexOf(districtNames, preferredDistrict) : 0;
        if (dIndex < 0) dIndex = 0;
        npDistrict.setValue(dIndex);
    }

    private static Province safeGetProvince(ArrayList<Province> list, int index) {
        try {
            if (list == null || list.isEmpty()) return null;
            if (index < 0) index = 0;
            if (index >= list.size()) index = list.size() - 1;
            return list.get(index);
        } catch (Exception e) {
            return null;
        }
    }

    private static City safeGetCity(Province p, int index) {
        try {
            if (p == null) return null;
            List<City> cities = p.getCities();
            if (cities == null || cities.isEmpty()) return null;
            if (index < 0) index = 0;
            if (index >= cities.size()) index = cities.size() - 1;
            return cities.get(index);
        } catch (Exception e) {
            return null;
        }
    }

    private static County safeGetCounty(City c, int index) {
        try {
            if (c == null) return null;
            List<County> counties = c.getCounties();
            if (counties == null || counties.isEmpty()) return null;
            if (index < 0) index = 0;
            if (index >= counties.size()) index = counties.size() - 1;
            return counties.get(index);
        } catch (Exception e) {
            return null;
        }
    }

    private static int indexOf(String[] arr, String target) {
        if (arr == null || target == null) return -1;
        for (int i = 0; i < arr.length; i++) {
            if (target.equals(arr[i])) {
                return i;
            }
        }
        return -1;
    }

    private static String safeName(Object obj) {
        if (obj == null) return "";
        try {
            // Province/City/County 都是 qqtheme entity，常见字段是 name
            if (obj instanceof Province) return ((Province) obj).getName();
            if (obj instanceof City) return ((City) obj).getName();
            if (obj instanceof County) return ((County) obj).getName();
        } catch (Exception ignore) {
        }
        return obj.toString();
    }

}
