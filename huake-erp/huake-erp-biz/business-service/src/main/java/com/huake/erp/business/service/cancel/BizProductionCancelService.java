package com.huake.erp.business.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionMaterial;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizProductionMaterialService;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizProductionOrderProductService;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.service.wms.common.OrderTransitCloseSagaService;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.business.vo.resp.BizProductionMaterialRespVo;
import com.huake.erp.business.vo.resp.MessageBillResp;
import com.huake.erp.common.annotation.RevokeHandler;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.service.cancel.PmProductionEntryCancelService;
import com.huake.erp.pm.service.cancel.PmProductionRequisitionCancelService;
import com.huake.erp.pm.service.cancel.PmProductionReturnCancelService;
import com.huake.erp.pm.service.wms.EntryCancelCheckCommand;
import com.huake.erp.pm.service.wms.MaterialOrderCancelService;
import com.huake.erp.pm.service.wms.ProductionInventoryReverseService;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.cancel.WmsEntryCancelService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 生产任务单作废服务类
 *
 * @author lw
 * @since 2024-11-13
 */
@Service
@Slf4j
@RevokeHandler(billType = BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET)
public class BizProductionCancelService extends ServiceImpl<BizProductionOrderBaseMapper, BizProductionOrderBase> implements IOrderRevokeService {

    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;
    @Resource
    private WmsEntryCancelService entryCancelService;
    @Resource
    private PmProductionEntryCancelService pmProductionEntryCancelService;
    @Resource
    private PmProductionReturnCancelService pmProductionReturnCancelService;
    @Resource
    private PmProductionRequisitionCancelService pmProductionRequisitionCancelService;
    @Resource
    private ProductionInventoryReverseService productionInventoryReverseService;
    @Resource
    private MaterialOrderCancelService materialOrderCancelService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizProductionOrderProductService bizProductionOrderProductService;
    @Resource
    private BizProductionMaterialService bizProductionMaterialService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private BizProductSkuSnapshotService productSkuSnapshotService;
    @Resource
    private BizCostService bizCostService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private OrderTransitCloseSagaService orderTransitCloseSagaService;


    /**
     * 校验订单是否可取消
     * 生产入库的产品是否被其他单据引用
     * 退料入库的产品是否被其他单据引用
     *
     * @param sourceOrderId           源单id
     * @param sourceOrderType         源单类型
     * @param bizOrderOperateTypeEnum 操作类型
     */
    public void checkOrderCancel(Long sourceOrderId, Integer sourceOrderType, BizOrderOperateTypeEnum bizOrderOperateTypeEnum) {
        // 获取生产任务单
        LambdaQueryWrapper<BizProductionOrderBase> wrapper = new LambdaQueryWrapper<BizProductionOrderBase>()
                .in(BizProductionOrderBase::getSourceOrderId, sourceOrderId)
                .ne(BizProductionOrderBase::getPreparedBy, CommonConstants.SYSTEM_BY);
        List<BizProductionOrderBase> productionOrderBases = list(wrapper);
        if (CollUtil.isEmpty(productionOrderBases)) {
            return;
        }
        Set<Long> productionOrderIdList = productionOrderBases.stream().map(BizProductionOrderBase::getId).collect(Collectors.toSet());

        // 生产入库校验
        pmProductionEntryCancelService.checkInv(new EntryCancelCheckCommand(
                productionOrderIdList, sourceOrderType, sourceOrderId));
        // 退料入库校验
        pmProductionReturnCancelService.checkInv(productionOrderIdList);

    }

