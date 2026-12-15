package com.huake.erp.business.vo.req.sale;

import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.business.vo.req.BizExportOrderUpsertVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 出口订单变更单编辑 入参VO
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel("出口订单变更单编辑 入参VO")
public class BizExportOrderChangeEditVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("销售变更新单信息 (主表信息)")
    private BizSaleOrderChange orderChangeBase;

    @ApiModelProperty("出口订单信息")
    private BizExportOrderUpsertVo exportOrderVo;
}
