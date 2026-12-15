package com.huake.erp.business.service;

import com.huake.erp.business.dao.BizEcommerceOutboundBaseMapper;
import com.huake.erp.business.entity.BizEcommerceOutboundBase;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 电商出库单查询服务
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET)
@Service
public class BizEcommerceOutboundPermissionQueryService
        extends AbstractOrderQueryService<BizEcommerceOutboundBaseMapper, BizEcommerceOutboundBase>
        implements IPanoramaService {

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return 是否有权限
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
