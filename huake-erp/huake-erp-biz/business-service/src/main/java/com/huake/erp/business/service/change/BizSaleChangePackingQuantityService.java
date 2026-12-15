package com.huake.erp.business.service.change;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.internal.model.SaleChangeQuantityExecution;
import com.huake.erp.business.internal.model.SaleChangeShipmentPlan;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.util.SaleChangeParcelQuantityUtil;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsParcelGroup;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsParcelGroupRelation;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsProduct;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProductSku;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingParcel;
import com.huake.erp.wms.entity.WmsPackingParcelGroup;
import com.huake.erp.wms.entity.WmsPackingParcelGroupRelation;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import com.huake.erp.wms.service.WmsDeclarationDocumentsParcelGroupRelationService;
import com.huake.erp.wms.service.WmsDeclarationDocumentsParcelGroupService;
import com.huake.erp.wms.service.WmsDeclarationDocumentsProductService;
import com.huake.erp.wms.service.WmsDeclarationDocumentsService;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.WmsPackingBaseService;
import com.huake.erp.wms.service.WmsPackingParcelGroupRelationService;
import com.huake.erp.wms.service.WmsPackingParcelGroupService;
import com.huake.erp.wms.service.WmsPackingParcelService;
import com.huake.erp.wms.service.WmsPackingProductService;
import com.huake.erp.wms.service.WmsPackingProductSkuService;
import com.huake.erp.wms.vo.req.WmsPackingUpdateParcelGroup;
import com.huake.erp.wms.vo.req.WmsProductParcelGroupRelation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 同步保留下来的出运计划单及其拣配、报关单上的包装数量；保持单据ID，不登记库存操作。
 *
 * @author 杨海生
 * @since 2026-11-12
 */
@Slf4j
@Service
public class BizSaleChangePackingQuantityService {

    @Resource
    private WmsPackingBaseService packingService;
    @Resource
    private WmsOutboundDeliveryBaseService outboundService;
    @Resource
    private BizOrderTransPlanService transPlanService;
    @Resource
    private WmsPackingProductService productService;
    @Resource
    private WmsPackingProductSkuService packingSkuService;
    @Resource
    private BizSaleChangePackingInspectionService packingInspectionService;
    @Resource
    private BizSaleChangeInspectionQuantityService inspectionQuantityService;
    @Resource
    private WmsPackingParcelGroupService groupService;
    @Resource
    private WmsPackingParcelGroupRelationService relationService;
    @Resource
    private WmsPackingParcelService parcelService;
    @Resource
    private WmsDeclarationDocumentsService documentService;
    @Resource
    private WmsDeclarationDocumentsProductService documentProductService;
    @Resource
    private WmsDeclarationDocumentsParcelGroupService documentGroupService;
    @Resource
    private WmsDeclarationDocumentsParcelGroupRelationService documentRelationService;

    /**
     * 登记库存操作前，核对保留出运计划单的包装数量是否足够、报关引用是否允许调整；检查失败时不调用WMS。
     *
     * @param plan 审批时保存的数量，以及待删除重建的普通出运计划单列表
     * @param execution 销售变更的库存事实及动作
     * @return 通过预检查的正量减量检验批次目标
     */
    public List<WmsOutQualityInspectionProductSku> check(SaleChangeShipmentPlan plan, SaleChangeQuantityExecution execution) {
        return synchronize(plan, execution, null);
    }

    /**
     * 在销售变更最后一次业务事务中，按审批时保存的数量更新包装和报关数据；保留单据ID及直发包装。
     *
     * @param plan 审批时保存的最终数量
     * @param param 本次变更通知使用的销售及变更单信息
     */
    public void apply(SaleChangeShipmentPlan plan, BizOrderChangeParamVo param) {
        inspectionQuantityService.apply(plan.inspectionSkus(), param.getChangeId());
        synchronize(plan, null, param);
        log.info("保留出运计划单的包装及报关数量已更新，changeId={}", param.getChangeId());
    }

