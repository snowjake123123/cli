package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 企业微信ResignationHandoverUserRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ResignationHandoverUserRespVo {
    @ApiModelProperty("企微内部员工ID")
    private Long internalUserId;

    @ApiModelProperty("企微成员UserID")
    private String wecomUserId;

    @ApiModelProperty("成员姓名")
    private String userName;

    @ApiModelProperty("手工匹配的ERP用户ID")
    private Long sysUserId;

    @ApiModelProperty("ERP账号ID")
    private Long accountId;

    @ApiModelProperty("ERP用户名称")
    private String erpUserName;
}
