package com.huake.erp.follower.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 跟单配置保存前校验请求VO
 *
 * @author system
 * @since 2026-04-10
 */
@Getter
@Setter
@ApiModel(value = "FollowerCheckReqVo", description = "跟单配置保存前校验请求VO")
public class FollowerCheckReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("管理人员ID")
    private Long managerUserId;

    @ApiModelProperty("跟单/制单人员ID列表")
    private List<Long> followerUserIds;

    @ApiModelProperty("定向分配规则列表")
    private List<DirectRuleCheckVo> directRules;

    /**
     * 定向分配规则校验VO
     */
    @Getter
    @Setter
    @ApiModel(value = "DirectRuleCheckVo", description = "定向分配规则校验VO")
    public static class DirectRuleCheckVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("被分配对象类型：1-人员，2-部门")
        private Integer targetType;

        @ApiModelProperty("被分配对象ID列表")
        private List<Long> targetIds;

        @ApiModelProperty("跟单/制单员ID列表")
        private List<Long> followerIds;
    }
}
