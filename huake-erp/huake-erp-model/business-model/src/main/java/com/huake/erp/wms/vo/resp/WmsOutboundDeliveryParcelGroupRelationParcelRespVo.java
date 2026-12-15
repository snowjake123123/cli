package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.entity.WmsOutboundDeliveryParcelGroupRelation;
import lombok.Getter;
import lombok.Setter;

/**
 * 产品以及包裹的信息合集
 *
 * @author heyangyang
 * @since 2025-04-10
 */
@Getter
@Setter
public class WmsOutboundDeliveryParcelGroupRelationParcelRespVo extends WmsOutboundDeliveryParcelGroupRelation {

    /**
     * 包裹信息
     */
    private String parcelCode;

}
