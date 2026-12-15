package com.huake.erp.wms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 生成出库单 入参信息
 *
 * @author xiaokang
 * @since 2023-05-04
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class WmsOutboundDeliveryGenerateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 289341585323448381L;

    @ApiModelProperty("源单id")
    private Long sourceBillId;

    /**
     * @see BizSourceBillTypeEnum
     */
    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    @ApiModelProperty("源单编号")
    private String sourceBillCode;

    @ApiModelProperty(value = "是否报关 0 否 1 是")
    private Boolean isDeclareCustoms;

    @ApiModelProperty("跟单员id")
    private Long followerId;
    /**
     * @see BizSourceBillTypeEnum
     */
    @ApiModelProperty("订单类型")
    private Integer orderType;

    @ApiModelProperty("订单id")
    private Long orderId;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("客户原始id")
    private Long originalCustomerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("发件人id")
    private Long addresserId;

    @ApiModelProperty("发件人姓名")
    private String addresserName;

    @ApiModelProperty("制单人名称 采购退货、生产退货会有运输方案")
    private String createName;

    @ApiModelProperty("制单人id 采购退货、生产退货会有运输方案")
    private Long createBy;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("运输方案 采购退货、生产退货会有运输方案")
    private List<BizOrderTransPlan> orderTransPlans;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date shipmentDate;
    /**
     * 销售订单编号
     */
    @ApiModelProperty("销售订单编号")
    private String saleCode;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("销售订单制单人")
    private String salePreparedName;

    @ApiModelProperty("是否工厂直发")
    private Boolean isFactoryDirect;

    @ApiModelProperty("报关单证状态 0 : - ， 1 未完成， 3已完成")
    private Integer documentStatus;
    /**
     * 产品信息
     */
    private List<WmsOutboundDeliveryProduct> productList;
    /**
     * 产品sku信息
     */
    private List<WmsOutboundDeliveryProductSku> productSkuList;
}
