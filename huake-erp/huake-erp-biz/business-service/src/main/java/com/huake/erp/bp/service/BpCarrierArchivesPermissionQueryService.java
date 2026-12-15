package com.huake.erp.bp.service;

import com.huake.erp.bp.dao.BpCarrierArchivesBaseMapper;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * 承运商查询服务类
 *
 * @author heyangyang
 * @since 2025-10-11
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.CARRIER)
@Service
public class BpCarrierArchivesPermissionQueryService extends AbstractOrderQueryService<BpCarrierArchivesBaseMapper, BpCarrierArchivesBase> {

}
