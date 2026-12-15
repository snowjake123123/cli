package com.huake.erp.hr.vo.resp;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-05-19
 */
@Getter
@Setter
@ApiModel(value = "员工转正申请详情")
public class HrEmployeeRegularApplyDetailRespVo implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("申请人id")
    private Long createBy;

    @ApiModelProperty("申请人名称（当前登录人，不可编辑）")
    private String createName;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @ApiModelProperty("审核流程实例ID")
    private String instanceId;

    @ApiModelProperty("员工ID")
    private Long employeeId;

    @ApiModelProperty("员工姓名")
    private String employeeName;

    @ApiModelProperty("职级代码（预留字段）")
    private String levelCode;

    @ApiModelProperty("转正状态 1-待转正 2-已转正")
    private Integer regularStatus;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("所属部门")
    private String deptName;

    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("员工类型：1-全职 2-兼职 3-实习 4-劳务派遣 5-外包 6-退休返聘 8-顾问 9-其他")
    private Integer employeeType;

    @ApiModelProperty("入职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("计划转正日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planRegularDate;

    @ApiModelProperty("试用期")
    private String probationPeriod;

    @ApiModelProperty("申请转正日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date applyRegularDate;

    @ApiModelProperty("转正事由")
    private String regularReason;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> fileReqs;
}
