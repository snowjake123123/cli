package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsInvoicingApplicationCardCost;
import com.huake.erp.fms.entity.FmsInvoicingApplicationCardProduct;
import com.huake.erp.fms.entity.FmsInvoicingApplicationInvoiceCard;
import com.huake.erp.fms.entity.FmsInvoicingApplicationInvoiceCardDetail;
import com.huake.erp.fms.entity.FmsInvoicingApplicationRelationOrderCard;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

/**
 * 生成销项发票入参对象
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@Getter
@Setter
@ToString
@ApiModel("生成销项发票入参对象")
public class FmsOutputInvoiceNewGenerateVo {


    @ApiModelProperty("销售订单单据id")
    private Long saleOrderId;

    @ApiModelProperty("销售订单单据编号")
    private String saleOrderCode;

    @ApiModelProperty("销售订单单据编号")
    private Integer saleOrderType;

    @ApiModelProperty(value = "销售订单版本")
    private Integer saleOrderVersion;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty(value = "原币兑组织本位币的提交汇率")
    private BigDecimal saleSubmitDateRate;

    @ApiModelProperty(value = "源制单人id")
    private Long saleOrderCreatorId;

    @ApiModelProperty(value = "源制单人")
    private String saleOrderCreatorName;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "订单币别")
    private String orderCurrency;

    @ApiModelProperty(value = "本位币金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty(value = "本位币别")
    private String baseCurrency;

    @ApiModelProperty("发票类型 FmsInvoiceTypeEnum ")
    private Integer invoiceType;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("客户id")
    private Long originalCustomerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("开票名称")
    private String billingName;

    @ApiModelProperty("纳税人识别号")
    private String taxpayerNo;

    @ApiModelProperty(value = "开户行名称")
    private String depositBankName;

    @ApiModelProperty(value = "开户行账号")
    private String depositBankAccount;

    @ApiModelProperty(value = "开票地址")
    private String billingAddress;

    @ApiModelProperty(value = "联系电话")
    private String contactPhone;

    @ApiModelProperty(value = "收票邮箱")
    private String receiveEmail;

    @ApiModelProperty(value = "收票电话")
    private String receivePhone;

    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    @ApiModelProperty("源单单号")
    private String sourceOrderCode;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("源制单人")
    private String sourceCreateName;

    @ApiModelProperty("制单人id")
    private Long createBy;

    @ApiModelProperty("制单人")
    private String createName;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("销售订单产品信息")
    private FmsInvoicingApplicationRelationOrderCard card;

    @ApiModelProperty("销售订单产品信息")
    private List<FmsInvoicingApplicationCardProduct> saleOrderProducts;

    @ApiModelProperty("销售订单费用信息")
    private List<FmsInvoicingApplicationCardCost> saleOrderCosts;

    @ApiModelProperty("销售订单开票卡片信息")
    private List<FmsInvoicingApplicationInvoiceCard> saleOrderInvoiceCards;

    @ApiModelProperty("销售订单开票明细信息")
    private List<FmsInvoicingApplicationInvoiceCardDetail> saleOrderInvoiceCardDetails;
}
