package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.Date;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤调整用固定槽节点，与日结果 on1～off3 一一对应。
 *
 * @author lwk
 * @since 2026-11-27
 */
@Getter
@Setter
@ApiModel("考勤调整用固定槽节点")
public class HrAttRecordAdjustNodeRespVo {

    /**
     * 对应的有效节点ID；节点不可调整时为空。
     */
    @ApiModelProperty("对应的有效节点ID，不可调整时为空")
    private Long nodeId;

    /**
     * 原班次段号1至3。
     */
    @ApiModelProperty("原班次段号1至3")
    private Integer segmentNo;

    /**
     * 方向：1上班 2下班。
     */
    @ApiModelProperty("方向：1上班 2下班")
    private Integer nodeDirection;

    /**
     * 应打卡时间，跨日班次保留完整日期。
     */
    @ApiModelProperty("应打卡时间，跨日班次保留完整日期")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date scheduledTime;

    /**
     * 当前实际打卡时间，缺卡为空。
     */
    @ApiModelProperty("当前实际打卡时间，缺卡为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date actualTime;

    /**
     * 可打卡窗口开始时间。
     */
    @ApiModelProperty("可打卡窗口开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date windowStart;

    /**
     * 可打卡窗口结束时间。
     */
    @ApiModelProperty("可打卡窗口结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date windowEnd;

    /**
     * 节点判定：1正常 2迟到 3严重迟到 4旷工迟到 5早退 6缺卡，未判定或豁免时为空。
     */
    @ApiModelProperty("节点判定：1正常 2迟到 3严重迟到 4旷工迟到 5早退 6缺卡，未判定或豁免时为空")
    private Integer nodeResult;

    /**
     * 固定槽结果，与日结果对应槽一致：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常。
     */
    @ApiModelProperty("固定槽结果，与日结果对应槽一致：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer result;

    /**
     * 固定槽结果展示文本，例如严重迟到42分钟。
     */
    @ApiModelProperty("固定槽结果展示文本")
    private String resultText;

    /**
     * 是否存在管理员时间调整或遗留人工结果：0否 1是，仅用于展示，不锁定计算结果。
     */
    @ApiModelProperty("是否存在管理员时间调整或遗留人工结果：0否 1是；仅用于展示")
    private Integer adminAdjusted;

    /**
     * 是否允许调整时间：0否 1是；免卡或没有有效需卡节点时为0。
     */
    @ApiModelProperty("是否允许调整时间：0否 1是")
    private Integer adjustable;

    /**
     * 是否豁免打卡：0否 1是。
     */
    @ApiModelProperty("是否豁免打卡：0否 1是")
    private Integer exemptFlag;

    /**
     * 节点迟到分钟数。
     */
    @ApiModelProperty("节点迟到分钟数")
    private Integer lateMinutes;

    /**
     * 节点早退分钟数。
     */
    @ApiModelProperty("节点早退分钟数")
    private Integer earlyMinutes;
}
