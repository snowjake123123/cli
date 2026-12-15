package com.huake.erp.co.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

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
@ApiModel("会议列表漏斗查询实体类")
public class CoConferenceFunnelSelectVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8090307588408089048L;

    @ApiModelProperty("会议id")
    private Long id;

    @ApiModelProperty("会议类型id")
    private Long conferenceType;

    @ApiModelProperty("会议类型名称")
    private String conferenceTypeName;

    @ApiModelProperty("会议地点id")
    private Long conferencePlace;

    @ApiModelProperty("会议地点名称")
    private String conferencePlaceName;

    @ApiModelProperty(value = "主持人id")
    private Long moderatorId;

    @ApiModelProperty("主持人姓名")
    private String moderatorName;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("类型")
    private Integer deptOrUsrType;

    @ApiModelProperty("创建人")
    private Long deptOrUsrId;

    @ApiModelProperty("创建人姓名")
    private String deptOrUsrName;


}
