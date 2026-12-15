package com.huake.erp.message.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 消息数量概览
 *
 * @author xiaokang
 * @since 2023-07-26
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
public class MessageStatisticsVo {

    @ApiModelProperty(value = "用户id")
    private Long userId;

    @ApiModelProperty(value = "消息总数")
    private int messageSum;

    @ApiModelProperty(value = "系统消息数")
    private int sysNoticeNum;

    @ApiModelProperty(value = "任务消息数")
    private int taskNum;

    @ApiModelProperty(value = "业务消息数")
    private int businessNum;

    @ApiModelProperty(value = "预警消息数")
    private int warningNum;

    @ApiModelProperty(value = "审批消息数")
    private int approvalNum;


}
