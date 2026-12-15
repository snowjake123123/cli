package com.huake.erp.wms.vo.resp.declaration;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 申报要素产品信息返参
 *
 * @author jiangzc
 * @since 2023-06-05
 */
@Getter
@Setter
@ToString
@ApiModel("申报要素产品信息返参")
public class WmsDeclarationElementsProductResp extends WmsDeclarationProductBase {

    /**
     * 产品中文名称
     */
    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;
    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String specsCnName;
    /**
     * 海关编码
     */
    @ApiModelProperty("海关编码")
    private String customsCode;

    /**
     * 品牌名称
     */
    @ApiModelProperty("品牌名称")
    private String brandName;

    /**
     * 申报要素备注
     */
    @ApiModelProperty("申报要素备注")
    private String elementsRemark;
}
