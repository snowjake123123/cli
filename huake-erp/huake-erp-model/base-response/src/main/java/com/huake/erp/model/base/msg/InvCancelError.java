package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 库存锁定作废相关错误码集合82000-84999
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/invcancelerror.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/invcancelerror_en.properties
 *
 * @author kimi
 * @since 2024-11-12
 **/
public interface InvCancelError extends BaseErrorCode {

    ErrorCodeModel INVENTORY_AVL_COUNT_LOCK_ERROR = new ErrorCodeModel(82000, "可用库存数量不足，锁定失败");
    ErrorCodeModel INVENTORY_LOCK_COUNT_CANCEL_ERROR = new ErrorCodeModel(82001, "锁定库存数量不足，解锁失败");
    ErrorCodeModel INVENTORY_AVL_COUNT_RUSH_BACK_ERROR = new ErrorCodeModel(82002, "可用库存数量不足， 冲回失败");
    ErrorCodeModel INVENTORY_USED_RUSH_BACK_ERROR = new ErrorCodeModel(82003, "该库存已被引用或出库，不可冲回！");
    ErrorCodeModel INVENTORY_EXIST_INVALID_ERROR = new ErrorCodeModel(82004, "存在已作废库存，请检查!");
}
