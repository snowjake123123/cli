package com.huake.erp.wms.vo.req;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;


/**
 * 库存-绑定参数
 *
 * @author wangkai
 * @since 2023-04-06
 */

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "wmsInvBindReq", description = "库存-绑定参数")
public class WmsInvBindReq extends WmsInvRelationParam {

    @Serial
    private static final long serialVersionUID = -423547041154929926L;
    /**
     * 冻结明细
     */
    @ApiModelProperty(value = "产品明细")
    private List<WmsInvPdCount> pdList = new ArrayList<>();
    /**
     * 销售订单产品冻结明细
     */
    @ApiModelProperty(value = "销售订单产品冻结明细")
    private List<WmsInvPdCount> salePdList = new ArrayList<>();

    @ApiModelProperty("入库单id")
    private Long entryId;

    public WmsInvBindReq(Integer orderType, Long orderId, String orderCode, Long orderCreateBy, String remark) {
        super(orderType, orderId, orderCode, orderCreateBy, remark);
    }

    public WmsInvBindReq(Integer orderType, Long orderId, String orderCode, Long orderCreateBy) {
        super(orderType, orderId, orderCode, orderCreateBy);
    }

    /**
     * 添加产品明细
     *
     * @param skuPdId 产品SKUID
     * @return WmsInvFrzReq
     */
    public WmsInvBindReq addPd(Long skuPdId, BigDecimal count) {
        WmsInvPdCount p = new WmsInvPdCount();
        p.setSkuPdId(skuPdId);
        p.setCount(count);
        pdList.add(p);
        return this;
    }

    /**
     * 添加产品明细
     *
     * @param skuPdId 产品skuPdId
     * @return WmsInvFrzReq
     */
    public WmsInvBindReq addSalePd(Long saleId, Long skuPdId, BigDecimal count) {
        WmsInvPdCount p = new WmsInvPdCount();
        p.setSaleId(saleId);
        p.setSkuPdId(skuPdId);
        p.setCount(count);
        salePdList.add(p);
        return this;
    }
}
