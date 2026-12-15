package com.huake.erp.saga;

/**
 * 远程写调用结果分类。
 *
 * @author 杨海生
 * @since 2026-08-18
 */
public enum RemoteStepOutcome {

    /**
     * WMS 明确成功，库存事实已生效。
     */
    SUCCESS,

    /**
     * WMS 返回稳定业务拒绝，未产生有效库存事实。
     */
    REJECTED,

    /**
     * WMS 已进入人工态，或失败状态与有效库存事实冲突，必须停止当前步骤的普通重试。
     */
    REQUIRES_INTERVENTION,

    /**
     * 调用异常且结果未知，保持处理中，由恢复任务按原 operationId 查询或重发。
     */
    PENDING
}
