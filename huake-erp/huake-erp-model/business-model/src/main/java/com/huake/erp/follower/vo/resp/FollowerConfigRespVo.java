package com.huake.erp.follower.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 跟单配置响应VO
 *
 * @author system
 * @since 2026-04-10
 */
@Getter
@Setter
@ApiModel(value = "FollowerConfigRespVo", description = "跟单配置响应VO")
public class FollowerConfigRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("配置ID")
    private Long id;

    @ApiModelProperty("版本号(乐观锁)")
    private Integer version;

    @ApiModelProperty("配置开关：0-关闭，1-开启")
    private Integer configSwitch;

    @ApiModelProperty("允许查看档案权限开关：0-关闭，1-开启")
    private Integer viewArchivePermission;

    @ApiModelProperty("允许跟单员新增订单时选择全部档案开关：0-关闭，1-开启")
    private Integer selectAllArchive;

    @ApiModelProperty("跟单范围-供应链：单据类型编码列表")
    private List<Integer> supplyChainScopes;

    @ApiModelProperty("跟单范围-物流报关：单据类型编码列表")
    private List<Integer> logisticsScopes;

    @ApiModelProperty("配置人员列表")
    private List<FollowerUserRespVo> followerUsers;

    @ApiModelProperty("指定管理人员ID")
    private Long managerUserId;

    @ApiModelProperty("指定管理人员选项开启状态：0-关闭，1-开启")
    private Integer managerUserEnabled;

    @ApiModelProperty("指定管理人员名称")
    private String managerUserName;

    @ApiModelProperty("指定管理人员是否禁用")
    private Boolean managerUserDisabled;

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

    @ApiModelProperty("订单类型：1-内销跟单，2-出口跟单，3-供货制单，4-采购制单，5-物流制单")
    private Integer orderType;

    @ApiModelProperty("定向分配规则列表")
    private List<FollowerDirectRuleRespVo> directRules;

    /**
     * 跟单人员响应VO
     */
    @Getter
    @Setter
    @ApiModel(value = "FollowerUserRespVo", description = "跟单人员响应VO")
    public static class FollowerUserRespVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("用户ID")
        private Long userId;

        @ApiModelProperty("用户名称")
        private String userName;

        @ApiModelProperty("排序号")
        private Integer sortOrder;

        @ApiModelProperty("是否禁用")
        private Boolean disabled;
    }

    /**
     * 定向分配规则响应VO
     */
    @Getter
    @Setter
    @ApiModel(value = "FollowerDirectRuleRespVo", description = "定向分配规则响应VO")
    public static class FollowerDirectRuleRespVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("规则ID")
        private Long id;

        @ApiModelProperty("优先级")
        private Integer priority;

        @ApiModelProperty("被分配对象类型：1-人员，2-部门")
        private Integer targetType;

        @ApiModelProperty("被分配对象列表")
        private List<TargetRespVo> targets;

        @ApiModelProperty("跟单/制单员列表")
        private List<FollowerUserRespVo> followers;
    }

    /**
     * 被分配对象响应VO
     */
    @Getter
    @Setter
    @ApiModel(value = "TargetRespVo", description = "被分配对象响应VO")
    public static class TargetRespVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("对象ID")
        private Long id;

        @ApiModelProperty("对象名称")
        private String name;

        @ApiModelProperty("是否禁用")
        private Boolean disabled;
    }
}
