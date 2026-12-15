package com.huake.erp.business.vo.resp.supply;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 供货计划产品数据
 *
 * @author kimi
 * @since 2024-09-18
 **/
@Getter
@Setter
@ToString
@ApiModel("供货计划产品数据")
public class BizSupplyPdList implements Serializable {
    @Serial
    private static final long serialVersionUID = -2165750716613924944L;

    @ApiModelProperty("源单id，销售订单id")
    private Long saleId;

    @ApiModelProperty("产品id")
    @TableField("pd_id")
    private Long pdId;

    @ApiModelProperty("产品sku-id")
    @TableField("sku_pd_id")
    private Long skuPdId;

    @TableField("stock_up")
    @ApiModelProperty("备货方式")
    private Integer stockUp;

    @TableField("lock_quantity")
    @ApiModelProperty("锁定数量")
    private BigDecimal lockQuantity;

    @TableField("replenishment_quantity")
    @ApiModelProperty("待补充数量(待采购/待生产)")
    private BigDecimal replenishmentQuantity;

    public String groupBySalePd() {
        return "" + saleId + pdId;
    }

}
