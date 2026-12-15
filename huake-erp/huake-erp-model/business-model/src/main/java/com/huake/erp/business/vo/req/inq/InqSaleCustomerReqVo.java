package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 销售询价单客户信息调整
 *
 * @author heyangyang
 * @since 2026-08-10
 */

@Getter
@Setter
@ToString
public class InqSaleCustomerReqVo implements Serializable {

    @ApiModelProperty("销售询价单主键id")
    private Long inquiryId;

    @ApiModelProperty("客户主键id")
    private Long customerId;

    @ApiModelProperty("归属客户id")
    private Long originalCustomerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("成交状态")
    private String dealStatus;

    @ApiModelProperty("所属国家id")
    private Integer countryId;

    @ApiModelProperty("所属国家名称")
    private String countryName;

}
