package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizArrivalWarnBase;
import com.huake.erp.business.entity.BizSaleReturnOrder;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizArrivalWarnService;
import com.huake.erp.business.service.BizSaleReturnOrderService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmReqDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSaleReturnEntryPositionSel;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.enums.WmsInspectionResultEnum;
import com.huake.erp.wms.enums.WmsInspectionStatusEnum;
import com.huake.erp.wms.service.inv.WmsSaleReturnCostIntegrationService;
import com.huake.erp.wms.service.wms.WmsEntryRemoteService;
import com.huake.erp.wms.service.wms.WmsSaleReturnEntryRemoteService;
import com.huake.erp.wms.vo.req.WmsInspectionEntryVo;
import com.huake.erp.wms.vo.req.WmsSaleReturnEntryUpsertVo;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 销售退货入库单审核通过后的自动业务处理。
 *
 * @author kimi
 * @since 2026-08-10
 */
@Slf4j
@Service
public class WmsAutoReturnEntryService {
    @Resource
    private WmsSaleReturnEntryService saleReturnEntryService;
    @Resource
    private WmsSaleReturnEntryProductService saleReturnEntryProductService;
    @Resource
    private BizSaleReturnOrderService bizSaleReturnOrderService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    @Resource
    private BizArrivalWarnService arrivalWarnService;
    @Resource
    private WmsAutoCommonEntryService wmsAutoCommonEntryService;
    @Resource
    private WmsSaleReturnEntryRemoteService wmsSaleReturnEntryRemoteService;
    @Resource
    private WmsSaleReturnCostIntegrationService saleReturnCostIntegrationService;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private EntryInboundSagaService entryInboundSagaService;

