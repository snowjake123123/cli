package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 库存对账构建状态请求。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Getter
@Setter
@ApiModel("库存对账构建状态请求")
public class FmsInventoryReconciliationBuildStatusReqVo implements Serializable {
    /**
     * 库存对账构建 ID。
     */
    @ApiModelProperty(value = "构建 ID", required = true)
    private Long buildId;
}
