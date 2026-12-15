package com.huake.erp.business.enums;

import com.huake.erp.log.enums.FieldChangeActionType;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 电商订单操作日志动作枚举
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@AllArgsConstructor
public enum BizEcommerceOrderLogActionEnum {

    /**
     * 新增单据
     */
    CREATE("action.BizEcommerceOrder.create", FieldChangeActionType.CREATE),

    /**
     * 修改单据
     */
    UPDATE("action.BizEcommerceOrder.update", FieldChangeActionType.UPDATE),

    /**
     * 发起审核
     */
    START_APPROVAL("action.BizEcommerceOrder.startApproval", FieldChangeActionType.APPROVE),

    /**
     * 提交单据
     */
    SUBMIT("action.BizEcommerceOrder.submit", FieldChangeActionType.SUBMIT),

    /**
     * 撤回审核
     */
    REVOKE_APPROVAL("action.BizEcommerceOrder.revokeApproval", FieldChangeActionType.CANCEL),

    /**
     * 变更协作人
     */
    CHANGE_COORDINATOR("action.BizEcommerceOrder.changeCoordinator", FieldChangeActionType.UPDATE),

    /**
     * 新增内部备注
     */
    ADD_INTERNAL_REMARK("action.BizEcommerceOrder.addInternalRemark", FieldChangeActionType.UPDATE),

    /**
     * 删除单据
     */
    DELETE("action.BizEcommerceOrder.delete", FieldChangeActionType.DELETE),

    /**
     * 删除产品行
     */
    DELETE_PRODUCT_LINE("action.BizEcommerceOrder.deleteProductLine", FieldChangeActionType.DELETE);

    /**
     * 操作标题国际化key
     */
    private final String actionTitle;

    /**
     * 操作类型
     */
    private final FieldChangeActionType actionType;
}
