package com.huake.erp.business.entity.purchase.version;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 历史版本-采购订单相关产品信息实体类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("历史版本-采购订单相关产品信息实体类")
@TableName("biz_purchase_order_product_version")
public class BizPurchaseOrderProductVersion extends BizPurchaseOrderProduct {
    @Serial
    private static final long serialVersionUID = -6070528795487416453L;

    @ApiModelProperty("版本ID")
    private Long versionId;

    @ApiModelProperty("采购订单产品行ID")
    private Long purchasePdId;
    @TableField(exist = false)
    @ApiModelProperty("采购数量")
    @NoFormatBigDecimal
    private BigDecimal sourcePurchaseNum;

    @TableField(exist = false)
    @ApiModelProperty("赠品数量")
    @NoFormatBigDecimal
    private BigDecimal sourceGiveawayNum;
}
