package com.huake.erp.wms.migration.entity;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 库存补修持久化任务，不参与迁移批次状态机。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
@Setter
@TableName("wms_inventory_repair_task")
public class InventoryRepairTask {
    /**
     * 仅本次读取经真实管理证书校验的旧根成本移交标志，不入表、不进入原任务摘要。
     */
    @TableField(exist = false)
    @JSONField(serialize = false, deserialize = false)
    private boolean costHandoffValidated;

    /**
     * 主键。
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 租户。
     */
    private Long tenantId;

    /**
     * 组织。
     */
    private Long orgId;

    /**
     * 创建人。
     */
    private Long createBy;

    /**
     * 更新人。
     */
    private Long updateBy;

    /**
     * 创建时间。
     */
    private LocalDateTime createTime;

    /**
     * 更新时间。
     */
    private LocalDateTime updateTime;

    /**
     * 删除标志：0 有效，1 删除。
     */
    private Integer deleteFlag;

    /**
     * 补修类型：0 全库主任务，1 退货，2 调拨，3 拣货，4 货权，5 电商，6 专项成本，7 历史证据，8 来源批次。
     */
    private Integer repairType;

    /**
     * 模式：0 预检，1 执行。
     */
    private Integer mode;

    /**
     * 请求幂等键。
     */
    private String requestKey;

    /**
     * 不可变请求摘要。
     */
    private String requestDigest;

    /**
     * 规范化请求 JSON。
     */
    private String scopePayload;

    /**
     * 预检任务 ID。
     */
    private Long precheckTaskId;

    /**
     * 任务状态：0 排队，1 执行，2 全通过，3 部分通过，4 失败，5 待核对。
     */
    private Integer status;

    /**
     * 子任务 steps 下标；全库主任务为自动补修阶段下标。
     */
    private Integer currentStep;

    /**
     * 子任务为当前阶段已处理 ID；全库主任务为范围快照下标。
     */
    private Long cursorId;

    /**
     * 扫描数。
     */
    private Long scannedCount;

    /**
     * 实际修正数。
     */
    private Long repairedCount;

    /**
     * 正确跳过数。
     */
    private Long skippedCount;

    /**
     * 阻塞数。
     */
    private Long blockedCount;

    /**
     * 最近心跳。
     */
    private LocalDateTime heartbeatAt;

    /**
     * 开始时间。
     */
    private LocalDateTime startedAt;

    /**
     * 结束时间。
     */
    private LocalDateTime finishedAt;

    /**
     * 任务结束原因码。
     */
    private String errorCode;

}
