package com.huake.erp.wms.service.inv;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.dao.WmsInvBaseMapper;
import com.huake.erp.wms.entity.WmsInvBase;
import org.springframework.stereotype.Service;

/**
 * 库存查询服务类
 *
 * @author heyangyang
 * @since 2026-07-29
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.INVENTORY)
@Service
public class WmsInvBasePermissionQueryService extends AbstractOrderQueryService<WmsInvBaseMapper, WmsInvBase> {
}
