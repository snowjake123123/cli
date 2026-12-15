package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2026-05-19
 */

@Getter
@Setter
@ApiModel
public class HrEmployeeRegularApplyPageRespVo implements Serializable {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("转正单据编号")
    private String regularCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("申请人")
    private Long createBy;

    @ApiModelProperty("申请人")
    private String createName;

    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @ApiModelProperty("审核流程实例ID")
    private String instanceId;

    @ApiModelProperty("转正状态 0-待转正 1-已转正")
    private Integer regularStatus;

    @ApiModelProperty("入职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("试用期")
    private String probationPeriod;

    @ApiModelProperty("计划转正日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planRegularDate;

    @ApiModelProperty("申请转正日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date applyRegularDate;

    @ApiModelProperty("员工姓名")
    private String employeeName;

    @ApiModelProperty("所属部门")
    private String deptName;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("员工类型：1-全职 2-兼职 3-实习 4-劳务派遣 5-外包 6-退休返聘 8-顾问 9-其他")
    private Integer employeeType;

}
