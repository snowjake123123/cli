package com.huake.erp.business.vo.resp.trace;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 销售订单出库跟踪vo
 *
 * @author xiaokang
 * @since 2025-03-05
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizProductOutboundTraceVo", description = "销售订单出库跟踪vo")
public class BizProductOutboundTraceVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -68554760349208693L;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("skuPdId")
    private Long skuPdId;

    @ApiModelProperty("产品sku编码")
    private String skuPdCode;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    @ApiModelProperty("产品中文规格")
    private String specsCnName;
    /**
     * 产品名称英文
     */
    @ApiModelProperty("产品英文名称")
    private String pdEnName;
    /**
     * 产品型号英文
     */
    @ApiModelProperty("产品英文型号")
    private String pdEnModel;
    /**
     * 产品规格英文
     */
    @ApiModelProperty("产品英文规格")
    private String specsEnName;
    /**
     * 计量单位
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;
    /**
     * 订单数量
     */
    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;
    /**
     * 已发数量
     */
    @ApiModelProperty(value = "已发数量")
    private BigDecimal sentCount;
    /**
     * 待发数量
     */
    @ApiModelProperty(value = "待发数量")
    private BigDecimal shouldBeCount;

    @ApiModelProperty("出运计划单&出库单跟踪信息")
    private List<BizInvoiceOutboundTraceVo> invoiceOutboundList;


    public String getPdKey() {
        return this.pdId + "_" + this.skuPdId;
    }
}

