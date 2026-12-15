package com.huake.erp.pm.service.change;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.BizArrivalWarnBase;
import com.huake.erp.business.enums.BizChangeTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizArrivalWarnService;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.pm.dao.PmOutsourcingEntryMapper;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import com.huake.erp.pm.service.PmOutsourcingEntryProductService;
import com.huake.erp.pm.service.PmOutsourcingOrderProductService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.service.change.WmsInQualityInspectionChangeService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 入库单变更处理服务
 *
 * @author kimi
 * @since 2026-3-13
 **/
@Service
@Slf4j
public class PmOutsourcingEntryChangeService extends ServiceImpl<PmOutsourcingEntryMapper, PmOutsourcingEntry> {
    @Resource
    private PmOutsourcingEntryProductService pmOutsourcingEntryProductService;
    @Resource
    private WmsInQualityInspectionChangeService inQualityInspectionChangeService;
    @Resource
    private PmOutsourcingOrderProductService pmOutsourcingOrderProductService;
    @Resource
    private PmOutsourcingOrderService pmOutsourcingOrderService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private BizArrivalWarnService arrivalWarnService;

    /**
     * 入库单冻结
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(Set<Long> sourceOrderIds) {
        log.info("PmOutsourcingEntryChangeService::updateEntryFreeze: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmOutsourcingEntry> entryBases = list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds)
                .ne(PmOutsourcingEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //入库单冻结
        update(new LambdaUpdateWrapper<PmOutsourcingEntry>()
                .set(PmOutsourcingEntry::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds));
        List<Long> entryIds = entryBases.stream().map(PmOutsourcingEntry::getEntryId).toList();
        //质检单
        inQualityInspectionChangeService.freezeOrder(entryIds);
    }

    /**
     * 入库单解冻
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeDownstream(Set<Long> sourceOrderIds) {
        log.info("PmOutsourcingEntryChangeService::unFreezeOrderWithBackward: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmOutsourcingEntry> entryBases = list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //入库单解除冻结
        update(new LambdaUpdateWrapper<PmOutsourcingEntry>()
                .set(PmOutsourcingEntry::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds));
        List<Long> entryIds = entryBases.stream().map(PmOutsourcingEntry::getEntryId).toList();
        //质检单
        inQualityInspectionChangeService.unFreezeOrder(entryIds);
    }
    /**
     * 销售变更单处理 - 委外入库单产品数量变更
     * <p>
     * 当销售订单发生产品数量变更时，同步更新关联的委外入库单产品信息。
     * 主要处理流程：
     * 1. 校验是否为产品数量变更类型
     * 2. 查询关联的委外订单及产品
     * 3. 查询关联的委外入库单及产品
     * 4. 对比新旧数量，计算差异并更新需要冻结的数量
     * 5. 当所有产品的需要冻结数量为 0 时，清除入库单关联的销售订单信息
     * 6. 生成变更消息推送记录
     * </p>
     *
     * @param reqVo    销售变更请求参数，包含变更类型、销售订单 ID 等信息
     * @param pushList 消息推送列表，用于收集需要推送的消息记录
     * @param param    订单变更参数，包含源订单类型等变更信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void saleChangeOrder(BizSaleChangeReqVo reqVo,
                                List<MessagePushParamVo> pushList,
                                BizOrderChangeParamVo param,
                                List<Long> affectedOrderIds) {
        if (CollUtil.isEmpty(CollUtil.intersectionDistinct(reqVo.getChangeTypes(), BizChangeTypeEnum.CHANGE_PD_NUM))) {
            return;
        }
        // 拆单后变更按供货计划单维度下发：只处理本计划单下受影响的委外订单，不扫整个销售订单
        if (CollUtil.isEmpty(affectedOrderIds)) {
            return;
        }

        OutsourcingDataContext context = buildOutsourcingDataContext(affectedOrderIds);
        if (context == null || context.isEmpty()) {
            return;
        }

        updateEntryProductsNeedFreezeNum(context);

        checkAndUpdateSourceOrderInfo(context, pushList, param);
    }

    // ... existing code ...

    /**
     * 构建委外数据上下文
     *
     * @param outsourcingOrderIds 受影响的委外订单id（调用方已按供货计划单维度筛选）
     * @return 委外数据上下文
     */
    private OutsourcingDataContext buildOutsourcingDataContext(List<Long> outsourcingOrderIds) {
        List<PmOutsourcingOrderProduct> outsourcingOrderProductList = pmOutsourcingOrderProductService
                .list(new LambdaQueryWrapper<PmOutsourcingOrderProduct>()
                        .in(PmOutsourcingOrderProduct::getOrderId, outsourcingOrderIds));
        if (CollUtil.isEmpty(outsourcingOrderProductList)) {
            return null;
        }

        List<PmOutsourcingEntry> entryBases = list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                .in(PmOutsourcingEntry::getSourceBillId, outsourcingOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return null;
        }

        List<Long> entryIds = entryBases.stream().map(PmOutsourcingEntry::getEntryId).toList();
        List<PmOutsourcingEntryProduct> entryProducts = pmOutsourcingEntryProductService.list(
                new LambdaQueryWrapper<PmOutsourcingEntryProduct>()
                        .in(PmOutsourcingEntryProduct::getOrderId, entryIds)
        );
        if (CollUtil.isEmpty(entryProducts)) {
            return null;
        }

        OutsourcingDataContext context = new OutsourcingDataContext();
        context.setOutsourcingOrderIds(outsourcingOrderIds);
        context.setEntryIds(entryIds);
        context.setOutsourcingOrderProductMap(outsourcingOrderProductList.stream()
                .collect(Collectors.toMap(PmOutsourcingOrderProduct::getSkuSnapshotId, item -> item, (v1, v2) -> v2)));
        context.setEntryProductSkuMap(entryProducts.stream()
                .collect(Collectors.groupingBy(PmOutsourcingEntryProduct::getSkuSnapshotId)));
        context.setEntryProductList(entryProducts);
        context.setEntryBaseMap(entryBases.stream().collect(Collectors.toMap(PmOutsourcingEntry::getEntryId, item -> item)));
        context.setEntryBases(entryBases);
        return context;
    }

