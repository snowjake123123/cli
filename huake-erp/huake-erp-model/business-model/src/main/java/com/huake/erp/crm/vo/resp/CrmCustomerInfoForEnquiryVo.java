package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * @author jiangzc
 * @since 2024-09-26
 */

@Getter
@Setter
public class CrmCustomerInfoForEnquiryVo {

    @ApiModelProperty(value = "客户id")
    private Long customerId;

    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "所属国家id")
    private Long countryId;

    @ApiModelProperty(value = "国家名称")
    private String countryName;

    @ApiModelProperty(value = "客户来源 (来源辅助资料)")
    private Long customerSource;

    @ApiModelProperty(value = "客户来源")
    private String customerSourceType;

    @ApiModelProperty(value = "客户来源")
    private String customerSourceName;
}
