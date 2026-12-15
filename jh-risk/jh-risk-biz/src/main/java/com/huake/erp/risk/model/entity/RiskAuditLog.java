package com.huake.erp.risk.model.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 风控-审计日志表(RiskAuditLog)实体类
 * <p>配置变更、解锁操作、白名单变更留痕，保留 180 天</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "risk_audit_log")
@ApiModel(value = "RiskAuditLog", description = "风控-审计日志-实体类")
public class RiskAuditLog extends BaseModel {

    @Serial
    private static final long serialVersionUID = 8813394728104937569L;

    /**
     * 审计日志ID
     */
    @ApiModelProperty("审计日志ID")
    @TableId
    private Long logId;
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
     * 动作 CREATE/UPDATE/DELETE/UNLOCK/WHITELIST
     */
    @ApiModelProperty("动作 CREATE/UPDATE/DELETE/UNLOCK/WHITELIST")
    private String actionType;
    /**
     * 对象 MODULE/TIER/OVERRIDE/WHITELIST/EVENT
     */
    @ApiModelProperty("对象 MODULE/TIER/OVERRIDE/WHITELIST/EVENT")
    private String targetType;
    /**
     * 对象ID
     */
    @ApiModelProperty("对象ID")
    private Long targetId;
    /**
     * 变更前快照
     */
    @ApiModelProperty("变更前快照")
    private String beforeJson;
    /**
     * 变更后快照
     */
    @ApiModelProperty("变更后快照")
    private String afterJson;
    /**
     * 操作IP
     */
    @ApiModelProperty("操作IP")
    private String ip;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

}
