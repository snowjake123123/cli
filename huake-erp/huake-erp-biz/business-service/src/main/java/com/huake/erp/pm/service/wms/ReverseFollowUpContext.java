package com.huake.erp.pm.service.wms;

import lombok.Getter;
import lombok.Setter;

/**
 * 逆向 Saga 收尾再检查上下文，在作废事务内随冲销/撤拣 Saga 一并固化，
 * 供收尾步骤还原再检查目标；重试不重新读取可变单据。
 *
 * @author 杨海生
 * @since 2026-10-14
 */
@Getter
@Setter
public class ReverseFollowUpContext {

    /**
     * 生产订单 ID（再检查其取消分配/释放占用登记）。
     */
    private Long productionOrderId;

    /**
     * 委外订单 ID（再检查其拣配撤拣或取消分配/释放占用登记）。
     */
    private Long outsourcingOrderId;
}
