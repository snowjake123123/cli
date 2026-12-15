package com.huake.erp.wms.service;

import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.SagaErrorCode;
import com.huake.erp.saga.dao.SagaInstanceMapper;
import com.huake.erp.saga.dao.SagaStepMapper;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.OperationResultRespDto;
import com.huake.erp.wms.api.dto.SalesRevokeSupersedeReqDto;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.internal.model.InvoiceRevokeRecoveryState;
import com.huake.erp.wms.internal.model.InvoiceRevokeSagaContext;
import com.huake.erp.wms.internal.model.InvoiceRevokeSagaPlan;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.service.inv.WmsInventoryCostSettlementService;
import com.huake.erp.wms.vo.req.InvoiceRevokeRecoveryReq;
import com.huake.erp.wms.vo.resp.InvoiceRevokeRecoveryResp;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 在线销售作废恢复：只替代本地零事实且WMS明确拒绝的旧计划，远程成功只允许原Saga继续。
 *
 * @author kimi0614
 * @since 2026-10-18
 */
@Slf4j
@Service
public class InvoiceRevokeRecoveryService {

    @Resource
    private SagaInstanceMapper instanceMapper;
    @Resource
    private SagaStepMapper stepMapper;
    @Resource
    private WmsInvoiceBaseMapper invoiceMapper;
    @Resource
    private WmsInvoiceSourceLockService sourceLockService;
    @Resource
    private InvoiceRevokePlanService planService;
    @Resource
    private InvoiceRevokeSagaService revokeSagaService;
    @Resource
    private WmsInvRemoteQueryService queryService;
    @Resource
    private WmsInventoryCostSettlementService settlementService;

    /**
     * 只读展示库存、成本、收尾状态及重建的初步条件。
     *
     * @param request 当前租户、组织内的单据与实例
     * @return 分阶段快照
     */
    @Transactional(readOnly = true)
    public InvoiceRevokeRecoveryResp preview(InvoiceRevokeRecoveryReq request) {
        InvoiceRevokeRecoveryState state = load(request, false);
        InvoiceRevokeRecoveryResp response = snapshot(state);
        if (locallyRebuildable(state)) {
            OperationResultRespDto remote = queryService.operationResult(state.saga().getOrgId(), state.remote().getOperationId());
            response.setRebuildAllowed(remotelyRebuildable(state, remote) && costCount(state) == 0);
        }
        log.info("作废恢复只读预览，sagaId={}，status={}，rebuildAllowed={}",
                state.saga().getId(), state.saga().getSagaStatus(), response.getRebuildAllowed());
        return response;
    }

