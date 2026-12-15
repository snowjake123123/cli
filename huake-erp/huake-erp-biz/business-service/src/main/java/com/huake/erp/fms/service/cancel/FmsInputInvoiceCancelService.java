package com.huake.erp.fms.service.cancel;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.fms.dao.FmsInputInvoiceMapper;
import com.huake.erp.fms.entity.FmsInputInvoice;
import com.huake.erp.fms.service.FmsConfirmedInvoiceInfoService;
import com.huake.erp.fms.service.FmsExpenseApplyItemService;
import com.huake.erp.fms.service.FmsInputInvoiceRelationOrderService;
import com.huake.erp.fms.service.FmsInputInvoiceService;
import com.huake.erp.fms.service.FmsOutputInvoiceInfoService;
import com.huake.erp.fms.service.FmsOutputInvoiceRelationOrderCostService;
import com.huake.erp.fms.service.FmsOutputInvoiceRelationOrderProductService;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 进项发票作废服务类
 *
 * @author jiangzc
 * @since 2024-11-11
 */
@Service
@Slf4j
public class FmsInputInvoiceCancelService extends ServiceImpl<FmsInputInvoiceMapper, FmsInputInvoice> {

    @Resource
    private FmsInputInvoiceService fmsInputInvoiceService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private FmsInputInvoiceRelationOrderService inputInvoiceRelationOrderService;
    @Resource
    private FmsOutputInvoiceInfoService outputInvoiceInfoService;
    @Resource
    private FmsOutputInvoiceRelationOrderProductService relationOrderProductService;
    @Resource
    private FmsOutputInvoiceRelationOrderCostService relationOrderCostService;
    @Resource
    private FmsConfirmedInvoiceInfoService confirmedInvoiceInfoService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private FmsInputInvoiceService inputInvoiceService;
    @Resource
    private FmsExpenseApplyItemService expenseApplyItemService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;

