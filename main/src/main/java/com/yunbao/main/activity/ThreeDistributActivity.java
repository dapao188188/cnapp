package com.yunbao.main.activity;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.Constants;
import com.yunbao.common.activity.AbsActivity;
import com.yunbao.common.bean.UserBean;
import com.yunbao.common.glide.ImgLoader;
import com.yunbao.common.http.HttpCallback;
import com.yunbao.common.interfaces.PermissionCallback;
import com.yunbao.common.mob.MobShareUtil;
import com.yunbao.common.utils.DpUtil;
import com.yunbao.common.utils.MediaUtil;
import com.yunbao.common.utils.PermissionUtil;
import com.yunbao.common.utils.StringUtil;
import com.yunbao.common.utils.ToastUtil;
import com.yunbao.common.utils.WordUtil;
import com.yunbao.common.utils.DialogUitl;
import com.yunbao.live.dialog.LiveShareDialogFragment;
import com.yunbao.main.R;
import com.yunbao.main.http.MainHttpConsts;
import com.yunbao.main.http.MainHttpUtil;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Created by cxf on 2019/4/29.
 * 三级分销
 */

public class ThreeDistributActivity extends AbsActivity implements View.OnClickListener, LiveShareDialogFragment.ActionListener {

    private ProgressBar mProgressBar;
    private TextView mInviteCode;//邀请码
    private View mContainer;
    private ImageView mQrCode;//二维码
    private File mShareImageFile;//分享图片文件
    private MobShareUtil mMobShareUtil;

    private LinearLayout mCodeCells;
    private ImageView mQrCodeMain;
    private TextView mBtnCopyLink;
    private View mRowSuperior;
    private TextView mTvSuperior;
    private TextView mTvInviteTips;
    private View mRowTotalCommission;
    private TextView mTvTotalCommission;

