package com.huake.erp.business.vo.req.purchase;


import com.huake.erp.business.entity.purchase.BizPurInquiryProductSpu;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 采购询价单报价入参
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-07-14
 */
@Getter
@Setter
@ToString
@ApiModel("采购询价单报价入参")
public class BizPurInquiryQuotedReqVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 6428953041849038501L;

    @ApiModelProperty("报价产品集合")
    private List<BizPurInquiryProductSpu> quotedProducts;

    @ApiModelProperty("删除的sku集合")
    private List<Long> deleteSkuIds;

}
