package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 假期适用人员条件明细请求。
 *
 * <p>一个条件对应一个类型 + 多个值（PRD 3.4.4：多选具体值）；
 * 存储时按值拆为多行（一行一值），回显时按 group+type 聚合还原。</p>
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("假期适用人员条件明细请求")
public class HrAttLeaveScopeCondReqVo {

    @NotNull(message = "{NotNull.HrAttLeaveScopeCondReqVo.condType}")
    @ApiModelProperty("条件类型：1部门 2人员 3角色 4性别")
    private Integer condType;

    @NotEmpty(message = "{NotEmpty.HrAttLeaveScopeCondReqVo.condValues}")
    @ApiModelProperty("条件值ID列表（多选）：部门/人员/角色存ID，性别 0男 1女")
    private List<Long> condValues;
}
