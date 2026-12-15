package com.huake.erp.fms.filing.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 退税备案库预警规则回显响应（页面级全局，R-23）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "WarnRuleRespVo", description = "退税备案库预警规则回显响应")
public class WarnRuleRespVo {

    @ApiModelProperty("规则主表 ID")
    private Long id;

    @ApiModelProperty("逾期规则数值：退税后 N 标记逾期")
    private Integer overdueValue;

    @ApiModelProperty("逾期规则单位：1-日，2-周，3-月")
    private Integer overdueUnit;

    @ApiModelProperty("预警时间点集合：AFTER_1_MONTH/AFTER_2_MONTH/AFTER_3_MONTH/CUSTOM")
    private List<String> warnPoints;

    @ApiModelProperty("自定义时间数值，勾选 CUSTOM 时返回")
    private Integer customValue;

    @ApiModelProperty("自定义时间单位：1-日，2-周，3-月")
    private Integer customUnit;

    @ApiModelProperty("指定人员 ID 集合（四类触达对象可并存，均可为空集合）")
    private List<Long> remindUserIds;

    @ApiModelProperty("指定人员名称快照")
    private String remindUserNames;

    @ApiModelProperty("指定岗位 ID 集合")
    private List<Long> remindPostIds;

    @ApiModelProperty("指定岗位名称快照")
    private String remindPostNames;

    @ApiModelProperty("指定部门 ID 集合")
    private List<Long> remindDeptIds;

    @ApiModelProperty("指定部门名称快照")
    private String remindDeptNames;

    @ApiModelProperty("指定角色 ID 集合")
    private List<Long> remindRoleIds;

    @ApiModelProperty("指定角色名称快照")
    private String remindRoleNames;
}
