package com.huake.erp.business.service.cancel;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import com.huake.erp.business.entity.BizPurchaseOrderLogistics;
import com.huake.erp.business.entity.BizPurchaseOrderPayment;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderTrade;
import com.huake.erp.business.entity.cancel.BizOrderCancelFlow;
import com.huake.erp.business.entity.cancel.BizOrderCancelFlowRel;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.enums.BizOrderRequestStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.BizPurchaseOrderFinanceService;
import com.huake.erp.business.service.BizPurchaseOrderLogisticsService;
import com.huake.erp.business.service.BizPurchaseOrderPaymentService;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.BizPurchaseOrderTradeService;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.service.wms.common.OrderTransitCloseSagaService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.business.vo.resp.MessageBillResp;
import com.huake.erp.common.annotation.RevokeHandler;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.service.FmsPaymentApplyBillService;
import com.huake.erp.fms.service.cancel.FmsInputInvoiceCancelService;
import com.huake.erp.fms.service.cancel.FmsInvoiceNotificationCancelService;
import com.huake.erp.fms.service.cancel.FmsPaymentApplyBillCancelService;
import com.huake.erp.fms.service.change.FmsInputInvoiceChangeService;
import com.huake.erp.fms.service.change.FmsInvoiceNotificationChangeService;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.cancel.WmsEntryCancelService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 采购订单逆向服务类
 *
 * @author heyangyang
 * @since 2024-11-08
 */
