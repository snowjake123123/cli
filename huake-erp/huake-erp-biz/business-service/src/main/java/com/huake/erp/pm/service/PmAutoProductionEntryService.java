package com.huake.erp.pm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.entity.BizArrivalWarnBase;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizArrivalWarnService;
import com.huake.erp.business.service.BizAutoGenerationOrderService;
import com.huake.erp.business.service.BizDomesticOrderProcessService;
import com.huake.erp.business.service.BizExportOrderProcessService;
import com.huake.erp.business.service.BizGiveawayOrderProcessService;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizProductionOrderProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanProcessService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.OrderQuantityTransmissionVo;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryPositionSel;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.service.wms.PmEntryRemoteAdapterService;
import com.huake.erp.pm.vo.req.PmProductionEntryUpsertVo;
import com.huake.erp.pm.vo.resp.PmProductionEntryDetailRespVo;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsEntrySplitReasonEnum;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.enums.WmsInspectionResultEnum;
import com.huake.erp.wms.enums.WmsInspectionStatusEnum;
import com.huake.erp.wms.service.WmsAutoCommonEntryService;
import com.huake.erp.wms.service.wms.WmsEntryInheritBatchService;
import com.huake.erp.wms.vo.req.WmsInspectionEntryVo;
import com.huake.erp.wms.vo.resp.WmsEntryReceiptBatchRespVo;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 审核通过后生产入库单的一些自动业务处理
 *
 * @author kimi
 * @since 2025-07-10
 **/
@Slf4j
@Service
public class PmAutoProductionEntryService {
    @Resource
    private PmProductionEntryService pmProductionEntryService;
    @Resource
    private PmProductionEntryProductService entryProductService;
    @Resource
    private BizArrivalWarnService arrivalWarnService;
    @Resource
    private WmsAutoCommonEntryService wmsAutoCommonEntryService;
    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;
    @Resource
    private BizProductionOrderProductService productionOrderProductService;
    @Resource
    private PmEntryRemoteAdapterService pmEntryRemoteAdapterService;
    @Resource
    private BizExportOrderProcessService exportOrderProcessService;
    @Resource
    private BizGiveawayOrderProcessService giveawayOrderProcessService;
    @Resource
    private BizDomesticOrderProcessService domesticOrderProcessService;
    @Resource
    private BizSupplyPlanProcessService bizSupplyPlanProcessService;
    @Resource
    private BizAutoGenerationOrderService autoGenerationOrderService;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private WmsEntryInheritBatchService entryInheritBatchService;

