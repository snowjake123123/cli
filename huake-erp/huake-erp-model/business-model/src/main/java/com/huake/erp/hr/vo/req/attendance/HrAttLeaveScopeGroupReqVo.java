package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 假期适用人员条件组请求。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("假期适用人员条件组请求")
public class HrAttLeaveScopeGroupReqVo {

    @NotNull(message = "{NotNull.HrAttLeaveScopeGroupReqVo.groupNo}")
    @ApiModelProperty("条件组序号，组间为或")
    private Integer groupNo;

    @Valid
    @NotEmpty(message = "{NotEmpty.HrAttLeaveScopeGroupReqVo.conds}")
    @ApiModelProperty("条件明细列表（组内为且，至少一条）")
    private List<HrAttLeaveScopeCondReqVo> conds;
}
