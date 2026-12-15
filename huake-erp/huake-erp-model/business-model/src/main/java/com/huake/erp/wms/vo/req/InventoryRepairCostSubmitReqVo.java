package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

/**
 * 基于已完成库存轮提交独立成本补修的请求。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Getter
@Setter
@ApiModel("独立成本补修提交请求")
public class InventoryRepairCostSubmitReqVo {

    /**
     * 已完成且没有失败或未知页的来源库存补修主任务ID。
     */
    @NotNull
    @Positive
    @ApiModelProperty(value = "来源库存补修主任务ID；必须完成且无失败或未知页，重复提交复用原成本轮", required = true)
    private Long sourceRootId;
}
