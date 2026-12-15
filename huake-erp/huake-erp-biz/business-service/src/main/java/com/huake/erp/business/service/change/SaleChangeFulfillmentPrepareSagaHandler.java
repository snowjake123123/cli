package com.huake.erp.business.service.change;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.dao.BizSaleChangeQuantityMapper;
import com.huake.erp.business.internal.model.SaleChangeQuantitySagaContext;
import com.huake.erp.business.util.BizSourceOrderLockUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 按任务保存的单据列表取消受影响入库、出运和出库审批；取消结果不确定时保留任务及销售冻结状态。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class SaleChangeFulfillmentPrepareSagaHandler implements SagaStepHandler {

    /**
     * 用于选择“销售变更前取消相关单据审批”处理步骤的标识。
     */
    public static final String HANDLER_KEY = "SALE_CHANGE_FULFILLMENT_PREPARE";

    @Resource
    private ProcessOperation processOperation;
    @Resource
    private PcsHiExecutionService hiExecutionService;
    @Resource
    private BizSaleChangeQuantityMapper quantityMapper;
    @Resource
    private BizSaleChangeQuantityGateService gateService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        SaleChangeQuantitySagaContext context = JSON.parseObject(step.getHandlerPayload(), SaleChangeQuantitySagaContext.class);
        BizSourceOrderLockUtil.executeWithSourceLocks(List.of(saga.getRootBusinessId()), () -> {
            gateService.rejectOriginalTasks(saga.getBusinessType(), saga.getRootBusinessId(), context.execution().facts(), saga.getId());
            Map<Integer, List<Long>> approvals = context.execution().writes().shipment().approvals();
            List<Long> ids = approvals.values().stream().flatMap(List::stream).distinct().sorted().toList();
            cancelPending(ids);
            // 单据类型取自服务端登记任务时保存的方案，并由Mapper选择对应表；外部请求不能自行指定表或类型。
            reset(11, approvals);
            reset(108, approvals);
            reset(111, approvals);
            reset(18, approvals);
            reset(9, approvals);
            log.info("销售变更涉及的入库、出运和出库单据审批检查及状态重置完成，changeId={}，billCount={}", context.changeId(), ids.size());
        });
    }

    /**
     * 每种允许处理的单据类型分别批量更新；未知类型不执行，不能默认写入其他业务表。
     */
    private void reset(Integer type, Map<Integer, List<Long>> approvals) {
        List<Long> ids = approvals.getOrDefault(type, List.of());
        if (!ids.isEmpty() && quantityMapper.resetPreparedBills(type, ids, SecurityUtil.getSimpleUser().getOrgId()) != ids.size()) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
    }

    /**
     * 未查到审批、审批状态未知或已通过时均不能继续；失败重试仍需确认最新审批已取消、驳回或拒绝。
     *
     * @param ids 任务中保存的原待审批单据ID集合
     */
    public void cancelPending(List<Long> ids) {
        if (ids.isEmpty()) {
            return;
        }
        log.info("查询并取消本次数量变更涉及单据的最新审批，billIds={}", ids);
        Map<Long, Integer> states = latestApprovalStates(ids);
        for (Long id : ids) {
            Integer state = states.get(id);
            if (state == null || (!Set.of(PcsFlowStateEnum.PENDING.getCode(), PcsFlowStateEnum.CANCELED.getCode(),
                    PcsFlowStateEnum.REJECTED.getCode(), PcsFlowStateEnum.RETURNED.getCode()).contains(state))) {
                throw inconsistent(id, "原审批缺失、已通过或结果未知");
            }
            if (state.equals(PcsFlowStateEnum.PENDING.getCode())) {
                BaseResult<Object> result = processOperation.cancel(id);
                if (result == null || !result.isSuccess()) {
                    throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
                }
            }
        }
        Map<Long, Integer> after = latestApprovalStates(ids);
        if (ids.stream().anyMatch(id -> after.get(id) == null || !Set.of(PcsFlowStateEnum.CANCELED.getCode(),
                PcsFlowStateEnum.REJECTED.getCode(), PcsFlowStateEnum.RETURNED.getCode()).contains(after.get(id)))) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
    }

    /**
     * 取消审批会使流程记录失效，查询时仍需读取其取消结果；同一单据重提后只检查最新流程，不能拿旧取消记录当作本次结果。
     *
     * @param ids 任务中保存的原待审批单据ID集合
     * @return 单据ID及最新审批状态；未找到流程时不能当作未提交
     */
    private Map<Long, Integer> latestApprovalStates(List<Long> ids) {
        return hiExecutionService.list(new LambdaQueryWrapper<PcsHiExecution>()
                        .select(PcsHiExecution::getId, PcsHiExecution::getFormId, PcsHiExecution::getFlowState)
                        .in(PcsHiExecution::getFormId, ids)
                        .orderByDesc(PcsHiExecution::getId)).stream()
                .collect(Collectors.toMap(PcsHiExecution::getFormId, PcsHiExecution::getFlowState, (latest, older) -> latest));
    }

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更处理异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
