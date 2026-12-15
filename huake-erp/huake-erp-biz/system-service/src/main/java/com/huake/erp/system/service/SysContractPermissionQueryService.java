package com.huake.erp.system.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.system.entity.SysContract;
import com.huake.erp.system.dao.SysContractMapper;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 业务合同查询服务类
 *
 * @author heyangyang
 * @since 2026-07-29
 */

@PanoramaTemplateData(billTypes = {BizSourceBillTypeEnum.CONTRACT_ADMINISTRATIVE, BizSourceBillTypeEnum.CONTRACT_BUSINESS, BizSourceBillTypeEnum.CONTRACT_COMMERCIAL})
@Service
public class SysContractPermissionQueryService extends AbstractOrderQueryService<SysContractMapper, SysContract>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