@Service("bizPurchaseOrderCancelService")
@Slf4j
@RevokeHandler(billType = BizSourceBillTypeEnum.PURCHASE_ORDER)
public class BizPurchaseOrderCancelService extends ServiceImpl<BizPurchaseOrderBaseMapper, BizPurchaseOrderBase>
        implements IOrderRevokeService {

    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    @Resource
    private BizPurchaseOrderFinanceService purchaseOrderFinanceService;
    @Resource
    private BizPurchaseOrderLogisticsService purchaseOrderLogisticsService;
    @Resource
    private BizPurchaseOrderPaymentService purchaseOrderPaymentService;
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private BizPurchaseOrderTradeService purchaseOrderTradeService;
    @Resource
    private BizCostService costService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private BizFactoryInvoiceOrderCancelService factoryInvoiceOrderCancelService;
    @Resource
    private WmsEntryCancelService entryCancelService;
    @Resource
    private WmsEntryBaseService entryBaseService;
    @Resource
    private FmsPaymentApplyBillCancelService paymentApplyBillCancelService;
    @Resource
    private FmsPaymentApplyBillService paymentApplyBillService;
    @Resource
    private FmsInvoiceNotificationCancelService invoiceNotificationCancelService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private FmsInputInvoiceCancelService inputInvoiceCancelService;
    @Resource
    private BizOrderTransPlanService orderTransPlanService;
    @Resource
    private BizInventoryReminderOrderCancelService bizInventoryReminderOrderCancelService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private BizProductSkuSnapshotService productSkuSnapshotService;
    @Resource
    private BizPurchaseOrderProductService bizPurchaseOrderProductService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private OrderTransitCloseSagaService orderTransitCloseSagaService;
    @Resource
    private BizPurchaseOrderTradeService bizPurchaseOrderTradeService;
    @Resource
    private BizPurchaseOrderFinanceService bizPurchaseOrderFinanceService;
    @Resource
    private BizPurchaseOrderPaymentService bizPurchaseOrderPaymentService;
    @Resource
    private BizPurchaseOrderLogisticsService bizPurchaseOrderLogisticsService;
    @Resource
    private FmsInputInvoiceChangeService fmsInputInvoiceChangeService;
    @Resource
    private FmsInvoiceNotificationChangeService fmsInvoiceNotificationChangeService;


    /**
     * 校验采购订单据是否可作废
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#sourceOrderId")
    public BaseResult<BizOrderCancelFlow> checkOrderCancel(Long sourceOrderId, Integer sourceOrderType) {
        // 校验订单是否可作废
        BizPurchaseOrderBase purchaseBase = purchaseOrderService.checkAndGetOrder(sourceOrderId);
        // 基础校验
        BaseResult<BizOrderCancelFlow> baseResult = baseCheck(Collections.singletonList(purchaseBase));
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }

        // 是否存在售后服务单
        if (getHasAfterSale(Collections.singletonList(sourceOrderId), sourceOrderType)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_PURCHASE_RETURN_ORDER);
        }

        List<BizOrderCancelFlowRel> flowRels = new ArrayList<>();
        // 校验是否是母单
        // 如果是母单则校验子单是否有销售订单生成的采购
        // 如果有则合并的母单不允许作废
        Set<Long> masterAndSubIds = new HashSet<>();
        masterAndSubIds.add(purchaseBase.getOrderId());
        if (BizSourceBillTypeEnum.MERGE.getValue().equals(purchaseBase.getSaleOrderType())) {
            // 查询全部子单信息
            List<BizPurchaseOrderBase> allSubBill =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .eq(BizPurchaseOrderBase::getMasterOrderId, purchaseBase.getOrderId()));
            // 判断子单类型
            List<BizPurchaseOrderBase> saleGenerate = allSubBill.stream()
                    .filter(i -> BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(i.getSaleOrderType())
                            || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(i.getSaleOrderType())).toList();
            if (!saleGenerate.isEmpty()) {
                throw new ServiceException(BusinessCenterErrorCode.E39440);
            }
            // 将子单信息添加到作废记录中
            allSubBill.forEach(i -> {
                BizOrderCancelFlowRel cancelFlowRel = new BizOrderCancelFlowRel();
                cancelFlowRel.setIsMasterOrder(false);
                cancelFlowRel.setSourceOrderId(i.getOrderId());
                cancelFlowRel.setSourceOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
                cancelFlowRel.setSourceOrderCode(i.getOrderCode());
                cancelFlowRel.setSourceOrderStatus(i.getOrderStatus());
                flowRels.add(cancelFlowRel);
                masterAndSubIds.add(i.getOrderId());
            });
        } else {
            if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(purchaseBase.getSaleOrderType())
                    || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(purchaseBase.getSaleOrderType())) {
                throw new ServiceException(BusinessCenterErrorCode.E39440);
            }
        }
        checkDownOrders(masterAndSubIds, BizOrderOperateTypeEnum.CANCEL);
        // 如果可作废 生成作废记录
        BizOrderCancelFlowRel cancelFlowRel = new BizOrderCancelFlowRel();
        cancelFlowRel.setIsMasterOrder(true);
        cancelFlowRel.setSourceOrderId(sourceOrderId);
        cancelFlowRel.setSourceOrderType(sourceOrderType);
        cancelFlowRel.setSourceOrderCode(purchaseBase.getOrderCode());
        cancelFlowRel.setSourceOrderStatus(purchaseBase.getOrderStatus());
        flowRels.add(cancelFlowRel);
        BizOrderCancelFlow cancelFlow = new BizOrderCancelFlow();
        cancelFlow.setFlowRels(flowRels);
        return BaseResult.ofSuccess(cancelFlow);
    }


    private BaseResult<BizOrderCancelFlow> baseCheck(List<BizPurchaseOrderBase> purchaseBases) {
        for (BizPurchaseOrderBase e : purchaseBases) {
            if (CommonConstants.SYSTEM_BY.equals(e.getPreparedBy())) {
                continue;
            }
            Integer orderStatus = e.getOrderStatus();
            // 已作废或者作废中单据不允许进行作废
            if (BizOrderStatusEnum.CANCELLED.getValue().equals(orderStatus)) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCELLED);
            }
            // 已关闭的不能作废
            if (BizOrderStatusEnum.CLOSED.getValue().equals(orderStatus)) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CLOSED);
            }
            // 作废中、关闭中、变更中不能作废
            if (BizOrderStatusEnum.TO_CANCEL.getValue().equals(orderStatus) ||
                    BizOrderStatusEnum.TO_CLOSE.getValue().equals(orderStatus) ||
                    BizOrderStatusEnum.CHANGE_ING.getValue().equals(orderStatus)) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_DOWNSTREAM_DOCUMENT_ERROR);
            }
            // 如果是冻结状态也不能发起作废
            if (Boolean.TRUE.equals(e.getOrderFreezeStatus())) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_FLOW_FREEZE);
            }
            // 校验是否开启审批流且在审批中
            if (Objects.nonNull(e.getInstanceId()) && !CommonConstants.ZERO_LONG.equals(e.getInstanceId())
                    && ObjectUtil.equals(e.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_APPROVAL_PROGRESS);
            }
        }
        return null;
    }


    /**
     * 校验源单据是否存在售后单 (采购|生产退货单)
     *
     * @param sourceOrderIds  单据ID
     * @param sourceOrderType 单据类型
     * @return #{@link BizOrderCancelFlow} 作废单据信息
     */
    public boolean getHasAfterSale(List<Long> sourceOrderIds, Integer sourceOrderType) {
        // 判断是否存在售后服务单(退款申请单、售后服务单、销售退货单、采购|生产退货单)
        long count = afterSalesOrderService.getAfterSaleOrderCount(sourceOrderIds, sourceOrderType, false);
        return count > 0;
    }


    /**
     * 作废-获取下游单据制单人
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     * @return 下游单据制单人
     */
    public List<BizOrderCreatorVO> getOrderCreatorByCancel(Long sourceOrderId, Integer sourceOrderType) {
        // 判断源单类型
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrderType)) {
            BizPurchaseOrderBase purchaseBase = purchaseOrderService.getById(sourceOrderId);
            if (Objects.isNull(purchaseBase)) {
                log.error("bizPurchaseOrderCancelService.getOrderCreatorByCancel purchaseBase is empty");
                return new ArrayList<>();
            }
            // 判断是否是母单
            List<BizOrderCreatorVO> orderCreatorVOS = new LinkedList<>();
            // 判断是否是母单
            Set<Long> allSubBillIds = getMergePurchaseIds(purchaseBase);
            getDownstreamDataByCancel(allSubBillIds, orderCreatorVOS);
            return orderCreatorVOS;
        } else {
            // 根据供货计划单id查询对应采购订单
            List<BizPurchaseOrderBase> purchaseBases = purchaseOrderService.getPurchaseOrderBySourceOrderId(sourceOrderId);
            if (CollUtil.isEmpty(purchaseBases)) {
                return new ArrayList<>();
            }
            List<Long> purchaseBaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
            Set<Long> allSubBillIds = new HashSet<>(purchaseBaseIds);
            // 校验是否是合并后的子单
            List<BizPurchaseOrderBase> subBills = purchaseBases.stream().filter(BizPurchaseOrderBase::getSubBill).toList();
            List<BizOrderCreatorVO> orderCreatorVos = new LinkedList<>();
            if (CollUtil.isNotEmpty(subBills)) {
                // 合并过后的子单
                List<Long> masterIds = subBills.stream().map(BizPurchaseOrderBase::getMasterOrderId).distinct().toList();
                // 查询全部子单信息
                List<BizPurchaseOrderBase> allSubBill =
                        purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                                .in(BizPurchaseOrderBase::getMasterOrderId, masterIds));
                allSubBill.forEach(i -> buildOrderCreatorVo(i, orderCreatorVos, allSubBillIds));
            }
            // 未合并的单据
            purchaseBases.forEach(i -> buildOrderCreatorVo(i, orderCreatorVos, allSubBillIds));
            List<BizOrderCreatorVO> collect = new ArrayList<>(orderCreatorVos.stream()
                    .collect(Collectors.toMap(BizOrderCreatorVO::getOrderId,
                            p -> p, (p1, p2) -> p1))
                    .values());
            getDownstreamDataByCancel(allSubBillIds, collect);
            return collect;
        }
    }

    /**
     * 销售发起关闭-获取下游单据制单人
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     * @return 下游单据制单人
     */
    public List<BizOrderCreatorVO> getOrderCreatorByCloseSupply(Long sourceOrderId, Integer sourceOrderType) {
        // 根据供货计划单id查询对应采购订单
        List<BizPurchaseOrderBase> purchaseBases = purchaseOrderService.getPurchaseOrderBySourceOrderId(sourceOrderId);
        if (CollUtil.isEmpty(purchaseBases)) {
            return new ArrayList<>();
        }
        List<Long> purchaseBaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        Set<Long> allSubBillIds = new HashSet<>(purchaseBaseIds);
        // 校验是否是合并后的子单
        List<BizPurchaseOrderBase> subBills = purchaseBases.stream().filter(BizPurchaseOrderBase::getSubBill).toList();
        List<BizOrderCreatorVO> orderCreatorVos = new LinkedList<>();
        if (CollUtil.isNotEmpty(subBills)) {
            // 合并过后的子单
            List<Long> masterIds = subBills.stream().map(BizPurchaseOrderBase::getMasterOrderId).distinct().toList();
            // 查询全部子单信息
            List<BizPurchaseOrderBase> allSubBill =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .in(BizPurchaseOrderBase::getMasterOrderId, masterIds));
            allSubBill.forEach(i -> buildOrderCreatorVo(i, orderCreatorVos, allSubBillIds));
        }
        // 未合并的单据
        purchaseBases.forEach(i -> buildOrderCreatorVo(i, orderCreatorVos, allSubBillIds));
        List<BizOrderCreatorVO> collect = new ArrayList<>(orderCreatorVos.stream()
                .collect(Collectors.toMap(BizOrderCreatorVO::getOrderId,
                        p -> p, (p1, p2) -> p1))
                .values());
        getDownstreamDataByClose(allSubBillIds, collect);
        return collect;
    }

    /**
     * 采购发起关闭-获取下游单据制单人
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     * @return 下游单据制单人
     */
    public List<BizOrderCreatorVO> getOrderCreatorByClose(Long sourceOrderId, Integer sourceOrderType) {
        // 判断源单类型
        BizPurchaseOrderBase purchaseBase = purchaseOrderService.getById(sourceOrderId);
        if (Objects.isNull(purchaseBase)) {
            log.error("bizPurchaseOrderCancelService.getOrderCreatorByClose purchaseBase is empty");
            return new ArrayList<>();
        }
        List<BizOrderCreatorVO> orderCreatorVos = new LinkedList<>();
        // 判断是否是母单
        Set<Long> allSubBillIds = getMergePurchaseIds(purchaseBase);
        getDownstreamDataByClose(allSubBillIds, orderCreatorVos);
        // 关闭时需要给上级主管发送审批待办，需要给上级主管发送审批待办，待上级审批后才冻结下游订单
        SecurityUserInfo user = SecurityUtil.getUser();
        SysUser sysUser = sysUserQueryService.selectUserImmediateLimitGeneralManager(user.getUserId(), purchaseBase.getOrgId());
        if (Objects.nonNull(sysUser)) {
            BizOrderCreatorVO creatorVO = new BizOrderCreatorVO();
            creatorVO.setCreateBy(sysUser.getUserId());
            creatorVO.setCreateName(sysUser.getRealName());
            creatorVO.setIsSuperiors(true);
            orderCreatorVos.add(creatorVO);
        }
        return orderCreatorVos;
    }

    private void getDownstreamDataByClose(Set<Long> allSubBillIds, List<BizOrderCreatorVO> orderCreatorVOS) {
        // 1.付款申请单
        List<BizOrderCreatorVO> paymentApplyCreators = paymentApplyBillCancelService.getOrderCreatorList(allSubBillIds, true);
        orderCreatorVOS.addAll(paymentApplyCreators);
        // 2.入库单
        List<BizOrderCreatorVO> entryCreators = entryCancelService.getCloseSourceOrderCreatorList(allSubBillIds);
        orderCreatorVOS.addAll(entryCreators);
        // 3、工厂发货单
        List<BizOrderCreatorVO> receiptNoticeCreators = factoryInvoiceOrderCancelService.getCloseOrderCreatorList(allSubBillIds);
        orderCreatorVOS.addAll(receiptNoticeCreators);
    }

    private void getDownstreamDataByCancel(Set<Long> allSubBillIds, List<BizOrderCreatorVO> orderCreatorVOS) {
        // 1.付款申请单
        List<BizOrderCreatorVO> paymentApplyCreators = paymentApplyBillCancelService.getOrderCreatorList(allSubBillIds, false);
        orderCreatorVOS.addAll(paymentApplyCreators);
        // 2.入库单
        List<BizOrderCreatorVO> entryCreators = entryCancelService.getOrderCreatorList(allSubBillIds, false);
        orderCreatorVOS.addAll(entryCreators);
    }

    private static void buildOrderCreatorVo(BizPurchaseOrderBase purchaseBase,
                                            List<BizOrderCreatorVO> orderCreatorVOS,
                                            Set<Long> allSubBillIds) {
        allSubBillIds.add(purchaseBase.getOrderId());
        BizOrderCreatorVO creatorVO = new BizOrderCreatorVO();
        creatorVO.setOrderId(purchaseBase.getOrderId());
        creatorVO.setOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        creatorVO.setOrderCode(purchaseBase.getOrderCode());
        creatorVO.setCreateBy(purchaseBase.getPreparedBy());
        creatorVO.setCreateName(purchaseBase.getPreparedName());
        orderCreatorVOS.add(creatorVO);
    }

    /**
     * 作废订单并冻结下游订单
     *
     * @param sourceOrderId   订单id
     * @param sourceOrderType 单据类型
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.TO_CANCEL, ids = "#sourceOrderId")
    public void toCancelOrderAndFreezeBackwardOrder(Long sourceOrderId, Integer sourceOrderType) {
        log.info("purchaseBase toCancelOrderAndFreezeBackwardOrder sourceOrderId = {}, sourceOrderType = {} ", sourceOrderId, sourceOrderType);
        BizPurchaseOrderBase purchaseBase = purchaseOrderService.checkAndGetOrder(sourceOrderId);
        // 判断是否是母单
        Set<Long> masterAndSubIds = new HashSet<>();
        masterAndSubIds.add(purchaseBase.getOrderId());
        if (BizSourceBillTypeEnum.MERGE.getValue().equals(purchaseBase.getSaleOrderType())) {
            // 查询全部子单信息
            List<BizPurchaseOrderBase> allSubBill =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .eq(BizPurchaseOrderBase::getMasterOrderId, purchaseBase.getOrderId()));
            List<Long> allSubBillIds = allSubBill.stream().map(BizPurchaseOrderBase::getOrderId).toList();
            masterAndSubIds.addAll(allSubBillIds);
            if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(purchaseBase.getOrderStatus())) {
                // 未完成直接作废，更新单据状态为已作废
                purchaseOrderService.updateOrdersStatus(masterAndSubIds, BizOrderStatusEnum.CANCELLED.getValue(), BizOrderOperateTypeEnum.CANCEL);
                // 审批中的单据取消审批
                if (PcsFlowStateEnum.PENDING.getCode().equals(purchaseBase.getFlowState())) {
                    processOperation.cancel(purchaseBase.getOrderId());
                }
            } else {
                // 不是未完成更新状态为作废中并调用下游冻结方法
                purchaseOrderService.updateOrdersStatus(masterAndSubIds, BizOrderStatusEnum.TO_CANCEL.getValue(), BizOrderOperateTypeEnum.CANCEL);
                // 冻结下游单据
                freezeDownstreamOrder(masterAndSubIds);
            }
            return;
        }

        // 校验源单是否未完成 未完成的单据可以直接作废
        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(purchaseBase.getOrderStatus())) {
            purchaseOrderService.updateOrdersStatus(masterAndSubIds, BizOrderStatusEnum.CANCELLED.getValue(), BizOrderOperateTypeEnum.CANCEL);
            // 审批中的单据取消审批
            if (PcsFlowStateEnum.PENDING.getCode().equals(purchaseBase.getFlowState())) {
                processOperation.cancel(purchaseBase.getOrderId());
            }
            return;
        }

        // 不是未完成单据，更新状态为作废中并冻结下游单据
        purchaseOrderService.updateOrdersStatus(masterAndSubIds, BizOrderStatusEnum.TO_CANCEL.getValue(), BizOrderOperateTypeEnum.CANCEL);
        // 冻结下游单据
        freezeDownstreamOrder(masterAndSubIds);
    }


    /**
     * 源单关闭中-冻结下游订单
     *
     * @param sourceOrderId   订单id
     * @param sourceOrderType 单据类型
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.TO_CLOSE, ids = "#sourceOrderId")
    public void toCloseOrderAndFreezeBackwardOrder(Long sourceOrderId, Integer sourceOrderType) {
        log.info("purchaseBase closeOrderAndFreezeBackwardOrder sourceOrderId = {}, sourceOrderType = {} ", sourceOrderId, sourceOrderType);
        BizPurchaseOrderBase purchaseBase = purchaseOrderService.checkAndGetOrder(sourceOrderId);
        // 获取母单及子单
        Set<Long> masterAndSubIds = getMergePurchaseIds(purchaseBase);
        // 不是未完成单据，更新状态为作废中并冻结下游单据
        purchaseOrderService.updateOrdersStatus(masterAndSubIds, BizOrderStatusEnum.TO_CLOSE.getValue(), BizOrderOperateTypeEnum.CLOSED);
        // 冻结下游单据
        freezeDownstreamOrder(masterAndSubIds);
    }

    private void freezeDownstreamOrder(Set<Long> masterAndSubIds) {
        // 1.付款申请单
        paymentApplyBillCancelService.freezeOrderWithBackward(masterAndSubIds);
        // 2.入库单
        entryCancelService.freezeOrderWithBackward(masterAndSubIds);
        // 3.开票通知单
        invoiceNotificationCancelService.freezeOrder(masterAndSubIds);
        // 4.工厂发货单
        factoryInvoiceOrderCancelService.freezeOrder(masterAndSubIds);
        // 5、入库提醒单
        bizInventoryReminderOrderCancelService.freezeOrder(masterAndSubIds);
        // 6.进项发票
        inputInvoiceCancelService.freezeOrder(masterAndSubIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
    }

    private void unFreezeDownstreamOrder(Set<Long> masterAndSubIds) {
        // 1.付款申请单
        paymentApplyBillCancelService.unFreezeOrderWithBackward(masterAndSubIds);
        // 2.入库单
        entryCancelService.unFreezeOrderWithBackward(masterAndSubIds);
        // 3.开票通知单
        invoiceNotificationCancelService.updateInvoiceNotificationCancelFreeze(masterAndSubIds);
        // 4.工厂发货单
        factoryInvoiceOrderCancelService.unFreezeOrder(masterAndSubIds);
        // 5、入库提醒单
        bizInventoryReminderOrderCancelService.unFreezeOrder(masterAndSubIds);
        // 6.进项发票
        inputInvoiceCancelService.unFreezeOrder(masterAndSubIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
    }

    /**
     * 冻结采购订单并冻结对应下游订单
     *
     * @param sourceOrderId 供货计划单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Long sourceOrderId) {
        log.info("purchaseBase freezeOrderWithBackward sourceOrderId = {}", sourceOrderId);
        // 根据供货计划单查询对应采购订单
        List<BizPurchaseOrderBase> purchaseBases = purchaseOrderService.getPurchaseOrderBySourceOrderId(sourceOrderId);
        if (CollUtil.isEmpty(purchaseBases)) {
            return;
        }
        // 判断是否被合并,如果被合并则获取母单信息
        List<Long> purchaseBaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        Set<Long> masterAndSubIds = new HashSet<>(purchaseBaseIds);
        List<BizPurchaseOrderBase> subBills = purchaseBases.stream().filter(BizPurchaseOrderBase::getSubBill).toList();
        if (CollUtil.isNotEmpty(subBills)) {
            // 获取所有被合并的子单
            setAllIdsAndAllSubObj(masterAndSubIds, subBills);
            // 冻结母单与子单
            purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                    .set(BizPurchaseOrderBase::getOrderFreezeStatus, Boolean.TRUE)
                    .in(BizPurchaseOrderBase::getOrderId, masterAndSubIds));
            // 调用下游冻结方法
            freezeDownstreamOrder(masterAndSubIds);
            return;
        }

        // 冻结子单并调用下游冻结方法
        purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(BizPurchaseOrderBase::getOrderId, masterAndSubIds));
        // 调用下游冻结方法
        freezeDownstreamOrder(masterAndSubIds);
    }

    private void setAllIdsAndAllSubObj(Set<Long> masterAndSubIds, List<BizPurchaseOrderBase> subBills) {
        List<Long> masterIds = subBills.stream().map(BizPurchaseOrderBase::getMasterOrderId).toList();
        masterAndSubIds.addAll(masterIds);
        List<BizPurchaseOrderBase> allSubBill =
                purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                        .in(BizPurchaseOrderBase::getMasterOrderId, masterIds));
        List<Long> allSubBillIds = allSubBill.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        masterAndSubIds.addAll(allSubBillIds);
    }

    /**
     * 取消作废源订单并解冻下游订单
     *
     * @param cancelFlowRelList 单据ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void revertOrderAndUnFreezeBackwardOrder(Set<Long> sourceOrderIds, List<BizOrderCancelFlowRel> cancelFlowRelList) {
        log.info("purchaseBase revertOrderAndUnFreezeBackwardOrder cancelFlowRelList = {}", cancelFlowRelList.toString());
        if (CollUtil.isEmpty(cancelFlowRelList)) {
            return;
        }
        List<Integer> orderStatuses = cancelFlowRelList.stream().map(BizOrderCancelFlowRel::getSourceOrderStatus).toList();
        if (orderStatuses.contains(BizOrderStatusEnum.CANCELLED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.E39441);
        }
        // 还原单据作废前的单据状态
        purchaseOrderService.getBaseMapper().updateBatchStatus(cancelFlowRelList);
        unFreezeOrder(sourceOrderIds);
    }

    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.REJECT_CANCEL, ids = "#sourceOrderIds")
    public void rejectCancelOrder(Set<Long> sourceOrderIds, List<BizOrderCancelFlowRel> cancelFlowRelList) {
        revertOrderAndUnFreezeBackwardOrder(sourceOrderIds, cancelFlowRelList);
    }

    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.REJECT_CLOSE, ids = "#sourceOrderIds")
    public void rejectCloseOrder(Set<Long> sourceOrderIds, List<BizOrderCancelFlowRel> cancelFlowRelList) {
        revertOrderAndUnFreezeBackwardOrder(sourceOrderIds, cancelFlowRelList);
    }

    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.REVOKE_CANCEL, ids = "#sourceOrderIds")
    public void revokeCancelOrder(Set<Long> sourceOrderIds, List<BizOrderCancelFlowRel> cancelFlowRelList) {
        revertOrderAndUnFreezeBackwardOrder(sourceOrderIds, cancelFlowRelList);
    }

    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.REVOKE_CLOSE, ids = "#sourceOrderIds")
    public void revokeCloseOrder(Set<Long> sourceOrderIds, List<BizOrderCancelFlowRel> cancelFlowRelList) {
        revertOrderAndUnFreezeBackwardOrder(sourceOrderIds, cancelFlowRelList);
    }

    /**
     * 取消冻结采购订单并解冻对应下游订单
     *
     * @param sourceOrderIds 源单据id
     */
    public void unFreezeOrder(Set<Long> sourceOrderIds) {
        // 批量取消冻结状态
        LambdaUpdateWrapper<BizPurchaseOrderBase> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(BizPurchaseOrderBase::getOrderFreezeStatus, Boolean.FALSE);
        wrapper.in(BizPurchaseOrderBase::getOrderId, sourceOrderIds);
        purchaseOrderService.update(wrapper);
        // 调用下游解冻方法
        unFreezeDownstreamOrder(sourceOrderIds);
    }

    /**
     * 取消作废源订单并解冻下游订单（上游调用）
     *
     * @param sourceOrderIds 单据ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> sourceOrderIds) {
        log.info("purchaseBase unFreezeOrderWithBackward sourceOrderIds = {}", sourceOrderIds);
        LambdaQueryWrapper<BizPurchaseOrderBase> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BizPurchaseOrderBase::getSourceOrderId, sourceOrderIds);
        List<BizPurchaseOrderBase> purchaseBases = purchaseOrderService.list(wrapper);
        if (CollUtil.isEmpty(purchaseBases)) {
            return;
        }
        List<Long> purchaseBaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        Set<Long> masterAndSubIds = new HashSet<>(purchaseBaseIds);
        List<BizPurchaseOrderBase> subBills = purchaseBases.stream().filter(BizPurchaseOrderBase::getSubBill).toList();
        if (CollUtil.isNotEmpty(subBills)) {
            setAllIdsAndAllSubObj(masterAndSubIds, subBills);
        }
        // 取消冻结
        purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(BizPurchaseOrderBase::getOrderId, masterAndSubIds));
        // 调用下游解冻方法
        unFreezeDownstreamOrder(masterAndSubIds);
    }

    private void purchaseFileRelatedHandle(Set<Long> needRegenerateSubBillIds, Map<Long, Long> idMaps) {
        List<SysFileRelated> purchaseFiles = sysFileRelatedService.list(new LambdaQueryWrapper<SysFileRelated>()
                .in(SysFileRelated::getObjId, needRegenerateSubBillIds));
        purchaseFiles.forEach(i -> {
            Long newPurchaseId = idMaps.get(i.getObjId());
            if (Objects.isNull(newPurchaseId)) {
                log.error(">>> 作废订单生成新采购订单时获取关联附件异常，原采购订单id：{}, 附件id：{}", i.getObjId(), i.getRelatedId());
                throw new ServiceException(BusinessCenterErrorCode.E39442);
            }
            i.setRelatedId(null);
            i.setObjId(newPurchaseId);
        });
        sysFileRelatedService.saveBatch(purchaseFiles);
    }

    private void purchaseCostHandle(Set<Long> needRegenerateSubBillIds, Map<Long, Long> idMaps) {
        List<BizCost> purchaseCost = costService.list(new LambdaQueryWrapper<BizCost>()
                .in(BizCost::getBillId, needRegenerateSubBillIds));
        purchaseCost.forEach(i -> {
            Long newPurchaseId = idMaps.get(i.getBillId());
            if (Objects.isNull(newPurchaseId)) {
                log.error(">>> 作废订单生成新采购订单时获取关联费用信息异常，原采购订单id：{}, 费用信息id：{}", i.getBillId(), i.getId());
                throw new ServiceException(BusinessCenterErrorCode.E39443);
            }
            i.setId(null);
            i.setBillId(newPurchaseId);
        });
        costService.saveBatch(purchaseCost);
    }

    private void purchaseTradeHandle(Set<Long> needRegenerateSubBillIds, Map<Long, Long> idMaps) {
        List<BizPurchaseOrderTrade> purchaseTrades =
                purchaseOrderTradeService.list(new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                        .in(BizPurchaseOrderTrade::getPurchaseId, needRegenerateSubBillIds));
        purchaseTrades.forEach(i -> {
            Long newPurchaseId = idMaps.get(i.getPurchaseId());
            if (Objects.isNull(newPurchaseId)) {
                log.error(">>> 作废订单生成新采购订单时获取关联交易信息异常，原采购订单id：{}, 交易信息id：{}", i.getPurchaseId(), i.getId());
                throw new ServiceException(BusinessCenterErrorCode.E39444);
            }
            i.setId(null);
            i.setPurchaseId(newPurchaseId);
        });
        purchaseOrderTradeService.saveBatch(purchaseTrades);
    }

    private void purchaseProductHandle(Set<Long> needRegenerateSubBillIds, Map<Long, Long> idMaps) {
        List<BizPurchaseOrderProduct> purchaseProducts = purchaseOrderProductService.findProductByOrderIds(Lists.newArrayList(needRegenerateSubBillIds));
        purchaseProducts.forEach(i -> {
            Long newPurchaseId = idMaps.get(i.getPurchaseId());
            if (Objects.isNull(newPurchaseId)) {
                log.error(">>> 作废订单生成新采购订单时获取关联产品信息异常，原采购订单id：{}, 产品信息id：{}", i.getPurchaseId(), i.getId());
                throw new ServiceException(BusinessCenterErrorCode.E39445);
            }
            i.setId(null);
            i.setPurchaseId(newPurchaseId);
        });
        purchaseOrderProductService.saveBatch(purchaseProducts);
    }

    private void purchasePaymentHandle(Set<Long> needRegenerateSubBillIds, Map<Long, Long> idMaps) {
        List<BizPurchaseOrderPayment> purchasePayments =
                purchaseOrderPaymentService.list(new LambdaQueryWrapper<BizPurchaseOrderPayment>()
                        .in(BizPurchaseOrderPayment::getPurchaseId, needRegenerateSubBillIds));
        purchasePayments.forEach(i -> {
            Long newPurchaseId = idMaps.get(i.getPurchaseId());
            if (Objects.isNull(newPurchaseId)) {
                log.error(">>> 作废订单生成新采购订单时获取关联付款计划异常，原采购订单id：{}, 付款计划id：{}", i.getPurchaseId(), i.getId());
                throw new ServiceException(BusinessCenterErrorCode.E39446);
            }
            i.setId(null);
            i.setPurchaseId(newPurchaseId);
        });
        purchaseOrderPaymentService.saveBatch(purchasePayments);
    }

    private void purchaseLogisticsHandle(Set<Long> needRegenerateSubBillIds, Map<Long, Long> idMaps) {
        List<BizPurchaseOrderLogistics> purchaseLogistics =
                purchaseOrderLogisticsService.list(new LambdaQueryWrapper<BizPurchaseOrderLogistics>()
                        .in(BizPurchaseOrderLogistics::getPurchaseId, needRegenerateSubBillIds));
        purchaseLogistics.forEach(i -> {
            Long newPurchaseId = idMaps.get(i.getPurchaseId());
            if (Objects.isNull(newPurchaseId)) {
                log.error(">>> 作废订单生成新采购订单时获取关联物流信息异常，原采购订单id：{}, 物流信息id：{}", i.getPurchaseId(), i.getId());
                throw new ServiceException(BusinessCenterErrorCode.E39447);
            }
            i.setId(null);
            i.setPurchaseId(newPurchaseId);
        });
        purchaseOrderLogisticsService.saveBatch(purchaseLogistics);
    }

    private void purchaseFinanceHandle(Set<Long> needRegenerateSubBillIds, Map<Long, Long> idMaps) {
        List<BizPurchaseOrderFinance> purchaseFinances =
                purchaseOrderFinanceService.list(new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                        .in(BizPurchaseOrderFinance::getPurchaseId, needRegenerateSubBillIds));
        purchaseFinances.forEach(i -> {
            Long newPurchaseId = idMaps.get(i.getPurchaseId());
            if (Objects.isNull(newPurchaseId)) {
                log.error(">>> 作废订单生成新采购订单时获取关联财务信息异常，原采购订单id：{}, 财务信息id：{}", i.getPurchaseId(), i.getId());
                throw new ServiceException(BusinessCenterErrorCode.E39448);
            }
            i.setId(null);
            i.setPurchaseId(newPurchaseId);
        });
        purchaseOrderFinanceService.saveBatch(purchaseFinances);
    }

    private void purchaseBaseInfoHandle(List<BizPurchaseOrderBase> needRegenerateSubBills, Map<Long, Long> idMaps) {
        SecurityUserInfo user = SecurityUtil.getUser();
        needRegenerateSubBills.forEach(i -> {
            long newPurchaseId = IdWorker.getId();
            idMaps.put(i.getOrderId(), newPurchaseId);
            // 基础信息
            i.setOrderId(newPurchaseId);
            i.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PURCHASE_ORDER,
                    BizSourceBillTypeEnum.PURCHASE_ORDER, newPurchaseId, "", user.getOrgId(), user.getTenantId());
            i.setOrderCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
            i.setMasterOrderId(null);
            i.setEntryStatus(WmsEntryStatusEnum.NO_ENTRY.getEntryStatus());
            i.setInvoiceStatus(NumberConstants.ZERO);
            i.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());
            i.setInstanceId(null);
            i.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
            i.setSubBill(Boolean.FALSE);
            i.setSubmitDate(null);
            i.setSubmitDateRate(null);
            i.setIsTemp(Boolean.FALSE);
            i.setOrderFreezeStatus(Boolean.FALSE);
            i.setRequestStatus(BizOrderRequestStatusEnum.UNGENERATED.getValue());
        });
        purchaseOrderService.saveBatch(needRegenerateSubBills);
    }


    /**
     * 采购订单-执行作废-作废订单
     *
     * @param sourceOrderId 单据ID
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.CANCEL, ids = "#sourceOrderId")
    public void doCancelOrder(Long sourceOrderId, String operateName) {
        log.info("purchase doCancelOrder sourceOrderId = {}", sourceOrderId);
        // 自主作废不存在生成新采购订单，直接将状态更新为已作废
        BizPurchaseOrderBase purchaseOrderBase = purchaseOrderService.checkAndGetOrder(sourceOrderId);
        Set<Long> purchaseIds = new HashSet<>();
        purchaseIds.add(purchaseOrderBase.getOrderId());
        // 判断是否是母单
        if (BizSourceBillTypeEnum.MERGE.getValue().equals(purchaseOrderBase.getSaleOrderType())) {
            List<BizPurchaseOrderBase> allSubBills =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .eq(BizPurchaseOrderBase::getMasterOrderId, purchaseOrderBase.getOrderId()));
            List<Long> allSubBillIds = allSubBills.stream().map(BizPurchaseOrderBase::getOrderId).toList();
            purchaseIds.addAll(allSubBillIds);
        }
        // 待审批则取消审批
        if (PcsFlowStateEnum.PENDING.getCode().equals(purchaseOrderBase.getFlowState())) {
            processOperation.cancel(purchaseOrderBase.getOrderId());
        }
        // 更新订单作废状态
        doCancelSubOrder(purchaseIds, operateName, null);
    }


    /**
     * 作废子单
     *
     * @param subOrderIds 子单id
     */
    public void doCancelSubOrder(Set<Long> subOrderIds, String operateName, Integer originSourceOrderType) {
        doCancelSubOrder(subOrderIds, operateName, originSourceOrderType, List.of());
    }

    /**
     * 作废子单，并把本次出运撤销 Saga 透传给下游入库冲销作为前置等待对象。
     *
     * @param subOrderIds 子单id
     * @param operateName 操作人名称
     * @param originSourceOrderType 上游单据类型
     * @param waitForSagaIds 需先完成的出运撤销 Saga ID 集合
     */
    public void doCancelSubOrder(Set<Long> subOrderIds, String operateName, Integer originSourceOrderType,
                                 Collection<Long> waitForSagaIds) {
        // 更新订单作废状态
        purchaseOrderService.updateOrdersStatus(subOrderIds, BizOrderStatusEnum.CANCELLED.getValue(), BizOrderOperateTypeEnum.CANCEL);
        updateStatusAndInvokeDownstream(subOrderIds, BizOrderOperateTypeEnum.CANCEL, operateName,
                originSourceOrderType, waitForSagaIds);
    }

    /**
     * 采购订单-执行作废-上游发起-作废订单
     *
     * @param purchaseBases 采购订单
     * @param purchaseIds   采购订单ids,方便接入操作记录
     * @param waitForSagaIds 上游本次登记的出运撤销 Saga ID 集合，透传给入库冲销作前置等待
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.CANCEL, ids = "#purchaseIds")
    public void doCancelOrder(List<BizPurchaseOrderBase> purchaseBases, List<Long> purchaseIds, String operateName,
                              Integer originSourceOrderType, Collection<Long> waitForSagaIds) {
        log.info("purchase doCancelOrder purchaseIds = {} ", purchaseIds);
        if (CollUtil.isEmpty(purchaseBases)) {
            log.warn("purchase doCancelOrder purchaseBases is Empty!");
            return;
        }
        // 判断是否有合并后的子单
        List<BizPurchaseOrderBase> subBills = purchaseBases.stream().filter(BizPurchaseOrderBase::getSubBill).toList();
        List<Long> purchaseBaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        Set<Long> masterAndSubIds = new HashSet<>(purchaseBaseIds);
        if (CollUtil.isNotEmpty(subBills)) {
            // 合并后的单据作废成功后将其他子单生成新的采购订单
            // 获取需要重新生成采购订单的子单基础信息
            List<Long> masterIds = subBills.stream().map(BizPurchaseOrderBase::getMasterOrderId).distinct().toList();
            masterAndSubIds.addAll(masterIds);
            List<BizPurchaseOrderBase> needRegenerateSubBills =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .in(BizPurchaseOrderBase::getMasterOrderId, masterIds)
                            .notIn(BizPurchaseOrderBase::getOrderId, masterAndSubIds));
            if (CollUtil.isNotEmpty(needRegenerateSubBills)) {
                Set<Long> needRegenerateSubBillIds =
                        needRegenerateSubBills.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toSet());
                masterAndSubIds.addAll(needRegenerateSubBillIds);
                additionalCancelGenerateNewDocuments(needRegenerateSubBills, needRegenerateSubBillIds);
            }
            // 获取所有订单校验审批状态
            List<BizPurchaseOrderBase> pendingBills =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .in(BizPurchaseOrderBase::getOrderId, masterAndSubIds)
                            .eq(BizPurchaseOrderBase::getFlowState, PcsFlowStateEnum.PENDING.getCode()));
            if (CollUtil.isNotEmpty(pendingBills)) {
                List<Long> pendingBillIds = pendingBills.stream().map(BizPurchaseOrderBase::getOrderId).toList();
                processOperation.batchCancel(pendingBillIds);
            }
        } else {
            List<Long> pendingBillIds = purchaseBases.stream()
                    .filter(i -> PcsFlowStateEnum.PENDING.getCode().equals(i.getFlowState()))
                    .map(BizPurchaseOrderBase::getOrderId).toList();
            if (CollUtil.isNotEmpty(pendingBillIds)) {
                processOperation.batchCancel(pendingBillIds);
            }
        }
        // 更新订单作废状态
        doCancelSubOrder(masterAndSubIds, operateName, originSourceOrderType, waitForSagaIds);
    }


    private void updateStatusAndInvokeDownstream(Set<Long> purchaseIds, BizOrderOperateTypeEnum operateTypeEnum, String operateName,
                                                 Integer originSourceOrderType, Collection<Long> waitForSagaIds) {
        // 调用下游作废方法
        // 1.付款申请单
        paymentApplyBillCancelService.cancelOrder(purchaseIds, operateTypeEnum);
        // 2.入库单
        List<Long> entryReverseSagaIds = List.of();
        if (operateTypeEnum.isClose()) {
            // 关闭
            entryCancelService.sourceCloseOrderCancel(purchaseIds, operateTypeEnum, operateName);
            factoryInvoiceOrderCancelService.sourceCloseOrderCancel(purchaseIds);
            //入库提醒单关闭
            bizInventoryReminderOrderCancelService.sourceCloseOrderCancel(purchaseIds);
        } else {
            // 作废
            entryReverseSagaIds = entryCancelService.updateEntryCancel(purchaseIds, operateTypeEnum, operateName, waitForSagaIds);
            // 4.工厂发货单
            factoryInvoiceOrderCancelService.cancelOrder(purchaseIds);
            //入库提醒单作废
            bizInventoryReminderOrderCancelService.cancelOrder(purchaseIds);
        }
        // 3.开票通知单 (开票通知单暂时不处理)
//        invoiceNotificationCancelService.updateInvoiceNotificationCancel(purchaseIds, operateTypeEnum);
        // 5. 进项发票
        if (BizOrderOperateTypeEnum.CANCEL.equals(operateTypeEnum)) {
            inputInvoiceCancelService.cancelOrder(purchaseIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), operateName, originSourceOrderType);
        } else if (BizOrderOperateTypeEnum.CLOSED.equals(operateTypeEnum)) {
            if (purchaseIds.size() > 1) {
                // 说明是子单，走作废逻辑
                inputInvoiceCancelService.cancelOrder(purchaseIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), operateName, originSourceOrderType);
            } else if (purchaseIds.size() == 1) {
                // 说明作废的不是子单，走关闭逻辑
                inputInvoiceCancelService.doCloseRelationOrder(purchaseIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), operateName, originSourceOrderType);
            }
        }
        // 6. 未实存在途关闭：作废、关闭事务内登记在途关闭 Saga（动作 13），提交后派发；
        // 本次登记了入库冲销时交冲销收尾补登，避免关闭抢在动作 4 之前把在途行置为已关闭，
        // 让 WMS 不再生成退回在途（动作 11）流水。
        closePurchaseTransit(purchaseOrderService.listByIds(purchaseIds), entryReverseSagaIds);
    }

    /**
     * 订单作废、关闭、撤回事务内按母单归组登记未实存在途关闭 Saga（动作 13）。
     *
     * <p>采购在途按子单形成，关闭按母单维度与在途形成 Saga 同键登记；传入集合只含
     * 部分单据时仍按母单加载全部子单整体覆盖，同一事务内母子单链路先后触发时由
     * TRANSIT_CLOSE 活动事件幂等跳过。</p>
     *
     * <p>本事务已登记入库冲销时不在此关闭：冲销动作 4 会把已收货数量退回在途，WMS 只在
     * 源在途行尚未关闭时才补记退回在途流水，抢跑关闭会让流水缺环；且此刻看到的剩余量
     * 早于退回量，固化的关闭范围盖不住退回部分。此时改由冲销收尾按退回后的实况补登关闭，
     * 未实收与退回的在途一次关全。</p>
     *
     * @param orders 本次逆向的采购订单集合（可含母单与子单）
     * @param entryReverseSagaIds 本事务登记的入库冲销 Saga ID 集合；非空表示关闭交由冲销收尾补登
     */
    private void closePurchaseTransit(List<BizPurchaseOrderBase> orders,
                                      Collection<Long> entryReverseSagaIds) {
        if (CollUtil.isEmpty(orders)) {
            return;
        }
        if (CollUtil.isNotEmpty(entryReverseSagaIds)) {
            log.info("采购订单逆向已登记入库冲销，未实存在途关闭延后至冲销收尾按实况补登，orderCount={}，"
                    + "reverseSagaIds={}", orders.size(), entryReverseSagaIds);
            return;
        }
        Set<Long> processedMasters = new HashSet<>();
        for (BizPurchaseOrderBase order : orders) {
            Long masterId = order.getMasterOrderId() != null && order.getMasterOrderId() > 0
                    ? order.getMasterOrderId() : order.getOrderId();
            if (!processedMasters.add(masterId)) {
                continue;
            }
            List<BizPurchaseOrderBase> children = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                    .eq(BizPurchaseOrderBase::getMasterOrderId, masterId));
            if (CollUtil.isEmpty(children)) {
                children = List.of(order);
            }
            orderTransitCloseSagaService.registerTransitClose(
                    children.stream().map(this::toTransitBill).collect(Collectors.toList()),
                    children.get(0).getOrgId(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), masterId,
                    "ERP-PO-TRANSIT-CLOSE-VOID-");
        }
    }

    /**
     * 采购订单转 WMS 在途单据身份。
     */
    private TransitBillInfoDto toTransitBill(BizPurchaseOrderBase order) {
        TransitBillInfoDto bill = new TransitBillInfoDto();
        bill.setTransitBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        bill.setTransitBillId(order.getOrderId());
        bill.setTransitBillCode(order.getOrderCode());
        bill.setTransitBillCreatorId(order.getPreparedBy());
        return bill;
    }

    private void additionalCancelGenerateNewDocuments(List<BizPurchaseOrderBase> needRegenerateSubBills,
                                                      Set<Long> needRegenerateSubBillIds) {
        Map<Long, Long> idMaps = new HashMap<>();
        // 处理生成新的采购订单及相关联信息
        purchaseBaseInfoHandle(needRegenerateSubBills, idMaps);
        // 财务信息
        purchaseFinanceHandle(needRegenerateSubBillIds, idMaps);
        // 物流信息
        purchaseLogisticsHandle(needRegenerateSubBillIds, idMaps);
        // 付款计划
        purchasePaymentHandle(needRegenerateSubBillIds, idMaps);
        // 产品信息
        purchaseProductHandle(needRegenerateSubBillIds, idMaps);
        // 交易信息
        purchaseTradeHandle(needRegenerateSubBillIds, idMaps);
        // 费用信息
        purchaseCostHandle(needRegenerateSubBillIds, idMaps);
        // 附件
        purchaseFileRelatedHandle(needRegenerateSubBillIds, idMaps);
    }

    /**
     * 校验采购订单是否可以作废
     *
     * @param saleOrderId 销售订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void checkPurchaseOrderCancel(Long saleOrderId) {
        // 根据销售订单id获取对应采购订单信息
        List<BizPurchaseOrderBase> purchaseBases = purchaseQueryService.getPurchaseBySaleOrderId(saleOrderId);
        if (CollUtil.isEmpty(purchaseBases)) {
            return;
        }
        // 是否存在售后服务单
        List<Long> purchaseBaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        if (getHasAfterSale(purchaseBaseIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_PURCHASE_RETURN_ORDER);
        }
        // 判断对应采购订单是否已被合并
        Set<Long> masterAndSubIds = new HashSet<>(purchaseBaseIds);
        List<BizPurchaseOrderBase> subBills = purchaseBases.stream().filter(BizPurchaseOrderBase::getSubBill).toList();
        if (CollUtil.isNotEmpty(subBills)) {
            // 获取合并的所有子单信息
            List<Long> masterIds = subBills.stream().map(BizPurchaseOrderBase::getMasterOrderId).distinct().toList();
            List<BizPurchaseOrderBase> allSubBills =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .in(BizPurchaseOrderBase::getMasterOrderId, masterIds));
            // 校验子单中是否有一个以上销售订单生成的采购订单
            Map<Long, List<BizPurchaseOrderBase>> masterMap =
                    allSubBills.stream()
                            .filter(i -> BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(i.getSaleOrderType())
                                    || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(i.getSaleOrderType()))
                            .collect(Collectors.groupingBy(BizPurchaseOrderBase::getMasterOrderId));
            masterMap.forEach((k, v) -> {
                Set<Long> saleGenerate = v.stream().map(BizPurchaseOrderBase::getSaleOrderId).collect(Collectors.toSet());
                if (saleGenerate.size() > 1) {
                    log.error(">>> 由多个销售订单生成的采购订单合并后的子单及母单不允许作废");
                    throw new ServiceException(BusinessCenterErrorCode.E39463);
                }
            });
            List<Long> allSubBillIds = allSubBills.stream().map(BizPurchaseOrderBase::getOrderId).toList();
            masterAndSubIds.addAll(allSubBillIds);
        }
        // 校验下游单据
        // 1. 付款申请单
        paymentApplyBillCancelService.checkOrderCancel(masterAndSubIds, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue(), BizOrderOperateTypeEnum.CANCEL);
        // 2. 入库单
        entryCancelService.checkInv(masterAndSubIds);
    }


    /**
     * 校验采购订单是否可以关闭
     *
     * @param saleOrderId 销售订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void checkPurchaseOrderClose(Long saleOrderId) {
        // 根据销售订单id获取对应采购订单信息
        List<BizPurchaseOrderBase> purchaseBases = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                .eq(BizPurchaseOrderBase::getSaleOrderId, saleOrderId));
        if (CollUtil.isEmpty(purchaseBases)) {
            return;
        }
        List<Long> purchaseBaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toList());
        // 是否存在售后服务单
        if (getHasAfterSale(purchaseBaseIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_AFTER_SALE_ORDER_FORBID_CLOSE);
        }
        Set<Long> masterAndSubIds = new HashSet<>(purchaseBaseIds);
        // 判断对应采购订单是否已被合并
        List<BizPurchaseOrderBase> subBills = purchaseBases.stream().filter(BizPurchaseOrderBase::getSubBill).toList();
        if (CollUtil.isNotEmpty(subBills)) {
            // 获取合并的所有子单信息
            List<Long> masterIds = subBills.stream().map(BizPurchaseOrderBase::getMasterOrderId).distinct().toList();
            List<BizPurchaseOrderBase> allSubBills = purchaseOrderService.list(
                    new LambdaQueryWrapper<BizPurchaseOrderBase>().in(BizPurchaseOrderBase::getMasterOrderId, masterIds));
            // 校验子单中是否有一个以上销售订单生成的采购订单
            Map<Long, List<BizPurchaseOrderBase>> masterMap =
                    allSubBills.stream()
                            .filter(i -> BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(i.getSaleOrderType())
                                    || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(i.getSaleOrderType()))
                            .collect(Collectors.groupingBy(BizPurchaseOrderBase::getMasterOrderId));
            masterMap.forEach((k, v) -> {
                Set<Long> saleGenerate = v.stream().map(BizPurchaseOrderBase::getSaleOrderId).collect(Collectors.toSet());
                if (saleGenerate.size() > 1) {
                    log.error(">>> 由多个销售订单生成的采购订单合并后的子单及母单不允许作废、关闭");
                    throw new ServiceException(OrderCancelErrorCode.PURCHASE_ORDER_HAS_MERGER_FORBID_CLOSE);
                }
            });
            List<Long> allSubBillIds = allSubBills.stream().map(BizPurchaseOrderBase::getOrderId).toList();
            masterAndSubIds.addAll(allSubBillIds);
        }
        // 校验下游单据
        // 1. 付款申请单
        paymentApplyBillCancelService.checkOrderCancel(masterAndSubIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), BizOrderOperateTypeEnum.CLOSED);
    }

    /**
     * 校验采购订单是否可撤回
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     */
    @Override
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#sourceOrderId")
    public BaseResult<Object> doCheckRevoke(Long sourceOrderId, Integer sourceOrderType) {
        // 校验订单是否可作废
        BizPurchaseOrderBase purchaseBase = purchaseOrderService.checkAndGetOrder(sourceOrderId);
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<Object> baseResult = baseCheckRevoke(purchaseBase, user);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        Set<Long> purchaseIds = new HashSet<>();
        purchaseIds.add(purchaseBase.getOrderId());
        // 判断是否是母单
        if (BizSourceBillTypeEnum.MERGE.getValue().equals(purchaseBase.getSaleOrderType())) {
            List<BizPurchaseOrderBase> allSubBills =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .eq(BizPurchaseOrderBase::getMasterOrderId, purchaseBase.getOrderId()));
            List<Long> allSubBillIds = allSubBills.stream().map(BizPurchaseOrderBase::getOrderId).toList();
            purchaseIds.addAll(allSubBillIds);
        }
        // 是否存在售后服务
        if (getHasAfterSale(Lists.newArrayList(purchaseIds), sourceOrderType)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_AFTER_SALE_ORDER_FORBID_REVOKE);
        }
        List<Long> needCheckBillIds = Lists.newArrayList(purchaseIds);
        // 入库单校验
        boolean entryCheckRevoke = entryCancelService.checkRevoke(needCheckBillIds, BizOrderOperateTypeEnum.REVOKE);
        if (entryCheckRevoke) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }
        // 付款申请单校验
        boolean paymentBillCheckRevoke = paymentApplyBillCancelService.checkRevoke(needCheckBillIds);
        if (paymentBillCheckRevoke) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }
        // 工厂发货单
        boolean receiptNoticeCheckRevoke = factoryInvoiceOrderCancelService.checkRevoke(needCheckBillIds);
        if (receiptNoticeCheckRevoke) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }
        // 进项发票校验
        try {
            fmsInputInvoiceChangeService.doCheckRevokeBySourceOrderIdAndType(needCheckBillIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), Boolean.TRUE);
        } catch (Exception e) {
            return BaseResult.ofFail(FmsErrorCode.ORDER_REVOKE_CHECK_ERROR);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 校验供货计划单发起的撤回-采购订单是否可撤回
     *
     * @param supplyPlanId 供货计划单ID
     */
    public void doCheckRevokeBySupplyPlan(Long supplyPlanId) {
        // 校验订单是否可撤回
        List<BizPurchaseOrderBase> purchaseBases = purchaseOrderService.getPurchaseOrderBySourceOrderId(supplyPlanId);
        if (CollUtil.isEmpty(purchaseBases)) {
            return;
        }
        // 校验单据状态
        for (BizPurchaseOrderBase purchaseBase : purchaseBases) {
            // 已合并的采购订单不允许撤回
            if (Objects.nonNull(purchaseBase.getMasterOrderId()) && purchaseOrderService.isSubOrder(purchaseBase)) {
                log.error("the purchaseBase is beMerger can't revoke! {} {}", purchaseBase.getMasterOrderId(), purchaseBase.getSubBill());
                throw new ServiceException(BusinessCenterErrorCode.E39449);
            }
            // 非未完成采购订单不允许撤回
            if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(purchaseBase.getOrderStatus())
                    && !PcsFlowStateEnum.NONE_COMMIT.getCode().equals(purchaseBase.getFlowState())) {
                log.error("the purchaseBase is not un_completed can't revoke! {}", purchaseBase.getOrderStatus());
                throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
            }
        }
    }

    /**
     * 撤回采购订单
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#sourceOrderId")
    public BaseResult<Object> doRevoke(Long sourceOrderId, Integer sourceOrderType) {
        log.info("采购订单撤回入参，sourceOrderId = {}，sourceOrderType = {}", sourceOrderId, sourceOrderType);
        BizPurchaseOrderBase purchaseOrderBase = purchaseOrderService.checkAndGetOrder(sourceOrderId);

        Set<Long> purchaseIds = new HashSet<>();
        purchaseIds.add(purchaseOrderBase.getOrderId());
        // 判断是否是母单
        if (BizSourceBillTypeEnum.MERGE.getValue().equals(purchaseOrderBase.getSaleOrderType())) {
            List<BizPurchaseOrderBase> allSubBills =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .eq(BizPurchaseOrderBase::getMasterOrderId, purchaseOrderBase.getOrderId()));
            List<Long> allSubBillIds = allSubBills.stream().map(BizPurchaseOrderBase::getOrderId).toList();
            purchaseIds.addAll(allSubBillIds);
        }
        // 发送消息
        List<BizOrderCreatorVO> creatorVos = new ArrayList<>();
        // 入库单和物流结算单
        List<BizOrderCreatorVO> entryCreatorList = entryBaseService.getOrderCreator(purchaseIds);
        if (CollUtil.isNotEmpty(entryCreatorList)) {
            creatorVos.addAll(entryCreatorList);
        }
        // 付款申请单制单人
        List<BizOrderCreatorVO> paymentApplyCreatorList = paymentApplyBillService.getOrderCreator(purchaseIds);
        if (CollUtil.isNotEmpty(paymentApplyCreatorList)) {
            creatorVos.addAll(paymentApplyCreatorList);
        }
        // 工厂发货单制单人
        List<BizOrderCreatorVO> receiptNoticCreatorList = factoryInvoiceOrderCancelService.getOrderCreatorList(purchaseIds);
        if (CollUtil.isNotEmpty(receiptNoticCreatorList)) {
            creatorVos.addAll(receiptNoticCreatorList);
        }
        BizOrderOperateTypeEnum revoke = BizOrderOperateTypeEnum.REVOKE;
        // 1.付款申请单
        paymentApplyBillCancelService.revokeOrder(purchaseIds);
        // 2.入库单
        entryCancelService.updateEntryCancel(purchaseIds, revoke, SecurityUtil.getUser().getRealName());
        // 3.未实存在途关闭：撤回回退未提交前必须关闭在途，避免再次提交形成重复在途，
        // 因此不能延后到冲销收尾补登
        closePurchaseTransit(purchaseOrderService.listByIds(purchaseIds), List.of());
        if (Objects.nonNull(purchaseOrderBase.getSaleOrderId())) {
            //追回销售订单运输方案
            transPlanHandle(purchaseOrderBase);
        }
        // 4.工厂发货单
        factoryInvoiceOrderCancelService.cancelOrder(purchaseIds);
        // 5、入库提醒单
        bizInventoryReminderOrderCancelService.cancelOrder(purchaseIds);
        // 6、进项发票
        fmsInputInvoiceChangeService.revokeOrder(purchaseIds, sourceOrderType);
        // 7. 开票通知单
        fmsInvoiceNotificationChangeService.revokeOrder(purchaseIds);

        // 校验是否开启审批流
        Long instanceId = purchaseOrderBase.getInstanceId();
        if (BizCommonCheckUtils.isEnableApproval(instanceId)) {
            processOperation.disable(sourceOrderId);
        }
        // 更新采购订单
        purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(BizPurchaseOrderBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(BizPurchaseOrderBase::getSubmitDate, null)
                .set(BizPurchaseOrderBase::getSubmitDateRate, null)
                .set(BizPurchaseOrderBase::getRequestStatus, BizOrderRequestStatusEnum.UNGENERATED.getValue())
                .set(BizPurchaseOrderBase::getPaymentStatus, FmsPaymentStatusEnum.UNPAID.getVal())
                .in(BizPurchaseOrderBase::getOrderId, purchaseIds));
        // 拷贝产品快照，保证撤回后产品快照数据
        copyProductSnapshot(purchaseIds);
        List<MessagePushParam> messagePushParams = Lists.newArrayList();
        buildMsg(creatorVos, messagePushParams, purchaseOrderBase);
        if (CollUtil.isNotEmpty(messagePushParams)) {
            messagePushParams.forEach(m -> MessagePushUtil.syncPushMessage(MessageKeyEnum.ORDER_REVOKE_CANCEL_SUBORDER_MSG, m));
        }
        return BaseResult.ofSuccess();
    }

    private void copyProductSnapshot(Set<Long> purchaseIds) {
        // 获取新增的采购订单产品
        List<BizPurchaseOrderProduct> purchaseProductList = purchaseQueryService.getPurchaseSourceProducts(Lists.newArrayList(purchaseIds));
        if (CollUtil.isEmpty(purchaseProductList)) {
            return;
        }
        // 获取产品快照id
        List<Long> snapshotIds = purchaseProductList.stream().map(BizPurchaseOrderProduct::getSpuSnapshotId).toList();
        // 查询Spu和SKu快照信息
        List<BizProductSpuSnapshot> spuSnapshots = productSpuSnapshotService.querySpuSnapshotByIds(snapshotIds);
        if (CollUtil.isEmpty(spuSnapshots)) {
            return;
        }
        Map<Long, BizProductSpuSnapshot> spuSnapshotMap = spuSnapshots.stream().collect(Collectors.toMap(BizProductSpuSnapshot::getSpuSnapshotId, Function.identity(), (v1, v2) -> v1));
        Date now = new Date();
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BizProductSpuSnapshot> copySpuSnapshots = new ArrayList<>();
        List<BizProductSkuSnapshot> copySkuSnapshots = new ArrayList<>();
        List<BizPurchaseOrderProduct> updateProductList = new ArrayList<>();
        for (BizPurchaseOrderProduct bizPurchaseOrderProduct : purchaseProductList) {
            if (Objects.nonNull(bizPurchaseOrderProduct.getSpuSnapshotId()) && spuSnapshotMap.containsKey(bizPurchaseOrderProduct.getSpuSnapshotId())) {
                BizPurchaseOrderProduct updateOrderProduct = new BizPurchaseOrderProduct();
                updateOrderProduct.setId(bizPurchaseOrderProduct.getId());
                BizProductSpuSnapshot spuSnapshot = spuSnapshotMap.get(bizPurchaseOrderProduct.getSpuSnapshotId());
                spuSnapshot.setSpuSnapshotId(IdWorker.getId());
                spuSnapshot.setOrgId(user.getOrgId());
                spuSnapshot.setCreateTime(now);
                copySpuSnapshots.add(spuSnapshot);
                updateOrderProduct.setSpuSnapshotId(spuSnapshot.getSpuSnapshotId());
                if (Objects.nonNull(bizPurchaseOrderProduct.getSkuSnapshotId())) {
                    Optional<BizProductSkuSnapshot> existsSkuSnapshot = spuSnapshot.getSkuSnapshotList().stream()
                            .filter(skuSnapshot -> skuSnapshot.getSkuSnapshotId().equals(bizPurchaseOrderProduct.getSkuSnapshotId())).findFirst();
                    if (existsSkuSnapshot.isPresent()) {
                        BizProductSkuSnapshot skuSnapshot = existsSkuSnapshot.get();
                        skuSnapshot.setSkuSnapshotId(IdWorker.getId());
                        skuSnapshot.setOrgId(user.getOrgId());
                        copySkuSnapshots.add(skuSnapshot);
                        updateOrderProduct.setSkuSnapshotId(skuSnapshot.getSkuSnapshotId());
                    }
                }
                updateProductList.add(updateOrderProduct);
            }
        }
        if (CollUtil.isNotEmpty(copySpuSnapshots)) {
            productSpuSnapshotService.saveBatch(copySpuSnapshots);
        }
        if (CollUtil.isNotEmpty(copySkuSnapshots)) {
            productSkuSnapshotService.saveBatch(copySkuSnapshots);
        }
        if (CollUtil.isNotEmpty(updateProductList)) {
            purchaseOrderProductService.updateBatchById(updateProductList);
        }
    }

    private void transPlanHandle(BizPurchaseOrderBase purchaseOrderBase) {
        List<BizOrderTransPlanCard> cards = orderTransPlanService.getTransPlanBySaleId(purchaseOrderBase.getSaleOrderId(), false);
        if (CollUtil.isEmpty(cards)) {
            return;
        }
        cards = cards.stream().filter(p -> Objects.nonNull(p.getCardId())).toList();
        List<BizOrderTransPlanCard> transPlanCards = cards.stream().filter(p ->
                Objects.equals(p.getBillType(), BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue())).toList();
        if (CollUtil.isEmpty(transPlanCards)) {
            return;
        }
        if (cards.size() == transPlanCards.size()) {
            BizOrderTransPlanCard transPlanCard = CollUtil.findOne(transPlanCards, BizOrderTransPlanCard::getIsFromSaleOrder);
            if (Objects.isNull(transPlanCard)) {
                return;
            }
            transPlanCard.setCardId(null);
            transPlanCard.setBillId(purchaseOrderBase.getSaleOrderId());
            transPlanCard.setBillType(purchaseOrderBase.getSaleOrderType());
            transPlanCard.setBillCode(purchaseOrderBase.getSaleOrderCode());
            transPlanCard.setIsSaleOrderModifiable(Boolean.TRUE);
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

    private BaseResult<Object> baseCheckRevoke(BizPurchaseOrderBase purchaseBase,
                                               SecurityUserInfo user) {
        Integer orderStatus = purchaseBase.getOrderStatus();
        // 校验是否开启审批流
        //若单据未开启审批流时选择未提交订单，点击撤回提示：单据未提交，无需撤回
        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(orderStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_SUBMIT_FORBID_REVOKE);
        }
        // 已完成、已作废、作废中、关闭中、已关闭状态的订单，点击撤回提示：所选单据不允许撤回：：即只有执行中单据可撤回
        if (!BizOrderStatusEnum.EXECUTE.getValue().equals(orderStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }
        // 校验是否开启审批流
        Long instanceId = purchaseBase.getInstanceId();
        if (Objects.nonNull(instanceId) && !CommonConstants.ZERO_LONG.equals(instanceId)) {
            //若单据开启审批流时选择待审核的订单，点击撤回提示：待单据审核完成后才可以撤回
            if (ObjectUtil.equals(purchaseBase.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_APPROVE_FORBID_REVOKE);
            }
            //若单据开启审批流时选择审核驳回的订单，点击撤回提示：单据已驳回，无需撤回
            if (ObjectUtil.equals(purchaseBase.getFlowState(), PcsFlowStateEnum.REJECTED.getCode())) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_REJECT_NOT_NEED_REVOKE);
            }
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 供货计划单-撤回-获取下游采购订单制单人
     *
     * @param purchaseBases 供货计划单关联的采购订单
     * @return #{@return BizOrderCreatorVO}
     */
    public List<BizOrderCreatorVO> getOrderCreatorBySupplyPlan(List<BizPurchaseOrderBase> purchaseBases) {
        if (CollUtil.isEmpty(purchaseBases)) {
            return new ArrayList<>();
        }
        return purchaseBases.stream().filter(v -> !CommonConstants.SYSTEM_BY.equals(v.getPreparedBy())).map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getOrderId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
            bizOrderCreatorVo.setOrderCode(e.getOrderCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
    }

    private void buildMsg(List<BizOrderCreatorVO> purchaseCreatorList, List<MessagePushParam> messagePushParams,
                          BizPurchaseOrderBase purchaseOrderBase) {
        if (CollUtil.isEmpty(purchaseCreatorList)) {
            return;
        }
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        for (BizOrderCreatorVO orderCreatorVO : purchaseCreatorList) {
            MessagePushParam messagePushParam = new MessagePushParam();
            MessageBodyParam messageBodyParam = new MessageBodyParam();
            messagePushParam.setToIds(Collections.singleton(orderCreatorVO.getCreateBy()));
            // 消息体占位符
            //    【订单作废】因‘销售制单人’发起销售订单‘0001’的撤回流程，#供货计划单#‘002’已作废；点击消息的单据编号可新页签跳转至单据查看页(数据权限)。
            Object[] contentParams = {userInfo.getRealName(), BizSourceBillTypeEnum.PURCHASE_ORDER.getDesc(), purchaseOrderBase.getOrderCode(),
                    BizSourceBillTypeEnum.getDescByValue(orderCreatorVO.getOrderType()), orderCreatorVO.getOrderCode()};
            List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
            messageJumpParamVos.add(new MessageJumpParamVo(purchaseOrderBase.getOrderId(),
                    BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), purchaseOrderBase.getOrderCode(), purchaseOrderBase.getPreparedBy()));
            messageJumpParamVos.add(new MessageJumpParamVo(orderCreatorVO.getOrderId(),
                    orderCreatorVO.getOrderType(), orderCreatorVO.getOrderCode(), orderCreatorVO.getCreateBy()));
            messageBodyParam.setContentParams(contentParams);
            messagePushParam.setBodyParam(messageBodyParam);
            messagePushParam.setMessageJumpParamVos(messageJumpParamVos);
            messagePushParams.add(messagePushParam);
        }
    }


    /**
     * 校验订单是否可以关闭
     *
     * @param sourceOrderId   订单ID
     * @param sourceOrderType 订单类型
     * @return #{@return BizOrderCancelFlow}
     */
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#sourceOrderId")
    public BaseResult<BizOrderCancelFlow> checkOrderClose(Long sourceOrderId, Integer sourceOrderType) {
        // 校验订单是否可作废
        BizPurchaseOrderBase purchaseBase = purchaseOrderService.checkAndGetOrder(sourceOrderId);
        // 基础校验
        BaseResult<BizOrderCancelFlow> baseResult = baseCheckClose(purchaseBase);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }
        // 2.是否存在售后服务单
        if (getHasAfterSale(Collections.singletonList(sourceOrderId), sourceOrderType)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_AFTER_SALE_ORDER_FORBID_CLOSE);
        }
        List<BizOrderCancelFlowRel> flowRels = new ArrayList<>();
        // 校验是否是母单
        // 如果是母单则校验子单是否有销售订单生成的采购
        // 如果有则合并的母单不允许作废
        Set<Long> masterAndSubIds = new HashSet<>();
        masterAndSubIds.add(purchaseBase.getOrderId());
        if (BizSourceBillTypeEnum.MERGE.getValue().equals(purchaseBase.getSaleOrderType())) {
            // 查询全部子单信息
            List<BizPurchaseOrderBase> allSubBill =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .eq(BizPurchaseOrderBase::getMasterOrderId, purchaseBase.getOrderId()));
            // 判断子单类型
            List<BizPurchaseOrderBase> saleGenerate = allSubBill.stream()
                    .filter(i -> BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(i.getSaleOrderType())
                            || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(i.getSaleOrderType())).toList();
            if (CollUtil.isNotEmpty(saleGenerate)) {
                return BaseResult.ofFail(OrderCancelErrorCode.SALE_ORDER_GENERATE_FORBID_CLOSE);
            }
            // 将子单信息添加到作废记录中
            allSubBill.forEach(i -> {
                BizOrderCancelFlowRel cancelFlowRel = new BizOrderCancelFlowRel();
                cancelFlowRel.setIsMasterOrder(false);
                cancelFlowRel.setSourceOrderId(i.getOrderId());
                cancelFlowRel.setSourceOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
                cancelFlowRel.setSourceOrderCode(i.getOrderCode());
                cancelFlowRel.setSourceOrderStatus(i.getOrderStatus());
                flowRels.add(cancelFlowRel);
                masterAndSubIds.add(i.getOrderId());
            });
        } else {
            if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(purchaseBase.getSaleOrderType())
                    || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(purchaseBase.getSaleOrderType())) {
                return BaseResult.ofFail(OrderCancelErrorCode.SALE_ORDER_GENERATE_FORBID_CLOSE);
            }
        }
        // 校验下游单据
        checkDownOrders(masterAndSubIds, BizOrderOperateTypeEnum.CLOSED);
        // 如果可作废 生成作废记录
        BizOrderCancelFlowRel cancelFlowRel = new BizOrderCancelFlowRel();
        cancelFlowRel.setIsMasterOrder(true);
        cancelFlowRel.setSourceOrderId(sourceOrderId);
        cancelFlowRel.setSourceOrderType(sourceOrderType);
        cancelFlowRel.setSourceOrderCode(purchaseBase.getOrderCode());
        cancelFlowRel.setSourceOrderStatus(purchaseBase.getOrderStatus());
        flowRels.add(cancelFlowRel);
        BizOrderCancelFlow cancelFlow = new BizOrderCancelFlow();
        cancelFlow.setFlowRels(flowRels);
        return BaseResult.ofSuccess(cancelFlow);
    }


    /**
     * 采购订单源单发起：执行关闭-关闭源订单
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 订单类型
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.CLOSED, ids = "#sourceOrderId")
    public void doCloseOrder(Long sourceOrderId, Integer sourceOrderType, String operateName) {
        log.info("purchase doCloseOrder sourceOrderId = {} sourceOrderType = {}", sourceOrderId, sourceOrderType);
        // 自主作废不存在生成新采购订单，直接将状态更新为已关闭
        BizPurchaseOrderBase purchaseOrderBase = purchaseOrderService.checkAndGetOrder(sourceOrderId);
        Set<Long> masterAndSubIds = new HashSet<>();
        masterAndSubIds.add(sourceOrderId);
        if (BizSourceBillTypeEnum.MERGE.getValue().equals(purchaseOrderBase.getSaleOrderType())) {
            // 查询全部子单信息
            List<BizPurchaseOrderBase> allSubBill = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                    .eq(BizPurchaseOrderBase::getMasterOrderId, purchaseOrderBase.getOrderId()));
            List<Long> allSubBillIds = allSubBill.stream().map(BizPurchaseOrderBase::getOrderId).toList();
            masterAndSubIds.addAll(allSubBillIds);
            // 处理子单状态
            handleCloseSub(allSubBillIds, operateName, null);
        }
        // 待审批则取消审批
        cancelApproval(Lists.newArrayList(purchaseOrderBase), masterAndSubIds);
        // 修改母单的状态
        purchaseOrderService.updateOrdersStatus(Sets.newHashSet(sourceOrderId), BizOrderStatusEnum.CLOSED.getValue(), BizOrderOperateTypeEnum.CLOSED);
        // 关闭采购订单与下游单据
        updateStatusAndInvokeDownstream(Sets.newHashSet(sourceOrderId), BizOrderOperateTypeEnum.CLOSED, operateName, null, List.of());
    }


    /**
     * 遍历子单，判断：
     * 若下游没有已完成的入库单、付款申请单、费用报销单，则：已作废
     * 若下游有已完成的的入库单、付款申请单、费用报销单，则：已关闭
     *
     * @param allSubBillIds 子单ID集合
     */
    public void handleCloseSub(List<Long> allSubBillIds, String operateName, Integer originSourceOrderType) {
        if (CollUtil.isEmpty(allSubBillIds)) {
            return;
        }
        Set<Long> closeSubBillIds = new HashSet<>();
        Set<Long> cancelSubBillIds = new HashSet<>();
        for (Long subBillId : allSubBillIds) {
            BizOrderOperateTypeEnum operateTypeEnum = getDownOrderStatus(Lists.newArrayList(subBillId), BizOrderOperateTypeEnum.CLOSED);
            if (operateTypeEnum.isClose()) {
                closeSubBillIds.add(subBillId);
            } else {
                cancelSubBillIds.add(subBillId);
            }
        }
        if (CollUtil.isNotEmpty(closeSubBillIds)) {
            doCloseSubOrder(closeSubBillIds, operateName, originSourceOrderType);
        }
        if (CollUtil.isNotEmpty(cancelSubBillIds)) {
            doCancelSubOrder(cancelSubBillIds, operateName, originSourceOrderType);
        }
    }

    public void handleCloseMaster(List<Long> masterOrderIds) {
        // 查询母单的所有子单信息
        List<BizPurchaseOrderBase> allSubOrders = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                .in(BizPurchaseOrderBase::getMasterOrderId, masterOrderIds));
        Map<Long, List<BizPurchaseOrderBase>> allSubOrderMap = allSubOrders.stream().collect(Collectors.groupingBy(BizPurchaseOrderBase::getMasterOrderId));
        //母单 依据子单的状态变更
        Set<Long> cancelMasterOrderIds = new HashSet<>();
        Set<Long> closeMasterOrderIds = new HashSet<>();
        for (Map.Entry<Long, List<BizPurchaseOrderBase>> entry : allSubOrderMap.entrySet()) {
            List<BizPurchaseOrderBase> orderBases = entry.getValue();
            //若存在一个关闭子单，则母单关闭
            if (orderBases.stream().anyMatch(s -> s.getOrderStatus().equals(BizOrderStatusEnum.CLOSED.getValue()))) {
                closeMasterOrderIds.add(entry.getKey());
            } else if (orderBases.stream().allMatch(s -> s.getOrderStatus().equals(BizOrderStatusEnum.CANCELLED.getValue()))) {
                //若全为作废子单，则母单作废
                cancelMasterOrderIds.add(entry.getKey());
            }
        }
        // 批量作废母单
        if (CollUtil.isNotEmpty(cancelMasterOrderIds)) {
            purchaseOrderService.updateOrdersStatus(cancelMasterOrderIds, BizOrderStatusEnum.CANCELLED.getValue(), BizOrderOperateTypeEnum.CLOSED);
        }
        // 批量关闭母单
        if (CollUtil.isNotEmpty(closeMasterOrderIds)) {
            purchaseOrderService.updateOrdersStatus(closeMasterOrderIds, BizOrderStatusEnum.CLOSED.getValue(), BizOrderOperateTypeEnum.CLOSED);
        }
    }

    public void doCloseSubOrder(Set<Long> subBillIds, String operateName, Integer originSourceOrderType) {
        purchaseOrderService.updateOrdersStatus(subBillIds, BizOrderStatusEnum.CLOSED.getValue(), BizOrderOperateTypeEnum.CLOSED);
        // 关闭采购订单与下游单据
        updateStatusAndInvokeDownstream(subBillIds, BizOrderOperateTypeEnum.CLOSED, operateName, originSourceOrderType, List.of());
    }

    /**
     * 上游订单调用：执行关闭-关闭源订单
     *
     * @param purchaseBases 采购订单
     * @param purchaseIds   采购订单id
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.CLOSED, ids = "#purchaseIds")
    public void doCloseOrderBySupplyPlan(List<BizPurchaseOrderBase> purchaseBases, List<Long> purchaseIds, String operateName, Integer originSourceOrderType) {
        log.info("purchase doCloseOrderBySupplyPlan purchaseBases = {},purchaseIds = {} ", purchaseBases, purchaseIds);
        if (CollUtil.isEmpty(purchaseBases)) {
            log.warn("purchase doCloseOrderBySupplyPlan purchaseBases is Empty!");
            return;
        }
        List<BizPurchaseOrderBase> subBills = purchaseBases.stream().filter(BizPurchaseOrderBase::getSubBill).toList();
        // 母单及子单
        Set<Long> masterAndSubIds = new HashSet<>(purchaseIds);
        List<BizPurchaseOrderBase> masterAndSubOrders = new ArrayList<>(purchaseBases);
        if (CollUtil.isNotEmpty(subBills)) {
            // 合并的母单
            List<Long> masterIds = subBills.stream().map(BizPurchaseOrderBase::getMasterOrderId).distinct().toList();
            masterAndSubIds.addAll(masterIds);
            // 查询全部母单信息
            List<BizPurchaseOrderBase> masterOrders = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                    .in(BizPurchaseOrderBase::getOrderId, masterIds));
            masterAndSubOrders.addAll(masterOrders);
            // 查询母单的其他子单信息
            List<BizPurchaseOrderBase> otherSubBills = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                    .in(BizPurchaseOrderBase::getMasterOrderId, masterIds)
                    .notIn(BizPurchaseOrderBase::getOrderId, purchaseIds));
            Set<Long> otherSubBillIds = otherSubBills.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toSet());
            masterAndSubIds.addAll(otherSubBillIds);
            masterAndSubOrders.addAll(otherSubBills);
        }
        // 待审批则取消审批
        cancelApproval(masterAndSubOrders, masterAndSubIds);
        // 对单据状态进行分组
        Map<Integer, List<BizPurchaseOrderBase>> masterAndSubOrderMap = masterAndSubOrders.stream()
                .collect(Collectors.groupingBy(BizPurchaseOrderBase::getOrderStatus));
        // 未完成
        List<BizPurchaseOrderBase> unCompletedMasterAndSubOrders = masterAndSubOrderMap.get(BizOrderStatusEnum.UN_COMPLETED.getValue());
        if (CollUtil.isNotEmpty(unCompletedMasterAndSubOrders)) {
            Set<Long> unCompletedOrderIds = unCompletedMasterAndSubOrders.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toSet());
            purchaseOrderService.updateOrdersStatus(unCompletedOrderIds, BizOrderStatusEnum.CANCELLED.getValue(), BizOrderOperateTypeEnum.CLOSED);
        }
        // 执行中
        List<BizPurchaseOrderBase> executeMasterAndSubOrders = masterAndSubOrderMap.get(BizOrderStatusEnum.EXECUTE.getValue());
        if (CollUtil.isNotEmpty(executeMasterAndSubOrders)) {
            // 执行中是否存在合并单据的子单
            List<BizPurchaseOrderBase> executeSubOrders = executeMasterAndSubOrders.stream().filter(BizPurchaseOrderBase::getSubBill).toList();
            if (CollUtil.isEmpty(executeSubOrders)) {
                // 不是合并单据
                List<Long> executeOrderIds = executeMasterAndSubOrders.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toList());
                handleCloseSub(executeOrderIds, operateName, originSourceOrderType);
            } else {
                // 处理执行中的子单
                List<Long> executeSubOrderIds = executeSubOrders.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toList());
                handleCloseSub(executeSubOrderIds, operateName, originSourceOrderType);
                // 处理执行中的母单
                List<Long> masterOrderIds = executeSubOrders.stream().map(BizPurchaseOrderBase::getMasterOrderId).distinct().toList();
                handleCloseMaster(masterOrderIds);
            }
        }
    }

    /**
     * 若下游没有已完成的入库单、付款申请单、费用报销单，则：已作废
     * 若下游有已完成的的入库单、付款申请单、费用报销单，则：已关闭
     *
     * @param purchaseIds 采购单ID集合
     * @return {@link BizOrderOperateTypeEnum }
     */
    public BizOrderOperateTypeEnum getDownOrderStatus(List<Long> purchaseIds, BizOrderOperateTypeEnum operateTypeEnum) {
        // 入库单校验
        boolean entryCheckRevoke = entryCancelService.checkRevoke(purchaseIds, operateTypeEnum);
        if (entryCheckRevoke) {
            return BizOrderOperateTypeEnum.CLOSED;
        }
        // 付款申请单校验
        boolean paymentBillCheckRevoke = paymentApplyBillCancelService.checkCompletedRevoke(purchaseIds);
        if (paymentBillCheckRevoke) {
            return BizOrderOperateTypeEnum.CLOSED;
        }
        return BizOrderOperateTypeEnum.CANCEL;
    }

    private BaseResult<BizOrderCancelFlow> baseCheckClose(BizPurchaseOrderBase purchaseBases) {
        Integer orderStatus = purchaseBases.getOrderStatus();
        // 未完成、已完成、已作废、作废中、关闭中、已关闭状态的订单，点击关闭提示：所选单据不允许关闭：：即只有执行中单据可关闭
        if (!BizOrderStatusEnum.EXECUTE.getValue().equals(orderStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_CLOSE);
        }
        // 校验是否开启审批流且在审批中
        Long instanceId = purchaseBases.getInstanceId();
        if (BizCommonCheckUtils.isEnableApproval(instanceId)) {
            //若单据开启审批流时选择待审核的订单，点击关闭提示：待单据审核完成后才可以关闭
            if (ObjectUtil.equals(purchaseBases.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_APPROVE_FORBID_CLOSE);
            }
        }
        return null;
    }

    public Set<Long> getMergePurchaseIds(BizPurchaseOrderBase purchaseBase) {
        Set<Long> masterAndSubIds = new HashSet<>();
        masterAndSubIds.add(purchaseBase.getOrderId());
        if (BizSourceBillTypeEnum.MERGE.getValue().equals(purchaseBase.getSaleOrderType())) {
            // 查询全部子单信息
            List<BizPurchaseOrderBase> allSubBill =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .eq(BizPurchaseOrderBase::getMasterOrderId, purchaseBase.getOrderId()));
            List<Long> allSubBillIds = allSubBill.stream().map(BizPurchaseOrderBase::getOrderId).toList();
            masterAndSubIds.addAll(allSubBillIds);
        }
        return masterAndSubIds;
    }

    public void checkDownOrders(Set<Long> purchaseIds, BizOrderOperateTypeEnum operateTypeEnum) {
        // 校验下游单据
        // 1. 付款申请单
        paymentApplyBillCancelService.checkOrderCancel(purchaseIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), operateTypeEnum);
        // 2. 入库单
        if (BizOrderOperateTypeEnum.CANCEL.equals(operateTypeEnum)) {
            entryCancelService.checkInv(purchaseIds);
        }
        entryCancelService.checkOrderCancel(purchaseIds, operateTypeEnum);
    }

    /**
     * 待审批则取消审批
     *
     * @param masterAndSubOrders 主单和子单
     */
    public void cancelApproval(List<BizPurchaseOrderBase> masterAndSubOrders, Set<Long> masterAndSubIds) {
        List<BizPurchaseOrderBase> pendingPurchaseOrders = masterAndSubOrders.stream()
                .filter(p -> PcsFlowStateEnum.PENDING.getCode().equals(p.getFlowState())).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(pendingPurchaseOrders)) {
            List<Long> pendingPurchaseIds = pendingPurchaseOrders.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toList());
            processOperation.batchCancel(pendingPurchaseIds);
            // 更新审批状态
            purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                    .set(BizPurchaseOrderBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(BizPurchaseOrderBase::getOrderId, masterAndSubIds));
        }
    }

    /**
     * 校验采购订单据是否可撤回作废
     *
     * @param sourceOrderId 单据ID
     */
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#sourceOrderId")
    public BaseResult<Object> checkOrderRevokeCancel(Long sourceOrderId) {
        // 校验订单是否可作废
        BizPurchaseOrderBase purchaseBase = purchaseOrderService.checkAndGetOrder(sourceOrderId);
        // 基础校验
        // 只有作废中单据可进行撤回作废
        if (!BizOrderStatusEnum.TO_CANCEL.getValue().equals(purchaseBase.getOrderStatus())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ONLY_CANCELING_ORDER);
        }
        // 校验是否开启审批流且在审批中
        if (Objects.nonNull(purchaseBase.getInstanceId()) && !CommonConstants.ZERO_LONG.equals(purchaseBase.getInstanceId())
                && ObjectUtil.equals(purchaseBase.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_APPROVAL_REVOKE_CANCEL);
        }

