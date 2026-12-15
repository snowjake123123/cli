package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

/**
 * 取消当前组织待执行的本位币切换计划。
 *
 * @author 杨海生
 * @since 2026-10-19
 */
@Getter
@Setter
@ApiModel(value = "OrgBaseCurrencySwitchCancelReqVo", description = "取消本位币切换计划请求")
public class OrgBaseCurrencySwitchCancelReqVo {

    /**
     * 当前组织的切换记录 ID。
     */
    @NotNull
    @Positive
    @ApiModelProperty(value = "切换记录ID", required = true)
    private Long switchId;
}
