package com.huake.erp.co.vo.resp;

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
 * 会议基础信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString
@ApiModel("会议基础信息响应实体类")
public class CoConferenceBaseRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -2755385793573915090L;

    @ApiModelProperty("会议id")
    private Long id;

    @ApiModelProperty("会议编号")
    private String code;

    @ApiModelProperty("会议状态")
    private Integer status;

    @ApiModelProperty("会议类型")
    private Long conferenceType;

    @ApiModelProperty("会议类型名称")
    private String conferenceTypeName;

    @ApiModelProperty("会议主题")
    private String conferenceTheme;

    @ApiModelProperty("会议地点")
    private Long conferencePlace;

    @ApiModelProperty("会议地点名称")
    private String conferencePlaceName;

    @ApiModelProperty("会议内容")
    private String content;

    @ApiModelProperty("主持人id")
    private Long moderatorId;

    @ApiModelProperty("主持人姓名")
    private String moderatorName;

    @ApiModelProperty(value = "会议时间格式化", hidden = true)
    private String forMatConferenceTime;

    @ApiModelProperty("预约时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date appointmentTime;

    @ApiModelProperty("是否通知，0：未通知，1：已通知")
    private Integer notice;

    @ApiModelProperty("是否是周期会议")
    private Boolean period;

    @ApiModelProperty("会议开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date meetingStartTime;

    @ApiModelProperty("会议结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date meetingEndTime;

    @ApiModelProperty("周或月; 0：周，1：月")
    private Integer weekOrMonth;

    @ApiModelProperty("周标识（每几周）")
    private Integer weekIdentity;

    @ApiModelProperty("日期标识;用来记录周一到周天或1日到31日（每周多天以逗号分隔）")
    private String dateIdentity;

    @ApiModelProperty("二维码")
    private String qrCode;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

}
