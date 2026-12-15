package com.huake.erp.business.service.wms;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizProductionOrderProductService;
import com.huake.erp.business.service.wms.common.InTransitRelatedOrderResolver;
import com.huake.erp.business.service.wms.common.InTransitRequestFactory;
import com.huake.erp.business.service.wms.common.InTransitSupplyPlanResolver;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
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
 * 生产订单提交后的在途形成。
 *
 * <p>提交事件改为单步骤在途 Saga：操作号由订单提交事件派生并冻结请求，同一提交事件
 * 重试按原操作号回放，撤回后再次提交自然生成新操作号；WMS 结果未知由恢复任务继续，
 * 在途只形成一次。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class ProductionInTransitRemoteService {

    private static final int PRODUCTION_IN_TRANSIT_TYPE = 1;
    private static final String OPERATION_PREFIX = "ERP-PROD-TRANSIT-";

    @Resource
    private BizProductionOrderProductService productionOrderProductService;
    @Resource
    private BizProductionOrderBaseMapper productionOrderBaseMapper;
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

    /**
     * 生产订单提交后在提交事务内登记在途形成 Saga，事务提交后派发。
     *
     * @param orderId 生产任务单 ID
     */
    public void formAfterSubmission(Long orderId) {
        // 1. 加载生产订单与产品行，按有效生产数量组装在途明细
        BizProductionOrderBase order = productionOrderBaseMapper.selectById(orderId);
        if (order == null) {
            throw new ServiceException(new ErrorCodeModel(500, "生产订单不存在"));
        }
        List<InTransitInventoryCreateItemDto> items = productionOrderProductService
                .getBizProductionOrderProductByOrderId(orderId).stream()
                .map(product -> toCreateItem(order, product))
                .filter(item -> item.getFormedQuantity().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.toList());
        if (items.isEmpty()) {
            return;
        }
        // 2. 循环外按订单批量解析冻结的关联销售/售后订单身份，避免按产品行逐条查询
        inTransitRelatedOrderResolver.applyAll(items, order);
        // 3. 同一提交事件重复回调幂等跳过：事件时间与操作号同源固化，摘要一致由登记器兜底复用
        if (isTransitActive(orderId)) {
            log.info("生产订单提交在途已存在活动 Saga，幂等跳过登记，orderId={}", orderId);
            return;
        }
        // 4. 按稳定操作号登记单步骤在途 Saga，提交事务提交后异步派发
        WarehouseOperationReqDto<InTransitInventoryCreateReqDto> request = inTransitRequestFactory.createForm(
                operationId(order), effectiveAt(order), order.getOrgId(), toTransitBill(order), items);
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SUBMIT.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        command.setBusinessId(orderId);
        command.setRootBusinessId(orderId);
        command.setBusinessCode(order.getOrderCode());
        command.setSteps(List.of(transitStep(request)));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("生产订单提交在途 Saga 已登记，sagaId={}，orderId={}，operationId={}",
                saga.getId(), orderId, request.getOperationId());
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
        step.setFailureHandlerKey(ProductionTransitFailureSagaHandler.HANDLER_KEY);
        step.setActionType(WmsActionTypeEnum.TRANSIT.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 稳定操作号：订单 ID + 提交时间毫秒，撤回后再次提交自然生成新事件操作号。
     */
    private String operationId(BizProductionOrderBase order) {
        long submitTime = order.getSubmitDate() == null ? 0L : order.getSubmitDate().getTime();
        return OPERATION_PREFIX + order.getId() + "-" + submitTime;
    }

    /**
     * 稳定生效时间：与操作号同取提交时间，重复回调摘要一致才能幂等复用。
     *
     * <p>提交时间缺失属于数据完整性异常，直接拒绝登记并回滚提交事务；
     * 用当前时间兜底会破坏操作号与报文摘要的幂等复用，不允许。</p>
     */
    private LocalDateTime effectiveAt(BizProductionOrderBase order) {
        Date submitDate = order.getSubmitDate();
        if (submitDate == null) {
            log.error("生产订单提交时间为空，拒绝登记在途 Saga，orderId={}", order.getId());
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, order.getOrderCode());
        }
        return LocalDateTime.ofInstant(submitDate.toInstant(), ZoneId.systemDefault());
    }

    /**
     * 按"订单 + SUBMIT 事件"精确判断活动在途 Saga，不误判辅料占用链路。
     */
    private boolean isTransitActive(Long orderId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        long count = sagaService.count(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())
                .eq(SagaInstance::getBusinessId, orderId)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.SUBMIT.getEventType())
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return count > 0;
    }

    private TransitBillInfoDto toTransitBill(BizProductionOrderBase order) {
        TransitBillInfoDto transitBill = new TransitBillInfoDto();
        transitBill.setTransitBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        transitBill.setTransitBillId(order.getId());
        transitBill.setTransitBillCode(order.getOrderCode());
        transitBill.setTransitBillCreatorId(order.getPreparedBy());
        return transitBill;
    }

    private InTransitInventoryCreateItemDto toCreateItem(BizProductionOrderBase order, BizProductionOrderProduct product) {
        SourceBillProductInfoDto line = new SourceBillProductInfoDto();
        line.setSourceBillPdId(product.getId());
        line.setLineKey(String.valueOf(product.getId()));

        InTransitInventoryCreateItemDto item = new InTransitInventoryCreateItemDto();
        item.setTransitBillProduct(line);
        item.setInTransitInventoryType(PRODUCTION_IN_TRANSIT_TYPE);
        item.setPdId(product.getPdId());
        item.setSkuPdId(product.getSkuPdId());
        item.setFormedQuantity(product.getProductionNum() == null ? BigDecimal.ZERO : product.getProductionNum());
        item.setLinkedSupplyPlanQuantity(BigDecimal.ZERO);
        inTransitSupplyPlanResolver.apply(item, order.getSourceOrderId(), BizPdStockUpEnum.PRODUCTION.getStockUp());
        return item;
    }
}
