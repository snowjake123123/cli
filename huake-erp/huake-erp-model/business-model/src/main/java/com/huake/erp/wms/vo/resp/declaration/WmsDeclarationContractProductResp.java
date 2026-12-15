package com.huake.erp.wms.vo.resp.declaration;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 报关合同产品信息返参
 *
 * @author jiangzc
 * @since 2023-05-28
 */
@Getter
@Setter
@ToString
@ApiModel("报关合同产品信息返参")
public class WmsDeclarationContractProductResp extends WmsDeclarationProductBase {

    /**
     * 销售订单id
     */
    @ApiModelProperty("销售订单id")
    private Long sourceSalesOrderId;
    /**
     * 销售订单编码
     */
    @ApiModelProperty("销售订单编码")
    private String sourceSalesOrderCode;

    /**
     * 产品英文名称
     */
    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    /**
     * 产品英文名称
     */
    @ApiModelProperty("产品英文名称")
    private String pdEnName;

    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    /**
     * 产品英文型号
     */
    @ApiModelProperty("产品英文型号")
    private String pdEnModel;
    /**
     * 产品中文规格
     */
    @ApiModelProperty("产品中文规格")
    private String specsCnName;

    /**
     * 产品英文规格
     */
    @ApiModelProperty("产品英文规格")
    private String specsEnName;

    /**
     * 原产国家id
     */
    @ApiModelProperty("原产国家id")
    private Long originCountryId;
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
     * 合同备注
     */
    @ApiModelProperty("合同备注")
    private String contractRemark;


}
