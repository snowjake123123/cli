package com.huake.erp.business.vo.req.purchase;

import com.huake.erp.business.entity.purchase.BizPurInquirySkuLadderPrice;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 采购询价阶梯报价保存参数
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-07-15
 */
@Setter
@Getter
@ToString
@ApiModel("采购询价阶梯报价保存参数")
public class BizPurInquiryLadderPriceVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 990191226253532540L;

    @ApiModelProperty("产品skuID")
    private Long skuPdId;

    @ApiModelProperty("采购询价单ID")
    private Long purInquiryId;

    @ApiModelProperty("是否同步至产品档案")
    private Boolean isSync;

    @ApiModelProperty("指导价")
    private List<BizPurInquirySkuLadderPrice> priceList;

}
