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
 * 会议列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString
@ApiModel("会议列表响应实体类")
public class CoConferencePageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -8555149243229318921L;

    @ApiModelProperty("会议id")
    private Long id;

    @ApiModelProperty("会议编号")
    private String code;

    @ApiModelProperty("会议主题")
    private String conferenceTheme;

    @ApiModelProperty("会议状态")
    private Integer status;

    @ApiModelProperty("会议类型id")
    private Long conferenceType;

    @ApiModelProperty("会议类型名称")
    private String conferenceTypeName;

    @ApiModelProperty("预约开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date appointmentStartTime;

    @ApiModelProperty("预约结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date appointmentEndTime;

    @ApiModelProperty("会议等级")
    private Long conferenceLevel;

    @ApiModelProperty("会议地点id")
    private Long conferencePlace;

    @ApiModelProperty("会议地点名称")
    private String conferencePlaceName;

    @ApiModelProperty(value = "主持人id", hidden = true)
    private Long moderatorId;

    @ApiModelProperty("主持人姓名")
    private String moderatorName;

    @ApiModelProperty("参会人员")
    private String confereeNameStr;

    @ApiModelProperty("参会部门")
    private String deptNameStr;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

}
