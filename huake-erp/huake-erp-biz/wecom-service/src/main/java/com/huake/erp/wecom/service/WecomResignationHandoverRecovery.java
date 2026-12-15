package com.huake.erp.wecom.service;

import com.huake.erp.wecom.dao.WecomResignationHandoverTaskMapper;
import com.huake.erp.wecom.entity.WecomResignationHandoverTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;

/**
 * 服务启动后恢复尚未完成的企微离职客户继承任务。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Component
public class WecomResignationHandoverRecovery {

    @Resource
    private WecomResignationHandoverTaskMapper taskMapper;
    @Resource
    private WecomResignationHandoverWorker handoverWorker;

    /**
     * 应用完全启动后重新投递待执行或执行中的任务。
     */
    @EventListener(ApplicationReadyEvent.class)
    public void recover() {
        List<WecomResignationHandoverTask> tasks = taskMapper.selectRecoverableTasks();
        if (!tasks.isEmpty()) {
            log.info("恢复企微离职客户继承任务，taskCount = {}", tasks.size());
        }
        for (WecomResignationHandoverTask task : tasks) {
            handoverWorker.submit(task.getHandoverTaskId(), task.getTenantId());
        }
    }
}
