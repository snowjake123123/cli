package com.huake.erp.wms.service.change;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Sets;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.dao.WmsOutboundDeliveryBaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.service.WmsInvoiceProductService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.WmsOutboundDeliveryProductService;
import com.huake.erp.wms.service.cancel.WmsSettlementCancelService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 出库单作废服务实现类
 *
 * @author xiaokang
 * @since 2024-11-13
 */
@Service
@Slf4j
public class WmsOutboundDeliveryChangeService extends ServiceImpl<WmsOutboundDeliveryBaseMapper, WmsOutboundDeliveryBase> {
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsSettlementCancelService settlementCancelService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsOutboundDeliveryProductService outboundDeliveryProductService;
    @Resource
    private WmsOutboundDeliveryBaseService outboundDeliveryBaseService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsInvoiceProductService invoiceProductService;

    /**
     * 出库单冻结+下游
     *
     * @param orderIdList 拣配包装单单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(List<Long> orderIdList, Integer sourceBillType) {
        log.info("出库单冻结 orderIdList = {} sourceBillType = {}", orderIdList, sourceBillType);
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }
        List<WmsOutboundDeliveryBase> outboundDeliveryBases = getOutboundListBySourceBillIds(orderIdList, sourceBillType);
        List<Long> outBoundBillIds = outboundDeliveryBases.stream().map(WmsOutboundDeliveryBase::getBillId).toList();
        if (CollUtil.isEmpty(outBoundBillIds)) {
            log.info("出库单冻结->未找到对应出库单");
            return;
        }
        LambdaUpdateWrapper<WmsOutboundDeliveryBase> orderUpdateWrapper = new LambdaUpdateWrapper<WmsOutboundDeliveryBase>()
                .set(WmsOutboundDeliveryBase::getOrderFreezeStatus, true)
                .in(WmsOutboundDeliveryBase::getBillId, outBoundBillIds);
        super.update(orderUpdateWrapper);

        // 冻结下游单据
        log.error("出库单冻结->下游单据 orderIds = {}", outBoundBillIds);
        settlementCancelService.freezeOrderWithBackward(Sets.newHashSet(outBoundBillIds));
    }


    /**
     * 出库单解冻
     *
     * @param orderIdList 销售订单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(List<Long> orderIdList, Integer sourceBillType) {
        log.info("出库单解冻 orderIdList = {} sourceBillType = {}", orderIdList, sourceBillType);
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }
        List<WmsOutboundDeliveryBase> outboundDeliveryBases = getOutboundListBySourceBillIds(orderIdList, sourceBillType);
        List<Long> outBoundBillIds = outboundDeliveryBases.stream().map(WmsOutboundDeliveryBase::getBillId).toList();
        if (CollUtil.isEmpty(outBoundBillIds)) {
            log.info("出库单解冻->未找到对应出库单");
            return;
        }
        LambdaUpdateWrapper<WmsOutboundDeliveryBase> orderUpdateWrapper = new LambdaUpdateWrapper<WmsOutboundDeliveryBase>()
                .set(WmsOutboundDeliveryBase::getOrderFreezeStatus, false)
                .in(WmsOutboundDeliveryBase::getBillId, outBoundBillIds);
        super.update(orderUpdateWrapper);

        // 解冻下游单据
        log.error("出库单解冻->下游单据 orderIdList = {}", outBoundBillIds);
        settlementCancelService.unFreezeOrderWithBackward(Sets.newHashSet(outBoundBillIds));
    }


    /**
     * 出库单变更
     */
    @Transactional(rollbackFor = Exception.class)
    public void changeOrder(Long saleId, List<MessagePushParamVo> pushList, BizOrderChangeParamVo param) {
        Integer saleType = param.getSourceOrderType();
        List<WmsOutboundDeliveryProduct> products = outboundDeliveryProductService.list(new LambdaQueryWrapper<WmsOutboundDeliveryProduct>()
                .eq(WmsOutboundDeliveryProduct::getSaleOrderId, saleId)
                .eq(WmsOutboundDeliveryProduct::getSaleOrderType, saleType));
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<Long> idList = products.stream().map(WmsOutboundDeliveryProduct::getBillId).toList();
        List<WmsOutboundDeliveryBase> outboundDeliveryBases = listByIds(idList);
        if (CollUtil.isEmpty(outboundDeliveryBases)) {
            log.info("出库单变更->未找到对应出库单");
            return;
        }
        // 待审核的取消审核
        List<Long> pendingIdList = outboundDeliveryBases.stream()
                .filter(item -> Objects.equals(item.getApprovalStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsOutboundDeliveryBase::getBillId).toList();
        if (CollUtil.isNotEmpty(pendingIdList)) {
            processOperation.batchCancel(pendingIdList);
            update(new LambdaUpdateWrapper<WmsOutboundDeliveryBase>()
                    .set(WmsOutboundDeliveryBase::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .set(WmsOutboundDeliveryBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .in(WmsOutboundDeliveryBase::getBillId, pendingIdList)
            );
            outboundDeliveryBases = outboundDeliveryBases.stream().peek(r -> {
                if (pendingIdList.contains(r.getBillId())) {
                    r.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
                    r.setApprovalStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
                }
            }).toList();
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        Integer billTypeValue = BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue();
        String billType = i18nConverter.convertConstant(billTypeValue, locale);
        String changeSourceBillType = i18nConverter.convertConstant(param.getSourceOrderType(), locale);
        List<WmsOutboundDeliveryBase> unCompletedOrders = outboundDeliveryBases.stream()
                .filter(e -> Objects.equals(e.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())).toList();
        if (CollUtil.isNotEmpty(unCompletedOrders)) {
            List<Long> ids = unCompletedOrders.stream().map(WmsOutboundDeliveryBase::getBillId).toList();
            outboundDeliveryBaseService.removeByIds(ids);
            wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(ids, BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue());
            wmsOrderTraceService.delete(ids);
            buildMsgList(pushList, unCompletedOrders, MessageKeyEnum.ORDER_DELETE_MSG, billType, billTypeValue, param, changeSourceBillType);

        }
        List<WmsOutboundDeliveryBase> completedOrders = outboundDeliveryBases.stream()
                .filter(e -> Objects.equals(e.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())).toList();
        if (CollUtil.isEmpty(completedOrders)) {
            return;
        }
        List<Long> ids = completedOrders.stream().map(WmsOutboundDeliveryBase::getBillId).toList();
        List<WmsOutboundDeliveryProduct> outboundDeliveryProducts = products.stream()
                .filter(e -> ids.contains(e.getBillId()))
                .toList();
        if (CollUtil.isEmpty(outboundDeliveryProducts)) {
            return;
        }
        List<WmsInvoiceProduct> invoiceProducts = invoiceProductService.list(new LambdaQueryWrapper<WmsInvoiceProduct>()
                .eq(WmsInvoiceProduct::getSaleId, saleId)
                .eq(WmsInvoiceProduct::getSaleType, saleType));
        if (CollUtil.isEmpty(invoiceProducts)) {
            return;
        }
        Map<Long, WmsInvoiceProduct> invoiceProductMap = invoiceProducts.stream()
                .collect(Collectors.toMap(WmsInvoiceProduct::getSpuSnapshotId, Function.identity(),
                        (e1, e2) -> e1));
        List<Long> changeIds = new ArrayList<>();
        List<WmsOutboundDeliveryProduct> updateProducts = new ArrayList<>();
        outboundDeliveryProducts.forEach(e -> {
            WmsInvoiceProduct invoiceProduct = invoiceProductMap.get(e.getSpuSnapshotId());
            if (invoiceProduct == null) {
                return;
            }
            if (!NumberUtil.equals(e.getOrderNum(), invoiceProduct.getOrderNum())) {
                e.setOrderNum(invoiceProduct.getOrderNum());
                changeIds.add(e.getBillId());
            }
            e.setSalePreparedBy(invoiceProduct.getSalePreparedBy());
            e.setSalePreparedName(invoiceProduct.getSalePreparedName());
            updateProducts.add(e);
        });
        if (CollUtil.isNotEmpty(updateProducts)) {
            outboundDeliveryProductService.updateBatchById(updateProducts);
        }
        if (CollUtil.isNotEmpty(changeIds)) {
            buildMsgList(pushList, completedOrders.stream().filter(e ->
                            changeIds.contains(e.getBillId())).toList(),
                    MessageKeyEnum.ORDER_CHANGE_MSG, billType, billTypeValue, param, changeSourceBillType);
        }

    }

    private void buildMsgList(List<MessagePushParamVo> pushList,
                              List<WmsOutboundDeliveryBase> outboundDeliveryBases,
                              MessageKeyEnum messageKeyEnum, String billType,
                              Integer billTypeValue,
                              BizOrderChangeParamVo param,
                              String changeSourceBillType) {
        Map<Long, List<WmsOutboundDeliveryBase>> userOrderMap = outboundDeliveryBases.stream()
                .collect(Collectors.groupingBy(WmsOutboundDeliveryBase::getPreparedBy));
        userOrderMap.forEach((userId, orders) -> {
            String joined = CollUtil.join(orders.stream().map(WmsOutboundDeliveryBase::getBillCode).toList(), StrPool.COMMA);
            Object[] contentParams = {param.getPreparedName(), changeSourceBillType, param.getSourceOrderCode(),
                    billType, joined};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(CollUtil.toList(userId));
            pushParam.setBodyParam(bodyParam);
            List<MessageJumpParamVo> messageJumpParamVos = new ArrayList<>();
            messageJumpParamVos.add(new MessageJumpParamVo(param.getSourceOrderId(),
                    param.getSourceOrderType(), param.getSourceOrderCode(), param.getPreparedBy()));
            if (messageKeyEnum.getMsgKey().equals(MessageKeyEnum.ORDER_CHANGE_MSG.getMsgKey())) {
                orders.forEach(o -> messageJumpParamVos.add(new MessageJumpParamVo(o.getBillId(),
                        billTypeValue, o.getBillCode(), o.getPreparedBy())));
            }
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            pushList.add(new MessagePushParamVo(messageKeyEnum, pushParam));

        });
    }

    private List<WmsOutboundDeliveryBase> getOutboundListBySourceBillIds(List<Long> sourceBillIds, Integer sourceBillType) {
        LambdaQueryWrapper<WmsOutboundDeliveryBase> queryWrapper = new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .eq(WmsOutboundDeliveryBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(WmsOutboundDeliveryBase::getSourceBillType, sourceBillType)
                .in(WmsOutboundDeliveryBase::getSourceBillId, sourceBillIds);
        return list(queryWrapper);
    }


}
