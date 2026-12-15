package com.huake.erp.risk.model.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 风控-审计日志查询VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskAuditLogReqVo", description = "风控-审计日志查询VO")
public class RiskAuditLogReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 7921394728104937577L;

    @ApiModelProperty("动作 CREATE/UPDATE/DELETE/UNLOCK/WHITELIST")
    private String actionType;

    @ApiModelProperty("对象 MODULE/TIER/OVERRIDE/WHITELIST/EVENT")
    private String targetType;

    @ApiModelProperty("操作人ID")
    private Long operatorId;

    @ApiModelProperty("开始时间 yyyy-MM-dd HH:mm:ss")
    private String startTime;

    @ApiModelProperty("结束时间 yyyy-MM-dd HH:mm:ss")
    private String endTime;

}
