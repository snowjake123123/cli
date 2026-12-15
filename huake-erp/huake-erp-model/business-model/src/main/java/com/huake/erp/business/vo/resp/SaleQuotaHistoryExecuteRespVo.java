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
 * 销售目标历史修正总执行响应Vo
 *
 * @author lwk
 * @date 2026-08-18
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SaleQuotaHistoryExecuteRespVo", description = "总执行响应结果")
public class SaleQuotaHistoryExecuteRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("组织执行结果列表")
    private List<SaleQuotaHistoryOrgExecuteResultVo> orgList;

    @ApiModelProperty("总计成功数量")
    private Integer totalSuccess;

    @ApiModelProperty("总计跳过数量")
    private Integer totalSkip;

    @ApiModelProperty("总计失败数量")
    private Integer totalFail;

    @ApiModelProperty("总计释放业绩合计")
    private BigDecimal totalReleaseTask;

    @ApiModelProperty("总计释放挑战合计")
    private BigDecimal totalReleaseChallenge;
}
