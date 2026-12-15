package com.huake.erp.risk.model.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 风控-使用量矩阵单元格VO（用户 × 模块）
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString
@ApiModel(value = "RiskUsageCellVo", description = "风控-使用量矩阵单元格VO")
public class RiskUsageCellVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1179394728104937506L;

    @ApiModelProperty("受控模块ID")
    private Long moduleId;

    @ApiModelProperty("模块名称")
    private String moduleName;

    @ApiModelProperty("当日浏览次数")
    private Integer browseCount;

    @ApiModelProperty("生效限额（默认限额与各维度覆盖取 max）")
    private Integer effectiveLimit;

    @ApiModelProperty("使用率（百分比，保留一位小数）")
    private Double usageRate;

    @ApiModelProperty("单元格状态 NORMAL-正常 EXCEED-超额 BLOCKED-拦截中 WHITELIST-白名单")
    private String status;

    @ApiModelProperty("是否命中白名单")
    private Boolean whitelist;

    @ApiModelProperty("是否被拦截")
    private Boolean blocked;

}
