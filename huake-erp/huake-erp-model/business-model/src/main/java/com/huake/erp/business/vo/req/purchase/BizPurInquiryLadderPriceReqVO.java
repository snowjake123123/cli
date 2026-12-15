package com.huake.erp.business.vo.req.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购询价单产品sku阶梯报价查询参数
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-07-15
 */
@Getter
@Setter
@ToString
@ApiModel("采购询价单产品sku阶梯报价查询参数")
public class BizPurInquiryLadderPriceReqVO implements Serializable {
    @Serial
    private static final long serialVersionUID = -3105100991906705322L;

    @ApiModelProperty("采购询价单id")
    private Long purInquiryId;

    @ApiModelProperty("产品id")
    private Long skuPdId;

}
