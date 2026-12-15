package com.huake.erp.business.service.wms.model;

import com.huake.erp.business.vo.req.supply.BizSupplyPlanEditVo;
import lombok.Getter;
import lombok.Setter;

/** 供货计划提交时冻结的身份、版本与提交数据，供库存成功后的本地步骤重放。 */
@Getter
@Setter
public class SupplyPlanSubmitContext {
    private Long planId;
    private Long sourceOrderId;
    private Long orgId;
    private Long pvId;
    private BizSupplyPlanEditVo submission;
}
