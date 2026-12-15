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
 * @author lwk
 * @since 2026-05-27
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrEmployeeTransferPrintRespVo", description = "员工调动打印实体类")
public class HrEmployeeTransferPrintRespVo extends PrintModel {


    @ApiModelProperty("基础信息")
    private TransferApplyBase base;

    @ApiModelProperty("审批人信息集合")
    private List<HrEmployeeRelationApprovePrintVo> approveList;

    @Getter
    @Setter
    public static class TransferApplyBase {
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

        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        @ApiModelProperty("生效日期")
        private Date effectDate;

        @ApiModelProperty("调动前部门id")
        private Long deptId;

        @ApiModelProperty("调动前部门")
        private String deptName;

        @ApiModelProperty("调动前岗位id")
        private Long postId;

        @ApiModelProperty("调动前岗位名称")
        private String postName;

        @ApiModelProperty("调后部门ID")
        private Long afterDeptId;

        @ApiModelProperty("调后部门名称")
        private String afterDeptName;

        @ApiModelProperty("调后岗位ID")
        private Long afterPostId;

        @ApiModelProperty("调后岗位名称")
        private String afterPostName;

        @ApiModelProperty("调动事由")
        private String reason;
    }
}
