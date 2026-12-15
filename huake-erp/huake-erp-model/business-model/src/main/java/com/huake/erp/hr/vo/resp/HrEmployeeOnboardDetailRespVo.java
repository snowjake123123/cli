package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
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
 * @since 2026-05-18
 */
@Getter
@Setter
@ToString
@ApiModel(value = "员工入职申请详情")
public class HrEmployeeOnboardDetailRespVo implements Serializable {


    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("单据日期（默认当前日期，不可编辑）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("申请人id")
    private Long createBy;

    @ApiModelProperty("申请人名称（当前登录人，不可编辑）")
    private String createName;

    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @ApiModelProperty("入职状态：待入职、已入职、已取消")
    private Integer onboardStatus;

    @ApiModelProperty("员工姓名（必填）")
    private String employeeName;

    @ApiModelProperty("联系电话（必填）")
    private String phone;

    @ApiModelProperty("联系邮箱（必填，格式校验）")
    private String personalEmail;

    @ApiModelProperty("证件类型：1-居民身份证、2-港澳台通行证、3-外国人永久居留证、4-军官证/士兵证、5-驾驶证、6-其他（默认1）")
    private Integer idType;

    @ApiModelProperty("证件号码（必填）")
    private String idNo;

    @ApiModelProperty("所属部门ID")
    private Long deptId;

    @ApiModelProperty("所属部门名称")
    private String deptName;

    @ApiModelProperty("岗位ID")
    private Long postId;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("入职时间（必填）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date onboardTime;

    @ApiModelProperty("入职备注（最多500字符）")
    private String remark;

    @ApiModelProperty("取消原因类型：0 企业取消、1 个人取消")
    private Integer cancelReasonType;

    @ApiModelProperty("取消详细原因")
    private String cancelDetail;


    @ApiModelProperty("附件信息")
    private List<BizFileResp> fileReqs;

}
