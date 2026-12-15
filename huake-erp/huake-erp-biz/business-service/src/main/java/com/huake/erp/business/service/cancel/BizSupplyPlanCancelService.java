package com.huake.erp.business.service.cancel;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizAutoGenerationOrderService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.service.supply.BizSupplyPlanAggregateQueryService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductSkuService;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.service.wms.SupplyPlanReservationSagaService;
import com.huake.erp.business.util.BizSourceOrderLockUtil;
import com.huake.erp.business.util.MessageRevokeUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import com.huake.erp.business.vo.resp.MessageBillResp;
import com.huake.erp.common.annotation.RevokeHandler;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.service.PmOutsourcingEntryService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.service.PmProductionEntryService;
import com.huake.erp.pm.service.cancel.PmOutsourcingOrderCancelService;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.cancel.WmsInvoiceCancelService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.aop.framework.AopContext;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-11-18
 */
@Slf4j
@Service("bizSupplyPlanCancelService")
@RevokeHandler(billType = BizSourceBillTypeEnum.SUPPLY_PLAN)
public class BizSupplyPlanCancelService implements IOrderRevokeService {

    @Resource
    private BizSupplyPlanService supplyPlanService;
    @Resource
    private BizSupplyPlanProductSkuService supplyPlanProductSkuService;
    @Resource
    private BizPurchaseOrderCancelService purchaseOrderCancelService;
    @Resource
    private BizProductionCancelService productionCancelService;
    @Resource
    private WmsInvoiceCancelService wmsInvoiceCancelService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizExportOrderProductService exportOrderProductService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizOrderTransPlanService orderTransPlanService;
    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;
    @Resource
    private BizProductSkuSnapshotService productSkuSnapshotService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private PmOutsourcingOrderCancelService pmOutsourcingOrderCancelService;
    @Resource
    private PmOutsourcingOrderService pmOutsourcingOrderService;
    @Resource
    private BizAutoGenerationOrderService bizAutoGenerationOrderService;
    @Resource
    private BizSupplyPlanAggregateQueryService supplyPlanAggregateQueryService;
    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;
    @Resource
    private SupplyPlanReservationSagaService supplyPlanReservationSagaService;
    @Resource
    private WmsEntryBaseService entryBaseService;
    @Resource
    private PmProductionEntryService productionEntryService;
    @Resource
    private PmOutsourcingEntryService outsourcingEntryService;
    @Resource
    private SagaCoordinatorService sagaService;
    /**
     * 自身代理（doRevoke 锁在事务外、事务逻辑需经代理进入）
     */
    @Resource
    private BizSupplyPlanCancelService selfService;

    /**
     * 订单作废-获取供货计划单及下游制单人
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     * @return 制单人
     */
    @Transactional(rollbackFor = Exception.class)
    public List<BizOrderCreatorVO> getOrderCreatorList(Long sourceOrderId, Integer sourceOrderType) {
        log.info("supplyPlan getOrderCreatorList sourceOrderId = {}", sourceOrderId);
        List<BizSupplyPlanBase> supplyPlanBaseList = listSupplyPlanBase(sourceOrderId);
        if (CollUtil.isEmpty(supplyPlanBaseList)) {
            // 采购
            List<BizOrderCreatorVO> downstreamData = purchaseOrderCancelService.getOrderCreatorByCancel(sourceOrderId, sourceOrderType);
            // 生产任务单获取制单人
            List<BizOrderCreatorVO> productionCancelDownstreamData = productionCancelService.getOrderCreatorList(Collections.singleton(sourceOrderId));
            downstreamData.addAll(productionCancelDownstreamData);
            // 出运计划单
            List<BizOrderCreatorVO> invoiceCancelDownstreamData = wmsInvoiceCancelService.getOrderCreatorList(sourceOrderId, sourceOrderType);
            downstreamData.addAll(invoiceCancelDownstreamData);
            return downstreamData;
        }

        Set<Long> planIds = supplyPlanBaseList.stream().map(BizSupplyPlanBase::getId).collect(Collectors.toSet());
        List<BizOrderCreatorVO> orderCreatorVOS = new ArrayList<>();
        supplyPlanBaseList.forEach(supplyPlanBase -> orderCreatorVOS.addAll(buildCreatorVos(supplyPlanBase)));
        // 采购（每张供货计划单各自的下游采购单）
        for (Long planId : planIds) {
            orderCreatorVOS.addAll(purchaseOrderCancelService.getOrderCreatorByCancel(planId, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue()));
        }
        // 生产任务单获取制单人
        orderCreatorVOS.addAll(productionCancelService.getOrderCreatorList(planIds));
        // 出运计划单（多张供货计划单共用同一销售订单维度的出运单）
        orderCreatorVOS.addAll(wmsInvoiceCancelService.getOrderCreatorList(sourceOrderId, sourceOrderType));
        // 委外订单
        orderCreatorVOS.addAll(pmOutsourcingOrderCancelService.getOrderCreatorList(planIds));
        return orderCreatorVOS;
    }


    /**
     * 订单关闭-获取供货计划单及下游制单人
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     * @return 制单人
     */
    @Transactional(rollbackFor = Exception.class)
    public List<BizOrderCreatorVO> getOrderCreatorByClose(Long sourceOrderId, Integer sourceOrderType) {
        log.info("supplyPlan getOrderCreatorByClose sourceOrderId = {}", sourceOrderId);
        List<BizSupplyPlanBase> supplyPlanBaseList = listSupplyPlanBase(sourceOrderId);
        if (CollUtil.isEmpty(supplyPlanBaseList)) {
            // 采购
            List<BizOrderCreatorVO> downstreamData = purchaseOrderCancelService.getOrderCreatorByCloseSupply(sourceOrderId, sourceOrderType);
            // 生产任务单获取制单人
            List<BizOrderCreatorVO> productionCancelDownstreamData = productionCancelService.getOrderCreatorByClose(Collections.singleton(sourceOrderId));
            downstreamData.addAll(productionCancelDownstreamData);
            // 出运计划单
            List<BizOrderCreatorVO> invoiceCancelDownstreamData = wmsInvoiceCancelService.getOrderCreatorByClose(sourceOrderId, sourceOrderType);
            downstreamData.addAll(invoiceCancelDownstreamData);
            return downstreamData;
        }
        Set<Long> planIds = supplyPlanBaseList.stream().map(BizSupplyPlanBase::getId).collect(Collectors.toSet());
        List<BizOrderCreatorVO> orderCreatorVOS = new ArrayList<>();
        // 非已完成 且 非系统制单的供货计划单逐张加入
        supplyPlanBaseList.stream()
                .filter(p -> !BizOrderStatusEnum.COMPLETED.getValue().equals(p.getStatus()) && !CommonConstants.SYSTEM_BY.equals(p.getPreparedBy()))
                .forEach(supplyPlanBase -> orderCreatorVOS.addAll(buildCreatorVos(supplyPlanBase)));
        // 采购（每张供货计划单各自的下游采购单）
        for (Long planId : planIds) {
            orderCreatorVOS.addAll(purchaseOrderCancelService.getOrderCreatorByCloseSupply(planId, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue()));
        }
        // 生产任务单获取制单人
        orderCreatorVOS.addAll(productionCancelService.getOrderCreatorByClose(planIds));
        // 出运计划单（多张供货计划单共用同一销售订单维度的出运单）
        orderCreatorVOS.addAll(wmsInvoiceCancelService.getOrderCreatorByClose(sourceOrderId, sourceOrderType));
        // 委外订单
        orderCreatorVOS.addAll(pmOutsourcingOrderCancelService.getOrderCreatorByClose(planIds));
        return orderCreatorVOS;
    }

