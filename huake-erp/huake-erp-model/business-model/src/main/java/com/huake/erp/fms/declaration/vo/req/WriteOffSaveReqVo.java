package com.huake.erp.fms.declaration.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 关联收款单弹框-确定核销请求。
 */
@Getter
@Setter
public class WriteOffSaveReqVo {

    @ApiModelProperty("申报批次主表 ID")
    @NotNull(message = "{NotNull.WriteOffSaveReqVo.batchId}")
    private Long batchId;

    @ApiModelProperty("幂等请求号，可空，同一组织内唯一")
    private String sourceRequestNo;

    @ApiModelProperty("核销明细行，单据编号行输入的本次核销金额")
    private List<WriteOffSaveItemVo> items;
}
