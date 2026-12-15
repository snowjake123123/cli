package com.huake.erp.co.vo.req.report;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-规则分页查询参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoWrRulePageReqVo", description = "工作报告中心-规则分页查询参数")
public class CoWrRulePageReqVo extends PageVO implements Serializable {

    @ApiModelProperty("报告类型 1日报 2周报 3月报 4季度复盘 5年度述职")
    private Integer reportType;

    @ApiModelProperty("报告类型集合（工作报告页签一次查 1日报/2周报/3月报）")
    private List<Integer> reportTypes;

    @ApiModelProperty("状态 0停用 1启用")
    private Integer status;

    @ApiModelProperty("状态集合 0停用 1启用")
    private List<Integer> statuses;

    @ApiModelProperty("创建人ID集合")
    private List<Long> createByIds;

    @ApiModelProperty("排序字段 createTime")
    private String sortBy;

    @ApiModelProperty("排序方式 asc/desc")
    private String sortType;

    @ApiModelProperty("漏斗字段类型 createBy创建人")
    private String funnelFieldType;

    @ApiModelProperty("适用范围对象ID集合（部门/岗位/角色/人员）")
    private List<Long> scopeTargetIds;
}
