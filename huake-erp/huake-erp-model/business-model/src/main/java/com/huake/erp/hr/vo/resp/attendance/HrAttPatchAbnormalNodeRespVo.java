package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 补卡可补异常节点展示项。
 *
 * @author sunxk
 * @since 2026-10-08
 */
@Getter
@Setter
@ApiModel("补卡可补异常节点展示项")
public class HrAttPatchAbnormalNodeRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("打卡节点标识（打卡节点主键）")
    private String nodeId;

    @ApiModelProperty("节点名称")
    private String nodeName;

    @ApiModelProperty("节点方向：1上班 2下班")
    private Integer nodeDirection;

    @ApiModelProperty("计划应打卡时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date scheduledTime;

    @ApiModelProperty("节点结果：2迟到 3严重迟到 4旷工迟到 5早退 6缺卡")
    private Integer nodeResult;

    @ApiModelProperty("补卡类型大类：1缺卡 2迟到 3早退 4正常")
    private Integer patchType;

    @ApiModelProperty("可打卡窗口开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date windowStart;

    @ApiModelProperty("可打卡窗口结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date windowEnd;

    @ApiModelProperty("迟到分钟数")
    private Integer lateMinutes;

    @ApiModelProperty("早退分钟数")
    private Integer earlyMinutes;
}
