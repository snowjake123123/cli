package com.huake.erp.risk.model.vo.resp;

import com.huake.erp.risk.model.entity.RiskModule;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 风控-受控模块响应VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskModuleRespVo", description = "风控-受控模块响应VO")
public class RiskModuleRespVo extends RiskModule {

    @Serial
    private static final long serialVersionUID = 1179394728104937501L;

    @ApiModelProperty("菜单名称")
    private String menuName;

    @ApiModelProperty("菜单路径")
    private String menuPath;

    @ApiModelProperty("上级菜单名称")
    private String parentMenuName;

    @ApiModelProperty("该模块已配置的覆盖限额条数")
    private Integer overrideCount;

    @ApiModelProperty("该模块已配置的白名单条数")
    private Integer whitelistCount;

}
