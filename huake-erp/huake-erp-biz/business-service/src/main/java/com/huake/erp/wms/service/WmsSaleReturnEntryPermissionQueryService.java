package com.huake.erp.wms.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.wms.dao.WmsSaleReturnEntryMapper;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import org.springframework.stereotype.Service;

/**
 * 退货入库单查询服务类
 *
 * @author heyangyang
 * @since 2026-07-29
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET)
@Service
public class WmsSaleReturnEntryPermissionQueryService extends AbstractOrderQueryService<WmsSaleReturnEntryMapper, WmsSaleReturnEntry>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
