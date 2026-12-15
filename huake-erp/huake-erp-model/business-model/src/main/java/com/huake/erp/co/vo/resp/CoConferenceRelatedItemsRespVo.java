package com.huake.erp.co.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 纪要/决议/复盘 详情信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString
@ApiModel("纪要、决议、复盘 详情信息实体类")
public class CoConferenceRelatedItemsRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 9009281936382662629L;

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("编号")
    private String code;

    @ApiModelProperty("签发状态")
    private Integer status;

    @ApiModelProperty("文件类型 1：纪要2：决议3：复盘")
    private Integer docType;

    @ApiModelProperty("会议id")
    private Long conferenceId;

    @ApiModelProperty("会议主题")
    private String conferenceTheme;

    @ApiModelProperty("内容")
    private String content;

    @ApiModelProperty("签发人")
    private Long signerBy;

    @ApiModelProperty("签发人姓名")
    private String signerName;

    @ApiModelProperty("电子签章")
    private Long eSignature;

    @ApiModelProperty("电子签章路径")
    private String eSignaturePath;

    @ApiModelProperty("签发日期")
    private Date signerTime;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("会议信息")
    private CoConferenceRespVo conferenceRespVo;

}