    /**
     * 送检审核通过触发：回更生产入库单检验状态，并按送检结果回填产品行合格数量与本次入库数量。
     *
     * @param entryId            入库单 id
     * @param inspectionEntryVos 回填数据
     * @return 处理结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult inspectionEntry(Long entryId,
                                             List<WmsInspectionEntryVo> inspectionEntryVos) {
        log.info("Send inspection audit through trigger，entryId：{}", entryId);
        PmProductionEntryDetailRespVo entryInfoVo = pmProductionEntryService.getInfo(entryId).getData();
        if (Objects.isNull(entryInfoVo)) {
            throw new ServiceException(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        // 1. 入库单单据状态回更
        pmProductionEntryService.update(new LambdaUpdateWrapper<PmProductionEntry>()
                .eq(PmProductionEntry::getEntryId, entryId)
                .set(PmProductionEntry::getInspectionStatus, WmsInspectionStatusEnum.VERIFIED.getValue()));
        // 2. 按送检结果回填产品行合格数量与本次入库数量，分配合计不一致时整行清空仓位批次
        Map<String, WmsInspectionEntryVo> inspectionMap = inspectionEntryVos
                .stream()
                .collect(Collectors.toMap(WmsInspectionEntryVo::groupPdSkuPd, Function.identity()));
        List<PmProductionEntryProduct> products = entryInfoVo.getProducts();
        products.forEach(p -> {
            WmsInspectionEntryVo inspectionEntryVo = inspectionMap.get(p.groupPdSkuPd());
            if (Objects.isNull(inspectionEntryVo)) {
                return;
            }
            p.setQualifiedNum(inspectionEntryVo.getQualifiedNum());
            p.setInspectionResult(inspectionEntryVo.getInspectionResult());
            p.setEntryCount(p.getQualifiedNum());
            clearMismatchedPositions(entryId, p);
        });
        // 3. 落库并重建仓位行
        entryProductService.editProducts(products, entryId);
        log.info("Inspection audit trigger finished，entryId：{}", entryId);
        return PcsBizEventResult.success();
    }

    /**
     * 质检回写后清空与入库数量不一致的仓位批次分配。
     *
     * <p>送检前录入的仓位/批次分配对应送检时的入库数量，质检部分不合格（或合格数量
     * 超出原录入数量）后无法判定差异落在哪个仓位批次，原分配不可继续沿用，否则提交
     * 会被“仓位选择总数量与入库数量不相等”（45031）拦截；此时整行清空仓位批次，
     * 由制单人在编辑页按合格数量重新分配。未启用仓位管理的仓库无用户分配语义，
     * 清空后随保存链路自动重建数量对齐的 0 仓位占位行。</p>
     *
     * @param entryId 入库单 id
     * @param product 本次质检回写的入库产品行
     */
    private void clearMismatchedPositions(Long entryId, PmProductionEntryProduct product) {
        List<PmProductionEntryPositionSel> positionSelList = product.getPositionSelList();
        if (CollUtil.isEmpty(positionSelList)) {
            return;
        }
        BigDecimal positionSum = positionSelList.stream()
                .map(PmProductionEntryPositionSel::getCount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal entryCount = Objects.requireNonNullElse(product.getEntryCount(), BigDecimal.ZERO);
        if (entryCount.compareTo(positionSum) == 0) {
            return;
        }
        log.warn("质检回写后仓位批次分配合计与入库数量不一致，整行清空待重新分配，entryId={}，pdCode={}，skuPdId={}，入库数量={}，仓位合计={}",
                entryId, product.getPdCode(), product.getSkuPdId(), entryCount, positionSum);
        product.setPositionSelList(new ArrayList<>());
    }

    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmProductionEntry.class, ids = "#formId", statusColumn = "bill_status")
    public PcsBizEventResult entryApprovedBusiness(Long formId) {
        log.info("Some automatic business processing of incoming orders after approval，formId：{}", formId);
        PmProductionEntry base = pmProductionEntryService.getById(formId);
        if (Objects.isNull(base)) {
            return PcsBizEventResult.fail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        List<PmProductionEntryProduct> oldProducts = entryProductService.getPdList(formId);
        List<PmProductionEntryProduct> products = filterEntryProducts(oldProducts);
        if (CollUtil.isEmpty(products)) {
            // 无可入库产品行时保持原同步语义：抛错回滚整个审核事务
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, base.getBillCode());
        }
        if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())) {
            // 审核事务内登记确认 Saga（确认入库 -> ERP 完成回写），提交后再派发 WMS
            pmEntryRemoteAdapterService.registerConfirmProduction(base, products,
                    productionOrderBaseService.getById(base.getSourceBillId()));
            return PcsBizEventResult.success();
        }
        // 无来源生产入库不涉及 WMS 库存动作，保持同步完成
        completeProductionStatus(base, products);
        return PcsBizEventResult.success();
    }

    /**
     * 确认入库成功后的 ERP 完成链路：成本结转、实收仓位持久化、系统批次回写、
     * 入库单状态 CAS 推进、生产任务单回填拆单和入库通知单生成。
     *
     * <p>由生产入库完成 Saga 步骤调用，全部数据从库内重读，重试幂等。</p>
     *
     * @param entryId    生产入库单 ID
     * @param action     冻结的确认动作类型（3 或 36）
     * @param resultData 确认回执还原对象
     */
    @Transactional(rollbackFor = Exception.class)
    public void completeProductionEntryAfterConfirm(Long entryId, WmsActionTypeEnum action, Object resultData) {
        PmProductionEntry base = pmProductionEntryService.getById(entryId);
        if (Objects.isNull(base)) {
            throw new ServiceException(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            log.info("生产入库已完成，完成步骤幂等跳过，entryId={}", entryId);
            return;
        }
        List<PmProductionEntryProduct> oldProducts = entryProductService.getPdList(entryId);
        List<PmProductionEntryProduct> products = filterEntryProducts(oldProducts);
        if (!Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())) {
            throw new ServiceException(WmsErrorCode.UNSUPPORT_ORDER_TYPE, base.getSourceBillType());
        }
        BizProductionOrderBase sourceOrder = productionOrderBaseService.getById(base.getSourceBillId());
        pmEntryRemoteAdapterService.completeProductionInbound(base, products, sourceOrder, action, resultData);
        completeProductionStatus(base, products);
    }

    /**
     * 筛出本次实际入库的产品行。
     */
    private List<PmProductionEntryProduct> filterEntryProducts(List<PmProductionEntryProduct> oldProducts) {
        return oldProducts.stream().filter(p -> Objects.nonNull(p.getEntryCount())
                && p.getEntryCount().compareTo(BigDecimal.ZERO) > 0).toList();
    }

    /**
     * 入库单状态 CAS 推进、销售订单信息清理与入库通知单生成。
     */
    private void completeProductionStatus(PmProductionEntry base, List<PmProductionEntryProduct> products) {
        // 状态 CAS：执行中 -> 已完成，并按流程配置恢复稳定审核状态（启用审批为已通过，
        // 未启用审批为无审批），避免完成后审核状态停留在审批中；被并发作废时条件更新失败进入人工修复
        boolean completed = pmProductionEntryService.update(new LambdaUpdateWrapper<PmProductionEntry>()
                .set(PmProductionEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(PmProductionEntry::getFlowState, BizCommonCheckUtils.stableApprovalStatus(base.getInstanceId()))
                .eq(PmProductionEntry::getEntryId, base.getEntryId())
                .eq(PmProductionEntry::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue()));
        if (!completed) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_STATUS_CHANGED, base.getBillCode());
        }
        if (products.stream().allMatch(p -> Objects.isNull(p.getNeedFreezeNum())
                || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) <= 0)) {
            pmProductionEntryService.update(new LambdaUpdateWrapper<PmProductionEntry>()
                    .set(PmProductionEntry::getSaleOrderId, null)
                    .set(PmProductionEntry::getSaleOrderCode, null)
                    .set(PmProductionEntry::getSaleOrderCreateBy, null)
                    .set(PmProductionEntry::getSaleOrderCreateName, null)
                    .eq(PmProductionEntry::getEntryId, base.getEntryId()));
        }
        //库存处理 构建入库通知单
        BizArrivalWarnBase arrivalWarnBase = new BizArrivalWarnBase();
        if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())) {
            PcsBizEventResult result = productionBusiness(base, products, arrivalWarnBase);
            if (result == null || !result.isResult()) {
                log.error("completeProductionEntryAfterConfirm productionBusiness error entryId = {}", base.getEntryId());
                throw new ServiceException(result == null ? WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID
                        : result.errorCode());
            }
        }
        // 生成入库通知单
        arrivalWarnBase.setStorageDate(base.getEntryDate());
        arrivalWarnBase.setWarehouseId(base.getWarehouseId());
        arrivalWarnBase.setWarehouseName(base.getWarehouseName());
        arrivalWarnBase.setEntryOrderId(base.getEntryId());
        arrivalWarnBase.setEntryOrderCode(base.getBillCode());
        arrivalWarnService.generateArrivalWarn(arrivalWarnBase, BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(), BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue());
    }

    private PcsBizEventResult productionBusiness(PmProductionEntry base,
                                                 List<PmProductionEntryProduct> products,
                                                 BizArrivalWarnBase arrivalWarnBase) {
        log.info("Production task warehousing::norm entry");
        BizProductionOrderBase productionOrder = productionOrderBaseService.getById(base.getSourceBillId());
        if (Objects.isNull(productionOrder)) {
            return PcsBizEventResult.fail(WmsErrorCode.E44462);
        }
        // 库存入账已由审核前的 WMS confirmReceipt 完成。
        RecordTimeUtil.start("outsourcing order business handle");
        // 本入口备货方式固定为生产，同 SKU 的实收量累加；剩余待入库/冻结量是 SKU 共享预算，不能重复累计。
        // 汇总使用副本，原始行仍用于后续质检拆单和入库通知。
        Map<Long, PmProductionEntryProduct> productMap = products.stream()
                .collect(Collectors.toMap(PmProductionEntryProduct::getSkuPdId,
                        product -> BeanUtil.copyProperties(product, PmProductionEntryProduct.class), (p1, p2) -> {
                            p1.setEntryCount(AmountUtil.add(p1.getEntryCount(), p2.getEntryCount()));
                            p1.setUnEntryCount(AmountUtil.add(p1.getUnEntryCount()).max(AmountUtil.add(p2.getUnEntryCount())));
                            p1.setNeedFreezeNum(AmountUtil.add(p1.getNeedFreezeNum()).max(AmountUtil.add(p2.getNeedFreezeNum())));
                            return p1;
                        }));
        // 若需冻结数量大于0，则需要触发销售订单入库状态，且回填入库数量
        boolean saleEntryFlag = products.stream().anyMatch(p -> p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) > 0);
        // 若未入库数量大于0，则需要触发生产任务单订单状态，且回填入库数量
        boolean productionEntryFlag = products.stream().anyMatch(p ->
                p.getUnEntryCount().compareTo(BigDecimal.ZERO) > 0)
                && Objects.equals(base.getEntryType(), WmsEntryTypeEnum.NORM.getEntryType());
        productionOrderBusinessHandle(productionOrder, productMap, saleEntryFlag, productionEntryFlag);
        // 触发拆单
        //需要检验并且存在不合格
        if (Objects.equals(WmsEntryTypeEnum.NORM.getEntryType(), base.getEntryType()) && products.stream().anyMatch(p ->
                p.getArrivalCount().compareTo(p.getQualifiedNum()) > 0
                        && CollUtil.contains(CollUtil.toList(WmsInspectionResultEnum.UN_QUALIFIED.getValue(),
                        WmsInspectionResultEnum.PART_QUALIFIED.getValue()), p.getInspectionResult()))) {
            inferiorQualityHandle(base, BeanUtil.copyToList(products, PmProductionEntryProduct.class));
        }
        arrivalWarnBase.setPurchaseOrderId(productionOrder.getId());
        arrivalWarnBase.setPurchaseOrderCode(productionOrder.getOrderCode());
        arrivalWarnBase.setPurchaseOrderBy(productionOrder.getPreparedBy());
        arrivalWarnBase.setPurchaseOrderByName(productionOrder.getPreparedName());
        // 构建入库通知单数据
        if (Objects.nonNull(base.getSaleOrderId())) {
            wmsAutoCommonEntryService.buildSaleOrderInfo(productionOrder.getSaleType(),
                    productionOrder.getSaleId(), arrivalWarnBase);
        }
        RecordTimeUtil.stop();
        return PcsBizEventResult.success();
    }

    /**
     * 次品入库。
     *
     * <p>拆单生成的次品入库单直接默认入组织次品仓：主表与明细行回填次品仓，
     * 避免详情接口主表仓库为空、用户提交前还需手工选仓。组织无启用次品仓时
     * 保持主表仓库为空，仍由用户手工选择后提交。</p>
     *
     * <p>次品单与普通入库一致由 WMS 收货时新建系统批次（TX-097 继承契约已下线），
     * 拆单时仅按父实收批次 FIFO 预填外部批次/效期维度。</p>
     *
     * @param entryBase 入库单基础信息
     * @param products  入库单产品
     */
    private void inferiorQualityHandle(PmProductionEntry entryBase, List<PmProductionEntryProduct> products) {
        log.info("Substandard product disassembly data assembly entryBase = {}, products = {}", JSONObject.toJSONString(entryBase), JSONObject.toJSONString(products));
        // 触发次品拆单
        List<PmProductionEntryProduct> inferiorQualityProducts = products.stream().filter(p ->
                p.getArrivalCount().compareTo(p.getQualifiedNum()) > 0).toList();
        if (CollUtil.isNotEmpty(inferiorQualityProducts)) {
            PmProductionEntry newBase = buildNewBase(entryBase, WmsEntryTypeEnum.INFERIOR);
            // 次品默认入组织次品仓；次品仓被停用等取不到时保持为空，由用户手工选择
            SysWarehouse defectiveWarehouse = warehouseService.getDefectiveWarehouse(entryBase.getOrgId());
            if (Objects.nonNull(defectiveWarehouse)) {
                newBase.setWarehouseId(defectiveWarehouse.getWarehouseId());
                newBase.setWarehouseName(defectiveWarehouse.getWarehouseName());
            }
            // 拆分行按父（本单）实收批次 FIFO 预填外部批次维度，父实收按父产品行分组
            Map<Long, List<WmsEntryReceiptBatchRespVo>> parentBatches = queryParentReceiptBatches(entryBase);
            newBase.setSourceEntryId(entryBase.getEntryId());
            newBase.setSplitReason(WmsEntrySplitReasonEnum.QUALITY_DEFECTIVE.name());
            PmProductionEntryUpsertVo upsertVo = new PmProductionEntryUpsertVo();
            newBase.setInspectionStatus(WmsInspectionStatusEnum.VERIFIED.getValue());
            upsertVo.setEntry(newBase);
            upsertVo.setProducts(CollUtil.trans(inferiorQualityProducts, p -> {
                PmProductionEntryProduct product = new PmProductionEntryProduct();
                BeanUtil.copyProperties(p, product);
                product.setSourceEntryProductId(p.getId());
                BigDecimal inferiorQualityCount = p.getArrivalCount().subtract(p.getQualifiedNum());
                product.setArrivalCount(inferiorQualityCount);
                product.setEntryCount(inferiorQualityCount);
                product.setQualifiedNum(BigDecimal.ZERO);
                product.setPositionSelList(buildSplitPositions(
                        parentBatches.getOrDefault(p.getId(), List.of()), inferiorQualityCount));
                product.setInspectionResult(WmsInspectionResultEnum.UN_QUALIFIED.getValue());
                product.setEntryUnitPrice(BigDecimal.ZERO);
                product.setEntryCost(BigDecimal.ZERO);
                product.setNeedFreezeNum(BigDecimal.ZERO);
                // 明细行仓库同步为次品仓，与主表保持一致
                if (Objects.nonNull(defectiveWarehouse)) {
                    product.setWarehouseId(defectiveWarehouse.getWarehouseId());
                    product.setWarehouseName(defectiveWarehouse.getWarehouseName());
                }
                return product;
            }).stream().toList());
            pmProductionEntryService.add(upsertVo, BizOrderSourceEnum.GENERATE.getValue());
        }
    }

    /**
     * 查询父入库单（本单）的全部实收批次并按父产品行分组，供拆分行 FIFO 预填批次维度
     *
     * @param parent 父入库单（发生质检拆单的源单）
     * @return 父产品行 id -> 实收批次列表
     */
    private Map<Long, List<WmsEntryReceiptBatchRespVo>> queryParentReceiptBatches(PmProductionEntry parent) {
        List<WmsEntryReceiptBatchRespVo> receipts = entryInheritBatchService.queryParentReceiptBatches(
                parent.getOrgId(), BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(),
                parent.getEntryId(), parent.getBillCode(), parent.getPreparedBy(), null);
        return receipts.stream()
                .filter(item -> Objects.nonNull(item.getParentProductLineId()))
                .collect(Collectors.groupingBy(WmsEntryReceiptBatchRespVo::getParentProductLineId));
    }

    /**
     * 按父实收批次 FIFO 构建拆分行仓位行（仅预填外部批次/效期维度）。
     *
     * <p>2026-09-28 起拆分单不再继承父实收系统批次（TX-097 下线），
     * 仓位行不携带系统批次号与批次稳定键，收货时由 WMS 新建系统批次；
     * 父实收可继承量不足时无法完整预填，返回空列表退回无批次占位行。</p>
     *
     * @param batches 父产品行实收批次列表
     * @param qty     拆分数量
     * @return 仓位行列表；父实收不足以覆盖拆分数量时返回空列表
     */
    private List<PmProductionEntryPositionSel> buildSplitPositions(List<WmsEntryReceiptBatchRespVo> batches,
                                                                   BigDecimal qty) {
        List<PmProductionEntryPositionSel> positions = new ArrayList<>();
        BigDecimal remaining = qty;
        for (WmsEntryReceiptBatchRespVo batch : batches) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal reversible = Objects.requireNonNullElse(batch.getReversibleQty(), BigDecimal.ZERO);
            if (reversible.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal take = remaining.min(reversible);
            PmProductionEntryPositionSel position = new PmProductionEntryPositionSel();
            position.setPositionId(0L);
            position.setCount(take);
            position.setExternalBatchNo(Objects.toString(batch.getExternalBatchNo(), ""));
            position.setProductionDate(batch.getProductionDate());
            position.setExpiryDate(batch.getExpiryDate());
            positions.add(position);
            remaining = remaining.subtract(take);
        }
        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            log.warn("Split position batch prefill insufficient, skip dims prefill, qty={}, shortage={}", qty, remaining);
            return new ArrayList<>();
        }
        return positions;
    }

    @NotNull
    private PmProductionEntry buildNewBase(PmProductionEntry base,
                                           WmsEntryTypeEnum entryTypeEnum) {
        PmProductionEntry newBase = new PmProductionEntry();
        BeanUtil.copyProperties(base, newBase);
        newBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        newBase.setBillCode(null);
        newBase.setInstanceId(null);
        newBase.setEntryId(IdWorker.getId());
        newBase.setRemarks(null);
        newBase.setBillCode(null);
        newBase.setBillDate(new Date());
        newBase.setCreateBy(CommonConstants.SYSTEM_BY);
        newBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        newBase.setPreparedName(null);
        newBase.setWarehouseName(null);
        newBase.setWarehouseId(null);
        newBase.setEntryType(entryTypeEnum.getEntryType());
        return newBase;
    }

    public void productionOrderBusinessHandle(BizProductionOrderBase productionOrderBase,
                                              Map<Long, PmProductionEntryProduct> productMap,
                                              boolean saleEntryFlag,
                                              boolean productionEntryFlag) {
        log.info("production order business handle");
        List<BizProductionOrderProduct> orderProducts = productionOrderProductService
                .getBizProductionOrderProductByOrderId(productionOrderBase.getId());
        if (CollUtil.isEmpty(orderProducts)) {
            return;
        }
        // 生产任务单实际入库数量回填
        if (productionEntryFlag) {
            setProductionOrderActualNumAndActualCompletionDate(productMap, orderProducts);
            // 生产任务单入库状态处理
            setProductionEntryStatus(productionOrderBase, orderProducts);
            //触发生产任务单单据状态自检
            // TODO: 2025/7/28
            productionOrderBaseService.updateProductionStatus(productionOrderBase);
        }
        if (Objects.nonNull(productionOrderBase.getSourceOrderId()) && Objects.nonNull(productionOrderBase.getSaleId())
                && saleEntryFlag) {
            //更改生产任务单源单据入库状态
            sourceSalesOrderChangeEntryStatus(productionOrderBase, productMap.values().stream().toList());
        }

    }

    private void sourceSalesOrderChangeEntryStatus(BizProductionOrderBase productionOrderBase,
                                                   List<PmProductionEntryProduct> orderProducts) {

        // 供货计划按 SKU 回写入库量，同一 SPU 下的不同 SKU 不能合并。
        Map<String, OrderQuantityTransmissionVo.PdNum> pdNumMap = new HashMap<>(orderProducts.size());

        for (PmProductionEntryProduct product : orderProducts) {
            BigDecimal entryCount = product.getEntryCount();
            if (Objects.isNull(entryCount)) {
                continue;
            }
            // 入库数量>冻结数量，则取冻结数量为入库变更销售订单入库数量，超量生产和超量入库部分不回填触发
            if (entryCount.compareTo(product.getNeedFreezeNum()) > 0) {
                entryCount = product.getNeedFreezeNum();
            }
            String key = product.getPdId() + ":" + product.getSkuPdId();
            if (pdNumMap.containsKey(key)) {
                OrderQuantityTransmissionVo.PdNum pdNum = pdNumMap.get(key);
                pdNum.setNormalQuantity(entryCount.add(pdNum.getNormalQuantity()));
                continue;
            }
            OrderQuantityTransmissionVo.PdNum pdNum = new OrderQuantityTransmissionVo.PdNum();
            pdNum.setPdId(product.getPdId());
            pdNum.setSkuPdId(product.getSkuPdId());
            pdNum.setNormalQuantity(entryCount);
            pdNumMap.put(key, pdNum);
        }
        if (MapUtil.isEmpty(pdNumMap)) {
            return;
        }
        OrderQuantityTransmissionVo transmission = new OrderQuantityTransmissionVo();
        transmission.setId(productionOrderBase.getSaleId());
        transmission.setPdNums(pdNumMap.values().stream().toList());

        Integer sourceType = productionOrderBase.getSaleType();

        BizSupplyPlanBase bizSupplyPlanBase = bizSupplyPlanProcessService.getById(productionOrderBase.getSourceOrderId());
        if (Objects.nonNull(bizSupplyPlanBase)) {
            transmission.setId(productionOrderBase.getSourceOrderId());
            bizSupplyPlanProcessService.sourceProductionReceiptOrder(transmission);
        } else if (Objects.equals(sourceType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            //1.内销
            domesticOrderProcessService.sourceProductionReceiptOrder(transmission);
        } else if (Objects.equals(sourceType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            //2.外销
            exportOrderProcessService.sourceProductionReceiptOrder(transmission);
        } else if (Objects.equals(sourceType, BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
            //3.赠品
            giveawayOrderProcessService.sourceProductionReceiptOrder(transmission);
        }
        //生成出运计划单
        autoGenerationOrderService.supplyPlanToWmsInvoice(productionOrderBase.getSourceOrderId());
    }

    private void setProductionEntryStatus(BizProductionOrderBase productionOrderBase,
                                          List<BizProductionOrderProduct> orderProducts) {
        if (orderProducts.stream().anyMatch(p -> (Objects.isNull(p.getActualNum()) ? BigDecimal.ZERO : p.getActualNum())
                .compareTo(p.getProductionNum()) < 0)) {
            // 生产任务单变为部分入库、部分生产
            productionOrderBase.setEntryStatus(WmsEntryStatusEnum.PART_ENTRY.getEntryStatus());
        } else {
            // 生产任务单变为已入库、以生产
            productionOrderBase.setEntryStatus(WmsEntryStatusEnum.IS_ENTRY.getEntryStatus());
        }
        productionOrderBaseService.updateById(productionOrderBase);
    }

    private void setProductionOrderActualNumAndActualCompletionDate(Map<Long, PmProductionEntryProduct> productMap,
                                                                    List<BizProductionOrderProduct> orderProducts) {
        orderProducts.forEach(p -> {
            if (productMap.containsKey(p.getSkuPdId())) {
                PmProductionEntryProduct product = productMap.get(p.getSkuPdId());
                BigDecimal entryCount = product.getEntryCount();
                // 入库数量>待入库数量，则取待入库数量为生产入库数量，超量入库部分不触发回填
                if (entryCount.compareTo(product.getUnEntryCount()) > 0) {
                    entryCount = product.getUnEntryCount();
                }
                p.setActualNum(entryCount
                        .add((Objects.isNull(p.getActualNum()) ? BigDecimal.ZERO : p.getActualNum())));
            }
        });
        productionOrderProductService.updateBatchById(orderProducts);
    }
}
