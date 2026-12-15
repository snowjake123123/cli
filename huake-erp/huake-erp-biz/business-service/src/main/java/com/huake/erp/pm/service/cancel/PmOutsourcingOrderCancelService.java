package com.huake.erp.pm.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizOrderDefinitionService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.wms.common.OrderTransitCloseSagaService;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.business.vo.resp.MessageBillResp;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmOutsourcingOrderMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.service.PmOutsourcingOrderFinanceService;
import com.huake.erp.pm.service.PmOutsourcingOrderLogisticsService;
import com.huake.erp.pm.service.PmOutsourcingOrderMaterialService;
import com.huake.erp.pm.service.PmOutsourcingOrderPaymentService;
import com.huake.erp.pm.service.PmOutsourcingOrderProcessService;
import com.huake.erp.pm.service.PmOutsourcingOrderProductService;
import com.huake.erp.pm.service.PmOutsourcingOrderTradeService;
import com.huake.erp.pm.service.wms.EntryCancelCheckCommand;
import com.huake.erp.pm.service.wms.MaterialOrderCancelService;
import com.huake.erp.pm.service.wms.OutsourcingInventoryReverseService;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 委外订单作废服务类
 *
 * @author heyangyang
 * @since 2025-08-11
 */

@Service
@Slf4j
public class PmOutsourcingOrderCancelService extends ServiceImpl<PmOutsourcingOrderMapper, PmOutsourcingOrder> {

    @Resource
    private PmOutsourcingEntryCancelService pmOutsourcingEntryCancelService;
    @Resource
    private PmOutsourcingOrderProcessService pmOutsourcingOrderProcessService;
    @Resource
    private OutsourcingInventoryReverseService outsourcingInventoryReverseService;
    @Resource
    private PmOutsourcingOrderProductService pmOutsourcingOrderProductService;
    @Resource
    private PmOutsourcingOrderMaterialService pmOutsourcingOrderMaterialService;
    @Resource
    private PmOutsourcingOrderFinanceService pmOutsourcingOrderFinanceService;
    @Resource
    private PmOutsourcingOrderLogisticsService pmOutsourcingOrderLogisticsService;
    @Resource
    private PmOutsourcingOrderPaymentService pmOutsourcingOrderPaymentService;
    @Resource
    private BizOrderDefinitionService bizOrderDefinitionService;
    @Resource
    private PmOutsourcingOrderTradeService pmOutsourcingOrderTradeService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private BizCostService bizCostService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private PmOutsourcingIssueCancelService pmOutsourcingIssueCancelService;
    @Resource
    private PmProductionReturnCancelService pmProductionReturnCancelService;
    @Resource
    private OrderTransitCloseSagaService orderTransitCloseSagaService;
    @Resource
    private MaterialOrderCancelService materialOrderCancelService;

    /**
     * 校验订单是否可取消
     * 生产入库的产品是否被其他单据引用
     * 退料入库的产品是否被其他单据引用
     *
     * @param sourceOrderId   源单id
     * @param sourceOrderType 源单类型
     */
    public void checkOrderCancel(Long sourceOrderId, Integer sourceOrderType) {
        // 获取生产任务单
        LambdaQueryWrapper<PmOutsourcingOrder> wrapper = new LambdaQueryWrapper<PmOutsourcingOrder>()
                .in(PmOutsourcingOrder::getSourceOrderId, sourceOrderId)
                .ne(PmOutsourcingOrder::getPreparedBy, CommonConstants.SYSTEM_BY)
                .in(PmOutsourcingOrder::getSourceOrderType, sourceOrderType)
                .eq(PmOutsourcingOrder::getSource, 1);
        List<PmOutsourcingOrder> pmOutsourcingOrderList = list(wrapper);
        if (CollUtil.isEmpty(pmOutsourcingOrderList)) {
            return;
        }
        Set<Long> outsourcingOrderIdList = pmOutsourcingOrderList.stream().map(PmOutsourcingOrder::getOrderId).collect(Collectors.toSet());

        // 委外入库校验
        pmOutsourcingEntryCancelService.checkInv(new EntryCancelCheckCommand(
                outsourcingOrderIdList, sourceOrderType, sourceOrderId));

        // 退料入库校验
        pmProductionReturnCancelService.checkInv(outsourcingOrderIdList);

    }

