package com.huake.erp.business.service.change;

import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizChangeTypeEnum;
import com.huake.erp.business.internal.model.SaleChangeQuantityDemand;
import com.huake.erp.business.internal.model.SaleChangeQuantityExecution;
import com.huake.erp.business.internal.model.SaleChangeQuantityFacts;
import com.huake.erp.business.internal.model.SaleChangeQuantityPlan;
import com.huake.erp.business.internal.model.SaleChangeQuantityTarget;
import com.huake.erp.business.internal.model.SaleChangeQuantityWrites;
import com.huake.erp.business.internal.model.SaleChangeSupplyFacts;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.internal.model.SaleChangeSupplyLine;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 销售变更录入、保存、局部编辑、提交和审批时使用的数量校验。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class BizSaleChangeQuantityService {

    @Resource
    private BizDomesticOrderBaseService domesticService;
    @Resource
    private BizDomesticOrderProductService domesticProductService;
    @Resource
    private BizExportOrderBaseService exportService;
    @Resource
    private BizExportOrderProductService exportProductService;
    @Resource
    private BizSaleChangeInventoryFactService inventoryFactService;
    @Resource
    private BizSaleChangeQuantityPlanner quantityPlanner;
    @Resource
    private BizSaleChangeQuantityActionPlanner actionPlanner;
    @Resource
    private BizSaleChangeQuantityGateService gateService;
    @Resource
    private BizSaleChangeSupplyFactService supplyFactService;
    @Resource
    private BizSaleChangeQuantityWriteService writeService;

    /**
     * 按当前履约事实预校验单个原销售产品行的减量。
     *
     * @param sale 已核对的正式销售订单身份
     * @param snapshotId 原销售产品SPU快照ID
     * @param requested 原销售产品行及页面填写的两类目标数量
     * @param shipmentStatus 正式销售订单出库状态
     * @param outboundNormal 正式销售产品行已出库标品数量，用于普通出库提示
     * @param outboundGiveaway 正式销售产品行已出库赠品数量，用于普通出库提示
     * @return 数量预校验结果
     * @throws ServiceException 产品身份无效、履约任务未完成或数量不满足保留规则
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public BaseResult<Void> checkProductReduction(ReservationBillInfoDto sale, Long snapshotId, SaleChangeQuantityDemand requested,
                                                  Integer shipmentStatus, BigDecimal outboundNormal, BigDecimal outboundGiveaway) {
        // 1. 确认本次有减量，且能定位原销售产品行。
        BigDecimal currentNormal = quantity(requested.normalQuantity());
        BigDecimal currentGiveaway = quantity(requested.giveawayQuantity());
        BigDecimal targetNormal = quantity(requested.targetNormalQuantity());
        BigDecimal targetGiveaway = quantity(requested.targetGiveawayQuantity());
        if (targetNormal.compareTo(currentNormal) >= 0 && targetGiveaway.compareTo(currentGiveaway) >= 0) {
            return BaseResult.ofSuccess();
        }
        if (!JHLongUtil.isNotNullOrZero(snapshotId) || !JHLongUtil.isNotNullOrZero(requested.productId())) {
            throw inconsistent(requested.productId(), "缺少原销售产品行或快照身份");
        }

        // 2. 按最新入库和出库实绩校验数量目标。
        log.debug("核对销售产品履约下限，productId={}，targetNormal={}，targetGiveaway={}",
                requested.productId(), targetNormal, targetGiveaway);
        gateService.rejectActiveSales(List.of(sale.getReservationBillId()), null);
        SaleChangeQuantityFacts facts = inventoryFactService.load(sale, Map.of(snapshotId, requested.productId()));
        // 已出库的货可能计入了工厂已发货量，有直发时由减量规划给出合计与分类下限。
        if (facts.groups().stream().noneMatch(group -> group.directQuantity().signum() > 0)) {
            boolean shipped = Objects.equals(WmsShipmentStatusEnum.IS_OUTBOUND.getStatus(), shipmentStatus);
            if (AmountUtil.compareGreater(outboundNormal, requested.targetNormalQuantity())) {
                return shipped ? BaseResult.ofFailWithArgs(BusinessCenterErrorCode.E39569, requested.productLabel())
                        : BaseResult.ofFailWithArgs(BusinessCenterErrorCode.E39565, outboundNormal, outboundNormal);
            }
            if (AmountUtil.compareGreater(outboundGiveaway, requested.targetGiveawayQuantity())) {
                return shipped ? BaseResult.ofFailWithArgs(BusinessCenterErrorCode.E39569, requested.productLabel())
                        : BaseResult.ofFailWithArgs(BusinessCenterErrorCode.E39591, outboundGiveaway, outboundGiveaway);
            }
        }
        SaleChangeQuantityDemand demand = new SaleChangeQuantityDemand(requested.productId(), requested.productLabel(),
                currentNormal, currentGiveaway, targetNormal, targetGiveaway, requested.removed());
        quantityPlanner.plan(List.of(demand), facts.groups());
        log.debug("销售产品履约下限核对通过，productId={}，groupCount={}", demand.productId(), facts.groups().size());
        return BaseResult.ofSuccess();
    }

    /**
     * 比较原销售产品数量与完整变更版本的数量；只改金额时不计算库存调整方案。
     *
     * @param diff 服务端计算的完整销售变更
     * @return 数量变化的完整方案；纯金额/文字变化返回空
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public SaleChangeQuantityExecution prepare(BizSaleChangeReqVo diff) {
        // 1. 核对销售订单及允许变更的范围，再读取该销售的完整供货、入库和出库数据。
        // 新增产品和原产品增量继续使用已有业务限制，局部保存和审批同样检查。
        if (diff.getChangeTypes().contains(BizChangeTypeEnum.ADD_PD.getType())) {
            throw new ServiceException(BusinessCenterErrorCode.E39566);
        }
        if (diff.getChangeTypes().contains(BizChangeTypeEnum.ADD_PD_NUM.getType())) {
            throw new ServiceException(BusinessCenterErrorCode.E39564);
        }
        gateService.rejectActiveSales(List.of(diff.getSaleOrderId()), null);
        Map<Long, Long> changedSnapshots = new HashMap<>();
        List<SaleChangeQuantityDemand> demands;
        ReservationBillInfoDto sale = new ReservationBillInfoDto();
        sale.setReservationBillId(diff.getSaleOrderId());
        sale.setReservationBillType(diff.getSaleOrderType());
        if (Objects.equals(diff.getSaleOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            BizExportOrderBase base = exportService.checkAndGetOrder(diff.getSaleOrderId());
            sale.setReservationBillCode(base.getCode());
            sale.setReservationBillCreatorId(base.getPreparedBy());
            demands = exportDemands(diff, changedSnapshots);
        } else if (Objects.equals(diff.getSaleOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            BizDomesticOrderBase base = domesticService.checkAndGetOrder(diff.getSaleOrderId());
            sale.setReservationBillCode(base.getOrderCode());
            sale.setReservationBillCreatorId(base.getPreparedBy());
            demands = domesticDemands(diff, changedSnapshots);
        } else {
            throw inconsistent(diff.getSaleOrderId(), "销售业务类型非法");
        }
        if (demands.isEmpty()) {
            SaleChangeSupplyFacts local = supplyFactService.load(diff.getSaleOrderType(), diff.getSaleOrderId());
            gateService.rejectOriginalTasks(diff.getSaleOrderType(), diff.getSaleOrderId(),
                    new SaleChangeQuantityFacts(local, List.of(), List.of(), List.of(), List.of()), null);
            return null;
        }
        SaleChangeQuantityFacts facts = inventoryFactService.load(sale, changedSnapshots);
        // 2. 确认数量调整、WMS操作及各张ERP单据更新均可执行后，才返回任务执行方案。
        SaleChangeQuantityPlan plan = quantityPlanner.plan(demands, facts.groups());
        Set<Long> changedSourceIds = plan.sources().stream().map(SaleChangeQuantityTarget::id).collect(Collectors.toSet());
        Set<Long> changedPurchases = facts.supply().supplies().stream()
                .filter(source -> source.stockUpType() == 1 && changedSourceIds.contains(source.productId()))
                .map(SaleChangeSupplyLine::orderId).collect(Collectors.toSet());
        List<Long> factoryIds = facts.supply().factories().stream()
                .filter(factory -> changedPurchases.contains(factory.getSourceOrderId())
                        && !Objects.equals(factory.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .map(BizFactoryInvoiceOrder::getNoticeId).sorted().toList();
        log.info("销售数量变更方案校验通过，saleId={}，changedProductCount={}", diff.getSaleOrderId(), demands.size());
        SaleChangeQuantityExecution execution = new SaleChangeQuantityExecution(sale, demands, facts, plan,
                actionPlanner.plan(sale, facts, plan), diff, factoryIds, Map.copyOf(changedSnapshots), null);
        SaleChangeQuantityWrites writes = writeService.freeze(execution);
        return new SaleChangeQuantityExecution(sale, demands, facts, plan, actionPlanner.prepareInvoiceRebuild(execution, writes),
                diff, factoryIds, execution.saleLinesBySnapshot(), writes);
    }

    /**
     * 写入最终变更结果前，核对当前数量是否仍与审批时保存的变更前数量一致；不重新选择库存来源或计算增减量。
     *
     * @param execution 审批时保存的变更前数量和执行方案
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public void verifyFrozen(SaleChangeQuantityExecution execution) {
        log.debug("核对销售及供货数量是否仍等于审批时保存的变更前数量，saleId={}", execution.sale().getReservationBillId());
        // 1. 原销售产品的标品、赠品数量必须仍等于审批时记录的变更前数量。
        Map<Long, SaleChangeQuantityDemand> demands = execution.demands().stream()
                .collect(Collectors.toMap(SaleChangeQuantityDemand::productId, Function.identity()));
        if (Objects.equals(execution.sale().getReservationBillType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            Map<Long, BizExportOrderProduct> current = exportProductService
                    .getProductDetailListByOrderId(execution.sale().getReservationBillId()).stream()
                    .collect(Collectors.toMap(BizExportOrderProduct::getId, Function.identity()));
            demands.forEach((id, old) -> {
                BizExportOrderProduct row = current.get(id);
                if (row == null || quantity(row.getQuantity()).compareTo(old.normalQuantity()) != 0
                        || quantity(row.getGiveawayCount()).compareTo(old.giveawayQuantity()) != 0) {
                    throw inconsistent(id, "正式销售数量已偏离冻结旧值");
                }
            });
        } else {
            Map<Long, BizDomesticOrderProduct> current = domesticProductService
                    .getProductDetailListByOrderId(execution.sale().getReservationBillId()).stream()
                    .collect(Collectors.toMap(BizDomesticOrderProduct::getId, Function.identity()));
            demands.forEach((id, old) -> {
                BizDomesticOrderProduct row = current.get(id);
                if (row == null || quantity(row.getCount()).compareTo(old.normalQuantity()) != 0
                        || quantity(row.getGiveawayCount()).compareTo(old.giveawayQuantity()) != 0) {
                    throw inconsistent(id, "正式销售数量已偏离冻结旧值");
                }
            });
        }
        // 2. 供货计划已入库、已出库数量及各供货来源供本销售使用的数量必须保持不变。
        SaleChangeSupplyFacts current = supplyFactService.load(execution.sale().getReservationBillType(),
                execution.sale().getReservationBillId());
        Map<Long, BizSupplyPlanProductSku> currentSkus = current.products().stream().flatMap(product -> product.getSkuList().stream())
                .collect(Collectors.toMap(BizSupplyPlanProductSku::getProductSkuId, Function.identity()));
        execution.facts().supply().products().stream().flatMap(product -> product.getSkuList().stream()).forEach(old -> {
            BizSupplyPlanProductSku row = currentSkus.get(old.getProductSkuId());
            if (row == null || !Objects.equals(row.getProductId(), old.getProductId())
                    || !Objects.equals(row.getSkuSnapshotId(), old.getSkuSnapshotId())
                    || !Objects.equals(row.getStockUp(), old.getStockUp())
                    || quantity(row.getSkuNormalQuantity()).compareTo(quantity(old.getSkuNormalQuantity())) != 0
                    || quantity(row.getSkuGiveawayQuantity()).compareTo(quantity(old.getSkuGiveawayQuantity())) != 0
                    || quantity(row.getReceiptQuantity()).compareTo(quantity(old.getReceiptQuantity())) != 0
                    || quantity(row.getNormalOutboundQuantity()).compareTo(quantity(old.getNormalOutboundQuantity())) != 0
                    || quantity(row.getGiveawayOutboundQuantity()).compareTo(quantity(old.getGiveawayOutboundQuantity())) != 0) {
                throw inconsistent(old.getProductSkuId(), "供货计划身份或履约台账已偏离冻结旧值");
            }
        });
        Map<Long, SaleChangeSupplyLine> sources = current.supplies().stream()
                .collect(Collectors.toMap(SaleChangeSupplyLine::productId, Function.identity()));
        for (SaleChangeSupplyLine old : execution.facts().supply().supplies()) {
            SaleChangeSupplyLine row = sources.get(old.productId());
            if (row == null || !Objects.equals(row.planId(), old.planId()) || !Objects.equals(row.orderId(), old.orderId())
                    || !Objects.equals(row.spuSnapshotId(), old.spuSnapshotId()) || !Objects.equals(row.skuSnapshotId(), old.skuSnapshotId())
                    || quantity(row.saleQuantity()).compareTo(quantity(old.saleQuantity())) != 0) {
                throw inconsistent(old.productId(), "来源供货份额已偏离冻结旧值");
            }
        }
    }

    private List<SaleChangeQuantityDemand> domesticDemands(BizSaleChangeReqVo diff, Map<Long, Long> snapshots) {
        List<BizDomesticOrderProduct> current = domesticProductService.getProductDetailListByOrderId(diff.getSaleOrderId());
        List<BizDomesticOrderProduct> targets = diff.getDomesticChangeReqVo().getProducts();
        Map<Long, BizDomesticOrderProduct> byId = current.stream()
                .collect(Collectors.toMap(BizDomesticOrderProduct::getId, Function.identity()));
        Map<Long, BizDomesticOrderProduct> normalized = new HashMap<>();
        for (BizDomesticOrderProduct target : targets) {
            BizDomesticOrderProduct original = byId.get(target.getId());
            if (original != null) {
                if (!Objects.equals(original.getPdId(), target.getPdId())
                        || !Objects.equals(original.getSpuSnapshotId(), target.getSpuSnapshotId())
                        || normalized.putIfAbsent(original.getId(), target) != null) {
                    throw inconsistent(target.getId(), "产品身份改变或原行重复");
                }
            }
        }
        List<SaleChangeQuantityDemand> result = new ArrayList<>();
        for (BizDomesticOrderProduct original : current) {
            BizDomesticOrderProduct target = normalized.get(original.getId());
            addDemand(result, snapshots, original.getSpuSnapshotId(), new SaleChangeQuantityDemand(original.getId(),
                    original.getPdCode(), quantity(original.getCount()), quantity(original.getGiveawayCount()),
                    target == null ? BigDecimal.ZERO : quantity(target.getCount()),
                    target == null ? BigDecimal.ZERO : quantity(target.getGiveawayCount()), target == null));
        }
        return result;
    }

    private List<SaleChangeQuantityDemand> exportDemands(BizSaleChangeReqVo diff, Map<Long, Long> snapshots) {
        List<BizExportOrderProduct> current = exportProductService.getProductDetailListByOrderId(diff.getSaleOrderId());
        List<BizExportOrderProduct> targets = diff.getExportChangeReqVo().getProducts();
        Map<Long, BizExportOrderProduct> byId = current.stream()
                .collect(Collectors.toMap(BizExportOrderProduct::getId, Function.identity()));
        Map<Long, BizExportOrderProduct> normalized = new HashMap<>();
        for (BizExportOrderProduct target : targets) {
            BizExportOrderProduct original = byId.get(target.getId());
            if (original != null) {
                if (!Objects.equals(original.getPdId(), target.getPdId())
                        || !Objects.equals(original.getSpuSnapshotId(), target.getSpuSnapshotId())
                        || normalized.putIfAbsent(original.getId(), target) != null) {
                    throw inconsistent(target.getId(), "产品身份改变或原行重复");
                }
            }
        }
        List<SaleChangeQuantityDemand> result = new ArrayList<>();
        for (BizExportOrderProduct original : current) {
            BizExportOrderProduct target = normalized.get(original.getId());
            addDemand(result, snapshots, original.getSpuSnapshotId(), new SaleChangeQuantityDemand(original.getId(),
                    original.getPdCode(), quantity(original.getQuantity()), quantity(original.getGiveawayCount()),
                    target == null ? BigDecimal.ZERO : quantity(target.getQuantity()),
                    target == null ? BigDecimal.ZERO : quantity(target.getGiveawayCount()), target == null));
        }
        return result;
    }

    private void addDemand(List<SaleChangeQuantityDemand> demands, Map<Long, Long> snapshots,
                           Long snapshot, SaleChangeQuantityDemand demand) {
        if (demand.removed() || demand.normalQuantity().compareTo(demand.targetNormalQuantity()) != 0
                || demand.giveawayQuantity().compareTo(demand.targetGiveawayQuantity()) != 0) {
            Long existing = snapshots.putIfAbsent(snapshot, demand.productId());
            if (!JHLongUtil.isNotNullOrZero(snapshot) || (existing != null && !Objects.equals(existing, demand.productId()))) {
                throw inconsistent(demand.productId(), "受影响原销售快照缺失或不唯一");
            }
            demands.add(demand);
        }
    }

    private BigDecimal quantity(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更数量计算异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
