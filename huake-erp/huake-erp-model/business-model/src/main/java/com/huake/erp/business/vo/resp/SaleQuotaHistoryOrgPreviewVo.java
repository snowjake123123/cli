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
 * 销售目标历史修正单组织预览Vo
 *
 * @author lwk
 * @date 2026-08-18
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SaleQuotaHistoryOrgPreviewVo", description = "单组织预览结果")
public class SaleQuotaHistoryOrgPreviewVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("用户预览明细列表")
    private List<SaleQuotaHistoryUserPreviewItemVo> items;

    @ApiModelProperty("本组织预计释放业绩合计")
    private BigDecimal totalReleaseTask;

    @ApiModelProperty("本组织预计释放挑战合计")
    private BigDecimal totalReleaseChallenge;

    @ApiModelProperty("本组织跳过数量")
    private Integer skipCount;
}