    /**
     * 更新入库单产品的需要冻结数量
     *
     * @param context 委外数据上下文
     */
    private void updateEntryProductsNeedFreezeNum(OutsourcingDataContext context) {
        Set<Long> needCheckSourceEntryIds = new HashSet<>();
        List<PmOutsourcingEntryProduct> entryProductsToUpdate = new ArrayList<>();
        // 冻结量口径已改为“供货计划剩余可入库量”，变更后按新计划量重算，不能与旧冻结量做差
        Long supplyPlanId = resolveSupplyPlanId(context.getOutsourcingOrderIds());
        Map<Long, BigDecimal> enteredCountMap = buildEnteredCountMap(supplyPlanId,
                context.getOutsourcingOrderProductMap().values().stream()
                        .map(PmOutsourcingOrderProduct::getSkuPdId)
                        .filter(Objects::nonNull).collect(Collectors.toSet()));

        context.getEntryProductSkuMap().forEach((skuSnapshotId, products) -> {
            PmOutsourcingOrderProduct outsourcingOrderProduct = context.getOutsourcingOrderProductMap().get(skuSnapshotId);
            if (outsourcingOrderProduct == null) {
                return;
            }

            BigDecimal newSaleNum = Objects.isNull(outsourcingOrderProduct.getSaleNum()) ? BigDecimal.ZERO : outsourcingOrderProduct.getSaleNum();
            if (Objects.nonNull(supplyPlanId)) {
                BigDecimal needFreezeNum = newSaleNum
                        .subtract(enteredCountMap.getOrDefault(outsourcingOrderProduct.getSkuPdId(), BigDecimal.ZERO))
                        .max(BigDecimal.ZERO);
                boolean changed = products.stream().anyMatch(product -> !NumberUtil.equals(
                        Objects.isNull(product.getNeedFreezeNum()) ? BigDecimal.ZERO : product.getNeedFreezeNum(),
                        needFreezeNum));
                if (!changed) {
                    return;
                }
                products.forEach(product -> {
                    product.setNeedFreezeNum(needFreezeNum);
                    entryProductsToUpdate.add(product);
                    needCheckSourceEntryIds.add(product.getOrderId());
                });
                return;
            }
            BigDecimal oldSaleNum = products.stream().map(PmOutsourcingEntryProduct::getNeedFreezeNum)
                    .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);

            if (NumberUtil.equals(newSaleNum, oldSaleNum)) {
                return;
            }

            BigDecimal diffNum = newSaleNum.subtract(oldSaleNum);
            products.forEach(product -> {
                BigDecimal needFreezeNum = Objects.isNull(product.getNeedFreezeNum()) ? BigDecimal.ZERO : product.getNeedFreezeNum();
                product.setNeedFreezeNum(AmountUtil.addSevenPlaces(needFreezeNum, diffNum));
                entryProductsToUpdate.add(product);
                needCheckSourceEntryIds.add(product.getOrderId());
            });
        });