    /**
     * 订单作废-根据上游订单获取制单人数据集合
     *
     * @param parentOrderIds 上游订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> parentOrderIds) {
        log.info("BizProductionCancelService::getOrderCreatorList: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<BizProductionOrderBase> wrapper = new LambdaQueryWrapper<BizProductionOrderBase>()
                .in(BizProductionOrderBase::getSourceOrderId, parentOrderIds)
                .ne(BizProductionOrderBase::getPreparedBy, CommonConstants.SYSTEM_BY);
        List<BizProductionOrderBase> productionOrderBases = list(wrapper);
        if (CollUtil.isEmpty(productionOrderBases)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> orderCreatorVos = productionOrderBases.stream().map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
            bizOrderCreatorVo.setOrderCode(e.getOrderCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
        Set<Long> allSubBillIds = productionOrderBases.stream().map(BizProductionOrderBase::getId).collect(Collectors.toSet());
        // 2.入库单
        List<BizOrderCreatorVO> entryCreators = entryCancelService.getCloseSourceOrderCreatorList(allSubBillIds);
        if (CollUtil.isNotEmpty(entryCreators)) {
            orderCreatorVos.addAll(entryCreators);
        }
        // 生产入库单
        orderCreatorVos.addAll(pmProductionEntryCancelService.getOrderCreatorList(allSubBillIds, false));
        // 生产领料单
        orderCreatorVos.addAll(pmProductionRequisitionCancelService.getOrderCreatorList(allSubBillIds, false));
        // 生产退料单
        orderCreatorVos.addAll(pmProductionReturnCancelService.getOrderCreatorList(allSubBillIds, false));

        return orderCreatorVos;
    }

    /**
     * 订单关闭-根据上游订单获取制单人数据集合
     *
     * @param parentOrderIds 上游订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorByClose(Set<Long> parentOrderIds) {
        log.info("BizProductionCancelService::getOrderCreatorByClose: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<BizProductionOrderBase> wrapper = new LambdaQueryWrapper<BizProductionOrderBase>()
                .in(BizProductionOrderBase::getSourceOrderId, parentOrderIds)
                .ne(BizProductionOrderBase::getPreparedBy, CommonConstants.SYSTEM_BY);
        wrapper.ne(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue());
        List<BizProductionOrderBase> productionOrderBases = list(wrapper);
        if (CollUtil.isEmpty(productionOrderBases)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> orderCreatorVos = productionOrderBases.stream()
                .filter(e -> !BizOrderStatusEnum.CANCELLED.getValue().equals(e.getOrderStatus())).map(e -> {
                    BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
                    bizOrderCreatorVo.setOrderId(e.getId());
                    bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
                    bizOrderCreatorVo.setOrderCode(e.getOrderCode());
                    bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
                    bizOrderCreatorVo.setCreateName(e.getPreparedName());
                    return bizOrderCreatorVo;
                }).collect(Collectors.toList());
        Set<Long> allSubBillIds = productionOrderBases.stream().map(BizProductionOrderBase::getId).collect(Collectors.toSet());
        // 2.入库单
        List<BizOrderCreatorVO> entryCreators = entryCancelService.getCloseSourceOrderCreatorList(allSubBillIds);
        if (CollUtil.isNotEmpty(entryCreators)) {
            orderCreatorVos.addAll(entryCreators);
        }
        // 生产入库单
        orderCreatorVos.addAll(pmProductionEntryCancelService.getOrderCreatorList(allSubBillIds, true));
        // 生产领料单
        orderCreatorVos.addAll(pmProductionRequisitionCancelService.getOrderCreatorList(allSubBillIds, true));
        // 生产退料单
        orderCreatorVos.addAll(pmProductionReturnCancelService.getOrderCreatorList(allSubBillIds, true));
        return orderCreatorVos;
    }

    /**
     * 冻结订单
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("BizProductionCancelService::freezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<BizProductionOrderBase> productionOrderBases = list(new LambdaQueryWrapper<BizProductionOrderBase>()
                .in(BizProductionOrderBase::getSourceOrderId, parentOrderIds));
        if (CollUtil.isEmpty(productionOrderBases)) {
            return;
        }
        // 生产任务单冻结
        update(new LambdaUpdateWrapper<BizProductionOrderBase>()
                .set(BizProductionOrderBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(BizProductionOrderBase::getSourceOrderId, parentOrderIds));
        Set<Long> allSubBillIds = productionOrderBases.stream().map(BizProductionOrderBase::getId).collect(Collectors.toSet());
        // 2.入库单
        entryCancelService.freezeOrderWithBackward(allSubBillIds);
        // 生产入库单
        pmProductionEntryCancelService.freezeOrderWithBackward(allSubBillIds);
        // 生产领料单
        pmProductionRequisitionCancelService.freezeOrderWithBackward(allSubBillIds);
        // 生产退料单
        pmProductionReturnCancelService.freezeOrderWithBackward(allSubBillIds);

    }

    /**
     * 解冻订单
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("BizProductionCancelService::unFreezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<BizProductionOrderBase> productionOrderBases = list(new LambdaQueryWrapper<BizProductionOrderBase>()
                .in(BizProductionOrderBase::getSourceOrderId, parentOrderIds));
        if (CollUtil.isEmpty(productionOrderBases)) {
            return;
        }
        // 1. 外层作废审批会立即解冻，尚在整链逆向中的订单必须保留冻结门禁。
        Set<Long> reversingIds = materialOrderCancelService.activeOrderIds(
                BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(),
                productionOrderBases.stream().map(BizProductionOrderBase::getId).toList());
        productionOrderBases = productionOrderBases.stream().filter(item -> !reversingIds.contains(item.getId())).toList();
        if (productionOrderBases.isEmpty()) {
            return;
        }
        Set<Long> allSubBillIds = productionOrderBases.stream().map(BizProductionOrderBase::getId).collect(Collectors.toSet());
        // 2. 仅解除未被整链编排接管的订单及下游冻结。
        update(new LambdaUpdateWrapper<BizProductionOrderBase>()
                .set(BizProductionOrderBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(BizProductionOrderBase::getId, allSubBillIds));
        // 2.入库单
        entryCancelService.unFreezeOrderWithBackward(allSubBillIds);
        // 生产入库单
        pmProductionEntryCancelService.unFreezeOrderWithBackward(allSubBillIds);
        // 生产领料单
        pmProductionRequisitionCancelService.unFreezeOrderWithBackward(allSubBillIds);
        // 生产退料单
        pmProductionReturnCancelService.unFreezeOrderWithBackward(allSubBillIds);
    }

    /**
     * 作废订单
     *
     * @param productionOrderBases 生产任务订单集合
     * @param productionIds        生产任务订单id集合,方便接入操作记录
     * @param operateTypeEnum      操作类型
     * @param operateName       作废操作名称
     * @param waitForSagaIds    本次登记的出运撤销 Saga ID 集合，透传给生产入库冲销作前置等待
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCancelOrder(List<BizProductionOrderBase> productionOrderBases, List<Long> productionIds,
                              BizOrderOperateTypeEnum operateTypeEnum, String operateName,
                              Collection<Long> waitForSagaIds) {
        log.info("BizProductionCancelService::cancelOrder: productionIds = {}", productionIds);
        if (CollUtil.isEmpty(productionOrderBases)) {
            log.warn("BizProductionCancelService::cancelOrder productionOrderBases is Empty!");
            return;
        }
        // 待审核的 取消审核
        List<Long> pendingIds = productionOrderBases.stream()
                .filter(item -> Objects.equals(item.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(BizProductionOrderBase::getId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            for (Long pendingId : pendingIds) {
                BaseResult<Object> cancelResult = productionOrderBaseService.cancel(pendingId);
                if (!cancelResult.isSuccess()) {
                    throw new ServiceException(cancelResult.errorCode());
                }
            }
        }
        // 整链作废由持久编排接管，不能提前登记按旧量冻结的取消分配/释放占用。
        if (Objects.equals(operateTypeEnum, BizOrderOperateTypeEnum.CANCEL)) {
            for (BizProductionOrderBase order : productionOrderBases) {
                materialOrderCancelService.register(order.getId(),
                        BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), operateName);
            }
            return;
        }
        //作废
        LambdaUpdateWrapper<BizProductionOrderBase> updateWrapper = new LambdaUpdateWrapper<BizProductionOrderBase>()
                .set(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(BizProductionOrderBase::getId, productionIds);
        if (operateTypeEnum.isClose()) {
            updateWrapper.ne(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        update(updateWrapper);
        // 2.入库单
        Set<Long> allSubBillIds = productionOrderBases.stream().map(BizProductionOrderBase::getId).collect(Collectors.toSet());
        // 2.入库单
        Map<Long, List<Long>> entryReverseSagaIdMap = Map.of();
        if (operateTypeEnum.isClose()) {
            // 关闭
            entryCancelService.sourceCloseOrderCancel(allSubBillIds, operateTypeEnum, operateName);
            // 生产入库单
            pmProductionEntryCancelService.sourceCloseOrderCancel(allSubBillIds, operateTypeEnum);
            // 生产退料单
            pmProductionReturnCancelService.sourceCloseOrderCancel(allSubBillIds, operateTypeEnum);
        } else {
            // 撤回等原入口保留原有处理，整链编排仅接管作废。
            entryCancelService.updateEntryCancel(allSubBillIds, operateTypeEnum, operateName);
            // 生产入库单：按生产任务单取回自己的入库冲销 ID 作延后依据，采购入库冲销的收尾不补登生产在途
            entryReverseSagaIdMap = pmProductionEntryCancelService.doCancelOrder(allSubBillIds, operateTypeEnum, waitForSagaIds);
            // 生产退料单
            pmProductionReturnCancelService.doCancelOrder(allSubBillIds, waitForSagaIds);
        }
        // 生产领料单
        pmProductionRequisitionCancelService.doCancelOrder(allSubBillIds, operateTypeEnum);

        // 释放生产任务单的库存信息
        for (BizProductionOrderBase productionOrderBase : productionOrderBases) {
            // 生产领料逆向后，作废事务内登记 Saga 清理 WMS 中剩余的分配和占用，提交后再派发。
            productionInventoryReverseService.registerCancelAllocationAndRelease(productionOrderBase);
            // 作废、关闭事务内登记未实存在途关闭 Saga（动作 13），提交后派发；按本单自己的入库冲销判断是否延后
            closeProductionTransit(productionOrderBase,
                    entryReverseSagaIdMap.getOrDefault(productionOrderBase.getId(), List.of()));
        }
    }

    /**
     * 生产订单逆向事务内登记未实存在途关闭 Saga（动作 13）。
     *
     * <p>本事务已登记生产入库冲销时不在此关闭：冲销动作 4 会把已收货数量退回在途，抢跑关闭
     * 会让 WMS 不再生成退回在途（动作 11）流水，且固化的关闭范围盖不住退回部分；改由冲销收尾
     * {@code closeVoidedProductionTransit} 按退回后的实况补登。</p>
     *
     * @param order 生产任务单
     * @param entryReverseSagaIds 本生产任务单登记的入库冲销 Saga ID 集合；非空表示关闭交由冲销收尾补登
     */
    private void closeProductionTransit(BizProductionOrderBase order, Collection<Long> entryReverseSagaIds) {
        if (CollUtil.isNotEmpty(entryReverseSagaIds)) {
            log.info("生产任务单逆向已登记入库冲销，未实存在途关闭延后至冲销收尾按实况补登，orderCode={}，"
                    + "reverseSagaIds={}", order.getOrderCode(), entryReverseSagaIds);
            return;
        }
        TransitBillInfoDto bill = new TransitBillInfoDto();
        bill.setTransitBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        bill.setTransitBillId(order.getId());
        bill.setTransitBillCode(order.getOrderCode());
        bill.setTransitBillCreatorId(order.getPreparedBy());
        orderTransitCloseSagaService.registerTransitClose(List.of(bill), order.getOrgId(),
                BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), order.getId(),
                "ERP-PROD-TRANSIT-CLOSE-");
    }


    /**
     * 供货计划单-撤回-获取下游生产任务单制单人
     *
     * @param productionOrderBases 生产任务单
     * @return #{@return BizOrderCreatorVO}
     */
    public List<BizOrderCreatorVO> getOrderCreatorBySupplyPlan(List<BizProductionOrderBase> productionOrderBases) {
        if (CollUtil.isEmpty(productionOrderBases)) {
            return new ArrayList<>();
        }
        return productionOrderBases.stream().filter(v -> !CommonConstants.SYSTEM_BY.equals(v.getPreparedBy())).map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
            bizOrderCreatorVo.setOrderCode(e.getOrderCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
    }


    /**
     * 校验供货计划单发起的撤回
     *
     * @param supplyPlanId 供货计划单id
     */
    public void doCheckRevokeBySupplyPlan(Long supplyPlanId) {
        // 校验订单是否可撤回
        List<BizProductionOrderBase> productionOrderBases = productionOrderBaseService.getProductionOrderBySourceOrderId(supplyPlanId);
        if (CollUtil.isEmpty(productionOrderBases)) {
            return;
        }
        // 校验单据状态
        for (BizProductionOrderBase orderBase : productionOrderBases) {
            if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(orderBase.getOrderStatus())
                && !PcsFlowStateEnum.NONE_COMMIT.getCode().equals(orderBase.getFlowStatus())) {
                log.error("the production_order_base is not un_completed can't revoke! orderStatus = {} flowStatus = {}", orderBase.getOrderStatus(), orderBase.getFlowStatus());
                throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
            }
        }
    }

    /**
     * 撤回校验
     *
     * @param sourceOrderId 源单id
     * @return 是否可以撤回
     */
    @Override
    @OperationPermissionCheck(objClass = BizProductionOrderBase.class, ids = "#sourceOrderId")
    public BaseResult<Object> doCheckRevoke(Long sourceOrderId, Integer sourceOrderType) {
        log.info("BizProductionCancelService doCheckRevoke sourceOrderId = {} ", sourceOrderId);
        // 获取生产任务单
        BizProductionOrderBase bizProductionOrderBase = getById(sourceOrderId);
        if (Objects.isNull(bizProductionOrderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        Integer orderStatus = bizProductionOrderBase.getOrderStatus();
        // 非已完成的费用报销单不能发起撤回
        if (!Arrays.asList(BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue()).contains(orderStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }

        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(orderStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_SUBMIT_FORBID_REVOKE);
        }

        // 校验生产入库单下游单据是否存在已完成
        boolean productionOrderBases = pmProductionEntryCancelService.checkRevoke(Collections.singletonList(sourceOrderId));
        if (productionOrderBases) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }

        // 校验生产退料单下游单据是否存在已完成
        boolean productionReturn = pmProductionReturnCancelService.checkRevoke(Collections.singletonList(sourceOrderId));
        if (productionReturn) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }

        // 校验生产领料单下游单据是否存在已完成
        boolean productionRequisition = pmProductionRequisitionCancelService.checkRevoke(Collections.singletonList(sourceOrderId));
        if (productionRequisition) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 生产订单撤回
     *
     * @param sourceOrderId 源单id
     * @return 生产订单撤回
     */
    @Override
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PRODUCTION_TASK_SHEET, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#sourceOrderId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> doRevoke(Long sourceOrderId, Integer sourceOrderType) {
        // 生产入库单执行撤回操作
        pmProductionEntryCancelService.doCancelOrder(CollUtil.newHashSet(sourceOrderId), BizOrderOperateTypeEnum.REVOKE);
        // 生产退料单执行撤回操作
        pmProductionReturnCancelService.doCancelOrder(CollUtil.newHashSet(sourceOrderId), List.of());
        // 生产领料单执行撤回操作
        pmProductionRequisitionCancelService.doRevoke(Collections.singletonList(sourceOrderId));
        // 生产任务单的撤回
        doRevokeSelf(sourceOrderId);
        // 生产任务单撤回调整 本单数据调整为未完成、未提交
        return BaseResult.ofSuccess();
    }

    /**
     * 撤回生产任务单数据
     *
     * @param sourceOrderId 源单id
     */
    private void doRevokeSelf(Long sourceOrderId) {
        BizProductionOrderBase productionOrderBase = getById(sourceOrderId);
        // 是否发起了审批
        boolean approve = false;
        // 审批通过的需要作废审批
        if (Arrays.asList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode()).contains(productionOrderBase.getFlowStatus())) {
            processOperation.disable(sourceOrderId);
            approve = true;
        }
        if (!approve && PcsFlowStateEnum.PENDING.getCode().equals(productionOrderBase.getFlowStatus())) {
            approve = true;
        }

        // 撤回事务内登记 Saga 清理 WMS 中剩余的分配和占用，提交后再派发。
        if (approve) {
            productionInventoryReverseService.registerCancelAllocationAndRelease(productionOrderBase);
        }

        // 撤回回退未提交前关闭未实存在途（动作 13），避免再次提交形成重复在途
        closeProductionTransit(productionOrderBase, List.of());

        // 更改本单的状态数据
        LambdaUpdateWrapper<BizProductionOrderBase> updateWrapper = new LambdaUpdateWrapper<BizProductionOrderBase>()
                .set(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(BizProductionOrderBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .eq(BizProductionOrderBase::getId, sourceOrderId);
        update(updateWrapper);

        // copy 产品快照信息
        copyProductSnapshot(productionOrderBase);
        // copy 物料信息
        copyMaterialSnapshot(productionOrderBase);
    }

    /**
     * 产品快照备份
     *
     * @param productionOrderBase 订单信息
     */
    private void copyProductSnapshot(BizProductionOrderBase productionOrderBase) {
        // 产品快照备份
        List<BizProductionOrderProduct> productionOrderProducts = bizProductionOrderProductService.getBizProductionOrderProductByOrderId(productionOrderBase.getId());
        if (CollUtil.isEmpty(productionOrderProducts)) {
            return;
        }

        Map<Long, BizProductionOrderProduct> spuSnapshotMap = productionOrderProducts.stream().collect(Collectors.toMap(BizProductionOrderProduct::getSpuSnapshotId, Function.identity()));
        Map<Long, BizProductionOrderProduct> skuSnapshotMap = productionOrderProducts.stream().collect(Collectors.toMap(BizProductionOrderProduct::getSkuSnapshotId, Function.identity()));

        List<Long> spuSnapshotIds = productionOrderProducts.stream().map(BizProductionOrderProduct::getSpuSnapshotId).collect(Collectors.toList());
        List<Long> skuSnapshotIds = productionOrderProducts.stream().map(BizProductionOrderProduct::getSkuSnapshotId).collect(Collectors.toList());

        // 产品快照数据
        List<BizProductSpuSnapshot> spuSnapshots = productSpuSnapshotService.querySpuSnapshotByIds(spuSnapshotIds).stream()
                .filter(spuSnapshot -> Objects.equals(spuSnapshot.getSnapshotOrderType(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())).toList();

        List<Long> removespuSnapshotsIdList = spuSnapshots.stream().map(BizProductSpuSnapshot::getSpuSnapshotId).toList();
        List<BizProductSkuSnapshot> productSkuSnapshotList = productSkuSnapshotService.querySkuSnapshotByIds(skuSnapshotIds).stream()
                .filter(productSkuSnapshot -> removespuSnapshotsIdList.contains(productSkuSnapshot.getSpuSnapshotId())).toList();

        // 产品数据
        List<BizProductSpuSnapshot> saveSpuSnapshots = new ArrayList<>();
        List<BizProductSkuSnapshot> saveSkuSnapshots = new ArrayList<>();
        List<BizProductionOrderProduct> updateProducts = new ArrayList<>();
        Date date = new Date();
        for (BizProductSpuSnapshot spuSnapshot : spuSnapshots) {
            BizProductionOrderProduct productionOrderProduct = spuSnapshotMap.get(spuSnapshot.getSpuSnapshotId());
            spuSnapshot.setSpuSnapshotId(IdWorker.getId());
            spuSnapshot.setCreateTime(date);
            saveSpuSnapshots.add(spuSnapshot);
            if (Objects.nonNull(productionOrderProduct)) {
                productionOrderProduct.setSpuSnapshotId(spuSnapshot.getSpuSnapshotId());
                updateProducts.add(productionOrderProduct);
            }
        }
        for (BizProductSkuSnapshot skuSnapshot : productSkuSnapshotList) {
            BizProductionOrderProduct productionOrderProduct = skuSnapshotMap.get(skuSnapshot.getSkuSnapshotId());
            skuSnapshot.setSkuSnapshotId(IdWorker.getId());
            skuSnapshot.setSpuSnapshotId(productionOrderProduct.getSpuSnapshotId());
            saveSkuSnapshots.add(skuSnapshot);
            if (Objects.nonNull(productionOrderProduct)) {
                productionOrderProduct.setSkuSnapshotId(skuSnapshot.getSkuSnapshotId());
            }
        }
        if (CollUtil.isNotEmpty(saveSpuSnapshots)) {
            productSpuSnapshotService.saveBatch(saveSpuSnapshots);
        }

        if (CollUtil.isNotEmpty(saveSkuSnapshots)) {
            productSkuSnapshotService.saveBatch(saveSkuSnapshots);
        }
        if (CollUtil.isNotEmpty(updateProducts)) {
            bizProductionOrderProductService.updateBatchById(updateProducts);
        }
    }

    /**
     * 物料快照备份
     *
     * @param productionOrderBase 生产订单
     */
    private void copyMaterialSnapshot(BizProductionOrderBase productionOrderBase) {
        // 物料快照备份
        List<BizProductionMaterialRespVo> productionMaterialByOrderId = bizProductionMaterialService.getBizProductionMaterialByOrderId(productionOrderBase.getId());
        if (CollUtil.isEmpty(productionMaterialByOrderId)) {
            return;
        }

        Map<Long, BizProductionMaterialRespVo> spuSnapshotMap = productionMaterialByOrderId.stream().collect(Collectors.toMap(BizProductionMaterialRespVo::getSpuSnapshotId, Function.identity()));
        Map<Long, BizProductionMaterialRespVo> skuSnapshotMap = productionMaterialByOrderId.stream().collect(Collectors.toMap(BizProductionMaterialRespVo::getSkuSnapshotId, Function.identity()));

        List<Long> spuSnapshotIds = productionMaterialByOrderId.stream().map(BizProductionMaterialRespVo::getSpuSnapshotId).collect(Collectors.toList());
        List<Long> skuSnapshotIds = productionMaterialByOrderId.stream().map(BizProductionMaterialRespVo::getSkuSnapshotId).collect(Collectors.toList());

        // 产品快照数据
        List<BizProductSpuSnapshot> spuSnapshots = productSpuSnapshotService.querySpuSnapshotByIds(spuSnapshotIds);
        List<BizProductSkuSnapshot> productSkuSnapshotList = productSkuSnapshotService.querySkuSnapshotByIds(skuSnapshotIds);

        // 产品数据
        List<BizProductSpuSnapshot> saveSpuSnapshots = new ArrayList<>();
        List<BizProductSkuSnapshot> saveSkuSnapshots = new ArrayList<>();
        List<BizProductionMaterial> updateProducts = new ArrayList<>();
        Date date = new Date();
        for (BizProductSpuSnapshot spuSnapshot : spuSnapshots) {
            BizProductionMaterial productionOrderProduct = spuSnapshotMap.get(spuSnapshot.getSpuSnapshotId());
            spuSnapshot.setSpuSnapshotId(IdWorker.getId());
            spuSnapshot.setCreateTime(date);
            saveSpuSnapshots.add(spuSnapshot);
            if (Objects.nonNull(productionOrderProduct)) {
                productionOrderProduct.setSpuSnapshotId(spuSnapshot.getSpuSnapshotId());
                updateProducts.add(productionOrderProduct);
            }
        }
        for (BizProductSkuSnapshot skuSnapshot : productSkuSnapshotList) {
            BizProductionMaterial productionOrderProduct = skuSnapshotMap.get(skuSnapshot.getSkuSnapshotId());
            skuSnapshot.setSkuSnapshotId(IdWorker.getId());
            skuSnapshot.setSpuSnapshotId(productionOrderProduct.getSpuSnapshotId());
            saveSkuSnapshots.add(skuSnapshot);
            if (Objects.nonNull(productionOrderProduct)) {
                productionOrderProduct.setSkuSnapshotId(skuSnapshot.getSkuSnapshotId());
            }
        }
        if (CollUtil.isNotEmpty(saveSpuSnapshots)) {
            productSpuSnapshotService.saveBatch(saveSpuSnapshots);
        }

        if (CollUtil.isNotEmpty(saveSkuSnapshots)) {
            productSkuSnapshotService.saveBatch(saveSkuSnapshots);
        }
        if (CollUtil.isNotEmpty(updateProducts)) {
            bizProductionMaterialService.updateBatchById(updateProducts);
        }
    }

    /**
     * 生产订单撤回的方法
     *
     * @param productionOrderBases
     * @param productionIds
     * @param messageBillRespList
     */
    @Transactional(rollbackFor = Exception.class)
    public void doRevokeBySupplyPlan(List<BizProductionOrderBase> productionOrderBases, List<Long> productionIds, List<MessageBillResp> messageBillRespList) {
        if (CollUtil.isEmpty(productionOrderBases)) {
            return;
        }
        // 未实存在途关闭：供货计划撤回将物理删除订单，删除前登记在途关闭 Saga（动作 13）
        productionOrderBases.forEach(productionOrderBase -> closeProductionTransit(productionOrderBase, List.of()));
        // 删除产品信息
        bizProductionOrderProductService.deleteByOrderIds(productionIds);
        // 删除物料信息
        bizProductionMaterialService.deleteByOrderIds(productionIds);
        // 删除费用信息
        bizCostService.deleteByBillIds(productionIds);
        // 删除附件信息
        sysFileService.deleteFileByObjIds(productionIds);
        // 将下游单据的单据id设置为顶级单据
        wmsOrderTraceService.updateChildTraceParentId(productionIds);
        // 删除当前单据的关联关系图
        wmsOrderTraceService.delete(productionIds);
        // 删除主单信息
        baseMapper.deleteByIds(productionIds);
        // 删除备注信息
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(productionIds, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        // 增加删除消息的参数
        productionOrderBases.forEach(p -> messageBillRespList.add(new MessageBillResp(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), p.getPreparedBy(), p.getOrderCode())));
    }

}