    /**
     * 冻结进项发票
     *
     * @param relationOrderIds  关联订单id列表
     * @param relationOrderType 关联订单类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(Set<Long> relationOrderIds, Integer relationOrderType) {
        log.info("进项发票冻结, 上游单据id：{}, 上游单据类型：{}", relationOrderIds, relationOrderType);
        List<Integer> orderTypes = Arrays.asList(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(),
                BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue(),
                BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
        if (CollUtil.isEmpty(relationOrderIds)) {
            return;
        }
        if (orderTypes.contains(relationOrderType)) {
            // 根据关联订单id 及关联订单类型
            // 根据采购订单获取当前 对应的进项发票
            List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                    .in(FmsInputInvoice::getRelOrderId, relationOrderIds)
                    .eq(FmsInputInvoice::getRelOrderType, relationOrderType)
                    .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue()));
            if (CollUtil.isNotEmpty(fmsInputInvoices)) {
                fmsInputInvoices.forEach(fmsInputInvoice -> {
                    Integer freezeFrequency = fmsInputInvoice.getFreezeFrequency();
                    AtomicInteger atomicInteger = new AtomicInteger(freezeFrequency);
                    fmsInputInvoice.setFreezeFrequency(atomicInteger.incrementAndGet());
                    fmsInputInvoice.setOrderFreezeStatus(Boolean.TRUE);
                });
                updateBatchById(fmsInputInvoices);
            }
        } else {
            log.warn("进项发票冻结,不支持的类型：{}", relationOrderType);
        }

    }


    /**
     * 进项发票取消冻结
     *
     * @param relationOrderIds  关联订单id列表
     * @param relationOrderType 关联订单类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrder(Set<Long> relationOrderIds, Integer relationOrderType) {
        log.info("进项发票解冻, 上游单据id：{}, 上游单据类型：{}", relationOrderIds, relationOrderType);
        List<Integer> orderTypes = Arrays.asList(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(),
                BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue(),
                BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
        if (CollUtil.isEmpty(relationOrderIds)) {
            return;
        }
        if (orderTypes.contains(relationOrderType)) {
            // 需要通过单据类型进行区分 采购订单、物流结算单及费用报销单
            List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                    .in(FmsInputInvoice::getRelOrderId, relationOrderIds)
                    .eq(FmsInputInvoice::getRelOrderType, relationOrderType)
                    .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue()));
            if (CollUtil.isNotEmpty(fmsInputInvoices)) {
                for (FmsInputInvoice fmsInputInvoice : fmsInputInvoices) {
                    Integer freezeFrequency = fmsInputInvoice.getFreezeFrequency();
                    if (freezeFrequency == 1) {
                        fmsInputInvoice.setOrderFreezeStatus(Boolean.FALSE);
                    }
                    AtomicInteger atomicInteger = new AtomicInteger(freezeFrequency);
                    fmsInputInvoice.setFreezeFrequency(atomicInteger.decrementAndGet());
                }
                updateBatchById(fmsInputInvoices);
            }
        } else {
            log.warn("进项发票冻结,不支持的类型：{}", relationOrderType);
        }
    }

    /**
     * 进项发票作废
     *
     * @param relationOrderIds     关联订单id列表
     * @param relationOrderType    关联订单类型
     * @param operateName          逆向流程发起人
     * @param originSourceOrderType 发起逆向的源头销售订单类型（内销12/出口13）；采购订单自身发起时为null
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Set<Long> relationOrderIds, Integer relationOrderType, String operateName, Integer originSourceOrderType) {
        //根据orderIds查询对应的进项发票
        // 需要通过单据类型进行区分 采购订单、物流结算单及费用报销单
        if (CollUtil.isEmpty(relationOrderIds)) {
            return;
        }
        // 查看需要处理的 关联订单（未被作废的关联订单）
        // 需要通过单据类型进行区分 采购订单、物流结算单及费用报销单
        List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getRelOrderId, relationOrderIds)
                .eq(FmsInputInvoice::getRelOrderType, relationOrderType)
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue()));
        if (CollUtil.isNotEmpty(fmsInputInvoices)) {
            Map<Long, BizPurchaseOrderBase> purchaseOrderMap = loadPurchaseOrdersForMessage(fmsInputInvoices, relationOrderType, originSourceOrderType);
            for (FmsInputInvoice inputInvoice : fmsInputInvoices) {
                MessageOrderInfo orderInfo = resolveMessageOrderInfo(inputInvoice, originSourceOrderType, purchaseOrderMap);
                // 如果已开票金额为0，则漏极删除
                if (inputInvoice.getInvoicedAmount() != null && inputInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) == 0) {
                    // 删除对应的进项发票
                    fmsInputInvoiceService.delete(CollUtil.newArrayList(inputInvoice.getInvoiceId()));

                    // 发送删除消息给进项发票的制单人： 消息模板：【单据删除】因{逆向流程发起人}发起{单据类型}{单据编号}{逆向类型}，关联的进项发票删除，请知悉！
                    MessagePushParam messagePushParam = new MessagePushParam();
                    MessageBodyParam bodyParam = new MessageBodyParam();

                    messagePushParam.setToIds(CollUtil.newHashSet(inputInvoice.getReceiverId(), inputInvoice.getRelOrderCreateBy()));
                    messagePushParam.setOrgId(inputInvoice.getOrgId());
                    messagePushParam.setTenantId(inputInvoice.getTenantId());
                    // 消息体占位符
                    Object[] contentParams = {operateName, orderInfo.orderTypeDesc, orderInfo.orderCode,
                            BizOrderOperateTypeEnum.CANCEL.getOperateType()};
                    bodyParam.setContentParams(contentParams);
                    messagePushParam.setBodyParam(bodyParam);
                    messagePushParam.setMessageJumpParamVos(
                            messagePushParam.addMessageJump(inputInvoice.getRelOrderId(),
                                    BizSourceBillTypeEnum.getByValue(inputInvoice.getRelOrderType()), orderInfo.orderCode, inputInvoice.getCreateBy()));
                    MessagePushUtil.asyncPushMessage(MessageKeyEnum.INPUT_INVOICE_DELETE_FOR_REL_ORDER_REVOKE, messagePushParam);
                } else {
                    // 标记【异常】且置顶展示，【变更】
                    inputInvoice.setIsAbnormal(1);
                    inputInvoice.setIsCancel(1);
                    inputInvoice.setUpdateTime(new Date());
                    updateById(inputInvoice);

                    //发送消息给进项发票关联的采购订单的制单人和进项发票的收票人：消息模板：【单据异常】因{逆向流程发起人}发起{单据类型}{单据编号}{逆向类型}，关联的进项发票已标记异常，请处理！
                    MessagePushParam messagePushParam = new MessagePushParam();
                    MessageBodyParam bodyParam = new MessageBodyParam();

                    messagePushParam.setToIds(CollUtil.newHashSet(inputInvoice.getReceiverId(), inputInvoice.getRelOrderCreateBy()));
                    messagePushParam.setOrgId(inputInvoice.getOrgId());
                    messagePushParam.setTenantId(inputInvoice.getTenantId());
                    // 消息体占位符
                    Object[] contentParams = {operateName, orderInfo.orderTypeDesc, orderInfo.orderCode,
                            BizOrderOperateTypeEnum.CANCEL.getOperateType()};
                    bodyParam.setContentParams(contentParams);
                    messagePushParam.setBodyParam(bodyParam);
                    messagePushParam.setMessageJumpParamVos(
                            messagePushParam.addMessageJump(inputInvoice.getRelOrderId(),
                                    BizSourceBillTypeEnum.getByValue(inputInvoice.getRelOrderType()), orderInfo.orderCode, inputInvoice.getCreateBy()));
                    MessagePushUtil.asyncPushMessage(MessageKeyEnum.INPUT_INVOICE_FOR_REL_ORDER_CANCEL, messagePushParam);
                }
            }
        }
    }

    /**
     * 关联单据关闭
     *
     * @param relationOrders 关联单据
     */
    public void doCloseRelationOrder(Set<Long> relationOrderIds, Integer relationOrderType, String operateName, Integer originSourceOrderType) {
        // 需要通过单据类型进行区分 采购订单、物流结算单及费用报销单
        if (CollUtil.isEmpty(relationOrderIds)) {
            return;
        }
        // 需要通过单据类型进行区分 采购订单、物流结算单及费用报销单
        List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getRelOrderId, relationOrderIds)
                .eq(FmsInputInvoice::getRelOrderType, relationOrderType)
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue()));

        // 进项发票列表该采购订单编号前标记【异常】+置顶+发提醒消息给制单人和收票人
        // 关联单据编号前标记【关闭】
        if (CollUtil.isNotEmpty(fmsInputInvoices)) {
            Map<Long, BizPurchaseOrderBase> purchaseOrderMap = loadPurchaseOrdersForMessage(fmsInputInvoices, relationOrderType, originSourceOrderType);
            for (FmsInputInvoice inputInvoice : fmsInputInvoices) {
                MessageOrderInfo orderInfo = resolveMessageOrderInfo(inputInvoice, originSourceOrderType, purchaseOrderMap);
                // 标记【异常】且置顶展示，【变更】
                inputInvoice.setIsAbnormal(1);
                inputInvoice.setIsCancel(2);
                inputInvoice.setUpdateTime(new Date());
                updateById(inputInvoice);
                //发送消息给进项发票关联的采购订单的制单人和进项发票的收票人：消息模板：【单据异常】因{逆向流程发起人}发起{单据类型}{单据编号}{逆向类型}，关联的进项发票已标记异常，请处理！
                MessagePushParam messagePushParam = new MessagePushParam();
                MessageBodyParam bodyParam = new MessageBodyParam();

                messagePushParam.setToIds(CollUtil.newHashSet(inputInvoice.getReceiverId(), inputInvoice.getRelOrderCreateBy()));
                messagePushParam.setOrgId(inputInvoice.getOrgId());
                messagePushParam.setTenantId(inputInvoice.getTenantId());
                // 消息体占位符
                Object[] contentParams = {operateName, orderInfo.orderTypeDesc, orderInfo.orderCode,
                        BizOrderOperateTypeEnum.CLOSED.getOperateType()};
                bodyParam.setContentParams(contentParams);
                messagePushParam.setBodyParam(bodyParam);
                messagePushParam.setMessageJumpParamVos(
                        messagePushParam.addMessageJump(inputInvoice.getRelOrderId(),
                                BizSourceBillTypeEnum.getByValue(inputInvoice.getRelOrderType()), orderInfo.orderCode, inputInvoice.getCreateBy()));
                MessagePushUtil.asyncPushMessage(MessageKeyEnum.INPUT_INVOICE_FOR_REL_ORDER_CANCEL, messagePushParam);
            }
        }
    }

    /**
     * 消息展示的单据类型与编号：销售订单（内销/出口）逆向级联采购订单作废/关闭时展示销售订单信息，
     * 其余场景（采购订单自身发起、物流结算单等）展示进项发票的关联单据信息
     */
    private MessageOrderInfo resolveMessageOrderInfo(FmsInputInvoice inputInvoice, Integer originSourceOrderType,
                                                     Map<Long, BizPurchaseOrderBase> purchaseOrderMap) {
        if (purchaseOrderMap != null) {
            BizPurchaseOrderBase purchaseOrder = purchaseOrderMap.get(inputInvoice.getRelOrderId());
            if (purchaseOrder != null && StrUtil.isNotBlank(purchaseOrder.getSaleOrderCode())) {
                return new MessageOrderInfo(BizSourceBillTypeEnum.getDescByValue(originSourceOrderType), purchaseOrder.getSaleOrderCode());
            }
        }
        return new MessageOrderInfo(BizSourceBillTypeEnum.getDescByValue(inputInvoice.getRelOrderType()), inputInvoice.getRelOrderCode());
    }

    /**
     * 销售订单级联作废采购订单场景：按发票关联的采购订单批量加载采购订单（用于读取其销售订单引用）；
     * 非该场景返回null，不产生额外查询
     */
    private Map<Long, BizPurchaseOrderBase> loadPurchaseOrdersForMessage(List<FmsInputInvoice> fmsInputInvoices,
                                                                         Integer relationOrderType, Integer originSourceOrderType) {
        if (!BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(relationOrderType) || !isSalesOrderType(originSourceOrderType)) {
            return null;
        }
        List<Long> purchaseIds = fmsInputInvoices.stream()
                .map(FmsInputInvoice::getRelOrderId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (CollUtil.isEmpty(purchaseIds)) {
            return null;
        }
        return purchaseOrderService.listByIds(purchaseIds).stream()
                .collect(Collectors.toMap(BizPurchaseOrderBase::getOrderId, Function.identity(), (a, b) -> a));
    }

    private static boolean isSalesOrderType(Integer originSourceOrderType) {
        return BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(originSourceOrderType)
                || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(originSourceOrderType);
    }

    /**
     * 消息占位符用的单据类型描述与单据编号
     */
    private static final class MessageOrderInfo {
        private final String orderTypeDesc;
        private final String orderCode;

        private MessageOrderInfo(String orderTypeDesc, String orderCode) {
            this.orderTypeDesc = orderTypeDesc;
            this.orderCode = orderCode;
        }
    }
}
