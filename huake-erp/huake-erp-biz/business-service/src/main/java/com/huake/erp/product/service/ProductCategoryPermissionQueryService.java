package com.huake.erp.product.service;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.product.dao.ProductCategoryMapper;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * 产品分类查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PRODUCT_CATEGORY)
@Service
public class ProductCategoryPermissionQueryService extends AbstractOrderQueryService<ProductCategoryMapper, ProductCategory> {
}
