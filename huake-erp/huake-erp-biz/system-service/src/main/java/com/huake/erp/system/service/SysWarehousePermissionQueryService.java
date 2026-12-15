package com.huake.erp.system.service;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.system.dao.SysWarehouseMapper;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * 仓库管理查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.ORG_WAREHOUSE)
@Service
public class SysWarehousePermissionQueryService extends AbstractOrderQueryService<SysWarehouseMapper, SysWarehouse> {
}
