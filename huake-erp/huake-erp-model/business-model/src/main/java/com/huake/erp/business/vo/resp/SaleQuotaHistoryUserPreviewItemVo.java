package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售目标历史修正用户预览明细Vo
 *
 * @author lwk
 * @date 2026-08-18
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SaleQuotaHistoryUserPreviewItemVo", description = "逐用户逐年份预览明细")
public class SaleQuotaHistoryUserPreviewItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("用户姓名")
    private String userName;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("年份")
    private Integer year;

    @ApiModelProperty("保留截止月（按15号规则计算）")
    private Integer keepMonth;

    @ApiModelProperty("预计释放的业绩task cal合计")
    private BigDecimal releaseTaskQuota;

    @ApiModelProperty("预计释放的挑战challenge cal合计")
    private BigDecimal releaseChallengeQuota;

    @ApiModelProperty("跳过原因（非空说明跳过）")
    private String skipReason;
}
