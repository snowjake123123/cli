package com.huake.erp.business.vo.resp.trace;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 采购订单跟踪-发票存根vo（采购订单对应的进项发票中核销的发票存根）
 *
 * @author jzc
 * @date 2026/09/05
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizPurchaseTraceInvoiceStubVo", description = "采购订单跟踪-发票存根vo")
public class BizPurchaseTraceInvoiceStubVo {

    @ApiModelProperty("发票存根id")
    private Long invoiceStubId;

    @ApiModelProperty("发票号码")
    private String invoiceNum;

    @ApiModelProperty("销售方名称")
    private String sellerName;

    /**
     * 存根票面价税合计，固定 CNY，不随组织本位币切换。
     */
    @ApiModelProperty("价税合计（CNY）")
    private BigDecimal totalAmount;

    @ApiModelProperty("发票原件")
    private List<BizFileResp> fileResp;

    /**
     * 本单存根核销金额，固定 CNY，不参与顶部本位币已收票统计。
     */
    @ApiModelProperty("本单核销金额（CNY）")
    private BigDecimal currentWriteOffAmount;

    @ApiModelProperty("核销人")
    private String writeOffUser;

    @ApiModelProperty("核销时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date writeOffTime;
}
