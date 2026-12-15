package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 出差差旅报销关联。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName(value = "hr_att_travel_expense", excludeProperty = {"deleteFlag", "updateBy", "updateTime"})
@ApiModel("出差差旅报销关联")
public class HrAttTravelExpense extends HrAttApplyBaseModel {

    @ApiModelProperty("申请ID")
    private Long applyId;
    @ApiModelProperty("报销单ID")
    private Long expenseId;
    @ApiModelProperty("报销单号快照")
    private String expenseCode;
    @ApiModelProperty("单据类型快照")
    private String expenseType;
    @ApiModelProperty("报销状态快照")
    private Integer expenseStatus;
    @ApiModelProperty("是否已结算：0否 1是")
    private Integer settledFlag;
}
