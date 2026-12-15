package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.validation.SubmitGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 修改报关合同产品信息入参对象
 *
 * @author jiangzc
 * @since 2023-05-26
 */

@Getter
@Setter
@ToString
@ApiModel("修改报关合同产品信息入参对象")
public class WmsDeclarationContractProductUpdateVo {

    @ApiModelProperty("主键id")
    @NotNull(message = "{NotNull.WmsDeclarationContractProductUpdateVo.id}")
    private Long id;

    @ApiModelProperty("合同id")
    @NotNull(message = "{NotNull.WmsDeclarationContractProductUpdateVo.contractId}")
    private Long contractId;

    /**
     * 单价
     */
    @ApiModelProperty("单价")
    @NotNull(message = "{NotNull.WmsDeclarationContractProductUpdateVo.unitPrice}")
    private BigDecimal unitPrice;

    /**
     * 订单数量
     */
    @ApiModelProperty("订单数量")
    @NotNull(message = "{NotNull.WmsDeclarationContractProductUpdateVo.orderNum}")
    private BigDecimal orderNum;
    /**
     * 原产国家id
     */
    @ApiModelProperty("原产国家id")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationContractProductUpdateVo.originCountryId}")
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
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationContractProductUpdateVo.goodsSource}")
    private String goodsSource;
    /**
     * 订单备注
     */
    @ApiModelProperty("合同产品备注")
    private String contractRemark;

}
