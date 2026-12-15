package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.entity.WmsPackingProduct;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-05-19
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("拣配包装单及产品信息")
public class WmsPackingOrderAndProductVo {

    private Long packingId;

    private Long sourceOrderId;

    private String sourceOrderCode;

    private List<WmsPackingProduct> products;
}
