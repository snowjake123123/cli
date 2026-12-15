package com.huake.erp.fms.vo.migration;

import com.huake.erp.fms.entity.FmsInputInvoiceOld;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 进项发票历史数据迁移-备份表行对象
 * <p>旧表 rel_order_id/rel_order_type 列未体现在 FmsInputInvoiceOld 实体上，迁移拆单时需要，故单独承载</p>
 *
 * @author jiangzc
 * @since 2026-09-05
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "FmsInputInvoiceMigrationBakVo", description = "进项发票历史数据迁移-备份表行对象")
public class FmsInputInvoiceMigrationBakVo extends FmsInputInvoiceOld {

    @ApiModelProperty("关联订单id")
    private Long relOrderId;

    @ApiModelProperty("关联订单类型")
    private Integer relOrderType;
}
