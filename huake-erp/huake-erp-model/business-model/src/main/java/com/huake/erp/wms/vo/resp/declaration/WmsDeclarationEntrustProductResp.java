package com.huake.erp.wms.vo.resp.declaration;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 报关委托书产品信息返参
 *
 * @author jiangzc
 * @since 2023-06-03
 */
@Getter
@Setter
@ToString
@ApiModel("报关委托书产品信息返参")
public class WmsDeclarationEntrustProductResp extends WmsDeclarationProductBase {

    /**
     * 产品英文名称
     */
    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    /**
     * 产品英文型号
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;
    /**
     * 产品英文规格
     */
    @ApiModelProperty("产品中文规格")
    private String specsCnName;
    /**
     * 原产国家
     */
    @ApiModelProperty("原产国家")
    private String originCountry;
    /**
     * 境内货源地
     */
    @ApiModelProperty("境内货源地")
    private String goodsSource;
    /**
     * 报关委托书产品备注
     */
    @ApiModelProperty("报关委托书产品备注")
    private String entrustRemark;
    /**
     * 海关编码
     */
    @ApiModelProperty(value = "海关编码")
    private String customsCode;
}
