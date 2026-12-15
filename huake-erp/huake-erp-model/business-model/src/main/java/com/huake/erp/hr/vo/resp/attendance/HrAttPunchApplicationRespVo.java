package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 打卡首页指定业务日仍生效的逐单申请摘要，不包含补卡或申请时长统计。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("打卡首页生效申请摘要")
public class HrAttPunchApplicationRespVo {

    /**
     * 申请单ID，用于跳转申请详情。
     */
    @ApiModelProperty("申请单ID，用于跳转申请详情")
    private Long applyId;

    /**
     * 申请类型：1请假 2外出 3出差 4加班，不包含补卡。
     */
    @ApiModelProperty("申请类型：1请假 2外出 3出差 4加班，不包含补卡")
    private Integer applyType;

    /**
     * 申请保存的具体假期类型ID，非请假为空。
     */
    @ApiModelProperty("具体假期类型ID，非请假为空")
    private Long leaveTypeId;

    /**
     * 申请保存的假期类型名称快照，非请假为空。
     */
    @ApiModelProperty("假期类型名称快照，非请假为空")
    private String leaveTypeName;

    /**
     * 申请原始开始时间，上海时区，不裁剪到查询业务日。
     */
    @ApiModelProperty("申请原始开始时间，上海时区yyyy-MM-dd HH:mm")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date startTime;

    /**
     * 申请原始结束时间，上海时区，不裁剪到查询业务日。
     */
    @ApiModelProperty("申请原始结束时间，上海时区yyyy-MM-dd HH:mm")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date endTime;
}
