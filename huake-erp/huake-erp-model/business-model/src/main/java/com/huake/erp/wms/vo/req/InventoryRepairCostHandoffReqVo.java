package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import javax.validation.constraints.Size;

/**
 * 将尚未领取的成本阶段从原库存补修轮移交独立成本任务的请求。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Getter
@Setter
@ApiModel("库存补修成本阶段移交请求")
public class InventoryRepairCostHandoffReqVo {

    /**
     * 原库存补修主任务ID，不接受子任务ID。
     */
    @NotNull
    @Positive
    @ApiModelProperty(value = "原库存补修主任务ID；仅移交尚未生成子任务的成本阶段", required = true)
    private Long sourceRootId;

    /**
     * 本次授权移交的业务原因。
     */
    @NotBlank
    @Size(max = 500)
    @ApiModelProperty(value = "移交原因，不可空白，最多500字符", required = true)
    private String reason;
}
