package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 销售订单统计表客户响应VO
 *
 * @author kimi
 * @since 2023-12-06
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "BizCrmRespVo", description = "销售订单统计表客户响应VO")
public class BizCrmRespVo implements Serializable {
    @ApiModelProperty("制单人id")
    private Long createBy;

    @ApiModelProperty("所属部门id")
    private Long deptId;

    @ApiModelProperty("客户id")
    private Long customerId;
}