    private String mInviteHref;
    private boolean mHasSuperior;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_three_distribut;
    }

    @Override
    protected boolean isStatusBarWhite() {
        return true;
    }

    @Override
    protected void main() {
        Intent intent = getIntent();
        setTitle(intent.getStringExtra(Constants.TIP));
        mContainer = findViewById(R.id.share_container);
        ImageView mAppIcon = findViewById(R.id.app_icon);
        TextView mAppName = findViewById(R.id.app_name);
        CommonAppConfig appConfig = CommonAppConfig.getInstance();
        mAppIcon.setImageResource(appConfig.getAppIconRes());
        mAppName.setText(appConfig.getAppName());
        ImageView avatar = findViewById(R.id.avatar);
        TextView name = findViewById(R.id.name);
        TextView idVal = findViewById(R.id.id_val);
        mInviteCode = findViewById(R.id.invite_code);
        mQrCode = findViewById(R.id.qr_code);
        findViewById(R.id.btn_share).setOnClickListener(this);

        mProgressBar = (ProgressBar) findViewById(R.id.progressbar);
        mCodeCells = findViewById(R.id.ll_code_cells);
        mQrCodeMain = findViewById(R.id.qr_code_main);
        mBtnCopyLink = findViewById(R.id.btn_copy_link);
        mRowSuperior = findViewById(R.id.row_superior);
        mTvSuperior = findViewById(R.id.tv_superior);
        mTvInviteTips = findViewById(R.id.tv_invite_tips);
        mRowTotalCommission = findViewById(R.id.row_total_commission);
        mTvTotalCommission = findViewById(R.id.tv_total_commission);
        if (mBtnCopyLink != null) {
            mBtnCopyLink.setOnClickListener(this);
        }
        if (mRowSuperior != null) {
            mRowSuperior.setOnClickListener(this);
        }
        if (mRowTotalCommission != null) {
            mRowTotalCommission.setOnClickListener(this);
        }
        UserBean u = appConfig.getUserBean();
        if (u != null) {
            ImgLoader.displayAvatar(mContext, u.getAvatar(), avatar);
            name.setText(u.getUserNiceName());
            idVal.setText(StringUtil.contact("ID:", u.getId()));
        }

        loadIndexData();
        loadTotalCommission();
    }

    private void loadIndexData() {
        if (mProgressBar != null) {
            mProgressBar.setVisibility(View.VISIBLE);
        }
        MainHttpUtil.getAgentIndexData(new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (mProgressBar != null) {
                    mProgressBar.setVisibility(View.GONE);
                }
                if (code != 0 || info.length == 0) {
                    ToastUtil.show(msg);
                    return;
                }
                JSONObject obj = JSON.parseObject(info[0]);
                String inviteCode = obj.getString("code");
                mInviteHref = obj.getString("href");
                String qr = fixInviteQrUrl(obj.getString("qr"));
                String superior = obj.getString("superior_nickname");
                String has = obj.getString("has_superior");
                mHasSuperior = "1".equals(has);
                String tips = obj.getString("invite_know");
                if (TextUtils.isEmpty(tips)) {
                    // 当前使用的 Agent.getCode 不包含 invite_know，这里给一个本地默认文案兜底
                    tips = WordUtil.getString(R.string.invite_rule_default);
                }

                if (!TextUtils.isEmpty(inviteCode)) {
                    if (mInviteCode != null) {
                        mInviteCode.setText(inviteCode);
                    }
                    renderCodeCells(inviteCode);
                }
                if (!TextUtils.isEmpty(qr)) {
                    if (mQrCode != null) {
                        ImgLoader.display(mContext, qr, mQrCode);
                    }
                    if (mQrCodeMain != null) {
                        ImgLoader.display(mContext, qr, mQrCodeMain);
                    }
                }
                if (mTvSuperior != null) {
                    if (!TextUtils.isEmpty(superior)) {
                        mTvSuperior.setText(superior);
                    } else {
                        mTvSuperior.setText(WordUtil.getString(R.string.invite_go_set));
                    }
                }
                if (mTvInviteTips != null) {
                    mTvInviteTips.setText(tips);
                }
            }

            @Override
            public void onError() {
                if (mProgressBar != null) {
                    mProgressBar.setVisibility(View.GONE);
                }
            }
        });
    }

    /**
     * 后端 Agent.getCode 返回的二维码链接有时会指向 admin 域名，但实际文件在 agent 域名下；
     * 这里做一次兜底域名修正，避免 404 导致二维码不显示。
     */
    private String fixInviteQrUrl(String url) {
        if (TextUtils.isEmpty(url)) return url;
        // 只修正 /upload/qr/ 下的静态二维码
        if (url.contains("://admin.yjg888.com/upload/qr/")) {
            return url.replace("://admin.yjg888.com/upload/qr/", "://agent.yjg888.com/upload/qr/");
        }
        return url;
    }

    private void renderCodeCells(String code) {
        if (mCodeCells == null) return;
        if (TextUtils.isEmpty(code)) return;
        // 等布局有宽度后再计算，避免小屏被裁剪
        if (mCodeCells.getWidth() <= 0) {
            mCodeCells.post(() -> renderCodeCells(code));
            return;
        }
        mCodeCells.removeAllViews();
        int len = code.length();
        int available = mCodeCells.getWidth();
        int desiredSize = DpUtil.dp2px(40);
        int margin = DpUtil.dp2px(8);
        int size = desiredSize;
        if (len > 1) {
            int maxSize = (available - margin * (len - 1)) / len;
            if (maxSize > 0) {
                size = Math.min(desiredSize, maxSize);
            }
        } else {
            size = Math.min(desiredSize, available);
        }
        int minSize = DpUtil.dp2px(26);
        if (size < minSize) {
            size = minSize;
            if (len > 1) {
                int maxMargin = (available - size * len) / (len - 1);
                margin = Math.max(0, Math.min(margin, maxMargin));
            } else {
                margin = 0;
            }
        }
        for (int i = 0; i < len; i++) {
            TextView tv = new TextView(mContext);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            if (i > 0) {
                lp.leftMargin = margin;
            }
            tv.setLayoutParams(lp);
            tv.setBackgroundResource(R.drawable.bg_invite_code_cell);
            tv.setText(String.valueOf(code.charAt(i)));
            tv.setTextColor(getResources().getColor(com.yunbao.common.R.color.cyber_dialog_text_primary));
            tv.setTextSize(16);
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setIncludeFontPadding(false);
            tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
            mCodeCells.addView(tv);
        }
    }

    private void loadTotalCommission() {
        MainHttpUtil.getAgentData(0, new HttpCallback() {
            @Override
            public void onSuccess(int code, String msg, String[] info) {
                if (code != 0 || info == null || info.length == 0) {
                    return;
                }
                JSONObject obj = JSON.parseObject(info[0]);
                // 服务端 getAgentData 返回的是 coin 的原始累计值；明细接口 coin*1000，这里按同口径展示
                double totalCoin = obj.getDoubleValue("total_coin");
                long displayCoin = Math.round(totalCoin * 1000d);
                if (mTvTotalCommission != null) {
                    mTvTotalCommission.setText(String.valueOf(displayCoin));
                }
            }
        });
    }

    public static void forward(Context context, String title, String url) {
        Intent intent = new Intent(context, ThreeDistributActivity.class);
        intent.putExtra(Constants.URL, url);
        intent.putExtra(Constants.TIP, title);
        context.startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        MainHttpUtil.cancel(MainHttpConsts.AGENT_INDEX_DATA);
        super.onDestroy();
    }

    /**
     * 复制到剪贴板
     */
    private void copy(String content) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        ClipData clipData = ClipData.newPlainText("text", content);
        cm.setPrimaryClip(clipData);
        ToastUtil.show(R.string.copy_success);
    }

    /**
     * 生成分享图片
     */
    private void saveBitmapFile() {
        PermissionUtil.request(this, new PermissionCallback() {
                    @Override
                    public void onAllGranted() {
                        if (mContainer == null) {
                            return;
                        }
                        mContainer.setDrawingCacheEnabled(true);
                        Bitmap bitmap = mContainer.getDrawingCache();
                        bitmap = Bitmap.createBitmap(bitmap);
                        mContainer.setDrawingCacheEnabled(false);
                        File dir = new File(CommonAppConfig.IMAGE_PATH);
                        if (!dir.exists()) {
                            dir.mkdirs();
                        }
                        String fileName = StringUtil.generateFileName() + ".png";
                        mShareImageFile = new File(dir, fileName);

                        long currentTimeMillis = SystemClock.uptimeMillis();
                        ContentValues values = new ContentValues();
                        values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                        values.put(MediaStore.MediaColumns.MIME_TYPE, "image/png");
                        values.put(MediaStore.MediaColumns.TITLE, fileName);
                        values.put(MediaStore.MediaColumns.DATE_MODIFIED, currentTimeMillis);
                        values.put(MediaStore.MediaColumns.DATE_ADDED, currentTimeMillis);
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DCIM);
                        } else {
                            values.put(MediaStore.MediaColumns.DATA, CommonAppConfig.IMAGE_DOWNLOAD_PATH + fileName);
                        }
                        ContentResolver contentResolver = CommonAppContext.getInstance().getContentResolver();
                        Uri uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

                        boolean success = false;
                        FileOutputStream fos = null;
                        OutputStream os = null;
                        try {
                            fos = new FileOutputStream(mShareImageFile);
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos);
                            fos.flush();
                            success = true;
                            if (uri != null) {
                                os = contentResolver.openOutputStream(uri);
                                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, os);
                                os.flush();
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        } finally {
                            if (fos != null) {
                                try {
                                    fos.close();
                                } catch (IOException e) {
                                    e.printStackTrace();
                                }
                            }
                            if (os != null) {
                                try {
                                    os.close();
                                } catch (IOException e) {
                                    e.printStackTrace();
                                }
                            }
                        }
                        if (success) {
                            if (!bitmap.isRecycled()) {
                                bitmap.recycle();
                            }
                            LiveShareDialogFragment fragment = new LiveShareDialogFragment();
                            fragment.setNoLink(true);
                            fragment.setActionListener(ThreeDistributActivity.this);
                            fragment.show(getSupportFragmentManager(), "LiveShareDialogFragment");
                        }
                    }
                }, Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE);

    }


    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_share) {
            saveBitmapFile();
        } else if (id == R.id.btn_copy_link) {
            if (!TextUtils.isEmpty(mInviteHref)) {
                copy(mInviteHref);
            } else {
                ToastUtil.show(WordUtil.getString(R.string.please_wait));
            }
        } else if (id == R.id.row_superior) {
            if (mHasSuperior) {
                DialogUitl.showSimpleTipDialog(mContext, WordUtil.getString(R.string.invite_superior_set_hint), true);
                return;
            }
            DialogUitl.showSimpleInputDialog(mContext,
                    WordUtil.getString(R.string.invite_superior_set_title),
                    WordUtil.getString(R.string.invite_superior_set_hint),
                    DialogUitl.INPUT_TYPE_TEXT,
                    12,
                    (dialog, content) -> {
                        if (TextUtils.isEmpty(content)) {
                            ToastUtil.show(WordUtil.getString(R.string.please_wait));
                            return;
                        }
                        dialog.dismiss();
                        MainHttpUtil.setDistribut(content, new HttpCallback() {
                            @Override
                            public void onSuccess(int code, String msg, String[] info) {
                                ToastUtil.show(msg);
                                if (code == 0) {
                                    loadIndexData();
                                }
                            }
                        });
                    });
        } else if (id == R.id.row_total_commission) {
            InviteRewardDetailActivity.forward(mContext);
        }
    }

    @Override
    public void onItemClick(String type) {
        if (mShareImageFile == null || !mShareImageFile.exists()) {
            return;
        }
        if (mMobShareUtil == null) {
            mMobShareUtil = new MobShareUtil();
        }
        File sendFile = new File(CommonAppConfig.DOWNLOAD_PATH + "/" + mShareImageFile.getName());
        if (sendFile.exists() && sendFile.length() > 0) {
            mMobShareUtil.shareImage(mContext, type, sendFile.getAbsolutePath(), null);
        } else {
            sendFile = new File(CommonAppConfig.IMAGE_DOWNLOAD_PATH + "/" + mShareImageFile.getName());
            if (sendFile.exists() && sendFile.length() > 0) {
                mMobShareUtil.shareImage(mContext, type, sendFile.getAbsolutePath(), null);
            } else {
                mMobShareUtil.shareImage(mContext, type, mShareImageFile.getAbsolutePath(), null);
            }
        }
    }
}
