package com.yunbao.common.annotation;

import androidx.annotation.IntDef;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * 操作类型
 */
@Retention(RetentionPolicy.SOURCE)
@IntDef({
        OperationType.NO_OPERATION,
        OperationType.OPERATING,
        OperationType.OPERATED,
        OperationType.OPERATION_SUCCEED,
        OperationType.OPERATION_FAILED,
})
public @interface OperationType {

    //无操作
    int NO_OPERATION = 10000;

    //操作中
    int OPERATING = 10001;

    //操作完成
    int OPERATED = 10002;

    //操作成功
    int OPERATION_SUCCEED = 10003;

    //操作失败
    int OPERATION_FAILED = 10004;

}
