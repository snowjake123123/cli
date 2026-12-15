package com.huake.erp.hr.event;

import com.huake.erp.hr.service.HrTalkGenerateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import javax.annotation.Resource;

/**
 * 申请达到业务触发时点后处理当天面谈规则，入职等待审批及档案处理事务提交。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Slf4j
@Component
public class HrTalkApplySubmittedListener {

    @Resource
    private HrTalkGenerateService hrTalkGenerateService;

    /**
     * 等业务事务提交后尝试一次；入职为审批完成档案处理，其余为成功提交，失败不补生成。
     *
     * @param event 申请业务触发事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onSubmitted(HrTalkApplySubmittedEvent event) {
        if (event == null) {
            return;
        }
        try {
            hrTalkGenerateService.generateSameDayAfterTrigger(event);
        } catch (Exception e) {
            log.error("[面谈生成][执行异常] 来源=业务事件 租户ID={} 申请类型={} 申请ID={} 阶段=即时生成或扫描时间回写",
                    event.tenantId(), event.triggerApply(), event.applyId(), e);
        }
    }
}
