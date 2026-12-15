package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 员工假期剩余数量聚合行（余额页内存回填用）。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("员工假期剩余数量聚合行")
public class HrAttBalanceRemainVo {

    /**
     * 用户ID
     */
    @ApiModelProperty("用户ID")
    private Long userId;

    /**
     * 员工档案ID，余额归属标识；无员工档案的历史账号记录为空。
     */
    @ApiModelProperty("员工档案ID，余额归属标识")
    private Long employeeId;

    /**
     * 假期类型ID（hr_att_leave_type.id）
     */
    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    /**
     * 剩余数量（分钟）=各生效批次剩余之和
     */
    @ApiModelProperty("剩余数量（分钟）=各生效批次剩余之和")
    private Integer remainMinutes;
}
