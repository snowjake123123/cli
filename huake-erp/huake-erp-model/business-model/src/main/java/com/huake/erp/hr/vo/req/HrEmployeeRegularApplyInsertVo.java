package com.huake.erp.hr.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-05-19
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrEmployeeRegularApplyInsertVo", description = "员工转正申请新增实体类")
public class HrEmployeeRegularApplyInsertVo implements Serializable {

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("审核状态")
    private String flowStatus;

    @ApiModelProperty("审核流程实例ID")
    private Long instanceId;

    @TableField("employee_id")
    private Long employeeId;

    @TableField("employee_name")
    private String employeeName;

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
    private List<BizFileReq> fileReqs;

}