        if (CollUtil.isNotEmpty(entryProductsToUpdate)) {
            pmOutsourcingEntryProductService.updateBatchById(entryProductsToUpdate);
        }

        context.setNeedCheckSourceEntryIds(needCheckSourceEntryIds);
    }

    /**
     * 解析受影响委外订单所属的供货计划单；非供货计划来源或跨多个计划时返回 null，沿用原冻结口径
     */
    private Long resolveSupplyPlanId(List<Long> outsourcingOrderIds) {
        Set<Long> supplyPlanIds = pmOutsourcingOrderService.listByIds(outsourcingOrderIds).stream()
                .filter(order -> Objects.equals(order.getSourceOrderType(), BizSourceBillTypeEnum.SUPPLY_PLAN.getValue()))
                .map(PmOutsourcingOrder::getSourceOrderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return supplyPlanIds.size() == 1 ? supplyPlanIds.iterator().next() : null;
    }

    private Map<Long, BigDecimal> buildEnteredCountMap(Long supplyPlanId, Set<Long> skuPdIds) {
        if (Objects.isNull(supplyPlanId) || CollUtil.isEmpty(skuPdIds)) {
            return MapUtil.newHashMap();
        }
        return pmOutsourcingOrderProductService.queryEntryInCountBySupplyPlanId(supplyPlanId, skuPdIds).stream()
                .filter(item -> Objects.nonNull(item.getSkuPdId()) && Objects.nonNull(item.getReceiptQuantity()))
                .collect(Collectors.toMap(PmOutsourcingOrderProduct::getSkuPdId,
                        PmOutsourcingOrderProduct::getReceiptQuantity, BigDecimal::add));
    }

    /**
     * 检查并更新源单关联信息
     *
     * @param context  委外数据上下文
     * @param pushList 消息推送列表
     * @param param    订单变更参数
     */
    private void checkAndUpdateSourceOrderInfo(OutsourcingDataContext context,
                                               List<MessagePushParamVo> pushList,
                                               BizOrderChangeParamVo param) {
        if (CollUtil.isEmpty(context.getNeedCheckSourceEntryIds())) {
            return;
        }

        Map<Long, List<PmOutsourcingEntryProduct>> entryIdPdMap = context.getEntryProductList().stream()
                .collect(Collectors.groupingBy(PmOutsourcingEntryProduct::getOrderId));

        Set<Long> needChangeSourceEntryIds = new HashSet<>();
        context.getNeedCheckSourceEntryIds().forEach(entryId -> {
            List<PmOutsourcingEntryProduct> products = entryIdPdMap.get(entryId);

            if (products.stream().allMatch(p -> Objects.isNull(p.getNeedFreezeNum())
                    || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) == 0)) {
                needChangeSourceEntryIds.add(entryId);
            }

            PmOutsourcingEntry entry = context.getEntryBaseMap().get(entryId);
            if (Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                if (products.stream().filter(p -> p.getEntryCount().compareTo(BigDecimal.ZERO) > 0)
                        .allMatch(p -> Objects.isNull(p.getNeedFreezeNum())
                                || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) == 0)) {
                    needChangeSourceEntryIds.add(entryId);
                }
            }
        });

        if (CollUtil.isNotEmpty(needChangeSourceEntryIds)) {
            clearSaleOrderInfo(needChangeSourceEntryIds);
            buildChangeMessage(context, needChangeSourceEntryIds, pushList, param);
        }
    }

    /**
     * 清除销售订单关联信息
     *
     * @param entryIds 入库单 ID 列表
     */
    private void clearSaleOrderInfo(Set<Long> entryIds) {
        update(new LambdaUpdateWrapper<PmOutsourcingEntry>()
                .in(PmOutsourcingEntry::getEntryId, entryIds)
                .set(PmOutsourcingEntry::getSaleOrderId, null)
                .set(PmOutsourcingEntry::getSaleOrderCode, null)
                .set(PmOutsourcingEntry::getSaleOrderCreateBy, null)
                .set(PmOutsourcingEntry::getSaleOrderCreateName, null)
        );

        arrivalWarnService.update(
                new LambdaUpdateWrapper<BizArrivalWarnBase>()
                        .in(BizArrivalWarnBase::getEntryOrderId, entryIds)
                        .set(BizArrivalWarnBase::getSalesOrderId, null)
                        .set(BizArrivalWarnBase::getSalesOrderCode, null)
                        .set(BizArrivalWarnBase::getSalesOrderBy, null)
                        .set(BizArrivalWarnBase::getSalesOrderByName, null)
        );
    }

    /**
     * 构建变更消息推送记录
     *
     * @param context  委外数据上下文
     * @param entryIds 入库单 ID 列表
     * @param pushList 消息推送列表
     * @param param    订单变更参数
     */
    private void buildChangeMessage(OutsourcingDataContext context,
                                    Set<Long> entryIds,
                                    List<MessagePushParamVo> pushList,
                                    BizOrderChangeParamVo param) {
        Locale locale = UserLocaleContextHolder.getLocale();
        String changeSourceBillType = i18nConverter.convertConstant(param.getSourceOrderType(), locale);
        Integer billTypeValue = BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue();
        String billType = i18nConverter.convertConstant(billTypeValue, locale);

        buildMsgList(pushList, entryIds, context.getEntryBaseMap(),
                MessageKeyEnum.ORDER_CHANGE_MSG, billType, billTypeValue, param, changeSourceBillType);
    }

    /**
     * 委外数据上下文
     */
    @Data
    private static class OutsourcingDataContext {
        private List<Long> outsourcingOrderIds;
        private List<Long> entryIds;
        private Map<Long, PmOutsourcingOrderProduct> outsourcingOrderProductMap;
        private Map<Long, List<PmOutsourcingEntryProduct>> entryProductSkuMap;
        private List<PmOutsourcingEntryProduct> entryProductList;
        private Map<Long, PmOutsourcingEntry> entryBaseMap;
        private List<PmOutsourcingEntry> entryBases;
        private Set<Long> needCheckSourceEntryIds;

        public boolean isEmpty() {
            return CollUtil.isEmpty(entryIds) || CollUtil.isEmpty(entryProductList);
        }
    }


    private void buildMsgList(List<MessagePushParamVo> pushList,
                              Collection<Long> newChangeIds,
                              Map<Long, PmOutsourcingEntry> entryByEntryIdMap,
                              MessageKeyEnum messageKeyEnum,
                              String billType,
                              Integer billTypeValue,
                              BizOrderChangeParamVo param,
                              String changeSourceBillType) {
        ArrayList<PmOutsourcingEntry> entryBases = MapUtil.valuesOfKeys(entryByEntryIdMap, newChangeIds.stream().iterator());
        Map<Long, List<PmOutsourcingEntry>> userOrderMap = entryBases.stream().collect(Collectors.groupingBy(PmOutsourcingEntry::getPreparedBy));
        userOrderMap.forEach((userId, bases) -> {
            String joined = CollUtil.join(bases.stream().map(PmOutsourcingEntry::getBillCode).toList(), StrPool.COMMA);
            Object[] contentParams = {param.getPreparedName(),
                    changeSourceBillType, param.getSourceOrderCode(), billType,
                    joined};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(CollUtil.toList(userId));
            pushParam.setBodyParam(bodyParam);
            List<MessageJumpParamVo> messageJumpParamVos = new ArrayList<>();
            messageJumpParamVos.add(new MessageJumpParamVo(param.getSourceOrderId(),
                    param.getSourceOrderType(), param.getSourceOrderCode(), param.getPreparedBy()));
            bases.forEach(entry -> messageJumpParamVos.add(new MessageJumpParamVo(entry.getEntryId(),
                    billTypeValue, entry.getBillCode(), entry.getPreparedBy())));
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            pushList.add(new MessagePushParamVo(messageKeyEnum, pushParam));
        });
    }
}
