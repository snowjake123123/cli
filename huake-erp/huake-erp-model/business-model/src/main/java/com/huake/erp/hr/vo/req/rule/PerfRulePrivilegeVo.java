package com.huake.erp.hr.vo.req.rule;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 绩效设置-特权设置
 *
 * @author xiaokang
 * @since 2024-10-20
 */
@Getter
@Setter
@ToString
public class PerfRulePrivilegeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4625765271996795099L;

    @ApiModelProperty("末级评分人的直属上级")
    @NotNull(message = "{NotNull.PerfRulePrivilegeVo.finalGraderImmediateSuperior}")
    private Boolean finalGraderImmediateSuperior = true;

    @ApiModelProperty("关闭特权评分(关闭 无特权用户，开启按照规则获取特权用户)")
    @NotNull(message = "{NotNull.PerfRulePrivilegeVo.closePrivilegeScore}")
    private Boolean closePrivilegeScore = false;

    @ApiModelProperty("是否开启自定义特权用户评分(系统设置增加用户当做特权用户)")
    private Boolean openCustomPrivilegeScore = false;

    @ApiModelProperty("特权评分人")
    @NotNull(message = "{NotNull.PerfRulePrivilegeVo.rulePrivilegeUserList}")
    private List<PerfRulePrivilegeUserVo> rulePrivilegeUserList;
}
