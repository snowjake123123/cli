package com.huake.erp.wms;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.wms.dao.WmsSettlementBaseMapper;
import com.huake.erp.wms.entity.WmsSettlementBase;
import org.springframework.stereotype.Service;

/**
 * 物流结算单查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.WMS_SETTLEMENT)
@Service
public class WmsSettlementBasePermissionQueryService extends AbstractOrderQueryService<WmsSettlementBaseMapper, WmsSettlementBase>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        permissionVo.setUserId(SecurityUtil.getUser().getUserId());
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
