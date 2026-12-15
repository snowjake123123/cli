package com.huake.erp.wms.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.wms.dao.WmsDeclarationDocumentsMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import org.springframework.stereotype.Service;

/**
 * 报关单证查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.DECLARATION_DOCUMENTS)
@Service
public class WmsDeclarationDocumentsPermissionQueryService extends AbstractOrderQueryService<WmsDeclarationDocumentsMapper, WmsDeclarationDocumentsBase>
        implements IPanoramaService {
    
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
