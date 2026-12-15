package com.huake.erp.product.service;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.product.dao.PdBomMapper;
import com.huake.erp.product.entity.PdBom;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * BOM查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.BOM)
@Service
public class PdBomPermissionQueryService extends AbstractOrderQueryService<PdBomMapper, PdBom> {
}
