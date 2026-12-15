package com.huake.erp.business.service.wms;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 采购提交派发完成上下文，在准备事务内固化，补偿任务只读取不重算。
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Getter
@Setter
public class PurchaseDispatchContext {

    /**
     * 采购母单 ID。
     */
    private Long masterOrderId;

    /**
     * 实际采购子单 ID 列表，完成事务按该冻结列表逐单生成入库单。
     */
    private List<Long> childOrderIds;
}
