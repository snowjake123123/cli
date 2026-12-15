package com.huake.erp.system.service;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.entity.SysPrintTemplate;
import com.huake.erp.system.dao.SysPrintTemplateMapper;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * 打印模板查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PRINT_TEMPLATE)
@Service
public class SysPrintTemplatePermissionQueryService extends AbstractOrderQueryService<SysPrintTemplateMapper, SysPrintTemplate> {
}
