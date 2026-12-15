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
@ApiModel(value = "HrEmployeeOnboardListSubmitVo", description = "员工入职申请列表提交实体类")
public class HrEmployeeOnboardListSubmitVo implements Serializable {

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty(value = "流程id")
    private Long instanceId;

}
