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
 * 风控-解锁记录表(RiskUnlockLog)实体类
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "risk_unlock_log")
@ApiModel(value = "RiskUnlockLog", description = "风控-解锁记录-实体类")
public class RiskUnlockLog extends BaseModel {

    @Serial
    private static final long serialVersionUID = 6613394728104937568L;

    /**
     * 解锁记录ID
     */
    @ApiModelProperty("解锁记录ID")
    @TableId
    private Long unlockId;
    /**
     * 关联事件ID
     */
    @ApiModelProperty("关联事件ID")
    private Long eventId;
    /**
     * 被解锁用户ID
     */
    @ApiModelProperty("被解锁用户ID")
    private Long userId;
    /**
     * 被解锁模块ID
     */
    @ApiModelProperty("被解锁模块ID")
    private Long moduleId;
    /**
     * 解锁类型 MANUAL-临时解锁 AUTO-自动解锁
     */
    @ApiModelProperty("解锁类型 MANUAL-临时解锁 AUTO-自动解锁")
    private String unlockType;
    /**
     * 解锁时长 ONE_HOUR/FOUR_HOUR/TODAY
     */
    @ApiModelProperty("解锁时长 ONE_HOUR/FOUR_HOUR/TODAY")
    private String unlockDuration;
    /**
     * 解锁有效期至
     */
    @ApiModelProperty("解锁有效期至")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date unlockUntil;
    /**
     * 解锁原因
     */
    @ApiModelProperty("解锁原因(手动解锁必填 10-200 字)")
    private String reason;
    /**
     * 操作人ID
     */
    @ApiModelProperty("操作人ID")
    private Long operatorId;
    /**
     * 操作人姓名
     */
    @ApiModelProperty("操作人姓名")
    private String operatorName;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

}