//        List<BizOrderCancelFlowRel> flowRels = new ArrayList<>();
        // 校验是否是母单
        // 如果是母单则校验子单是否有销售订单生成的采购
        // 如果有则合并的母单不允许作废
        if (BizSourceBillTypeEnum.MERGE.getValue().equals(purchaseBase.getSaleOrderType())) {
            // 查询全部子单信息
            List<BizPurchaseOrderBase> allSubBill =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .eq(BizPurchaseOrderBase::getMasterOrderId, purchaseBase.getOrderId()));
            // 判断子单类型
            List<BizPurchaseOrderBase> saleGenerate = allSubBill.stream()
                    .filter(i -> BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(i.getSaleOrderType())
                            || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(i.getSaleOrderType())).toList();
            if (!saleGenerate.isEmpty()) {
                throw new ServiceException(OrderCancelErrorCode.SALE_GENERATE_NOT_REVOKE_CANCEL);
            }
            // 将子单信息添加到作废记录中
//            for (BizPurchaseOrderBase orderBase : allSubBill) {
//                BizOrderCancelFlowRel cancelFlowRel = new BizOrderCancelFlowRel();
//                cancelFlowRel.setIsMasterOrder(false);
//                cancelFlowRel.setSourceOrderId(orderBase.getOrderId());
//                cancelFlowRel.setSourceOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
//                cancelFlowRel.setSourceOrderCode(orderBase.getOrderCode());
//                cancelFlowRel.setSourceOrderStatus(orderBase.getOrderStatus());
//                flowRels.add(cancelFlowRel);
//            }
        } else {
            if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(purchaseBase.getSaleOrderType())
                    || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(purchaseBase.getSaleOrderType())) {
                throw new ServiceException(OrderCancelErrorCode.SALE_GENERATE_NOT_REVOKE_CANCEL);
            }
        }
