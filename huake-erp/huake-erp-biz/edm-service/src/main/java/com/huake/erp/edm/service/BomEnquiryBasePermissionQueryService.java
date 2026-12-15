package com.huake.erp.edm.service;

import com.huake.erp.edm.dao.BomEnquiryBaseMapper;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.edm.entity.BomEnquiryBase;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * 询盘管理查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.ENQUIRY)
@Service
public class BomEnquiryBasePermissionQueryService extends AbstractOrderQueryService<BomEnquiryBaseMapper, BomEnquiryBase> {
}
