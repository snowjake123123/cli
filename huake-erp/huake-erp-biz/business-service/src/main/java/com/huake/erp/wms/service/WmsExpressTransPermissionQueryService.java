package com.huake.erp.wms.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.wms.dao.WmsExpressTransMapper;
import com.huake.erp.wms.entity.WmsExpressTrans;
import org.springframework.stereotype.Service;

/**
 * 快递运输单查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.EXPRESS_SHIPPING)
@Service
public class WmsExpressTransPermissionQueryService extends AbstractOrderQueryService<WmsExpressTransMapper, WmsExpressTrans>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }

}
