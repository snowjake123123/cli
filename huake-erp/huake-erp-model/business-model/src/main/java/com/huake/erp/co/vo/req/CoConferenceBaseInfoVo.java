package com.huake.erp.co.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 会议基础信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString
@ApiModel("会议基础信息实体类")
public class CoConferenceBaseInfoVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 364519933885996626L;

    @ApiModelProperty("会议编号")
    private String code;

    @ApiModelProperty("会议类型id")
    private Long conferenceType;

    @ApiModelProperty("会议类型名称")
    private String conferenceTypeName;

    @ApiModelProperty("会议等级")
    private Integer conferenceLevel;

    @ApiModelProperty("会议主题")
    private String conferenceTheme;

    @ApiModelProperty("会议地点id")
    private Long conferencePlace;

    @ApiModelProperty("会议地点")
    private String conferencePlaceName;

    @ApiModelProperty("提前提醒分钟数")
    private Integer earlyRemindMinute;

    @ApiModelProperty("会议议程")
    private String conferenceAgenda;

    @ApiModelProperty("主持人id")
    private Long moderatorId;

    @ApiModelProperty("主持人姓名")
    private String moderatorName;

    @ApiModelProperty("预约开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date appointmentStartTime;

    @ApiModelProperty("预约结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date appointmentEndTime;

    @ApiModelProperty("来源：0 ：新增， 1：自动生成")
    private Integer source;

    @ApiModelProperty("会议模板id")
    private Long templateId;
}
