package com.huake.erp.business.vo.req.change;

import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.purchase.version.BizCostVersion;
import com.huake.erp.business.enums.BizChangeTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 采购订单变更信息下游请求入参
 *
 * @author kimi
 * @since 2026-02-27
 **/
@Data
@ApiModel("采购订单变更信息下游请求入参")
public class BizPurchaseChangeReqVo {

    @ApiModelProperty("采购订单ID")
    private Long purchaseOrderId;

    @ApiModelProperty("采购订单基本信息")
    private BizPurchaseOrderBase purchaseOrderBase;

    @ApiModelProperty("采购订单产品信息")
    private List<BizPurchaseOrderProduct> products;

    /**
     * @see BizChangeTypeEnum
     */
    @ApiModelProperty("变更类型")
    private List<Integer> changeTypes;

    @ApiModelProperty("新增的产品集合（完整产品对象）")
    private List<BizPurchaseOrderProduct> addedProducts;

    @ApiModelProperty("删除的产品集合（完整产品对象）")
    private List<BizPurchaseOrderProduct> deletedProducts;

    @ApiModelProperty("变更的产品集合（完整产品对象）")
    private List<BizCostVersion> costs;

    /**
     * 本次变更加赠品的产品行增量：采购产品行 ID -> 赠品增量（新数量 - 旧数量，仅记录正增量）。
     * 超收直入场景在途对齐据此圈定"在途调增 + 冲销在途"成对流水（TX-171）。
     */
    @ApiModelProperty("本次变更加赠品的产品行增量：采购产品行ID->赠品增量（新-旧，仅正增量）")
    private Map<Long, BigDecimal> giftIncreaseByLine;
}
