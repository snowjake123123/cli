package com.huake.erp.fms.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsOutputInvoiceMapper;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.entity.FmsOutputRelApply;
import com.huake.erp.fms.service.FmsConfirmedInvoiceInfoService;
import com.huake.erp.fms.service.FmsInvoicingApplicationService;
import com.huake.erp.fms.service.FmsOutputInvoiceInfoService;
import com.huake.erp.fms.service.FmsOutputInvoiceRelationOrderCostService;
import com.huake.erp.fms.service.FmsOutputInvoiceRelationOrderProductService;
import com.huake.erp.fms.service.FmsOutputInvoiceService;
import com.huake.erp.fms.service.FmsOutputRelApplyService;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 销项发票作废服务类
 *
 * @author jiangzc
 * @since 2024-11-11
 */
@Service
@Slf4j
public class FmsOutputInvoiceCancelService extends ServiceImpl<FmsOutputInvoiceMapper, FmsOutputInvoice> {


    @Resource
    private SysCodeRuleBillService codeRuleBillService;


    @Resource
    private FmsInvoicingApplicationService invoicingApplicationService;
    @Resource
    private FmsOutputInvoiceService fmsOutputInvoiceService;
    @Resource
    private FmsOutputRelApplyService fmsOutputRelApplyService;

    @Resource
    private FmsOutputInvoiceRelationOrderProductService relationOrderProductService;

    @Resource
    private FmsOutputInvoiceRelationOrderCostService relationOrderCostService;

    @Resource
    private FmsOutputInvoiceInfoService outputInvoiceInfoService;

    @Resource
    private FmsConfirmedInvoiceInfoService confirmedInvoiceInfoService;

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private WmsOrderTraceService orderTraceService;


    /**
     * 冻结所选中的销项发票
     *
     * @param saleId
     * @param sourceOrderType
     */
    public void freezeOrder(Long saleId, Integer sourceOrderType) {
        log.info("销项发票冻结操作, 销售订单id： {}", saleId);
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .eq(FmsOutputInvoice::getSaleOrderId, saleId)
                .eq(FmsOutputInvoice::getSourceOrderType, sourceOrderType));

