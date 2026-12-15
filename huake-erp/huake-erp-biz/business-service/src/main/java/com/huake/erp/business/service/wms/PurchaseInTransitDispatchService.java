package com.huake.erp.business.service.wms;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.purchase.BizPurchaseOrderChange;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.wms.common.InTransitRelatedOrderResolver;
import com.huake.erp.business.service.wms.common.InTransitRequestFactory;
import com.huake.erp.business.service.wms.common.InTransitSupplyPlanResolver;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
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
import com.huake.erp.wms.api.dto.InTransitInventoryAdjustItemDto;
import com.huake.erp.wms.api.dto.InTransitInventoryAdjustReqDto;
import com.huake.erp.wms.api.dto.InTransitInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCloseItemDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCloseReqDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateItemDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateReqDto;
import com.huake.erp.wms.api.dto.InTransitInventoryRespDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 采购提交在途形成、变更在途对齐与取消审核在途关闭的可靠派发服务。
 *
 * <p>采购提交事件可靠派发：准备事务内按采购子单登记在途派发组与明细，
 * 事务提交后同步派发，全部成功后由完成处理器生成入库单；WMS 结果未知或完成失败
 * 由恢复任务按原 operationId 与原报文继续，不再出现“在途已形成、入库单生成失败”的不一致。</p>
 *
 * <p>采购变更审批通过后按”WMS 在途 = 采购单当前数量”的目标态对齐：已有在途的行
 * 调整目标有效形成量（加量增/减量释），无在途的新增行补形成在途，已删除的行目标归零。
 * 目标容量按”已实收 + 真实待到货”封顶；超量入库开启时超收直入部分不经过在途，
 * 本次变更加赠品且行存在超收直入覆盖的，先对齐到需求量再紧跟冲销回落，
 * 流水呈现”在途调增 + 冲销在途”成对记录（TX-171）。
 * 在途只在采购提交时形成、变更不联动时两侧数量口径漂移，会导致加量后的入库确认
 * 冲减在途不足被 WMS 终态拒绝（TX-107）。</p>
 *
 * <p>取消审核前按 WMS 在途事实登记在途关闭（动作 13）：只关闭仍有剩余量的行，
 * 全部关闭成功后才回退取消审核本地状态，保证撤回后再提交可在 WMS 重新形成在途。</p>
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Slf4j
@Service
public class PurchaseInTransitDispatchService {

    /**
     * 完成处理器路由键。
     */
    public static final String COMPLETION_HANDLER_KEY = "PURCHASE_SUBMIT";

    /**
     * 在途调整原因编码：0 表示采购变更数量对齐（WMS 侧仅记录，不参与业务分支）。
     */
    private static final int CHANGE_ALIGN_REASON_CODE = 0;

    @Resource
    private BizPurchaseOrderService purchaseOrderService;

    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;

    @Resource
    private InTransitRequestFactory inTransitRequestFactory;

    @Resource
    private InTransitSupplyPlanResolver inTransitSupplyPlanResolver;

    @Resource
    private InTransitRelatedOrderResolver inTransitRelatedOrderResolver;

    @Resource
    private SagaCoordinatorService sagaService;

    @Resource
    private SagaExecutor dispatchExecutor;

    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;

    /**
     * 采购提交后在准备事务内登记在途派发，事务提交后同步执行。
     *
     * @param masterOrderId 采购母单 ID
     */
    public void dispatchPurchaseSubmit(Long masterOrderId) {
        // 1. 查询实际采购子单，无子单时母单自身即业务子单
        List<BizPurchaseOrderBase> children = loadChildren(masterOrderId);
        if (CollUtil.isEmpty(children)) {
            log.warn("采购提交未找到采购单数据，masterOrderId={}", masterOrderId);
            throw new ServiceException(WmsErrorCode.ORDER_DATA_ERROR_CONNOT_GENERATE_ENTRY_ORDER);
        }
        // 2. 事件级冻结生效时间：与操作号同源取各子单提交时间最大值，重复回调摘要一致才能幂等复用；
        //    提交时间缺失属于数据完整性异常，直接拒绝登记并回滚提交事务
        LocalDateTime effectiveAt = effectiveAt(children);
        // 3. 逐子单组装在途明细，全部子单形成量为 0 时无 WMS 动作
        List<SagaStepCommand> details = assembleDetails(children, effectiveAt);
        if (details.isEmpty()) {
            log.info("采购提交无需形成在途，直接本地完成，masterOrderId={}", masterOrderId);
            return;
        }
        // 4. 准备事务内登记派发组与明细，提交后同步派发
        SagaInstance saga = sagaService.register(
                buildRegisterCommand(masterOrderId, children, details));
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
    }

