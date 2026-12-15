package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;
import com.huake.erp.wms.migration.model.DocumentRepairCompletedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 本地事务真正提交后打印对象级补修结果，回滚不产生成功日志。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
public class DocumentRepairLogService {
    /**
     * 按任务和对象输出可对应数据库审计的修订前后值与验后结论。
     *
     * @param event 已提交页
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void completed(DocumentRepairCompletedEvent event) {
        for (InventoryRepairItemRespDto item : event.items()) {
            log.info("ERP单据补修已提交，taskId={}，targetId={}，step={}，status={}，rows={}，verification={}，before={}，after={}，elapsedMs={}",
                    event.taskId(), item.getTargetId(), event.step(), item.getStatus(), item.getUpdatedRows(),
                    item.getReasonCode(), item.getBeforePayload(), item.getAfterPayload(), event.elapsedMs());
        }
        log.info("ERP单据补修页已提交，taskId={}，step={}，objects={}，elapsedMs={}",
                event.taskId(), event.step(), event.items().size(), event.elapsedMs());
    }
}
