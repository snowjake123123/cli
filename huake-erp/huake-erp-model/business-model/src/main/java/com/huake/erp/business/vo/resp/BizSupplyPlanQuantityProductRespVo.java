package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 生产任务单、委外加工单 生产的数量
 *
 * @author heyangyang
 * @since 2025-07-18
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class BizSupplyPlanQuantityProductRespVo extends BizSupplyPlanProduct implements Serializable {

    @ApiModelProperty(value = "销售订单ID")
    private Long saleId;

    /**
     * 销售订单数量（标品数量 + 赠品数量的合并口径）。
     *
     * <p>旧列 sale_pd_count 已随 v5.20.0 拆分模型改名为 normal_quantity，
     * 此处保留同名字段由 SQL 别名计算得出，维持前端展示契约不变。</p>
     */
    @ApiModelProperty(value = "销售订单数量(标品+赠品)")
    private BigDecimal salePdCount;

}
