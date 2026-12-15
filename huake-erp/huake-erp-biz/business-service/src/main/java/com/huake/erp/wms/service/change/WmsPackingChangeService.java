package com.huake.erp.wms.service.change;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.MessageChangeUtil;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.dao.WmsPackingBaseMapper;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.service.PackingPickSagaService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsPackingOperationLockService;
import com.huake.erp.wms.service.WmsPackingProductService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 销售订单变更-拣配包装单适配实体类
 *
 * @author jiangzc
 * @since 2024-11-13
 */
@Service
@Slf4j
public class WmsPackingChangeService extends ServiceImpl<WmsPackingBaseMapper, WmsPackingBase> {
    @Resource
    private WmsPackingProductService packingProductService;
    @Resource
    private WmsDeclarationDocumentsChangeService declarationDocumentsChangeService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private ProcessOperation processOperation;

    @Resource
    private WmsOutboundDeliveryChangeService outboundDeliveryChangeService;
    @Resource
    private WmsOutQualityInspectionChangeService outQualityInspectionChangeService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsPackingOperationLockService packingOperationLockService;
    @Resource
    private PackingPickSagaService packingPickSagaService;


    /**
     * 根据出运计划单id冻结拣配包装单
     *
     * @param invoiceIds 出运计划单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Set<Long> invoiceIds) {
        log.info("WmsPackingCancelService::freezeOrderWithBackward: {}", invoiceIds);
        if (CollUtil.isEmpty(invoiceIds)) {
            return;
        }
        // 冻结拣配包装单相关单据
        update(new LambdaUpdateWrapper<WmsPackingBase>()
                .set(WmsPackingBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(WmsPackingBase::getSourceOrderId, invoiceIds));

        List<WmsPackingBase> wmsPackingBases =
                baseMapper.selectList(new LambdaQueryWrapper<WmsPackingBase>().in(WmsPackingBase::getSourceOrderId, invoiceIds));
        if (CollUtil.isEmpty(wmsPackingBases)) {
            return;
        }

        //引用下游单据
        List<Integer> orderStatus = Arrays.asList(BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue());
        List<Long> packingIds = wmsPackingBases.stream()
                .filter(item -> orderStatus.contains(item.getBillStatus()))
                .map(WmsPackingBase::getPackingId).distinct().collect(Collectors.toList());
        log.info("拣配包装单冻结数据，已完成的拣配包装单id：{}", packingIds);
        if (CollUtil.isNotEmpty(packingIds)) {
            // 冻结对应的拣配包装单id 冻结报关单证
            declarationDocumentsChangeService.freezeOrder(packingIds, BizSourceBillTypeEnum.PACKING_SHEET.getValue());
            // 冻结出库单
            outboundDeliveryChangeService.freezeOrderWithBackward(packingIds, BizSourceBillTypeEnum.PACKING_SHEET.getValue());
        }
        List<Long> allPackingIds = wmsPackingBases.stream().map(WmsPackingBase::getPackingId).toList();
        log.info("拣配包装单冻结数据，已完成或执行中的拣配包装单id：{}", allPackingIds);
        if (CollUtil.isNotEmpty(allPackingIds)) {
            // 冻结出库检验单
            outQualityInspectionChangeService.freezeDownstream(allPackingIds);
        }
    }

    /**
     * 根据出运计划单id解冻拣配包装单
     *
     * @param invoiceIds 出运计划单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> invoiceIds) {
        log.info("WmsPackingCancelService::unFreezeOrderWithBackward: {}", invoiceIds);
        if (CollUtil.isEmpty(invoiceIds)) {
            return;
        }
        update(new LambdaUpdateWrapper<WmsPackingBase>()
                .set(WmsPackingBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(WmsPackingBase::getSourceOrderId, invoiceIds));

        List<WmsPackingBase> wmsPackingBases =
                baseMapper.selectList(new LambdaQueryWrapper<WmsPackingBase>().in(WmsPackingBase::getSourceOrderId, invoiceIds));
        if (CollUtil.isEmpty(wmsPackingBases)) {
            return;
        }

        //引用下游单据
        List<Long> packingIds = wmsPackingBases.stream().map(WmsPackingBase::getPackingId).distinct().collect(Collectors.toList());
        log.info("拣配包装单解冻数据，已完成或执行中的拣配包装单id：{}", packingIds);
        // 解冻出库单
        outboundDeliveryChangeService.unFreezeOrderWithBackward(packingIds, BizSourceBillTypeEnum.PACKING_SHEET.getValue());
        // 解冻报关单证
        declarationDocumentsChangeService.unFreezeOrder(packingIds, BizSourceBillTypeEnum.PACKING_SHEET.getValue());
        // 解冻出库检验单
        outQualityInspectionChangeService.unfreezeDownstream(packingIds);
    }

    /**
     * 执行作废操作
     *
     * @param removeInvoiceIds 删除的出运计划单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeOrderForSaleChange(List<Long> removeInvoiceIds,
                                         List<MessagePushParamVo> pushList,
                                         BizOrderChangeParamVo param) {
        removeOrderForSaleChange(removeInvoiceIds, pushList, param, List.of());
    }

    /**
     * 执行作废操作，活动门禁排除本事务登记的 Saga 实例集合。
     *
     * @param removeInvoiceIds 删除的出运计划单id
     * @param excludeSagaIds 本变更事务先登记的 REVOKE 冲销 Saga 实例 ID；门禁不得拦截自己
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeOrderForSaleChange(List<Long> removeInvoiceIds,
                                         List<MessagePushParamVo> pushList,
                                         BizOrderChangeParamVo param,
                                         List<Long> excludeSagaIds) {
        log.info("WmsPackingCancelService::cancelOrder: {}", removeInvoiceIds);
        if (CollUtil.isEmpty(removeInvoiceIds)) {
            return;
        }
        // 根据出运计划单id查询拣配包装单
        List<WmsPackingBase> wmsPackingBases = baseMapper.selectList(new LambdaQueryWrapper<WmsPackingBase>().in(WmsPackingBase::getSourceOrderId, removeInvoiceIds));
        if (CollUtil.isEmpty(wmsPackingBases)) {
            return;
        }
        guardPackingMutation(wmsPackingBases, excludeSagaIds);

        // 获取出已经生成了下游的拣配包装单（已完成）
        List<Long> removePackingIds = wmsPackingBases.stream().map(WmsPackingBase::getPackingId).toList();
        log.info("拣配包装单作废数据，已完成拣配包装单id：{}", removePackingIds);
        if (CollUtil.isNotEmpty(removePackingIds)) {
            // 删除作为源单的报关单证
            if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(param.getSourceOrderType())) {
                declarationDocumentsChangeService.removeOrderForSaleChange(removePackingIds, BizSourceBillTypeEnum.PACKING_SHEET.getValue(), pushList, param);
            }
            // 删除作为源单的出库检验单
            outQualityInspectionChangeService.removeByPackageId(removePackingIds, pushList, param);
        }

        // 删除订单 消息推送
        pushList.addAll(handlerDelPushMsg(wmsPackingBases, param));

        // 删除需要删除的拣配包装单
        // 审批流回滚
        List<Long> executeInvoiceIds = wmsPackingBases.stream().filter(item -> item.getBillStatus().equals(BizOrderStatusEnum.EXECUTE.getValue())).map(WmsPackingBase::getPackingId).toList();
        processOperation.batchCancel(executeInvoiceIds);

        // 删除产品信息（包裹信息、产品SKU信息、产品信息）
        packingProductService.deleteProductsByPackingIds(removePackingIds);
        // 删除溯源信息
        orderTraceService.delete(removePackingIds);
        // 删除内部备注
        wmsOrderRemarkService.delete(removePackingIds);
        // 删除订单信息
        removeByIds(removePackingIds);
    }

    /**
     * 同步销售变更后的订单数量，门禁排除本事务登记的前置冲销 Saga。
     *
     * @param invoiceIds 已完成出运计划单 ID 列表
     * @param salePdCountMap 变更后的销售产品数量
     * @param pushList 消息推送收集列表
     * @param param 变更上下文
     * @param excludeSagaIds 本事务已登记的冲销 Saga 实例 ID；空集合不排除任何实例
     * @throws ServiceException 存在其他活动库存任务时拒绝变更
     */
    @Transactional(rollbackFor = Exception.class)
    public void changeOrderForSaleChange(List<Long> invoiceIds,
                                         Map<String, BigDecimal> salePdCountMap,
                                         List<MessagePushParamVo> pushList,
                                         BizOrderChangeParamVo param,
                                         List<Long> excludeSagaIds) {
        // 仅修改产品信息中的订单数量即可
        List<WmsPackingBase> wmsPackingBases = baseMapper.selectList(new LambdaQueryWrapper<WmsPackingBase>().in(WmsPackingBase::getSourceOrderId, invoiceIds));
        if (CollUtil.isEmpty(wmsPackingBases)) {
            return;
        }
        guardPackingMutation(wmsPackingBases, excludeSagaIds);
        List<Long> changePackingIds = wmsPackingBases.stream().map(WmsPackingBase::getPackingId).toList();
        List<WmsPackingProduct> wmsPackingProducts = packingProductService.getBaseMapper().selectPackingProductsByPackingIds(changePackingIds);
        for (WmsPackingProduct wmsPackingProduct : wmsPackingProducts) {
            String salePdIdStr = CharSequenceUtil.join(":", wmsPackingProduct.getSaleOrderId(), wmsPackingProduct.getPdId());
            if (salePdCountMap.containsKey(salePdIdStr)) {
                BigDecimal salePdCount = salePdCountMap.get(salePdIdStr);
                wmsPackingProduct.setOrderNum(salePdCount);
            }
        }
        packingProductService.updateBatchById(wmsPackingProducts);
        // 消息推送
        pushList.addAll(handlerChangePushMsg(wmsPackingBases, param));

        // 调用 报关单证变更相关逻辑
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(param.getSourceOrderType())) {
            List<Long> packingIds = wmsPackingBases.stream().map(WmsPackingBase::getPackingId).toList();
            declarationDocumentsChangeService.changeOrderForSaleChange(packingIds, BizSourceBillTypeEnum.PACKING_SHEET.getValue(), param);
        }
    }

    /**
     * 锁定来源变更涉及的全部拣配单，并阻断已经登记动作 7 的执行中单据，可排除本事务登记的 Saga 集合。
     *
     * @param packingBases 来源变更涉及的拣配包装单
     * @param excludeSagaIds 本变更事务先登记的 REVOKE 冲销 Saga 实例 ID；门禁不得拦截自己
     */
    private void guardPackingMutation(List<WmsPackingBase> packingBases, List<Long> excludeSagaIds) {
        packingOperationLockService.acquireAll(packingBases);
        List<Long> packingIds = packingBases.stream().map(WmsPackingBase::getPackingId)
                .distinct().sorted().toList();
        if (packingPickSagaService.isProcessing(packingIds, excludeSagaIds)) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
    }

    private List<MessagePushParamVo> handlerDelPushMsg(List<WmsPackingBase> list, BizOrderChangeParamVo param) {
        if (CollUtil.isEmpty(list)) {
            return CollUtil.newArrayList();
        }
        Map<Long, List<WmsPackingBase>> applicationCancelMap =
                list.stream().collect(Collectors.groupingBy(WmsPackingBase::getPreparedBy));
        return MessageChangeUtil.getMessageDelPush(param, applicationCancelMap, WmsPackingBase::getBillCode, BizSourceBillTypeEnum.PACKING_SHEET);
    }

    private List<MessagePushParamVo> handlerChangePushMsg(List<WmsPackingBase> list, BizOrderChangeParamVo param) {
        if (CollUtil.isEmpty(list)) {
            return CollUtil.newArrayList();
        }
        Map<Long, List<WmsPackingBase>> applicationCancelMap =
                list.stream().collect(Collectors.groupingBy(WmsPackingBase::getPreparedBy));
        return MessageChangeUtil.getMessageChangePush(param, applicationCancelMap, WmsPackingBase::getPackingId,
                WmsPackingBase::getBillCode, WmsPackingBase::getPreparedBy, BizSourceBillTypeEnum.PACKING_SHEET);
    }
}
