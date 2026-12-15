package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("co_conference_base_info")
@ApiModel("会议基础信息实体类")
public class CoConferenceBaseInfo extends BaseModel {

    @Serial
    private static final long serialVersionUID = -8478133555630052765L;


    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("会议id")
    private Long id;

    @TableField("code")
    @ApiModelProperty("会议编号")
    private String code;

    @TableField("status")
    @ApiModelProperty("会议状态")
    private Integer status;

    @TableField("conference_type")
    @ApiModelProperty("会议类型id")
    private Long conferenceType;

    @TableField("conference_type_name")
    @ApiModelProperty("会议类型名称")
    private String conferenceTypeName;

    @TableField("conference_level")
    @ApiModelProperty("会议等级")
    private Integer conferenceLevel;

    @TableField("conference_theme")
    @ApiModelProperty("会议主题")
    private String conferenceTheme;

    @TableField("conference_place")
    @ApiModelProperty("会议地点")
    private Long conferencePlace;

    @TableField("conference_place_name")
    @ApiModelProperty("会议地点")
    private String conferencePlaceName;

    @ApiModelProperty("提前提醒分钟数")
    private Integer earlyRemindMinute;

    @TableField("conference_agenda")
    @ApiModelProperty("会议议程")
    private String conferenceAgenda;

    @TableField("moderator_id")
    @ApiModelProperty("主持人id")
    private Long moderatorId;

    @TableField("moderator_name")
    @ApiModelProperty("主持人姓名")
    private String moderatorName;

    @TableField("appointment_start_time")
    @ApiModelProperty("预约开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date appointmentStartTime;

    @TableField("appointment_end_time")
    @ApiModelProperty("预约结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date appointmentEndTime;

    @TableField("is_notice")
    @ApiModelProperty("是否通知，0：未通知，1：已通知")
    private Integer notice;

    @TableField(value = "meeting_start_time", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("实际开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date meetingStartTime;

    @TableField(value = "meeting_end_time", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("实际结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date meetingEndTime;

    @TableField("template_id")
    @ApiModelProperty("模板id")
    private Long templateId;

    @TableField("source")
    @ApiModelProperty("来源：0 ：新增， 1：自动生成")
    private Integer source;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("创建人姓名")
    @TableField("create_name")
    private String createName;

    @ApiModelProperty("取消原因")
    private String cancelReason;

    @ApiModelProperty("取消操作人")
    private Long cancelBy;

    @TableField(exist = false)
    @ApiModelProperty("自动开始or结束 开始 0， 结束1")
    private Integer autoType;

}
