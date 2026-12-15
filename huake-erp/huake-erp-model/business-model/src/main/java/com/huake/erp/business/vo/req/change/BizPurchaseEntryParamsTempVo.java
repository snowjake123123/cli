package com.huake.erp.business.vo.req.change;

import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BizPurchaseEntryParamsTempVo {
    private Map<Long, List<WmsEntryBase>> entryMap;
    private Map<Long, List<WmsEntryProduct>> entryProuctSkuSnapshotIdMap;
    private Map<Long, List<WmsEntryProduct>> entryProductByEntryIdMap;
    private List<Long> changedEntryIds;
    private List<Long> deleteProductIds;
    private List<Long> deletePositionPdIds;
    private List<WmsEntryProduct> editProducts;
    private Map<Long, List<BizPurchaseOrderProduct>> addOrderAndProductMap;
    private Map<Long, List<BizPurchaseOrderProduct>> addProductMap;
}
