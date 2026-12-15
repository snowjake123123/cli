package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤申请可靠事件。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName(value = "hr_att_apply_event", excludeProperty = "deleteFlag")
@ApiModel("考勤申请可靠事件")
public class HrAttApplyEvent extends HrAttApplyBaseModel {

    @ApiModelProperty("申请ID")
    private Long applyId;

    @ApiModelProperty("事件类型")
    private Integer eventType;

    @ApiModelProperty("事件幂等键")
    private String eventKey;

    @ApiModelProperty("事件状态")
    private Integer eventStatus;

    @ApiModelProperty("处理请求体JSON")
    private String payload;

    @ApiModelProperty("重试次数")
    private Integer retryTimes;

    @ApiModelProperty("最大重试次数")
    private Integer maxRetryTimes;

    @ApiModelProperty("下次重试时间")
    private Date nextRetryTime;

    @ApiModelProperty("处理租约到期时间")
    private Date leaseExpireTime;

    @ApiModelProperty("最近错误信息")
    private String lastError;

    @ApiModelProperty("完成时间")
    private Date finishedTime;
}
