package com.huake.erp.wms;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.wms.dao.WmsOutboundDeliveryBaseMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import org.springframework.stereotype.Service;

/**
 * 销售出库单查询服务
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.OUTBOUND_SHEET)
@Service
public class WmsOutboundDeliveryBasePermissionQueryService extends AbstractOrderQueryService<WmsOutboundDeliveryBaseMapper, WmsOutboundDeliveryBase>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
