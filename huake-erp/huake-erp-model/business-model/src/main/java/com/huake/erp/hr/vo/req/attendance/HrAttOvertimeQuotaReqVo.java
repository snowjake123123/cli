package com.huake.erp.hr.vo.req.attendance;

import java.math.BigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 加班额度规则请求。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("加班额度规则请求")
public class HrAttOvertimeQuotaReqVo {

    @NotBlank(message = "{NotBlank.HrAttOvertimeQuotaReqVo.dateType}")
    @ApiModelProperty("适用日期类型，逗号分隔：[1工作日 2休息日 3节假日]")
    private String dateType;

    @NotNull(message = "{NotNull.HrAttOvertimeQuotaReqVo.period}")
    @ApiModelProperty("累计周期：1每日 2每周 3每月")
    private Integer period;

    @NotNull(message = "{NotNull.HrAttOvertimeQuotaReqVo.limitHours}")
    @ApiModelProperty("上限（小时），0.5~240，步长 0.5")
    private BigDecimal limitHours;

    @NotNull(message = "{NotNull.HrAttOvertimeQuotaReqVo.overHandle}")
    @ApiModelProperty("超额处理：1时长不计入 2员工不可申请 3管理员收到提示")
    private Integer overHandle;
}
