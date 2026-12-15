package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 库存对账异步构建快照。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Getter
@Setter
@TableName("fms_inventory_reconciliation_build")
public class FmsInventoryReconciliationBuild implements Serializable {
    /**
     * 构建主键及前端使用的 buildId。
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 租户、组织和日期区间摘要。
     */
    private String rangeKey;
    /**
     * 日期、水位和规则版本共同形成的快照摘要。
     */
    private String snapshotKey;
    /**
     * BUILDING 和有效 READY 状态的并发门禁键。
     */
    private String activeBuildKey;
    /**
     * Asia/Shanghai 查询开始日零点。
     */
    private LocalDateTime startTime;
    /**
     * Asia/Shanghai 查询结束日次日零点。
     */
    private LocalDateTime endTimeExclusive;
    /**
     * WMS 首次事实水位的落库时间。
     */
    private LocalDateTime wmsWatermarkRecordedAt;
    /**
     * WMS 首次事实水位的明细 ID。
     */
    private Long wmsWatermarkDetailId;
    /**
     * 首次 WMS 水位内事实明细数。
     */
    private Long wmsBoundedFactCount;
    /**
     * ERP 成本近似水位更新时间。
     */
    private LocalDateTime costWatermarkUpdateTime;
    /**
     * ERP 成本近似水位 ID。
     */
    private Long costWatermarkId;
    /**
     * ERP 主数据近似水位更新时间。
     */
    private LocalDateTime dimensionWatermarkUpdateTime;
    /**
     * ERP 主数据近似水位 ID。
     */
    private Long dimensionWatermarkId;
    /**
     * 数量、成本和分摊规则版本。
     */
    private String ruleVersion;
    /**
     * 构建状态：0 BUILDING，1 READY，2 FAILED，3 EXPIRED。
     */
    private Integer status;
    /**
     * 构建阶段：0 PREPARE，1 WMS_FACT，2 MASTER_DATA，3 COST，4 VALIDATE，5 COMPLETE。
     */
    private Integer buildStage;
    /**
     * 已拉取并写入的 WMS 维度行数。
     */
    private Long processedCount;
    /**
     * READY 结果总行数。
     */
    private Long rowCount;
    /**
     * 最后稳定错误码。
     */
    private String lastErrorCode;
    /**
     * 最后非本地化诊断摘要。
     */
    private String lastErrorMessage;
    /**
     * 构建开始时间。
     */
    private LocalDateTime startedAt;
    /**
     * 构建结束时间。
     */
    private LocalDateTime completedAt;
    /**
     * READY 结果过期或导出续租时间。
     */
    private LocalDateTime expireAt;
    /**
     * 乐观锁版本。
     */
    private Long version;
    /**
     * 删除标志：0 有效，1 删除。
     */
    private Integer deleteFlag;
    /**
     * 创建时间。
     */
    private java.util.Date createTime;
    /**
     * 更新人。
     */
    private Long updateBy;
    /**
     * 创建人。
     */
    private Long createBy;
    /**
     * 更新时间。
     */
    private java.util.Date updateTime;
    /**
     * 组织 ID。
     */
    private Long orgId;
    /**
     * 租户 ID。
     */
    private Long tenantId;
}
