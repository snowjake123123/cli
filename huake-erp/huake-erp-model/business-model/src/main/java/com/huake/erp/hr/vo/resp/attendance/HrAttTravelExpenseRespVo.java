package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 出差报销关联响应。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("出差报销关联响应")
public class HrAttTravelExpenseRespVo {

    @ApiModelProperty("报销单ID")
    private Long expenseId;
    @ApiModelProperty("报销单号快照")
    private String expenseCode;
    @ApiModelProperty("单据类型快照")
    private String expenseType;
    @ApiModelProperty("报销状态快照")
    private Integer expenseStatus;
    @ApiModelProperty("是否已结算")
    private Integer settledFlag;
}
