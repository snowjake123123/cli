package com.huake.erp.risk.model.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 风控-风控事件表(RiskEvent)实体类
 * <p>一次梯次命中产生的拦截/通知记录，含梯次/模块/锁定到期快照</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "risk_event")
@ApiModel(value = "RiskEvent", description = "风控-风控事件-实体类")
public class RiskEvent extends BaseModel {

    @Serial
    private static final long serialVersionUID = 4413394728104937567L;

    /**
     * 事件ID
     */
    @ApiModelProperty("事件ID")
    @TableId
    private Long eventId;
    /**
     * 触发用户ID
     */
    @ApiModelProperty("触发用户ID")
    private Long userId;
    /**
     * 触发用户姓名（快照）
     */
    @ApiModelProperty("触发用户姓名(快照)")
    private String userName;
    /**
     * 触发账号（快照）
     */
    @ApiModelProperty("触发账号(快照)")
    private String userNo;
    /**
     * 部门ID
     */
    @ApiModelProperty("部门ID")
    private Long deptId;
    /**
     * 部门名称（快照）
     */
    @ApiModelProperty("部门名称(快照)")
    private String deptName;
    /**
     * 受控模块ID
     */
    @ApiModelProperty("受控模块ID")
    private Long moduleId;
    /**
     * 模块名称（快照）
     */
    @ApiModelProperty("模块名称(快照)")
    private String moduleName;
    /**
     * 命中梯次明细ID
     */
    @ApiModelProperty("命中梯次明细ID")
    private Long tierItemId;
    /**
     * 命中梯次名称（快照）
     */
    @ApiModelProperty("命中梯次名称(快照)")
    private String tierName;
    /**
     * 触发类型（快照）
     */
    @ApiModelProperty("触发类型 PERCENT/ABSOLUTE(快照)")
    private String triggerType;
    /**
     * 触发值（快照）
     */
    @ApiModelProperty("触发值(快照)")
    private Integer triggerValue;
    /**
     * 生效限额（快照）
     */
    @ApiModelProperty("生效限额(快照)")
    private Integer effectiveLimit;
    /**
     * 实际阈值（快照）
     */
    @ApiModelProperty("实际阈值(快照)")
    private Integer actualThreshold;
    /**
     * 命中时浏览次数
     */
    @ApiModelProperty("命中时浏览次数")
    private Integer hitCount;
    /**
     * 处理方式
     */
    @ApiModelProperty("处理方式 NOTIFY_ONLY/NOTIFY_BLOCK/BLOCK_ONLY")
    private String handleType;
    /**
     * 状态
     */
    @ApiModelProperty("状态 BLOCKED-拦截中 UNLOCKED-已解锁 AUTO_UNLOCKED-已自动解锁 NOTIFY_ONLY-仅通知")
    private String status;
    /**
     * 锁定到期时间
     */
    @ApiModelProperty("锁定到期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date lockUntil;
    /**
     * 通知状态
     */
    @ApiModelProperty("通知状态 NONE/SUCCESS/FAILED")
    private String notifyStatus;
    /**
     * 通知渠道
     */
    @ApiModelProperty("通知渠道")
    private String notifyChannels;
    /**
     * 通知接收人ID，逗号分隔
     */
    @ApiModelProperty("通知接收人ID，逗号分隔")
    private String notifyReceivers;
    /**
     * 通知时间
     */
    @ApiModelProperty("通知时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date notifyTime;
    /**
     * 是否被聚合通知
     */
    @ApiModelProperty("是否被聚合通知 0-否 1-是")
    private Integer aggregatedFlag;
    /**
     * 是否 Redis 降级链路产生
     */
    @ApiModelProperty("是否 Redis 降级链路产生 0-否 1-是")
    private Integer degradeFlag;
    /**
     * 触发时间
     */
    @ApiModelProperty("触发时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date triggerTime;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

}
