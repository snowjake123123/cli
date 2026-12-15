package com.huake.erp.wms.service;

import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 入库冲销前置等待步骤的补偿处理器。
 *
 * <p>等待本身没有库存副作用，反向动作即"什么都不做"。本处理器存在的唯一理由是自动补偿判定
 * 要求每个已成功的正向步骤都配有一个补偿步骤：缺配时动作 4 被 WMS 明确拒绝会停在补偿门外，
 * 动作 18 已锁定的保护量再也释放不了。</p>
 *
 * @author heyangyang
 * @since 2026-10-27
 */
@Slf4j
@Service
public class EntryReverseWaitReleaseSagaHandler implements SagaStepHandler {

    /**
     * 入库冲销前置等待补偿本地步骤路由键。
     */
    public static final String HANDLER_KEY = "ENTRY_REVERSE_WAIT_RELEASE";

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        log.info("入库冲销前置等待步骤补偿完成（等待无库存副作用），sagaId={}，stepNo={}",
                saga.getId(), step.getStepNo());
    }
}
