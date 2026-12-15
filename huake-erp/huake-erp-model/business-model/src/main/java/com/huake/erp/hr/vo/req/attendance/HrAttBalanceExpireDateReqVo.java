package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 计算人工记账批次过期日期请求（弹窗选择发放日期后自动计算并只读，PRD 3.4.13.3）。
 *
 * @author lwk
 * @since 2026-09-14
 */
@Getter
@Setter
@ApiModel("计算假期余额过期日期请求")
public class HrAttBalanceExpireDateReqVo {

    /**
     * 员工档案ID，未关联用户的员工使用此字段定位余额。
     */
    @NotNull(message = "{NotNull.HrAttBalanceExpireDateReqVo.employeeId}")
    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    /**
     * 假期类型ID（hr_att_leave_type.id）
     */
    @NotNull(message = "{NotNull.HrAttBalanceExpireDateReqVo.leaveTypeId}")
    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    /**
     * 发放日期
     */
    @NotNull(message = "{NotNull.HrAttBalanceExpireDateReqVo.grantDate}")
    @ApiModelProperty("发放日期")
    private Date grantDate;
}
