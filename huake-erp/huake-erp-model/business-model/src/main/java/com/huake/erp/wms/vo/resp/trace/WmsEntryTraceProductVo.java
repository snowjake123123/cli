package com.huake.erp.wms.vo.resp.trace;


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
 * 入库单跟踪vo
 *
 * @author xiaokang
 * @since 2025-01-21
 */
@Setter
@Getter
@ToString
@ApiModel(value = "WmsEntryTraceProductVo", description = "入库单跟踪vo")
public class WmsEntryTraceProductVo implements Serializable {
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

    @ApiModelProperty("补充规格")
    private String replenishSpecs;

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
     * 单据id
     */
    @ApiModelProperty("单据id")
    private Long orderId;
    /**
     * 标品数量，保留采购总量；仅未填写赠品时按计划赠品拆分。
     */
    @ApiModelProperty("标品数量")
    private BigDecimal purchaseNum;
    /**
     * 赠品数量，优先采购明细；未填写时由计划辅助拆分。
     */
    @ApiModelProperty("赠品数量")
    private BigDecimal giveawayNum;
    /**
     * 待入库
     */
    @ApiModelProperty("待入库")
    private BigDecimal unEntryCount;
    /**
     * 已入库数量
     */
    @ApiModelProperty("已入库数量")
    private BigDecimal warehouseEntryCount;
    /**
     * 到货数量
     */
    @ApiModelProperty("到货数量")
    private BigDecimal arrivalCount;
    /**
     * 合格数量
     */
    @ApiModelProperty("合格数量")
    private BigDecimal qualifiedNum;

    @ApiModelProperty("入库单跟踪信息")
    private List<WmsEntryTraceBaseVo> entryTraceList;

}

