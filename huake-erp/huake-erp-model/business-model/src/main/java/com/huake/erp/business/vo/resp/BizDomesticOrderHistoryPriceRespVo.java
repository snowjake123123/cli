package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 内销订单历史价查询反参
 *
 * @author jiangzc
 * @since 2023-03-20
 */

@Getter
@Setter
@ToString
@ApiModel("内销订单历史价查询反参")
public class BizDomesticOrderHistoryPriceRespVo {

    @ApiModelProperty(name = "单据编号")
    private String orderCode;

    @ApiModelProperty(name = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty(name = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(name = "数量")
    private Long count;

    @ApiModelProperty(name = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(name = "订单金额")
    private BigDecimal orderAmount;
}
