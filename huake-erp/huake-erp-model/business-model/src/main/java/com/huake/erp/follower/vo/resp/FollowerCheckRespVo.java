package com.huake.erp.follower.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 跟单配置校验结果响应VO
 *
 * @author system
 * @since 2026-04-10
 */
@Getter
@Setter
@ApiModel(value = "FollowerCheckRespVo", description = "跟单配置校验结果响应VO")
public class FollowerCheckRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("是否有禁用的人员/部门")
    private Boolean hasDisabled;

    @ApiModelProperty("禁用的管理人员")
    private DisabledInfoVo disabledManager;

    @ApiModelProperty("禁用的跟单/制单人员列表")
    private List<DisabledInfoVo> disabledFollowerUsers;

    @ApiModelProperty("定向规则中禁用的对象")
    private List<RuleDisabledInfoVo> disabledRuleTargets;

    /**
     * 禁用信息VO
     */
    @Getter
    @Setter
    @ApiModel(value = "DisabledInfoVo", description = "禁用信息VO")
    public static class DisabledInfoVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("ID")
        private Long id;

        @ApiModelProperty("名称")
        private String name;
    }

    /**
     * 规则禁用信息VO
     */
    @Getter
    @Setter
    @ApiModel(value = "RuleDisabledInfoVo", description = "规则禁用信息VO")
    public static class RuleDisabledInfoVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("规则序号")
        private Integer ruleIndex;

        @ApiModelProperty("禁用的被分配对象")
        private List<DisabledInfoVo> disabledTargets;

        @ApiModelProperty("禁用的跟单/制单员")
        private List<DisabledInfoVo> disabledFollowers;
    }
}
