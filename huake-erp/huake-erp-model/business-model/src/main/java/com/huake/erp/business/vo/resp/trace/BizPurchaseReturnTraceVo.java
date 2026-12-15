package com.huake.erp.business.vo.resp.trace;


import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 采购退货单跟踪vo
 *
 * @author xiaokang
 * @since 2025-01-22
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizPurchaseReturnTraceVo", description = "采购退货单跟踪vo")
public class BizPurchaseReturnTraceVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -68554760349208693L;


    // 退货单信息

    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据日期", notes = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "单据状态: 1-未完成 2-执行中 3-已完成")
    private Integer billStatus;

    @ApiModelProperty(value = "制单人id")
    private Long createBy;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty(value = "退货数量", notes = "销售退货单/采购退货单/生产退货单 字段")
    private BigDecimal returnsCount = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "标品退货数量")
    private BigDecimal returnsNormCount;
    
    @ApiModelProperty(value = "赠品退货数量")
    private BigDecimal returnsGiftCount;
    
    @ApiModelProperty(value = "次品退货数量")
    private BigDecimal returnsInferiorCount;
    
    @ApiModelProperty(value = "实发数量")
    private BigDecimal sentCount;

    @ApiModelProperty(value = "退货原因")
    private String returnReason;

    @ApiModelProperty(value = "出库状态 1-未出库 3-已出库 5-已作废")
    private Integer outboundStatus;


    // 出库单信息
    @ApiModelProperty("出库单id")
    private Long outBillId;

    @ApiModelProperty("出库单单据编号")
    private String outBillCode;

    @ApiModelProperty("出库单单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date outBillDate;

    @ApiModelProperty("出库单单据状态 1未出库 3已出库 5已作废")
    private Integer outBillStatus;

    @ApiModelProperty(value = "出库单退货数量")
    private BigDecimal outBillReturnsCount;

    @ApiModelProperty("出库单出运日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date shippingDate;

    @ApiModelProperty("出库单制单人id")
    private Long outBillCreateBy;

    @ApiModelProperty("出库单制单人名称")
    private String outBillCreateName;


}

