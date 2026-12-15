package com.huake.erp.business.service.sale;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.dao.sale.BizSaleOrderChangeMapper;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.internal.model.SaleChangeQuantityExecution;
import com.huake.erp.business.internal.model.SaleChangeQuantitySagaContext;
import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import com.huake.erp.business.service.change.BizSaleChangeQuantityService;
import com.huake.erp.business.service.change.SaleChangeQuantitySagaService;
import com.huake.erp.business.util.BizSourceOrderLockUtil;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import java.util.List;
import java.util.Objects;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 销售变更审批通过后登记处理任务，数量更新全部完成后再标记变更完成；重复回调继续原任务。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class BizSaleChangeApprovalService {

    @Resource
    private BizSaleOrderChangeMapper changeMapper;
    @Lazy
    @Resource
    private BizSaleOrderChangeService changeService;
    @Resource
    private BizSaleChangeQuantityService quantityService;
    @Resource
    private BizSaleChangeQuantityGateService gateService;
    @Resource
    private SaleChangeQuantitySagaService quantitySagaService;
    @Resource
    private SagaCoordinatorService coordinator;
    @Resource
    private SagaExecutor executor;

    /**
     * 取得销售订单锁后核对当前变更版本，并按原状态更新为已受理；数量异步处理期间保持执行中状态和销售冻结状态。
     *
     * @param changeId 审批回调对应的销售变更单ID
     * @param saleType 当前回调约定的销售类型
     * @return 审批受理结果，不代表异步数量已经生效
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approve(Long changeId, Integer saleType) {
        BizSaleOrderChange original = requireChange(changeId);
        return BizSourceOrderLockUtil.executeWithSourceLocks(List.of(original.getSourceOrderId()), () -> {
            BizSaleOrderChange current = requireCurrentChange(changeId);
            if (!Objects.equals(saleType, current.getSourceOrderType())) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, changeId, "销售回调类型不符");
            }
            // 1. 审批已通过或无需审批时，重复回调只继续原任务，不重新计算库存操作。
            if (PcsFlowStateEnum.agree(current.getFlowState())) {
                if (!Objects.equals(current.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                    resume(current);
                }
                return PcsBizEventResult.success();
            }
            if (!pending(current)) {
                log.info("销售变更当前状态已不允许审批通过，忽略迟到的回调，changeId={}，status={}，flow={}",
                        changeId, current.getOrderStatus(), current.getFlowState());
                return PcsBizEventResult.success();
            }
            requireLatest(current);
            gateService.rejectActiveSales(List.of(current.getSourceOrderId()), null);
            BizSaleChangeReqVo diff = changeService.calculateApprovalDiff(current);
            SaleChangeQuantityExecution execution = quantityService.prepare(diff);
            // 2. 审批受理状态与任务登记或直接完成的本地更新在同一事务提交。
            int rows = changeMapper.update(null, new LambdaUpdateWrapper<BizSaleOrderChange>()
                    .eq(BizSaleOrderChange::getId, changeId)
                    .eq(BizSaleOrderChange::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                    .eq(BizSaleOrderChange::getFlowState, PcsFlowStateEnum.PENDING.getCode())
                    .eq(BizSaleOrderChange::getVersion, current.getVersion())
                    .set(BizSaleOrderChange::getFlowState, PcsFlowStateEnum.AGREED.getCode()));
            if (rows != 1) {
                throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
            }
            if (execution != null && quantitySagaService.requiresSaga(execution)) {
                quantitySagaService.register(current, execution);
            } else {
                changeService.completeQuantityChange(current, diff, execution, null);
            }
            log.info("销售变更审批通过，已登记数量处理或直接完成本地更新，changeId={}，async={}", changeId,
                    execution != null && quantitySagaService.requiresSaga(execution));
            return PcsBizEventResult.success();
        });
    }

    /**
     * 最后一个本地步骤重新取得销售订单锁，检查其他未结束任务，再将业务数据和步骤成功状态一起提交。
     *
     * @param context 登记任务时保存的变更版本及最终数量
     * @param sagaId 当前内部处理任务ID，外部接口不可指定
     */
    @Transactional(rollbackFor = Exception.class)
    public void complete(SaleChangeQuantitySagaContext context, Long sagaId) {
        Long saleId = context.execution().sale().getReservationBillId();
        BizSourceOrderLockUtil.executeWithSourceLocks(List.of(saleId), () -> {
            BizSaleOrderChange current = requireCurrentChange(context.changeId());
            requireLatest(current);
            gateService.rejectOriginalTasks(current.getSourceOrderType(), saleId, context.execution().facts(), sagaId);
            if (!Objects.equals(current.getSourceOrderId(), saleId)
                    || !PcsFlowStateEnum.agree(current.getFlowState())) {
                throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
            }
            if (Objects.equals(current.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                log.info("销售变更数据已经更新完成，跳过重复写入，changeId={}", current.getId());
                return;
            }
            if (!Objects.equals(current.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
                throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
            }
            quantityService.verifyFrozen(context.execution());
            changeService.completeQuantityChange(current, context.execution().diff(), context.execution(), sagaId);
        });
    }

    /**
     * 只有当前仍待审批时才处理驳回，不能覆盖已受理并开始数量处理的销售变更。
     *
     * @param changeId 审批回调表单
     * @return 回调结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult reject(Long changeId) {
        log.info("处理销售变更驳回回调，changeId={}", changeId);
        BizSaleOrderChange original = requireChange(changeId);
        return BizSourceOrderLockUtil.executeWithSourceLocks(List.of(original.getSourceOrderId()), () -> {
            BizSaleOrderChange current = requireCurrentChange(changeId);
            if (!pending(current)) {
                return PcsBizEventResult.success();
            }
            gateService.rejectActiveSales(List.of(current.getSourceOrderId()), null);
            changeMapper.update(null, new LambdaUpdateWrapper<BizSaleOrderChange>()
                    .eq(BizSaleOrderChange::getId, changeId)
                    .eq(BizSaleOrderChange::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                    .eq(BizSaleOrderChange::getFlowState, PcsFlowStateEnum.PENDING.getCode())
                    .set(BizSaleOrderChange::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                    .set(BizSaleOrderChange::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(BizSaleOrderChange::getSubmitTime, null));
            return PcsBizEventResult.success();
        });
    }

    private boolean pending(BizSaleOrderChange change) {
        return Objects.equals(change.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                && Objects.equals(change.getFlowState(), PcsFlowStateEnum.PENDING.getCode());
    }

    private BizSaleOrderChange requireChange(Long id) {
        BizSaleOrderChange change = changeMapper.selectById(id);
        if (change == null || !Objects.equals(change.getOrgId(), SecurityUtil.getSimpleUser().getOrgId())) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, id);
        }
        return change;
    }

    /**
     * 取得销售订单锁后，暂时挂起外层事务并重新查询，避免继续使用等待锁之前读到的旧审批状态。
     */
    private BizSaleOrderChange requireCurrentChange(Long id) {
        BizSaleOrderChange row = changeMapper.selectOne(new LambdaQueryWrapper<BizSaleOrderChange>()
                .eq(BizSaleOrderChange::getId, id).eq(BizSaleOrderChange::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .last("FOR UPDATE"));
        if (row == null) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, id);
        }
        return row;
    }

    private void requireLatest(BizSaleOrderChange change) {
        List<BizSaleOrderChange> newer = changeMapper.selectList(new LambdaQueryWrapper<BizSaleOrderChange>()
                .eq(BizSaleOrderChange::getSourceOrderId, change.getSourceOrderId())
                .eq(BizSaleOrderChange::getSourceOrderType, change.getSourceOrderType())
                .gt(BizSaleOrderChange::getVersion, change.getVersion()).last("FOR UPDATE"));
        if (!newer.isEmpty()) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
    }

    private void resume(BizSaleOrderChange change) {
        List<SagaInstance> instances = coordinator.list(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, change.getSourceOrderType())
                .eq(SagaInstance::getBusinessId, change.getId())
                .eq(SagaInstance::getRootBusinessId, change.getSourceOrderId())
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.CHANGE.getEventType()).last("FOR UPDATE"));
        if (instances.size() != 1) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        Long id = instances.get(0).getId();
        SagaTransactionSupport.afterCommit(() -> executor.executeSaga(id));
    }
}
