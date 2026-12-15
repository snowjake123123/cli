package com.huake.erp.wms.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.wms.dao.WmsOutQualityInspectionMapper;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import org.springframework.stereotype.Service;

/**
 * 出库检验单查询服务类
 *
 * @author heyangyang
 * @since 2025-10-11
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET)
@Service
public class WmsOutQualityInspectionPermissionQueryService extends AbstractOrderQueryService<WmsOutQualityInspectionMapper, WmsOutQualityInspection>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
