package com.huake.erp.follower.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 跟单/制单配置主表
 * 存储跟单配置的基础信息和开关状态
 *
 * @author system
 * @since 2026-04-10
 */
@Setter
@Getter
@TableName(value = "follower_config")
@ApiModel(value = "FollowerConfig", description = "跟单/制单配置主表")
public class FollowerConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("配置开关：0-关闭，1-开启")
    private Integer configSwitch;

    @ApiModelProperty("允许查看档案权限开关：0-关闭，1-开启")
    private Integer viewArchivePermission;

    @ApiModelProperty("允许跟单员新增订单时选择全部档案开关：0-关闭，1-开启")
    private Integer selectAllArchive;

    @ApiModelProperty("跟单范围-供应链：JSON数组存储单据类型编码")
    private String supplyChainScopes;

    @ApiModelProperty("跟单范围-物流报关：JSON数组存储单据类型编码")
    private String logisticsScopes;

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

    @ApiModelProperty("销售分配规则：0-关闭，1-开启（使用销售订单最后一次出运计划/报关单证的制单人）")
    private Integer salesAllocationRule;

    @ApiModelProperty("分配规则类型：1-轮流分配，2-空闲分配，3-定向分配")
    private Integer allocationRuleType;

    @ApiModelProperty("订单类型：1-内销跟单，2-出口跟单，3-供货制单，4-采购制单，5-物流制单")
    private Integer orderType;

    @ApiModelProperty("版本号(乐观锁)")
    private Integer version;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @TableLogic
    private Integer deleteFlag;

    @ApiModelProperty(value = "创建人", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人", hidden = true)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
}
