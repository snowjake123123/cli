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
@ApiModel(value = "HrEmployeeOnboardPrintRespVo", description = "员工入职打印实体类")
public class HrEmployeeOnboardPrintRespVo extends PrintModel {

    @ApiModelProperty("基础信息")
    private OnboardBase base;

    @ApiModelProperty("审批人信息集合")
    private List<HrEmployeeRelationApprovePrintVo> approveList;


    @Getter
    @Setter
    public static class OnboardBase {
        @ApiModelProperty("单据编号")
        private String onboardCode;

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

        @ApiModelProperty("入职状态：待入职、已入职、已取消")
        private Integer onboardStatus;

        @ApiModelProperty("员工姓名")
        private String employeeName;

        @ApiModelProperty("部门id")
        private Long deptId;

        @ApiModelProperty("申请人所属部门")
        private String employeeDeptName;

        @ApiModelProperty("岗位id")
        private Long postId;

        @ApiModelProperty("岗位名称")
        private String postName;

        @ApiModelProperty("联系电话")
        private String phone;

        @ApiModelProperty("联系邮箱")
        private String personalEmail;

        @ApiModelProperty("证件类型：1-居民身份证、2-港澳台通行证、3-外国人永久居留证、4-军官证/士兵证、5-驾驶证、6-其他")
        private Integer idType;

        @ApiModelProperty("证件类型：1-居民身份证、2-港澳台通行证、3-外国人永久居留证、4-军官证/士兵证、5-驾驶证、6-其他")
        private String idTypeStr;

        @ApiModelProperty("证件号码")
        private String idNo;

        @ApiModelProperty("取消原因类型：0 企业取消、1 个人取消")
        private Integer cancelReasonType;

        @ApiModelProperty("取消原因类型：0 企业取消、1 个人取消")
        private String cancelReasonTypeStr;

        @ApiModelProperty("取消详细原因")
        private String cancelDetail;

        @ApiModelProperty("入职时间")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date onboardTime;

        @ApiModelProperty("入职备注")
        private String remark;
    }
}
