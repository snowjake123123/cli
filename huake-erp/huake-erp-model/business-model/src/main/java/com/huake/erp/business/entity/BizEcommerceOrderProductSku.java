package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 电商订单产品SKU表
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("biz_ecommerce_order_product_sku")
@ApiModel(value = "BizEcommerceOrderProductSku对象", description = "电商订单产品SKU表")
public class BizEcommerceOrderProductSku extends BizCommonSkuSnapshotVo {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("订单id")
    private Long orderId;

    @ApiModelProperty("备货方式")
    private Integer stockType;

    @ApiModelProperty("SKU数量")
    private BigDecimal skuQuantity;

    @TableField(exist = false)
    @ApiModelProperty("可用库存")
    private BigDecimal availableStock;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
