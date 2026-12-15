package com.huake.erp.wms.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.wms.dao.WmsOtherInOrderMapper;
import com.huake.erp.wms.entity.WmsOtherInOrder;
import org.springframework.stereotype.Service;

/**
 * 其它入库单全景权限查询。
 *
 * @author kimi0614
 * @since 2026-08-10
 */
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.OTHER_ENTRY_ORDER)
@Service
public class WmsOtherInOrderPermissionQueryService
        extends AbstractOrderQueryService<WmsOtherInOrderMapper, WmsOtherInOrder>
        implements IPanoramaService {

    /**
     * 按其它入库单列表数据范围校验详情查看权限。
     *
     * @param permissionVo 单据及用户权限范围
     * @return 是否具有详情查看权限
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