    /**
     * 订单作废-根据上游订单获取制单人数据集合
     *
     * @param parentOrderIds 上游订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> parentOrderIds) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<PmOutsourcingOrder> wrapper = new LambdaQueryWrapper<PmOutsourcingOrder>()
                .in(PmOutsourcingOrder::getSourceOrderId, parentOrderIds)
                .ne(PmOutsourcingOrder::getPreparedBy, CommonConstants.SYSTEM_BY)
                .eq(PmOutsourcingOrder::getSource, 1);
        List<PmOutsourcingOrder> outsourcingOrderBases = list(wrapper);
        if (CollUtil.isEmpty(outsourcingOrderBases)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> orderCreatorVos = outsourcingOrderBases.stream().map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getOrderId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
        Set<Long> allSubBillIds = outsourcingOrderBases.stream().map(PmOutsourcingOrder::getOrderId).collect(Collectors.toSet());
        // 2.委外入库单
        orderCreatorVos.addAll(pmOutsourcingEntryCancelService.getOrderCreatorList(allSubBillIds, false));
        // 3.委外发料单
        orderCreatorVos.addAll(pmOutsourcingIssueCancelService.getOrderCreatorList(allSubBillIds, false));
        // 4、退料退库单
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
        log.info("PmOutsourcingOrderCancelService::getOrderCreatorByClose: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<PmOutsourcingOrder> wrapper = new LambdaQueryWrapper<PmOutsourcingOrder>()
                .in(PmOutsourcingOrder::getSourceOrderId, parentOrderIds)
                .ne(PmOutsourcingOrder::getPreparedBy, CommonConstants.SYSTEM_BY);
        wrapper.ne(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        List<PmOutsourcingOrder> outsourcingOrderBases = list(wrapper);
        if (CollUtil.isEmpty(outsourcingOrderBases)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> orderCreatorVos = outsourcingOrderBases.stream()
                .filter(e -> !BizOrderStatusEnum.CANCELLED.getValue().equals(e.getBillStatus())).map(e -> {
                    BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
                    bizOrderCreatorVo.setOrderId(e.getOrderId());
                    bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
                    bizOrderCreatorVo.setOrderCode(e.getBillCode());
                    bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
                    bizOrderCreatorVo.setCreateName(e.getPreparedName());
                    return bizOrderCreatorVo;
                }).collect(Collectors.toList());
        Set<Long> allSubBillIds = outsourcingOrderBases.stream().map(PmOutsourcingOrder::getOrderId).collect(Collectors.toSet());
        // 2、委外入库单
        orderCreatorVos.addAll(pmOutsourcingEntryCancelService.getCloseSourceOrderCreatorList(allSubBillIds));
        // 3、委外发料单
        orderCreatorVos.addAll(pmOutsourcingIssueCancelService.getOrderCreatorList(allSubBillIds, true));
        // 4、退料入库
        orderCreatorVos.addAll(pmProductionReturnCancelService.getOrderCreatorList(allSubBillIds, true));
        return orderCreatorVos;
    }

    /**
     * 变更冻结订单处理
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("PmOutsourcingOrderCancelService::freezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<PmOutsourcingOrder> outsourcingOrderBases = list(new LambdaQueryWrapper<PmOutsourcingOrder>()
                .in(PmOutsourcingOrder::getSourceOrderId, parentOrderIds)
                .eq(PmOutsourcingOrder::getSource, 1));
        if (CollUtil.isEmpty(outsourcingOrderBases)) {
            return;
        }
        // 生产任务单冻结
        update(new LambdaUpdateWrapper<PmOutsourcingOrder>()
                .set(PmOutsourcingOrder::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmOutsourcingOrder::getSourceOrderId, parentOrderIds)
                .eq(PmOutsourcingOrder::getSource, 1));
        Set<Long> allSubBillIds = outsourcingOrderBases.stream().map(PmOutsourcingOrder::getOrderId).collect(Collectors.toSet());
        // 2.委外入库单
        pmOutsourcingEntryCancelService.freezeOrderWithBackward(allSubBillIds);
        // 3.委外发料单
        pmOutsourcingIssueCancelService.freezeOrderWithBackward(allSubBillIds);
        // 4.退料入库单
        pmProductionReturnCancelService.freezeOrderWithBackward(allSubBillIds);
    }

    /**
     * 解冻订单
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("PmOutsourcingOrderCancelService::unFreezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<PmOutsourcingOrder> outsourcingOrderBases = list(new LambdaQueryWrapper<PmOutsourcingOrder>()
                .in(PmOutsourcingOrder::getSourceOrderId, parentOrderIds)
                .eq(PmOutsourcingOrder::getSource, 1));
        if (CollUtil.isEmpty(outsourcingOrderBases)) {
            return;
        }
        // 1. 外层作废审批会立即解冻，尚在整链逆向中的订单必须保留冻结门禁。
        Set<Long> reversingIds = materialOrderCancelService.activeOrderIds(
                BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(),
                outsourcingOrderBases.stream().map(PmOutsourcingOrder::getOrderId).toList());
        outsourcingOrderBases = outsourcingOrderBases.stream().filter(item -> !reversingIds.contains(item.getOrderId())).toList();
        if (outsourcingOrderBases.isEmpty()) {
            return;
        }
        Set<Long> allSubBillIds = outsourcingOrderBases.stream().map(PmOutsourcingOrder::getOrderId).collect(Collectors.toSet());
        // 2. 仅解除未被整链编排接管的订单及下游冻结。
        update(new LambdaUpdateWrapper<PmOutsourcingOrder>()
                .set(PmOutsourcingOrder::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmOutsourcingOrder::getOrderId, allSubBillIds)
                .eq(PmOutsourcingOrder::getSource, 1));
        // 2. 委外入库单
        pmOutsourcingEntryCancelService.unFreezeOrderWithBackward(allSubBillIds);
        // 3. 委外发料单
        pmOutsourcingIssueCancelService.unFreezeOrderWithBackward(allSubBillIds);
        // 4. 退料入库单
        pmProductionReturnCancelService.unFreezeOrderWithBackward(allSubBillIds);
    }

    /**
     * 作废订单
     *
     * @param outsourcingOrderBases 委外订单集合
     * @param outsourcingOrderIds   委外订单id集合,方便接入操作记录
     * @param operateTypeEnum       操作类型
     * @param operateName        作废操作名称
     * @param waitForSagaIds     本次登记的出运撤销 Saga ID 集合，透传给委外入库冲销作前置等待
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCancelOrder(List<PmOutsourcingOrder> outsourcingOrderBases, List<Long> outsourcingOrderIds,
                              BizOrderOperateTypeEnum operateTypeEnum, String operateName, Collection<Long> waitForSagaIds) {
        log.info("PmOutsourcingOrderCancelService::cancelOrder: outsourcingOrderIds = {}", outsourcingOrderIds);
        if (CollUtil.isEmpty(outsourcingOrderBases)) {
            log.warn("BizProductionCancelService::cancelOrder outsourcingOrderBases is Empty!");
            return;
        }
        // 待审核的 取消审核
        List<Long> pendingIds = outsourcingOrderBases.stream()
                .filter(item -> Objects.equals(item.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(PmOutsourcingOrder::getOrderId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            for (Long pendingId : pendingIds) {
                BaseResult<Object> cancelResult = pmOutsourcingOrderProcessService.cancel(pendingId);
                if (!cancelResult.isSuccess()) {
                    throw new ServiceException(cancelResult.errorCode());
                }
            }
        }
        // 整链作废先等待退料冲销，再推进发料出库、撤拣及占用清理。
        if (Objects.equals(operateTypeEnum, BizOrderOperateTypeEnum.CANCEL)) {
            for (PmOutsourcingOrder order : outsourcingOrderBases) {
                materialOrderCancelService.register(order.getOrderId(),
                        BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), operateName);
            }
            return;
        }
        // 2.入库单
        Set<Long> allSubBillIds = outsourcingOrderBases.stream().map(PmOutsourcingOrder::getOrderId).collect(Collectors.toSet());
        // 2.入库单
        Map<Long, List<Long>> entryReverseSagaIdMap = Map.of();
        if (operateTypeEnum.isClose()) {
            // 关闭
            pmOutsourcingEntryCancelService.sourceCloseOrderCancel(allSubBillIds, operateTypeEnum);
            // 委外发料单
            pmOutsourcingIssueCancelService.sourceCloseOrderCancel(allSubBillIds, operateName);
            // 退料入库单
            pmProductionReturnCancelService.sourceCloseOrderCancel(allSubBillIds, operateTypeEnum);
        } else {
            // 撤回等原入口保留原有处理，整链编排仅接管作废。
            entryReverseSagaIdMap = pmOutsourcingEntryCancelService.doCancelOrder(allSubBillIds, operateTypeEnum, waitForSagaIds);
            // 委外发料单
            pmOutsourcingIssueCancelService.doCancelOrder(allSubBillIds, operateName);
            // 退料入库单
            pmProductionReturnCancelService.doCancelOrder(allSubBillIds, waitForSagaIds);
        }

        // 下游出库、拣货逆向完成后，取消剩余分配并释放占用。
        for (PmOutsourcingOrder outsourcingOrderBase : outsourcingOrderBases) {
            // 作废事务内登记取消分配/释放占用 Saga（动作 6 -> 动作 1），提交后再派发 WMS
            outsourcingInventoryReverseService.registerCancelAllocationAndRelease(outsourcingOrderBase);
            // 作废、关闭事务内登记未实存在途关闭 Saga（动作 13），提交后派发；按本单自己的入库冲销判断是否延后
            closeOutsourcingTransit(outsourcingOrderBase,
                    entryReverseSagaIdMap.getOrDefault(outsourcingOrderBase.getOrderId(), List.of()));
        }

        LambdaUpdateWrapper<PmOutsourcingOrder> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingOrder>()
                .set(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(PmOutsourcingOrder::getOrderId, outsourcingOrderIds)
                .eq(PmOutsourcingOrder::getSource, 1);
        if (operateTypeEnum.isClose()) {
            updateWrapper.ne(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        update(updateWrapper);
    }

    /**
     * 委外订单逆向事务内登记未实存在途关闭 Saga（动作 13）。
     *
     * <p>本事务已登记委外入库冲销时不在此关闭：冲销动作 4 会把已收货数量退回在途，抢跑关闭
     * 会让 WMS 不再生成退回在途（动作 11）流水，且固化的关闭范围盖不住退回部分；改由冲销收尾
     * {@code closeVoidedOutsourcingTransit} 按退回后的实况补登。</p>
     *
     * @param order 委外订单
     * @param entryReverseSagaIds 本委外订单登记的入库冲销 Saga ID 集合；非空表示关闭交由冲销收尾补登
     */
    private void closeOutsourcingTransit(PmOutsourcingOrder order, Collection<Long> entryReverseSagaIds) {
        if (CollUtil.isNotEmpty(entryReverseSagaIds)) {
            log.info("委外订单逆向已登记入库冲销，未实存在途关闭延后至冲销收尾按实况补登，billCode={}，"
                    + "reverseSagaIds={}", order.getBillCode(), entryReverseSagaIds);
            return;
        }
        TransitBillInfoDto bill = new TransitBillInfoDto();
        bill.setTransitBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        bill.setTransitBillId(order.getOrderId());
        bill.setTransitBillCode(order.getBillCode());
        bill.setTransitBillCreatorId(order.getPreparedBy());
        orderTransitCloseSagaService.registerTransitClose(List.of(bill), order.getOrgId(),
                BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), order.getOrderId(),
                "ERP-OB-TRANSIT-CLOSE-");
    }


    /**
     * 供货计划单-撤回-获取下游生产任务单制单人
     *
     * @param outsourcingOrderBases 生产任务单
     * @return #{@return BizOrderCreatorVO}
     */
    public List<BizOrderCreatorVO> getOrderCreatorBySupplyPlan(List<PmOutsourcingOrder> outsourcingOrderBases) {
        if (CollUtil.isEmpty(outsourcingOrderBases)) {
            return new ArrayList<>();
        }
        return outsourcingOrderBases.stream().filter(v -> !CommonConstants.SYSTEM_BY.equals(v.getPreparedBy())).map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getOrderId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).toList();
    }


    /**
     * 校验供货计划单发起的撤回
     *
     * @param supplyPlanId 供货计划单id
     */
    public void doCheckRevokeBySupplyPlan(Long supplyPlanId) {
        // 校验订单是否可撤回
        List<PmOutsourcingOrder> outsourcingOrderBases = list(new LambdaQueryWrapper<PmOutsourcingOrder>()
                .in(PmOutsourcingOrder::getSourceOrderId, supplyPlanId)
                .eq(PmOutsourcingOrder::getSource, 1));

        if (CollUtil.isEmpty(outsourcingOrderBases)) {
            return;
        }
        // 校验单据状态
        for (PmOutsourcingOrder orderBase : outsourcingOrderBases) {
            if (Arrays.asList(PcsFlowStateEnum.EMPTY.getCode(), PcsFlowStateEnum.AGREED.getCode()).contains(orderBase.getFlowStatus())) {
                log.error("the pm_outsourcing_order is not un_completed can't revoke! orderStatus = {} flowStatus = {}", orderBase.getBillStatus(), orderBase.getFlowStatus());
                throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_APPROVED_ORDER_FORBID_REVOKE);
            }
        }
    }

    /**
     * 撤回
     * 需要对委外订单关联数据物理删除数据
     *
     * @param orderIdList         委外订单id集合
     * @param messageBillRespList 消息响应列表
     */
    public void doRevokeBySupplyPlan(List<Long> orderIdList, List<MessageBillResp> messageBillRespList) {
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }
        List<PmOutsourcingOrder> pmOutsourcingOrders = listByIds(orderIdList);
        // 未实存在途关闭：供货计划撤回将物理删除订单，删除前登记在途关闭 Saga（动作 13）
        pmOutsourcingOrders.forEach(order -> closeOutsourcingTransit(order, List.of()));
        // 待审核的 取消审核
        List<Long> pendingIds = pmOutsourcingOrders.stream()
                .filter(item -> Objects.equals(item.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(PmOutsourcingOrder::getOrderId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            for (Long pendingId : pendingIds) {
                BaseResult<Object> cancelResult = pmOutsourcingOrderProcessService.cancel(pendingId);
                if (!cancelResult.isSuccess()) {
                    throw new ServiceException(cancelResult.errorCode());
                }
            }
        }
        // 订单溯源下游顶级单据进行父节点调整
        wmsOrderTraceService.updateChildTraceParentId(orderIdList);
        // 删除溯源信息
        wmsOrderTraceService.delete(orderIdList);
        // 删除备注信息
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(orderIdList, BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        // 删除运输方案信息
        bizOrderTransPlanService.deleteByBillIds(orderIdList);
        // 删除附件信息
        sysFileService.deleteFileByObjIds(orderIdList);
        // 删除付款方式
        bizOrderDefinitionService.deleteByBillIds(orderIdList);
        // 付款信息
        pmOutsourcingOrderPaymentService.deleteByOrderIds(orderIdList);
        // 删除交易信息
        pmOutsourcingOrderTradeService.deleteByOrderIds(orderIdList);
        // 删除费用信息
        bizCostService.deleteByBillIds(orderIdList);
        // 删除物流信息
        pmOutsourcingOrderLogisticsService.deleteByOrderIds(orderIdList);
        // 删除财务信息
        pmOutsourcingOrderFinanceService.deleteByOrderIds(orderIdList);
        // 删除物料信息
        pmOutsourcingOrderMaterialService.deleteByOrderIds(orderIdList);
        // 删除产品信息
        pmOutsourcingOrderProductService.deleteByOrderIds(orderIdList);
        // 删除委外订单信息
        baseMapper.deleteByOrderIds(orderIdList);
        // 增加删除的消息提醒
        pmOutsourcingOrders.forEach(outsourcing ->
                messageBillRespList.add(new MessageBillResp(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), outsourcing.getPreparedBy(), outsourcing.getBillCode()))
        );
    }

}
