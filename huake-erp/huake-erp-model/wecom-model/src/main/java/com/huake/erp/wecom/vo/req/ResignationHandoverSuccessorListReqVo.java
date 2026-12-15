package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询企微离职继承接替人请求。
 *
 * @author sunxk
 * @since 2026-08-18
 */
@Data
@ApiModel("查询企微离职继承接替人请求")
public class ResignationHandoverSuccessorListReqVo {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverSuccessorListReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty("企微成员姓名、UserID或已匹配ERP用户姓名")
    private String keyword;
}
