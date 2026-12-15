package com.huake.erp.report.vo.resp.sale;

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
 * 销售报价分析表-销售报价单对应销售订单数据响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-12
 */
@Getter
@Setter
@ToString
@ApiModel("销售报价分析表-销售报价单对应销售订单数据响应实体类")
public class BizSalesQuotationSaleOrderRespVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 8429788651748716648L;

    @ApiModelProperty("销售报价单id")
    private Long quotationId;

    @ApiModelProperty("销售订单id")
    private Long saleOrderId;

    /**
     * 销售订单的组织本位币金额，直接取源单快照，不按原币再次换算。
     */
    @ApiModelProperty("销售订单本位币金额")
    private BigDecimal saleOrderTotal;

    @ApiModelProperty("提交时间")
    private Date submitDate;

    @ApiModelProperty("币别")
    private String currencyName;

}
