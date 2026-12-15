package com.huake.erp.fms.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.common.service.IOrderQueryService;
import com.huake.erp.fms.dao.FmsCollectionClaimMapper;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * FmsCollectionClaimPermissionQueryService
 *
 * @author kimi
 * @since 2026-06-03
 **/
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM)
@Service
public class FmsCollectionClaimPermissionQueryService extends AbstractOrderQueryService<FmsCollectionClaimMapper, FmsCollectionClaim>
        implements IPanoramaService, IOrderQueryService {
    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
