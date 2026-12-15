package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * APP 打卡提交响应。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("APP打卡提交响应")
public class HrAttPunchSubmitRespVo {

    @ApiModelProperty("是否产生打卡事实：固定为1。未产生时直接返回错误码，不走本响应")
    private Integer punchedFlag;

    @ApiModelProperty("打卡事实ID")
    private Long eventId;

    @ApiModelProperty("日结果ID")
    private Long dayResultId;

    @ApiModelProperty("实际打卡时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date eventTime;

    @ApiModelProperty("节点结果")
    private Integer nodeResult;

    /**
     * 保存后的人员日优先状态，6表示休息日/节假日无需打卡。
     */
    @ApiModelProperty("人员日结果：1请假 2外出 3出差 4正常 5异常 6无需打卡")
    private Integer dayStatus;

    @ApiModelProperty("业务日期，供提交方清缓存与通知使用")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date attendanceDate;
}
