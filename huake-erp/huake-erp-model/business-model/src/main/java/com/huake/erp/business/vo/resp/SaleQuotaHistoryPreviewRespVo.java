package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 销售目标历史修正总预览响应Vo
 *
 * @author lwk
 * @date 2026-08-18
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SaleQuotaHistoryPreviewRespVo", description = "总预览响应结果")
public class SaleQuotaHistoryPreviewRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("组织预览列表")
    private List<SaleQuotaHistoryOrgPreviewVo> orgList;

    @ApiModelProperty("总计释放业绩合计")
    private BigDecimal totalReleaseTask;

    @ApiModelProperty("总计释放挑战合计")
    private BigDecimal totalReleaseChallenge;

    @ApiModelProperty("总计跳过数量")
    private Integer totalSkipCount;
}
