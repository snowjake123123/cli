package com.huake.erp.system.service;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.entity.SysOrderClause;
import com.huake.erp.system.dao.SysOrderClauseMapper;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * 订单条款查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.ORDER_CLAUSE)
@Service
public class SysOrderClausePermissionQueryService extends AbstractOrderQueryService<SysOrderClauseMapper, SysOrderClause> {
}
