package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 企微客户主关联ERP客户档案信息。
 *
 * @author sunxk
 * @since 2026-08-13
 */
@Data
public class WecomPrimaryAssociatedCustomerRespVo {

    @ApiModelProperty("客户ID")
    private Long customerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户状态：0常规、1公海、2静默、3黑名单")
    private Integer customerLocation;

    @ApiModelProperty("成交状态")
    private String dealStatus;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("客户简称")
    private String customerShortName;

    @ApiModelProperty("分管人姓名")
    private String managerNameStr;

    @ApiModelProperty("所属部门")
    private String department;

    @ApiModelProperty("国家")
    private String countryCnName;
}
