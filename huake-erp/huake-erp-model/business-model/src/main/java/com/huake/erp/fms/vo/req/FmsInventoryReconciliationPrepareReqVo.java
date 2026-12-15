package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 库存对账构建请求。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Getter
@Setter
@ApiModel("库存对账构建请求")
public class FmsInventoryReconciliationPrepareReqVo implements Serializable {
    /**
     * Asia/Shanghai 查询开始日期。
     */
    @ApiModelProperty(value = "开始日期", required = true)
    private LocalDate startTime;
    /**
     * Asia/Shanghai 查询结束日期。
     */
    @ApiModelProperty(value = "结束日期", required = true)
    private LocalDate endTime;
}
