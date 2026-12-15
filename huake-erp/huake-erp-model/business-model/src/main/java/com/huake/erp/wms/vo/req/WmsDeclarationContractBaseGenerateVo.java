package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 生成报关合同基础信息入参对象
 *
 * @author jiangzc
 * @since 2023-05-26
 */

@Getter
@Setter
@ToString
@ApiModel("生成报关合同基础信息入参对象")
public class WmsDeclarationContractBaseGenerateVo {

    /**
     * 来自产品基础信息
     */
    @ApiModelProperty("客户Id")
    private Long customerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户国家ID")
    private Long customerCountryId;

    @ApiModelProperty("客户国家")
    private String customerCountryName;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("销售公司")
    private String orgName;

    /**
     * 来自拣配包装单信息
     */
    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("源制单人")
    private String sourceCreateName;

    @ApiModelProperty("选中的销售订单id")
    private Long selectedSaleOrderId;

    @ApiModelProperty("选中的销售订单类型")
    private Integer selectedSaleType;

    /**
     * 来自出运计划单
     */
    @ApiModelProperty("目的国")
    private String destinationCountry;

    @ApiModelProperty("目的国id")
    private Long destinationCountryId;

    @ApiModelProperty("目的港口ID")
    private Long destinationPortId;

    @ApiModelProperty("目的港口")
    private String destinationPort;

    @ApiModelProperty("装运港口id")
    private Long shipmentPortId;

    @ApiModelProperty("装运港口")
    private String shipmentPort;

    /**
     * 来自出口订单财务信息
     */
    @ApiModelProperty("结算方式")
    private String settlementMethodName;

    @ApiModelProperty("信用证号")
    private String creditCode;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("合同编号")
    private String contractNo;

    @ApiModelProperty("客户地址")
    private String customerAddress;

    @ApiModelProperty("运输方式id")
    private Long transportId;

    @ApiModelProperty("运输方式名称")
    private String transportName;

    @ApiModelProperty("是否工厂直发")
    private Boolean isFactoryDirect;

    @ApiModelProperty("交货日期")
    private Date deliveryDate;

    @ApiModelProperty(value = "是否报关 0 否 1 是")
    private Boolean declareCustoms;


}
