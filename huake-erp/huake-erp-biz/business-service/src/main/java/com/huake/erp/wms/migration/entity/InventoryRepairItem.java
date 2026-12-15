package com.huake.erp.wms.migration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 库存补修逐对象审计。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
@Setter
@TableName("wms_inventory_repair_item")
public class InventoryRepairItem {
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
     * 任务 ID。
     */
    private Long taskId;

    /**
     * 正数为业务步骤；0为整轮管理事件；负数为原页核对管理空间：-(currentStep + 1)。
     */
    private Integer step;

    /**
     * 正数为修数对象；负数为 -(原页游标 + 1)，结合步骤空间区分页摘要与核对管理事件。
     */
    private Long targetId;

    /**
     * 结果：0 页摘要或管理事件，1 修正，2 正确跳过，3 阻塞，4 失败，5 待核对，6 预检差异。
     */
    private Integer status;

    /**
     * 修正前证据 JSON。
     */
    private String beforePayload;

    /**
     * 期望与验后 JSON。
     */
    private String afterPayload;

    /**
     * 证据摘要。
     */
    private String evidenceDigest;

    /**
     * 原因码。
     */
    private String reasonCode;

    /**
     * 实际更新行数。
     */
    private Integer updatedRows;

}
