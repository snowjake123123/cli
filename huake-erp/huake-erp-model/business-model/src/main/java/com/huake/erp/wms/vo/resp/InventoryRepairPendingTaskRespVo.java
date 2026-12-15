package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 全库补修中失败或待核对的原子任务，独立于已提交对象分类计数。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("库存补修待处理子任务")
public class InventoryRepairPendingTaskRespVo {
    /**
     * 子任务ID。
     */
    @ApiModelProperty("子任务ID")
    private Long taskId;

    /**
     * 子任务所属租户。
     */
    @ApiModelProperty("子任务所属租户")
    private Long tenantId;

    /**
     * 子任务所属组织。
     */
    @ApiModelProperty("子任务所属组织")
    private Long orgId;

    /**
     * 补修类型。
     */
    @ApiModelProperty("补修类型")
    private Integer repairType;

    /**
     * 模式：0预检，1执行。
     */
    @ApiModelProperty("模式：0预检，1执行")
    private Integer mode;

    /**
     * 当前实际补修阶段，从原scope.steps解析。
     */
    @ApiModelProperty("当前实际补修阶段，从原scope.steps解析")
    private Integer step;

    /**
     * 原页起始游标，未确认页不计入已提交对象数。
     */
    @ApiModelProperty("原页起始游标，未确认页不计入已提交对象数")
    private Long cursorId;

    /**
     * 任务状态：4失败，5待核对。
     */
    @ApiModelProperty("任务状态：4失败，5待核对")
    private Integer status;

    /**
     * 持久化的原错误码，不能据此认定对象已检查。
     */
    @ApiModelProperty("持久化的原错误码，不能据此认定对象已检查")
    private String errorCode;

}
