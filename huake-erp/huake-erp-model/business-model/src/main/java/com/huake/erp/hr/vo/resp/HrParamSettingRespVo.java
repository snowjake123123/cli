package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2026-04-14
 */
@Getter
@Setter
@ApiModel("HrParamSettingRespVo")
public class HrParamSettingRespVo implements Serializable {

    @ApiModelProperty("参数ID")
    private Long paramId;

    @ApiModelProperty("模块ID")
    private Long moduleId;

    @ApiModelProperty("菜单名称")
    private String menuName;

    @ApiModelProperty("菜单KEY")
    private String menuKey;

    @ApiModelProperty("参数键")
    private String paramKey;

    @ApiModelProperty("参数标题")
    private String paramLabel;

    @ApiModelProperty("参数子标题/说明")
    private String paramSubLabel;

    @ApiModelProperty("参数类型 ")
    private Integer paramValueType;

    @ApiModelProperty("参数值（组织优先，无则默认）")
    private String paramValue;

    @ApiModelProperty("排序号")
    private Integer paramOrder;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