//        // 如果可作废 生成作废记录
//        BizOrderCancelFlowRel cancelFlowRel = new BizOrderCancelFlowRel();
//        cancelFlowRel.setIsMasterOrder(true);
//        cancelFlowRel.setSourceOrderId(sourceOrderId);
//        cancelFlowRel.setSourceOrderType(sourceOrderType);
//        cancelFlowRel.setSourceOrderCode(purchaseBase.getOrderCode());
//        cancelFlowRel.setSourceOrderStatus(purchaseBase.getOrderStatus());
//        flowRels.add(cancelFlowRel);
//        BizOrderCancelFlow cancelFlow = new BizOrderCancelFlow();
//        cancelFlow.setFlowRels(flowRels);
        return BaseResult.ofSuccess();
    }

    /**
     * 校验采购订单据是否可撤回关闭
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     */
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#sourceOrderId")
    public BaseResult<Object> checkOrderRevokeClose(Long sourceOrderId, Integer sourceOrderType) {
        // 校验订单是否可作废
        BizPurchaseOrderBase purchaseBase = purchaseOrderService.checkAndGetOrder(sourceOrderId);
        // 只有作废中单据可进行撤回作废
        if (!BizOrderStatusEnum.TO_CLOSE.getValue().equals(purchaseBase.getOrderStatus())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ONLY_CLOSING_ORDER);
        }
        // 校验是否开启审批流且在审批中
        if (Objects.nonNull(purchaseBase.getInstanceId()) && !CommonConstants.ZERO_LONG.equals(purchaseBase.getInstanceId())
                && ObjectUtil.equals(purchaseBase.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_APPROVAL_REVOKE_CLOSE);
        }

