package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 付款单列表源单信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-30
 */
@Getter
@Setter
@ToString
@ApiModel("付款单列表源单信息响应实体类")
public class FmsPaymentRelationBillRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4654128672243301298L;

    @ApiModelProperty("关联订单id（上游订单id）")
    private Long relationId;

    @ApiModelProperty("关联订单编号（上游订单编号）")
    private String relationCode;

    @ApiModelProperty("关联订单源制单人id")
    private Long sourceCreateBy;

    @ApiModelProperty("关联订单源制单人名称")
    private String sourceCreateName;
}
