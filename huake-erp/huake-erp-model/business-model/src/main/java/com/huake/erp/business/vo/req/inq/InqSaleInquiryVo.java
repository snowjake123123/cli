package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 询价请求参数
 *
 * @author heyangyang
 * @since 2026-01-13
 */

@Getter
@Setter
@ApiModel("销售询价单询价产品信息")
public class InqSaleInquiryVo implements Serializable {

    @ApiModelProperty(value = "询价单ID")
    private Long inquiryId;

    @ApiModelProperty(value = "询价单产品ID集合")
    private List<Long> inquiryProductIdList;


}