//        List<BizOrderCancelFlowRel> flowRels = new ArrayList<>();
        // 校验是否是母单
        // 如果是母单则校验子单是否有销售订单生成的采购
        // 如果有则合并的母单不允许作废
        if (BizSourceBillTypeEnum.MERGE.getValue().equals(purchaseBase.getSaleOrderType())) {
            // 查询全部子单信息
            List<BizPurchaseOrderBase> allSubBill =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .eq(BizPurchaseOrderBase::getMasterOrderId, purchaseBase.getOrderId()));
            // 判断子单类型
            List<BizPurchaseOrderBase> saleGenerate = allSubBill.stream()
                    .filter(i -> BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(i.getSaleOrderType())
                            || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(i.getSaleOrderType())).toList();
            if (!saleGenerate.isEmpty()) {
                throw new ServiceException(OrderCancelErrorCode.SALE_GENERATE_NOT_REVOKE_CLOSE);
            }
            // 将子单信息添加到作废记录中
//            for (BizPurchaseOrderBase orderBase : allSubBill) {
//                BizOrderCancelFlowRel cancelFlowRel = new BizOrderCancelFlowRel();
//                cancelFlowRel.setIsMasterOrder(false);
//                cancelFlowRel.setSourceOrderId(orderBase.getOrderId());
//                cancelFlowRel.setSourceOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
//                cancelFlowRel.setSourceOrderCode(orderBase.getOrderCode());
//                cancelFlowRel.setSourceOrderStatus(orderBase.getOrderStatus());
//                flowRels.add(cancelFlowRel);
//            }
        } else {
            if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(purchaseBase.getSaleOrderType())
                    || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(purchaseBase.getSaleOrderType())) {
                throw new ServiceException(OrderCancelErrorCode.SALE_GENERATE_NOT_REVOKE_CLOSE);
            }
        }
