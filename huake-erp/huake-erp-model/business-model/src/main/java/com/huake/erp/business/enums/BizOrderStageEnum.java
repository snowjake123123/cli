package com.huake.erp.business.enums;

import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单阶段状态枚举
 *
 * @author xiaokang
 * @since 2025-01-20
 */
@Getter
@AllArgsConstructor
public enum BizOrderStageEnum {
    UN_COMPLETED(1, "下单中", "BizOrderStageEnum.UN_COMPLETED"),
    EXECUTE(2, "订单执行中", "BizOrderStageEnum.EXECUTE"),
    FLOW_APPROVAL(3, "审批通过", "BizOrderStageEnum.FLOW_APPROVAL"),
    COMPLETED(4, "订单完成", "BizOrderStageEnum.COMPLETED"),
    CLOSED(5, "订单关闭", "BizOrderStageEnum.CLOSED"),
    CANCELLED(6, "订单作废", "BizOrderStageEnum.CANCELLED"),
    DELETED(7, "订单删除", "BizOrderStageEnum.DELETED"),
    CHANGE(8, "订单变更", "BizOrderStageEnum.CHANGE");


    private final Integer stageStatus;

    private final String statusName;
    private final String i18nKey;

    public static BizOrderStageEnum convert(BizOrderStatusEnum statusEnum) {
        return switch (statusEnum) {
            case UN_COMPLETED -> UN_COMPLETED;
            case COMPLETED -> COMPLETED;
            case CLOSED -> CLOSED;
            case CANCELLED -> CANCELLED;
            default -> EXECUTE;
        };
    }


    public static BizOrderStageEnum convert(BizOrderOperateTypeEnum operateTypeEnum) {
        return switch (operateTypeEnum) {
            case GENERATED, INSERT, UPDATE, REVOKE, START_APPROVAL, APPROVAL_REJECT -> UN_COMPLETED;
            case APPROVAL_AGREE -> FLOW_APPROVAL;
            case SUBMIT, QUOTATION, REJECT_CANCEL, REJECT_CLOSE, REVOKE_CLOSE, REVOKE_CANCEL -> EXECUTE;
            case COMPLETE_ORDER -> COMPLETED;
            case TO_CLOSE, CLOSED -> CLOSED;
            case TO_CANCEL, CANCEL -> CANCELLED;
            case DELETE -> DELETED;
            case CHANGE, MERGE -> CHANGE;
        };
    }


}
