package com.huake.erp.business.service.wms.common;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.InTransitInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCloseItemDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCloseReqDto;
import com.huake.erp.wms.api.dto.InTransitInventoryRespDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 订单未实存在途关闭 Saga 登记服务（采购、生产、委外订单作废、关闭、撤回共用）。
 *
 * <p>订单逆向（作废、关闭、撤回、供货计划撤回删除）本地事务内按 WMS 在途实况登记
 * 在途关闭（动作 13）Saga，事务提交后派发；只关闭仍有剩余量且未关闭的行，无剩余在途
 * 时不登记。在途形成（SUBMIT）或变更对齐（CHANGE）Saga 仍在处理时稳定阻断逆向，
 * 避免关闭与形成、调整竞争同一在途事实；同一事务内重复触发时按 TRANSIT_CLOSE
 * 活动事件幂等跳过（采购母单与子单链路会先后调用）。已收货订单作废时，冲销动作 4
 * 会在关闭决策之后才把货退回在途，由冲销收尾处理器通过
 * {@link #registerTransitCloseAfterReverse} 补登关闭。</p>
 *
 * @author 杨海生
 * @since 2026-09-20
 */
@Slf4j
@Service
public class OrderTransitCloseSagaService {

    /**
     * 已关闭的在途状态编码（WMS 侧 3 表示已关闭）。
     */
    private static final int TRANSIT_CLOSED_STATUS = 3;

    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;
    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;
    @Resource
    private InTransitRequestFactory inTransitRequestFactory;

    /**
     * 在订单逆向本地事务内登记未实存在途关闭 Saga（动作 13）。
     *
     * @param transitBills 本次需要关闭在途的订单身份集合（采购合并单需含全部子单）
     * @param orgId        组织 ID
     * @param businessType 订单业务类型（与在途形成 Saga 同键：采购/生产/委外订单）
     * @param sagaBusinessId Saga 业务身份（采购合并单为母单 ID，其余为订单自身 ID）
     * @param operationPrefix 稳定操作号前缀（按业务域区分，如 ERP-PO-TRANSIT-CLOSE-VOID-）
     */
    public void registerTransitClose(List<TransitBillInfoDto> transitBills, Long orgId, Integer businessType,
                                     Long sagaBusinessId, String operationPrefix) {
        registerTransitClose(transitBills, orgId, businessType, sagaBusinessId, operationPrefix, true);
    }

    /**
     * 入库冲销收尾后补登在途关闭 Saga（动作 13）。
     *
     * <p>冲销动作 4 会把已收货数量退回在途，而订单作废/关闭事务内按当时在途实况登记关闭时，
     * 剩余量为 0（已全部收货）会跳过登记，导致冲销退回的在途无人关闭、永久虚挂。本入口供
     * 冲销收尾处理器在源订单已进入作废/关闭终态时补登关闭；已有活动关闭 Saga 时抛错重试而非
     * 幂等跳过——活动 Saga 只覆盖其登记时刻已存在的在途行，本批冲销新退回的行必须等其完成后再关。</p>
     *
     * @param transitBills 本次需要关闭在途的订单身份集合（采购合并单需含全部子单）
     * @param orgId        组织 ID
     * @param businessType 订单业务类型（与在途形成 Saga 同键：采购/生产/委外订单）
     * @param sagaBusinessId Saga 业务身份（采购合并单为母单 ID，其余为订单自身 ID）
     * @param operationPrefix 稳定操作号前缀（按业务域区分，如 ERP-PO-TRANSIT-CLOSE-VOID-）
     */
    public void registerTransitCloseAfterReverse(List<TransitBillInfoDto> transitBills, Long orgId,
                                                 Integer businessType, Long sagaBusinessId, String operationPrefix) {
        registerTransitClose(transitBills, orgId, businessType, sagaBusinessId, operationPrefix, false);
    }

    /**
     * 在途关闭登记统一实现。
     *
     * @param skipWhenActive true 已有活动关闭 Saga 时幂等跳过；false 抛错由调用方重试
     */
    private void registerTransitClose(List<TransitBillInfoDto> transitBills, Long orgId, Integer businessType,
                                      Long sagaBusinessId, String operationPrefix, boolean skipWhenActive) {
        if (CollUtil.isEmpty(transitBills)) {
            return;
        }
        // 1. 在途形成或变更对齐 Saga 仍在处理时阻断逆向：关闭会与形成、调整竞争同一在途事实
        if (hasActiveSaga(businessType, sagaBusinessId, SagaBusinessEventTypeEnum.SUBMIT.getEventType())
                || hasActiveSaga(businessType, sagaBusinessId, SagaBusinessEventTypeEnum.CHANGE.getEventType())) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        // 2. 同一事务内母子单链路重复触发时幂等跳过（首次登记的关闭 Saga 已覆盖全部子单在途）
        if (hasActiveSaga(businessType, sagaBusinessId, SagaBusinessEventTypeEnum.TRANSIT_CLOSE.getEventType())) {
            if (skipWhenActive) {
                log.info("订单逆向在途关闭 Saga 已存在，幂等跳过，businessType={}，sagaBusinessId={}",
                        businessType, sagaBusinessId);
                return;
            }
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        // 3. 按 WMS 在途实况组装关闭步骤：只关闭仍有剩余量且未关闭的行
        List<InTransitInventoryRespDto> transits = queryTransits(transitBills, orgId);
        LocalDateTime effectiveAt = LocalDateTime.now();
        long eventTime = System.currentTimeMillis();
        List<SagaStepCommand> steps = new ArrayList<>();
        for (TransitBillInfoDto bill : transitBills) {
            SagaStepCommand step = buildCloseStep(bill, transits, orgId, effectiveAt, operationPrefix, eventTime,
                    steps.size());
            if (step != null) {
                steps.add(step);
            }
        }
        if (steps.isEmpty()) {
            log.info("订单逆向无剩余在途，无需关闭，businessType={}，sagaBusinessId={}", businessType, sagaBusinessId);
            return;
        }
        // 4. 登记单事件关闭 Saga，逆向事务提交后派发；失败只按原操作号重试
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.TRANSIT_CLOSE.getEventType());
        command.setBusinessType(businessType);
        command.setBusinessId(sagaBusinessId);
        command.setRootBusinessId(sagaBusinessId);
        command.setBusinessCode(transitBills.get(0).getTransitBillCode());
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("订单逆向在途关闭 Saga 已登记，sagaId={}，businessType={}，sagaBusinessId={}，stepCount={}",
                saga.getId(), businessType, sagaBusinessId, steps.size());
    }

    /**
     * 组装单个订单的在途关闭步骤；只关闭未实收仍有剩余量且未关闭的行。
     *
     * @return 关闭步骤；该订单无剩余在途时返回 null
     */
    private SagaStepCommand buildCloseStep(TransitBillInfoDto bill, List<InTransitInventoryRespDto> transits,
                                           Long orgId, LocalDateTime effectiveAt, String operationPrefix,
                                           long eventTime, int stepIndex) {
        List<InTransitInventoryCloseItemDto> closeItems = transits.stream()
                .filter(transit -> transit.getTransitBill() != null
                        && Objects.equals(transit.getTransitBill().getTransitBillId(), bill.getTransitBillId()))
                .filter(transit -> transit.getRemainingQty() != null
                        && transit.getRemainingQty().signum() > 0
                        && !Integer.valueOf(TRANSIT_CLOSED_STATUS).equals(transit.getStatus())
                        && !Integer.valueOf(TRANSIT_CLOSED_STATUS).equals(transit.getInTransitInventoryType()))
                .map(transit -> {
                    InTransitInventoryCloseItemDto item = new InTransitInventoryCloseItemDto();
                    SourceBillProductInfoDto line = new SourceBillProductInfoDto();
                    line.setSourceBillPdId(transit.getTransitBillLineId());
                    line.setLineKey(String.valueOf(transit.getTransitBillLineId()));
                    item.setTransitBillProduct(line);
                    item.setPdId(transit.getPdId());
                    item.setSkuPdId(transit.getSkuPdId());
                    return item;
                })
                .toList();
        if (closeItems.isEmpty()) {
            return null;
        }
        InTransitInventoryCloseReqDto data = new InTransitInventoryCloseReqDto();
        data.setTransitBill(bill);
        data.setCloseItems(closeItems);
        data.setCloseReasonCode(0);
        WarehouseOperationReqDto<InTransitInventoryCloseReqDto> request =
                inTransitRequestFactory.createRequest(operationPrefix + bill.getTransitBillId() + "-" + eventTime,
                        effectiveAt, orgId, data);
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepIndex + 1);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        // 在途关闭与在途形成同级的 WMS 库存事实，失败只按原操作号重试
        step.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setDependsOnStepNo(stepIndex == 0 ? null : stepIndex);
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setActionType(WmsActionTypeEnum.TRANSIT_REVERSE.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 批量查询订单当前 WMS 在途事实；查询失败按存在未知在途处理，禁止继续逆向。
     */
    private List<InTransitInventoryRespDto> queryTransits(List<TransitBillInfoDto> transitBills, Long orgId) {
        InTransitInventoryBatchQueryReqDto request = new InTransitInventoryBatchQueryReqDto();
        request.setOrgId(orgId);
        request.setTransitBills(transitBills);
        BaseResult<List<InTransitInventoryRespDto>> result =
                remoteWmsQueryService.inTransitInventoryBatchQuery(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        return result.getData();
    }

    /**
     * 按业务类型、单据与事件判断活动 Saga。
     */
    private boolean hasActiveSaga(Integer businessType, Long sagaBusinessId, String eventType) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long count = sagaService.count(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, businessType)
                .eq(SagaInstance::getBusinessId, sagaBusinessId)
                .eq(SagaInstance::getBusinessEventType, eventType)
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return count != null && count > 0;
    }
}
