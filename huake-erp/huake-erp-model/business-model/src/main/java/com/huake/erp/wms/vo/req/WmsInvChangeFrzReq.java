package com.huake.erp.wms.vo.req;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.util.ArrayList;
import java.util.List;


/**
 * 库存-变更冻结-冻结参数
 *
 * @author kimi
 * @since 2026-03-013
 */

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsInvChangeFrzReq", description = "库存-变更冻结-冻结参数")
public class WmsInvChangeFrzReq extends WmsInvRelationParam {

    @Serial
    private static final long serialVersionUID = -8624649709396285107L;

    /**
     * 冻结明细
     */
    @ApiModelProperty(value = "产品需变更冻结明细")
    private List<WmsInvChangePdCount> pdList = new ArrayList<>();

    public WmsInvChangeFrzReq(Integer orderType, Long orderId, String orderCode, Long orderCreateBy, String remark) {
        super(orderType, orderId, orderCode, orderCreateBy, remark);
    }

    public WmsInvChangeFrzReq(Integer orderType, Long orderId, String orderCode, Long orderCreateBy) {
        super(orderType, orderId, orderCode, orderCreateBy);
    }
}
