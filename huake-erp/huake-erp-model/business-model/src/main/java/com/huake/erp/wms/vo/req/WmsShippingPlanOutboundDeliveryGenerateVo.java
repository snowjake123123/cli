package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryParcel;
import com.huake.erp.wms.entity.WmsOutboundDeliveryParcelGroup;
import com.huake.erp.wms.entity.WmsOutboundDeliveryParcelGroupRelation;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 出运计划单生成出库单参数信息
 *
 * @author heyangyang
 * @since 2025-04-08
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString
public class WmsShippingPlanOutboundDeliveryGenerateVo extends WmsOutboundDeliveryBase {

    @ApiModelProperty
    private Long afterSalesOrderId;
    /**
     * 产品信息
     */
    private List<WmsOutboundDeliveryProduct> productList;

    /**
     * 产品sku信息
     */
    private List<WmsOutboundDeliveryProductSku> productSkuList;

    /**
     * 包裹信息
     */
    private List<WmsOutboundDeliveryParcelGroup> parcelGroupList;

    /**
     * 包裹信息包裹关联表
     */
    private List<WmsOutboundDeliveryParcel> parcelList;

    /**
     * 包裹组与产品关联表
     */
    private List<WmsOutboundDeliveryParcelGroupRelation> parcelGroupRelationList;

}
