package com.huake.erp.fms.vo.resp;


import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 发票存根源单核销入参(FmsInvoiceStubWriteOffSourceOrderVo)
 *
 * @author kimi
 * @since 2026-06-11
 */
@Setter
@Getter
public class FmsInvoiceStubWriteOffSourceOrderVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 关联发票类型：1进项发票 2销项发票
     */
    @ApiModelProperty("关联发票类型：1进项发票 2销项发票")
    private Integer sourceInvoiceType;

    /**
     * 关联进项或销项发票ID
     */
    @ApiModelProperty("关联进项或销项发票ID")
    private Long sourceInvoiceId;

    /**
     * 关联进项或销项发票单据编号
     */
    @ApiModelProperty("关联进项或销项发票单据编号")
    private String sourceInvoiceCode;

    /**
     * 源单ID
     */
    @ApiModelProperty("源单ID")
    private Long sourceOrderId;

    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    /**
     * 源单类型
     */
    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    /**
     * 源制单人ID
     */
    @ApiModelProperty("源制单人ID")
    private Long sourcePreparedBy;

    /**
     * 源制单人名称
     */
    @ApiModelProperty("源制单人名称")
    private String sourcePreparedName;

    /**
     * 源单金额
     */
    @ApiModelProperty("源单金额")
    private BigDecimal sourceAmount;

    /**
     * 交易币别
     */
    @ApiModelProperty("交易币别")
    private String currencyType;

}
