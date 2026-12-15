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
 * @since 2026-05-27
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrEmployeeLeavePrintRespVo", description = "员工离职打印实体类")
public class HrEmployeeLeavePrintRespVo extends PrintModel {

    @ApiModelProperty("基础信息")
    private LeaveApplyBase base;

    @ApiModelProperty("审批人信息集合")
    private List<HrEmployeeRelationApprovePrintVo> approveList;

    @Getter
    @Setter
    public static class LeaveApplyBase {

        @ApiModelProperty("单据编号")
        private String code;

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

        @ApiModelProperty("所属部门")
        private String deptName;

        @ApiModelProperty("岗位id")
        private Long postId;

        @ApiModelProperty("岗位名称")
        private String postName;

        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        @ApiModelProperty("离职日期")
        private Date leaveDate;

        @ApiModelProperty("离职原因，存储文本")
        private String leaveReason;

        @ApiModelProperty("离职原因详情，存储文本")
        private String reasonDetail;

        @ApiModelProperty("离职前员工状态")
        private Integer employeeStatus;

        @ApiModelProperty("离职前员工状态")
        private String employeeStatusStr;

        @ApiModelProperty("工作交接人")
        private String handoversStr;

        @ApiModelProperty("离职备注")
        private String remark;
    }

}
