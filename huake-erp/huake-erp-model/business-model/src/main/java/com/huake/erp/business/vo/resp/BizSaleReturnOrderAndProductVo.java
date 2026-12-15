package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizSaleReturnOrder;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 销售退货单+产品vo
 *
 * @author xiaokang
 * @since 2025-05-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("销售退货单+产品vo")
public class BizSaleReturnOrderAndProductVo extends BizSaleReturnOrder {

    @Serial
    private static final long serialVersionUID = -5241398160067161461L;

    /**
     * 销售退货单-SPU产品信息
     */
    private List<BizSaleReturnProductSpuRespVo> spuItemList;
}
