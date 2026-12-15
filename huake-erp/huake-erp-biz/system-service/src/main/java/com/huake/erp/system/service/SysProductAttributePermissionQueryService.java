package com.huake.erp.system.service;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.entity.SysProductAttribute;
import com.huake.erp.system.dao.SysProductAttributeMapper;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * 产品属性查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PRODUCT_ATTRIBUTE)
@Service
public class SysProductAttributePermissionQueryService extends AbstractOrderQueryService<SysProductAttributeMapper, SysProductAttribute> {
}
