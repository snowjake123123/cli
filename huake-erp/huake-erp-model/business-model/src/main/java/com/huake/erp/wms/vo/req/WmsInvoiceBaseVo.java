package com.huake.erp.wms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author wangkai
 * @since 2023-04-27
 */
@Accessors(chain = true)
@Builder
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsInvoiceBaseVo", description = "出运计划单基本信息入参 VO")
public class WmsInvoiceBaseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 289341585323448381L;

    /**
     * 出运计划单id
     */
    private Long invoiceId;

    /**
     * 销售订单类型 内销/出口
     *
     * @see BizSourceBillTypeEnum
     */
    private Integer saleType;
    /**
     * 销售订单id
     */
    private Long saleId;
    /**
     * 销售订单编号
     */
    private String saleCode;
    /**
     * 赠品单主单类型
     */
    private Integer giveSaleType;
    /**
     * 赠品单主单ID
     */
    private Long giveSaleId;
    /**
     * 赠品单主单编号
     */
    private String giveSaleCode;
    /**
     * 源制单人ID
     */
    private Long sourcePreparedBy;
    /**
     * 源制单人名称
     */
    private String sourcePreparedName;
    /**
     * 源单id
     */
    private Long sourceOrderId;

    /**
     * 源单编号
     */
    private String sourceOrderCode;
    /**
     * 源单类型
     */
    private Integer sourceOrderType;
    /**
     * 客户ID
     */
    private Long customerId;
    /**
     * 客户原始ID
     */
    private Long originalCustomerId;
    /**
     * 客户名称
     */
    private String customerName;
    /**
     * 国家id
     */
    private Long countryId;
    /**
     * 国家名称
     */
    private String countryName;
    /**
     * 交货日期
     */
    private Long deliveryDate;
    /**
     * 币别id
     */
    private Long currencyId;

    /**
     * 币别名称
     */
    private String currencyName;

    // 以下字段对应出口订单的交易信息，是出口订单生成时填写，内销订单无需填写
    /**
     * 目的国id
     */
    private Long destinationCountryId;

    /**
     * 目的国名称
     */
    private String destinationCountryName;

    /**
     * 目的港口id
     */
    private Long destinationPortId;

    /**
     * 目的港口名称
     */
    private String destinationPortName;

    /**
     * 装运港口id
     */
    private Long portShipmentId;

    /**
     * 装运港口名称
     */
    private String portShipmentName;

    /**
     * 是否报关 false 否 true 是
     */
    private Boolean isDeclareCustoms;

    /**
     * 是否商检 false 否 true 是
     */
    private Boolean isCommodityInspection;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date shipmentDate;

    @ApiModelProperty("跟单员id")
    private Long followerId;
}
