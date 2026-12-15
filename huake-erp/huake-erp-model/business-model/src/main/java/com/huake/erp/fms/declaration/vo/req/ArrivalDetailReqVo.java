package com.huake.erp.fms.declaration.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 申报明细抽屉-到账明细页签分页查询参数。
 */
@Getter
@Setter
public class ArrivalDetailReqVo extends PageVO {

    @ApiModelProperty("申报批次主表 ID")
    @NotNull(message = "{NotNull.ArrivalDetailReqVo.batchId}")
    private Long batchId;
}
