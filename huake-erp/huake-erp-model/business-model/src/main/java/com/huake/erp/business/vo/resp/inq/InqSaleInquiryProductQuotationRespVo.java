package com.huake.erp.business.vo.resp.inq;

import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 销售询价单报价信息
 *
 * @author heyangyang
 * @since 2026-01-12
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class InqSaleInquiryProductQuotationRespVo extends InqPurInquiryProductQuotation implements Serializable {

    @ApiModelProperty(value = "是否生成下游单据(0：否，1：是) 默认否")
    private Boolean generateDownstream = false;

    @ApiModelProperty(value = "阶梯报价数量")
    private Long ladderQuotationNumber;

    @ApiModelProperty(value = "包装数量")
    private Long packageNumber;

    @ApiModelProperty(value = "历史报价数量")
    private Long historicalQuotationNumber;

    @ApiModelProperty(value = "币别id")
    private Long currencyId;

    @ApiModelProperty(value = "币别名称")
    private String currencyName;

}
