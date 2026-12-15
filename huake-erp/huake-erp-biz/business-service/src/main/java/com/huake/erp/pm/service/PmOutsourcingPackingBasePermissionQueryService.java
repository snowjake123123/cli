package com.huake.erp.pm.service;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.pm.dao.PmOutsourcingPackingBaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 委外拣配单查询服务类
 *
 * @author heyangyang
 * @since 2025-09-05
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.OUTSOURCING_PACKING)
@Service
public class PmOutsourcingPackingBasePermissionQueryService extends AbstractOrderQueryService<PmOutsourcingPackingBaseMapper, PmOutsourcingPackingBase>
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
