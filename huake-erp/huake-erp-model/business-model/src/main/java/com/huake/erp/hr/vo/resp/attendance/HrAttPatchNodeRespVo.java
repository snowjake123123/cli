package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 补卡可补节点响应。
 *
 * <p>对应 PRD「异常节点」单选列表：展示该日可补的上班或下班节点、应打卡时间和当前结果。
 * nodeId 与 shouldTime 必须原样回传补卡保存入参。</p>
 *
 * @author lwk
 * @since 2026-09-29
 */
@Getter
@Setter
@ApiModel("补卡可补节点")
public class HrAttPatchNodeRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("节点ID，关联 hr_att_day_node.id")
    private Long nodeId;

    @ApiModelProperty("节点名称")
    private String nodeName;

    @ApiModelProperty("节点方向：1上班 2下班")
    private Integer nodeDirection;

    /**
     * 节点场景，仅供服务端派生普通或加班名称。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Integer nodeScene;

    @ApiModelProperty("应打卡时间，补卡落账定位键")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date shouldTime;

    @ApiModelProperty("节点当前结果")
    private Integer nodeResult;

    @ApiModelProperty("节点当前结果名称")
    private String nodeResultName;

    @ApiModelProperty("实际打卡时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date actualTime;

    @ApiModelProperty("迟到分钟数")
    private Integer lateMinutes;

    @ApiModelProperty("早退分钟数")
    private Integer earlyMinutes;

    @ApiModelProperty("该节点唯一可用补卡类型：1缺卡 2迟到 3早退 4正常")
    private Integer patchType;

    @ApiModelProperty("补卡时间默认值，取应打卡时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date defaultPatchTime;

    /**
     * 目标节点最早可选补卡分钟，包含该分钟。
     */
    @ApiModelProperty("补卡窗口开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date patchWindowStart;

    /**
     * 目标节点最晚可选补卡分钟，包含该分钟。
     */
    @ApiModelProperty("补卡窗口结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date patchWindowEnd;

    /**
     * 当前节点或人员日采用的考勤组版本主键，不是稳定组主档ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

}