    /**
     * 检验结果按真实入库产品行回填，不受当前批次展示模式影响。
     *
     * @param entryId 退货入库单ID
     * @param inspectionEntryVos 真实来源行的检验结果
     * @return 回填处理结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult inspectionReturnEntry(Long entryId, List<WmsInspectionEntryVo> inspectionEntryVos) {
        log.info("Send inspection audit through trigger，entryId：{}", entryId);
        WmsSaleReturnEntry entry = saleReturnEntryService.getById(entryId);
        if (Objects.isNull(entry)) {
            return PcsBizEventResult.fail(WmsErrorCode.E44474);
        }
        if (Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())
                || entryInboundSagaService.isConfirmActive(
                        BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue(), entryId)) {
            log.info("退货入库已确认或正在确认，忽略重复检验回填，entryId={}", entryId);
            return PcsBizEventResult.success();
        }
        // 1. 按来源产品行匹配，历史无来源ID时仅允许单一SKU行回退。
        Boolean excessStorageParam = saleReturnEntryService.getExcessStorageParams().getData();
        saleReturnEntryService.update(new LambdaUpdateWrapper<WmsSaleReturnEntry>()
                .eq(WmsSaleReturnEntry::getEntryId, entryId)
                .set(WmsSaleReturnEntry::getInspectionStatus, WmsInspectionStatusEnum.VERIFIED.getValue()));
        Map<String, WmsInspectionEntryVo> inspectionMap = inspectionEntryVos.stream()
                .filter(item -> item.getSourceEntryProductId() != null)
                .collect(Collectors.toMap(item -> String.valueOf(item.getSourceEntryProductId()), Function.identity(),
                        (first, second) -> {
                            throw new ServiceException(WmsErrorCode.SALE_RETURN_ENTRY_SOURCE_CHANGED);
                        }));
        Map<String, WmsInspectionEntryVo> legacyInspectionMap = inspectionEntryVos.stream()
                .filter(item -> item.getSourceEntryProductId() == null)
                .collect(Collectors.toMap(WmsInspectionEntryVo::groupPdSkuPd, Function.identity(),
                        (first, second) -> {
                            throw new ServiceException(WmsErrorCode.SALE_RETURN_ENTRY_SOURCE_CHANGED);
                        }));
        List<WmsSaleReturnEntryProduct> products = saleReturnEntryProductService.getProductByOrderId(entryId);
        Map<String, Long> sourceCounts = products.stream().collect(Collectors.groupingBy(
                WmsSaleReturnEntryProduct::groupPdSkuPd, Collectors.counting()));
        products.forEach(product -> {
            WmsInspectionEntryVo inspectionEntryVo = inspectionMap.get(String.valueOf(product.getId()));
            if (inspectionEntryVo == null) {
                inspectionEntryVo = legacyInspectionMap.get(product.groupPdSkuPd());
                if (inspectionEntryVo != null && sourceCounts.get(product.groupPdSkuPd()) != 1) {
                    throw new ServiceException(WmsErrorCode.SALE_RETURN_ENTRY_SOURCE_CHANGED);
                }
            }
            if (Objects.isNull(inspectionEntryVo)) {
                return;
            }
            BeanUtil.copyProperties(inspectionEntryVo, product);
            if (Objects.equals(entry.getEntryType(), WmsEntryTypeEnum.NORM.getEntryType())
                    && Boolean.FALSE.equals(excessStorageParam)
                    && product.getQualifiedNum().compareTo(product.getUnEntryCount()) > 0) {
                product.setWarehouseEntryCount(product.getUnEntryCount());
            } else {
                product.setWarehouseEntryCount(product.getQualifiedNum());
            }
        });
        // 2. 保留真实行数量与合格仓位，禁止按当前批次开关汇总重拆。
        for (WmsSaleReturnEntryProduct product : products) {
            BigDecimal remaining = product.getWarehouseEntryCount();
            if (remaining == null || product.getPositionSelList() == null) {
                continue;
            }
            List<WmsSaleReturnEntryPositionSel> positions = new ArrayList<>();
            for (WmsSaleReturnEntryPositionSel position : product.getPositionSelList()) {
                if (position == null || position.getCount() == null) {
                    throw new ServiceException(WmsErrorCode.PD_SELECT_POS_TOTAL_COUNT_ERROR, product.getPdCnName());
                }
                BigDecimal quantity = position.getCount().min(remaining);
                if (quantity.signum() > 0) {
                    position.setCount(quantity);
                    positions.add(position);
                    remaining = remaining.subtract(quantity);
                }
            }
            if (remaining.signum() > 0) {
                throw new ServiceException(WmsErrorCode.PD_SELECT_POS_TOTAL_COUNT_ERROR, product.getPdCnName());
            }
            product.setPositionSelList(positions);
        }
        saleReturnEntryProductService.saveSourceProducts(products, entryId);
        log.info("退货入库检验结果回填完成，entryId={}，sourceRows={}", entryId, products.size());
        return PcsBizEventResult.success();
    }

    /**
     * 审批通过后冻结退货确认请求；活动Saga复用原请求。
     *
     * @param formId 退货入库单ID
     * @return 审批业务处理结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult saleReturnEntryApprovedBusiness(Long formId) {
        log.info("sale return entry approved business，formId：{}", formId);
        // 1. 核对单据与活动确认，重试保留原冻结报文。
        WmsSaleReturnEntry base = saleReturnEntryService.getById(formId);
        if (Objects.isNull(base)) {
            return PcsBizEventResult.fail(WmsErrorCode.E44474);
        }
        if (entryInboundSagaService.isConfirmActive(
                BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue(), base.getEntryId())) {
            log.info("销售退货入库已有活动确认 Saga，保留冻结请求，entryId={}", formId);
            return PcsBizEventResult.success();
        }
        // 2. 冻结真实来源及数量，登记确认 Saga 后由原完成步骤处理拆单。
        RecordTimeUtil.task("sale return entry approved business...");
        List<WmsSaleReturnEntryProduct> oldProducts = saleReturnEntryProductService.getProductByOrderId(formId);
        List<WmsSaleReturnEntryProduct> products = filterEntryProducts(oldProducts);
        BizArrivalWarnBase arrivalWarnBase = new BizArrivalWarnBase();
        if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue())) {
            if (CollUtil.isEmpty(products)) {
                // 无可入库产品行时保持原同步语义：抛错回滚整个审核事务
                throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, base.getBillCode());
            }
            // 每次审核登记独立取号（采购入库 ERP-ENTRY-CONFIRM 同款模式）：确认链路被 WMS 明确拒绝终态
            // 关闭后撤回重审会重新登记 Saga，复用固定操作号必撞 wms_saga_step 唯一键报 16668（TX-113）；
            // 存在活动确认 Saga 且本单已有操作号时沿用当前号，与登记侧幂等跳过口径一致，
            // 避免覆盖未完成 Saga 的完成校验锚点
            if (!entryInboundSagaService.isConfirmActive(
                    BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue(), base.getEntryId())
                    || base.getWmsInboundOperationId() == null || base.getWmsInboundOperationId().isBlank()) {
                base.setWmsInboundOperationId(
                        "ERP-SALE-RETURN-INBOUND-" + base.getEntryId() + "-" + IdWorker.getId());
                saleReturnEntryService.updateById(base);
            }
            // 入库日期为日期粒度时补齐时分秒并回写，库存生效时间不再落在零点
            stampSaleReturnEffectiveTime(base);
            WarehouseOperationReqDto<InboundReceiptConfirmReqDto> request =
                    wmsSaleReturnEntryRemoteService.prepareConfirm(base, products);
            // 审核事务内登记确认 Saga（确认入库 -> ERP 完成回写），提交后再派发 WMS；
            // WMS 失败不再阻断审核事务，由 Saga 按原操作号重试或转人工修复。
            entryInboundSagaService.registerPreparedConfirm(WmsActionTypeEnum.INBOUND, request,
                    BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue(), base.getEntryId(), base.getBillCode(),
                    SaleReturnEntryCompletionSagaHandler.HANDLER_KEY, JSON.toJSONString(saleReturnSagaContext(base)));
            RecordTimeUtil.printAndClear();
            return PcsBizEventResult.success();
        }
        // 无销售退货单来源：不涉及 WMS 动作，保持同步完成与通知单生成
        RecordTimeUtil.start("sale return entry approve status update");
        saleReturnEntryService.update(new LambdaUpdateWrapper<WmsSaleReturnEntry>()
                .eq(WmsSaleReturnEntry::getEntryId, formId)
                .set(WmsSaleReturnEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        RecordTimeUtil.stop();
        fillArrivalWarnBase(arrivalWarnBase, base);
        arrivalWarnService.generateArrivalWarn(arrivalWarnBase, BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue(),
                BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue());
        RecordTimeUtil.printAndClear();
        return PcsBizEventResult.success();
    }

    /**
     * 销售退货入库单入库日期补齐时分秒并回写：零点入库日期按“业务日期当天 + 当前
     * 时分秒”回写单据，本次与后续重复组装报文读取同一落库值，库存生效时间不落在零点。
     *
     * @param base 销售退货入库单
     */
    private void stampSaleReturnEffectiveTime(WmsSaleReturnEntry base) {
        Date stamped = WmsEntryRemoteService.ensureTimeOfDay(base.getEntryDate());
        if (stamped == base.getEntryDate()) {
            return;
        }
        base.setEntryDate(stamped);
        saleReturnEntryService.update(new LambdaUpdateWrapper<WmsSaleReturnEntry>()
                .eq(WmsSaleReturnEntry::getEntryId, base.getEntryId())
                .set(WmsSaleReturnEntry::getEntryDate, stamped));
    }

