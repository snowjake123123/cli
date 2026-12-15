package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 销售询价单生成下游单据关联关系触发操作
 *
 * @author heyangyang
 * @since 2026-01-16
 */

@Getter
@Setter
public class InqSaleInquiryRelationInsertVo implements Serializable {

    @ApiModelProperty(value = "询价单ID")
    private Long inquiryId;

    @ApiModelProperty(value = "下游单据类型")
    private Integer billType;

    @ApiModelProperty(value = "下游单据ID")
    private Long billId;

    @ApiModelProperty(value = "询价结果信息列表")
    private List<Long> inquiryProductQuotationIdList;

}
