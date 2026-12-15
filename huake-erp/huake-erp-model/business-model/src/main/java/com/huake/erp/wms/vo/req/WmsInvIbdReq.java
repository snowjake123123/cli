package com.huake.erp.wms.vo.req;


import com.huake.erp.wms.enums.WmsInvSourceEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.util.List;

/**
 * 库存-入库参数
 *
 * @author wangkai
 * @since 2023-04-06
 */

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "wmsInvIbdReq", description = "库存-入库参数")
public class WmsInvIbdReq extends WmsInvRelationParam {

    @Serial
    private static final long serialVersionUID = 7731075514543724012L;
    /**
     * 产品ID: 必传
     */
    private List<WmsInvIbdParam> params;

    private String freezeOrderCode;

    /**
     * 库存来源 默认系统生成
     */
    @ApiModelProperty(value = "库存来源")
    private Integer sourceType = WmsInvSourceEnum.SYSTEM.getValue();


    public WmsInvIbdReq(Integer orderType, Long orderId, String orderCode, Long orderCreateBy, String remark) {
        super(orderType, orderId, orderCode, orderCreateBy, remark);
    }

    public WmsInvIbdReq(Integer orderType, Long orderId, String orderCode, Long orderCreateBy) {
        super(orderType, orderId, orderCode, orderCreateBy);
    }
}
