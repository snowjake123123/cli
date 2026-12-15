package com.huake.erp.product.service;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.product.dao.PdHandbookMapper;
import com.huake.erp.product.entity.PdHandbook;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * 产品手册查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PD_HANDBOOK)
@Service
public class PdHandbookPermissionQueryService extends AbstractOrderQueryService<PdHandbookMapper, PdHandbook> {
}
