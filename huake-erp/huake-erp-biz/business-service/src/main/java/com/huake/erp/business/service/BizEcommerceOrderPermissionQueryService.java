package com.huake.erp.business.service;

import com.huake.erp.business.dao.BizEcommerceOrderBaseMapper;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 电商订单详情权限查询服务
 *
 * @author 杨海生
 * @since 2026-04-23
 */
@PanoramaTemplateData(billTypes = {BizSourceBillTypeEnum.ONLINE_ORDER, BizSourceBillTypeEnum.CROSS_BORDER_ORDER})
@Service
public class BizEcommerceOrderPermissionQueryService
        extends AbstractOrderQueryService<BizEcommerceOrderBaseMapper, BizEcommerceOrderBase>
        implements IPanoramaService {

    /**
     * 详情查看权限校验
     *
     * @param permissionVo 查询参数
     * @return 是否有权限
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
