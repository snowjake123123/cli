package com.huake.erp.model.workflow.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * @author wangkai
 * @since 2023-03-08
 */
@Data
@ToString
@ApiModel(value = "PcsAppRecordResp", description = "审核记录")
public class PcsAppRecordResp implements Serializable {
    private static final long serialVersionUID = -32055971170286748L;

    @ApiModelProperty(value = "节点名称")
    private String displayName;

    @ApiModelProperty(value = "开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "审核日期")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date appTime;

    @ApiModelProperty(value = "审核人")
    private String appUser;

    @ApiModelProperty(value = "审核人Id")
    private Long appUserId;

    @ApiModelProperty(value = "审核结果")
    private String appResult;

    @ApiModelProperty(value = "审核意见")
    private String comment;
    
    @ApiModelProperty(value = "转交对象")
    private String transferUser;
}
