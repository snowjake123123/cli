package com.huake.erp.pm.service.change;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizArrivalWarnBase;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.enums.BizChangeTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizArrivalWarnService;
import com.huake.erp.business.service.BizProductionOrderProductService;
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
import com.huake.erp.pm.dao.PmProductionEntryMapper;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.service.PmProductionEntryProductService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.service.change.WmsInQualityInspectionChangeService;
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
public class PmProductionEntryChangeService extends ServiceImpl<PmProductionEntryMapper, PmProductionEntry> {
    @Resource
    private PmProductionEntryProductService pmProductionEntryProductService;
    @Resource
    private WmsInQualityInspectionChangeService inQualityInspectionChangeService;
    @Resource
    private BizProductionOrderProductService productionOrderProductService;
    @Resource
    private BizProductionOrderBaseMapper productionOrderBaseMapper;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private BizArrivalWarnService arrivalWarnService;


    /**
     * 入库单解冻
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrder(Set<Long> sourceOrderIds) {
        log.info("PmProductionEntryChangeService::unFreezeOrderWithBackward: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionEntry> entryBases = list(new LambdaQueryWrapper<PmProductionEntry>()
                .in(PmProductionEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //入库单解除冻结
        update(new LambdaUpdateWrapper<PmProductionEntry>()
                .set(PmProductionEntry::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmProductionEntry::getSourceBillId, sourceOrderIds));
        List<Long> entryIds = entryBases.stream().map(PmProductionEntry::getEntryId).toList();
        //质检单
        inQualityInspectionChangeService.unFreezeOrder(entryIds);
    }

    /**
     * 入库单冻结
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(Set<Long> sourceOrderIds) {
        log.info("PmProductionEntryChangeService::updateEntryFreeze: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionEntry> entryBases = list(new LambdaQueryWrapper<PmProductionEntry>()
                .in(PmProductionEntry::getSourceBillId, sourceOrderIds)
                .ne(PmProductionEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //入库单冻结
        update(new LambdaUpdateWrapper<PmProductionEntry>()
                .set(PmProductionEntry::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmProductionEntry::getSourceBillId, sourceOrderIds));
        List<Long> entryIds = entryBases.stream().map(PmProductionEntry::getEntryId).toList();
        //质检单
        inQualityInspectionChangeService.freezeOrder(entryIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public void saleChangeOrder(BizSaleChangeReqVo reqVo,
                                List<MessagePushParamVo> pushList,
                                BizOrderChangeParamVo param,
                                List<Long> affectedOrderIds) {
        if (CollUtil.isEmpty(CollUtil.intersectionDistinct(reqVo.getChangeTypes(), BizChangeTypeEnum.CHANGE_PD_NUM))) {
            return;
        }
        // 拆单后变更按供货计划单维度下发：只处理本计划单下受影响的生产订单，不扫整个销售订单
        if (CollUtil.isEmpty(affectedOrderIds)) {
            return;
        }
        List<Long> productionIds = affectedOrderIds;
        List<BizProductionOrderProduct> productionOrderProducts = productionOrderProductService
                .list(new LambdaQueryWrapper<BizProductionOrderProduct>()
                        .in(BizProductionOrderProduct::getOrderId, productionIds));
        if (CollUtil.isEmpty(productionOrderProducts)) {
            return;
        }
        Map<Long, BizProductionOrderProduct> productionOrderProductMap = productionOrderProducts.stream()
                .collect(Collectors.toMap(BizProductionOrderProduct::getSkuSnapshotId, item -> item, (v1, v2) -> v2));
        List<PmProductionEntry> entryBases = list(new LambdaQueryWrapper<PmProductionEntry>()
                .in(PmProductionEntry::getSourceBillId, productionIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        List<Long> entryIds = entryBases.stream().map(PmProductionEntry::getEntryId).toList();
        // 构建委外入库单 Map，key 为入库单 ID
        Map<Long, PmProductionEntry> entryBaseMap = entryBases.stream()
                .collect(Collectors.toMap(PmProductionEntry::getEntryId, item -> item));
        List<PmProductionEntryProduct> entryProducts = pmProductionEntryProductService.list(
                new LambdaQueryWrapper<PmProductionEntryProduct>()
                        .in(PmProductionEntryProduct::getOrderId, entryIds)
        );
        if (CollUtil.isEmpty(entryProducts)) {
            return;
        }
        // 冻结量口径已改为“供货计划剩余可入库量”，变更后按新计划量重算，不能与旧冻结量做差
        Long supplyPlanId = resolveSupplyPlanId(productionIds);
        Map<Long, BigDecimal> enteredCountMap = buildEnteredCountMap(supplyPlanId,
                productionOrderProducts.stream().map(BizProductionOrderProduct::getSkuPdId)
                        .filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, List<PmProductionEntryProduct>> entryProuctSkuSnapshotIdMap = entryProducts.stream()
                .collect(Collectors.groupingBy(PmProductionEntryProduct::getSkuSnapshotId));
        Set<Long> needCheckSourceEntryIds = new HashSet<>();
        List<PmProductionEntryProduct> entryProductsToUpdate = new ArrayList<>();
        entryProuctSkuSnapshotIdMap.forEach((skuSnapshotId, products) -> {
            BizProductionOrderProduct productionOrderProduct = productionOrderProductMap.get(skuSnapshotId);
            if (productionOrderProduct == null) {
                return;
            }
            BigDecimal newSaleNum = Objects.isNull(productionOrderProduct.getSaleNum()) ? BigDecimal.ZERO : productionOrderProduct.getSaleNum();
            if (Objects.nonNull(supplyPlanId)) {
                BigDecimal needFreezeNum = newSaleNum
                        .subtract(enteredCountMap.getOrDefault(productionOrderProduct.getSkuPdId(), BigDecimal.ZERO))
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
            BigDecimal oldSaleNum = products.stream().map(PmProductionEntryProduct::getNeedFreezeNum).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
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
            pmProductionEntryProductService.updateBatchById(entryProductsToUpdate);
        }
        if (CollUtil.isNotEmpty(needCheckSourceEntryIds)) {
            // 按入库单 ID 分组产品
            List<PmProductionEntryProduct> newEntryProducts = pmProductionEntryProductService.list(
                    new LambdaQueryWrapper<PmProductionEntryProduct>()
                            .in(PmProductionEntryProduct::getOrderId, entryIds)
            );
            Map<Long, List<PmProductionEntryProduct>> entryIdPdMap = newEntryProducts.stream()
                    .collect(Collectors.groupingBy(PmProductionEntryProduct::getOrderId));
            Set<Long> needChangeSourceEntryIds = new HashSet<>();
            needCheckSourceEntryIds.forEach(entryId -> {
                List<PmProductionEntryProduct> products = entryIdPdMap.get(entryId);
                // 检查哪些入库单的所有产品需要冻结数量都为 0
                if (products.stream().allMatch(p -> Objects.isNull(p.getNeedFreezeNum())
                        || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) == 0)) {
                    needChangeSourceEntryIds.add(entryId);
                }
                PmProductionEntry entry = entryBaseMap.get(entryId);
                if (Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                    // 如果本单据的所有入库>0的产品都不需要供货，则清除关联的销售订单信息
                    if (products.stream().filter(p ->
                                    p.getEntryCount().compareTo(BigDecimal.ZERO) > 0)
                            .allMatch(p -> Objects.isNull(p.getNeedFreezeNum())
                                    || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) == 0)) {
                        needChangeSourceEntryIds.add(entryId);
                    }
                }
            });
            if (CollUtil.isNotEmpty(needChangeSourceEntryIds)) {
                update(new LambdaUpdateWrapper<PmProductionEntry>()
                        .in(PmProductionEntry::getEntryId, needChangeSourceEntryIds)
                        .set(PmProductionEntry::getSaleOrderId, null)
                        .set(PmProductionEntry::getSaleOrderCode, null)
                        .set(PmProductionEntry::getSaleOrderCreateBy, null)
                        .set(PmProductionEntry::getSaleOrderCreateName, null)
                );
                arrivalWarnService.update(
                        new LambdaUpdateWrapper<BizArrivalWarnBase>()
                                .in(BizArrivalWarnBase::getEntryOrderId, needChangeSourceEntryIds)
                                .set(BizArrivalWarnBase::getSalesOrderId, null)
                                .set(BizArrivalWarnBase::getSalesOrderCode, null)
                                .set(BizArrivalWarnBase::getSalesOrderBy, null)
                                .set(BizArrivalWarnBase::getSalesOrderByName, null)
                );
                Map<Long, PmProductionEntry> entryByEntryIdMap = entryBases.stream()
                        .collect(Collectors.toMap(PmProductionEntry::getEntryId, r -> r));
                Locale locale = UserLocaleContextHolder.getLocale();
                String changeSourceBillType = i18nConverter.convertConstant(param.getSourceOrderType(), locale);
                Integer billTypeValue = BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue();
                String billType = i18nConverter.convertConstant(billTypeValue, locale);
                buildMsgList(pushList, needChangeSourceEntryIds, entryByEntryIdMap,
                        MessageKeyEnum.ORDER_CHANGE_MSG, billType, billTypeValue, param, changeSourceBillType);

            }
        }
    }

    /**
     * 解析受影响生产订单所属的供货计划单；跨多个计划或取不到时返回 null，沿用原冻结口径
     */
    private Long resolveSupplyPlanId(List<Long> productionIds) {
        Set<Long> supplyPlanIds = productionOrderBaseMapper.selectBatchIds(productionIds).stream()
                .map(BizProductionOrderBase::getSourceOrderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return supplyPlanIds.size() == 1 ? supplyPlanIds.iterator().next() : null;
    }

    private Map<Long, BigDecimal> buildEnteredCountMap(Long supplyPlanId, Set<Long> skuPdIds) {
        if (Objects.isNull(supplyPlanId) || CollUtil.isEmpty(skuPdIds)) {
            return MapUtil.newHashMap();
        }
        return productionOrderBaseMapper.queryEntryInCountBySupplyPlanId(supplyPlanId, skuPdIds).stream()
                .filter(item -> Objects.nonNull(item.getSkuPdId()) && Objects.nonNull(item.getActualNum()))
                .collect(Collectors.toMap(BizProductionOrderProduct::getSkuPdId,
                        BizProductionOrderProduct::getActualNum, BigDecimal::add));
    }

    private void buildMsgList(List<MessagePushParamVo> pushList,
                              Collection<Long> newChangeIds,
                              Map<Long, PmProductionEntry> entryByEntryIdMap,
                              MessageKeyEnum messageKeyEnum,
                              String billType,
                              Integer billTypeValue,
                              BizOrderChangeParamVo param,
                              String changeSourceBillType) {
        ArrayList<PmProductionEntry> entryBases = MapUtil.valuesOfKeys(entryByEntryIdMap, newChangeIds.stream().iterator());
        Map<Long, List<PmProductionEntry>> userOrderMap = entryBases.stream().collect(Collectors.groupingBy(PmProductionEntry::getPreparedBy));
        userOrderMap.forEach((userId, bases) -> {
            String joined = CollUtil.join(bases.stream().map(PmProductionEntry::getBillCode).toList(), StrPool.COMMA);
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
