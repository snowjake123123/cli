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
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.Length;

import java.io.Serial;
import java.util.Date;

/**
 * 会议模板
 *
 * @author lw
 * @since 2024-10-27
 */
@TableName("co_conference_template")
@ApiModel(value = "CoConferenceTemplate对象", description = "会议模板表")
@Setter
@Getter
public class CoConferenceTemplate extends BaseModel {

    @Serial
    private static final long serialVersionUID = -6716947549643841L;

    /**
     * 模板id
     */
    @TableId(value = "template_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("模板id")
    private Long templateId;

    /**
     * 模板编号
     */
    @ApiModelProperty("模板编号")
    private String templateCode;

    @ApiModelProperty("会议主题")
    private String conferenceTheme;

    /**
     * 模板描述
     */
    @ApiModelProperty("模板描述")
    @Length(max = 200000, message = "内容长度不能超过{max}")
    private String conferenceAgenda;

    /**
     * 会议类型
     */
    @ApiModelProperty("会议类型id")
    private Long conferenceType;


    @TableField("conference_type_name")
    @ApiModelProperty("会议类型名称")
    private String conferenceTypeName;
    /**
     * 任务等级
     */
    @ApiModelProperty("会议等级")
    private Integer conferenceLevel;

    @TableField("appointment_start_time")
    @ApiModelProperty("预约开始时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date appointmentStartTime;

    @TableField("appointment_end_time")
    @ApiModelProperty("预约结束时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date appointmentEndTime;

    @TableField("conference_place")
    @ApiModelProperty("会议地点")
    private Long conferencePlace;

    @TableField("conference_place_name")
    @ApiModelProperty("会议地点")
    private String conferencePlaceName;

    @TableField(value = "moderator_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("主持人id")
    private Long moderatorId;

    @TableField("moderator_name")
    @ApiModelProperty("主持人姓名")
    private String moderatorName;
    /**
     * 是否启用 0启用 1禁用
     */
    @ApiModelProperty("是否启用 0启用 1禁用")
    private Integer enable;


    @ApiModelProperty("可见范围类型0：员工 1：岗位 2：部门")
    private Integer visibleType;
    /**
     * 是否自动生成，0否，1是
     */
    @ApiModelProperty("是否自动生成，0否，1是")
    @TableField(value = "is_auto")
    private Boolean auto;

    /**
     * 最后生成任务时间
     */
    @ApiModelProperty("最后生成任务时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date lastGenerateTime;

    /**
     * 下次生成任务时间
     */
    @ApiModelProperty("下次生成任务时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date nextGenerateTime;

    @ApiModelProperty("创建人姓名")
    @TableField("create_name")
    private String createName;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
}
