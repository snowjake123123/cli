package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 库存补修模式内的去重阻塞和失败总数。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("库存补修模式内的去重阻塞和失败总数。")
public class InventoryRepairModeStatRespVo {
    /**
     * 子任务累计扫描对象数，用于核对持久化页摘要覆盖范围。
     */
    @ApiModelProperty("模式内子任务扫描对象数")
    private Long scannedObjectCount;

    /**
     * 负targetId页摘要覆盖的对象数。
     */
    @ApiModelProperty("模式内已持久化摘要覆盖对象数")
    private Long summarizedObjectCount;

    /**
     * 缺页摘要、覆盖不一致或问题诊断不完整的子任务数。
     */
    @ApiModelProperty("摘要缺失、覆盖不一致或问题诊断不完整的子任务数")
    private Long incompleteTaskCount;

    /**
     * 模式：0预检，1执行。
     */
    @ApiModelProperty("模式：0预检，1执行。")
    private Integer mode;

    /**
     * 状态3对象数，按租户、组织、类型、阶段、对象ID去重，不累加问题分类。
     */
    @ApiModelProperty("状态3对象数，按租户、组织、类型、阶段、对象ID去重，不累加问题分类。")
    private Long blockedObjectCount;

    /**
     * 状态4对象数，按租户、组织、类型、阶段、对象ID去重。
     */
    @ApiModelProperty("状态4对象数，按租户、组织、类型、阶段、对象ID去重。")
    private Long failedObjectCount;

}
