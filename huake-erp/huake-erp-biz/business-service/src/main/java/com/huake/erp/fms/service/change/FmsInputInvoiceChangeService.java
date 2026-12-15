package com.huake.erp.fms.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsInputInvoiceMapper;
import com.huake.erp.fms.entity.FmsInputInvoice;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.service.FmsInputInvoiceService;
import com.huake.erp.fms.service.FmsInvoiceStubWriteOffDetailService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author jiangzc
 * @since 2026-03-02
 */

@Service
@Slf4j
public class FmsInputInvoiceChangeService extends ServiceImpl<FmsInputInvoiceMapper, FmsInputInvoice> {

    @Resource
    private FmsInputInvoiceService fmsInputInvoiceService;
    @Resource
    private FmsInvoiceStubWriteOffDetailService fmsInvoiceStubWriteOffDetailService;

    @Resource
    private SysExchangeRateService sysExchangeRateService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private I18nConverter i18nConverter;


    /**
     * 冻结进项发票 （供采购订单 变更使用）
     *
     * @param purchaseOrderIds 关联订单id列表
     */
    public void freezeOrderForPurchaseOrderChange(Set<Long> purchaseOrderIds) {
        log.info("采购订单变更引发进项发票冻结, 采购单据id：{}", purchaseOrderIds);
        if (CollUtil.isEmpty(purchaseOrderIds)) {
            return;
        }
        // 根据采购订单获取当前 对应的进项发票
        List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getRelOrderId, purchaseOrderIds)
                .eq(FmsInputInvoice::getRelOrderType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue()));

        if (fmsInputInvoices.isEmpty()) {
            return;
        }
        // 冻结进项发票
        fmsInputInvoices.forEach(fmsInputInvoice -> {
            Integer freezeFrequency = fmsInputInvoice.getFreezeFrequency();
            AtomicInteger atomicInteger = new AtomicInteger(freezeFrequency);
            fmsInputInvoice.setFreezeFrequency(atomicInteger.incrementAndGet());
            fmsInputInvoice.setOrderFreezeStatus(Boolean.TRUE);
        });
        updateBatchById(fmsInputInvoices);
    }

    /**
     * 进项发票取消冻结
     *
     * @param purchaseOrderIds 关联订单id列表
     */
    public void unFreezeOrderForPurchaseOrderChange(Set<Long> purchaseOrderIds) {
        log.info("采购订单取消变更 进项发票解冻, 采购单据id：{}", purchaseOrderIds);
        if (CollUtil.isEmpty(purchaseOrderIds)) {
            return;
        }
        // 根据采购订单获取当前 对应的进项发票
        List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getRelOrderId, purchaseOrderIds)
                .eq(FmsInputInvoice::getRelOrderType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue()));
        if (fmsInputInvoices.isEmpty()) {
            return;
        }

        for (FmsInputInvoice inputInvoice : fmsInputInvoices) {
            Integer freezeFrequency = inputInvoice.getFreezeFrequency();
            if (freezeFrequency == 1) {
                inputInvoice.setOrderFreezeStatus(Boolean.FALSE);
            }
            AtomicInteger atomicInteger = new AtomicInteger(freezeFrequency);
            inputInvoice.setFreezeFrequency(atomicInteger.decrementAndGet());
        }
        updateBatchById(fmsInputInvoices);
    }

    @Transactional(rollbackFor = Exception.class)
    public void changePurchaseOrder(List<Long> purchaseIds,
                                    List<MessagePushParamVo> pushList,
                                    BizOrderChangeParamVo param) {
        // 根据采购订单获取需要处理的单据
        if (CollUtil.isEmpty(purchaseIds)) {
            return;
        }
        // 根据采购订单获取当前 对应的进项发票
        List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getRelOrderId, purchaseIds)
                .eq(FmsInputInvoice::getRelOrderType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue()));
        if (fmsInputInvoices.isEmpty()) {
            return;
        }
        // 一个采购订单只能对应一条进项发票，因此此处直接取第一条数据即可
        FmsInputInvoice inputInvoice = fmsInputInvoices.get(0);

        // 如果已开票金额为0，则漏极删除
        if (inputInvoice.getInvoicedAmount() != null && inputInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) == 0) {
            // 删除对应的进项发票
            fmsInputInvoiceService.delete(CollUtil.newArrayList(inputInvoice.getInvoiceId()));

            // 发送删除消息给进项发票的制单人： 消息模板：【单据删除】因{逆向流程发起人}发起{单据类型}{单据编号}{逆向类型}，关联的进项发票删除，请知悉！
            MessagePushParam messagePushParam = new MessagePushParam();
            MessageBodyParam bodyParam = new MessageBodyParam();

            messagePushParam.setToIds(CollUtil.newArrayList(inputInvoice.getCreateBy(), inputInvoice.getRelOrderCreateBy()));
            messagePushParam.setOrgId(inputInvoice.getOrgId());
            messagePushParam.setTenantId(inputInvoice.getTenantId());
            // 消息体占位符
            Locale locale = UserLocaleContextHolder.getLocale();
            String billType = i18nConverter.convertConstant(inputInvoice.getRelOrderType(), locale);

            Object[] contentParams = {param.getPreparedName(), billType, inputInvoice.getRelOrderCode(),
                    BizOrderOperateTypeEnum.CHANGE.getOperateType()};
            bodyParam.setContentParams(contentParams);
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(
                    messagePushParam.addMessageJump(inputInvoice.getRelOrderId(),
                            BizSourceBillTypeEnum.getByValue(inputInvoice.getRelOrderType()), inputInvoice.getRelOrderCode(), inputInvoice.getCreateBy()));
            pushList.add(new MessagePushParamVo(MessageKeyEnum.INPUT_INVOICE_DELETE_FOR_REL_ORDER_REVOKE, messagePushParam));


        } else {
            // 标记【异常】且置顶展示，【变更】
            inputInvoice.setIsAbnormal(1);
            inputInvoice.setIsSourceChanged(1);
            inputInvoice.setUpdateTime(new Date());
            updateById(inputInvoice);

            // 发送消息给进项发票的收票人（发票人）、进项发票创建人及关联采购订单的制单人：
            // 消息模板：【单据异常】因{逆向流程发起人}发起{单据类型}{单据编号}{逆向类型}，关联的进项发票已标记异常，请处理！
            MessagePushParam messagePushParam = new MessagePushParam();
            MessageBodyParam bodyParam = new MessageBodyParam();

            // 缺陷：单据异常消息未推送给进项发票的收票人（发票人），补齐 receiverId
            messagePushParam.setToIds(CollUtil.newHashSet(inputInvoice.getReceiverId(), inputInvoice.getCreateBy(), inputInvoice.getRelOrderCreateBy()));
            messagePushParam.setOrgId(inputInvoice.getOrgId());
            messagePushParam.setTenantId(inputInvoice.getTenantId());
            // 消息体占位符
            Locale locale = UserLocaleContextHolder.getLocale();
            String billType = i18nConverter.convertConstant(inputInvoice.getRelOrderType(), locale);

            Object[] contentParams = {param.getPreparedName(), billType, inputInvoice.getRelOrderCode(),
                    BizOrderOperateTypeEnum.CHANGE.getOperateType()};
            bodyParam.setContentParams(contentParams);
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(
                    messagePushParam.addMessageJump(inputInvoice.getRelOrderId(),
                            BizSourceBillTypeEnum.getByValue(inputInvoice.getRelOrderType()), inputInvoice.getRelOrderCode(), inputInvoice.getCreateBy()));
            pushList.add(new MessagePushParamVo(MessageKeyEnum.INPUT_INVOICE_FOR_REL_ORDER_CANCEL, messagePushParam));
        }
    }


    public void doCheckRevokeBySourceOrderIdAndType(List<Long> sourceOrderIds, Integer value, Boolean isSelfRevoke) {
        // 本单相关联的进项发票
        List<FmsInputInvoice> asRelOrderInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getRelOrderId, sourceOrderIds)
                .eq(FmsInputInvoice::getRelOrderType, value)
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isNotEmpty(asRelOrderInvoices)) {
            for (FmsInputInvoice asRelOrderInvoice : asRelOrderInvoices) {
                if (asRelOrderInvoice.getInvoicedAmount() != null && asRelOrderInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) > 0) {
                    if (Boolean.TRUE.equals(isSelfRevoke)) {
                        throw new ServiceException(FmsErrorCode.ORDER_REVOKE_CHECK_INVOICE_ERROR);
                    }
                    throw new ServiceException(FmsErrorCode.ORDER_REVOKE_SOURCE_CHECK_INVOICE_ERROR);
                }
            }
        }

        // 本单作为过程单据生成的进项发票
        List<FmsInputInvoice> asSourceInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getSourceOrderId, sourceOrderIds)
                .eq(FmsInputInvoice::getSourceOrderType, value)
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(asSourceInvoices)) {
            return;
        }
        for (FmsInputInvoice asSourceInvoice : asSourceInvoices) {
            if (asSourceInvoice.getInvoicedAmount() != null && asSourceInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) > 0) {
                if (Boolean.TRUE.equals(isSelfRevoke)) {
                    throw new ServiceException(FmsErrorCode.ORDER_REVOKE_CHECK_INVOICE_ERROR);
                }
                throw new ServiceException(FmsErrorCode.ORDER_REVOKE_SOURCE_CHECK_INVOICE_ERROR);
            }
        }
    }

    public void doCheckBackBySourceOrderIdAndType(List<Long> sourceOrderIds, Integer value, Boolean isSelfRevoke) {
        // 本单相关联的进项发票
        List<FmsInputInvoice> asRelOrderInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getRelOrderId, sourceOrderIds)
                .eq(FmsInputInvoice::getRelOrderType, value)
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(asRelOrderInvoices)) {
            return;
        }
        for (FmsInputInvoice asRelOrderInvoice : asRelOrderInvoices) {
            if (asRelOrderInvoice.getInvoicedAmount() != null && asRelOrderInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) > 0) {
                if (Boolean.TRUE.equals(isSelfRevoke)) {
                    throw new ServiceException(FmsErrorCode.ORDER_BACK_CHECK_INVOICE_ERROR);
                }
                throw new ServiceException(FmsErrorCode.ORDER_BACK_SOURCE_CHECK_INVOICE_ERROR);
            }
        }

        // 本单作为过程单据生成的进项发票
        List<FmsInputInvoice> asSourceInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getSourceOrderId, sourceOrderIds)
                .eq(FmsInputInvoice::getSourceOrderType, value)
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(asSourceInvoices)) {
            return;
        }
        for (FmsInputInvoice asSourceInvoice : asSourceInvoices) {
            if (asSourceInvoice.getInvoicedAmount() != null && asSourceInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) > 0) {
                if (Boolean.TRUE.equals(isSelfRevoke)) {
                    throw new ServiceException(FmsErrorCode.ORDER_BACK_CHECK_INVOICE_ERROR);
                }
                throw new ServiceException(FmsErrorCode.ORDER_BACK_SOURCE_CHECK_INVOICE_ERROR);
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void revokeOrder(Set<Long> sourceOrderIds, Integer sourceOrderType) {
        // 根据采购订单获取当前 对应的进项发票
        // 查询关联的进项发票：同时匹配两种关联方式：
        // 1. 进项发票直接关联该源单（relOrderId = sourceOrderId）
        // 2. 进项发票由该源单下游生成（sourceOrderId = sourceOrderId），如：付款申请单 → 物流结算单 → 进项发票
        List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .and(wrapper -> wrapper
                        .nested(w -> w
                                .in(FmsInputInvoice::getRelOrderId, sourceOrderIds)
                                .eq(FmsInputInvoice::getRelOrderType, sourceOrderType))
                        .or()
                        .nested(w -> w
                                .in(FmsInputInvoice::getSourceOrderId, sourceOrderIds)
                                .eq(FmsInputInvoice::getSourceOrderType, sourceOrderType)))
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue()));
        if (fmsInputInvoices.isEmpty()) {
            return;
        }

        // 一个采购订单只能对应一条进项发票，因此此处直接取第一条数据即可
        for (FmsInputInvoice inputInvoice : fmsInputInvoices) {
            // 如果已开票金额为0，则逻辑删除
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
                Object[] contentParams = {SecurityUtil.getUser().getRealName(), BizSourceBillTypeEnum.getDescByValue(inputInvoice.getRelOrderType()), inputInvoice.getRelOrderCode(),
                        BizOrderOperateTypeEnum.REVOKE.getOperateType()};
                bodyParam.setContentParams(contentParams);
                messagePushParam.setBodyParam(bodyParam);
                messagePushParam.setMessageJumpParamVos(
                        messagePushParam.addMessageJump(inputInvoice.getRelOrderId(),
                                BizSourceBillTypeEnum.getByValue(inputInvoice.getRelOrderType()), inputInvoice.getRelOrderCode(), inputInvoice.getCreateBy()));
                MessagePushUtil.asyncPushMessage(MessageKeyEnum.INPUT_INVOICE_DELETE_FOR_REL_ORDER_REVOKE, messagePushParam);
            }
        }
    }

    public void doDeleteForPaymentBack(List<Long> upstreamOrderIds, Integer sourceOrderType, FmsPaymentBillBase paymentBillBase, String operateName) {
        log.info("付款单删除 对应未开票的进项发票 删除 start {}", paymentBillBase.getBillCode());
        // 根据采购订单获取当前 对应的进项发票
        List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getRelOrderId, upstreamOrderIds)
                .eq(FmsInputInvoice::getRelOrderType, sourceOrderType)
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue()));
        if (fmsInputInvoices.isEmpty()) {
            return;
        }
        for (FmsInputInvoice inputInvoice : fmsInputInvoices) {
            // 如果已开票金额为0，则逻辑删除
            if (inputInvoice.getInvoicedAmount() != null && inputInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) == 0) {
                // 删除对应的进项发票
                fmsInputInvoiceService.delete(CollUtil.newArrayList(inputInvoice.getInvoiceId()));

                // 发送删除消息给进项发票的制单人： 消息模板：【单据删除】因{逆向流程发起人}发起{单据类型}{单据编号}{逆向类型}，关联的进项发票删除，请知悉！
                MessagePushParam messagePushParam = new MessagePushParam();
                MessageBodyParam bodyParam = new MessageBodyParam();

                messagePushParam.setToIds(CollUtil.newHashSet(inputInvoice.getRelOrderId(), inputInvoice.getRelOrderCreateBy()));
                messagePushParam.setOrgId(inputInvoice.getOrgId());
                messagePushParam.setTenantId(inputInvoice.getTenantId());
                // 消息体占位符
                Object[] contentParams = {operateName, BizSourceBillTypeEnum.PAYMENT_BILL.getDesc(), paymentBillBase.getBillCode(),
                        "退回"};
                bodyParam.setContentParams(contentParams);
                messagePushParam.setBodyParam(bodyParam);
                messagePushParam.setMessageJumpParamVos(
                        messagePushParam.addMessageJump(inputInvoice.getInvoiceId(), BizSourceBillTypeEnum.INPUT_INVOICE, inputInvoice.getRelOrderCode(), inputInvoice.getCreateBy()));
                MessagePushUtil.asyncPushMessage(MessageKeyEnum.INPUT_INVOICE_DELETE_FOR_REL_ORDER_REVOKE, messagePushParam);
            }
        }
    }


    @Transactional(rollbackFor = Exception.class)
    public void writeOffOrder(Long sourceOrderId, Integer sourceOrderType, FmsPaymentBillBase bill, Boolean isAllSourceOrderRedFlushed) {

        List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .eq(FmsInputInvoice::getRelOrderId, sourceOrderId)
                .eq(FmsInputInvoice::getRelOrderType, sourceOrderType)
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue()));
        if (fmsInputInvoices.isEmpty()) {
            return;
        }

        if (Boolean.TRUE.equals(isAllSourceOrderRedFlushed)) {
            for (FmsInputInvoice inputInvoice : fmsInputInvoices) {
                // 如果已开票金额为0，则删除
                if (inputInvoice.getInvoicedAmount() != null && inputInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) == 0) {
                    // 删除对应的进项发票
                    fmsInputInvoiceService.delete(CollUtil.newArrayList(inputInvoice.getInvoiceId()));

                    // 发送删除消息给进项发票的制单人： 消息模板：【单据删除】因{逆向流程发起人}发起{单据类型}{单据编号}{逆向类型}，关联的进项发票删除，请知悉！
                    MessagePushParam messagePushParam = new MessagePushParam();
                    MessageBodyParam bodyParam = new MessageBodyParam();

                    messagePushParam.setToIds(CollUtil.newHashSet(inputInvoice.getRelOrderId(), inputInvoice.getRelOrderCreateBy()));
                    messagePushParam.setOrgId(inputInvoice.getOrgId());
                    messagePushParam.setTenantId(inputInvoice.getTenantId());
                    // 消息体占位符
                    Object[] contentParams = {SecurityUtil.getUser().getRealName(), BizSourceBillTypeEnum.PAYMENT_BILL.getDesc(), bill.getBillCode(),
                            "红冲"};
                    bodyParam.setContentParams(contentParams);
                    messagePushParam.setBodyParam(bodyParam);
                    messagePushParam.setMessageJumpParamVos(
                            messagePushParam.addMessageJump(bill.getBillId(), BizSourceBillTypeEnum.PAYMENT_BILL, bill.getBillCode(), bill.getCreateBy()));
                    MessagePushUtil.asyncPushMessage(MessageKeyEnum.INPUT_INVOICE_DELETE_FOR_REL_ORDER_REVOKE, messagePushParam);
                } else {
                    // 标记【异常】且置顶展示
                    inputInvoice.setIsAbnormal(1);
                    inputInvoice.setUpdateTime(new Date());
                    updateById(inputInvoice);

                    //发送消息给进项发票关联的采购订单的制单人和进项发票的收票人：消息模板：【单据异常】因{逆向流程发起人}发起{单据类型}{单据编号}{逆向类型}，关联的进项发票已标记异常，请处理！
                    MessagePushParam messagePushParam = new MessagePushParam();
                    MessageBodyParam bodyParam = new MessageBodyParam();

                    messagePushParam.setToIds(CollUtil.newHashSet(inputInvoice.getReceiverId(), inputInvoice.getRelOrderCreateBy()));
                    messagePushParam.setOrgId(inputInvoice.getOrgId());
                    messagePushParam.setTenantId(inputInvoice.getTenantId());
                    // 消息体占位符
                    Object[] contentParams = {SecurityUtil.getUser().getRealName(), BizSourceBillTypeEnum.PAYMENT_BILL.getDesc(), bill.getBillCode(),
                            "红冲"};
                    bodyParam.setContentParams(contentParams);
                    messagePushParam.setBodyParam(bodyParam);
                    messagePushParam.setMessageJumpParamVos(
                            messagePushParam.addMessageJump(bill.getBillId(), BizSourceBillTypeEnum.PAYMENT_BILL, bill.getBillCode(), bill.getCreateBy()));
                    MessagePushUtil.asyncPushMessage(MessageKeyEnum.INPUT_INVOICE_MARK_FOR_REL_ORDER_WRITE_OFF, messagePushParam);
                }
            }
        } else {
            // 源单部分红冲，只标记，不删除
            for (FmsInputInvoice inputInvoice : fmsInputInvoices) {
                // 标记【异常】且置顶展示
                inputInvoice.setIsAbnormal(1);
                updateById(inputInvoice);

                //发送消息给进项发票关联的采购订单的制单人和进项发票的收票人：消息模板：【单据异常】因{逆向流程发起人}发起{单据类型}{单据编号}{逆向类型}，关联的进项发票已标记异常，请处理！
                MessagePushParam messagePushParam = new MessagePushParam();
                MessageBodyParam bodyParam = new MessageBodyParam();

                messagePushParam.setToIds(CollUtil.newHashSet(inputInvoice.getReceiverId(), inputInvoice.getRelOrderCreateBy()));
                messagePushParam.setOrgId(inputInvoice.getOrgId());
                messagePushParam.setTenantId(inputInvoice.getTenantId());
                // 消息体占位符
                Object[] contentParams = {SecurityUtil.getUser().getRealName(), BizSourceBillTypeEnum.PAYMENT_BILL.getDesc(), bill.getBillCode(),
                        "红冲"};
                bodyParam.setContentParams(contentParams);
                messagePushParam.setBodyParam(bodyParam);
                messagePushParam.setMessageJumpParamVos(
                        messagePushParam.addMessageJump(bill.getBillId(), BizSourceBillTypeEnum.PAYMENT_BILL, bill.getBillCode(), bill.getCreateBy()));
                MessagePushUtil.asyncPushMessage(MessageKeyEnum.INPUT_INVOICE_MARK_FOR_REL_ORDER_WRITE_OFF, messagePushParam);
            }
        }

    }

}
