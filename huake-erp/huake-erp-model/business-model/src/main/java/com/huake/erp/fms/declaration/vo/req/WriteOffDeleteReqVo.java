package com.huake.erp.fms.declaration.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 关联收款单-核销流水批量删除请求。
 *
 * <p>批量删除范围限定在同一个申报批次内，删除时同步冲减收款单已核销金额、删除收款单侧抵扣流水，
 * 并重算批次实际到账总额与到账状态。</p>
 *
 * @author sunxk
 * @since 2026-09-18
 */
@Getter
@Setter
@ApiModel(value = "WriteOffDeleteReqVo", description = "核销流水批量删除请求")
public class WriteOffDeleteReqVo {

    @ApiModelProperty("申报批次主表 ID，删除范围限定在该申报单内")
    @NotNull(message = "{NotNull.WriteOffDeleteReqVo.batchId}")
    private Long batchId;

    @ApiModelProperty("待删除的核销流水 ID 集合")
    @NotEmpty(message = "{NotEmpty.WriteOffDeleteReqVo.ids}")
    private List<Long> ids;
}
