package com.huake.erp.pm.service;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.pm.dao.PmOutsourcingEntryMapper;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 委外入库单单据权限设置
 *
 * @author heyangyang
 * @since 2025-09-11
 */
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET)
@Service
public class PmOutsourcingEntryPermissionQueryService extends AbstractOrderQueryService<PmOutsourcingEntryMapper, PmOutsourcingEntry>
        implements IPanoramaService {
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
