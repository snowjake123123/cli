package com.huake.erp.fms.enums;


import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 提交状态
 *
 * @author heyangyang
 * @version 1.0
 * @since 2023-06-06
 */
@Getter
public enum FmsSubmitEnum {

    MISSING_SETTLEMENT_ACCOUNT(0, "结算账户不能为空", FmsErrorCode.SETTLEMENT_ACCOUNT_CANNOT_BE_BLANK),
    FOREIGN_EXCHANGE_SETTLEMENT_FEE(1, "结汇手续费不能为空", FmsErrorCode.EXCHANGE_SETTLEMENT_FEE_CANNOT_BE_BLANK),
    FOREIGN_EXCHANGE_SETTLEMENT_RATE(2, "结汇汇率不能为空", FmsErrorCode.EXCHANGE_SETTLEMENT_RATE_CANNOT_BE_BLANK),
    PAID_IN_AMOUNT(3, "实收金额不能为空", FmsErrorCode.RECEIVED_AMOUNT_CANNOT_BE_BLANK),
    PAID_IN_AMOUNT_NOT_SATISFIED(4, "实收金额不满足", FmsErrorCode.RECEIVED_AMOUNT_IS_NOT_SUFFICIENT),
    SUBMIT(5, "可以提交", FmsErrorCode.IT_CAN_BE_SUBMITTED);


    /**
     * 获取信息
     *
     * @param value 类型
     * @return 错误信息
     */
    public static ErrorCodeModel getDesc(Integer value) {
        ErrorCodeModel result = FmsErrorCode.DATA_ERROR;
        ErrorCodeModel errorCodeModel = FMS_SUBMIT_ENUM_VALUE_MAP.get(value);
        if (Objects.isNull(errorCodeModel)) {
            return result;
        }

        if (FmsSubmitEnum.SUBMIT.getErrorCodeModel().equals(errorCodeModel)) {
            errorCodeModel = null;
        }
        return errorCodeModel;
    }

    private final Integer value;

    private final String desc;

    private final ErrorCodeModel errorCodeModel;

    FmsSubmitEnum(Integer value, String desc, ErrorCodeModel errorCodeModel) {
        this.value = value;
        this.desc = desc;
        this.errorCodeModel = errorCodeModel;
    }

    private static final Map<Integer, ErrorCodeModel> FMS_SUBMIT_ENUM_VALUE_MAP =
            Arrays.stream(FmsSubmitEnum.values()).collect(Collectors.toMap(
                    FmsSubmitEnum::getValue, FmsSubmitEnum::getErrorCodeModel
            ));

}
