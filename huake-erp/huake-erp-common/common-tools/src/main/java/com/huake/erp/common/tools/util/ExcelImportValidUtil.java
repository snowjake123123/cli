package com.huake.erp.common.tools.util;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;

/**
 * 导入校验
 *
 * @param <T> 泛型
 * @author wangkai
 * @since 2023-03-21
 */
public abstract class ExcelImportValidUtil<T> {

    /**
     * 长度限制
     */
    protected static final Integer LENGTH_1 = 1;
    /**
     * The constant LENGTH_2.
     */
    protected static final Integer LENGTH_2 = 2;
    /**
     * The constant LENGTH_3.
     */
    protected static final Integer LENGTH_3 = 3;
    /**
     * The constant LENGTH_4.
     */
    protected static final Integer LENGTH_4 = 4;
    /**
     * The constant LENGTH_5.
     */
    protected static final Integer LENGTH_5 = 5;
    /**
     * The constant LENGTH_6.
     */
    protected static final Integer LENGTH_6 = 6;
    /**
     * The constant LENGTH_7.
     */
    protected static final Integer LENGTH_7 = 7;
    /**
     * The constant LENGTH_8.
     */
    protected static final Integer LENGTH_8 = 8;
    /**
     * The constant LENGTH_9.
     */
    protected static final Integer LENGTH_9 = 9;
    /**
     * The constant LENGTH_10.
     */
    protected static final Integer LENGTH_10 = 10;
    /**
     * The constant LENGTH_20.
     */
    protected static final Integer LENGTH_20 = 20;
    /**
     * The constant LENGTH_30.
     */
    protected static final Integer LENGTH_30 = 30;
    /**
     * The constant LENGTH_32.
     */
    protected static final Integer LENGTH_32 = 32;
    /**
     * The constant LENGTH_64.
     */
    protected static final Integer LENGTH_64 = 64;
    /**
     * The constant LENGTH_50.
     */
    protected static final Integer LENGTH_50 = 50;
    /**
     * The constant LENGTH_100.
     */
    protected static final Integer LENGTH_100 = 100;
    protected static final Integer LENGTH_128 = 128;
    /**
     * The constant LENGTH_200.
     */
    protected static final Integer LENGTH_200 = 200;
    /**
     * The constant LENGTH_255.
     */
    protected static final Integer LENGTH_255 = 255;
    protected static final Integer LENGTH_500 = 500;
    public static final Integer LENGTH_3000 = 3000;

    /**
     * 导入数据校验(逐行) - 各业务重写自己的校验方法
     * 该方法在读取时执行，读取一行执行一行
     *
     * @param data 每行数据
     * @return 校验结果 success: true-成功, false-失败, msg: 失败提示信息
     */
    public abstract BaseResult<Object> valid(T data);

    /**
     * 非空校验
     *
     * @param value   参数值
     * @param colName 列名
     * @return 结果 base result
     */
    protected BaseResult<Object> validEmpty(String value, String colName) {
        if (CharSequenceUtil.isEmpty(value)) {
            return BaseResult.ofFailWithArgs(CommonErrorCode.IMPORT_NON_EMPTY_CHECK, colName);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 长度校验
     *
     * @param value   参数值
     * @param colName 列名
     * @param length  长度
     * @return 结果 base result
     */
    protected BaseResult<Object> validLength(String value, String colName, Integer length) {
        if (length == null) {
            return BaseResult.ofSuccess();
        }
        if (CharSequenceUtil.isNotEmpty(value)
                && value.length() > length) {
            return BaseResult.ofFailWithArgs(CommonErrorCode.IMPORT_LENGTH_EXCEEDS_THE_LIMIT, colName, length);
        }
        return BaseResult.ofSuccess();
    }
}
