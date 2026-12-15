package com.huake.erp.business.vo.req.sale;

import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.business.vo.req.BizDomesticOrderAddReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 内销订单变更单编辑 入参VO
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel("内销订单变更单编辑 入参VO")
public class BizDomesticOrderChangeEditVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("销售变更新单信息 (主表信息)")
    private BizSaleOrderChange orderChangeBase;

    @ApiModelProperty("内销订单信息")
    private BizDomesticOrderAddReqVo domesticOrderVo;
}
