package com.huake.erp.follower.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 跟单/制单配置保存请求VO
 *
 * @author system
 * @since 2026-04-10
 */
@Getter
@Setter
@ApiModel(value = "FollowerConfigSaveReqVo", description = "跟单/制单配置保存请求VO")
public class FollowerConfigSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("版本号(乐观锁校验)")
    private Integer version;

    @ApiModelProperty("跟单/制单配置开关：0-关闭，1-开启")
    private Integer configSwitch;

    @ApiModelProperty("允许查看档案权限开关：0-关闭，1-开启")
    private Integer viewArchivePermission;

    @ApiModelProperty("允许跟单员新增订单时选择全部档案开关：0-关闭，1-开启")
    private Integer selectAllArchive;

    @ApiModelProperty("跟单范围-供应链：单据类型编码列表")
    private List<Integer> supplyChainScopes;

    @ApiModelProperty("跟单范围-物流报关：单据类型编码列表")
    private List<Integer> logisticsScopes;

    @ApiModelProperty("跟单/制单人员ID列表")
    private List<Long> followerUserIds;

    @ApiModelProperty("指定管理人员ID")
    private Long managerUserId;

    @ApiModelProperty("指定管理人员选项开启状态：0-关闭，1-开启")
    private Integer managerUserEnabled;

    @ApiModelProperty("复购分配规则：0-关闭，1-开启")
    private Integer repurchaseRule;

    @ApiModelProperty("询价支持规则：0-关闭，1-开启")
    private Integer inquirySupportRule;

    @ApiModelProperty("源单分配规则：0-关闭，1-开启")
    private Integer sourceOrderAllocationRule;

    @ApiModelProperty("分管分配规则：0-关闭，1-开启")
    private Integer distributionRule;

    @ApiModelProperty("销售分配规则：0-关闭，1-开启")
    private Integer salesAllocationRule;

    @ApiModelProperty("分配规则类型：1-轮流分配，2-空闲分配，3-定向分配")
    private Integer allocationRuleType;

    @ApiModelProperty("订单类型：1-内销，2-出口")
    private Integer orderType;

    @ApiModelProperty("定向分配规则列表")
    private List<FollowerDirectRuleReqVo> directRules;

    /**
     * 定向分配规则请求VO
     */
    @Getter
    @Setter
    @ApiModel(value = "FollowerDirectRuleReqVo", description = "定向分配规则请求VO")
    public static class FollowerDirectRuleReqVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("规则ID(新增时不传)")
        private Long id;

        @ApiModelProperty("优先级")
        private Integer priority;

        @ApiModelProperty("被分配对象类型：1-人员，2-部门")
        private Integer targetType;

        @ApiModelProperty("被分配对象ID列表")
        private List<Long> targetIds;

        @ApiModelProperty("跟单/制单员ID列表")
        private List<Long> followerIds;
    }
}
