package com.huake.erp.crm.service;

import com.huake.erp.crm.dao.CrmCustomerBaseMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * 客户查询服务类
 *
 * @author heyangyang
 * @since 2025-10-11
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.CUSTOMER)
@Service
public class CrmCustomerPermissionQueryService extends AbstractOrderQueryService<CrmCustomerBaseMapper, CrmCustomerBase> {

}
