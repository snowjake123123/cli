package com.huake.erp.hr.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 员工离职新增修改参数
 *
 * @author lwk
 * @since 2026-05-18
 */
@Data
@ApiModel("员工离职新增修改参数")
public class HrEmployeeLeaveUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7890995015539983341L;

    @ApiModelProperty("申请ID")
    private Long id;

    @ApiModelProperty("单据日期")
    private Date billDate;

    @ApiModelProperty("员工ID")
    private Long employeeId;

    @ApiModelProperty("员工姓名")
    private String employeeName;

    @ApiModelProperty("员工类型：1-全职 2-兼职 3-实习 4-劳务派遣 5-外包 6-退休返聘 7-顾问 8-其他")
    private Integer employeeType;

    @ApiModelProperty("岗位ID")
    private Long postId;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("离职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date leaveDate;

    @ApiModelProperty("离职原因")
    private String leaveReason;

    @ApiModelProperty("离职详情")
    private String reasonDetail;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("审批模型ID")
    private Long instanceId;

    @ApiModelProperty("交接人员工ID列表")
    private List<Long> handoverEmployeeIds;

    @ApiModelProperty("附件")
    private List<BizFileReq> fileReqs;
}
