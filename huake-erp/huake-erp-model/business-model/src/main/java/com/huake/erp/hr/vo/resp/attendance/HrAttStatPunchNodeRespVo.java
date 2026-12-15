package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * PC 考勤统计人员日打卡节点明细。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("PC考勤统计人员日打卡节点")
public class HrAttStatPunchNodeRespVo {

    @ApiModelProperty("用户ID，用于与明细行关联")
    private Long userId;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("业务日期，用于与明细行关联")
    private Date attendanceDate;

    @ApiModelProperty("节点顺序")
    private Integer seqNo;

    @ApiModelProperty("节点名称")
    private String nodeName;

    @ApiModelProperty("节点方向：1上班 2下班")
    private Integer nodeDirection;

    @ApiModelProperty("节点场景：1正常班次 2加班")
    private Integer nodeScene;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("计划应打卡时间")
    private Date scheduledTime;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("实际打卡时间")
    private Date actualTime;

    /**
     * 应打卡节点的考勤判定，未判定或豁免时为空。
     */
    @ApiModelProperty("节点结果：1正常 2迟到 3严重迟到 4旷工迟到 5早退 6缺卡")
    private Integer nodeResult;

    /**
     * 是否豁免打卡，1表示无需打卡。
     */
    @ApiModelProperty("是否豁免打卡：0否 1是")
    private Integer exemptFlag;

    /**
     * 节点豁免原因编码。
     */
    @ApiModelProperty("节点豁免类型")
    private Integer exemptType;

    @ApiModelProperty("固定班次段结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常；原始节点为空")
    private Integer slotResult;

    @ApiModelProperty("固定班次段是否管理员调整：0否 1是；原始节点为空")
    private Integer adminAdjusted;

    @ApiModelProperty("迟到分钟数")
    private Integer lateMinutes;

    @ApiModelProperty("早退分钟数")
    private Integer earlyMinutes;
}
