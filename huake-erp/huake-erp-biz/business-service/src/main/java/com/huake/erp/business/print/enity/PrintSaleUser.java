package com.huake.erp.business.print.enity;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 销售制单人
 *
 * @author kimi
 * @since 2024-10-28
 **/
@Data
public class PrintSaleUser {
    @ApiModelProperty("销售制单人英文名")
    private String saleUserEnName;

    @ApiModelProperty("销售制单人中文名")
    private String saleUserCnName;

    @ApiModelProperty("销售制单人电话")
    private String saleUserPhone;

    @ApiModelProperty("销售制单人邮箱")
    private String saleUserEmail;

    @ApiModelProperty("销售制单人专用邮箱")
    private String majorEmail;

    @ApiModelProperty("销售制单人工作邮箱")
    private String workEmail;

    @ApiModelProperty("销售制单人团队邮箱")
    private String teamEmail;

    @ApiModelProperty("销售制单人个人邮箱")
    private String personalEmail;
}
