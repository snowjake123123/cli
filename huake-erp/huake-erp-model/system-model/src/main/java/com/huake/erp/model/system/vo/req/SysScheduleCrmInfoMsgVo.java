package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 发送消息实体
 *
 * @author heyangyang
 * @since 2025-12-16
 */

@Getter
@Setter
public class SysScheduleCrmInfoMsgVo implements Serializable {

    /**
     * 原日程租户上下文，延迟消费不能依赖请求线程。
     */
    @ApiModelProperty("租户 ID")
    private Long tenantId;

    /**
     * 原日程组织上下文。
     */
    @ApiModelProperty("组织 ID")
    private Long orgId;

    @ApiModelProperty("日程id")
    private Long scheduleId;

    @ApiModelProperty("跳转目标id")
    private Long targetId;

    @ApiModelProperty("日程时间")
    private Date calendarTime;

    @ApiModelProperty("参与人")
    private List<Long> userIds;

    @ApiModelProperty("更新时间")
    private Date updateTime;

    @ApiModelProperty("msgId")
    private Long msgId;

}
