package com.huake.erp.fms.filing.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 退税备案库预警规则保存参数（页面级全局，保存即生效，R-23）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
public class WarnRuleSaveReqVo {

    @ApiModelProperty("逾期规则数值：退税后 N 标记逾期，数值必填，默认 3")
    @NotNull(message = "逾期规则数值不能为空")
    private Integer overdueValue;

    @ApiModelProperty("逾期规则单位：1-日，2-周，3-月，默认 3 月")
    private Integer overdueUnit;

    @ApiModelProperty("预警时间点集合：AFTER_1_MONTH/AFTER_2_MONTH/AFTER_3_MONTH/CUSTOM，复选非必填")
    private List<String> warnPoints;

    @ApiModelProperty("自定义时间数值，勾选 CUSTOM 时必填")
    private Integer customValue;

    @ApiModelProperty("自定义时间单位：1-日，2-周，3-月")
    private Integer customUnit;

    @ApiModelProperty("指定人员 ID 集合（四类触达对象可并存，至少一类非空，warnRuleSave 实现时校验）")
    private List<Long> remindUserIds;

    @ApiModelProperty("指定岗位 ID 集合")
    private List<Long> remindPostIds;

    @ApiModelProperty("指定部门 ID 集合")
    private List<Long> remindDeptIds;

    @ApiModelProperty("指定角色 ID 集合")
    private List<Long> remindRoleIds;
}
