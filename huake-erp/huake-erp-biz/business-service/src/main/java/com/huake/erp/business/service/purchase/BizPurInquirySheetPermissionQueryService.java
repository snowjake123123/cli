package com.huake.erp.business.service.purchase;

import com.huake.erp.business.dao.BizPurInquirySheetMapper;
import com.huake.erp.business.entity.purchase.BizPurInquirySheet;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 采购询价单查询
 *
 * @author heyangyang
 * @since 2025-09-05
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PURCHASE_INQUIRY_SHEET)
@Service
public class BizPurInquirySheetPermissionQueryService extends AbstractOrderQueryService<BizPurInquirySheetMapper, BizPurInquirySheet>
        implements IPanoramaService {

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
