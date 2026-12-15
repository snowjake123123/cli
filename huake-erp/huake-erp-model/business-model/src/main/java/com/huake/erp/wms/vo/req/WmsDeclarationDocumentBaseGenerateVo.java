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
 * @since 2023-05-2
 */
@Getter
@Setter
@ToString
@ApiModel("生成报关单证基础信息入参对象")
public class WmsDeclarationDocumentBaseGenerateVo {

    @ApiModelProperty(value = "销售订单id（出口订单使用 ',' 拼接）")
    private String saleIds;

    @ApiModelProperty(value = "销售单号（出口订单使用 ',' 拼接）")
    private String saleNo;

    @ApiModelProperty(value = "客户id")
    private Long customerId;

    @ApiModelProperty(value = "客户原始id")
    private Long originalCustomerId;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "客户地址")
    private String customerAddress;

    @ApiModelProperty(value = "客户所在国家id")
    private Long customerCountryId;

    @ApiModelProperty(value = "客户所在国家")
    private String customerCountryName;

    @ApiModelProperty(value = "联系人")
    private String contactName;

    @ApiModelProperty(value = "联系人电话")
    private String contactPhone;

    @ApiModelProperty(value = "币别id")
    private Long currencyId;

    @ApiModelProperty(value = "币别")
    private String currencyName;

    @ApiModelProperty(value = "源单id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单编号")
    private String sourceOrderCode;

    @ApiModelProperty(value = "源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "选中的销售订单id")
    private Long selectedSaleOrderId;

    @ApiModelProperty(value = "选中的销售订单类型")
    private Integer selectedSaleType;

    @ApiModelProperty("订单金额（所有订单的金额之和?）")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("是否工厂直发")
    private Boolean isFactoryDirect;

    @ApiModelProperty("交货日期")
    private Date deliveryDate;

    @ApiModelProperty("跟单员id")
    private Long followerId;


}
