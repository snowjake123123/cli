package com.huake.erp.risk.model.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 风控-使用量矩阵行VO（一个用户一行）
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString
@ApiModel(value = "RiskUsageRowVo", description = "风控-使用量矩阵行VO")
public class RiskUsageRowVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1179394728104937507L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("用户姓名")
    private String userName;

    @ApiModelProperty("用户账号")
    private String userNo;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("部门名称（多个部门逗号分隔）")
    private String deptName;

    @ApiModelProperty("角色名称（多个角色逗号分隔）")
    private String roleName;

    @ApiModelProperty("当日总浏览次数")
    private Integer totalCount;

    @ApiModelProperty("最高使用率（用于排序展示）")
    private Double maxUsageRate;

    @ApiModelProperty("是否存在拦截中的模块")
    private Boolean hasBlocked;

    @ApiModelProperty("各受控模块使用量明细")
    private List<RiskUsageCellVo> cells;

}
