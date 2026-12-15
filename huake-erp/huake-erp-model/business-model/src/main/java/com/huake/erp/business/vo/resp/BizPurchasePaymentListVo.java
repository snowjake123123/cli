package com.huake.erp.business.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * @author lwk
 */
@Getter
@Setter
public class BizPurchasePaymentListVo {
    @ApiModelProperty("付款申请单id")
    private Long applyBillId;

    @ApiModelProperty("单据编号")
    private String applyBillCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date applyBillDate;

    @ApiModelProperty("单据状态")
    private Integer applyBillStatus;

    @ApiModelProperty("申请总额")
    private BigDecimal applyTotalAmount;

    @ApiModelProperty("币别id")
    private Long applyCurrencyId;

    @ApiModelProperty("币别名称")
    private String applyCurrencyName;

    @ApiModelProperty("付款状态（仅在列表展示）")
    private Integer applyPaymentStatus;

    @ApiModelProperty("付款申请单制单人")
    private String applyCreateName;

    @ApiModelProperty(value = "付款单关联订单id", hidden = true)
    private Long paymentRelationId;

    @ApiModelProperty(value = "付款单关联订单申请金额", hidden = true)
    private BigDecimal paymentRelationAmount;

    @ApiModelProperty("付款单单据id")
    private Long paymentBillId;

    @ApiModelProperty("付款单单据编号")
    private String paymentBillCode;

    @ApiModelProperty("付款单单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentBillDate;

    @ApiModelProperty("付款单单据状态;1：未完成，2：执行中，3：已完成，4：已作废")
    private Integer paymentBillStatus;

    @TableField("payment_time")
    @ApiModelProperty("付款单付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentTime;

    @TableField("payable_amount")
    @ApiModelProperty("付款单应付总额")
    private BigDecimal payableAmount;

    @TableField("currency_id")
    @ApiModelProperty("付款单应付总额币别id")
    private Long payableCurrencyId;

    @TableField("currency_name")
    @ApiModelProperty("付款单应付总额币别名称")
    private String payableCurrencyName;

    @TableField("actually_amount")
    @ApiModelProperty("付款单实付总额")
    private BigDecimal actuallyAmount;

    @ApiModelProperty("付款单总额币别id")
    private Long actuallyCurrencyId;

    @ApiModelProperty("付款单总额币别名称")
    private String actuallyCurrencyName;

    @ApiModelProperty("付款单银行账户名称（收款账户）")
    private String accountName;

    @ApiModelProperty("付款单银行账户卡号（收款账号）")
    private String bankAccount;

    @ApiModelProperty("付款单制单人")
    private String paymentBillCreateName;
    /**
     * 是否红单 0 否 1 是
     */
    @ApiModelProperty(value = "是否红单 0 否 1 是")
    private Boolean isRedBill;

    @ApiModelProperty("水单附件信息集合")
    private List<BizFileResp> bizFileRespList;
}
