package com.huake.erp.business.vo.req.inq;


import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 推荐产品询价服务类
 *
 * @author heyangyang
 * @since 2026-01-23
 */

@Getter
@Setter
public class InqSaleInquiryRecommendVo implements Serializable {

    @ApiModelProperty(value = "询价单ID")
    private Long inquiryId;

    @ApiModelProperty(value = "推荐产品单个处理")
    private Long recommendProductId;


}
