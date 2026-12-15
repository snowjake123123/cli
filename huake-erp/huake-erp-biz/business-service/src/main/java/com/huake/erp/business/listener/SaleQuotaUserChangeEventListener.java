package com.huake.erp.business.listener;

import com.huake.erp.business.service.SaleQuotaEmpMigrationService;
import com.huake.erp.user.event.SaleQuotaUserChangeEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 销售目标用户变更事件监听器
 *
 * @author lwk
 * @since 2026-08-18
 */
@Component
public class SaleQuotaUserChangeEventListener {

    @Resource
    private SaleQuotaEmpMigrationService saleQuotaEmpMigrationService;

    @EventListener
    public void onUserChange(SaleQuotaUserChangeEvent event) {
        saleQuotaEmpMigrationService.handle(event.getDto());
    }
}