        if (CollUtil.isEmpty(fmsOutputInvoices)) {
            return;
        }
        for (FmsOutputInvoice fmsOutputInvoice : fmsOutputInvoices) {
            Integer freezeFrequency = fmsOutputInvoice.getFreezeFrequency();
            AtomicInteger atomicInteger = new AtomicInteger(freezeFrequency);
            fmsOutputInvoice.setFreezeFrequency(atomicInteger.incrementAndGet());
            fmsOutputInvoice.setOrderFreezeStatus(Boolean.TRUE);
            updateBatchById(fmsOutputInvoices);
        }


    }

    /**
     * 解冻所选中的销项发票
     *
     * @param saleId
     * @param sourceOrderType
     */
    public void unFreezeOrder(Long saleId, Integer sourceOrderType) {
        log.info("销项发票解冻操作， 销售订单id {}", saleId);
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .eq(FmsOutputInvoice::getSaleOrderId, saleId)
                .eq(FmsOutputInvoice::getSourceOrderType, sourceOrderType));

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

    /**
     * @param saleId
     * @param saleOrderType
     * @param operateType
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelOrder(Long saleId, Integer saleOrderType, BizOrderOperateTypeEnum operateType, String createName) {
        log.info("销项发票相关操作，作废的销售订单id: {}, 销售订单类型 {}， 操作类型 {}", saleId, saleOrderType, operateType.getOperateType());
        if (operateType.equals(BizOrderOperateTypeEnum.CANCEL)) {
            // 查询对应的销项发票
            List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                    .eq(FmsOutputInvoice::getSaleOrderId, saleId)
                    .eq(FmsOutputInvoice::getSaleOrderType, saleOrderType));
            if (CollUtil.isEmpty(fmsOutputInvoices)) {
                return BaseResult.ofSuccess();
            }
            // 一个销售订单只对应一条销项发票，因此此处直接取第一条数据
            FmsOutputInvoice fmsOutputInvoice = fmsOutputInvoices.get(0);

            // 若销售订单的开票状态为未开票，则销项发票列表中该销售订单的记录物理删除（同步触发开票申请单侧的物理删除）
            if (fmsOutputInvoice.getInvoicedAmount() != null && fmsOutputInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) == 0) {
                fmsOutputInvoiceService.delOutInvoices(fmsOutputInvoices.stream().map(FmsOutputInvoice::getInvoiceId).collect(Collectors.toList()));

                // 删除对应的开票申请单关联关系
                List<FmsOutputRelApply> relApplyList = fmsOutputRelApplyService.getRelApplyByInvoiceId(fmsOutputInvoice.getInvoiceId());
                if (CollUtil.isNotEmpty(relApplyList)) {
                    List<Long> relApplicationIds = relApplyList.stream().map(FmsOutputRelApply::getInvoicingApplicationId).distinct().toList();
                    invoicingApplicationService.delete(relApplicationIds);
                    // 删除对应的开票申请单与销项发票的关系
                    fmsOutputRelApplyService.deleteByInvoiceIds(relApplicationIds);
                }
                buildMessageAndSend(fmsOutputInvoice, saleOrderType, BizOrderOperateTypeEnum.CANCEL, MessageKeyEnum.OUTPUT_INVOICE_DELETE_FOR_SALES_ORDER_REVOKE, createName);
            } else {
                // 若销售订单的开票状态为部分开票、全部开票，则销项发票列表该销售订单编号前标记：【异常】
                fmsOutputInvoice.setIsAbnormal(1);
                fmsOutputInvoice.setIsCancel(BizOrderIsCancelEnum.CANCEL.getValue());
                updateById(fmsOutputInvoice);

                // 并发提醒消息给销项发票的关联的销售订单的制单人和销项发票的开票人
                // 消息模版：【单据异常】因{逆向流程发起人}发起{单据类型}{单据编号}{逆向类型}，关联的销项发票已标记异常，请处理！
                buildMessageAndSend(fmsOutputInvoice, saleOrderType, BizOrderOperateTypeEnum.CANCEL, MessageKeyEnum.OUTPUT_INVOICE_FOR_SALES_ORDER_CANCEL, createName);
            }
        } else if (operateType.equals(BizOrderOperateTypeEnum.REVOKE)) {
            // 查询对应的销项发票
            List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                    .eq(FmsOutputInvoice::getSaleOrderId, saleId)
                    .eq(FmsOutputInvoice::getSaleOrderType, saleOrderType));
            if (CollUtil.isEmpty(fmsOutputInvoices)) {
                return BaseResult.ofSuccess();
            }
            // 一个销售订单只对应一条销项发票，因此此处直接取第一条数据
            FmsOutputInvoice fmsOutputInvoice = fmsOutputInvoices.get(0);

            // 未开票 ：销项发票逻辑删除，发消息给制单人
            if (fmsOutputInvoice.getInvoicedAmount() != null && fmsOutputInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) == 0) {
                fmsOutputInvoiceService.delOutInvoices(fmsOutputInvoices.stream().map(FmsOutputInvoice::getInvoiceId).collect(Collectors.toList()));

                // 删除对应的开票申请单关联关系
                List<FmsOutputRelApply> relApplyList = fmsOutputRelApplyService.getRelApplyByInvoiceId(fmsOutputInvoice.getInvoiceId());
                if (CollUtil.isNotEmpty(relApplyList)) {
                    List<Long> relApplicationIds = relApplyList.stream().map(FmsOutputRelApply::getInvoicingApplicationId).distinct().toList();
                    // 删除对应的开票申请单与销项发票的关系
                    fmsOutputRelApplyService.deleteByInvoiceIds(relApplicationIds);
                }
                // 消息推送 消息模板：【单据删除】 因{撤回发起人}发起{撤回的销售订单单据类型}{撤回的销售订单单据编号}撤回，关联的销项发票已删除，请悉知；
                buildMessageAndSend(fmsOutputInvoice, saleOrderType, BizOrderOperateTypeEnum.REVOKE, MessageKeyEnum.OUTPUT_INVOICE_DELETE_FOR_SALES_ORDER_REVOKE, createName);

            }
        }
        return BaseResult.ofSuccess();
    }

    private static void buildMessageAndSend(FmsOutputInvoice fmsOutputInvoice, Integer saleOrderType, BizOrderOperateTypeEnum revoke,
                                            MessageKeyEnum outputInvoiceForSalesOrderCancel, String createName) {
        MessagePushParam messagePushParam = new MessagePushParam();
        MessageBodyParam bodyParam = new MessageBodyParam();

        messagePushParam.setToIds(CollUtil.newHashSet(fmsOutputInvoice.getInvoiceBy(), fmsOutputInvoice.getSaleOrderCreateBy()));
        messagePushParam.setOrgId(fmsOutputInvoice.getOrgId());
        messagePushParam.setTenantId(fmsOutputInvoice.getTenantId());
        // 消息体占位符
        Object[] contentParams = {createName, BizSourceBillTypeEnum.getDescByValue(saleOrderType), fmsOutputInvoice.getSaleOrderCode(),
                revoke.getOperateType()};
        bodyParam.setContentParams(contentParams);
        messagePushParam.setBodyParam(bodyParam);
        // 消息高亮显示的是销售订单编号(saleOrderCode)，billType 也是销售订单类型，billId 必须传销售订单主键(saleOrderId)，
        // 否则前端跳转 /authorize/access 时会拿销项发票 invoiceId 去销售订单表按主键 count，误报"所选数据不存在或已删除"
        messagePushParam.setMessageJumpParamVos(
                messagePushParam.addMessageJump(fmsOutputInvoice.getSaleOrderId(),
                        BizSourceBillTypeEnum.getByValue(saleOrderType), fmsOutputInvoice.getSaleOrderCode(), fmsOutputInvoice.getInvoiceBy()));
        MessagePushUtil.asyncPushMessage(outputInvoiceForSalesOrderCancel, messagePushParam);
    }


    public void doCloseOrder(Long saleId, Integer saleOrderType, String createName) {
        log.info("销项发票关闭操作，关闭的销售订单id: {}, 销售订单类型 {}", saleId, saleOrderType);
        // 销项发票列表该销售订单编号前标记【异常】+置顶+发提醒消息给制单人和开票人（不区分开票状态）
        // 查询对应的销项发票
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .eq(FmsOutputInvoice::getSaleOrderId, saleId)
                .eq(FmsOutputInvoice::getSaleOrderType, saleOrderType));
        if (CollUtil.isEmpty(fmsOutputInvoices)) {
            return;
        }
        // 一个销售订单只对应一条销项发票，因此此处直接取第一条数据
        FmsOutputInvoice fmsOutputInvoice = fmsOutputInvoices.get(0);
        // 销项发票列表该销售订单编号前标记：【异常】
        fmsOutputInvoice.setIsAbnormal(1);
        fmsOutputInvoice.setIsCancel(BizOrderIsCancelEnum.CLOSE.getValue());
        updateById(fmsOutputInvoice);

        // 并发提醒消息给销项发票的关联的销售订单的制单人和销项发票的开票人
        // 消息模版：【单据异常】因{逆向流程发起人}发起{单据类型}{单据编号}{逆向类型}，关联的销项发票已标记异常，请处理！
        buildMessageAndSend(fmsOutputInvoice, saleOrderType, BizOrderOperateTypeEnum.CLOSED, MessageKeyEnum.OUTPUT_INVOICE_FOR_SALES_ORDER_CANCEL, createName);

    }
}
