package com.huake.erp.business.vo.req.sale;

import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 销售变更单编辑 入参VO
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel("销售变更单编辑 入参VO")
public class BizSaleOrderChangeEditVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("销售变更新单信息 (主表信息)")
    private BizSaleOrderChange orderChangeBase;

    // TODO: Define custom VO objects to hold the nested structures for both domestic and export.
    // For now, these generic Objects will act as placeholders to compile until we map their specific Add/Req VOs.
    @ApiModelProperty("出口订单关联的各表数据集，如果是内销则为空")
    private Object exportOrderData;

    @ApiModelProperty("内销订单关联的各表数据集，如果是出口则为空")
    private Object domesticOrderData;
}
