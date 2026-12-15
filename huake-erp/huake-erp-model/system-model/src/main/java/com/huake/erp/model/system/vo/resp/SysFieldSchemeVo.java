package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 字段方案
 *
 * @author wangkai
 * @since 2023-06-29
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysFieldSchemeVo", description = "字段方案")
public class SysFieldSchemeVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -88550322821661524L;
    /**
     * 方案ID
     */
    @ApiModelProperty(value = "方案ID")
    private Long id;

    @ApiModelProperty(value = "方案类型 1-列表 2-详情 3-其他")
    private Integer schemeType;

    @ApiModelProperty(value = "单据ID")
    private Long billId;

    @ApiModelProperty(value = "方案标识")
    private String schemeCode;

    @ApiModelProperty(value = "方案名称")
    private String schemeName;

    @ApiModelProperty(value = "菜单ID")
    private Long menuId;

    @ApiModelProperty(value = "字段模块集合")
    private List<SysFieldSchemeModuleVo> moduleList;
}
