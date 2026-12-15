package com.huake.erp.bp.service;

import com.huake.erp.bp.dao.BpSupplierArchivesBaseMapper;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import org.springframework.stereotype.Service;

/**
 * 供货商查询服务类
 *
 * @author heyangyang
 * @since 2025-10-11
 */
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.SUPPLIER)
@Service
public class BpSupplierArchivesPermissionQueryService extends AbstractOrderQueryService<BpSupplierArchivesBaseMapper, BpSupplierArchivesBase> {
}
