package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2026-05-18
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrEmployeeOnboardCancelVo", description = "员工取消入职实体类")
public class HrEmployeeOnboardCancelVo implements Serializable {

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("取消原因类型：0 企业取消、1 个人取消")
    private Integer cancelReasonType;

    @ApiModelProperty("取消详细原因")
    private String cancelDetail;
}
