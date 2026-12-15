package com.huake.erp.risk.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 风控-全局梯次明细表(RiskGlobalTierItem)实体类
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "risk_global_tier_item")
@ApiModel(value = "RiskGlobalTierItem", description = "风控-全局梯次明细-实体类")
public class RiskGlobalTierItem extends BaseModel {

    @Serial
    private static final long serialVersionUID = 3390194728104937563L;

    /**
     * 梯次明细ID
     */
    @ApiModelProperty("梯次明细ID")
    @TableId
    private Long itemId;
    /**
     * 所属梯次基线ID
     */
    @ApiModelProperty("所属梯次基线ID")
    private Long tierId;
    /**
     * 梯次名称
     */
    @ApiModelProperty("梯次名称，如 预警/拦截/严拦")
    @NotBlank(message = "梯次名称不能为空")
    private String tierName;
    /**
     * 触发类型 PERCENT-百分比 ABSOLUTE-绝对值
     */
    @ApiModelProperty("触发类型 PERCENT-百分比 ABSOLUTE-绝对值")
    @NotBlank(message = "触发类型不能为空")
    private String triggerType;
    /**
     * 触发值
     */
    @ApiModelProperty("触发值：百分比 1-999；绝对值为整数")
    @NotNull(message = "触发值不能为空")
    private Integer triggerValue;
    /**
     * 处理方式
     */
    @ApiModelProperty("处理方式 NOTIFY_ONLY-仅通知 NOTIFY_BLOCK-通知+拦截 BLOCK_ONLY-仅拦截")
    @NotBlank(message = "处理方式不能为空")
    private String handleType;
    /**
     * 锁定时长策略
     */
    @ApiModelProperty("锁定时长 DAWN-凌晨解锁 FORCE-强制N小时 FOLLOW_GLOBAL-跟随全局")
    private String lockPolicy;
    /**
     * 锁定小时数
     */
    @ApiModelProperty("锁定小时数，lockPolicy=FORCE 时生效")
    private Integer lockHours;
    /**
     * 通知接收人ID，逗号分隔
     */
    @ApiModelProperty("通知接收人ID，逗号分隔；为空取组织内总经理角色用户")
    private String receiverIds;
    /**
     * 排序号
     */
    @ApiModelProperty("排序号")
    private Integer sortNo;
    /**
     * 梯次开关 0-停用 1-启用
     */
    @ApiModelProperty("梯次开关 0-停用 1-启用")
    private Integer enabled;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;
    /**
     * 实际阈值（示例展示用，按全局基础限额计算，不入库）
     */
    @ApiModelProperty("实际阈值(示例展示用，不入库)")
    @TableField(exist = false)
    private Integer actualThreshold;

}
