package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 补修任务状态与完成统计。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("库存补修任务状态")
public class InventoryRepairTaskRespVo {
    /**
     * 轻量进度接口返回当前全库阶段的组织子任务；预检和执行分别展示，不与主计数相加。
     */
    @ApiModelProperty("当前阶段各组织子任务实时进度，仅progress接口返回")
    private List<InventoryRepairTaskRespVo> stageTasks;

    /**
     * 原整轮是否已请求停止领取新页；停止进度和可信关闭状态通过reconcile核验。
     */
    @ApiModelProperty("原整轮是否已请求停止领取新页；不代表closed=true")
    private Boolean stopRequested;

    /**
     * 子任务scope.steps中的实际步骤；仅轻量进度的子任务项返回。
     */
    @ApiModelProperty("当前子任务实际步骤")
    private Integer step;

    /**
     * 全库完成且所有子任务页摘要覆盖已扫描对象时为true；未提交页、待核对或旧记录为false。
     */
    @ApiModelProperty("分类诊断是否完整；false表示仍有未检查阶段、未提交页或历史诊断不足")
    private Boolean diagnosticsComplete;

    /**
     * 全库子任务问题分类统计；模式与状态分别汇总，分类之间不能相加作为阻塞总数。
     */
    @ApiModelProperty("按预检/执行、类型、阶段、状态、问题分类统计的去重对象数")
    private List<InventoryRepairReasonStatRespVo> reasonStats;

    /**
     * 失败或待核对的原子任务；不将未提交页伪计为已扫描、阻塞或失败对象。
     */
    @ApiModelProperty("失败或待核对子任务及原阶段、游标、原因码")
    private List<InventoryRepairPendingTaskRespVo> pendingTasks;

    /**
     * 预检模式状态3的去重对象数，不包含失败，也不按多问题重复累计。
     */
    @ApiModelProperty("预检阻塞去重对象数，仅状态3")
    private Long previewBlockedObjectCount;

    /**
     * 执行模式状态3的去重对象数。
     */
    @ApiModelProperty("执行阻塞去重对象数，仅状态3")
    private Long executionBlockedObjectCount;

    /**
     * 预检模式状态4的去重失败对象数。
     */
    @ApiModelProperty("预检失败去重对象数，仅状态4")
    private Long previewFailedObjectCount;

    /**
     * 执行模式状态4的去重失败对象数。
     */
    @ApiModelProperty("执行失败去重对象数，仅状态4")
    private Long executionFailedObjectCount;

    /**
     * 主键。
     */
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

    /**
     * 本次执行是否已结束；待核对不是修复成功。
     */
    private Boolean finished;

}
