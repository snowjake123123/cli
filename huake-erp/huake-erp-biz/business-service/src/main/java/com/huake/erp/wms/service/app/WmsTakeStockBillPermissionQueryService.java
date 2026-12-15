package com.huake.erp.wms.service.app;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.wms.dao.WmsTakeStockBillMapper;
import com.huake.erp.wms.entity.WmsInventoryCheckBillBase;
import org.springframework.stereotype.Service;

/**
 * 库存盘点单查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.INVENTORY_CHECK_SHEET)
@Service
public class WmsTakeStockBillPermissionQueryService extends AbstractOrderQueryService<WmsTakeStockBillMapper, WmsInventoryCheckBillBase> {
}
