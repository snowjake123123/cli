package com.huake.erp.wms.service.dispatch;

import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.SagaStepHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 主数据派发完成处理器：产品 SKU、仓库、仓位同步无 ERP 侧回写动作。
 *
 * <p>主数据同步的目标只是 WMS 快照本身，全部明细成功即业务完成；本处理器不执行
 * 任何数据库写操作，仅随完成事务输出审计日志，与组、明细终态一并提交。</p>
 *
 * @author 杨海生
 * @since 2026-08-19
 */
@Slf4j
@Service
public class MasterDataDispatchCompletionService implements SagaStepHandler {

    /**
     * 完成处理器路由键，产品、仓库、仓位主数据派发组共用。
     */
    public static final String HANDLER_KEY = "MASTER_DATA_SYNC";

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        log.info("主数据同步 Saga 步骤完成，sagaId={}，eventType={}，businessType={}，businessId={}，stepCount={}",
                saga.getId(), saga.getBusinessEventType(), saga.getBusinessType(),
                saga.getBusinessId(), saga.getStepCount());
    }
}
