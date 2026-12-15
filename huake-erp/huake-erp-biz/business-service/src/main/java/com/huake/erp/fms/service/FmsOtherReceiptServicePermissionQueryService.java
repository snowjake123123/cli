package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.fms.dao.FmsOtherReceiptMapper;
import com.huake.erp.fms.entity.FmsOtherReceiptBase;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * @author jiangzc
 * @since 2026-01-04
 */
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.OTHER_PAYMENT_RECEIPT)
@Service
public class FmsOtherReceiptServicePermissionQueryService extends ServiceImpl<FmsOtherReceiptMapper, FmsOtherReceiptBase>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
