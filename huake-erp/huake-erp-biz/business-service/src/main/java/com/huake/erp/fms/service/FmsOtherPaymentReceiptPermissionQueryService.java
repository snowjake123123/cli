package com.huake.erp.fms.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.fms.dao.FmsOtherPaymentReceiptMapper;
import com.huake.erp.fms.entity.FmsOtherPaymentReceipt;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 其他收款单查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.OTHER_PAYMENT_DOCUMENT)
@Service
public class FmsOtherPaymentReceiptPermissionQueryService extends AbstractOrderQueryService<FmsOtherPaymentReceiptMapper, FmsOtherPaymentReceipt>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