//        // 如果可作废 生成作废记录
//        BizOrderCancelFlowRel cancelFlowRel = new BizOrderCancelFlowRel();
//        cancelFlowRel.setIsMasterOrder(true);
//        cancelFlowRel.setSourceOrderId(sourceOrderId);
//        cancelFlowRel.setSourceOrderType(sourceOrderType);
//        cancelFlowRel.setSourceOrderCode(purchaseBase.getOrderCode());
//        cancelFlowRel.setSourceOrderStatus(purchaseBase.getOrderStatus());
//        flowRels.add(cancelFlowRel);
//        BizOrderCancelFlow cancelFlow = new BizOrderCancelFlow();
//        cancelFlow.setFlowRels(flowRels);
        return BaseResult.ofSuccess();
    }

    /**
     * 采购订单撤回作废
     *
     * @param purchaseBases       采购订单列表
     * @param purchaseIds         采购订单ID列表
     * @param messageBillRespList 消息单列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void doRevokeBySupplyPlan(List<BizPurchaseOrderBase> purchaseBases, List<Long> purchaseIds, List<MessageBillResp> messageBillRespList) {
        if (CollUtil.isEmpty(purchaseBases)) {
            return;
        }
        // 未实存在途关闭：供货计划撤回将物理删除订单，删除前登记在途关闭 Saga（动作 13）。
        // 本链不登记入库冲销（订单尚未收货），无前置等待
        closePurchaseTransit(purchaseBases, List.of());
        // 删除产品信息
        bizPurchaseOrderProductService.deleteByPurchaseId(purchaseIds, true);
        // 删除费用信息
        costService.deleteByBillIds(purchaseIds);
        // 删除交易信息
        bizPurchaseOrderTradeService.deleteByPurchaseIds(purchaseIds);
        // 删除财务信息
        bizPurchaseOrderFinanceService.deleteByPurchaseIds(purchaseIds);
        // 删除付款计划
        bizPurchaseOrderPaymentService.deleteByPurchaseIds(purchaseIds);
        // 删除附件信息
        sysFileService.deleteFileByObjIds(purchaseIds);
        // 删除物流信息
        bizPurchaseOrderLogisticsService.deleteByPurchaseIds(purchaseIds);
        // 删除附件
        sysFileService.deleteFileByObjIds(purchaseIds);
        // todo 删除合同附件
        // 下游单据的父级id进行调整
        wmsOrderTraceService.updateChildTraceParentId(purchaseIds);
        // 删除溯源记录
        wmsOrderTraceService.delete(purchaseIds);
        // 删除备注信息
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(purchaseIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        // 删除当前单据
        baseMapper.physicsDeleteBatchIds(purchaseIds);
        // 增加删除的信息
        purchaseBases.forEach(p -> messageBillRespList.add(new MessageBillResp(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), p.getPreparedBy(), p.getOrderCode())));
    }
}
