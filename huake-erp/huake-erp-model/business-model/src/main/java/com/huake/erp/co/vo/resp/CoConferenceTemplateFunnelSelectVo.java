package com.huake.erp.co.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 会议模板列表响应实体类
 *
 * @author lwk
 * @version 1.0
 * @since 2025-03-04
 */
@Getter
@Setter
@ToString
@ApiModel("会议模板列表漏斗查询实体类")
public class CoConferenceTemplateFunnelSelectVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2716721645928568731L;

    @ApiModelProperty("会议模板id")
    private Long templateId;

    @ApiModelProperty("会议模板类型id")
    private Long conferenceType;

    @ApiModelProperty("会议模板类型名称")
    private String conferenceTypeName;

    @ApiModelProperty("会议模板地点id")
    private Long conferencePlace;

    @ApiModelProperty("会议模板地点名称")
    private String conferencePlaceName;

    @ApiModelProperty(value = "主持人id")
    private Long moderatorId;

    @ApiModelProperty("主持人姓名")
    private String moderatorName;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("用户名称")
    private String userName;

}
