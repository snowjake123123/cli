package com.huake.erp.wms.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.wms.dao.WmsPackingBaseMapper;
import com.huake.erp.wms.entity.WmsPackingBase;
import org.springframework.stereotype.Service;

/**
 * 拣配包装单查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PACKING_SHEET)
@Service
public class WmsPackingBasePermissionQueryService extends AbstractOrderQueryService<WmsPackingBaseMapper, WmsPackingBase>
        implements IPanoramaService {

    /**
     * 按包装单列表数据范围校验详情查看权限。
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
