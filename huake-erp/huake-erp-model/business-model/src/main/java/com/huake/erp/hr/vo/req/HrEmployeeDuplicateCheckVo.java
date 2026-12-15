package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 员工离职分页查询参数
 *
 * @author lwk
 * @since 2026-05-18
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("员工离职/调动重复校验参数Vo")
public class HrEmployeeDuplicateCheckVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7278377312062941107L;
    /**
     * 员工id
     */
    @ApiModelProperty("员工id")
    private Long employeeId;
    /**
     * 离职id
     */
    @ApiModelProperty("离职id")
    private Long id;
}
