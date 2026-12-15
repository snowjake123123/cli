package com.huake.erp.fms.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.fms.dao.FmsForeignExchangeToBillMapper;
import com.huake.erp.fms.entity.FmsForeignExchangeToBill;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 外汇权限查询服务类
 *
 * @author kimi
 * @since 2026-06-03
 **/
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL)
@Service
public class FmsForeignExchangePermissionQueryServiceService extends AbstractOrderQueryService<FmsForeignExchangeToBillMapper, FmsForeignExchangeToBill>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