    /**
     * 确认入库成功后的 ERP 完成链路：回执一致性校验、退货成本结转、产品成本回写、
     * 入库单状态 CAS 推进、退货拆单、销售退货单状态回填和入库通知单生成。
     *
     * <p>由销售退货入库完成 Saga 步骤调用，全部数据从库内重读，重试幂等。</p>
     *
     * @param entryId 入库单 ID
     * @param resultData 确认回执还原对象
     */
    @Transactional(rollbackFor = Exception.class)
    public void completeSaleReturnEntryAfterConfirm(Long entryId, Object resultData) {
        WmsSaleReturnEntry base = saleReturnEntryService.getById(entryId);
        if (Objects.isNull(base)) {
            throw new ServiceException(WmsErrorCode.E44474);
        }
        if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            log.info("销售退货入库已完成，完成步骤幂等跳过，entryId={}", entryId);
            return;
        }
        RecordTimeUtil.task("sale return entry confirm completion...");
        List<WmsSaleReturnEntryProduct> oldProducts = saleReturnEntryProductService.getProductByOrderId(entryId);
        List<WmsSaleReturnEntryProduct> products = filterEntryProducts(oldProducts);
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, base.getBillCode());
        }
        BizSaleReturnOrder returnOrder = bizSaleReturnOrderService.getById(base.getSourceBillId());
        if (returnOrder == null) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, base.getSourceBillId());
        }
        log.info("Sales return warehousing::norm entry");
        InboundReceiptConfirmRespDto response = wmsSaleReturnEntryRemoteService.toConfirmResult(resultData);
        wmsSaleReturnEntryRemoteService.validateConfirmResponse(base.getWmsInboundOperationId(), response, products);
        RecordTimeUtil.start("wms sale return inbound cost settle");
        saleReturnCostIntegrationService.settle(base, products);
        saleReturnEntryProductService.updateBatchById(products);
        RecordTimeUtil.stop();
        // 状态 CAS：执行中 -> 已完成，并按流程配置恢复稳定审核状态（启用审批为已通过，
        // 未启用审批为无审批），避免完成后审核状态停留在审批中；被并发作废时条件更新失败进入人工修复
        boolean completed = saleReturnEntryService.update(new LambdaUpdateWrapper<WmsSaleReturnEntry>()
                .set(WmsSaleReturnEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(WmsSaleReturnEntry::getFlowState, BizCommonCheckUtils.stableApprovalStatus(base.getInstanceId()))
                .eq(WmsSaleReturnEntry::getEntryId, entryId)
                .eq(WmsSaleReturnEntry::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue()));
        if (!completed) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_STATUS_CHANGED, base.getBillCode());
        }
        RecordTimeUtil.start("entry split order");
        boolean orderCompleted = handleReturnEntrySplit(base, products, oldProducts);
        List<WmsSaleReturnEntry> unCompletedList = saleReturnEntryService.list(new LambdaQueryWrapper<WmsSaleReturnEntry>()
                .eq(WmsSaleReturnEntry::getSourceBillId, base.getSourceBillId())
                .ne(WmsSaleReturnEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isNotEmpty(unCompletedList)) {
            orderCompleted = false;
        }
        RecordTimeUtil.stop();
        bizSaleReturnOrderService.updateEntryStatus(base.getSourceBillId(), orderCompleted);
        BizArrivalWarnBase arrivalWarnBase = new BizArrivalWarnBase();
        wmsAutoCommonEntryService.buildSaleOrderInfo(returnOrder.getSourceBillType(), returnOrder.getSourceBillId(), arrivalWarnBase);
        if (Objects.equals(returnOrder.getSourceBillType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            BizAfterSalesOrder afterSalesOrder = afterSalesOrderService.getById(returnOrder.getSourceBillId());
            wmsAutoCommonEntryService.buildSaleOrderInfo(afterSalesOrder.getSourceBillType(), afterSalesOrder.getSourceBillId(), arrivalWarnBase);
        }
        arrivalWarnBase.setPurchaseOrderId(returnOrder.getId());
        arrivalWarnBase.setPurchaseOrderCode(returnOrder.getBillCode());
        arrivalWarnBase.setPurchaseOrderBy(returnOrder.getCreateBy());
        arrivalWarnBase.setPurchaseOrderByName(returnOrder.getCreateName());
        fillArrivalWarnBase(arrivalWarnBase, base);
        arrivalWarnService.generateArrivalWarn(arrivalWarnBase, BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue(),
                BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue());
        RecordTimeUtil.printAndClear();
    }

    /**
     * 筛出本次实际退货入库的产品行。
     */
    private List<WmsSaleReturnEntryProduct> filterEntryProducts(List<WmsSaleReturnEntryProduct> oldProducts) {
        return oldProducts.stream()
                .filter(product -> Objects.nonNull(product.getWarehouseEntryCount())
                        && product.getWarehouseEntryCount().compareTo(BigDecimal.ZERO) > 0)
                .toList();
    }

    /**
     * 组装销售退货入库单 Saga 冻结上下文。
     */
    private EntrySagaContext saleReturnSagaContext(WmsSaleReturnEntry base) {
        EntrySagaContext context = new EntrySagaContext();
        context.setEntryId(base.getEntryId());
        context.setBillCode(base.getBillCode());
        context.setTenantId(base.getTenantId());
        context.setOrgId(base.getOrgId());
        context.setEntryBillType(BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue());
        context.setSourceBillType(base.getSourceBillType());
        return context;
    }

    /**
     * 回填入库通知单的入库单基本字段。
     */
    private void fillArrivalWarnBase(BizArrivalWarnBase arrivalWarnBase, WmsSaleReturnEntry base) {
        arrivalWarnBase.setStorageDate(base.getEntryDate());
        arrivalWarnBase.setWarehouseId(base.getWarehouseId());
        arrivalWarnBase.setWarehouseName(base.getWarehouseName());
        arrivalWarnBase.setEntryOrderId(base.getEntryId());
        arrivalWarnBase.setEntryOrderCode(base.getBillCode());
    }

    private boolean handleReturnEntrySplit(WmsSaleReturnEntry base, List<WmsSaleReturnEntryProduct> products,
                                           List<WmsSaleReturnEntryProduct> oldProducts) {
        boolean completed = true;
        if (Objects.equals(base.getEntryType(), WmsEntryTypeEnum.NORM.getEntryType())) {
            boolean hasUnqualified = products.stream().anyMatch(product -> product.getArrivalCount().compareTo(product.getWarehouseEntryCount()) > 0
                    && CollUtil.contains(CollUtil.toList(WmsInspectionResultEnum.UN_QUALIFIED.getValue(),
                    WmsInspectionResultEnum.PART_QUALIFIED.getValue()), product.getInspectionResult()));
            if (hasUnqualified) {
                returnEntryInferiorQualityHandle(base, oldProducts);
                return false;
            }
            if (products.stream().anyMatch(product -> product.getUnEntryCount().compareTo(product.getWarehouseEntryCount()) > 0)) {
                saleEntryArrearsHandle(base, oldProducts);
                return false;
            }
        } else if (Objects.equals(base.getEntryType(), WmsEntryTypeEnum.INFERIOR.getEntryType())
                && products.stream().anyMatch(product -> product.getUnEntryCount().compareTo(product.getWarehouseEntryCount()) > 0)) {
            saleEntryArrearsHandle(base, oldProducts);
            return false;
        }
        return completed;
    }

    @NotNull
    private WmsSaleReturnEntry buildReturnNewBase(WmsSaleReturnEntry base, WmsEntryTypeEnum entryTypeEnum) {
        WmsSaleReturnEntry newBase = new WmsSaleReturnEntry();
        BeanUtil.copyProperties(base, newBase);
        newBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        newBase.setBillCode(null);
        newBase.setInstanceId(null);
        newBase.setEntryId(IdWorker.getId());
        newBase.setRemarks(null);
        newBase.setBillDate(new Date());
        newBase.setCooperationBy(CommonConstants.ZERO_LONG);
        newBase.setCreateBy(CommonConstants.SYSTEM_BY);
        newBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        newBase.setPreparedName(null);
        newBase.setWarehouseName(null);
        newBase.setWarehouseId(null);
        newBase.setEntryType(entryTypeEnum.getEntryType());
        if (Objects.equals(entryTypeEnum.getEntryType(), WmsEntryTypeEnum.NORM.getEntryType())) {
            newBase.setEntryDate(null);
            newBase.setInspectionStatus(WmsInspectionStatusEnum.EMPTY.getValue());
        }
        return newBase;
    }

    /**
     * 销售退货质检不合格触发的次品拆单。
     *
     * <p>拆单生成的次品入库单直接默认入组织次品仓：主表与明细行回填次品仓，
     * 避免详情接口主表仓库为空、用户提交前还需手工选仓。组织无启用次品仓时
     * 保持主表仓库为空，仍由用户手工选择后提交。</p>
     *
     * @param entryBase 源销售退货入库单
     * @param products  源入库单产品
     */
    private void returnEntryInferiorQualityHandle(WmsSaleReturnEntry entryBase, List<WmsSaleReturnEntryProduct> products) {
        log.info("sale return entry substandard product disassembly data assembly entryBase = {}, products = {}",
                JSONObject.toJSONString(entryBase), JSONObject.toJSONString(products));
        List<WmsSaleReturnEntryProduct> inferiorQualityProducts = products.stream()
                .filter(product -> product.getArrivalCount().compareTo(product.getQualifiedNum()) > 0).toList();
        if (CollUtil.isEmpty(inferiorQualityProducts)) {
            return;
        }
        WmsSaleReturnEntry newBase = buildReturnNewBase(entryBase, WmsEntryTypeEnum.INFERIOR);
        // 次品默认入组织次品仓；次品仓被停用等取不到时保持为空，由用户手工选择
        SysWarehouse defectiveWarehouse = warehouseService.getDefectiveWarehouse(entryBase.getOrgId());
        if (Objects.nonNull(defectiveWarehouse)) {
            newBase.setWarehouseId(defectiveWarehouse.getWarehouseId());
            newBase.setWarehouseName(defectiveWarehouse.getWarehouseName());
        }
        WmsSaleReturnEntryUpsertVo upsertVo = new WmsSaleReturnEntryUpsertVo();
        newBase.setInspectionStatus(WmsInspectionStatusEnum.VERIFIED.getValue());
        upsertVo.setEntry(newBase);
        upsertVo.setProducts(CollUtil.trans(inferiorQualityProducts, product -> {
            WmsSaleReturnEntryProduct newProduct = new WmsSaleReturnEntryProduct();
            BeanUtil.copyProperties(product, newProduct);
            newProduct.setUnEntryCount(product.getUnEntryCount().subtract(product.getWarehouseEntryCount()));
            BigDecimal inferiorQualityCount = product.getArrivalCount().subtract(product.getQualifiedNum());
            newProduct.setArrivalCount(inferiorQualityCount);
            newProduct.setWarehouseEntryCount(inferiorQualityCount);
            newProduct.setQualifiedNum(BigDecimal.ZERO);
            newProduct.setPositionSelList(CollUtil.newArrayList());
            newProduct.setInspectionResult(WmsInspectionResultEnum.UN_QUALIFIED.getValue());
            newProduct.setEntryUnitPrice(null);
            newProduct.setEntryCost(null);
            // 明细行仓库同步为次品仓，与主表保持一致
            if (Objects.nonNull(defectiveWarehouse)) {
                newProduct.setWarehouseId(defectiveWarehouse.getWarehouseId());
                newProduct.setWarehouseName(defectiveWarehouse.getWarehouseName());
            }
            return newProduct;
        }).stream().toList());
        saleReturnEntryService.add(upsertVo);
    }

    private void saleEntryArrearsHandle(WmsSaleReturnEntry entryBase, List<WmsSaleReturnEntryProduct> oldProducts) {
        log.info("sale return entry overdue product disassembly data assembly");
        List<WmsSaleReturnEntryProduct> arrearsProducts = oldProducts.stream()
                .filter(product -> product.getUnEntryCount().compareTo(product.getWarehouseEntryCount()) > 0).toList();
        if (CollUtil.isEmpty(arrearsProducts)) {
            return;
        }
        WmsSaleReturnEntry newBase = buildReturnNewBase(entryBase, WmsEntryTypeEnum.NORM);
        WmsSaleReturnEntryUpsertVo upsertVo = new WmsSaleReturnEntryUpsertVo();
        upsertVo.setEntry(newBase);
        upsertVo.setProducts(CollUtil.trans(arrearsProducts, product -> {
            WmsSaleReturnEntryProduct newProduct = new WmsSaleReturnEntryProduct();
            BeanUtil.copyProperties(product, newProduct);
            BigDecimal unEntryCount = product.getUnEntryCount().subtract(product.getWarehouseEntryCount());
            newProduct.setUnEntryCount(unEntryCount);
            newProduct.setArrivalCount(unEntryCount);
            newProduct.setWarehouseEntryCount(null);
            newProduct.setQualifiedNum(null);
            newProduct.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
            newProduct.setPositionSelList(CollUtil.newArrayList());
            newProduct.setEntryCost(null);
            return newProduct;
        }).stream().toList());
        saleReturnEntryService.add(upsertVo);
    }
}
