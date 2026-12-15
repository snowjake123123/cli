package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-05-26
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrEmployeeRegularPrintRespVo", description = "员工入职打印实体类")
public class HrEmployeeRegularPrintRespVo extends PrintModel {

    @ApiModelProperty("基础信息")
    private RegularBase base;

    @ApiModelProperty("审批人信息集合")
    private List<HrEmployeeRelationApprovePrintVo> approveList;

    @Getter
    @Setter
    public static class RegularBase {
        @ApiModelProperty("单据编号")
        private String regularCode;

        @ApiModelProperty("单据日期")
        private Date billDate;

        @ApiModelProperty("申请人")
        private String createName;

        @ApiModelProperty("申请人所属部门")
        private String createDeptName;

        @ApiModelProperty("审核状态")
        private Integer flowStatus;

        @ApiModelProperty("审核状态")
        private String flowStatusStr;

        @ApiModelProperty("员工姓名")
        private String employeeName;

        @ApiModelProperty("部门id")
        private Long deptId;

        @ApiModelProperty("员工所属部门")
        private String employeeDeptName;

        @ApiModelProperty("岗位id")
        private Long postId;

        @ApiModelProperty("岗位名称")
        private String postName;

        @ApiModelProperty("转正状态 1-待转正 2-已转正")
        private Integer regularStatus;

        @ApiModelProperty("转正状态 1-待转正 2-已转正")
        private String regularStatusStr;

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
    }
}
