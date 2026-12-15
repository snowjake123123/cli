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
@ApiModel(value = "PcsMyApplyListResp", description = "我的申请列表")
public class PcsMyApplyListResp implements Serializable {
    private static final long serialVersionUID = -32055971170286748L;

    @ApiModelProperty(value = "业务单据ID")
    private Long formId;

    @ApiModelProperty(value = "业务单据编码")
    private String formCode;

    @ApiModelProperty(value = "单据类型")
    private Integer billType;

    @ApiModelProperty(value = "单据名称")
    private String billName;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty(value = "最新审核时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty(value = "完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty(value = "发起人ID")
    private Long userId;

    @ApiModelProperty(value = "发起人名称")
    private String userName;

    @ApiModelProperty(value = "制单人ID")
    private Long createBy;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty(value = "部门id(所属单据)")
    private Long deptId;

    @ApiModelProperty(value = "部门名称(所属单据)")
    private String deptName;

    @ApiModelProperty(value = "待办节点名称")
    private String todoTasks;

    @ApiModelProperty(value = "待办人名称")
    private String todoUsers;

    @ApiModelProperty(value = "状态")
    private Integer flowState;

    @ApiModelProperty(value = "状态文本")
    private String flowStateText;

    @ApiModelProperty(value = "所属机构Id")
    private String orgId;

    @ApiModelProperty(value = "所属机构名称")
    private String orgName;
}
