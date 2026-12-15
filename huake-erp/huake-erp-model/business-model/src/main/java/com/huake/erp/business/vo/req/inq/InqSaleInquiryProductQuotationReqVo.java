package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 报价信息
 *
 * @author heyangyang
 * @since 2026-05-13
 */

@Getter
@Setter
@ToString
@ApiModel(value = "InqSaleInquiryProductQuotationReqVo", description = "销售询价产品报价请求VO")
public class InqSaleInquiryProductQuotationReqVo implements Serializable {

    /**
     * 当前报价行主键，只能属于声明的普通卡或推荐卡。
     */
    @ApiModelProperty("报价行主键")
    private Long id;

    /**
     * 销售成交单价；其余采购报价字段不可由销售整单请求写入。
     */
    @ApiModelProperty("销售成交单价")
    private BigDecimal unitPrice;

}
