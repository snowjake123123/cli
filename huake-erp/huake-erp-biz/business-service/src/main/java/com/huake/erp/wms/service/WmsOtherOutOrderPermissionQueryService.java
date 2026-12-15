package com.huake.erp.wms.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.wms.dao.WmsOtherOutOrderMapper;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import org.springframework.stereotype.Service;

/**
 * 其它出库单全景权限查询。
 *
 * @author kimi0614
 * @since 2026-08-10
 */
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.OTHER_OUT_ORDER)
@Service
public class WmsOtherOutOrderPermissionQueryService
        extends AbstractOrderQueryService<WmsOtherOutOrderMapper, WmsOtherOutOrder>
        implements IPanoramaService {

    /**
     * 按其它出库单列表数据范围校验详情查看权限。
     *
     * @param permissionVo 单据及用户权限范围
     * @return 是否具有详情查看权限
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
