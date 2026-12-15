package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 采购订单产品历史价列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-23
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单产品历史价列表响应实体类")
public class BizPurchaseProductHistoryRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -8732024153571266983L;

    @ApiModelProperty("产品id")
    private Long pdId;
    private Long skuPdId;

    @ApiModelProperty("单据id")
    private Long orderId;

    @ApiModelProperty("单据编号")
    private String orderCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("采购数量")
    private BigDecimal purchaseNum;

    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("订单金额")
    private BigDecimal orderPrice;

    @ApiModelProperty("币别名称")
    private String currencyName;


}
