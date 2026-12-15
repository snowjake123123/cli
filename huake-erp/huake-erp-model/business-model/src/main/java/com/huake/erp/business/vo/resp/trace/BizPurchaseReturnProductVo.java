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
 * 采购退货单产品vo
 *
 * @author xiaokang
 * @since 2025-01-22
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizPurchaseReturnProductVo", description = "采购退货单产品vo")
public class BizPurchaseReturnProductVo implements Serializable {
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
     * 订单数量
     */
    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;
    /**
     * 退货数量
     */
    @ApiModelProperty("退货数量")
    private BigDecimal returnedOrderCount = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "标品退货数量")
    private BigDecimal returnsNormCount;
    
    @ApiModelProperty(value = "赠品退货数量")
    private BigDecimal returnsGiftCount;
    
    @ApiModelProperty(value = "次品退货数量")
    private BigDecimal returnsInferiorCount;
    /**
     * 入库数量
     */
    @ApiModelProperty("入库数量")
    private BigDecimal warehouseEntryCount;

    @ApiModelProperty("退货单及出库单跟踪信息")
    private List<BizPurchaseReturnTraceVo> traceList;

}

