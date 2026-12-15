package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serializable;
import java.util.List;

/**
 * 新增销售询价单信息
 *
 * @author heyangyang
 * @since 2026-01-10
 */

@Getter
@Setter
@ToString
public class InqSaleInquiryUpsertVo implements Serializable {

    @ApiModelProperty("基础信息")
    @Valid
    private InqSaleInquiryBaseVo base;

    @ApiModelProperty("产品信息")
    private List<InqSaleInquiryProductSpuVo> productList;

    @ApiModelProperty("是否整单询价 true 是 false  否")
    private Boolean wholeInquiry;


}
