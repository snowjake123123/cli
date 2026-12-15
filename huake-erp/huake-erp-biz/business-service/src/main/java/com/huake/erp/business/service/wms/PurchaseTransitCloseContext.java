package com.huake.erp.business.service.wms;

import lombok.Data;

/**
 * 采购取消审核在途关闭 Saga 冻结上下文。
 *
 * <p>母单 ID 与操作人取准备事务时刻的快照；完成处理器在 Saga 派发线程执行，
 * 不能依赖请求线程的安全上下文。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Data
public class PurchaseTransitCloseContext {

    /**
     * 采购母单 ID。
     */
    private Long masterOrderId;

    /**
     * 发起取消审核的操作人 ID。
     */
    private Long operateUserId;
}