    @NotNull
    private static List<BizOrderCreatorVO> buildCreatorVos(BizSupplyPlanBase supplyPlanBase) {
        List<BizOrderCreatorVO> orderCreatorVOS = new LinkedList<>();
        BizOrderCreatorVO orderCreatorVO = new BizOrderCreatorVO();
        orderCreatorVO.setOrderId(supplyPlanBase.getId());
        orderCreatorVO.setOrderType(BizSourceBillTypeEnum.SUPPLY_PLAN.getValue());
        orderCreatorVO.setOrderCode(supplyPlanBase.getCode());
        orderCreatorVO.setCreateBy(supplyPlanBase.getPreparedBy());
        orderCreatorVO.setCreateName(supplyPlanBase.getPreparedName());
        orderCreatorVOS.add(orderCreatorVO);
        return orderCreatorVOS;
    }

    /**
     * 拆单后一个源单存在多张非作废供货计划单，统一以集合返回
     * 排序：提交时间正序，同秒按雪花id（创建序）兜底
     *
     * @param sourceOrderId 源单id（销售订单/售后服务单）
     * @return 非作废供货计划单集合
     */
    public List<BizSupplyPlanBase> listSupplyPlanBase(Long sourceOrderId) {
        return supplyPlanService.list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getSourceOrderId, sourceOrderId)
                .ne(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .orderByAsc(BizSupplyPlanBase::getSubmitDate)
                .orderByAsc(BizSupplyPlanBase::getId));
    }

    /**
     * 按源销售订单查询最近一条供货计划（冲销收尾反查专用口径，含已作废/已关闭）。
     *
     * <p>出运计划作废/关闭的收尾拨快执行时，级联事务早已把供货计划状态翻成已作废(5)，
     * 公用口径 {@link #listSupplyPlanBase(Long)} 会排除它而返回空集合，使下游反查
     * 锚点退化成销售订单 ID；采购/生产/委外订单挂在供货计划下，退化后反查恒空导致
     * 拨快静默失效。本口径按 update_time 倒序取最近一条（即本次级联刚处理的那条），
     * 仅供作废/关闭冲销收尾反查使用，不得用于级联分发等要求排除已作废计划的场景。</p>
     *
     * @param sourceOrderId 源销售订单 ID
     * @return 最近的供货计划；无则 null
     */
    public BizSupplyPlanBase getLatestSupplyPlanIncludeCancelled(Long sourceOrderId) {
        List<BizSupplyPlanBase> plans = supplyPlanService.list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getSourceOrderId, sourceOrderId)
                .orderByDesc(BizSupplyPlanBase::getUpdateTime));
        return plans.isEmpty() ? null : plans.get(0);
    }

    private BizSupplyPlanBase getSupplyPlanById(Long supplyPlanId) {
        return supplyPlanService.getById(supplyPlanId);
    }

    /**
     * 冻结供货计划单并冻结对应下游订单
     *
     * @param sourceOrderId   销售订单id
     * @param sourceOrderType 单据类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Long sourceOrderId, Integer sourceOrderType) {
        log.info("supplyPlan freezeOrderWithBackward sourceOrderId = {}, sourceOrderType = {}",
                sourceOrderId, sourceOrderType);
        List<BizSupplyPlanBase> supplyPlanBaseList = listSupplyPlanBase(sourceOrderId);
        if (CollUtil.isEmpty(supplyPlanBaseList)) {
            // 采购
            purchaseOrderCancelService.freezeOrderWithBackward(sourceOrderId);
            // 生产任务单
            productionCancelService.freezeOrderWithBackward(Collections.singleton(sourceOrderId));
            // 出运计划单
            wmsInvoiceCancelService.freezeOrderWithBackward(sourceOrderId, sourceOrderType);
            return;
        }

        Set<Long> planIds = supplyPlanBaseList.stream().map(BizSupplyPlanBase::getId).collect(Collectors.toSet());
        // 冻结供货计划单（全部非作废单）
        supplyPlanService.update(new LambdaUpdateWrapper<BizSupplyPlanBase>()
                .set(BizSupplyPlanBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(BizSupplyPlanBase::getId, planIds));
        // 判断下游分支（备货线命中口径为全部计划单的sku合集；下游按供货计划单维度冻结，未持有该备货线的计划单查不到下游单据，等价幂等）
        List<BizSupplyPlanProductSku> supplyPlanProductSkuList = supplyPlanProductSkuService.getSupplyPlanProductSkuList(planIds.stream().toList());
        if (supplyPlanProductSkuList.stream().anyMatch(p -> BizPdStockUpEnum.purchaseStockUp().contains(p.getStockUp()))) {
            // 采购（冻结服务按单张上游单据处理，逐张调用）
            for (Long planId : planIds) {
                purchaseOrderCancelService.freezeOrderWithBackward(planId);
            }
        }
        if (supplyPlanProductSkuList.stream().anyMatch(p -> BizPdStockUpEnum.productionStockUp().contains(p.getStockUp()))) {
            // 生产任务单
            productionCancelService.freezeOrderWithBackward(planIds);
        }
        if (supplyPlanProductSkuList.stream().anyMatch(p -> BizPdStockUpEnum.warehousingStockUp().contains(p.getStockUp()))) {
            // 出运计划单（源单维度）
            wmsInvoiceCancelService.freezeOrderWithBackward(sourceOrderId, sourceOrderType);
        }
        if (supplyPlanProductSkuList.stream().anyMatch(p -> BizPdStockUpEnum.outsourcingStockUp().contains(p.getStockUp()))) {
            // 委外订单
            pmOutsourcingOrderCancelService.freezeOrderWithBackward(planIds);
        }

    }

    /**
     * 销售订单上游发起---取消作废源订单并解冻下游订单
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Long sourceOrderId, Integer sourceOrderType) {
        log.info("supplyPlan unFreezeOrderWithBackward sourceOrderId = {}, sourceOrderType = {}", sourceOrderId, sourceOrderType);
        List<BizSupplyPlanBase> supplyPlanBaseList = listSupplyPlanBase(sourceOrderId);
        if (CollUtil.isEmpty(supplyPlanBaseList)) {
            log.info("supplyPlanBaseList is empty");
            // 采购
            purchaseOrderCancelService.unFreezeOrderWithBackward(Collections.singleton(sourceOrderId));
            // 生产任务单
            productionCancelService.unFreezeOrderWithBackward(Collections.singleton(sourceOrderId));
            // 出运计划单
            wmsInvoiceCancelService.unFreezeOrderWithBackward(sourceOrderId, sourceOrderType);
            return;
        }

        // 取消冻结供货计划单
        Set<Long> planIds = supplyPlanBaseList.stream().map(BizSupplyPlanBase::getId).collect(Collectors.toSet());
        supplyPlanService.update(new LambdaUpdateWrapper<BizSupplyPlanBase>()
                .set(BizSupplyPlanBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(BizSupplyPlanBase::getId, planIds));
        // 判断下游分支
        List<BizSupplyPlanProductSku> supplyPlanProductSkuList = supplyPlanProductSkuService.getSupplyPlanProductSkuList(planIds.stream().toList());
        if (supplyPlanProductSkuList.stream().anyMatch(p -> BizPdStockUpEnum.purchaseStockUp().contains(p.getStockUp()))) {
            // 采购
            purchaseOrderCancelService.unFreezeOrderWithBackward(planIds);
        }
        if (supplyPlanProductSkuList.stream().anyMatch(p -> BizPdStockUpEnum.productionStockUp().contains(p.getStockUp()))) {
            // 生产任务单
            productionCancelService.unFreezeOrderWithBackward(planIds);
        }
        if (supplyPlanProductSkuList.stream().anyMatch(p -> BizPdStockUpEnum.warehousingStockUp().contains(p.getStockUp()))) {
            // 出运计划单
            wmsInvoiceCancelService.unFreezeOrderWithBackward(sourceOrderId, sourceOrderType);
        }
        if (supplyPlanProductSkuList.stream().anyMatch(p -> BizPdStockUpEnum.outsourcingStockUp().contains(p.getStockUp()))) {
            // 委外订单
            pmOutsourcingOrderCancelService.unFreezeOrderWithBackward(planIds);
        }
    }

    /**
     * 执行作废-作废源订单
     *
     * @param sourceOrderId   销售单据ID
     * @param sourceOrderType 销售单据类型
     * @param operateTypeEnum 操作类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCancelOrder(Long sourceOrderId, Integer sourceOrderType, BizOrderOperateTypeEnum operateTypeEnum, String operateName) {
        doCancelOrder(sourceOrderId, sourceOrderType, operateTypeEnum, operateName, List.of());
    }

    /**
     * 执行作废-作废源订单，并把本次出运清理 Saga 透传给下游入库冲销作为前置等待对象。
     *
     * @param sourceOrderId   销售单据ID
     * @param sourceOrderType 销售单据类型
     * @param operateTypeEnum 操作类型
     * @param operateName     操作人名称
     * @param invoiceRevokeSagaIds 本次登记的出运撤销 Saga ID 集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCancelOrder(Long sourceOrderId, Integer sourceOrderType, BizOrderOperateTypeEnum operateTypeEnum,
                              String operateName, Collection<Long> invoiceRevokeSagaIds) {
        log.info("supplyPlan doCancelOrder sourceOrderId = {}, sourceOrderType = {} operateTypeEnum = {}", sourceOrderId, sourceOrderType, operateTypeEnum);
        List<BizSupplyPlanBase> supplyPlanBaseList = listSupplyPlanBase(sourceOrderId);
        if (CollUtil.isEmpty(supplyPlanBaseList)) {
            // 无供货计划单场景
            doCancelOrderWithOutSupplyPlan(sourceOrderId, sourceOrderType, operateTypeEnum, operateName, invoiceRevokeSagaIds);
        } else {
            // 有供货计划单场景（拆单后逐张作废，占用释放由每张单据自身的关闭 Saga 登记）
            BizSupplyPlanCancelService proxy = (BizSupplyPlanCancelService) AopContext.currentProxy();
            supplyPlanBaseList.forEach(supplyPlanBase ->
                    proxy.doCancelOrderBySupplyPlan(supplyPlanBase, operateTypeEnum, operateName, invoiceRevokeSagaIds));
        }
    }

    /**
     * 执行关闭并将本次出运清理 Saga 透传给供货计划释放步骤。
     *
     * @param sourceOrderId   销售单据ID
     * @param sourceOrderType 销售单据类型
     * @param operateName 操作人名称
     * @param closeSagaIds 本次登记的出运关闭清理 Saga ID 集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCloseOrder(Long sourceOrderId, Integer sourceOrderType, String operateName,
                             List<Long> closeSagaIds) {
        log.info("supplyPlan doCloseOrder sourceOrderId = {}, sourceOrderType = {}", sourceOrderId, sourceOrderType);
        List<BizSupplyPlanBase> supplyPlanBaseList = listSupplyPlanBase(sourceOrderId);
        if (CollUtil.isEmpty(supplyPlanBaseList)) {
            // 无供货计划单场景
            doCloseOrderWithOutSupplyPlan(sourceOrderId, sourceOrderType, operateName);
        } else {
            // 有供货计划单场景（拆单后逐张关闭，本次出运清理 Saga 透传给每张单的占用释放）
            BizSupplyPlanCancelService proxy = (BizSupplyPlanCancelService) AopContext.currentProxy();
            supplyPlanBaseList.forEach(supplyPlanBase -> proxy.doCloseOrderBySupplyPlan(supplyPlanBase, operateName, closeSagaIds));
        }
    }


    /**
     * 无供货计划单场景
     *
     * @param sourceOrderId   销售订单ID
     * @param sourceOrderType 销售单据类型
     * @param operateTypeEnum 操作类型
     * @param invoiceRevokeSagaIds 本次登记的出运撤销 Saga ID 集合
     */
    private void doCancelOrderWithOutSupplyPlan(Long sourceOrderId, Integer sourceOrderType, BizOrderOperateTypeEnum operateTypeEnum,
                                                String operateName, Collection<Long> invoiceRevokeSagaIds) {
        // 采购
        List<BizPurchaseOrderBase> purchaseBases = purchaseOrderService.getPurchaseOrderBySourceOrderId(sourceOrderId);
        List<Long> purchaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        purchaseOrderCancelService.doCancelOrder(purchaseBases, purchaseIds, operateName, sourceOrderType, invoiceRevokeSagaIds);
        // 生产任务单
        List<BizProductionOrderBase> productionOrderBases = productionOrderBaseService.getProductionOrderBySourceOrderId(sourceOrderId);
        List<Long> productionIds = productionOrderBases.stream().map(BizProductionOrderBase::getId).toList();
        productionCancelService.doCancelOrder(productionOrderBases, productionIds, operateTypeEnum, operateName, invoiceRevokeSagaIds);
    }


    /**
     * 无供货计划单场景
     *
     * @param sourceOrderId   销售订单ID
     * @param sourceOrderType 销售单据类型
     */
    private void doCloseOrderWithOutSupplyPlan(Long sourceOrderId, Integer sourceOrderType, String operateName) {
        // 采购
        List<BizPurchaseOrderBase> purchaseBases = purchaseOrderService.getPurchaseOrderBySourceOrderId(sourceOrderId);
        List<Long> purchaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        purchaseOrderCancelService.doCloseOrderBySupplyPlan(purchaseBases, purchaseIds, operateName, sourceOrderType);
        // 生产任务单
        List<BizProductionOrderBase> productionOrderBases = productionOrderBaseService.getProductionOrderBySourceOrderId(sourceOrderId);
        List<Long> productionIds = productionOrderBases.stream().map(BizProductionOrderBase::getId).toList();
        productionCancelService.doCancelOrder(productionOrderBases, productionIds, BizOrderOperateTypeEnum.CLOSED, operateName, List.of());
    }


    /**
     * 执行作废-作废供货计划单
     *
     * @param supplyPlanBase 供货计划单
     * @param operateTypeEnum 操作类型
     * @param operateName 操作人名称
     * @param invoiceRevokeSagaIds 本次登记的出运撤销 Saga ID 集合，透传给采购入库冲销作前置等待
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SUPPLY_PLAN, operateType = BizOrderOperateTypeEnum.CANCEL, ids = "#supplyPlanBase.id")
    public void doCancelOrderBySupplyPlan(BizSupplyPlanBase supplyPlanBase, BizOrderOperateTypeEnum operateTypeEnum,
                                          String operateName, Collection<Long> invoiceRevokeSagaIds) {
        Long supplyPlanId = supplyPlanBase.getId();
        // 审核过程中的取消审核流程
        if (PcsFlowStateEnum.PENDING.getCode().equals(supplyPlanBase.getFlowStatus())) {
            processOperation.cancel(supplyPlanId);
            LambdaUpdateWrapper<BizSupplyPlanBase> wrapper = new LambdaUpdateWrapper<BizSupplyPlanBase>()
                    .eq(BizSupplyPlanBase::getId, supplyPlanId);
            wrapper.set(BizSupplyPlanBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode());
            supplyPlanService.update(wrapper);
        }
        if (BizOrderOperateTypeEnum.CANCEL.equals(operateTypeEnum) || BizOrderOperateTypeEnum.REVOKE.equals(operateTypeEnum)) {
            LambdaUpdateWrapper<BizSupplyPlanBase> wrapper = new LambdaUpdateWrapper<BizSupplyPlanBase>()
                    .eq(BizSupplyPlanBase::getId, supplyPlanId);
            wrapper.set(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue());
            supplyPlanService.update(wrapper);
        }
        // 执行下游作废
        // 采购
        List<BizPurchaseOrderBase> purchaseBases = purchaseOrderService.getPurchaseOrderBySourceOrderId(supplyPlanId);
        List<Long> purchaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        purchaseOrderCancelService.doCancelOrder(purchaseBases, purchaseIds, operateName,
                supplyPlanBase.getSourceOrderType(), invoiceRevokeSagaIds);
        // 生产任务单
        List<BizProductionOrderBase> productionOrderBases = productionOrderBaseService.getProductionOrderBySourceOrderId(supplyPlanId);
        List<Long> productionIds = productionOrderBases.stream().map(BizProductionOrderBase::getId).toList();
        productionCancelService.doCancelOrder(productionOrderBases, productionIds, operateTypeEnum, operateName, invoiceRevokeSagaIds);
        // 委外订单
        List<PmOutsourcingOrder> outsourceOrderBases = pmOutsourcingOrderService.getOutsourcingOrderBySourceOrderId(supplyPlanId);
        List<Long> outsourcingOrderIds = outsourceOrderBases.stream().map(PmOutsourcingOrder::getOrderId).toList();
        pmOutsourcingOrderCancelService.doCancelOrder(outsourceOrderBases, outsourcingOrderIds, operateTypeEnum, operateName, invoiceRevokeSagaIds);
        releaseReservationOnTerminate(supplyPlanBase, List.of());
    }


    /**
     * 关闭供货计划单，释放占用须等待本次全部出运清理成功。
     *
     * @param supplyPlanBase 供货计划单
     * @param operateName 操作人名称
     * @param closeSagaIds 本次登记的出运关闭清理 Saga ID 集合
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SUPPLY_PLAN, operateType = BizOrderOperateTypeEnum.CLOSED, ids = "#supplyPlanBase.id")
    public void doCloseOrderBySupplyPlan(BizSupplyPlanBase supplyPlanBase, String operateName, List<Long> closeSagaIds) {
        Long supplyPlanId = supplyPlanBase.getId();
        log.info("关闭供货计划并等待出运清理后释放占用，supplyPlanId={}，closeSagaIds={}", supplyPlanId, closeSagaIds);
        // 1. 更新关闭状态，保留已完成供货计划。
        LambdaUpdateWrapper<BizSupplyPlanBase> wrapper = new LambdaUpdateWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getId, supplyPlanId);
        // 关闭订单时 如果已完成 订单状态不变
        wrapper.ne(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.COMPLETED.getValue());
        wrapper.set(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue());

        // 审核过程中的取消审核流程
        if (PcsFlowStateEnum.PENDING.getCode().equals(supplyPlanBase.getFlowStatus())) {
            processOperation.cancel(supplyPlanId);
            wrapper.set(BizSupplyPlanBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        supplyPlanService.update(wrapper);
        // 2. 级联关闭下游，保留已完成的入库事实。
        // 采购
        List<BizPurchaseOrderBase> purchaseBases = purchaseOrderService.getPurchaseOrderBySourceOrderId(supplyPlanId);
        List<Long> purchaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        purchaseOrderCancelService.doCloseOrderBySupplyPlan(purchaseBases, purchaseIds, operateName, supplyPlanBase.getSourceOrderType());
        // 生产任务单
        List<BizProductionOrderBase> productionOrderBases = productionOrderBaseService.getProductionOrderBySourceOrderId(supplyPlanId);
        List<Long> productionIds = productionOrderBases.stream().map(BizProductionOrderBase::getId).toList();
        productionCancelService.doCancelOrder(productionOrderBases, productionIds, BizOrderOperateTypeEnum.CLOSED, operateName, List.of());
        // 委外订单
        List<PmOutsourcingOrder> outsourceOrderBases = pmOutsourcingOrderService.getOutsourcingOrderBySourceOrderId(supplyPlanId);
        List<Long> outsourcingOrderIds = outsourceOrderBases.stream().map(PmOutsourcingOrder::getOrderId).toList();
        pmOutsourcingOrderCancelService.doCancelOrder(outsourceOrderBases, outsourcingOrderIds, BizOrderOperateTypeEnum.CLOSED, operateName, List.of());
        // 3. 登记释放占用，等待本次全部出运关闭清理成功。
        releaseReservationOnTerminate(supplyPlanBase, closeSagaIds);
        log.info("供货计划关闭级联登记完成，supplyPlanId={}", supplyPlanId);
    }

    /**
     * 撤回事务内登记本单承诺退出（只退出本单那一份，保留兄弟计划单的占用）。
     *
     * <p>原实现复用关闭语义（动作 38 reasonCode 2），WMS 会把整个备货桶的未出库占用清零；
     * 拆单后同一销售订单的多张计划单共用同一桶，撤回后一张单会把前一张单的占用一起抹掉，
     * 出运计划单备货数量直接归 0。改按剩余已提交计划单的桶累计量下发。</p>
     *
     * @param supplyPlanBase 被撤回的供货计划单
     */
    private void releaseReservationIfSubmitted(BizSupplyPlanBase supplyPlanBase) {
        if (!BizOrderStatusEnum.COMPLETED.getValue().equals(supplyPlanBase.getStatus())) {
            return;
        }
        supplyPlanReservationSagaService.registerRevoke(supplyPlanBase,
                supplyPlanProductService.listBySupplyPlanId(supplyPlanBase.getId()));
    }

    /**
     * 作废/关闭级联释放供货计划承诺（终止语义，无状态门槛）。
     *
     * <p>2026-10-09 产品定案：销售订单作废或关闭后未履约承诺一律终止。原实现沿用
     * {@link #releaseReservationIfSubmitted(BizSupplyPlanBase)} 的已完成门槛，部分履约后
     * 关闭（供货计划执行中）时补占预留与库存备货占用既不登记清零也无冲销兜底，形成
     * 永久悬挂。作废/关闭改为一律登记；无承诺行时 registerClose 内部按冻结报文跳过，
     * 幂等安全。撤回链路维持原已完成门槛——撤回后供货计划回到可编辑态，承诺保留待
     * 重新提交复用。</p>
     *
     * <p>2026-10-10 TX-157 时序收口：下游入库冲销 Saga 仍在活动时本事务不直接登记清零——
     * 清零(38)与冲销内的补占释放操作同一批预留与专项归属行，登记后并发派发时清零先到
     * 会把预留清空，使冲销被 51017 确定性拒绝且永不自愈。此时清零延后，由
     * {@code EntryReverseFinishSagaHandler} 在该供货计划全部入库冲销终态后补登记。</p>
     *
     * <p>关闭时等待本次全部出运清理 Saga 成功，避免取消分配尚未完成时动作 38 被 51008 拒绝；
     * 关闭清理保留已出库量，动作 38 仅释放未出库部分。</p>
     *
     * @param supplyPlanBase 供货计划单
     * @param closeSagaIds 本次登记的出运关闭清理 Saga ID 集合；作废传空，沿用入库冲销收尾
     */
    private void releaseReservationOnTerminate(BizSupplyPlanBase supplyPlanBase, List<Long> closeSagaIds) {
        if (hasActiveEntryReverseSaga(supplyPlanBase, null)) {
            log.info("供货计划终止时下游入库冲销 Saga 仍在活动，承诺清零延后至冲销收尾补登记，supplyPlanId={}",
                    supplyPlanBase.getId());
            return;
        }
        supplyPlanReservationSagaService.registerClose(supplyPlanBase,
                supplyPlanProductService.listBySupplyPlanId(supplyPlanBase.getId()), closeSagaIds);
    }

    /**
     * 列出供货计划下游采购/生产/委外订单名下的全部入库单 ID。
     *
     * <p>口径与作废级联及出运冲销收尾反查一致：三类订单按 sourceOrderId 挂供货计划，
     * 入库单按 sourceBillId 挂各自订单。三类订单查询用含已作废/已关闭口径——本方法
     * 供级联事务内判断活动入库冲销时调用，级联已把下游订单翻成已作废，公用排除口径
     * 同事务自读未提交修改会恒查空，守卫形同虚设（TX-157）。</p>
     *
     * @param supplyPlanId 供货计划 ID
     * @return 入库单 ID 集合，可能为空
     */
    public List<Long> listDownstreamEntryIds(Long supplyPlanId) {
        List<Long> entryIds = new ArrayList<>();
        List<Long> purchaseIds = purchaseOrderService.getPurchaseBySourceOrderId(supplyPlanId)
                .stream().map(BizPurchaseOrderBase::getOrderId).toList();
        if (CollUtil.isNotEmpty(purchaseIds)) {
            entryIds.addAll(entryBaseService.list(new LambdaQueryWrapper<WmsEntryBase>()
                    .in(WmsEntryBase::getSourceBillId, purchaseIds))
                    .stream().map(WmsEntryBase::getEntryId).toList());
        }
        List<Long> productionIds = productionOrderBaseService.getProductionBySourceOrderId(supplyPlanId)
                .stream().map(BizProductionOrderBase::getId).toList();
        if (CollUtil.isNotEmpty(productionIds)) {
            entryIds.addAll(productionEntryService.list(new LambdaQueryWrapper<PmProductionEntry>()
                    .in(PmProductionEntry::getSourceBillId, productionIds))
                    .stream().map(PmProductionEntry::getEntryId).toList());
        }
        List<Long> outsourcingIds = pmOutsourcingOrderService.getOutsourcingBySourceOrderId(supplyPlanId)
                .stream().map(PmOutsourcingOrder::getOrderId).toList();
        if (CollUtil.isNotEmpty(outsourcingIds)) {
            entryIds.addAll(outsourcingEntryService.list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                    .in(PmOutsourcingEntry::getSourceBillId, outsourcingIds))
                    .stream().map(PmOutsourcingEntry::getEntryId).toList());
        }
        return entryIds;
    }

    /**
     * 判断供货计划下游是否存在仍在活动的入库冲销（REVOKE）Saga。
     *
     * <p>活动口径与出运冲销收尾一致：businessType=三类入库单、businessId=入库单 ID、
     * REVOKE 事件且活动业务键非空（终态即清空）。excludeSagaId 供冲销收尾自检时排除
     * 自身——收尾步骤执行期间本实例尚未翻终态，不排除会恒判有活动兄弟而无限顺延。</p>
     *
     * @param supplyPlanBase 供货计划单
     * @param excludeSagaId 需排除的 Saga 实例 ID，无传 null
     * @return true 表示存在除排除对象外的活动入库冲销 Saga
     */
    public boolean hasActiveEntryReverseSaga(BizSupplyPlanBase supplyPlanBase, Long excludeSagaId) {
        List<Long> entryIds = listDownstreamEntryIds(supplyPlanBase.getId());
        if (CollUtil.isEmpty(entryIds)) {
            return false;
        }
        List<SagaInstance> actives = sagaService.list(new LambdaQueryWrapper<SagaInstance>()
                .in(SagaInstance::getBusinessType, List.of(BizSourceBillTypeEnum.ENTRY_SHEET.getValue(),
                        BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(),
                        BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue()))
                .in(SagaInstance::getBusinessId, entryIds)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.REVOKE.getEventType())
                .eq(SagaInstance::getOrgId, supplyPlanBase.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return actives.stream().anyMatch(active -> !Objects.equals(active.getId(), excludeSagaId));
    }


    /**
     * 校验供货计划单是否可撤回
     *
     * @param supplyPlanId    供货计划单ID
     * @param sourceOrderType 供货计划单类型
     */
    @Override
    @OperationPermissionCheck(objClass = BizSupplyPlanBase.class, ids = "#supplyPlanId")
    public BaseResult<Object> doCheckRevoke(Long supplyPlanId, Integer sourceOrderType) {
        log.info("supplyPlan doCheckRevoke supplyPlanId = {} sourceOrderType = {}", supplyPlanId, sourceOrderType);
        // 校验订单是否可作废
        BizSupplyPlanBase supplyPlanBase = getSupplyPlanById(supplyPlanId);
        SecurityUserInfo user = SecurityUtil.getUser();
        // 条件校验
        BaseResult<Object> baseResult = baseCheck(supplyPlanBase, user);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }
        // 判断上游销售订单是否已作废或已关闭 上游订单作废后供货计划单也跟着作废了，上游关闭了，供货计划单如果是已完成，状态不变，所以这里要判断上游单据状态
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(supplyPlanBase.getSourceOrderType())) {
            BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.getById(supplyPlanBase.getSourceOrderId());
            if (Objects.nonNull(domesticOrderBase) && (BizOrderStatusEnum.CANCELLED.getValue().equals(domesticOrderBase.getOrderStatus())
                                                       || BizOrderStatusEnum.CLOSED.getValue().equals(domesticOrderBase.getOrderStatus()))) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
            }
        }
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(supplyPlanBase.getSourceOrderType())) {
            BizExportOrderBase exportOrderBase = exportOrderBaseService.getById(supplyPlanBase.getSourceOrderId());
            if (Objects.nonNull(exportOrderBase) && (BizOrderStatusEnum.CANCELLED.getValue().equals(exportOrderBase.getDocumentStatus())
                                                     || BizOrderStatusEnum.CLOSED.getValue().equals(exportOrderBase.getDocumentStatus()))) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
            }
        }

        // 校验下游单据是否已完成或待审核
        // 采购订单
        purchaseOrderCancelService.doCheckRevokeBySupplyPlan(supplyPlanId);
        // 生产任务单
        productionCancelService.doCheckRevokeBySupplyPlan(supplyPlanId);
        // 出运计划单
        wmsInvoiceCancelService.doCheckRevokeBySaleOrderId(supplyPlanBase.getSourceOrderId());
        // 委外订单
        pmOutsourcingOrderCancelService.doCheckRevokeBySupplyPlan(supplyPlanId);
        return BaseResult.ofSuccess();
    }


    /**
     * 校验供货计划单是否可以撤回
     *
     * @param supplyPlanBase 供货计划单
     * @param user           当前用户
     */
    private BaseResult<Object> baseCheck(BizSupplyPlanBase supplyPlanBase, SecurityUserInfo user) {
        if (supplyPlanBase == null) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        Integer documentStatus = supplyPlanBase.getStatus();
        Integer flowStatus = supplyPlanBase.getFlowStatus();
        // 非已完成的供货计划单不能发起撤回
        if (!BizOrderStatusEnum.COMPLETED.getValue().equals(documentStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }
        // 冻结中的供货计划单不能发起撤回
        if (supplyPlanBase.getOrderFreezeStatus()) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }
        // 判断是否开启了审批流
        if (BizCommonCheckUtils.isEnableApproval(supplyPlanBase.getInstanceId())) {
            //若单据开启审批流时选择待审核的订单，点击撤回提示：待单据审核完成后才可以撤回
            if (ObjectUtil.equals(flowStatus, PcsFlowStateEnum.PENDING.getCode())) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_APPROVE_FORBID_REVOKE);
            }
            //若单据开启审批流时选择审核驳回的订单，点击撤回提示：单据已驳回，无需撤回
            if (ObjectUtil.equals(flowStatus, PcsFlowStateEnum.REJECTED.getCode())) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_REJECT_NOT_NEED_REVOKE);
            }
        } else {
            if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(documentStatus)) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_SUBMIT_FORBID_REVOKE);
            }
        }
        return null;
    }


    /**
     * 供货计划单撤回（拆单模型）
     * 1.源单维度加锁，与供货计划单提交/出运提交/出库回写互斥
     * 2.撤回单作废自身下游（采购/生产/委外）
     * 3.同源的未完成供货计划单（拆单产生的空壳单）物理删除；执行中未审核的取消审核后物理删除（含其下游）
     * 4.撤回单回退为未完成草稿：数量信息保留、已出库sku行删除、spu已发量按剩余已提交计划单重置、
     *   入库/出库量清零
     * 5.占用退出按单登记（registerRevoke 只退出本单承诺量，兄弟计划单占用按源单剩余聚合保留）
     * 6.出运计划单：无剩余已提交计划单时按原逻辑删除；存在剩余已提交计划单时保留并按其汇总数量重建
     * 7.销售订单入库数量/入库状态按剩余已提交计划单Σ重算（替代原整单清零）
     *
     * @param supplyPlanId    供货计划单ID
     * @param sourceOrderType 供货计划单类型
     */
    @Override
    public BaseResult<Object> doRevoke(Long supplyPlanId, Integer sourceOrderType) {
        log.info("supplyPlan doRevoke supplyPlanId = {} sourceOrderType = {}", supplyPlanId, sourceOrderType);
        BizSupplyPlanBase supplyPlanBase = getSupplyPlanById(supplyPlanId);
        if (Objects.isNull(supplyPlanBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        // 源单维度锁（与提交/出运提交/出库回写互斥）：本方法由 BizOrderCancelFlowService.revokeStart 的事务内调用，
        // 锁工具感知当前事务并把释放延迟到该事务提交之后，消除“锁已释放、数据未提交”的并发窗口
        return BizSourceOrderLockUtil.executeWithSourceLocks(
                Collections.singletonList(supplyPlanBase.getSourceOrderId()),
                () -> selfService.doRevokeWithLock(supplyPlanBase));
    }

    /**
     * 撤回主体逻辑（事务；必须通过 selfService 代理调用，源单锁由 doRevoke 外层持有并在事务提交后释放）
     *
     * @param supplyPlanBase 被撤回的供货计划单
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SUPPLY_PLAN, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#supplyPlanBase.id")
    public BaseResult<Object> doRevokeWithLock(BizSupplyPlanBase supplyPlanBase) {
        Long supplyPlanId = supplyPlanBase.getId();
        Long sourceOrderId = supplyPlanBase.getSourceOrderId();
        List<BizSupplyPlanBase> allPlans = listSupplyPlanBase(sourceOrderId);
        List<MessageBillResp> messageBillRespList = new ArrayList<>();
        // 作废下游单据
        // 1、采购订单
        List<BizPurchaseOrderBase> purchaseBases = purchaseOrderService.getPurchaseOrderBySourceOrderId(supplyPlanId);
        List<Long> purchaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        purchaseOrderCancelService.doRevokeBySupplyPlan(purchaseBases, purchaseIds, messageBillRespList);

        // 2、生产任务单
        List<BizProductionOrderBase> productionOrderBases = productionOrderBaseService.getProductionOrderBySourceOrderId(supplyPlanId);
        List<Long> productionIds = productionOrderBases.stream().map(BizProductionOrderBase::getId).toList();
        productionCancelService.doRevokeBySupplyPlan(productionOrderBases, productionIds, messageBillRespList);

        // 3、委外订单
        List<PmOutsourcingOrder> pmOutsourcingOrders = pmOutsourcingOrderService.getOutsourcingOrderBySourceOrderId(supplyPlanId);
        List<Long> outsourcingOrderIds = pmOutsourcingOrders.stream().map(PmOutsourcingOrder::getOrderId).toList();
        pmOutsourcingOrderCancelService.doRevokeBySupplyPlan(outsourcingOrderIds, messageBillRespList);
        //追回销售订单运输方案
        transPlanHandle(supplyPlanBase);

        // 4、清理同源其余未完成单（同源未完成单只允许存在一张）：
        //    撤回目标后面的未完成单若在途前置审批，先取消审批，再物理删除；
        //    已完成（已提交）的其他计划单保留不动
        List<Long> toDeletePlanIds = new ArrayList<>();
        for (BizSupplyPlanBase plan : allPlans) {
            if (Objects.equals(plan.getId(), supplyPlanId)) {
                continue;
            }
            if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(plan.getStatus())) {
                continue;
            }
            if (PcsFlowStateEnum.PENDING.getCode().equals(plan.getFlowStatus())) {
                // 在途前置审批：取消审批流程，再删除单据（未完成单未登记占用，无需释放）
                processOperation.cancel(plan.getId());
            }
            toDeletePlanIds.add(plan.getId());
        }
        if (CollUtil.isNotEmpty(toDeletePlanIds)) {
            // 被删未完成单的明细并入保留单（撤回单回退为唯一未完成单），再物理删除
            supplyPlanService.mergeDraftPlansIntoKeepPlan(supplyPlanId, toDeletePlanIds);
            supplyPlanService.physicalDeleteSupplyPlans(toDeletePlanIds);
        }

        // 5、撤回单先回退为未完成草稿（数量信息保留、已出库行删除、已发量按剩余已提交计划单重置），
        //    后续出运重建均不再包含本单
        List<Long> remainingSubmittedIds = allPlans.stream()
                .filter(p -> !Objects.equals(p.getId(), supplyPlanId) && !toDeletePlanIds.contains(p.getId()))
                .filter(p -> BizOrderStatusEnum.COMPLETED.getValue().equals(p.getStatus()))
                .map(BizSupplyPlanBase::getId)
                .toList();
        if (BizCommonCheckUtils.isEnableApproval(supplyPlanBase.getInstanceId())) {
            processOperation.disable(supplyPlanId);
        }
        // 占用退出按单登记（须在回退草稿改变状态前调用，目标量取剩余已提交计划单聚合，兄弟单占用保留）
        releaseReservationIfSubmitted(supplyPlanBase);
        resetRevokedPlanToDraft(supplyPlanBase, sourceOrderId, remainingSubmittedIds);

        // 6、出运计划单处理：无剩余已提交计划单->按原逻辑删除；存在剩余->按剩余计划单汇总重建（多余单删除）
        if (CollUtil.isEmpty(remainingSubmittedIds)) {
            List<WmsInvoiceBase> wmsInvoiceBases = wmsInvoiceCancelService.getInvoiceBaseBySourceOrderId(sourceOrderId);
            List<Long> invoiceIds = wmsInvoiceBases.stream().map(WmsInvoiceBase::getInvoiceId).toList();
            wmsInvoiceCancelService.doRevokeBySupplyPlan(wmsInvoiceBases, invoiceIds, messageBillRespList);
        } else {
            List<WmsInvoiceBase> removedInvoices = bizAutoGenerationOrderService.rebuildInvoiceBySupplyPlans(sourceOrderId);
            removedInvoices.forEach(invoice -> messageBillRespList.add(new MessageBillResp(
                    BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), invoice.getCreateBy(), invoice.getBillCode())));
        }

        // 7、销售订单入库数量/入库状态按剩余已提交计划单重算（替代原整单清零）
        recomputeSaleOrderReceipt(supplyPlanBase, sourceOrderId);

        // 8、替换sku快照（保留原逻辑，避免后续编辑污染历史快照）
        List<BizSupplyPlanProductSku> supplyPlanProductSkuList = supplyPlanProductSkuService.getSupplyPlanProductSkuList(Collections.singletonList(supplyPlanId));
        if (CollectionUtils.isNotEmpty(supplyPlanProductSkuList)) {
            Set<Long> skuSnapshotIds = supplyPlanProductSkuList.stream().map(BizSupplyPlanProductSku::getSkuSnapshotId).filter(Objects::nonNull).collect(Collectors.toSet());
            if (CollectionUtils.isNotEmpty(skuSnapshotIds)) {
                List<BizProductSkuSnapshot> skuSnapshotList = productSkuSnapshotService.listByIds(skuSnapshotIds);
                if (CollectionUtils.isNotEmpty(skuSnapshotList)) {
                    Map<Long, BizProductSkuSnapshot> skuMap = skuSnapshotList.stream().collect(Collectors
                            .toMap(BizProductSkuSnapshot::getSkuSnapshotId, Function.identity(), (v1, v2) -> v1));
                    List<BizProductSkuSnapshot> copySkuSnapshotList = new ArrayList<>();
                    List<BizSupplyPlanProductSku> updateSupplyPlanProductSkus = new ArrayList<>();
                    supplyPlanProductSkuList.forEach(i -> {
                        if (Objects.nonNull(i.getSkuSnapshotId()) && skuMap.containsKey(i.getSkuSnapshotId())) {
                            BizProductSkuSnapshot skuSnapshot = skuMap.get(i.getSkuSnapshotId());
                            BizProductSkuSnapshot copySkuSnapshot = new BizProductSkuSnapshot();
                            BeanUtils.copyProperties(skuSnapshot, copySkuSnapshot);
                            long newSkuSnapshotId = IdWorker.getId();
                            copySkuSnapshot.setSkuSnapshotId(newSkuSnapshotId);
                            i.setSkuSnapshotId(newSkuSnapshotId);
                            copySkuSnapshotList.add(copySkuSnapshot);

                            BizSupplyPlanProductSku updateOrderProductSku = new BizSupplyPlanProductSku();
                            updateOrderProductSku.setProductSkuId(i.getProductSkuId());
                            updateOrderProductSku.setSkuSnapshotId(newSkuSnapshotId);
                            updateSupplyPlanProductSkus.add(updateOrderProductSku);
                        }
                    });
                    if (CollectionUtils.isNotEmpty(copySkuSnapshotList)) {
                        productSkuSnapshotService.saveBatch(copySkuSnapshotList);
                        for (BizSupplyPlanProductSku updateSupplyPlanProductSku : updateSupplyPlanProductSkus) {
                            LambdaUpdateWrapper<BizSupplyPlanProductSku> updateWrapper = new LambdaUpdateWrapper<BizSupplyPlanProductSku>()
                                    .set(BizSupplyPlanProductSku::getSkuSnapshotId, updateSupplyPlanProductSku.getSkuSnapshotId())
                                    .eq(BizSupplyPlanProductSku::getProductSkuId, updateSupplyPlanProductSku.getProductSkuId());
                            supplyPlanProductSkuService.update(updateWrapper);
                        }
                    }
                }
            }
        }
        // 下游订单给制单人发送消息提醒
        pushMsg(supplyPlanBase, messageBillRespList);
        return BaseResult.ofSuccess();
    }

    /**
     * 撤回单回退为未完成草稿（数量口径委托 BizSupplyPlanService 处理）
     *
     * @param supplyPlanBase        撤回单
     * @param sourceOrderId         源单id
     * @param remainingSubmittedIds 剩余已提交计划单id
     */
    private void resetRevokedPlanToDraft(BizSupplyPlanBase supplyPlanBase, Long sourceOrderId, List<Long> remainingSubmittedIds) {
        // 剩余已提交计划单按 pd 维度的 标品/赠品 累计 = 撤回单新的已发量
        Map<Long, BigDecimal[]> sentByPdId = supplyPlanAggregateQueryService.sumSubmittedByPdId(
                sourceOrderId, Collections.singletonList(supplyPlanBase.getId()));
        supplyPlanService.resetRevokedPlanToDraft(supplyPlanBase.getId(), sentByPdId);
    }

    /**
     * 销售订单入库数量/入库状态按剩余已提交计划单Σ重算（替代原整单清零）
     *
     * @param supplyPlanBase 撤回单
     * @param sourceOrderId  源单id
     */
    private void recomputeSaleOrderReceipt(BizSupplyPlanBase supplyPlanBase, Long sourceOrderId) {
        Map<Long, BigDecimal> receiptByPdId = supplyPlanAggregateQueryService.sumReceiptByPdId(sourceOrderId, Collections.emptyList());
        WmsEntryStatusEnum entryStatus = receiptByPdId.values().stream().allMatch(v -> v.compareTo(BigDecimal.ZERO) <= 0)
                ? WmsEntryStatusEnum.NO_ENTRY : WmsEntryStatusEnum.PART_ENTRY;
        if (Objects.equals(supplyPlanBase.getSourceOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            domesticOrderBaseService.update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                    .set(BizDomesticOrderBase::getWarehousingStatus, entryStatus.getEntryStatus())
                    .eq(BizDomesticOrderBase::getOrderId, sourceOrderId));
            List<BizDomesticOrderProduct> products = domesticOrderProductService.list(new LambdaQueryWrapper<BizDomesticOrderProduct>()
                    .eq(BizDomesticOrderProduct::getOrderId, sourceOrderId));
            Map<Long, Long> pdIdBySnapshotId = queryPdIdBySpuSnapshotIds(products);
            products.forEach(i -> i.setReceiptQuantity(receiptByPdId.getOrDefault(pdIdBySnapshotId.get(i.getSpuSnapshotId()), BigDecimal.ZERO)));
            domesticOrderProductService.updateBatchById(products);
        }
        if (Objects.equals(supplyPlanBase.getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            exportOrderBaseService.update(new LambdaUpdateWrapper<BizExportOrderBase>()
                    .set(BizExportOrderBase::getWarehousingStatus, entryStatus.getEntryStatus())
                    .eq(BizExportOrderBase::getId, sourceOrderId));
            List<BizExportOrderProduct> products = exportOrderProductService.list(new LambdaQueryWrapper<BizExportOrderProduct>()
                    .eq(BizExportOrderProduct::getExportOdId, sourceOrderId));
            Map<Long, Long> pdIdBySnapshotId = queryPdIdBySpuSnapshotIds(products);
            products.forEach(i -> i.setReceiptQuantity(receiptByPdId.getOrDefault(pdIdBySnapshotId.get(i.getSpuSnapshotId()), BigDecimal.ZERO)));
            exportOrderProductService.updateBatchById(products);
        }
    }

    /**
     * 订单产品行 pdId -> SPU快照 反查映射。
     * pdId 在快照父类上是 @TableField(exist=false)，订单产品表无 pd_id 列，普通查询取到恒为 null，必须经快照转查
     *
     * @param products 订单产品行（需携带 spuSnapshotId）
     * @return spuSnapshotId -> pdId
     */
    private Map<Long, Long> queryPdIdBySpuSnapshotIds(List<? extends BizCommonSpuSnapshotVo> products) {
        List<Long> snapshotIds = products.stream().map(BizCommonSpuSnapshotVo::getSpuSnapshotId)
                .filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(snapshotIds)) {
            return Collections.emptyMap();
        }
        return productSpuSnapshotService.queryPdIdBySpuSnapshotIds(snapshotIds).stream()
                .filter(i -> Objects.nonNull(i.getPdId()))
                .collect(Collectors.toMap(BizProductSpuSnapshot::getSpuSnapshotId, BizProductSpuSnapshot::getPdId, (v1, v2) -> v1));
    }

    /**
     * 发送消息
     *
     * @param supplyPlanBase      供货计划单
     * @param messageBillRespList 下游受影响的单据
     */
    private void pushMsg(BizSupplyPlanBase supplyPlanBase, List<MessageBillResp> messageBillRespList) {
        MessageRevokeUtil.pushRevokeMsg(BizSourceBillTypeEnum.SUPPLY_PLAN, supplyPlanBase.getId(), supplyPlanBase.getCode(), SecurityUtil.getSimpleUser(), messageBillRespList);
    }

    private void transPlanHandle(BizSupplyPlanBase supplyPlanBase) {
        List<BizOrderTransPlanCard> cards = orderTransPlanService.getTransPlanBySaleId(supplyPlanBase.getSourceOrderId(), false);
        if (CollUtil.isEmpty(cards)) {
            return;
        }
        cards = cards.stream().filter(p -> Objects.nonNull(p.getCardId())).toList();
        if (CollUtil.isEmpty(cards)
            || cards.stream().anyMatch(c -> Objects.equals(c.getBillId(), supplyPlanBase.getSourceOrderId()))) {
            return;
        }
        if (cards.stream().noneMatch(BizOrderTransPlanCard::getIsFromSaleOrder)) {
            return;
        }
        BizOrderTransPlanCard transPlanCard = CollUtil.findOne(cards, BizOrderTransPlanCard::getIsFromSaleOrder);
        if (Objects.nonNull(transPlanCard)) {
            transPlanCard.setCardId(null);
            transPlanCard.setBillId(supplyPlanBase.getSourceOrderId());
            transPlanCard.setBillCode(supplyPlanBase.getSourceOrderCode());
            transPlanCard.setBillType(supplyPlanBase.getSaleType());
            transPlanCard.setIsSaleOrderModifiable(Boolean.TRUE);
            transPlanCard.setIsFromSaleOrder(Boolean.TRUE);
            transPlanCard.setUpdateTime(new Date());
            if (CollUtil.isNotEmpty(transPlanCard.getTransPlans())) {
                transPlanCard.getTransPlans().forEach(tp -> {
                    tp.setCardId(null);
                    tp.setId(null);
                    tp.setParcelIdStr(null);
                });
            }
            orderTransPlanService.transPlanManage(transPlanCard);
        }
    }

    public boolean checkRevoke(Long sourceOrderId) {
        // 拆单后：存在任一张已提交（非未完成）的供货计划单即不允许随源单撤回
        return listSupplyPlanBase(sourceOrderId).stream()
                .anyMatch(p -> !BizOrderStatusEnum.UN_COMPLETED.getValue().equals(p.getStatus()));
    }
}
