package com.huake.erp.fms.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.fms.dao.FmsOutputInvoiceMapper;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.entity.FmsOutputRelApply;
import com.huake.erp.fms.service.FmsInvoicingApplicationService;
import com.huake.erp.fms.service.FmsOutputInvoiceService;
import com.huake.erp.fms.service.FmsOutputRelApplyService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2026-03-12
 */
@Service
@Slf4j
public class FmsOutputInvoiceChangeService extends ServiceImpl<FmsOutputInvoiceMapper, FmsOutputInvoice> {

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private I18nConverter i18nConverter;

    @Resource
    private FmsInvoicingApplicationService invoicingApplicationService;
    @Resource
    private FmsOutputInvoiceService fmsOutputInvoiceService;
    @Resource
    private FmsOutputRelApplyService fmsOutputRelApplyService;


    /**
     * 冻结所选中的销项发票
     *
     * @param saleIds
     * @param sourceOrderType
     */
    public void freezeOrderForSaleChange(Set<Long> saleIds, Integer sourceOrderType) {
        log.info("【销售订单变更】-销项发票冻结操作, 销售订单id列表： {}， 销售订单类型： {}", saleIds, sourceOrderType);
        if (CollUtil.isEmpty(saleIds)) {
            return;
        }
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .in(FmsOutputInvoice::getSaleOrderId, saleIds)
                .eq(FmsOutputInvoice::getSaleOrderType, sourceOrderType));
        if (CollUtil.isEmpty(fmsOutputInvoices)) {
            return;
        }
        for (FmsOutputInvoice fmsOutputInvoice : fmsOutputInvoices) {
            Integer freezeFrequency = fmsOutputInvoice.getFreezeFrequency();
            AtomicInteger atomicInteger = new AtomicInteger(freezeFrequency);
            fmsOutputInvoice.setFreezeFrequency(atomicInteger.incrementAndGet());
            fmsOutputInvoice.setOrderFreezeStatus(Boolean.TRUE);
        }
        updateBatchById(fmsOutputInvoices);
    }

    /**
     * 解冻所选的销项发票
     *
     * @param applicationIds
     */
    public void unFreezeOrderForSaleChange(Set<Long> saleIds, Integer sourceOrderType) {
        log.info("【销售订单变更】-销项发票解冻操作, 销售订单id列表： {}， 销售订单类型： {}", saleIds, sourceOrderType);
        if (CollUtil.isEmpty(saleIds)) {
            return;
        }
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .in(FmsOutputInvoice::getSaleOrderId, saleIds)
                .eq(FmsOutputInvoice::getSaleOrderType, sourceOrderType));
        if (CollUtil.isEmpty(fmsOutputInvoices)) {
            return;
        }
        for (FmsOutputInvoice fmsOutputInvoice : fmsOutputInvoices) {
            Integer freezeFrequency = fmsOutputInvoice.getFreezeFrequency();
            if (freezeFrequency == 1) {
                fmsOutputInvoice.setOrderFreezeStatus(Boolean.FALSE);
            }
            AtomicInteger atomicInteger = new AtomicInteger(freezeFrequency);
            fmsOutputInvoice.setFreezeFrequency(atomicInteger.decrementAndGet());
        }
        updateBatchById(fmsOutputInvoices);
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeOrderForSaleChange(BizSaleChangeReqVo reqVo, BizOrderChangeParamVo param) {
        // 查询出关联的销项发票
        Long saleOrderId = reqVo.getSaleOrderId();
        Integer saleOrderType = reqVo.getSaleOrderType();
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .eq(FmsOutputInvoice::getSaleOrderId, saleOrderId)
                .eq(FmsOutputInvoice::getSaleOrderType, saleOrderType));

        if (CollUtil.isEmpty(fmsOutputInvoices)) {
            return;
        }

        // 一个销售订单只对应一条销项发票，因此此处直接取第一条数据
        FmsOutputInvoice fmsOutputInvoice = fmsOutputInvoices.get(0);

        // 若销售订单的开票状态为未开票，则销项发票列表中该销售订单的记录物理删除（同步触发开票申请单侧的物理删除）
        if (fmsOutputInvoice.getInvoicedAmount() != null && fmsOutputInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) == 0) {
            fmsOutputInvoiceService.delOutInvoices(fmsOutputInvoices.stream().map(FmsOutputInvoice::getInvoiceId).collect(Collectors.toList()));

            // 删除对应的开票申请单
            List<FmsOutputRelApply> relApplyList = fmsOutputRelApplyService.getRelApplyByInvoiceId(fmsOutputInvoice.getInvoiceId());
            if (CollUtil.isNotEmpty(relApplyList)) {
                // 删除对应的开票申请单
                List<Long> relApplicationIds = relApplyList.stream().map(FmsOutputRelApply::getInvoicingApplicationId).distinct().toList();
                invoicingApplicationService.delete(relApplicationIds);
                // 删除对应的开票申请单与销项发票的关系
                fmsOutputRelApplyService.deleteByInvoiceIds(relApplicationIds);
            }
        } else {
            // 销项发票列表该销售订单编号前标记：【异常】
            // 相关单据打变更标识，然后用户开票时候，重新查询对应销售订单的产品和费用信息
            fmsOutputInvoice.setIsAbnormal(1);
            fmsOutputInvoice.setIsSourceChanged(1);
            updateById(fmsOutputInvoice);

            // 并发提醒消息给销项发票的关联的销售订单的制单人和销项发票的开票人
            // 消息模版：【单据异常】因{逆向流程发起人}发起{单据类型}{单据编号}{逆向类型}，关联的销项发票已标记异常，请处理！
            MessagePushParam messagePushParam = new MessagePushParam();
            MessageBodyParam bodyParam = new MessageBodyParam();

            messagePushParam.setToIds(CollUtil.newHashSet(fmsOutputInvoice.getInvoiceBy(), fmsOutputInvoice.getSaleOrderCreateBy()));
            messagePushParam.setOrgId(fmsOutputInvoice.getOrgId());
            messagePushParam.setTenantId(fmsOutputInvoice.getTenantId());
            // 消息体占位符
            Object[] contentParams = {param.getPreparedName(), BizSourceBillTypeEnum.getDescByValue(saleOrderType), fmsOutputInvoice.getSaleOrderCode(),
                    BizOrderOperateTypeEnum.CHANGE.getOperateType()};
            bodyParam.setContentParams(contentParams);
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(
                    messagePushParam.addMessageJump(fmsOutputInvoice.getInvoiceId(), BizSourceBillTypeEnum.OUTPUT_INVOICE, fmsOutputInvoice.getSaleOrderCode(), fmsOutputInvoice.getInvoiceBy()));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.OUTPUT_INVOICE_FOR_SALES_ORDER_CANCEL, messagePushParam);
        }
    }


    public void checkRevoke(Long sourceOrderId, Integer sourceOrderType) {
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .eq(FmsOutputInvoice::getSaleOrderId, sourceOrderId)
                .eq(FmsOutputInvoice::getSaleOrderType, sourceOrderType)
                .eq(FmsOutputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(fmsOutputInvoices)) {
            return;
        }
        for (FmsOutputInvoice fmsInputInvoice : fmsOutputInvoices) {
            if (fmsInputInvoice.getInvoicedAmount() != null && fmsInputInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) > 0) {
                throw new ServiceException(FmsErrorCode.ORDER_REVOKE_CHECK_INVOICE_ERROR);
            }
        }
    }
}
