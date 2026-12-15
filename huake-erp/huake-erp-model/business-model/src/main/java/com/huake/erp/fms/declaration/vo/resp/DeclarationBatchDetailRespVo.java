package com.huake.erp.fms.declaration.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 申报明细抽屉-详情响应，仅含头部基本信息；
 * 报关明细走 /item/page 分页查询，到账明细走 /writeOff/arrival/page 分页查询。
 */
@Getter
@Setter
public class DeclarationBatchDetailRespVo {

    @ApiModelProperty("申报批次头部信息")
    private DeclarationBatchRespVo batch;
}
