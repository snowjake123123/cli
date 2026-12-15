package com.huake.erp.wms.vo.search;


import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 分页查询库存调拨出库单的库存产品 - 入参
 *
 * @author wangkai
 * @since 2023-04-06
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsTransferOutInvPdReq", description = "分页查询库存调拨出库单的库存产品 - 入参")
public class WmsTransferOutInvPdReq extends PageVO {

    @Serial
    private static final long serialVersionUID = -2184011121726467041L;

    /**
     * 产品ID
     */
    @ApiModelProperty(value = "产品skuPdId")
    private Long skuPdId;

    /**
     * 产品 ID。
     */
    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    /**
     * 仓库ID
     */
    @ApiModelProperty(value = "仓库ID")
    private Long warehouseId;
}
