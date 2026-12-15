package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

/**
 * 按任务与业务步骤聚合的已提交审计，不装载对象大载荷。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Getter
@Setter
public class InventoryRepairReconcileAudit {
    /**
     * 原任务ID。
     */
    private Long taskId;
    /**
     * 业务步骤，不是任务steps下标。
     */
    private Integer step;
    /**
     * 正目标对象数。
     */
    private long objectCount;
    /**
     * 状态1对象数。
     */
    private long repairedCount;
    /**
     * 状态2对象数。
     */
    private long skippedCount;
    /**
     * 状态3与4对象数。
     */
    private long blockedCount;
    /**
     * 状态4对象数。
     */
    private long failedCount;
    /**
     * 状态6预检差异数。
     */
    private long readyCount;
    /**
     * 非法状态、身份或摘要数。
     */
    private long invalidCount;
    /**
     * 对象历史实际写行合计。
     */
    private long updatedRows;
    /**
     * 当前步骤最大正目标ID，空步骤为0。
     */
    private long maxTargetId;
    /**
     * 有效页摘要数。
     */
    private long pageCount;
    /**
     * 页摘要对象数合计。
     */
    private long summaryObjectCount;
    /**
     * 页摘要阻塞对象数合计。
     */
    private long summaryBlockedCount;
    /**
     * 页摘要失败对象数合计。
     */
    private long summaryFailedCount;
    /**
     * 非大载荷审计字段的CRC求和，用于同次核对证据摘要。
     */
    private String checksumSum;
}