    /**
     * 共用包装、报关及归零明细的检查和写入范围。
     */
    private List<WmsOutQualityInspectionProductSku> synchronize(SaleChangeShipmentPlan plan, SaleChangeQuantityExecution execution,
                                                                 BizOrderChangeParamVo param) {
        if (plan.packingProducts().isEmpty()) {
            return List.of();
        }
        Map<Long, WmsPackingProduct> targets = plan.packingProducts().stream()
                .collect(Collectors.toMap(WmsPackingProduct::getPackingProductId, Function.identity()));
        List<WmsPackingProduct> changed = productService.listByIds(targets.keySet());
        Set<Long> packingIds = changed.stream().map(WmsPackingProduct::getPackingId).collect(Collectors.toSet());
        if (packingIds.isEmpty()) {
            return List.of();
        }
        Map<Long, WmsPackingBase> heads = packingService.listByIds(packingIds).stream()
                .filter(row -> !plan.invoiceRebuilds().contains(row.getSourceOrderId()))
                .collect(Collectors.toMap(WmsPackingBase::getPackingId, Function.identity()));
        if (heads.isEmpty()) {
            return List.of();
        }
        List<WmsPackingProduct> products = productService.getBaseMapper().selectPackingProductsByPackingIds(new ArrayList<>(heads.keySet()));
        products.forEach(row -> {
            WmsPackingProduct target = targets.get(row.getPackingProductId());
            if (target != null) {
                row.setSendNum(target.getSendNum());
                row.setNonDirectDeliveryNum(target.getNonDirectDeliveryNum());
                row.setQualifiedNum(target.getQualifiedNum());
                row.setPackingNum(target.getPackingNum());
            }
        });
        // 1. 读取同箱所有产品；只减少本次变更产品的件数，不重新生成拣配单。
        Map<Long, List<WmsPackingUpdateParcelGroup>> changes = packingChanges(products, targets.keySet());
        List<WmsDeclarationDocumentsBase> documents = documentService.list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .eq(WmsDeclarationDocumentsBase::getSourceOrderType, BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, heads.keySet())
                .ne(WmsDeclarationDocumentsBase::getDocumentStatus, BizOrderStatusEnum.CANCELLED.getValue())).stream()
                .filter(row -> !plan.packingCancellations().contains(row.getSourceOrderId())).toList();
        // 2. 先检查报关数据能否同步调整，再在同一事务中批量保存。
        synchronizeDocuments(documents, products, targets.keySet(), param);
        if (param != null) {
            applyPackingParcels(changes, heads.keySet());
            refreshPackingTotals(products, targets.keySet());
        }
        return synchronizeInspectionAndZeroProducts(plan, heads, products, targets.keySet(), execution, param != null);
    }

    /**
     * 普通拣配保留正量产品时，先同步对应检验行，再删除本次归零的拣配明细。
     */
    private List<WmsOutQualityInspectionProductSku> synchronizeInspectionAndZeroProducts(
            SaleChangeShipmentPlan plan, Map<Long, WmsPackingBase> heads, List<WmsPackingProduct> products, Set<Long> changed,
            SaleChangeQuantityExecution execution, boolean apply) {
        Set<Long> withRemaining = products.stream().filter(row -> row.getNonDirectDeliveryNum() != null
                        && row.getNonDirectDeliveryNum().signum() > 0)
                .map(WmsPackingProduct::getPackingId).collect(Collectors.toSet());
        List<WmsPackingProduct> candidates = products.stream()
                .filter(row -> changed.contains(row.getPackingProductId()) && withRemaining.contains(row.getPackingId())
                        && !plan.packingCancellations().contains(row.getPackingId())
                        && !Boolean.TRUE.equals(heads.get(row.getPackingId()).getIsFactoryDirect())
                        && (Objects.equals(heads.get(row.getPackingId()).getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                            || Objects.equals(heads.get(row.getPackingId()).getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))).toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        Set<Long> packingIds = candidates.stream().map(WmsPackingProduct::getPackingId).collect(Collectors.toSet());
        // 草稿出库由同一最终事务清理，只有已实际出库的普通单据需要保护原拣配快照。
        Set<Long> shipped = outboundService.list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                        .select(WmsOutboundDeliveryBase::getSourceBillId)
                        .eq(WmsOutboundDeliveryBase::getSourceBillType, BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                        .eq(WmsOutboundDeliveryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                        .and(query -> query.eq(WmsOutboundDeliveryBase::getIsFactoryDirect, false)
                                .or().isNull(WmsOutboundDeliveryBase::getIsFactoryDirect))
                        .in(WmsOutboundDeliveryBase::getSourceBillId, packingIds)).stream()
                .map(WmsOutboundDeliveryBase::getSourceBillId).collect(Collectors.toSet());
        List<Long> productIds = candidates.stream().filter(row -> !shipped.contains(row.getPackingId()))
                .map(WmsPackingProduct::getPackingProductId).toList();
        if (productIds.isEmpty()) {
            return List.of();
        }

        Map<Long, WmsPackingProductSkuInfo> skuTargets = plan.packingSkus().stream()
                .collect(Collectors.toMap(WmsPackingProductSkuInfo::getPackingProductSkuId, Function.identity()));
        Map<Long, List<WmsPackingProductSkuInfo>> skus = packingSkuService.getSukInfosByPackingProductIds(productIds).stream()
                .collect(Collectors.groupingBy(WmsPackingProductSkuInfo::getPackingProductId));
        Set<Long> removedProducts = candidates.stream()
                .filter(row -> zero(row.getSendNum(), row.getNonDirectDeliveryNum(), row.getDirectDeliveryNum(),
                        row.getPackingNum(), row.getQualifiedNum()))
                .map(WmsPackingProduct::getPackingProductId)
                .filter(id -> skus.containsKey(id) && skus.get(id).stream().allMatch(row -> zeroSku(row, skuTargets)))
                .collect(Collectors.toSet());
        List<WmsPackingProductSkuInfo> removedSkus = skus.entrySet().stream().filter(entry -> !removedProducts.contains(entry.getKey()))
                .flatMap(entry -> entry.getValue().stream())
                .filter(row -> skuTargets.containsKey(row.getPackingProductSkuId()) && zeroSku(row, skuTargets)).toList();
        Map<Long, Set<Long>> inspectionSkuSnapshots = zeroInspectionSkuSnapshots(skus, skuTargets, removedProducts);
        packingInspectionService.synchronize(heads, products, removedProducts, inspectionSkuSnapshots, apply);
        if (!apply) {
            return inspectionQuantityService.freeze(plan, heads, candidates, skus, skuTargets, execution);
        }
        deleteZeroPackingRows(removedProducts, removedSkus);
        return List.of();
    }

    /**
     * 送检以SKU产品归组；同组仍有发货量时保留其检验行和批次快照。
     */
    private Map<Long, Set<Long>> zeroInspectionSkuSnapshots(Map<Long, List<WmsPackingProductSkuInfo>> skus,
                                                             Map<Long, WmsPackingProductSkuInfo> targets, Set<Long> removedProducts) {
        Map<Long, Set<Long>> snapshots = new HashMap<>();
        skus.forEach((productId, rows) -> {
            if (removedProducts.contains(productId)) {
                return;
            }
            Set<Long> removed = rows.stream().filter(row -> row.getSkuPdId() != null)
                    .collect(Collectors.groupingBy(WmsPackingProductSkuInfo::getSkuPdId)).values().stream()
                    .filter(group -> group.stream().allMatch(row -> zero(targets.getOrDefault(row.getPackingProductSkuId(), row)
                                    .getNonDirectDeliveryNum()))
                            && group.stream().anyMatch(row -> targets.containsKey(row.getPackingProductSkuId())))
                    .flatMap(List::stream).map(WmsPackingProductSkuInfo::getSkuSnapshotId).filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            if (!removed.isEmpty()) {
                snapshots.put(productId, removed);
            }
        });
        return snapshots;
    }

    /**
     * 清理包裹调整后的零量拣配行；残余包裹引用由同一事务回滚保护。
     */
    private void deleteZeroPackingRows(Set<Long> products, List<WmsPackingProductSkuInfo> skus) {
        if (!skus.isEmpty() && !packingSkuService.removeByIds(skus.stream().map(WmsPackingProductSkuInfo::getPackingProductSkuId).toList())) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        if (!products.isEmpty()) {
            if (relationService.count(new LambdaQueryWrapper<WmsPackingParcelGroupRelation>()
                    .in(WmsPackingParcelGroupRelation::getPackingProductId, products)) > 0) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
            packingSkuService.deleteSkuInfoByPackingProductIds(new ArrayList<>(products));
            if (!productService.removeByIds(products)) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
        }
        if (!products.isEmpty() || !skus.isEmpty()) {
            log.info("已清理销售变更归零的普通拣配明细，packingProductIds={}，skuCount={}", products, skus.size());
        }
    }

    /**
     * 变更方案不覆盖原直发数量；同时核对发货量、标品和赠品是否归零。
     */
    private boolean zeroSku(WmsPackingProductSkuInfo row, Map<Long, WmsPackingProductSkuInfo> targets) {
        WmsPackingProductSkuInfo target = targets.getOrDefault(row.getPackingProductSkuId(), row);
        return zero(row.getDirectDeliveryNum(), target.getSendNum(), target.getNonDirectDeliveryNum(),
                target.getNormalQuantity(), target.getGiveawayQuantity());
    }

    /**
     * 兼容历史空数量，非零的有效记录须保留。
     */
    private boolean zero(BigDecimal... values) {
        for (BigDecimal value : values) {
            if (value != null && value.signum() != 0) {
                return false;
            }
        }
        return true;
    }

    private Map<Long, List<WmsPackingUpdateParcelGroup>> packingChanges(List<WmsPackingProduct> products, Set<Long> changed) {
        List<WmsPackingParcelGroupRelation> relations = relationService.list(new LambdaQueryWrapper<WmsPackingParcelGroupRelation>()
                .in(WmsPackingParcelGroupRelation::getPackingProductId, products.stream().map(WmsPackingProduct::getPackingProductId).toList()));
        if (relations.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = relations.stream().map(WmsPackingParcelGroupRelation::getParcelGroupId).distinct().toList();
        // 同箱所有产品都必须参与计算，不能删除未变更产品的包裹关系。
        relations = relationService.list(new LambdaQueryWrapper<WmsPackingParcelGroupRelation>().in(WmsPackingParcelGroupRelation::getParcelGroupId, ids));
        Map<Long, List<WmsPackingParcelGroupRelation>> byGroup = relations.stream()
                .collect(Collectors.groupingBy(WmsPackingParcelGroupRelation::getParcelGroupId));
        List<WmsPackingUpdateParcelGroup> groups = new ArrayList<>();
        for (WmsPackingParcelGroup old : groupService.listByIds(ids)) {
            WmsPackingUpdateParcelGroup group = new WmsPackingUpdateParcelGroup();
            BeanUtils.copyProperties(old, group);
            group.setRelations(byGroup.get(old.getParcelGroupId()).stream().map(relation -> {
                WmsProductParcelGroupRelation row = new WmsProductParcelGroupRelation();
                BeanUtils.copyProperties(relation, row);
                return row;
            }).toList());
            groups.add(group);
        }
        Map<Long, BigDecimal> quantities = products.stream().filter(row -> changed.contains(row.getPackingProductId()))
                .collect(Collectors.toMap(WmsPackingProduct::getPackingProductId, WmsPackingProduct::getSendNum));
        Map<Long, List<WmsPackingUpdateParcelGroup>> changes = SaleChangeParcelQuantityUtil.reduce(groups, quantities);
        if (!changes.isEmpty()) {
            Set<Long> changedProductIds = groups.stream().filter(row -> changes.containsKey(row.getParcelGroupId()))
                    .flatMap(row -> row.getRelations().stream()).map(WmsProductParcelGroupRelation::getPackingProductId).collect(Collectors.toSet());
            Set<Long> changedPackingIds = products.stream().filter(row -> changedProductIds.contains(row.getPackingProductId()))
                    .map(WmsPackingProduct::getPackingId).collect(Collectors.toSet());
            // 已完成普通出库单仍通过原拣配单展示包裹，不能修改其历史包装；直发包裹数量也保持不变。
            if (outboundService.list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                    .eq(WmsOutboundDeliveryBase::getSourceBillType, BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                    .in(WmsOutboundDeliveryBase::getSourceBillId, changedPackingIds)
                    .eq(WmsOutboundDeliveryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()))
                    .stream().anyMatch(row -> !Boolean.TRUE.equals(row.getIsFactoryDirect()))) {
                throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
            }
            Map<Long, Long> parcelCounts = parcelService.list(new LambdaQueryWrapper<WmsPackingParcel>()
                    .in(WmsPackingParcel::getParcelGroupId, changes.keySet())).stream()
                    .collect(Collectors.groupingBy(WmsPackingParcel::getParcelGroupId, Collectors.counting()));
            if (groups.stream().filter(row -> changes.containsKey(row.getParcelGroupId())).anyMatch(row ->
                    parcelCounts.getOrDefault(row.getParcelGroupId(), 0L) != row.getParcelGroupCopyNum().longValue())) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
        }
        return changes;
    }

    /**
     * 拆分尾箱时保留原包裹编码，删除空箱；产品减少后不能按件数推算新尺寸和实测重量。
     */
    private void applyPackingParcels(Map<Long, List<WmsPackingUpdateParcelGroup>> changes, Set<Long> packingIds) {
        if (changes.isEmpty()) {
            return;
        }
        Map<Long, List<WmsPackingParcel>> parcels = parcelService.list(new LambdaQueryWrapper<WmsPackingParcel>()
                .in(WmsPackingParcel::getParcelGroupId, changes.keySet())).stream()
                .sorted(Comparator.comparing(WmsPackingParcel::getParcelId)).collect(Collectors.groupingBy(WmsPackingParcel::getParcelGroupId));
        Map<Long, WmsPackingParcelGroup> originals = groupService.listByIds(changes.keySet()).stream()
                .collect(Collectors.toMap(WmsPackingParcelGroup::getParcelGroupId, Function.identity()));
        List<WmsPackingParcelGroup> groups = new ArrayList<>();
        List<WmsPackingParcelGroupRelation> relations = new ArrayList<>();
        List<WmsPackingParcel> updates = new ArrayList<>();
        List<Long> removed = new ArrayList<>();
        for (var entry : changes.entrySet()) {
            List<WmsPackingParcel> oldParcels = parcels.getOrDefault(entry.getKey(), List.of());
            int offset = 0;
            for (WmsPackingUpdateParcelGroup part : entry.getValue()) {
                WmsPackingParcelGroup group = new WmsPackingParcelGroup();
                BeanUtils.copyProperties(originals.get(entry.getKey()), group);
                group.setParcelGroupCopyNum(part.getParcelGroupCopyNum());
                // 尾箱新组需预生成ID，原包裹和产品关系在批量落库前引用；首组沿用原ID。
                group.setParcelGroupId(offset == 0 ? entry.getKey() : IdWorker.getId());
                groups.add(group);
                for (WmsProductParcelGroupRelation relation : part.getRelations()) {
                    WmsPackingParcelGroupRelation row = new WmsPackingParcelGroupRelation();
                    BeanUtils.copyProperties(relation, row);
                    row.setParcelGroupId(group.getParcelGroupId());
                    relations.add(row);
                }
                for (int i = 0; i < part.getParcelGroupCopyNum(); i++) {
                    if (offset >= oldParcels.size()) {
                        throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
                    }
                    WmsPackingParcel parcel = oldParcels.get(offset++);
                    parcel.setParcelGroupId(group.getParcelGroupId());
                    updates.add(parcel);
                }
            }
            oldParcels.subList(offset, oldParcels.size()).stream().map(WmsPackingParcel::getParcelId).forEach(removed::add);
        }
        relationService.remove(new LambdaQueryWrapper<WmsPackingParcelGroupRelation>().in(WmsPackingParcelGroupRelation::getParcelGroupId, changes.keySet()));
        List<Long> empty = changes.entrySet().stream().filter(entry -> entry.getValue().isEmpty()).map(Map.Entry::getKey).toList();
        if (!empty.isEmpty()) {
            groupService.removeByIds(empty);
        }
        if (!groups.isEmpty()) {
            groupService.saveOrUpdateBatch(groups);
            relationService.saveBatch(relations);
        }
        if (!updates.isEmpty()) {
            parcelService.updateBatchById(updates);
        }
        if (!removed.isEmpty()) {
            parcelService.removeByIds(removed);
            removeTransportParcelReferences(packingIds, Set.copyOf(removed));
        }
    }

    /**
     * 出库单通过原拣配单读取包裹；删除空箱时，同时清除运输方案对这些包裹的引用。
     */
    private void removeTransportParcelReferences(Set<Long> packingIds, Set<Long> removed) {
        List<Long> outboundIds = outboundService.list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .eq(WmsOutboundDeliveryBase::getSourceBillType, BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                .in(WmsOutboundDeliveryBase::getSourceBillId, packingIds)
                .ne(WmsOutboundDeliveryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())).stream()
                .map(WmsOutboundDeliveryBase::getBillId).toList();
        if (outboundIds.isEmpty()) {
            return;
        }
        List<BizOrderTransPlan> updates = new ArrayList<>();
        transPlanService.getBaseMapper().getTransPlanByBillIds(outboundIds).forEach(card -> card.getTransPlans().forEach(row -> {
            List<Long> original = row.getParcelIds();
            if (original.stream().anyMatch(removed::contains)) {
                row.setParcelIdStr(original.stream().filter(id -> !removed.contains(id))
                        .map(String::valueOf).collect(Collectors.joining(",")));
                updates.add(row);
            }
        }));
        if (!updates.isEmpty()) {
            transPlanService.updateBatchById(updates);
        }
    }

    private void refreshPackingTotals(List<WmsPackingProduct> products, Set<Long> changed) {
        List<Long> ids = products.stream().map(WmsPackingProduct::getPackingProductId).toList();
        List<WmsPackingParcelGroupRelation> relations = relationService.list(new LambdaQueryWrapper<WmsPackingParcelGroupRelation>()
                .in(WmsPackingParcelGroupRelation::getPackingProductId, ids));
        Map<Long, Integer> copies = relations.isEmpty() ? Map.of() : groupService.listByIds(relations.stream()
                .map(WmsPackingParcelGroupRelation::getParcelGroupId).distinct().toList()).stream()
                .collect(Collectors.toMap(WmsPackingParcelGroup::getParcelGroupId, WmsPackingParcelGroup::getParcelGroupCopyNum));
        Map<Long, BigDecimal> totals = new HashMap<>();
        relations.forEach(row -> totals.merge(row.getPackingProductId(), row.getPackingNum()
                .multiply(BigDecimal.valueOf(copies.get(row.getParcelGroupId()))), BigDecimal::add));
        List<WmsPackingProduct> updates = products.stream().filter(row -> changed.contains(row.getPackingProductId())).toList();
        // 共用原打包状态判定，packingNum表示件数，不是箱数。
        relationService.buildProductionPackingStatus(updates, totals);
        if (!updates.isEmpty()) {
            productService.updateBatchById(updates);
        }
    }

    private void synchronizeDocuments(List<WmsDeclarationDocumentsBase> documents, List<WmsPackingProduct> products,
                                      Set<Long> changedProducts, BizOrderChangeParamVo param) {
        if (documents.isEmpty()) {
            return;
        }
        Map<Long, WmsDeclarationDocumentsBase> heads = documents.stream()
                .collect(Collectors.toMap(WmsDeclarationDocumentsBase::getDocumentId, Function.identity()));
        Map<String, BigDecimal> sends = new HashMap<>();
        products.forEach(row -> sends.merge(documentKey(row.getPackingId(), row.getPdId()),
                row.getSendNum(), BigDecimal::add));
        List<WmsDeclarationDocumentsProduct> rows = documentProductService.getProductsByDocumentIds(new ArrayList<>(heads.keySet()), null);
        Map<Long, BigDecimal> quantities = new HashMap<>();
        Set<String> affected = products.stream().filter(row -> changedProducts.contains(row.getPackingProductId()))
                .map(row -> documentKey(row.getPackingId(), row.getPdId())).collect(Collectors.toSet());
        // 原报关单将相同产品和单价合并，计算数量时应汇总全部来源，不能只取某一个销售产品快照。
        // 同一产品有多个单价时，必须确认每个报关行对应的拣配产品；不能将产品总数量重复写入每个价格行。
        Map<String, Long> counts = rows.stream().collect(Collectors.groupingBy(
                row -> documentKey(row.getDocumentId(), row.getPdId()), Collectors.counting()));
        for (WmsDeclarationDocumentsProduct row : rows) {
            WmsDeclarationDocumentsBase head = heads.get(row.getDocumentId());
            String key = documentKey(head.getSourceOrderId(), row.getPdId());
            if (!affected.contains(key)) {
                continue;
            }
            if (counts.get(documentKey(row.getDocumentId(), row.getPdId())) != 1L) {
                throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
            }
            BigDecimal quantity = sends.get(key);
            if (quantity == null || (quantity.signum() != 0 && quantity.compareTo(row.getOrderNum()) == 0)) {
                continue;
            }
            if (Boolean.TRUE.equals(row.getProductMergedStatus())
                    || Boolean.TRUE.equals(head.getProductMergedStatus()) || Boolean.TRUE.equals(head.getIsMerged())
                    || JHLongUtil.isNotNullOrZero(head.getParentId())
                    || (quantity.signum() == 0 && head.getPrintTimes() != null && head.getPrintTimes() > 0)
                    || !Objects.equals(head.getDocumentStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
            }
            row.setOrderNum(quantity);
            row.setSaleNum(quantity);
            row.setOrderAmount(quantity.signum() == 0 ? BigDecimal.ZERO : settingAmountFormat(quantity.multiply(row.getUnitPrice())));
            quantities.put(row.getId(), quantity);
        }
        if (quantities.isEmpty()) {
            return;
        }
        Map<Long, List<WmsPackingUpdateParcelGroup>> parcelChanges = documentParcelChanges(heads.keySet(), quantities);
        if (param != null) {
            applyDocumentParcels(parcelChanges);
            saveDocumentQuantities(documents, rows, quantities, param);
        }
    }

    /**
     * 删除归零报关行，按保留商品重算金额。独立未完成报关没有有效商品时走原删除流程。
     */
    private void saveDocumentQuantities(List<WmsDeclarationDocumentsBase> documents, List<WmsDeclarationDocumentsProduct> rows,
                                        Map<Long, BigDecimal> quantities, BizOrderChangeParamVo param) {
        Set<Long> removed = quantities.entrySet().stream().filter(entry -> entry.getValue().signum() == 0)
                .map(Map.Entry::getKey).collect(Collectors.toSet());
        Set<Long> changed = rows.stream().filter(row -> quantities.containsKey(row.getId()))
                .map(WmsDeclarationDocumentsProduct::getDocumentId).collect(Collectors.toSet());
        Set<Long> withRemaining = rows.stream().filter(row -> row.getOrderNum() == null || row.getOrderNum().signum() != 0)
                .map(WmsDeclarationDocumentsProduct::getDocumentId).collect(Collectors.toSet());
        List<Long> empty = changed.stream().filter(id -> !withRemaining.contains(id)).toList();
        Map<Long, BigDecimal> amounts = rows.stream().filter(row -> !removed.contains(row.getId()))
                .collect(Collectors.toMap(WmsDeclarationDocumentsProduct::getDocumentId,
                        row -> Objects.requireNonNullElse(row.getOrderAmount(), BigDecimal.ZERO), BigDecimal::add));
        List<WmsDeclarationDocumentsProduct> updates = rows.stream()
                .filter(row -> quantities.containsKey(row.getId()) && !removed.contains(row.getId())).toList();
        if (!removed.isEmpty() && !documentProductService.removeByIds(removed)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        if (!empty.isEmpty()) {
            documentService.doDelete(new ArrayList<>(empty));
        }
        if (!updates.isEmpty() && !documentProductService.updateBatchById(updates)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        List<WmsDeclarationDocumentsBase> retained = documents.stream()
                .filter(row -> changed.contains(row.getDocumentId()) && withRemaining.contains(row.getDocumentId())).toList();
        retained.forEach(row -> {
            row.setTotalProductAmount(amounts.get(row.getDocumentId()));
            row.setTotalOrderAmount(row.getTotalProductAmount().add(row.getTotalExpensesAmount() == null
                    ? BigDecimal.ZERO : row.getTotalExpensesAmount()));
        });
        if (!retained.isEmpty() && !documentService.updateBatchById(retained)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        param.getChangedDocuments().addAll(retained);
    }

    private String documentKey(Long sourceId, Long pdId) {
        return sourceId + ":" + pdId;
    }

    private Map<Long, List<WmsPackingUpdateParcelGroup>> documentParcelChanges(Set<Long> ids, Map<Long, BigDecimal> quantities) {
        List<WmsDeclarationDocumentsParcelGroup> originals = documentGroupService.list(new LambdaQueryWrapper<WmsDeclarationDocumentsParcelGroup>()
                .in(WmsDeclarationDocumentsParcelGroup::getDocumentId, ids));
        if (originals.isEmpty()) {
            return Map.of();
        }
        List<Long> groupIds = originals.stream().map(WmsDeclarationDocumentsParcelGroup::getParcelGroupId).toList();
        Map<Long, List<WmsDeclarationDocumentsParcelGroupRelation>> relations = documentRelationService.list(
                new LambdaQueryWrapper<WmsDeclarationDocumentsParcelGroupRelation>()
                        .in(WmsDeclarationDocumentsParcelGroupRelation::getParcelGroupId, groupIds)).stream()
                .collect(Collectors.groupingBy(WmsDeclarationDocumentsParcelGroupRelation::getParcelGroupId));
        List<WmsPackingUpdateParcelGroup> groups = new ArrayList<>();
        for (WmsDeclarationDocumentsParcelGroup original : originals) {
            WmsPackingUpdateParcelGroup group = new WmsPackingUpdateParcelGroup();
            BeanUtils.copyProperties(original, group);
            group.setRelations(relations.getOrDefault(original.getParcelGroupId(), List.of()).stream().map(old -> {
                WmsProductParcelGroupRelation row = new WmsProductParcelGroupRelation();
                row.setPackingProductId(old.getDocumentProductId());
                row.setPackingNum(old.getPackingNum());
                return row;
            }).toList());
            groups.add(group);
        }
        return SaleChangeParcelQuantityUtil.reduce(groups, quantities);
    }

    private void applyDocumentParcels(Map<Long, List<WmsPackingUpdateParcelGroup>> changes) {
        if (changes.isEmpty()) {
            return;
        }
        Map<Long, WmsDeclarationDocumentsParcelGroup> originals = documentGroupService.listByIds(changes.keySet()).stream()
                .collect(Collectors.toMap(WmsDeclarationDocumentsParcelGroup::getParcelGroupId, Function.identity()));
        Map<String, WmsDeclarationDocumentsParcelGroupRelation> oldRelations = documentRelationService.list(
                new LambdaQueryWrapper<WmsDeclarationDocumentsParcelGroupRelation>()
                        .in(WmsDeclarationDocumentsParcelGroupRelation::getParcelGroupId, changes.keySet())).stream()
                .collect(Collectors.toMap(row -> row.getParcelGroupId() + ":" + row.getDocumentProductId(), Function.identity()));
        List<WmsDeclarationDocumentsParcelGroup> groups = new ArrayList<>();
        List<WmsDeclarationDocumentsParcelGroupRelation> relations = new ArrayList<>();
        for (var entry : changes.entrySet()) {
            boolean first = true;
            for (WmsPackingUpdateParcelGroup part : entry.getValue()) {
                WmsDeclarationDocumentsParcelGroup group = new WmsDeclarationDocumentsParcelGroup();
                BeanUtils.copyProperties(originals.get(entry.getKey()), group);
                group.setParcelGroupCopyNum(part.getParcelGroupCopyNum());
                // 新尾箱组被报关产品关系引用，需要预生成ID；报关头及产品主键始终不变。
                group.setParcelGroupId(first ? entry.getKey() : IdWorker.getId());
                first = false;
                groups.add(group);
                for (WmsProductParcelGroupRelation partRelation : part.getRelations()) {
                    WmsDeclarationDocumentsParcelGroupRelation row = new WmsDeclarationDocumentsParcelGroupRelation();
                    BeanUtils.copyProperties(oldRelations.get(entry.getKey() + ":" + partRelation.getPackingProductId()), row);
                    row.setParcelGroupId(group.getParcelGroupId());
                    row.setPackingNum(partRelation.getPackingNum());
                    relations.add(row);
                }
            }
        }
        documentRelationService.remove(new LambdaQueryWrapper<WmsDeclarationDocumentsParcelGroupRelation>()
                .in(WmsDeclarationDocumentsParcelGroupRelation::getParcelGroupId, changes.keySet()));
        List<Long> empty = changes.entrySet().stream().filter(entry -> entry.getValue().isEmpty()).map(Map.Entry::getKey).toList();
        if (!empty.isEmpty()) {
            documentGroupService.removeByIds(empty);
        }
        if (!groups.isEmpty()) {
            documentGroupService.saveOrUpdateBatch(groups);
            documentRelationService.saveBatch(relations);
        }
    }
}
