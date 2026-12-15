package com.huake.erp.business.service.wms;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 供应退货提交派发上下文：单据身份与批次行数量快照，在登记事务内固化，
 * 完成事务按快照比对批次行未被修改后 CAS 置执行中并生成退货出库单。
 *
 * @author 杨海生
 * @since 2026-08-22
 */
@Getter
@Setter
public class SupplyReturnSubmitDispatchContext {

    /**
     * 供应退货单 ID。
     */
    private Long billId;

    /**
     * 单据类型：42 采购退货单、43 生产退货单。
     */
    private Integer billType;

    /**
     * 登记时批次行快照：批次行 ID 到本次退货数量的映射，完成事务防草稿被修改的比对基准。
     */
    private Map<Long, BigDecimal> batchQtySnapshot;
}
