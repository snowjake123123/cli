package com.huake.erp.wms.vo.req;

import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.entity.WmsReturnOutboundDeliveryProduct;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 生成出库单 入参信息
 *
 * @author lwk
 * @since 2025-10-17
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class WmsReturnOutboundDeliveryGenerateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 289341585323448381L;

    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    /**
     * @see BizSourceBillTypeEnum
     */
    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty(value = "源制单人id")
    private Long sourceOrderPreparedBy;

    @ApiModelProperty(value = "源制单人")
    private String sourceOrderPreparedName;

    @ApiModelProperty(value = "供货商id")
    private Long supplierId;

    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty("发件人id")
    private Long addresserId;

    @ApiModelProperty("发件人姓名")
    private String addresserName;

    @ApiModelProperty("制单人名称")
    private String createName;

    @ApiModelProperty("制单人id")
    private Long createBy;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("运输方案 采购退货、生产退货会有运输方案")
    private List<BizOrderTransPlan> orderTransPlans;

    @ApiModelProperty(value = "销售订单类型：12-内销订单, 13-出口订单")
    private Integer saleType;

    @ApiModelProperty(value = "销售订单id")
    private Long saleId;
    /**
     * 销售订单编号
     */
    @ApiModelProperty("销售订单编号")
    private String saleCode;

    @ApiModelProperty(value = "销售订单制单人id")
    private Long saleCreateBy;

    @ApiModelProperty(value = "销售源制单人名称")
    private String saleCreateName;
    /**
     * 产品信息
     */
    private List<WmsReturnOutboundDeliveryProduct> productList;
}

