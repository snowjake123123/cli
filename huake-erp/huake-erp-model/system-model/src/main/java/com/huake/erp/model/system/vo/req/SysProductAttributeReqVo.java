package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 产品属性表(SysProductAttributeReqVo)筛选条件
 *
 * @author kimi
 * @since 2022-12-22
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysProductAttributeReqVo", description = "产品属性表-筛选条件")
public class SysProductAttributeReqVo extends PageVO {
    private static final long serialVersionUID = -5333258895207234065L;

    /**
     * 产品名称id
     */
    @ApiModelProperty("产品名称id")
    private Long productNameId;
    /**
     * 产品名称
     */
    @ApiModelProperty("产品名称")
    private String productName;
    /**
     * 产品型号
     */
    @ApiModelProperty("产品型号")
    private String productModel;
    /**
     * 启用禁用标志 0启用1禁用
     */
    @ApiModelProperty("启用禁用标志 0启用1禁用")
    private Integer attributeStatus;

}

