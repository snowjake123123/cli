package com.huake.erp.risk.model.vo.resp;

import com.huake.erp.risk.model.entity.RiskLimitOverride;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 风控-覆盖限额响应VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskLimitOverrideRespVo", description = "风控-覆盖限额响应VO")
public class RiskLimitOverrideRespVo extends RiskLimitOverride {

    @Serial
    private static final long serialVersionUID = 1179394728104937502L;

    @ApiModelProperty("覆盖对象名称（部门名/角色名/用户名）")
    private String scopeName;

    @ApiModelProperty("模块名称")
    private String moduleName;

    @ApiModelProperty("模块默认限额")
    private Integer defaultLimit;

}
