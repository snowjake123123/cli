package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询 ERP 组织企微绑定详情请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class OrgBindDetailReqVo {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.OrgBindDetailReqVo.orgBindId}")
    private Long orgBindId;
}
