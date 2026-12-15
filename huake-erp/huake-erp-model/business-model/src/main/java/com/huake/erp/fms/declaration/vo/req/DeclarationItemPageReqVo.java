package com.huake.erp.fms.declaration.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 退税申报报关明细分页查询参数，对应申报明细抽屉报关明细页签。
 */
@Getter
@Setter
public class DeclarationItemPageReqVo extends PageVO {

    @ApiModelProperty("申报批次主表 ID")
    @NotNull(message = "{NotNull.DeclarationItemPageReqVo.batchId}")
    private Long batchId;

    @ApiModelProperty("出口日期开始")
    private Date exportDateStart;

    @ApiModelProperty("出口日期结束")
    private Date exportDateEnd;
}
