package com.huake.erp.product.service;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.product.dao.ProductMainIndustryMapper;
import com.huake.erp.product.entity.ProductMainIndustry;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * 主营行业查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.MAIN_INDUSTRY)
@Service
public class ProductMainIndustryPermissionQueryService extends AbstractOrderQueryService<ProductMainIndustryMapper, ProductMainIndustry> {
}
