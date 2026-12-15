package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 假期余额详情请求（员工详情抽屉顶部与页签集合，PRD 3.4.13.3）。
 *
 * @author lwk
 * @since 2026-09-14
 */
@Getter
@Setter
@ApiModel("假期余额详情请求")
public class HrAttBalanceDetailReqVo {

    /**
     * 员工档案ID，未关联用户的员工使用此字段定位余额。
     */
    @NotNull(message = "{NotNull.HrAttBalanceDetailReqVo.employeeId}")
    @ApiModelProperty("员工档案ID")
    private Long employeeId;
}
