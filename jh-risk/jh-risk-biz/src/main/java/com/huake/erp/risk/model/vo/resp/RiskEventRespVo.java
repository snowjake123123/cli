package com.huake.erp.risk.model.vo.resp;

import com.huake.erp.risk.model.entity.RiskEvent;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 风控-风控事件响应VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskEventRespVo", description = "风控-风控事件响应VO")
public class RiskEventRespVo extends RiskEvent {

    @Serial
    private static final long serialVersionUID = 1179394728104937504L;

    @ApiModelProperty("是否允许解锁（仅拦截中且未过期的事件可解锁）")
    private Boolean unlockable;

    @ApiModelProperty("剩余锁定分钟数，负数或空表示已到期")
    private Long remainMinutes;

    @ApiModelProperty("通知接收人姓名，逗号分隔")
    private String notifyReceiverNames;

    @ApiModelProperty("历史解锁记录（详情场景返回）")
    private List<RiskUnlockLogRespVo> unlockLogs;

    @ApiModelProperty("事件状态描述(中文)")
    private String statusDesc;

    @ApiModelProperty("处理方式描述(中文)")
    private String handleTypeDesc;

    @ApiModelProperty("命中梯次描述(中文，来源于 global_tier_item.tier_name 快照)")
    private String tierNameDesc;

    @ApiModelProperty("人机验证类型(关联到 captcha 事件时填写)")
    private String challengeType;

    @ApiModelProperty("人机验证类型描述")
    private String challengeTypeDesc;

}
