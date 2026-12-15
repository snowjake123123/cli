package com.huake.erp.crm.service;

import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.system.event.ArchiveContactChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collections;

/**
 * 客户联系人在联系人变更事务内登记客户索引同步。
 *
 * @author sunxk
 * @since 2026-08-25
 */
@Slf4j
@Component
public class CrmCustomerContactChangedListener {

    @Resource
    private CrmFollowupRecalculatedListener followupRecalculatedListener;

    /**
     * 在事件发布阶段收集刷新范围，使联系人和对应 Outbox 一起提交。
     *
     * @param event 联系人变化事件
     */
    @EventListener
    public void handle(ArchiveContactChangedEvent event) {
        if (!ModuleConstants.CUSTOMER.equals(event.getModuleName()) || event.getModuleId() == null) {
            return;
        }
        log.debug("登记客户联系人索引同步，customerId={}, changeType={}", event.getModuleId(), event.getChangeType());
        followupRecalculatedListener.enqueue(event.getTenantId(), event.getOrgId(),
                Collections.singletonList(event.getModuleId()), true);
    }
}
