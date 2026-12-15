package com.huake.erp.wecom.service;

import com.huake.erp.model.system.event.ArchiveContactChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import javax.annotation.Resource;

/**
 * ERP联系人事务提交后同步企微外部联系人档案关系。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Component
public class WecomArchiveContactChangedListener {

    @Resource
    private WecomExternalCustomerRelationService relationService;

    /**
     * AFTER_COMMIT确保ERP联系人更新失败回滚时不会提前破坏企微关联。
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(ArchiveContactChangedEvent event) {
        try {
            if ("DELETED".equals(event.getChangeType())) {
                relationService.invalidateByArchiveContact(
                        event.getArchiveContactId(), event.getTenantId());
                return;
            }
            relationService.syncByArchiveContact(event.getArchiveContactId(), event.getTenantId(),
                    event.getOrgId(), event.getModuleName());
        } catch (RuntimeException e) {
            log.error("ERP档案联系人变化后同步企微关联失败，archiveContactId = {}, tenantId = {}, changeType = {}",
                    event.getArchiveContactId(), event.getTenantId(), event.getChangeType(), e);
        }
    }
}
