package com.huake.erp.fms.customs.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 电子报关单详情参数。
 */
@Getter
@Setter
public class CustomsDeclarationDetailReqVo {
    @ApiModelProperty("报关单主表 ID")
    @NotNull(message = "{NotNull.CustomsDeclarationDetailReqVo.id}")
    private Long id;
}
