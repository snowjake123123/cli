package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 出差报销关联保存参数，仅 expenseId 参与写入，兼容保留的快照字段不予采信。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("出差报销关联保存参数")
public class HrAttTravelExpenseReqVo {

    @ApiModelProperty("报销单ID")
    private Long expenseId;

    @ApiModelProperty("报销单号快照")
    private String expenseCode;

    @ApiModelProperty("报销单类型快照")
    private String expenseType;

    @ApiModelProperty("报销单状态快照")
    private Integer expenseStatus;

    @ApiModelProperty("是否已结算")
    private Integer settledFlag;
}
