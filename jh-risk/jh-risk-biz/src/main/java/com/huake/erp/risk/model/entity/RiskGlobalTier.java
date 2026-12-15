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

import java.io.Serial;
import java.util.List;

/**
 * 风控-全局统一梯次基线表(RiskGlobalTier)实体类
 * <p>租户+组织内单例，所有受控模块共用同一套梯次基线</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "risk_global_tier")
@ApiModel(value = "RiskGlobalTier", description = "风控-全局统一梯次基线-实体类")
public class RiskGlobalTier extends BaseModel {

    @Serial
    private static final long serialVersionUID = 5510394728103947562L;

    /**
     * 全局梯次基线ID
     */
    @ApiModelProperty("全局梯次基线ID")
    @TableId
    private Long tierId;
    /**
     * 全局默认基础限额（兜底基准）
     */
    @ApiModelProperty("全局默认基础限额(兜底基准)")
    private Integer baseLimit;
    /**
     * 通知方式 STATION-站内信 EMAIL-邮件，逗号分隔
     */
    @ApiModelProperty("通知方式 STATION-站内信 EMAIL-邮件，逗号分隔")
    private String notifyChannels;
    /**
     * 自动解锁策略 DAWN-凌晨自动解锁 FORCE-强制N小时
     */
    @ApiModelProperty("自动解锁策略 DAWN-凌晨自动解锁 FORCE-强制N小时")
    private String unlockPolicy;
    /**
     * 强制解锁时长（小时）
     */
    @ApiModelProperty("强制解锁时长(小时)")
    private Integer forceUnlockHours;
    /**
     * 启用状态 0-停用 1-启用
     */
    @ApiModelProperty("启用状态 0-停用 1-启用")
    private Integer enabled;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;
    /**
     * 梯次明细行
     */
    @ApiModelProperty("梯次明细行")
    @TableField(exist = false)
    private List<RiskGlobalTierItem> items;

}