    /**
     * 取消审核前按 WMS 在途事实登记在途关闭 Saga；无剩余在途时无需 WMS 动作。
     *
     * <p>准备阶段先批量查询子单当前在途，只对仍有剩余量的行组装在途冲销（动作 13），
     * 全部关闭成功后才由完成处理器回退取消审核本地状态，保证"撤回-再提交"链路
     * 在 WMS 侧可重新形成在途。提交派发尚未完成时禁止取消审核。</p>
     *
     * @param masterOrderId 采购母单 ID
     * @return true 表示已登记关闭 Saga（本地回退由完成步骤执行）；false 表示无剩余在途，调用方直接本地回退
     */
    public boolean dispatchCancelApprovalTransitClose(Long masterOrderId) {
        if (hasActiveSaga(masterOrderId, SagaBusinessEventTypeEnum.REVOKE.getEventType())) {
            // 已有进行中的取消审核关闭链路，幂等跳过，本地回退由其完成步骤执行
            log.info("采购取消审核关闭 Saga 已存在，幂等跳过，masterOrderId={}", masterOrderId);
            return true;
        }
        if (hasActiveSaga(masterOrderId, null)) {
            // 提交派发等其它 Saga 仍在处理，关闭与其竞争 WMS 在途事实
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        List<BizPurchaseOrderBase> children = loadChildren(masterOrderId);
        if (CollUtil.isEmpty(children)) {
            log.warn("采购取消审核未找到采购单数据，masterOrderId={}", masterOrderId);
            throw new ServiceException(WmsErrorCode.ORDER_DATA_ERROR_CONNOT_GENERATE_ENTRY_ORDER);
        }
        LocalDateTime effectiveAt = effectiveAt(children);
        List<InTransitInventoryRespDto> transits = queryTransits(children);
        int shardNo = 0;
        List<SagaStepCommand> steps = new ArrayList<>();
        for (BizPurchaseOrderBase order : children) {
            SagaStepCommand step = buildCloseStep(order, transits, effectiveAt, shardNo);
            if (step != null) {
                steps.add(step);
                shardNo++;
            }
        }
        if (steps.isEmpty()) {
            log.info("采购取消审核无剩余在途，无需关闭，masterOrderId={}", masterOrderId);
            return false;
        }
        SagaStepCommand completionStep = new SagaStepCommand();
        completionStep.setStepNo(steps.size() + 1);
        completionStep.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        completionStep.setDependsOnStepNo(steps.size());
        completionStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        completionStep.setHandlerKey(PurchaseCancelApprovalCompletionService.COMPLETION_HANDLER_KEY);
        PurchaseTransitCloseContext context = new PurchaseTransitCloseContext();
        context.setMasterOrderId(masterOrderId);
        context.setOperateUserId(SecurityUtil.getSimpleUser().getUserId());
        completionStep.setHandlerPayload(JSON.toJSONString(context));
        steps.add(completionStep);
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.REVOKE.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        command.setBusinessId(masterOrderId);
        command.setRootBusinessId(masterOrderId);
        command.setBusinessCode(children.get(0).getOrderCode());
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("采购取消审核在途关闭 Saga 已登记，sagaId={}，masterOrderId={}，stepCount={}",
                saga.getId(), masterOrderId, steps.size());
        return true;
    }

    /**
     * 采购变更审批通过后按采购单当前数量对齐 WMS 在途库存，事务提交后由 Saga 可靠派发。
     *
     * <p>必须与版本覆盖同事务调用：采购产品行已落为新数量后再组装目标态。已有在途的行
     * 按目标有效形成量调整（加量增加、减量释放），无在途的新增行补形成在途，采购已删除
     * 的行目标归零；数量未变化的行跳过。目标容量按"已实收量 + 真实待到货量"封顶，
     * 超量入库开启时超收直入部分不经过在途，不计入目标避免形成无入库消耗的悬浮在途（TX-171）。
     * 本次变更加赠品且行存在超收直入覆盖时，先对齐到需求量、再紧跟冲销回落到目标容量，
     * 流水呈现"在途调增 + 冲销在途"成对记录。对齐失败由 Saga 按原操作号重试或转人工修复，
     * 不阻塞变更审批事务。采购单在途 Saga 仍在处理（提交派发、取消关闭、上一次变更对齐）
     * 时稳定阻断，避免与在途事实竞争。</p>
     *
     * @param sourceOrderId       变更来源采购单 ID
     * @param changeOrder         采购变更单
     * @param giftIncreaseByLine  本次变更加赠品的产品行增量（产品行 ID -> 正增量），可为 null
     */
    public void dispatchChangeTransitAdjust(Long sourceOrderId, BizPurchaseOrderChange changeOrder,
                                            Map<Long, BigDecimal> giftIncreaseByLine) {
        // 1. 加载采购子单，按母单维度判断在途 Saga 门禁
        List<BizPurchaseOrderBase> children = loadChildren(sourceOrderId);
        if (CollUtil.isEmpty(children)) {
            log.warn("采购变更在途对齐未找到采购单数据，sourceOrderId={}，changeId={}",
                    sourceOrderId, changeOrder.getId());
            return;
        }
        Long sagaBusinessId = transitSagaBusinessId(children.get(0), sourceOrderId);
        if (hasActiveSaga(sagaBusinessId, null)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        // 2. 变更业务时间冻结为库存生效时间，与操作号同源保证重复登记摘要一致
        LocalDateTime effectiveAt = changeEffectiveAt(changeOrder);
        // 3. 批量加载产品行与 WMS 在途事实，按目标态组装调整/形成步骤；无差异时不登记
        List<SagaStepCommand> steps = assembleAlignSteps(children, queryTransits(children), effectiveAt,
                changeOrder.getId(), giftIncreaseByLine);
        if (steps.isEmpty()) {
            log.info("采购变更无需对齐在途，masterOrderId={}，changeId={}", sagaBusinessId, changeOrder.getId());
            return;
        }
        // 4. 准备事务内登记，提交后同步派发
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.CHANGE.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        command.setBusinessId(sagaBusinessId);
        command.setRootBusinessId(sagaBusinessId);
        command.setBusinessCode(children.get(0).getOrderCode());
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("采购变更在途对齐 Saga 已登记，sagaId={}，masterOrderId={}，changeId={}，stepCount={}",
                saga.getId(), sagaBusinessId, changeOrder.getId(), steps.size());
    }

    /**
     * 按采购单当前数量组装在途对齐步骤：先调整已有在途行到目标量，超收直入覆盖的赠品增量
     * 紧跟冲销回落，再补形成无在途的新增行。
     *
     * @param children           采购子单集合
     * @param transits           WMS 在途事实
     * @param effectiveAt        冻结的库存生效时间
     * @param changeId           采购变更单 ID，用于生成稳定操作号
     * @param giftIncreaseByLine 本次变更加赠品的产品行增量（产品行 ID -> 正增量），可为 null
     * @return 对齐步骤集合；数量无差异时为空
     */
    private List<SagaStepCommand> assembleAlignSteps(List<BizPurchaseOrderBase> children,
                                                     List<InTransitInventoryRespDto> transits,
                                                     LocalDateTime effectiveAt, Long changeId,
                                                     Map<Long, BigDecimal> giftIncreaseByLine) {
        List<Long> orderIds = children.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toList());
        Map<Long, List<BizPurchaseOrderProduct>> productsByOrder = purchaseOrderProductService
                .findProductByOrderIds(orderIds).stream()
                .collect(Collectors.groupingBy(BizPurchaseOrderProduct::getPurchaseId));
        Map<Long, BigDecimal> giftIncrease = giftIncreaseByLine == null ? Map.of() : giftIncreaseByLine;
        List<SagaStepCommand> steps = new ArrayList<>();
        int stepNo = 0;
        Integer dependsOnStepNo = null;
        for (BizPurchaseOrderBase order : children) {
            List<BizPurchaseOrderProduct> products = productsByOrder
                    .getOrDefault(order.getOrderId(), new ArrayList<>());
            Map<String, InTransitInventoryRespDto> transitByLine = transitByLineMap(transits, order);
            OriginSourceBillInfoDto origin = inTransitRelatedOrderResolver.resolveOrigin(order);
            // 1. 已有在途的采购行调整到目标量，采购已删除的行目标归零，数量未变的行跳过
            List<InTransitInventoryAdjustItemDto> adjustItems = buildAdjustItems(products, transitByLine,
                    origin, giftIncrease);
            if (!adjustItems.isEmpty()) {
                InTransitInventoryAdjustReqDto data = new InTransitInventoryAdjustReqDto();
                data.setTransitBill(toTransitBill(order));
                data.setAdjustItems(adjustItems);
                data.setAdjustReasonCode(CHANGE_ALIGN_REASON_CODE);
                stepNo += 1;
                steps.add(buildAlignStep(stepNo, dependsOnStepNo, WmsActionTypeEnum.ADJUST_TRANSIT,
                        inTransitRequestFactory.createRequest(adjustOperationId(order, changeId),
                                effectiveAt, order.getOrgId(), data)));
                dependsOnStepNo = stepNo;
            }
            // 2. 超收直入覆盖的赠品增量立即冲销在途：目标容量回落到"已实收+真实待到货"，
            //    与第 1 步同 Saga 串行，流水呈现"在途+N / 冲销在途-N"成对记录（TX-171）
            List<InTransitInventoryAdjustItemDto> releaseItems = buildReleaseItems(products, transitByLine,
                    origin, giftIncrease);
            if (!releaseItems.isEmpty()) {
                InTransitInventoryAdjustReqDto data = new InTransitInventoryAdjustReqDto();
                data.setTransitBill(toTransitBill(order));
                data.setAdjustItems(releaseItems);
                data.setAdjustReasonCode(CHANGE_ALIGN_REASON_CODE);
                stepNo += 1;
                steps.add(buildAlignStep(stepNo, dependsOnStepNo, WmsActionTypeEnum.ADJUST_TRANSIT,
                        inTransitRequestFactory.createRequest(adjustReleaseOperationId(order, changeId),
                                effectiveAt, order.getOrgId(), data)));
                dependsOnStepNo = stepNo;
            }
            // 3. 无在途的新增采购行补形成在途
            List<InTransitInventoryCreateItemDto> createItems = buildCreateItems(order, products, transitByLine);
            if (!createItems.isEmpty()) {
                stepNo += 1;
                steps.add(buildAlignStep(stepNo, dependsOnStepNo, WmsActionTypeEnum.TRANSIT,
                        inTransitRequestFactory.createForm(formOperationId(order, changeId), effectiveAt,
                                order.getOrgId(), toTransitBill(order), createItems)));
                dependsOnStepNo = stepNo;
            }
        }
        return steps;
    }

    /**
     * 组装已有在途行的调整明细：采购行目标量为采购量加赠品量，
     * 在途已无对应采购行的（变更删除行）目标归零释放剩余在途。
     *
     * <p>超量入库开启时超收部分直入正常库存、不经过在途消耗，目标容量按
     * "已实收量 + 真实待到货量"封顶（见 {@link #capacityTargetQty}）；本次变更加赠品
     * 且行存在超收直入覆盖时先对齐到需求量，由紧随的冲销步骤回落（见 {@link #buildReleaseItems}）。</p>
     *
     * @param products      采购单产品行
     * @param transitByLine 来源行与 SKU 维度的在途索引
     * @param origin        源头单据身份，供 WMS 在途流水源头落库
     * @param giftIncrease  本次变更加赠品的产品行增量（产品行 ID -> 正增量）
     * @return 调整明细集合
     */
    private List<InTransitInventoryAdjustItemDto> buildAdjustItems(List<BizPurchaseOrderProduct> products,
                                                                   Map<String, InTransitInventoryRespDto> transitByLine,
                                                                   OriginSourceBillInfoDto origin,
                                                                   Map<Long, BigDecimal> giftIncrease) {
        List<InTransitInventoryAdjustItemDto> adjustItems = new ArrayList<>();
        Set<Long> productLineIds = new HashSet<>();
        for (BizPurchaseOrderProduct product : products) {
            productLineIds.add(product.getId());
            InTransitInventoryRespDto transit = transitByLine
                    .get(transitLineKey(product.getId(), product.getSkuPdId()));
            if (transit == null) {
                continue;
            }
            BigDecimal demand = nullToZero(product.getPurchaseNum()).add(nullToZero(product.getGiveawayNum()));
            // 本次变更加赠品且行存在超收直入覆盖：先对齐到需求量（流水 在途+N），
            // 由紧随的冲销步骤回落到目标容量（流水 冲销在途-N）；其余场景按封顶目标量对齐
            BigDecimal target = directInCoveredQty(demand, product, transit).signum() > 0
                    && giftIncrease.getOrDefault(product.getId(), BigDecimal.ZERO).signum() > 0
                    ? demand : capacityTargetQty(demand, product, transit);
            if (target.compareTo(effectiveFormedQty(transit)) == 0) {
                continue;
            }
            adjustItems.add(toAdjustItem(transit, target, origin));
        }
        for (InTransitInventoryRespDto transit : transitByLine.values()) {
            if (!productLineIds.contains(transit.getTransitBillLineId())
                    && effectiveFormedQty(transit).compareTo(BigDecimal.ZERO) != 0) {
                adjustItems.add(toAdjustItem(transit, BigDecimal.ZERO, origin));
            }
        }
        return adjustItems;
    }

    /**
     * 组装超收直入覆盖赠品增量的冲销明细：仅本次变更加赠品且行存在超收直入覆盖量的行，
     * 目标容量回落到"已实收 + 真实待到货"（需求量 - 超收直入覆盖量）。
     *
     * <p>必须由变更差异的赠品增量圈定而非按状态对齐：否则该行后续任意变更（含改价等
     * 不动数量的变更）都会重复发"调增+冲销"成对流水（TX-171）。</p>
     *
     * @param products      采购单产品行
     * @param transitByLine 来源行与 SKU 维度的在途索引
     * @param origin        源头单据身份，供 WMS 在途流水源头落库
     * @param giftIncrease  本次变更加赠品的产品行增量（产品行 ID -> 正增量）
     * @return 冲销明细集合；无超收直入覆盖时不产生
     */
    private List<InTransitInventoryAdjustItemDto> buildReleaseItems(List<BizPurchaseOrderProduct> products,
                                                                    Map<String, InTransitInventoryRespDto> transitByLine,
                                                                    OriginSourceBillInfoDto origin,
                                                                    Map<Long, BigDecimal> giftIncrease) {
        List<InTransitInventoryAdjustItemDto> releaseItems = new ArrayList<>();
        for (BizPurchaseOrderProduct product : products) {
            if (giftIncrease.getOrDefault(product.getId(), BigDecimal.ZERO).signum() <= 0) {
                continue;
            }
            InTransitInventoryRespDto transit = transitByLine
                    .get(transitLineKey(product.getId(), product.getSkuPdId()));
            if (transit == null) {
                continue;
            }
            BigDecimal demand = nullToZero(product.getPurchaseNum()).add(nullToZero(product.getGiveawayNum()));
            if (directInCoveredQty(demand, product, transit).signum() <= 0) {
                continue;
            }
            releaseItems.add(toAdjustItem(transit, capacityTargetQty(demand, product, transit), origin));
        }
        return releaseItems;
    }

    /**
     * 在途对齐的目标有效形成量 = 已实收量 + 真实待到货量 max(需求量 - 实际入库量, 0)。
     *
     * <p>超量入库开启时超收部分直入正常库存、不经过在途消耗，把需求量全额作为目标会形成
     * 永远无入库消耗的悬浮在途（TX-171）。无超收（实际入库量 &lt;= 需求量）时目标退化为
     * 需求量，与历史行为一致；目标恒不低于已实收量，满足 WMS 在途调整下限校验。</p>
     *
     * @param demand   采购行需求量（采购数量 + 赠品数量）
     * @param product  采购行（取实际入库量）
     * @param transit  在途事实（取已实收量）
     * @return 目标有效形成数量
     */
    private BigDecimal capacityTargetQty(BigDecimal demand, BizPurchaseOrderProduct product,
                                         InTransitInventoryRespDto transit) {
        BigDecimal outstanding = demand.subtract(nullToZero(product.getActualInStorage())).max(BigDecimal.ZERO);
        return nullToZero(transit.getReceivedQty()).add(outstanding);
    }

    /**
     * 超收直入覆盖量 = min(实际入库量, 需求量) - 在途已实收量，即已入库存但永不经过在途
     * 消耗的数量（超量入库开启时超收部分直入正常库存，报文按在途余量拆行冲减、超量部分
     * 冲减偏移为 0）。
     *
     * @param demand  采购行需求量（采购数量 + 赠品数量）
     * @param product 采购行（取实际入库量）
     * @param transit 在途事实（取已实收量）
     * @return 超收直入覆盖数量，下限 0
     */
    private BigDecimal directInCoveredQty(BigDecimal demand, BizPurchaseOrderProduct product,
                                          InTransitInventoryRespDto transit) {
        return nullToZero(product.getActualInStorage()).min(demand)
                .subtract(nullToZero(transit.getReceivedQty())).max(BigDecimal.ZERO);
    }

    /**
     * 组装无在途新增采购行的形成明细，目标形成量为真实待到货量（需求量 - 已实际入库量，
     * 见 {@link #toCreateItem}）。
     *
     * @param order        采购子单
     * @param products     采购单产品行
     * @param transitByLine 来源行与 SKU 维度的在途索引
     * @return 形成明细集合
     */
    private List<InTransitInventoryCreateItemDto> buildCreateItems(BizPurchaseOrderBase order,
                                                                   List<BizPurchaseOrderProduct> products,
                                                                   Map<String, InTransitInventoryRespDto> transitByLine) {
        List<InTransitInventoryCreateItemDto> createItems = new ArrayList<>();
        for (BizPurchaseOrderProduct product : products) {
            if (transitByLine.containsKey(transitLineKey(product.getId(), product.getSkuPdId()))) {
                continue;
            }
            InTransitInventoryCreateItemDto item = toCreateItem(order, product);
            if (item.getFormedQuantity().compareTo(BigDecimal.ZERO) > 0) {
                createItems.add(item);
            }
        }
        return createItems;
    }

    /**
     * 组装单个在途对齐远程步骤；与在途形成/关闭同级的 WMS 库存事实，失败只按原操作号重试。
     */
    private SagaStepCommand buildAlignStep(int stepNo, Integer dependsOnStepNo, WmsActionTypeEnum action,
                                           WarehouseOperationReqDto<?> request) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        step.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setDependsOnStepNo(dependsOnStepNo);
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setActionType(action.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 在途行转调整明细项。
     *
     * @param transit 在途事实
     * @param target  目标有效形成数量
     * @param origin  源头单据身份
     * @return 调整明细项
     */
    private InTransitInventoryAdjustItemDto toAdjustItem(InTransitInventoryRespDto transit, BigDecimal target,
                                                         OriginSourceBillInfoDto origin) {
        InTransitInventoryAdjustItemDto item = new InTransitInventoryAdjustItemDto();
        SourceBillProductInfoDto line = new SourceBillProductInfoDto();
        line.setSourceBillPdId(transit.getTransitBillLineId());
        line.setLineKey(String.valueOf(transit.getTransitBillLineId()));
        item.setTransitBillProduct(line);
        item.setPdId(transit.getPdId());
        item.setSkuPdId(transit.getSkuPdId());
        item.setTargetEffectiveFormedQuantity(target);
        item.setOriginSourceBill(origin);
        return item;
    }

    /**
     * 按来源单据过滤并索引当前在途，键为"来源产品行 ID|SKU 产品 ID"。
     */
    private Map<String, InTransitInventoryRespDto> transitByLineMap(List<InTransitInventoryRespDto> transits,
                                                                    BizPurchaseOrderBase order) {
        return transits.stream()
                .filter(transit -> transit.getTransitBill() != null
                        && Objects.equals(transit.getTransitBill().getTransitBillId(), order.getOrderId()))
                .collect(Collectors.toMap(
                        transit -> transitLineKey(transit.getTransitBillLineId(), transit.getSkuPdId()),
                        transit -> transit, (first, second) -> first));
    }

    /**
     * 在途单桶化后的当前有效形成数量 = 形成量 + 调增量 - 释放量。
     */
    private BigDecimal effectiveFormedQty(InTransitInventoryRespDto transit) {
        return nullToZero(transit.getFormedQty()).add(nullToZero(transit.getIncreasedQty()))
                .subtract(nullToZero(transit.getReleasedQty()));
    }

    /**
     * 在途索引键：来源产品行 ID 与 SKU 产品 ID 联合定位一条在途。
     */
    private String transitLineKey(Long sourceBillPdId, Long skuPdId) {
        return sourceBillPdId + "|" + skuPdId;
    }

    /**
     * 稳定调整操作号：采购子单 ID + 变更单 ID，同一变更事件的重试按原键幂等。
     */
    private String adjustOperationId(BizPurchaseOrderBase order, Long changeId) {
        return "ERP-PO-TRANSIT-ADJUST-" + order.getOrderId() + "-" + changeId;
    }

    /**
     * 稳定冲销操作号：采购子单 ID + 变更单 ID，区别于对齐调整操作号，
     * 超收直入覆盖赠品增量的冲销步骤重试按原键幂等。
     */
    private String adjustReleaseOperationId(BizPurchaseOrderBase order, Long changeId) {
        return "ERP-PO-TRANSIT-ADJUST-RELEASE-" + order.getOrderId() + "-" + changeId;
    }

    /**
     * 稳定补形成操作号：采购子单 ID + 变更单 ID，区别于提交事件的在途形成操作号。
     */
    private String formOperationId(BizPurchaseOrderBase order, Long changeId) {
        return "ERP-PO-TRANSIT-FORM-" + order.getOrderId() + "-" + changeId;
    }

    /**
     * 变更业务时间冻结为库存生效时间：优先提交时间，缺失时回退变更时间；
     * 两者都缺失属于数据完整性异常，拒绝登记保证重复登记摘要稳定。
     */
    private LocalDateTime changeEffectiveAt(BizPurchaseOrderChange changeOrder) {
        Date businessTime = changeOrder.getSubmitTime() != null
                ? changeOrder.getSubmitTime() : changeOrder.getChangeTime();
        if (businessTime == null) {
            log.error("采购变更单业务时间为空，拒绝登记在途对齐 Saga，changeId={}", changeOrder.getId());
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, changeOrder.getId());
        }
        return LocalDateTime.ofInstant(businessTime.toInstant(), ZoneId.systemDefault());
    }

    /**
     * 在途 Saga 的母单业务身份：与提交派发、取消关闭同键，保证活动门禁互相可见。
     */
    private Long transitSagaBusinessId(BizPurchaseOrderBase sourceOrder, Long sourceOrderId) {
        return JHLongUtil.isNotNullOrZero(sourceOrder.getMasterOrderId())
                ? sourceOrder.getMasterOrderId() : sourceOrderId;
    }

    /**
     * 批量查询子单当前 WMS 在途事实；查询失败或响应不完整按存在未知在途处理，禁止继续。
     */
    private List<InTransitInventoryRespDto> queryTransits(List<BizPurchaseOrderBase> children) {
        InTransitInventoryBatchQueryReqDto request = new InTransitInventoryBatchQueryReqDto();
        request.setOrgId(children.get(0).getOrgId());
        request.setTransitBills(children.stream().map(this::toTransitBill).collect(Collectors.toList()));
        BaseResult<List<InTransitInventoryRespDto>> result = remoteWmsQueryService.inTransitInventoryBatchQuery(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        return result.getData();
    }

    /**
     * 组装单个采购子单的在途关闭步骤；只关闭未实收仍有剩余量且未关闭的行。
     *
     * @return 关闭步骤；该子单无剩余在途时返回 null
     */
    private SagaStepCommand buildCloseStep(BizPurchaseOrderBase order,
                                           List<InTransitInventoryRespDto> transits,
                                           LocalDateTime effectiveAt, int shardNo) {
        List<InTransitInventoryCloseItemDto> closeItems = transits.stream()
                .filter(transit -> transit.getTransitBill() != null
                        && Objects.equals(transit.getTransitBill().getTransitBillId(), order.getOrderId()))
                .filter(transit -> transit.getRemainingQty() != null
                        && transit.getRemainingQty().signum() > 0
                        && !Integer.valueOf(3).equals(transit.getStatus())
                        && !Integer.valueOf(3).equals(transit.getInTransitInventoryType()))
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
                .collect(Collectors.toList());
        if (closeItems.isEmpty()) {
            return null;
        }
        InTransitInventoryCloseReqDto data = new InTransitInventoryCloseReqDto();
        data.setTransitBill(toTransitBill(order));
        data.setCloseItems(closeItems);
        data.setCloseReasonCode(0);
        WarehouseOperationReqDto<InTransitInventoryCloseReqDto> request =
                inTransitRequestFactory.createRequest(closeOperationId(order), effectiveAt,
                        order.getOrgId(), data);
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(shardNo + 1);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        // 在途关闭与在途形成同级的 WMS 库存事实，失败只按原操作号重试
        step.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setDependsOnStepNo(shardNo == 0 ? null : shardNo);
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setActionType(WmsActionTypeEnum.TRANSIT_REVERSE.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 稳定关闭操作号：与形成操作号同源（子单 ID + 提交时间毫秒），同一提交事件的关闭重试按原键幂等。
     */
    private String closeOperationId(BizPurchaseOrderBase order) {
        long submitTime = order.getSubmitDate() == null ? 0L : order.getSubmitDate().getTime();
        return "ERP-PO-TRANSIT-CLOSE-" + order.getOrderId() + "-" + submitTime;
    }

    /**
     * 按业务类型与单据判断活动 Saga；eventType 为空时匹配任意事件。
     */
    private boolean hasActiveSaga(Long masterOrderId, String eventType) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long count = sagaService.count(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                .eq(SagaInstance::getBusinessId, masterOrderId)
                .eq(eventType != null, SagaInstance::getBusinessEventType, eventType)
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return count != null && count > 0;
    }

    /**
     * 查询母单下的实际采购子单，单据体系无子单时返回母单自身。
     */
    private List<BizPurchaseOrderBase> loadChildren(Long masterOrderId) {
        List<BizPurchaseOrderBase> children = purchaseOrderService
                .list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                        .eq(BizPurchaseOrderBase::getMasterOrderId, masterOrderId));
        if (CollUtil.isNotEmpty(children)) {
            return children;
        }
        BizPurchaseOrderBase order = purchaseOrderService.getById(masterOrderId);
        return order == null ? new ArrayList<>() : new ArrayList<>(List.of(order));
    }

    /**
     * 批量组装各子单的 WMS 在途派发明细：产品一次批量查询，形成量为 0 的行剔除，
     * 全部为 0 的子单不生成明细。
     */
    private List<SagaStepCommand> assembleDetails(List<BizPurchaseOrderBase> children,
                                                           LocalDateTime effectiveAt) {
        List<Long> orderIds = children.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toList());
        // 产品行统一批量加载，避免逐子单查询
        Map<Long, List<BizPurchaseOrderProduct>> productsByOrder = purchaseOrderProductService
                .findProductByOrderIds(orderIds).stream()
                .collect(Collectors.groupingBy(BizPurchaseOrderProduct::getPurchaseId));
        List<SagaStepCommand> details = new ArrayList<>();
        int shardNo = 0;
        for (BizPurchaseOrderBase order : children) {
            List<SagaStepCommand> orderDetails = buildOrderDetail(order,
                    productsByOrder.getOrDefault(order.getOrderId(), new ArrayList<>()), effectiveAt, shardNo);
            if (!orderDetails.isEmpty()) {
                details.addAll(orderDetails);
                shardNo++;
            }
        }
        return details;
    }

    /**
     * 组装单个采购子单的派发明细，一个子单一条明细（WMS 请求级在途单据字段约束）。
     */
    private List<SagaStepCommand> buildOrderDetail(BizPurchaseOrderBase order,
                                                            List<BizPurchaseOrderProduct> products,
                                                            LocalDateTime effectiveAt, int shardNo) {
        List<InTransitInventoryCreateItemDto> items = new ArrayList<>();
        for (BizPurchaseOrderProduct product : products) {
            InTransitInventoryCreateItemDto item = toCreateItem(order, product);
            if (item.getFormedQuantity().compareTo(BigDecimal.ZERO) > 0) {
                items.add(item);
            }
        }
        if (items.isEmpty()) {
            return new ArrayList<>();
        }
        WarehouseOperationReqDto<InTransitInventoryCreateReqDto> request =
                inTransitRequestFactory.createForm(operationId(order), effectiveAt, order.getOrgId(),
                        toTransitBill(order), items);
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(shardNo + 1);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        step.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        step.setExecutorKey(WmsSagaRouteEnum.TRANSIT.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setDependsOnStepNo(shardNo == 0 ? null : shardNo);
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setActionType(WmsActionTypeEnum.TRANSIT.getActionType());
        step.setRequest(request);
        return List.of(step);
    }

    /**
     * 组装登记命令：完成上下文与单据状态快照在准备事务内固化。
     */
    private SagaRegisterCommand buildRegisterCommand(Long masterOrderId,
                                                            List<BizPurchaseOrderBase> children,
                                                            List<SagaStepCommand> details) {
        PurchaseDispatchContext context = new PurchaseDispatchContext();
        context.setMasterOrderId(masterOrderId);
        context.setChildOrderIds(children.stream()
                .map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toList()));
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SUBMIT.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        command.setBusinessId(masterOrderId);
        command.setRootBusinessId(masterOrderId);
        command.setBusinessCode(children.get(0).getOrderCode());
        command.setOldStateJson(buildOldStateJson(children));
        List<SagaStepCommand> steps = new ArrayList<>(details);
        SagaStepCommand completionStep = new SagaStepCommand();
        completionStep.setStepNo(steps.size() + 1);
        completionStep.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        completionStep.setDependsOnStepNo(steps.size());
        completionStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        completionStep.setHandlerKey(COMPLETION_HANDLER_KEY);
        completionStep.setHandlerPayload(JSON.toJSONString(context));
        steps.add(completionStep);
        command.setSteps(steps);
        return command;
    }

    /**
     * 稳定操作号：采购子单 ID + 提交时间毫秒，撤回清空提交时间后再次提交自然生成新事件操作号。
     */
    private String operationId(BizPurchaseOrderBase order) {
        long submitTime = order.getSubmitDate() == null ? 0L : order.getSubmitDate().getTime();
        return "ERP-PO-TRANSIT-" + order.getOrderId() + "-" + submitTime;
    }

    /**
     * 稳定生效时间：与操作号同取子单提交时间（多子单取最大值），重复回调摘要一致才能幂等复用。
     *
     * <p>提交时间缺失属于数据完整性异常，直接拒绝登记并回滚提交事务；
     * 用当前时间兜底会破坏报文摘要的幂等复用，不允许。</p>
     */
    private LocalDateTime effectiveAt(List<BizPurchaseOrderBase> children) {
        Date maxSubmitDate = null;
        for (BizPurchaseOrderBase order : children) {
            Date submitDate = order.getSubmitDate();
            if (submitDate == null) {
                log.error("采购单提交时间为空，拒绝登记在途 Saga，orderId={}", order.getOrderId());
                throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, order.getOrderCode());
            }
            if (maxSubmitDate == null || submitDate.after(maxSubmitDate)) {
                maxSubmitDate = submitDate;
            }
        }
        return LocalDateTime.ofInstant(maxSubmitDate.toInstant(), ZoneId.systemDefault());
    }

    /**
     * 单条产品行转在途明细项，供货计划解析沿用既有解析器（其内部按计划查询为既有行为）。
     *
     * <p>形成量按真实待到货量封顶：需求量 - 已实际入库量（撤回后再提交等场景已收部分
     * 不再经过在途消耗，全额形成会留下无入库消耗的悬浮在途，TX-171）；无已入库时等于需求量。</p>
     */
    private InTransitInventoryCreateItemDto toCreateItem(BizPurchaseOrderBase order,
                                                         BizPurchaseOrderProduct product) {
        InTransitInventoryCreateItemDto item = new InTransitInventoryCreateItemDto();
        SourceBillProductInfoDto line = new SourceBillProductInfoDto();
        line.setSourceBillPdId(product.getId());
        line.setLineKey(String.valueOf(product.getId()));
        item.setTransitBillProduct(line);
        item.setInTransitInventoryType(0);
        item.setPdId(product.getPdId());
        item.setSkuPdId(product.getSkuPdId());
        // 形成量 = max(需求量 - 已实际入库量, 0)，首次提交（无已入库）时与需求量一致
        item.setFormedQuantity(nullToZero(product.getPurchaseNum()).add(nullToZero(product.getGiveawayNum()))
                .subtract(nullToZero(product.getActualInStorage())).max(BigDecimal.ZERO));
        item.setLinkedSupplyPlanQuantity(BigDecimal.ZERO);
        if (BizSourceBillTypeEnum.SUPPLY_PLAN.getValue().equals(order.getSourceOrderType())) {
            inTransitSupplyPlanResolver.apply(item, order.getSourceOrderId(), BizPdStockUpEnum.PURCHASE.getStockUp());
        }
        // 采购单冻结的关联销售/售后订单身份一并带给 WMS，供在途展示与占用归属使用
        inTransitRelatedOrderResolver.apply(item, order, product);
        return item;
    }

    private TransitBillInfoDto toTransitBill(BizPurchaseOrderBase order) {
        TransitBillInfoDto transitBill = new TransitBillInfoDto();
        transitBill.setTransitBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        transitBill.setTransitBillId(order.getOrderId());
        transitBill.setTransitBillCode(order.getOrderCode());
        transitBill.setTransitBillCreatorId(order.getPreparedBy());
        return transitBill;
    }

    /**
     * 受影响采购子单事件后状态快照，供人工处置参考。
     */
    private String buildOldStateJson(List<BizPurchaseOrderBase> children) {
        List<PurchaseOrderStateSnapshot> snapshots = children.stream().map(order -> {
            PurchaseOrderStateSnapshot snapshot = new PurchaseOrderStateSnapshot();
            snapshot.setOrderId(order.getOrderId());
            snapshot.setOrderStatus(order.getOrderStatus());
            snapshot.setFlowState(order.getFlowState());
            return snapshot;
        }).collect(Collectors.toList());
        return JSON.toJSONString(snapshots);
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
