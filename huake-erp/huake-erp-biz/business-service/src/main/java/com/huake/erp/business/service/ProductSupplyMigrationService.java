package com.huake.erp.business.service;

import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysTenantService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 一货多供服务类
 *
 * @author heyangyang
 * @since 2026-04-21
 */

@Service
@Slf4j
public class ProductSupplyMigrationService {
    @Resource
    private SysTenantService sysTenantService;
    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private ProductSupplyMigrationSupplyService productSupplyMigrationSupplyService;
    @Resource
    private ProductSupplyMigrationWmsInvoiceService productSupplyMigrationWmsInvoiceService;

    /**
     * 一货多供历史数据处理
     *
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BaseResult<Void>> migration() {
        List<Long> tenantIds = sysTenantService.getAllTenantId();
        for (Long tenantId : tenantIds) {
            List<SysOrganization> organizations = sysOrganizationService.getAllOrganizationByTenantId(tenantId);
            for (SysOrganization organization : organizations) {
                log.info("开始处理租户Id：{}组织：{}的一货多供历史数据迁移", tenantId, organization.getOrgName());
                // 供货计划单处理
                productSupplyMigrationSupplyService.handlerSupply(organization.getOrgId());
                // 出运计划单处理
                productSupplyMigrationWmsInvoiceService.handlerWmsInvoice(organization.getOrgId());
                log.info("处理租户Id：{}组织：{}的一货多供历史数据迁移完成", tenantId, organization.getOrgName());
            }
        }
        log.info("所有一货多供历史数据迁移完成");
        return BaseResult.ofSuccess();
    }

}
