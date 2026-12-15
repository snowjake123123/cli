package com.huake.erp.pm.service.wms;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.wms.common.InTransitRelatedOrderResolver;
import com.huake.erp.business.service.wms.common.InTransitRequestFactory;
import com.huake.erp.business.service.wms.common.InTransitSupplyPlanResolver;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import com.huake.erp.pm.service.PmOutsourcingOrderProductService;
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
import com.huake.erp.wms.api.dto.InTransitInventoryCreateItemDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateReqDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 委外订单审批通过后的在途形成。
 *
 * <p>审核事件改为单步骤在途 Saga：操作号由订单审核前最后更新时间派生并冻结请求，
 * 同一审核事件重试按原操作号回放，驳回后重新提交审核自然生成新操作号；WMS 结果未知
 * 由恢复任务继续，在途只形成一次。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class OutsourcingInTransitService {

    private static final int OUTSOURCING_IN_TRANSIT_TYPE = 2;
    private static final String OPERATION_PREFIX = "ERP-OB-TRANSIT-";

    @Resource
    private PmOutsourcingOrderProductService outsourcingOrderProductService;
    @Resource
    private InTransitRequestFactory inTransitRequestFactory;
    @Resource
    private InTransitSupplyPlanResolver inTransitSupplyPlanResolver;
    @Resource
    private InTransitRelatedOrderResolver inTransitRelatedOrderResolver;
    @Resource
    private BizProductionOrderBaseMapper productionOrderBaseMapper;
    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;

    /**
     * 委外订单审核通过后在审核事务内登记在途形成 Saga，事务提交后派发。
     *
     * @param order 委外订单实体
     */
    public void formAfterApproved(PmOutsourcingOrder order) {
        // 1. 加载委外订单产品行，订单级供货计划来源提升到循环外解析，避免逐行查询
        Long supplyPlanId = supplyPlanId(order);
        List<InTransitInventoryCreateItemDto> items = outsourcingOrderProductService
                .getProductByOrderId(order.getOrderId()).stream()
                .map(product -> toCreateItem(order, product, supplyPlanId))
                .filter(item -> item.getFormedQuantity().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.toList());
        if (items.isEmpty()) {
            return;
        }
        // 2. 循环外按订单批量解析冻结的关联销售/售后订单身份，避免按产品行逐条查询
        inTransitRelatedOrderResolver.applyAll(items, order);
        // 3. 同一审核事件重复回调幂等跳过：事件时间与操作号同源固化，摘要一致由登记器兜底复用
        if (isTransitActive(order.getOrderId())) {
            log.info("委外订单审核在途已存在活动 Saga，幂等跳过登记，orderId={}", order.getOrderId());
            return;
        }
        // 4. 按稳定操作号登记单步骤在途 Saga，审核事务提交后异步派发
        WarehouseOperationReqDto<InTransitInventoryCreateReqDto> request = inTransitRequestFactory.createForm(
                operationId(order), effectiveAt(order), order.getOrgId(), toTransitBill(order), items);
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SHIP.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        command.setBusinessId(order.getOrderId());
        command.setRootBusinessId(order.getOrderId());
        command.setBusinessCode(order.getBillCode());
        command.setSteps(List.of(transitStep(request)));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("委外订单审核在途 Saga 已登记，sagaId={}，orderId={}，operationId={}",
                saga.getId(), order.getOrderId(), request.getOperationId());
    }

    /**
     * 构造动作 11 在途形成远程步骤；在途为不可逆库存事实，失败只按原操作号重试。
     */
    private SagaStepCommand transitStep(WarehouseOperationReqDto<InTransitInventoryCreateReqDto> request) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(1);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        step.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        step.setExecutorKey(WmsSagaRouteEnum.TRANSIT.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        // 动作 11 被 WMS 明确拒绝时按业务失败终态关闭并释放门禁键，后续入库按无在途冲减处理
        step.setFailureHandlerKey(OutsourcingTransitFailureSagaHandler.HANDLER_KEY);
        step.setActionType(WmsActionTypeEnum.TRANSIT.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 稳定操作号：订单 ID + 审核前最后更新时间毫秒，重新提交后再次审核自然生成新事件操作号。
     */
    private String operationId(PmOutsourcingOrder order) {
        long lastUpdateTime = order.getUpdateTime() == null ? 0L : order.getUpdateTime().getTime();
        return OPERATION_PREFIX + order.getOrderId() + "-" + lastUpdateTime;
    }

    /**
     * 稳定生效时间：与操作号同取审核前最后更新时间，重复回调摘要一致才能幂等复用。
     *
     * <p>更新时间缺失属于数据完整性异常，直接拒绝登记并回滚审核事务；
     * 用当前时间兜底会破坏操作号与报文摘要的幂等复用，不允许。</p>
     */
    private LocalDateTime effectiveAt(PmOutsourcingOrder order) {
        Date updateTime = order.getUpdateTime();
        if (updateTime == null) {
            log.error("委外订单更新时间为空，拒绝登记在途 Saga，orderId={}", order.getOrderId());
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, order.getBillCode());
        }
        return LocalDateTime.ofInstant(updateTime.toInstant(), ZoneId.systemDefault());
    }

    /**
     * 按"订单 + SHIP 事件"精确判断活动在途 Saga，不误判辅料占用链路。
     */
    private boolean isTransitActive(Long orderId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        long count = sagaService.count(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue())
                .eq(SagaInstance::getBusinessId, orderId)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.SHIP.getEventType())
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return count > 0;
    }

    private TransitBillInfoDto toTransitBill(PmOutsourcingOrder order) {
        TransitBillInfoDto transitBill = new TransitBillInfoDto();
        transitBill.setTransitBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        transitBill.setTransitBillId(order.getOrderId());
        transitBill.setTransitBillCode(order.getBillCode());
        transitBill.setTransitBillCreatorId(order.getPreparedBy());
        return transitBill;
    }

    private InTransitInventoryCreateItemDto toCreateItem(PmOutsourcingOrder order, PmOutsourcingOrderProduct product,
                                                         Long supplyPlanId) {
        SourceBillProductInfoDto line = new SourceBillProductInfoDto();
        line.setSourceBillPdId(product.getProductId());
        line.setLineKey(String.valueOf(product.getProductId()));

        InTransitInventoryCreateItemDto item = new InTransitInventoryCreateItemDto();
        item.setTransitBillProduct(line);
        item.setInTransitInventoryType(OUTSOURCING_IN_TRANSIT_TYPE);
        item.setPdId(product.getPdId());
        item.setSkuPdId(product.getSkuPdId());
        item.setFormedQuantity(product.getProductionNum() == null ? BigDecimal.ZERO : product.getProductionNum());
        item.setLinkedSupplyPlanQuantity(BigDecimal.ZERO);
        inTransitSupplyPlanResolver.apply(item, supplyPlanId, BizPdStockUpEnum.OUTSOURCING.getStockUp());
        return item;
    }

    private Long supplyPlanId(PmOutsourcingOrder order) {
        if (BizSourceBillTypeEnum.SUPPLY_PLAN.getValue().equals(order.getSourceOrderType())) {
            return order.getSourceOrderId();
        }
        if (!BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue().equals(order.getSourceOrderType())) {
            return null;
        }
        BizProductionOrderBase productionOrder = productionOrderBaseMapper.selectById(order.getSourceOrderId());
        return productionOrder == null ? null : productionOrder.getSourceOrderId();
    }
}
