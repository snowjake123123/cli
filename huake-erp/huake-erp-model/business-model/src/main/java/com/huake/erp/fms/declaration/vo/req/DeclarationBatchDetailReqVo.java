package com.huake.erp.fms.declaration.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 退税申报批次详情参数。
 */
@Getter
@Setter
public class DeclarationBatchDetailReqVo {

    @ApiModelProperty("申报批次主表 ID")
    @NotNull(message = "{NotNull.DeclarationBatchDetailReqVo.id}")
    private Long id;
}
