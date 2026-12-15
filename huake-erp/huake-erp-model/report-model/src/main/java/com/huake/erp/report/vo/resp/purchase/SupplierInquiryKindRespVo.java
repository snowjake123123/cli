package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 供货商询价产品种类明细。
 *
 * @author kimi0614
 * @since 2026-11-03
 */
@Getter
@Setter
@ApiModel("供货商询价产品种类明细")
public class SupplierInquiryKindRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 归并编码对应的当前产品档案ID，档案缺失为空。
     */
    @ApiModelProperty("归并编码对应的当前产品档案ID，档案缺失为空")
    private Long pdId;

    /**
     * 归并产品编码。
     */
    @ApiModelProperty("归并产品编码")
    private String pdCode;

    /**
     * 当前产品档案名称。
     */
    @ApiModelProperty("当前产品档案名称")
    private String pdName;

    /**
     * 当前产品档案规格，不使用型号替代。
     */
    @ApiModelProperty("当前产品档案规格，不使用型号替代")
    private String specsCnName;

    /**
     * 同编码询价记录销售指导价合计。
     */
    @ApiModelProperty("同编码询价记录销售指导价合计")
    private BigDecimal inquiryAmount;
}
