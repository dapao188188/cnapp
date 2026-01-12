package com.yunbao.common.upload;

import java.util.List;

/**
 * 上传失败兜底策略：
 * - 用于 getUploadInfo 异常/未识别云类型时，保证 startUpload 一定会回调，避免上层逻辑卡死
 */
public class UploadFailImpl implements UploadStrategy {

    private final String mReason;

    public UploadFailImpl(String reason) {
        mReason = reason;
    }

    public String getReason() {
        return mReason;
    }

    @Override
    public void upload(List<UploadBean> list, boolean needCompress, UploadCallback callback) {
        if (callback != null) {
            callback.onFinish(list, false);
        }
    }

    @Override
    public void cancelUpload() {
        // no-op
    }
}


