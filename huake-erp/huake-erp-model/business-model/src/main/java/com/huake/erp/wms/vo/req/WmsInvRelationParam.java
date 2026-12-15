package com.huake.erp.wms.vo.req;


import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import io.swagger.annotations.ApiModel;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 库存变更-入库参数
 *
 * @author wangkai
 * @since 2023-04-06
 */

@Data
@NoArgsConstructor
@ApiModel(value = "wmsInvRelationParam", description = "库存变更-关联订单信息")
public class WmsInvRelationParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 121157278225137259L;
    /**
     * 订单类型
     *
     * @see BizSourceBillTypeEnum
     */
    private Integer orderType;

    /**
     * 订单id
     */
    private Long orderId;

    /**
     * 订单编号
     */
    private String orderCode;

    /**
     * 订单制单人ID
     */
    private Long orderCreateBy;

    /**
     * 备注
     */
    private String remark;

    private List<WmsObdPriceParam> obdPriceParams;

    private Boolean isNeedLock = false;

    /**
     * 构造器
     *
     * @param orderType     订单类型
     * @param orderId       订单ID
     * @param orderCode     订单编码
     * @param orderCreateBy 订单制单人ID
     */
    public WmsInvRelationParam(Integer orderType, Long orderId, String orderCode, Long orderCreateBy) {
        this.setOrderType(orderType);
        this.setOrderId(orderId);
        this.setOrderCode(orderCode);
        this.setOrderCreateBy(orderCreateBy);
    }

    /**
     * 构造器
     *
     * @param orderType     订单类型
     * @param orderId       订单ID
     * @param orderCode     订单编码
     * @param orderCreateBy 订单制单人ID
     * @param remark        备注
     */
    public WmsInvRelationParam(Integer orderType, Long orderId, String orderCode, Long orderCreateBy, String remark) {
        this.setOrderType(orderType);
        this.setOrderId(orderId);
        this.setOrderCode(orderCode);
        this.setOrderCreateBy(orderCreateBy);
        this.setRemark(remark);
    }
}
