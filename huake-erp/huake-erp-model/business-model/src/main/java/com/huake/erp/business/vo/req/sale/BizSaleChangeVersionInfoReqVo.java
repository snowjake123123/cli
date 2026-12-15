package com.huake.erp.business.vo.req.sale;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 销售变更单版本信息请求VO（出口/内销通用）
 *
 * @author xiaokang
 * @since 2026-03-11
 */
@Getter
@Setter
@ApiModel("销售变更单版本对比-版本信息请求")
public class BizSaleChangeVersionInfoReqVo implements Serializable {

    @ApiModelProperty("变更单id")
    private Long changeId;

    @ApiModelProperty("销售订单id")
    private Long orderId;

    @ApiModelProperty("订单类型 12-内销订单 13-出口订单")
    private Integer sourceOrderType;

    @ApiModelProperty("变更前的版本")
    private String versionBase;

    @ApiModelProperty("变更后的版本")
    private String versionTarget;
}
