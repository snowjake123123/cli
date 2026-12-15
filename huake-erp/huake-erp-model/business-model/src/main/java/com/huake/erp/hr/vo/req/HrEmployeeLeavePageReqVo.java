package com.huake.erp.hr.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 员工离职分页查询参数
 *
 * @author lwk
 * @since 2026-05-18
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("员工离职分页查询参数")
public class HrEmployeeLeavePageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 9082356656709223555L;

    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("日期类型 1:单据日期,2:离职日期")
    private Integer dateType;

    @ApiModelProperty("申请人ID")
    private List<Long> applicantIds;

    @ApiModelProperty("员工ID")
    private List<Long> employeeIds;

    @ApiModelProperty("部门ID")
    private List<Long> deptIds;

    @ApiModelProperty("岗位ID")
    private List<Long> postIds;

    @ApiModelProperty("审批状态")
    private List<Integer> flowStatus;

    @ApiModelProperty("离职状态")
    private List<Integer> leaveStatus;

    @ApiModelProperty("员工类型")
    private List<Integer> employeeTypes;

    @ApiModelProperty("离职前员工状态")
    private List<Integer> employeeStatus;

    @ApiModelProperty("离职原因")
    private List<String> leaveReasons;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
