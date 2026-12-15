package com.huake.erp.fms.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.fms.dao.FmsCollectionMapper;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * FmsCollectionPermissionQueryService
 *
 * @author kimi
 * @since 2026-06-03
 **/
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.RECEIPT)
@Service
public class FmsCollectionPermissionQueryService extends AbstractOrderQueryService<FmsCollectionMapper, FmsCollectionClaim>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