    /**
     * 跨租户原子重建，不校验调用人的单据、租户和组织范围；入口仍由Token认证保护。
     *
     * @param request 旧实例与根单据
     * @return 新SagaID；调用方后续查询新实例进度
     */
    @Transactional(rollbackFor = Exception.class)
    public Long rebuild(InvoiceRevokeRecoveryReq request) {
        if (request == null || !JHLongUtil.isNotNullOrZero(request.getSagaId()) || !JHLongUtil.isNotNullOrZero(request.getInvoiceId())) {
            throw conflict();
        }
        // 1. 重建全程忽略SQL租户过滤；原实例归属仅用于新数据、业务查询和远程调用的上下文。
        SagaInstance target = instanceMapper.selectByIdIgnoreTenant(request.getSagaId());
        if (target == null || !JHLongUtil.isNotNullOrZero(target.getTenantId()) || !JHLongUtil.isNotNullOrZero(target.getOrgId())) {
            throw conflict();
        }
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        SimpleUserInfo previousSimple = SimpleUserContextHolder.getContext();
        boolean previousIgnore = TenantIgnoreContext.isIgnored();
        // 2. 在原实例上下文内重验事实；失败或重复提交也必须恢复请求线程原上下文。
        log.info("作废重建切换业务上下文，sagaId={}，invoiceId={}，orgId={}",
                target.getId(), request.getInvoiceId(), target.getOrgId());
        try {
            TenantIgnoreContext.setIgnore(true);
            HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(target.getTenantId(), target.getOrgId(), target.getCreateBy()));
            // 轻量上下文优先级更高，必须一同摘除，避免计划或新Saga沿用调用人的组织和租户。
            SimpleUserContextHolder.clearContext();
            return rebuildInSagaContext(request);
        } finally {
            // 提交回调创建工作线程前即恢复忽略标记，防止新线程继承跨租户开关并污染后续任务。
            if (!previousIgnore) {
                TenantIgnoreContext.clear();
            }
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
            if (previousSimple == null) {
                SimpleUserContextHolder.clearContext();
            } else {
                SimpleUserContextHolder.setContext(previousSimple);
            }
        }
    }

    /**
     * 在原实例的业务上下文内重验事实并登记替代计划，沿用外层重建事务。
     */
    private Long rebuildInSagaContext(InvoiceRevokeRecoveryReq request) {
        // 1. 实例和步骤当前读锁排除执行器租约，源单锁排除在线业务编辑。
        InvoiceRevokeRecoveryState state = load(request, true);
        if ("INVOICE_REVOKE_REBUILT".equals(state.saga().getLastErrorCode()) && Objects.equals(state.saga().getSagaStatus(), 8)) {
            Long replacement = snapshot(state).getReplacementSagaId();
            if (!JHLongUtil.isNotNullOrZero(replacement)) {
                throw conflict();
            }
            log.info("作废重建重复提交命中，oldSagaId={}，newSagaId={}", state.saga().getId(), replacement);
            return replacement;
        }
        log.info("开始受控作废重建，oldSagaId={}，invoiceId={}", state.saga().getId(), request.getInvoiceId());
        if (!locallyRebuildable(state) || costCount(state) != 0) {
            throw conflict();
        }
        OperationResultRespDto remote = queryService.operationResult(state.saga().getOrgId(), state.remote().getOperationId());
        if (!remotelyRebuildable(state, remote)) {
            throw conflict();
        }
        List<WmsInvoiceBase> invoices = lockedInvoices(state);
        WmsInvoiceBase root = invoices.stream().filter(i -> Objects.equals(i.getInvoiceId(), request.getInvoiceId()))
                .findFirst().orElseThrow(this::conflict);
        InvoiceRevokeSagaPlan plan = planService.build(root, invoices);
        plan.context().setStateSnapshots(state.context().getStateSnapshots());
        plan.context().setCurrency(state.context().getCurrency());
        // 2. 保留全部旧报文和步骤证据。新实例先持久化，封旧确认成功之前不能运行新动作40。
        if (instanceMapper.stopForRebuild(state.saga()) != 1) {
            throw conflict();
        }
        SalesRevokeSupersedeReqDto seal = seal(state, plan, remote);
        Long replacement = revokeSagaService.registerCancelRebuild(plan, seal);
        JSONObject link = new JSONObject();
        link.put("replacementSagaId", replacement);
        link.put("previousErrorCode", state.saga().getLastErrorCode());
        link.put("previousErrorMessage", state.saga().getLastErrorMessage());
        int linked = instanceMapper.update(null, new LambdaUpdateWrapper<SagaInstance>()
                .eq(SagaInstance::getId, state.saga().getId()).eq(SagaInstance::getOrgId, state.saga().getOrgId())
                .eq(SagaInstance::getSagaStatus, 8).eq(SagaInstance::getVersion, state.saga().getVersion() + 1)
                .set(SagaInstance::getLastErrorCode, "INVOICE_REVOKE_REBUILT")
                .set(SagaInstance::getLastErrorMessage, JSON.toJSONString(link)));
        if (linked != 1) {
            throw conflict();
        }
        log.info("作废恢复已登记，oldSagaId={}，newSagaId={}，invoiceId={}", state.saga().getId(), replacement, request.getInvoiceId());
        return replacement;
    }

    /**
     * 校验根单、业务类型和冻结动作；仅预览检查调用人的租户、组织，重建不做此范围校验。
     */
    private InvoiceRevokeRecoveryState load(InvoiceRevokeRecoveryReq request, boolean lock) {
        if (request == null || !JHLongUtil.isNotNullOrZero(request.getSagaId()) || !JHLongUtil.isNotNullOrZero(request.getInvoiceId())) {
            throw conflict();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        SagaInstance saga = lock ? instanceMapper.selectForRebuild(request.getSagaId(), simpleUser.getOrgId())
                : instanceMapper.selectById(request.getSagaId());
        if (saga == null || !Objects.equals(saga.getDeleteFlag(), 0)
                || (!lock && (!Objects.equals(saga.getOrgId(), simpleUser.getOrgId())
                || !Objects.equals(saga.getTenantId(), simpleUser.getTenantId())))
                || !Objects.equals(saga.getBusinessEventType(), SagaBusinessEventTypeEnum.REVOKE.getEventType())
                || !Objects.equals(saga.getBusinessType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                || !Objects.equals(saga.getBusinessId(), request.getInvoiceId())
                || !Objects.equals(saga.getRootBusinessId(), request.getInvoiceId())) {
            throw conflict();
        }
        List<SagaStep> steps = lock ? stepMapper.selectForRebuild(saga.getId(), simpleUser.getOrgId())
                : stepMapper.selectBySagaInstanceId(saga.getId());
        List<SagaStep> remote = steps.stream().filter(s -> Objects.equals(s.getActionType(), 40)).toList();
        InvoiceRevokeSagaContext context = JSON.parseObject(saga.getOldStatePayload(), InvoiceRevokeSagaContext.class);
        if (remote.size() != 1 || context == null || context.getInvoiceIds() == null || context.getInvoiceIds().isEmpty()
                || !Objects.equals(context.getRootInvoiceId(), request.getInvoiceId())
                || (!lock && (!Objects.equals(context.getOrgId(), saga.getOrgId())
                || !Objects.equals(context.getTenantId(), saga.getTenantId())))
                || !context.getInvoiceIds().contains(request.getInvoiceId())
                || context.getInvoiceIds().stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id))
                || context.getStateSnapshots() == null || context.getStateSnapshots().isEmpty()
                || steps.stream().anyMatch(s -> !Objects.equals(s.getSagaInstanceId(), saga.getId())
                || (!lock && (!Objects.equals(s.getOrgId(), simpleUser.getOrgId())
                || !Objects.equals(s.getTenantId(), saga.getTenantId()))))
                || steps.stream().noneMatch(s -> InvoiceCancelReverseFinishSagaHandler.HANDLER_KEY.equals(s.getHandlerKey()))) {
            throw conflict();
        }
        return new InvoiceRevokeRecoveryState(saga, steps, remote.get(0), context);
    }

    /**
     * 只允许原三步骤作废且远程明确失败，本地成本和收尾均未开始。
     */
    private boolean locallyRebuildable(InvoiceRevokeRecoveryState state) {
        LocalDateTime now = LocalDateTime.now();
        return originalThreeSteps(state) && Objects.equals(state.saga().getSagaStatus(), 2)
                && state.saga().getCriticalAt() == null && state.saga().getActiveBusinessKey() != null
                && !Objects.equals(state.saga().getRollbackRequested(), 1)
                && (state.saga().getLeaseUntil() == null || state.saga().getLeaseUntil().isBefore(now))
                && List.of(3, 7).contains(state.remote().getStepStatus())
                && state.steps().stream().allMatch(s -> (s.getLeaseUntil() == null || s.getLeaseUntil().isBefore(now))
                && (Objects.equals(s.getId(), state.remote().getId()) || Objects.equals(s.getStepStatus(), 0)));
    }

    /**
     * 核验旧正向三步骤的类型、顺序与依赖，不能把其他动作或已补偿实例当作候选。
     */
    private boolean originalThreeSteps(InvoiceRevokeRecoveryState state) {
        List<SagaStep> costs = state.steps().stream()
                .filter(s -> InvoiceRevokeCostSagaHandler.HANDLER_KEY.equals(s.getHandlerKey())).toList();
        List<SagaStep> finishes = state.steps().stream()
                .filter(s -> InvoiceCancelReverseFinishSagaHandler.HANDLER_KEY.equals(s.getHandlerKey())).toList();
        return state.steps().size() == 3 && costs.size() == 1 && finishes.size() == 1
                && state.steps().stream().allMatch(s -> Objects.equals(s.getStepPhase(), 1))
                && Objects.equals(state.remote().getStepNo(), 1) && Objects.equals(state.remote().getStepType(), 1)
                && Objects.equals(state.remote().getCriticalFlag(), 1) && state.remote().getDependsOnStepId() == null
                && Objects.equals(costs.get(0).getStepNo(), 2) && Objects.equals(costs.get(0).getStepType(), SagaStepTypeEnum.LOCAL.getValue())
                && Objects.equals(costs.get(0).getDependsOnStepId(), state.remote().getId())
                && Objects.equals(finishes.get(0).getStepNo(), 3) && Objects.equals(finishes.get(0).getStepType(), SagaStepTypeEnum.LOCAL.getValue())
                && Objects.equals(finishes.get(0).getDependsOnStepId(), costs.get(0).getId());
    }

    /**
     * 来源锁后当前读重验单据及其他活动实例，避免旧快照生成新在线计划。
     */
    private List<WmsInvoiceBase> lockedInvoices(InvoiceRevokeRecoveryState state) {
        List<Long> ids = state.context().getInvoiceIds().stream().distinct().sorted().toList();
        // 出运计划实体没有逻辑删除注解，恢复查询必须显式排除已删除单据。
        List<WmsInvoiceBase> before = invoiceMapper.selectList(new LambdaQueryWrapper<WmsInvoiceBase>()
                .in(WmsInvoiceBase::getInvoiceId, ids).eq(WmsInvoiceBase::getOrgId, state.saga().getOrgId())
                .eq(WmsInvoiceBase::getDeleteFlag, 0));
        if (before.size() != ids.size()) {
            throw conflict();
        }
        sourceLockService.acquire(before);
        List<WmsInvoiceBase> current = invoiceMapper.selectList(new LambdaQueryWrapper<WmsInvoiceBase>()
                .in(WmsInvoiceBase::getInvoiceId, ids).eq(WmsInvoiceBase::getOrgId, state.saga().getOrgId())
                .eq(WmsInvoiceBase::getDeleteFlag, 0)
                .orderByAsc(WmsInvoiceBase::getInvoiceId).last("FOR UPDATE"));
        if (current.size() != ids.size() || current.stream().anyMatch(i -> !Objects.equals(i.getBillStatus(), 5)
                || before.stream().noneMatch(old -> Objects.equals(old.getInvoiceId(), i.getInvoiceId())
                && Objects.equals(old.getSourceOrderType(), i.getSourceOrderType())
                && Objects.equals(old.getSourceOrderId(), i.getSourceOrderId())))
                || !instanceMapper.selectActiveByBusinessRootsExcludeId(state.saga().getBusinessType(), ids,
                state.saga().getOrgId(), state.saga().getId()).isEmpty()) {
            throw conflict();
        }
        return current;
    }

    /**
     * 本地步骤状态之外，额外核验原操作名下没有成本事实。
     */
    private long costCount(InvoiceRevokeRecoveryState state) {
        return settlementService.count(new LambdaQueryWrapper<WmsInventoryCostSettlement>()
                .eq(WmsInventoryCostSettlement::getOrgId, state.saga().getOrgId())
                .likeRight(WmsInventoryCostSettlement::getSettlementOrderKey, state.remote().getOperationId() + ":"));
    }

    /**
     * 封旧必须使用 WMS 返回的持久摘要；旧版本缺少摘要时在终止旧实例前拒绝重建。
     */
    private boolean remotelyRebuildable(InvoiceRevokeRecoveryState state, OperationResultRespDto remote) {
        return remote != null && Objects.equals(remote.getOperationId(), state.remote().getOperationId())
                && Objects.equals(remote.getOperationStatus(), 3)
                && Boolean.FALSE.equals(remote.getInventoryMovementEffectiveFlag())
                && remote.getRequestDigest() != null && remote.getRequestDigest().matches("[0-9a-f]{64}");
    }

    /**
     * 固化封旧关系，远程重试不得重新生成操作号或摘要。
     */
    private SalesRevokeSupersedeReqDto seal(InvoiceRevokeRecoveryState state, InvoiceRevokeSagaPlan plan,
                                            OperationResultRespDto remote) {
        SalesRevokeSupersedeReqDto seal = new SalesRevokeSupersedeReqDto();
        seal.setOrgId(state.saga().getOrgId());
        seal.setOriginalOperationId(state.remote().getOperationId());
        // 旧摘要由 WMS 提供并在封旧 CAS 时复核，不跨服务重新序列化历史报文。
        seal.setOriginalRequestDigest(remote.getRequestDigest());
        seal.setReplacementOperationId(plan.request().getOperationId());
        // 新摘要绑定 ERP 冻结报文；封旧处理器会与新库存步骤的持久报文再次核对。
        seal.setReplacementRequestDigest(DigestUtil.sha256Hex(JSON.toJSONString(plan.request())));
        return seal;
    }

    /**
     * 独立展示三个业务阶段，封旧步骤成功不算库存成功。
     */
    private InvoiceRevokeRecoveryResp snapshot(InvoiceRevokeRecoveryState state) {
        InvoiceRevokeRecoveryResp response = new InvoiceRevokeRecoveryResp();
        response.setSagaId(state.saga().getId());
        response.setSagaStatus(state.saga().getSagaStatus());
        response.setInventoryStatus(state.remote().getStepStatus());
        state.steps().stream().filter(s -> InvoiceRevokeCostSagaHandler.HANDLER_KEY.equals(s.getHandlerKey()))
                .findFirst().ifPresent(s -> response.setCostStatus(s.getStepStatus()));
        state.steps().stream().filter(s -> InvoiceCancelReverseFinishSagaHandler.HANDLER_KEY.equals(s.getHandlerKey()))
                .findFirst().ifPresent(s -> response.setFinishStatus(s.getStepStatus()));
        response.setCompleted(Objects.equals(response.getSagaStatus(), 3) && Objects.equals(response.getInventoryStatus(), 2)
                && Objects.equals(response.getCostStatus(), 2) && Objects.equals(response.getFinishStatus(), 2));
        response.setRebuildAllowed(false);
        if ("INVOICE_REVOKE_REBUILT".equals(state.saga().getLastErrorCode())) {
            JSONObject link = JSON.parseObject(state.saga().getLastErrorMessage());
            response.setReplacementSagaId(link.getLong("replacementSagaId"));
        }
        return response;
    }

    /**
     * 使用已有国际化事务冲突错误，拒绝不满足恢复事实门禁的请求。
     */
    private ServiceException conflict() {
        return new ServiceException(SagaErrorCode.ACTIVE_CONFLICT);
    }
}
