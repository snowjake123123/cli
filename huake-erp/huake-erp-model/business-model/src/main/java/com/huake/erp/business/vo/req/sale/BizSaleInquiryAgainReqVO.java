package com.huake.erp.business.vo.req.sale;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 销售询价单产品重新询价入参
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-07-14
 */
@Getter
@Setter
@ToString
@ApiModel("销售询价单产品重新询价入参")
public class BizSaleInquiryAgainReqVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 2856205847550466976L;

    @NotNull(message = "{NotNull.BizSaleInquiryAgainReqVO.saleInquiryId}")
    @ApiModelProperty("销售询价单ID")
    private Long saleInquiryId;

    @NotNull(message = "{NotNull.BizSaleInquiryAgainReqVO.saleInquiryProductIds}")
    @ApiModelProperty("销售询价单产品ID集合")
    private List<Long> saleInquiryProductIds;

}
