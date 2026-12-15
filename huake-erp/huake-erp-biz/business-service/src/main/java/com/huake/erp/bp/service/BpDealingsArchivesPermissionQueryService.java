package com.huake.erp.bp.service;

import com.huake.erp.bp.dao.BpDealingsArchivesBaseMapper;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import org.springframework.stereotype.Service;

/**
 * 服务商查询服务类
 *
 * @author heyangyang
 * @since 2025-10-11
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.CORRESPONDENT)
@Service
public class BpDealingsArchivesPermissionQueryService extends AbstractOrderQueryService<BpDealingsArchivesBaseMapper, BpDealingsArchivesBase> {
}
