package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

/**
 * 拣配包装单生成入参
 *
 * @author jiangzc
 * @since 2023-05-04
 */

@Setter
@Getter
@ToString
@ApiModel("拣配包装单生成入参")
public class WmsPackingGenerateReq {

    @ApiModelProperty(value = "源单信息")
    private SourceInfo sourceInfo;

    @ApiModelProperty(value = "产品信息列表")
    private List<ProductInfo> productInfos;

    /**
     * 拣配包装单生成-基础信息参数
     *
     * @since 2023-05-04
     */
    @Setter
    @Getter
    @ToString
    @ApiModel("基础信息参数")
    public static class SourceInfo {
        /**
         * 源单id
         *
         * @since 2023-05-04
         */
        @ApiModelProperty("源单id")
        private Long sourceOrderId;
        /**
         * 源单编号
         */
        @ApiModelProperty("源单编号")
        private String sourceOrderCode;

        /**
         * 源制单人
         */
        @ApiModelProperty("源制单人")
        private Long sourcePreparedBy;
        /**
         * 源制单人名称
         */
        @ApiModelProperty("源制单人名称")
        private String sourcePreparedName;

        @ApiModelProperty("是否工厂直发")
        private Boolean isFactoryDirect;

        @ApiModelProperty("工厂发货单id")
        private Long noticeId;

        /**
         * 唛头相关销售订单id
         */
        @ApiModelProperty("唛头相关销售订单id")
        private Long markSourceOrderId;

        /**
         * 唛头相关销售订单类型
         */
        @ApiModelProperty("唛头相关销售订单类型")
        private Integer markSourceOrderType;

        @ApiModelProperty
        private Long afterSalesOrderId;

        @ApiModelProperty("跟单员id")
        private Long followerId;
    }

    /**
     * 拣配包装单生成-产品相关参数
     *
     * @since 2023-05-04
     */
    @Setter
    @Getter
    @ToString
    @ApiModel("产品相关参数")
    public static class ProductInfo {

        @ApiModelProperty(value = "spu快照id")
        private Long spuSnapshotId;
        /**
         * 产品id
         */
        @ApiModelProperty("产品id，用于查询产品库存相关信息")
        private Long pdId;
        /**
         * 订单数量
         */
        @ApiModelProperty("订单数量")
        private BigDecimal orderNum;
        /**
         * 计量单位
         */
        @ApiModelProperty("计量单位")
        private String meterUnitName;
        /**
         * 通知单id
         */
        private Long noticeId;
        /**
         * 销售订单id
         */
        @ApiModelProperty("销售订单id")
        private Long saleOrderId;
        /**
         * 销售订单单号
         */
        @ApiModelProperty("销售订单单号")
        private String saleOrderCode;

        /**
         * 销售订单单号
         */
        @ApiModelProperty("销售订单类型")
        private Integer saleOrderType;
        /**
         * 源制单人名称
         */
        @ApiModelProperty("销售订单制单人")
        private Long salePreparedBy;
        /**
         * 源制单人名称
         */
        @ApiModelProperty("销售订单制单人")
        private String salePreparedName;

        /**
         * 产品SKU信息列表
         */
        @ApiModelProperty("产品SKU信息列表")
        private List<ProductSkuInfo> skuList;

    }

    /**
     * 拣配包装单生成-产品SKU相关参数
     *
     * @since 2023-05-04
     */
    @Setter
    @Getter
    @ToString
    @ApiModel("产品SKU相关参数")
    public static class ProductSkuInfo {

        @ApiModelProperty(value = "sku快照id")
        private Long skuSnapshotId;
        /**
         * 发货数量
         */
        @ApiModelProperty("发货数量（应发数量）")
        private BigDecimal sendNum;
        /**
         * 工厂直发数量
         */
        @ApiModelProperty("工厂直发数量")
        private BigDecimal directDeliveryNum;
        /**
         * 非工厂直发数量
         */
        @ApiModelProperty("非工厂直发数量")
        private BigDecimal nonDirectDeliveryNum;

        @ApiModelProperty("标品数量")
        private BigDecimal normalQuantity;

        @ApiModelProperty("赠品数量")
        private BigDecimal giveawayQuantity;

    }

}
