package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 员工端考勤确认列表响应。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
public class HrAttConfirmAppPageRespVo {
    @ApiModelProperty("人员确认单ID")
    private Long confirmEmployeeId;
    @ApiModelProperty("确认单ID")
    private Long confirmId;
    @ApiModelProperty("确认单名称")
    private String confirmName;
    @ApiModelProperty("考勤月份，格式 yyyy-MM")
    private String statMonth;
    @ApiModelProperty("发送状态：1未发送 2已发送 3已撤回")
    private Integer sendStatus;
    @ApiModelProperty("确认状态：1未确认 2已确认")
    private Integer confirmStatus;
    @ApiModelProperty("发送次数；0表示未发送底稿")
    private Integer sendTimes;
    @ApiModelProperty("发送时间")
    private Date sendTime;
    @ApiModelProperty("确认时间")
    private Date confirmTime;
    @ApiModelProperty("自动撤回处理状态：1无需处理 2处理中 3已完成 4处理失败")
    private Integer autoWithdrawStatus;
    @ApiModelProperty("当前发送快照ID")
    private Long currentSnapshotId;
}
