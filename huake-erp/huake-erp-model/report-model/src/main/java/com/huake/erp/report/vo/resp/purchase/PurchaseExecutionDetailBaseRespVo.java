package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购订单执行分析报表数据响应实体类(顶部订单总统计)
 *
 * @author lw
 * @version 1.0
 * @since 2025-04-08
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单执行分析报表数据响应实体类(顶部订单总统计)")
public class PurchaseExecutionDetailBaseRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1225379428568257L;

    @ApiModelProperty("制单人ID")
    private Long createBy;

    @ApiModelProperty("制单人名称")
    private String createName;

    @ApiModelProperty("所属部门")
    private String deptName;
}
