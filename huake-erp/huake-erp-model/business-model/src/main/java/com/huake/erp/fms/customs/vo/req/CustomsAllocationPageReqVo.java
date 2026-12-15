package com.huake.erp.fms.customs.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 配单候选分页参数。
 */
@Getter
@Setter
public class CustomsAllocationPageReqVo extends PageVO {
    @ApiModelProperty("报关单主表 ID")
    @NotNull(message = "{NotNull.CustomsAllocationPageReqVo.customsId}")
    private Long customsId;

    @ApiModelProperty("报关商品明细 ID")
    @NotNull(message = "{NotNull.CustomsAllocationPageReqVo.itemId}")
    private Long itemId;
}
