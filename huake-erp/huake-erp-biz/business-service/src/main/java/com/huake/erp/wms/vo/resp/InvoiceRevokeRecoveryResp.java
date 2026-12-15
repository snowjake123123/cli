package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 在线作废恢复的分阶段快照，不将ERP已作废状态当作全链路完成。
 *
 * @author kimi0614
 * @since 2026-10-18
 */
@Getter
@Setter
@ApiModel("出运计划作废恢复进度")
public class InvoiceRevokeRecoveryResp {

    /**
     * 当前查询的SagaID。
     */
    @ApiModelProperty("当前SagaID")
    private Long sagaId;

    /**
     * 原实例状态。
     */
    @ApiModelProperty("实例状态")
    private Integer sagaStatus;

    /**
     * 动作40步骤状态。
     */
    @ApiModelProperty("库存步骤状态")
    private Integer inventoryStatus;

    /**
     * 在线成本冲销步骤状态。
     */
    @ApiModelProperty("成本步骤状态")
    private Integer costStatus;

    /**
     * 收尾步骤状态。
     */
    @ApiModelProperty("收尾步骤状态")
    private Integer finishStatus;

    /**
     * 本实例库存、成本和收尾均成功后才为true，不代表全部上下游已完成。
     */
    @ApiModelProperty("本作废Saga是否完成")
    private Boolean completed;

    /**
     * 是否满足零事实重建的初步条件，提交时再次锁定复核。
     */
    @ApiModelProperty("是否满足重建初步条件")
    private Boolean rebuildAllowed;

    /**
     * 重建后的实例ID，调用方应继续查询该实例。
     */
    @ApiModelProperty("重建后的实例ID")
    private Long replacementSagaId;
}
