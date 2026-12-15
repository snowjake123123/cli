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
 * 销售订单备货跟踪产品卡片。
 *
 * @author 杨海生
 * @since 2026-10-22
 */
@Getter
@Setter
@ToString
@ApiModel(value = "BizProductEntryTraceCardVo", description = "销售订单备货跟踪产品卡片")
public class BizProductEntryTraceCardVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 产品 ID。
     */
    @ApiModelProperty("产品id")
    private Long pdId;

    /**
     * 产品编码。
     */
    @ApiModelProperty("产品编码")
    private String pdCode;

    /**
     * 产品中文名称。
     */
    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    /**
     * 产品中文型号。
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    /**
     * 产品中文规格。
     */
    @ApiModelProperty("产品中文规格")
    private String specsCnName;

    /**
     * 产品英文名称。
     */
    @ApiModelProperty("产品英文名称")
    private String pdEnName;

    /**
     * 产品英文型号。
     */
    @ApiModelProperty("产品英文型号")
    private String pdEnModel;

    /**
     * 产品英文规格。
     */
    @ApiModelProperty("产品英文规格")
    private String specsEnName;

    /**
     * 计量单位中文名称。
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;

    /**
     * 计量单位英文名称。
     */
    @ApiModelProperty("计量单位英文名称")
    private String meterUnitEnName;

    /**
     * 销售订单产品数量，单位为产品计量单位。
     */
    @ApiModelProperty("销售订单产品数量")
    private BigDecimal orderNum;

    /**
     * SKU 备货记录，每个 SKU 只返回一条；关联的多张入库单放在其 entryTraces 中。
     */
    @ApiModelProperty("SKU及对应备货单据")
    private List<BizProductEntryTraceVo> skuTraces;
}
