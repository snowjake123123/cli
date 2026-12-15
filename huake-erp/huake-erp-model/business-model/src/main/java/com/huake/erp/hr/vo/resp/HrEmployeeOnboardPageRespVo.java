package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2026-05-18
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrEmployeeOnboardPageRespVo", description = "员工入职申请列表查询响应实体类")
public class HrEmployeeOnboardPageRespVo implements Serializable {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("单据编号（可跳转详情）")
    private String onboardCode;

    @ApiModelProperty("单据日期（创建日期）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("申请人")
    private Long createBy;

    @ApiModelProperty("申请人（创建人）")
    private String createName;

    @ApiModelProperty("审核状态：")
    private Integer flowStatus;

    @ApiModelProperty("入职状态：待入职/已入职/已取消")
    private Integer onboardStatus;

    @ApiModelProperty("员工姓名")
    private String employeeName;

    @ApiModelProperty("所属部门名称")
    private String deptName;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("入职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date onboardTime;
}
