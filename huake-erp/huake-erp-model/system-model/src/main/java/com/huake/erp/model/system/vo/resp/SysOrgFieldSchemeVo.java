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
@ApiModel(value = "sysOrgFieldSchemeVo", description = "公司字段方案")
public class SysOrgFieldSchemeVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 115649881710712859L;
    /**
     * 方案ID
     */
    @ApiModelProperty(value = "方案ID")
    private Long id;

    @ApiModelProperty(value = "方案名称")
    private String schemeName;
    
    @ApiModelProperty(value = "方案编码")
    private String schemeCode;

    @ApiModelProperty(value = "菜单ID")
    private Long menuId;

    @ApiModelProperty(value = "字段集合")
    private List<SysOrgFieldSimpleVo> fieldList;
}
