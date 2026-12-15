package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsInvoicingApplicationInvoiceCard;
import com.huake.erp.fms.entity.FmsInvoicingApplicationInvoiceCardDetail;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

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
public class FmsOutputInvoiceAppendGenerateVo {

    @ApiModelProperty("销售订单单据id")
    private Long saleOrderId;

    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    @ApiModelProperty("源单单号")
    private String sourceOrderCode;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("租户id")
    private Long orgId;

    // ---------- 开票申请单同步覆盖的开票信息（销项发票历史已生成时回写） ----------

    @ApiModelProperty("发票类型 FmsInvoiceTypeEnum: 1-数电发票，2-数电纸质发票, 3-增值税电子专用发票, 4-增值税电子普通发票, 5-增值税专用发票, 6-增值税普通发票, 7-其他票据")
    private Integer invoiceType;

    @ApiModelProperty("开票名称")
    private String billingName;

    @ApiModelProperty("纳税人识别号")
    private String taxpayerNo;

    @ApiModelProperty("开户行名称")
    private String depositBankName;

    @ApiModelProperty("开户行账号")
    private String depositBankAccount;

    @ApiModelProperty("开票地址")
    private String billingAddress;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("收票邮箱")
    private String receiveEmail;

    @ApiModelProperty("收票电话")
    private String receivePhone;


    @ApiModelProperty("销售订单开票卡片信息")
    List<FmsInvoicingApplicationInvoiceCard> saleOrderInvoiceCards;

    @ApiModelProperty("销售订单开票明细信息")
    List<FmsInvoicingApplicationInvoiceCardDetail> saleOrderInvoiceCardDetails;
}
