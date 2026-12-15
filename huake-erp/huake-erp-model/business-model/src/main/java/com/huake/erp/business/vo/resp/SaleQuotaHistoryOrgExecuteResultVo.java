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
 * 销售目标历史修正单组织执行结果Vo
 *
 * @author lwk
 * @date 2026-08-18
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SaleQuotaHistoryOrgExecuteResultVo", description = "单组织执行结果")
public class SaleQuotaHistoryOrgExecuteResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("成功数量")
    private Integer successCount;

    @ApiModelProperty("跳过数量")
    private Integer skipCount;

    @ApiModelProperty("失败数量")
    private Integer failCount;

    @ApiModelProperty("释放业绩合计")
    private BigDecimal releaseTaskSum;

    @ApiModelProperty("释放挑战合计")
    private BigDecimal releaseChallengeSum;

    @ApiModelProperty("失败明细列表")
    private List<FailDetail> failDetails;

    @Getter
    @Setter
    @ToString
    @ApiModel("失败明细")
    public static class FailDetail implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("用户ID")
        private Long userId;

        @ApiModelProperty("失败消息")
        private String message;
    }
}
