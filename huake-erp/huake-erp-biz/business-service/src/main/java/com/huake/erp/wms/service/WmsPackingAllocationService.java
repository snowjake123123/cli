package com.huake.erp.wms.service;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderProductSkuService;
import com.huake.erp.common.service.BizOrderPreAuthorizeService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizOrderPreAuthorizeVo;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.api.dto.AllocatedInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.AllocationCandidateOptionPageReqDto;
import com.huake.erp.wms.api.dto.AllocationCandidateOptionPageRespDto;
import com.huake.erp.wms.api.dto.AllocationDemandItemDto;
import com.huake.erp.wms.api.dto.AllocationReallocateReqDto;
import com.huake.erp.wms.api.dto.AllocationReallocateRespDto;
import com.huake.erp.wms.api.dto.AllocationRecommendItemDto;
import com.huake.erp.wms.api.dto.AllocationRecommendItemRespDto;
import com.huake.erp.wms.api.dto.AllocationRecommendReqDto;
import com.huake.erp.wms.api.dto.AllocationRecommendRespDto;
import com.huake.erp.wms.api.dto.AllocationRecommendSourceRespDto;
import com.huake.erp.wms.api.dto.AllocationSaveValidationReqDto;
import com.huake.erp.wms.api.dto.AllocationSaveValidationRespDto;
import com.huake.erp.wms.api.dto.AllocationSourceItemDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsPackingAllocationPostProcess;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.wms.internal.model.InvoiceStockUpBucket;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import com.huake.erp.wms.vo.req.WmsPackingAllocationDetailReqVo;
import com.huake.erp.wms.vo.req.WmsPackingAllocationOptionPageReqVo;
import com.huake.erp.wms.vo.req.WmsPackingAllocationSaveItemReqVo;
import com.huake.erp.wms.vo.req.WmsPackingAllocationSaveReqVo;
import com.huake.erp.wms.vo.resp.WmsPackingAllocationItemRespVo;
import com.huake.erp.wms.vo.resp.WmsPackingAllocationOptionRespVo;
import com.huake.erp.wms.vo.resp.WmsPackingAllocationResultRespVo;
import com.huake.erp.wms.vo.resp.WmsPackingAllocationSaveRespVo;
import com.huake.erp.wms.vo.resp.WmsPackingAllocationSkuTabRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 拣配包装手工分配 ERP 薄编排服务。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Slf4j
@Service
public class WmsPackingAllocationService {

    private static final String MANUAL_ALLOCATION_PARAM = "IS_ENABLED_PICKING_PACKING_MANUAL_ALLOCATION";
    private static final int REALLOCATION_REASON_CODE = 1;
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Resource
    private WmsPackingBaseService packingBaseService;
    @Resource
    private WmsPackingProductService packingProductService;
    @Resource
    private WmsPackingProductSkuService packingProductSkuService;
    @Resource
    private WmsInvoiceService invoiceService;
    @Resource
    private WmsInvoiceProductService invoiceProductService;
    @Resource
    private WmsInvoiceAllocationSupport allocationSupport;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private SysParamSettingService paramSettingService;
    @Resource
    private WmsInvRemoteQueryService invRemoteQueryService;
    @Resource
    private RemoteWmsOperateService remoteWmsOperateService;
    @Resource
    private WmsPackingAllocationPostProcessService postProcessService;
    @Resource
    private BizOrderPreAuthorizeService preAuthorizeService;
    @Resource
    private WmsPackingOperationLockService packingOperationLockService;
    @Resource
    private PackingPickSagaService packingPickSagaService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private SysWarehouseService sysWarehouseService;
    @Resource
    private BizAfterSalesOrderProductSkuService afterSalesOrderProductSkuService;

    /**
     * 查询当前包装产品的 SKU 页签及各 SKU 已保存分配（产品行维度，一次返回全部页签明细）。
     *
     * @param request 分配详情查询条件
     * @return 当前产品行全部 SKU 的分配结果
     */
    public WmsPackingAllocationResultRespVo detail(WmsPackingAllocationDetailReqVo request) {
        // 详情只读展示不解析备货方式，跳过备货桶构建（含 WMS 承诺汇总远程调用），降低打开耗时
        PackingAllocationContext context = loadContext(request.getPackingId(), request.getPackingProductId(),
                false, false);
        boolean batchManagementEnabled = batchSwitchService.enabled();
        return detail(context, batchManagementEnabled);
    }

    private WmsPackingAllocationResultRespVo detail(
            PackingAllocationContext context,
            boolean batchManagementEnabled) {
        List<AllocatedInventoryRespDto> allAllocations = allocatedInventory(context, context.skuPdIds(), true);
        Map<Long, List<WmsPackingAllocationItemRespVo>> itemsBySku = currentAllocationItems(
                allAllocations, batchManagementEnabled);
        // 已提交单据（执行中/已完成）为只读历史查看，按提交时点冻结剩余有效天数并同基准
        // 重判效期状态，两字段保持一致；未提交单据保持 WMS 实时口径（分配编辑看实时剩余天数）。
        // 拣配包装单无提交时间字段，以单据更新时间作为提交时点近似
        boolean submitted = !Objects.equals(context.packing().getBillStatus(),
                BizOrderStatusEnum.UN_COMPLETED.getValue());
        LocalDate submittedDate = WmsAllocatedPositionUtil.toBaseDate(context.packing().getUpdateTime());
        itemsBySku.values().forEach(items -> items.forEach(item -> {
            item.setRemainingDays(WmsAllocatedPositionUtil.resolveRemainingDays(
                    item.getExpiryDate(), item.getRemainingDays(), submittedDate, submitted));
            Integer frozenStatus = WmsAllocatedPositionUtil.resolveExpiryStatus(
                    item.getExpiryDate(), submittedDate, submitted);
            if (frozenStatus != null) {
                item.setExpiryStatus(frozenStatus);
            }
        }));
        // "可分配量"是换配编辑时该货源的实时可分配库存口径，仅未完成单据可换配有意义；
        // 执行中/已完成单据的弹窗为只读历史查看，实时库存与当时分配事实无关且随库存波动，清空避免误读
        // 历史非标准仓分配只能查看；整行换配尚不支持该身份，不展示可调整上限。
        if (submitted || hasNonStandardAllocations(allAllocations)) {
            itemsBySku.values().forEach(items -> items.forEach(
                    item -> item.setMaxTargetAllocationQty(null)));
        }
        WmsPackingAllocationResultRespVo response = baseResult(context);
        response.setSkuTabs(buildSkuTabs(context, itemsBySku));
        applyTotals(response);
        return response;
    }

    /**
     * 分页查询仓库、仓位、系统批次、外部批次四级级联选项。
     *
     * @param request 分配候选分页条件
     * @return 分配候选分页结果
     */
    public Page<WmsPackingAllocationOptionRespVo> optionPage(WmsPackingAllocationOptionPageReqVo request) {
        log.debug("查询拣配分配级联选项，packingId={}，packingProductId={}，optionType={}",
                request.getPackingId(), request.getPackingProductId(), request.getOptionType());
        // 1. 校验包装产品与 SKU，并按本次批次模式处理级联层级（级联选项需解析备货方式，加载备货桶）。
        PackingAllocationContext context = loadContext(request.getPackingId(), request.getPackingProductId(),
                false, true);
        boolean batchManagementEnabled = batchSwitchService.enabled();
        if (!batchManagementEnabled && isBatchOption(request.getOptionType())) {
            log.debug("批次管理关闭，返回空批次级联，packingId={}，optionType={}",
                    request.getPackingId(), request.getOptionType());
            return new Page<>(request.getPageNum(), request.getPageSize(), 0);
        }
        SkuView sku = resolveSku(context, request.getSkuPdId());
        AllocationCandidateOptionPageReqDto remote = new AllocationCandidateOptionPageReqDto();
        remote.setOrgId(context.packing().getOrgId());
        remote.setPageNum(request.getPageNum().longValue());
        remote.setPageSize(request.getPageSize().longValue());
        remote.setOptionType(request.getOptionType());
        remote.setPdId(context.product().getPdId());
        remote.setSkuPdId(sku.skuPdId());
        remote.setWarehouseType(WarehouseTypeEnum.STANDARD.getValue());
        remote.setStockUpType(sku.stockUpType());
        remote.setReservationBill(context.reservationBill());
        remote.setReservationBillProduct(reservationProduct(context, sku));
        remote.setExecutionBill(context.executionBill());
        remote.setExecutionBillProduct(executionProduct(context, sku));
        remote.setWarehouseIds(request.getWarehouseId() == null ? null : List.of(request.getWarehouseId()));
        remote.setPositionIds(request.getPositionId() == null ? null : List.of(request.getPositionId()));
        remote.setSystemBatchNo(request.getSystemBatchNo());
        // 前端空外部批次哨兵 -99 转换为 WMS 空批次口径 0 后透传
        remote.setExternalBatchId(remoteExternalBatchId(request.getExternalBatchId()));
        remote.setKeyword(request.getKeyword());
        remote.setIncludeExpired(true);
        // 2. 查询 WMS 当前候选，并按批次模式收敛响应字段。
        Page<AllocationCandidateOptionPageRespDto> source =
                invRemoteQueryService.allocationCandidateOptionPage(remote);
        Page<WmsPackingAllocationOptionRespVo> result = new Page<>(source.getCurrent(), source.getSize(),
                source.getTotal());
        result.setRecords(source.getRecords().stream()
                .map(dto -> option(dto, sku.skuPdId(), batchManagementEnabled)).toList());
        log.debug("拣配分配级联查询完成，packingId={}，optionType={}，total={}",
                request.getPackingId(), request.getOptionType(), result.getTotal());
        return result;
    }

    /**
     * 按 WMS 当前策略重新推荐产品行全部 SKU 的完整目标集合，不写库存。
     *
     * @param request 分配推荐查询条件
     * @return 当前产品行全部 SKU 的推荐分配结果
     */
    public WmsPackingAllocationResultRespVo recommend(WmsPackingAllocationDetailReqVo request) {
        log.info("开始重新推荐拣配分配，packingId={}，packingProductId={}",
                request.getPackingId(), request.getPackingProductId());
        // 1. 构建产品行全部有效 SKU 的完整需求，并携带当前执行单据身份。
        PackingAllocationContext context = loadContext(request.getPackingId(), request.getPackingProductId(),
                true, true);
        validateAdjustableWarehouses(context);
        boolean batchManagementEnabled = batchSwitchService.enabled();
        List<SkuView> skus = context.skuPdIds().stream()
                .map(skuPdId -> resolveSku(context, skuPdId))
                .filter(sku -> sku.pickingQty().signum() > 0)
                .toList();
        if (skus.isEmpty()) {
            throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_ZERO);
        }
        AllocationRecommendReqDto remote = new AllocationRecommendReqDto();
        remote.setOrgId(context.packing().getOrgId());
        remote.setReservationBill(context.reservationBill());
        remote.setExecutionBill(context.executionBill());
        List<AllocationRecommendItemDto> items = new ArrayList<>();
        for (SkuView sku : skus) {
            AllocationRecommendItemDto item = new AllocationRecommendItemDto();
            item.setReservationBillProduct(reservationProduct(context, sku));
            item.setExecutionBillProduct(executionProduct(context, sku));
            item.setPdId(context.product().getPdId());
            item.setSkuPdId(sku.skuPdId());
            item.setWarehouseType(WarehouseTypeEnum.STANDARD.getValue());
            item.setStockUpType(sku.stockUpType());
            item.setDemandQuantity(sku.pickingQty());
            items.add(item);
        }
        remote.setAllocationItems(items);
        // 2. WMS 虚拟释放本单未拣量后统一重排，任一 SKU 不足均直接失败。
        AllocationRecommendRespDto recommendation = invRemoteQueryService.recommendAllocation(remote);
        if (recommendation.getItems() == null || recommendation.getItems().size() != items.size()) {
            throw new ServiceException(WmsErrorCode.PACKING_RECOMMEND_RESULT_INVALID);
        }
        Map<String, AllocationRecommendItemRespDto> sourceByLine = recommendation.getItems().stream()
                .collect(Collectors.toMap(AllocationRecommendItemRespDto::getLineKey, Function.identity(),
                        (left, right) -> left));
        Map<Long, List<WmsPackingAllocationItemRespVo>> itemsBySku = new LinkedHashMap<>();
        Set<String> fallbackReasons = new LinkedHashSet<>();
        Integer configuredStrategy = null;
        Integer effectiveStrategy = null;
        for (SkuView sku : skus) {
            AllocationRecommendItemRespDto source = sourceByLine.get(sku.lineKey());
            if (source == null) {
                throw new ServiceException(WmsErrorCode.PACKING_RECOMMEND_RESULT_INVALID);
            }
            if (source.getRecommendedQuantity() == null
                    || source.getRecommendedQuantity().compareTo(sku.pickingQty()) != 0) {
                // 错误提示携带 SKU 编码（页签展示口径），内部 skuPdId 不直接暴露给用户
                throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_INCOMPLETE,
                        context.skuByPdId().get(sku.skuPdId()).getSkuPdCode(), sku.pickingQty().subtract(
                                defaultQuantity(source.getRecommendedQuantity())).max(ZERO));
            }
            itemsBySku.put(sku.skuPdId(), aggregateItems(source.getAllocationItems() == null
                    ? Collections.emptyList()
                    : source.getAllocationItems().stream()
                    .map(item -> recommendedItem(item, batchManagementEnabled)).toList(), batchManagementEnabled));
            // 推荐为产品行整体一次请求，策略全局一致，末次赋值与前次相同
            configuredStrategy = source.getConfiguredStrategy();
            effectiveStrategy = source.getEffectiveStrategy();
            if (CharSequenceUtil.isNotBlank(source.getFallbackReason())) {
                fallbackReasons.add(source.getFallbackReason());
            }
        }
        WmsPackingAllocationResultRespVo response = baseResult(context);
        response.setSkuTabs(buildSkuTabs(context, itemsBySku));
        applyTotals(response);
        response.setConfiguredStrategy(configuredStrategy);
        response.setEffectiveStrategy(effectiveStrategy);
        response.setFallbackReasons(new ArrayList<>(fallbackReasons));
        log.info("重新推荐拣配分配完成，packingId={}，packingProductId={}，skuCount={}",
                request.getPackingId(), request.getPackingProductId(), skus.size());
        return response;
    }

    /**
     * 原子替换当前包装产品行全部 SKU 的未拣分配。
     *
     * <p>同一产品行的全部 SKU 使用一个换配请求，并与整单动作 7 共用拣配单锁。</p>
     *
     * @param request 手工换配请求
     * @return 换配后的整行分配结果
     */
    public WmsPackingAllocationSaveRespVo save(WmsPackingAllocationSaveReqVo request) {
        log.info("开始整行换配，packingId={}，packingProductId={}",
                request.getPackingId(), request.getPackingProductId());
        WmsPackingBase packing = packingBaseService.getById(request.getPackingId());
        if (packing == null) {
            throw new ServiceException(WmsErrorCode.PACKING_NOT_EXIST);
        }
        WmsPackingAllocationSaveRespVo response = packingOperationLockService.executeLocked(
                packing.getTenantId(), packing.getOrgId(),
                packing.getPackingId(), () -> saveLocked(request));
        log.info("整行换配完成，packingId={}，packingProductId={}",
                request.getPackingId(), request.getPackingProductId());
        return response;
    }

    /**
     * 在拣配单锁内原子换配当前产品行全部 SKU。
     */
    private WmsPackingAllocationSaveRespVo saveLocked(WmsPackingAllocationSaveReqVo request) {
        long startedAt = System.currentTimeMillis();
        PackingAllocationContext context = loadContext(request.getPackingId(), request.getPackingProductId(),
                true, true);
        long contextAt = System.currentTimeMillis();
        boolean batchManagementEnabled = batchSwitchService.enabled();
        if (packingPickSagaService.isPickActive(context.packing().getPackingId())) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
        // 锁内读取完整历史身份，先拒绝非标准仓分配，避免标准仓整行换配漏掉原分配后重复补量。
        validateAdjustableWarehouses(context);
        // 仓位开关是仓库级字段，一次批量加载，供请求内查重与下发仓位归一复用
        Map<Long, Boolean> positionEnabledByWarehouse = positionManagementByWarehouse(request.getAllocationItems());
        validateSaveRequest(request, context, batchManagementEnabled, positionEnabledByWarehouse);
        Map<Long, SkuView> skuViews = new HashMap<>();
        List<AllocationSourceItemDto> targets = request.getAllocationItems().stream()
                .map(item -> target(context, skuViews, item, batchManagementEnabled, positionEnabledByWarehouse))
                .toList();
        List<AllocationDemandItemDto> demandItems = demands(context);
        AllocationReallocateReqDto reallocate = new AllocationReallocateReqDto();
        reallocate.setReservationBill(context.reservationBill());
        reallocate.setExecutionBill(context.executionBill());
        reallocate.setDemandItems(demandItems);
        reallocate.setTargetAllocationItems(targets);
        reallocate.setReasonCode(REALLOCATION_REASON_CODE);
        reallocate.setReasonRemark(request.getExpiredSelectionReason());
        // 幂等操作号由服务端按次生成（前端无需传入），同一请求内后处理登记、远程调用与重试恢复复用同一操作号
        String operationId = operationId();
        WmsPackingAllocationPostProcess postProcess = postProcessService.prepare(operationId,
                context.packing().getPackingId(), context.product().getPackingProductId());
        if (context.packing().getUpdateTime() == null) {
            throw new ServiceException(WmsErrorCode.PACKING_DATA_INVALID);
        }
        long preparedAt = System.currentTimeMillis();
        BaseResult<AllocationReallocateRespDto> remoteResult;
        try {
            remoteResult = remoteWmsOperateService.reallocateAllocation(allocationSupport.operation(operationId,
                    context.packing().getOrgId(), java.time.LocalDateTime.ofInstant(
                            java.time.Instant.ofEpochMilli(context.packing().getUpdateTime()),
                            java.time.ZoneId.of("Asia/Shanghai")), reallocate));
        } catch (RuntimeException exception) {
            postProcessService.reconcileQuietly(postProcess);
            throw exception;
        }
        long reallocatedAt = System.currentTimeMillis();
        if (remoteResult == null || !remoteResult.isSuccess()) {
            // WMS 明确业务拒绝即代表未执行任何库存写，本地闭环后处理记录即可，无需远程对账；
            // 仅响应缺失（结果未知）时保留远程对账
            if (remoteResult != null) {
                postProcessService.completeRejectedQuietly(postProcess);
            } else {
                postProcessService.reconcileQuietly(postProcess);
            }
            long rejectedAt = System.currentTimeMillis();
            log.info("整行换配被拒绝，packingId={}，packingProductId={}，contextMs={}，prepareMs={}，reallocateMs={}，rejectMs={}",
                    request.getPackingId(), request.getPackingProductId(), contextAt - startedAt,
                    preparedAt - contextAt, reallocatedAt - preparedAt, rejectedAt - reallocatedAt);
            // 快路径不做前置预校验（换配接口服务端重做全部校验，前置调用是重复的全量远程开销）；
            // 失败时补一次预校验，把失败行翻译成带 SKU 编码的准确提示，补调异常或已恢复时透传换配原始错误
            throwSaveValidation(context, demandItems, targets, request, remoteResult);
        }
        AllocationReallocateRespDto result = allocationSupport.requireRemoteData(remoteResult);
        if (!Objects.equals(operationId, result.getOperationId())) {
            throw new ServiceException(WmsErrorCode.PACKING_DATA_INVALID);
        }
        postProcessService.processResult(postProcess, result);
        // 专采转公共的成本转移在 processResult 内按 operationId 幂等执行，主链路中断由重试 job 重放收敛（TX-057）。
        long postProcessedAt = System.currentTimeMillis();
        WmsPackingAllocationSaveRespVo response = saveResponse(context,
                savedSkuTabs(context, batchManagementEnabled));
        response.setInventoryChangedFlag(result.getInventoryChangedFlag());
        response.setRemarkChangedFlag(result.getRemarkChangedFlag());
        // 分段耗时用于定位保存链路瓶颈：上下文加载 / 本地校验与占号 / WMS 换配 / 后处理副作用 / 明细页签回查
        log.info("整行换配耗时分解，packingId={}，packingProductId={}，contextMs={}，prepareMs={}，reallocateMs={}，postProcessMs={}，skuTabsMs={}，totalMs={}",
                request.getPackingId(), request.getPackingProductId(), contextAt - startedAt,
                preparedAt - contextAt, reallocatedAt - preparedAt, postProcessedAt - reallocatedAt,
                System.currentTimeMillis() - postProcessedAt, System.currentTimeMillis() - startedAt);
        return response;
    }

    private PackingAllocationContext loadContext(Long packingId, Long packingProductId, boolean requireAdjust,
                                                 boolean loadStockUpBuckets) {
        WmsPackingBase packing = packingBaseService.getById(packingId);
        if (packing == null) {
            throw new ServiceException(WmsErrorCode.PACKING_NOT_EXIST);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (!Objects.equals(packing.getOrgId(), user.getOrgId())) {
            throw new ServiceException(WmsErrorCode.PACKING_VIEW_PERMISSION_DENIED);
        }
        validateViewPermission(packing);
        WmsPackingProduct product = packingProductService.getPackingProductsByProductId(packingProductId);
        if (product == null || !Objects.equals(product.getPackingId(), packingId)) {
            throw new ServiceException(WmsErrorCode.PACKING_PRODUCT_NOT_EXIST);
        }
        List<WmsPackingProductSkuInfo> skuRows = packingProductSkuService
                .getSukInfosByPackingProductIds(List.of(packingProductId));
        // 页签顺序保持数据库返回的 SKU 首现顺序，避免前端每次刷新页签乱序
        Map<Long, List<WmsPackingProductSkuInfo>> skuRowsById = skuRows.stream().collect(
                Collectors.groupingBy(WmsPackingProductSkuInfo::getSkuPdId, LinkedHashMap::new,
                        Collectors.toList()));
        if (skuRowsById.isEmpty()) {
            throw new ServiceException(WmsErrorCode.PACKING_SKU_DETAIL_MISSING);
        }
        Map<Long, WmsPackingProductSkuInfo> skuByPdId = new LinkedHashMap<>();
        skuRowsById.forEach((skuPdId, rows) -> skuByPdId.put(skuPdId, aggregateSku(rows)));
        WmsInvoiceBase invoice = invoiceService.getById(packing.getSourceOrderId());
        if (invoice == null || !Objects.equals(invoice.getOrgId(), packing.getOrgId())) {
            throw new ServiceException(WmsErrorCode.PACKING_INVOICE_INVALID);
        }
        // 分配链路只消费产品行身份与 SKU 备货数量，走不带产品主图的查询，减少一次库访问
        List<WmsInvoiceProduct> invoiceProducts =
                invoiceProductService.queryByOrderIdForAllocation(invoice.getInvoiceId()).stream()
                .filter(item -> Objects.equals(item.getPdId(), product.getPdId())
                        && Objects.equals(item.getSaleId(), product.getSaleOrderId())
                        && Objects.equals(item.getSaleType(), product.getSaleOrderType()))
                .toList();
        if (invoiceProducts.isEmpty()) {
            throw new ServiceException(WmsErrorCode.PACKING_INVOICE_PRODUCT_MISMATCH);
        }
        // 换配按产品行所属销售订单定身份：合并单各行分属不同订单，
        // 占用四元组与源单行映射按订单隔离，同 pdId 跨订单不再串行
        WmsInvoiceBase orderBase = allocationSupport.sourceBaseOf(invoice, product.getSaleOrderId());
        Map<Long, Long> sourceProductByPdId = orderBase == null ? Map.of()
                : allocationSupport.sourceProducts(orderBase);
        Long sourceProductId = sourceProductByPdId.get(product.getPdId());
        if (orderBase == null || sourceProductId == null) {
            throw new ServiceException(WmsErrorCode.PACKING_INVOICE_PRODUCT_MISMATCH);
        }
        List<Long> invoiceProductIds = invoiceProducts.stream()
                .map(WmsInvoiceProduct::getInvoiceProductId).distinct().toList();
        if (invoiceProductIds.size() != 1) {
            throw new ServiceException(WmsErrorCode.PACKING_INVOICE_PRODUCT_MISMATCH);
        }
        // 备货桶按产品 SKU 收敛但不强制唯一：同 SKU 多备货方式（如库存+生产）属于合法数据，
        // 自动分配已按桶拆行；此处仅阻断后续手工分配动作（resolveSku），不阻断只读的分配详情查看。
        // 详情等纯读路径不解析备货方式，跳过构建（备货桶含 WMS 承诺汇总远程调用）
        Map<String, List<InvoiceStockUpBucket>> stockUpBucketsBySku = loadStockUpBuckets
                ? allocationSupport.stockUpBucketsByProduct(
                        invoice, invoiceProducts, Map.of(allocationSupport.orderIdentityKey(orderBase),
                        sourceProductByPdId))
                : Map.of();
        BigDecimal pickingQty = skuByPdId.values().stream()
                .map(sku -> defaultQuantity(sku.getNonDirectDeliveryNum()))
                .reduce(ZERO, BigDecimal::add);
        if (pickingQty.signum() <= 0) {
            throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_ZERO);
        }
        if (requireAdjust) {
            // 手动分配参数与 SKU 主档仅详情响应组装需要，级联选项等纯读路径不在此查询，减少串行库访问
            if (!manualAllocationEnabled(packing.getOrgId())) {
                throw new ServiceException(WmsErrorCode.PACKING_MANUAL_ALLOCATION_DISABLED);
            }
            if (!Objects.equals(packing.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_STATUS_INVALID);
            }
        }
        ReservationBillInfoDto reservationBill = allocationSupport.reservationBill(orderBase);
        // 分配执行单据=出运计划单（合并=母单）：拣配包装单只是分配操作载体，业务节点归属出运计划；
        // 执行行（executionBillProduct）锚定出运计划单产品行，与分配写入键一致。
        ExecutionBillInfoDto executionBill = allocationSupport.executionBill(
                BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), invoice.getInvoiceId(), invoice.getBillCode(),
                invoice.getCreateBy());
        return new PackingAllocationContext(packing, product, invoice, skuByPdId,
                sourceProductId, stockUpBucketsBySku, pickingQty, reservationBill, executionBill,
                invoiceProductIds.get(0));
    }

    /**
     * 解析并校验产品行下的单个 SKU 视图（候选、级联选项和保存行仍按单 SKU 定位）。
     *
     * @param context 产品行上下文
     * @param skuPdId SKU 产品 ID
     * @return SKU 视图（行键、备货方式、拣配量）
     */
    private SkuView resolveSku(PackingAllocationContext context, Long skuPdId) {
        WmsPackingProductSkuInfo sku = context.skuByPdId().get(skuPdId);
        if (sku == null) {
            throw new ServiceException(WmsErrorCode.PACKING_SKU_NOT_BELONG);
        }
        List<InvoiceStockUpBucket> buckets = context.stockUpBucketsBySku().get(allocationSupport.productSkuKey(
                context.product().getPdId(), skuPdId, context.product().getSaleOrderId(),
                context.product().getSaleOrderType()));
        if (buckets == null || buckets.isEmpty()) {
            // 错误提示携带 SKU 编码（页签展示口径），内部 skuPdId 不直接暴露给用户
            throw new ServiceException(WmsErrorCode.PACKING_SKU_STOCKUP_MISSING, sku.getSkuPdCode());
        }
        // 换配池=WMS 统一口径"本单专项∪公共"：多备货桶 SKU 取首个专项桶类型（纯专项行天然带公共回退），
        // 仅库存桶时取库存类型；候选、级联选项与保存行共享该口径
        Integer stockUpType = buckets.stream().map(InvoiceStockUpBucket::stockUpType)
                .filter(type -> !Objects.equals(type, BizPdStockUpEnum.REPERTORY.getStockUp()))
                .findFirst().orElse(buckets.get(0).stockUpType());
        BigDecimal pickingQty = defaultQuantity(sku.getNonDirectDeliveryNum());
        if (pickingQty.signum() <= 0) {
            throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_ZERO);
        }
        return new SkuView(skuPdId, lineKey(context, skuPdId), stockUpType, pickingQty);
    }

    private String lineKey(PackingAllocationContext context, Long skuPdId) {
        return context.sourceProductId() + ":" + skuPdId + ":" + context.product().getPackingProductId();
    }

    /**
     * 将 WMS 保存校验回传的失效行键翻译为用户可读的 SKU 编码。
     *
     * <p>行键由本服务按“源单产品行 ID:SKU 产品 ID:包装产品行 ID”格式拼装后下发 WMS，
     * 校验失败时 WMS 原样回传；此处仅取 SKU 段反查编码用于错误提示，
     * 解析失败或反查不到的行键直接跳过，任何内部 ID 不进入前端提示。</p>
     *
     * @param context      产品行上下文
     * @param invalidItems WMS 回传的失效行键集合
     * @return 逗号分隔的去重 SKU 编码；无可识别行键时返回空串
     */
    private String invalidSkuCodes(PackingAllocationContext context, List<String> invalidItems) {
        if (invalidItems == null || invalidItems.isEmpty()) {
            return "";
        }
        Set<String> skuCodes = new LinkedHashSet<>();
        for (String lineKey : invalidItems) {
            String[] segments = lineKey.split(":");
            if (segments.length < 2) {
                continue;
            }
            Long skuPdId;
            try {
                skuPdId = Long.parseLong(segments[1]);
            } catch (NumberFormatException ignored) {
                // 行键格式不受控时跳过该行，兜底提示不携带内部 ID
                continue;
            }
            WmsPackingProductSkuInfo sku = context.skuByPdId().get(skuPdId);
            if (sku != null && CharSequenceUtil.isNotBlank(sku.getSkuPdCode())) {
                skuCodes.add(sku.getSkuPdCode());
            }
        }
        return String.join(",", skuCodes);
    }

    /**
     * 换配失败后补调保存预校验，把失败行翻译为带 SKU 编码的准确错误提示。
     *
     * <p>保存快路径不再前置全量预校验：换配接口服务端会重做全部校验，前置调用属于重复的
     * 全量远程开销（每次保存多一轮库存、余额与实收归属查询）。仅在换配失败的慢路径补一次
     * 预校验，用于区分分配数量超过货源可分配量（44134）与货源失效/数量变化（44124）；
     * 补调自身异常或结果显示已可保存（并发瞬态变化）时，透传换配接口的原始失败结果。</p>
     *
     * @param context      产品行上下文
     * @param demandItems  需求快照
     * @param targets      完整目标分配集合
     * @param request      手工换配请求
     * @param remoteResult 换配接口失败结果
     */
    private void throwSaveValidation(PackingAllocationContext context,
                                     List<AllocationDemandItemDto> demandItems,
                                     List<AllocationSourceItemDto> targets,
                                     WmsPackingAllocationSaveReqVo request,
                                     BaseResult<AllocationReallocateRespDto> remoteResult) {
        try {
            AllocationSaveValidationReqDto validationRequest = new AllocationSaveValidationReqDto();
            validationRequest.setOrgId(context.packing().getOrgId());
            validationRequest.setReservationBill(context.reservationBill());
            validationRequest.setExecutionBill(context.executionBill());
            validationRequest.setDemandItems(demandItems);
            validationRequest.setAllocationItems(targets);
            AllocationSaveValidationRespDto validation =
                    invRemoteQueryService.validateAllocationSave(validationRequest);
            if (!Boolean.TRUE.equals(validation.getCanSave())) {
                // 错误提示携带 SKU 编码（页签展示口径），WMS 回传的失效行键为内部 ID 组合，不直接暴露给用户；
                // 分配数量超过货源可分配量优先单独提示，与货源失效/数量变化区分
                if (validation.getInsufficientItems() != null && !validation.getInsufficientItems().isEmpty()) {
                    throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_SOURCE_INSUFFICIENT,
                            invalidSkuCodes(context, validation.getInsufficientItems()));
                }
                throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_INVALID,
                        invalidSkuCodes(context, validation.getInvalidItems()));
            }
        } catch (ServiceException translated) {
            throw translated;
        } catch (RuntimeException ignored) {
            // 补调自身失败（远程异常等）时忽略，回落换配原始错误
        }
        if (remoteResult == null) {
            throw new ServiceException(WmsErrorCode.PACKING_DATA_INVALID);
        }
        throw new ServiceException(remoteResult.errorCode(), remoteResult.getArgs());
    }

    /**
     * 构建当前 SKU 的占用业务产品行信息（行键按 SKU 生成）。
     */
    private ReservationBillProductInfoDto reservationProduct(PackingAllocationContext context, SkuView sku) {
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(context.sourceProductId());
        product.setLineKey(sku.lineKey());
        return product;
    }

    /**
     * 构建当前 SKU 的执行单据业务产品行信息（行键按 SKU 生成）。
     */
    private ExecutionBillProductInfoDto executionProduct(PackingAllocationContext context, SkuView sku) {
        ExecutionBillProductInfoDto product = new ExecutionBillProductInfoDto();
        // 执行行=出运计划单产品行：与分配写入锚一致，WMS 换配按该行定位被取消分配
        product.setExecutionBillPdId(context.invoiceProductId());
        product.setLineKey(sku.lineKey());
        return product;
    }

    private void validateViewPermission(WmsPackingBase packing) {
        BizOrderPreAuthorizeVo authorizeVo = new BizOrderPreAuthorizeVo();
        authorizeVo.setCreateBy(packing.getCreateBy());
        authorizeVo.setOrderId(packing.getPackingId());
        authorizeVo.setOrderType(BizSourceBillTypeEnum.PACKING_SHEET.getValue());
        if (!Boolean.TRUE.equals(preAuthorizeService.checkCurrentMenu(authorizeVo))) {
            throw new ServiceException(WmsErrorCode.PACKING_VIEW_PERMISSION_DENIED);
        }
    }

    /**
     * 按精确计划、执行行及来源行查询分配；历史行和实际仓别供详情及换配前只读校验使用。
     * 保存响应仍使用在线SPU身份及标准仓。
     *
     * @param context 产品行分配上下文
     * @param skuPdIds 本产品SKU集合
     * @param displayHistoricalLines 是否召回合法历史售后SKU来源行及有效单据的实际仓别
     * @return 当前查询范围内的有效分配，不合并或覆盖真实分摊
     */
    private List<AllocatedInventoryRespDto> allocatedInventory(PackingAllocationContext context,
                                                               List<Long> skuPdIds,
                                                               boolean displayHistoricalLines) {
        Map<Long, Set<Long>> sourceLinesBySku = allocationSourceLines(context, skuPdIds, displayHistoricalLines);
        AllocatedInventoryBatchQueryReqDto query = new AllocatedInventoryBatchQueryReqDto();
        query.setOrgId(context.packing().getOrgId());
        // 查询键与分配写入键同口径：占用单据=产品行所属销售订单（合并单各自子单，
        // 母单单值身份会漏掉非首张订单），执行行=出运计划单产品行（分配行锚）
        BusinessBillInfoDto source = new BusinessBillInfoDto();
        source.setBusinessBillType(context.reservationBill().getReservationBillType());
        source.setBusinessBillId(context.reservationBill().getReservationBillId());
        source.setBusinessBillCode(context.reservationBill().getReservationBillCode());
        source.setBusinessBillCreatorId(context.reservationBill().getReservationBillCreatorId());
        query.setSourceBill(source);
        query.setExecutionBill(context.executionBill());
        query.setSourceBillProductIds(sourceLinesBySku.values().stream().flatMap(Set::stream).distinct().toList());
        query.setExecutionBillProductIds(List.of(context.invoiceProductId()));
        query.setSkuPdIds(skuPdIds);
        // 未拣部分保持标准仓规则，历史已拣部分必须证明属于本JP，不能混入兄弟直发履约。
        Integer billStatus = context.packing().getBillStatus();
        boolean active = Objects.equals(billStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                || Objects.equals(billStatus, BizOrderStatusEnum.EXECUTE.getValue())
                || Objects.equals(billStatus, BizOrderStatusEnum.COMPLETED.getValue());
        query.setWarehouseTypes(List.of(WarehouseTypeEnum.STANDARD.getValue()));
        if (displayHistoricalLines && active) {
            query.setPickingExecutionBill(allocationSupport.executionBill(
                    BizSourceBillTypeEnum.PACKING_SHEET.getValue(), context.packing().getPackingId(),
                    context.packing().getBillCode(), context.packing().getPreparedBy()));
        }
        // 已完成拣配单出库后分配的未拣/已拣待发数量均归零，不包含已完成分配时行级查询会过滤全部
        // 分配行，导致详情页"查看仓库仓位"明细为空；与生产领料、委外发料口径一致，含已完成分配供历史查看
        query.setIncludeCompleted(Boolean.TRUE);
        List<AllocatedInventoryRespDto> allocations = invRemoteQueryService.allocatedInventoryBatchQuery(query);
        if (!displayHistoricalLines) {
            return allocations;
        }
        // 来源行并集只用于批量召回；返回后按SKU重新校验父子关系，避免多个SKU的合法旧行交叉匹配。
        return allocations.stream()
                .filter(item -> Objects.equals(item.getPdId(), context.product().getPdId()))
                .filter(item -> Objects.equals(item.getExecutionLineId(), context.invoiceProductId()))
                .filter(item -> JHLongUtil.isNotNullOrZero(item.getReservationBillLineId()))
                .filter(item -> sourceLinesBySku.getOrDefault(item.getSkuPdId(), Set.of())
                        .contains(item.getReservationBillLineId()))
                .toList();
    }

    /**
     * 判断完整分配事实中是否存在不能按标准仓整行换配的有效记录。
     *
     * @param allocations 当前产品行完整分配事实
     * @return 存在正数量非标准仓记录时为 true
     */
    private boolean hasNonStandardAllocations(List<AllocatedInventoryRespDto> allocations) {
        return allocations.stream()
                .anyMatch(item -> defaultQuantity(item.getEffectiveAllocationQty()).signum() > 0
                        && !Objects.equals(item.getWarehouseType(), WarehouseTypeEnum.STANDARD.getValue()));
    }

    /**
     * 在推荐或派发换配前拒绝历史非标准仓身份；不能仅靠前端隐藏操作或清空数量上限保护。
     *
     * @param context 已校验权限、状态和当前计划行的上下文
     */
    private void validateAdjustableWarehouses(PackingAllocationContext context) {
        if (hasNonStandardAllocations(allocatedInventory(context, context.skuPdIds(), true))) {
            throw new ServiceException(WmsErrorCode.PACKING_HISTORICAL_WAREHOUSE_READ_ONLY);
        }
    }

    /**
     * 为只读查询加载同售后单、同父SPU及SKU的合法历史行；不改占用、分配及写操作的身份。
     *
     * @param context 已完成权限及源产品唯一性校验的上下文
     * @param skuPdIds 当前产品SKU集合
     * @param displayHistoricalLines 是否为详情或换配前只读校验加载历史行
     * @return SKU到在线SPU行及合法历史SKU行的集合
     */
    private Map<Long, Set<Long>> allocationSourceLines(PackingAllocationContext context, List<Long> skuPdIds,
                                                      boolean displayHistoricalLines) {
        Map<Long, Set<Long>> result = new LinkedHashMap<>();
        skuPdIds.forEach(skuId -> result.put(skuId, new LinkedHashSet<>(List.of(context.sourceProductId()))));
        if (!displayHistoricalLines || !Objects.equals(context.reservationBill().getReservationBillType(),
                BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            return result;
        }
        afterSalesOrderProductSkuService.list(new LambdaQueryWrapper<BizAfterSalesOrderProductSku>()
                        .eq(BizAfterSalesOrderProductSku::getOrgId, context.packing().getOrgId())
                        .eq(BizAfterSalesOrderProductSku::getBillId,
                                context.reservationBill().getReservationBillId())
                        .eq(BizAfterSalesOrderProductSku::getBillProductSpuId, context.sourceProductId())
                        .in(BizAfterSalesOrderProductSku::getSkuPdId, skuPdIds)).stream()
                .filter(row -> Objects.equals(row.getTenantId(), context.packing().getTenantId()))
                .filter(row -> JHLongUtil.isNotNullOrZero(row.getId()))
                .forEach(row -> result.get(row.getSkuPdId()).add(row.getId()));
        return result;
    }

    /**
     * 组装产品行维度的静态结果字段（定位、产品、供应商、单位、拣配量与编辑参数），数量汇总由页签推导。
     *
     * <p>SKU 主档与手动分配参数仅详情响应组装需要，在此按需查询；级联选项等纯读路径不触发这两次库访问。</p>
     */
    private WmsPackingAllocationResultRespVo baseResult(PackingAllocationContext context) {
        Map<Long, PdSkuPageVo> skuMaster = pdInfoSkuService
                .getSkuInfoBySkuIds(new ArrayList<>(context.skuByPdId().keySet())).stream()
                .collect(Collectors.toMap(PdSkuPageVo::getSkuPdId, Function.identity(), (left, right) -> left));
        // 外层供应商取全部 SKU 主数据去重后的唯一值，SKU 供应商不一致时置空由前端按页签自行展示
        List<String> supplierNames = skuMaster.values().stream()
                .map(PdSkuPageVo::getSupplierName).filter(CharSequenceUtil::isNotBlank).distinct().toList();
        List<Long> supplierIds = skuMaster.values().stream()
                .map(PdSkuPageVo::getSupplierId).filter(Objects::nonNull).distinct().toList();
        WmsPackingAllocationResultRespVo response = new WmsPackingAllocationResultRespVo();
        response.setPackingId(context.packing().getPackingId());
        response.setPackingProductId(context.product().getPackingProductId());
        response.setPdId(context.product().getPdId());
        response.setPdCode(context.product().getPdCode());
        response.setPdCnName(context.product().getPdCnName());
        response.setSupplierId(supplierIds.size() == 1 ? supplierIds.get(0) : null);
        response.setSupplierName(supplierNames.size() == 1 ? supplierNames.get(0) : null);
        response.setOrderQty(context.product().getOrderNum());
        response.setPickingQty(context.pickingQty());
        response.setMeterUnitName(context.product().getMeterUnitName());
        response.setManualAllocationEnabled(manualAllocationEnabled(context.packing().getOrgId()));
        return response;
    }

    /**
     * 组装全部 SKU 页签并统一计算页签汇总：分配合计取明细行分配数量之和，待分配为拣配减分配合计（不足取 0）。
     */
    private List<WmsPackingAllocationSkuTabRespVo> buildSkuTabs(PackingAllocationContext context,
                                                                Map<Long, List<WmsPackingAllocationItemRespVo>> itemsBySku) {
        List<WmsPackingAllocationSkuTabRespVo> tabs = new ArrayList<>();
        for (Map.Entry<Long, WmsPackingProductSkuInfo> entry : context.skuByPdId().entrySet()) {
            WmsPackingAllocationSkuTabRespVo tab = new WmsPackingAllocationSkuTabRespVo();
            tab.setSkuPdId(entry.getKey());
            tab.setSkuPdCode(entry.getValue().getSkuPdCode());
            tab.setPickingQty(defaultQuantity(entry.getValue().getNonDirectDeliveryNum()));
            List<WmsPackingAllocationItemRespVo> items =
                    itemsBySku.getOrDefault(entry.getKey(), Collections.emptyList());
            tab.setAllocatedQty(items.stream().map(WmsPackingAllocationItemRespVo::getAllocationQty)
                    .map(this::defaultQuantity).reduce(ZERO, BigDecimal::add));
            tab.setPendingAllocationQty(tab.getPickingQty().subtract(tab.getAllocatedQty()).max(ZERO));
            tab.setAllocationCompleteFlag(tab.getPendingAllocationQty().signum() == 0);
            tab.setAllocationItems(items);
            tabs.add(tab);
        }
        return tabs;
    }

    /**
     * 外层数量汇总统一自页签推导：分配合计取页签之和，待分配为拣配减分配合计（不足取 0）。
     */
    private void applyTotals(WmsPackingAllocationResultRespVo response) {
        BigDecimal allocated = response.getSkuTabs().stream()
                .map(WmsPackingAllocationSkuTabRespVo::getAllocatedQty)
                .map(this::defaultQuantity).reduce(ZERO, BigDecimal::add);
        response.setAllocatedQty(allocated);
        response.setPendingAllocationQty(response.getPickingQty().subtract(allocated).max(ZERO));
        response.setAllocationCompleteFlag(response.getPendingAllocationQty().signum() == 0);
    }

    /**
     * 按物理货源聚合各 SKU 的当前未拣分配，返回 skuPdId 到分配明细列表的分组。
     */
    private Map<Long, List<WmsPackingAllocationItemRespVo>> currentAllocationItems(
            List<AllocatedInventoryRespDto> allocations,
            boolean batchManagementEnabled) {
        Map<Long, Map<String, WmsPackingAllocationItemRespVo>> result = new HashMap<>();
        Map<Long, Set<String>> maxSourcesBySku = new HashMap<>();
        for (AllocatedInventoryRespDto allocation : allocations) {
            // 标准仓保留在线行键；历史非标准仓增加只读前缀，避免跨仓别合并及上限去重串量。
            String warehouseScope = Objects.equals(allocation.getWarehouseType(), WarehouseTypeEnum.STANDARD.getValue())
                    ? "" : "HIST:" + allocation.getWarehouseType() + ":";
            String exactPhysicalKey = warehouseScope + physicalKey(allocation.getWarehouseId(), allocation.getPositionId(),
                    allocation.getSystemBatchNo(), allocation.getExternalBatchNo());
            String physicalKey = batchManagementEnabled ? exactPhysicalKey
                    : warehouseScope + rangeKey(allocation.getWarehouseId(), allocation.getPositionId());
            Map<String, WmsPackingAllocationItemRespVo> skuItems = result.computeIfAbsent(
                    allocation.getSkuPdId(), skuPdId -> new LinkedHashMap<>());
            boolean newMaxSource = maxSourcesBySku.computeIfAbsent(
                    allocation.getSkuPdId(), skuPdId -> new HashSet<>()).add(exactPhysicalKey);
            boolean existingItem = skuItems.containsKey(physicalKey);
            WmsPackingAllocationItemRespVo item = skuItems.computeIfAbsent(physicalKey, key -> {
                WmsPackingAllocationItemRespVo target = new WmsPackingAllocationItemRespVo();
                target.setLineKey(key);
                target.setWarehouseType(allocation.getWarehouseType());
                target.setWarehouseId(allocation.getWarehouseId());
                target.setWarehouseCode(allocation.getWarehouseCode());
                target.setWarehouseName(allocation.getWarehouseName());
                target.setPositionId(defaultLong(allocation.getPositionId()));
                target.setPositionCode(allocation.getPositionCode());
                target.setPositionName(allocation.getPositionName());
                if (batchManagementEnabled) {
                    target.setSystemBatchNo(allocation.getSystemBatchNo());
                    // 空外部批次（WMS 口径 0 或空）统一转换为前端空值哨兵 -99
                    target.setExternalBatchId(JHLongUtil.isNotNullOrZero(allocation.getExternalBatchId())
                            ? allocation.getExternalBatchId() : NullDefaultConstants.NULL_LONG);
                    target.setExternalBatchNo(allocation.getExternalBatchNo());
                    target.setProductionDate(allocation.getProductionDate());
                    target.setExpiryDate(allocation.getExpiryDate());
                    target.setRemainingDays(allocation.getRemainingDays());
                    target.setExpiryStatus(frontExpiryStatus(allocation.getExpiryStatus()));
                }
                target.setMaxTargetAllocationQty(allocation.getMaxTargetAllocationQty());
                target.setAllocationQty(ZERO);
                target.setRemark(allocation.getRemark());
                return target;
            });
            if (!Objects.equals(item.getRemark(), allocation.getRemark())) {
                if (batchManagementEnabled) {
                    throw new ServiceException(WmsErrorCode.PACKING_DATA_INVALID);
                }
                item.setRemark(null);
            }
            // 行数量按有效分配量（分配事实，含已拣待发与已出库）累计：已完成拣配单出库后未拣量归零，
            // 若按未拣量累计则明细行与已分配汇总全部为 0，历史分配不可见；未完成单未拣量与有效量一致，
            // 换配编辑口径不受影响。口径与生产领料、委外发料弹窗（effectiveAllocationQty）一致。
            item.setAllocationQty(item.getAllocationQty().add(defaultQuantity(allocation.getEffectiveAllocationQty())));
            if (existingItem && newMaxSource) {
                item.setMaxTargetAllocationQty(defaultQuantity(item.getMaxTargetAllocationQty()).add(
                        defaultQuantity(allocation.getMaxTargetAllocationQty())));
            }
        }
        Map<Long, List<WmsPackingAllocationItemRespVo>> itemsBySku = new LinkedHashMap<>();
        result.forEach((skuPdId, skuItems) -> itemsBySku.put(skuPdId,
                aggregateItems(new ArrayList<>(skuItems.values()), batchManagementEnabled)));
        return itemsBySku;
    }

    private WmsPackingAllocationOptionRespVo option(
            AllocationCandidateOptionPageRespDto source,
            Long skuPdId,
            boolean batchManagementEnabled) {
        WmsPackingAllocationOptionRespVo target = new WmsPackingAllocationOptionRespVo();
        target.setOptionType(source.getOptionType());
        target.setWarehouseId(source.getWarehouseId());
        target.setWarehouseCode(source.getWarehouseCode());
        target.setWarehouseName(source.getWarehouseName());
        target.setPositionId(source.getPositionId());
        target.setPositionCode(source.getPositionCode());
        target.setPositionName(source.getPositionName());
        if (batchManagementEnabled) {
            target.setSystemBatchNo(source.getSystemBatchNo());
            target.setExternalBatchNo(source.getExternalBatchNo());
            target.setProductionDate(source.getProductionDate());
            target.setExpiryDate(source.getExpiryDate());
            target.setRemainingDays(source.getRemainingDays());
            target.setExpiryStatus(frontExpiryStatus(source.getExpiryStatus()));
        }
        target.setCurrentAllocationQty(source.getCurrentAllocationQty());
        target.setMaxTargetAllocationQty(source.getMaxTargetAllocationQty());
        if (batchManagementEnabled && "EXTERNAL_BATCH".equals(source.getOptionType())) {
            target.setSkuPdId(skuPdId);
            // 空外部批次（WMS 口径 0 或空）统一转换为前端空值哨兵 -99，供前端作为下拉选中值
            target.setExternalBatchId(JHLongUtil.isNotNullOrZero(source.getExternalBatchId())
                    ? source.getExternalBatchId() : NullDefaultConstants.NULL_LONG);
            target.setLineKey(physicalKey(source.getWarehouseId(), source.getPositionId(),
                    source.getSystemBatchNo(), source.getExternalBatchNo()));
        }
        return target;
    }

    private WmsPackingAllocationItemRespVo recommendedItem(
            AllocationRecommendSourceRespDto source,
            boolean batchManagementEnabled) {
        WmsPackingAllocationItemRespVo target = new WmsPackingAllocationItemRespVo();
        target.setLineKey(batchManagementEnabled
                ? physicalKey(source.getWarehouseId(), source.getPositionId(), source.getSystemBatchNo(),
                source.getExternalBatchNo())
                : rangeKey(source.getWarehouseId(), source.getPositionId()));
        target.setWarehouseType(source.getWarehouseType());
        target.setWarehouseId(source.getWarehouseId());
        target.setWarehouseCode(source.getWarehouseCode());
        target.setWarehouseName(source.getWarehouseName());
        target.setPositionId(defaultLong(source.getPositionId()));
        target.setPositionCode(source.getPositionCode());
        target.setPositionName(source.getPositionName());
        if (batchManagementEnabled) {
            target.setSystemBatchNo(source.getSystemBatchNo());
            // 空外部批次（WMS 口径 0 或空）统一转换为前端空值哨兵 -99
            target.setExternalBatchId(JHLongUtil.isNotNullOrZero(source.getExternalBatchId())
                    ? source.getExternalBatchId() : NullDefaultConstants.NULL_LONG);
            target.setExternalBatchNo(source.getExternalBatchNo());
            target.setProductionDate(source.getProductionDate());
            target.setExpiryDate(source.getExpiryDate());
            target.setRemainingDays(source.getRemainingDays());
            target.setExpiryStatus(frontExpiryStatus(source.getExpiryStatus()));
        }
        target.setMaxTargetAllocationQty(source.getMaxTargetAllocationQty());
        target.setAllocationQty(source.getAllocationQuantity());
        return target;
    }

    /**
     * 生成产品行全部有效 SKU 的需求快照（拣配量为 0 的 SKU 不构成需求）。
     */
    private List<AllocationDemandItemDto> demands(PackingAllocationContext context) {
        List<AllocationDemandItemDto> demandItems = new ArrayList<>();
        for (Long skuPdId : context.skuPdIds()) {
            if (defaultQuantity(context.skuByPdId().get(skuPdId).getNonDirectDeliveryNum()).signum() <= 0) {
                continue;
            }
            SkuView sku = resolveSku(context, skuPdId);
            AllocationDemandItemDto demand = new AllocationDemandItemDto();
            demand.setReservationBillProduct(reservationProduct(context, sku));
            demand.setExecutionBillProduct(executionProduct(context, sku));
            demand.setPdId(context.product().getPdId());
            demand.setSkuPdId(skuPdId);
            demand.setStockUpType(sku.stockUpType());
            demand.setDemandQuantity(sku.pickingQty());
            demandItems.add(demand);
        }
        return demandItems;
    }

    private AllocationSourceItemDto target(
            PackingAllocationContext context,
            Map<Long, SkuView> skuViews,
            WmsPackingAllocationSaveItemReqVo item,
            boolean batchManagementEnabled,
            Map<Long, Boolean> positionEnabledByWarehouse) {
        SkuView sku = skuViews.computeIfAbsent(item.getSkuPdId(), skuPdId -> resolveSku(context, skuPdId));
        AllocationSourceItemDto target = new AllocationSourceItemDto();
        target.setReservationBillProduct(reservationProduct(context, sku));
        target.setExecutionBillProduct(executionProduct(context, sku));
        target.setPdId(context.product().getPdId());
        target.setSkuPdId(sku.skuPdId());
        target.setWarehouseType(WarehouseTypeEnum.STANDARD.getValue());
        target.setWarehouseId(item.getWarehouseId());
        // 仓位按仓库开关归一：启用时必填且大于 0；未启用时强制 0 下发，脏仓位值不进入 WMS
        target.setPositionId(normalizedPositionId(item,
                positionEnabledByWarehouse.get(item.getWarehouseId())));
        target.setSystemBatchNo(batchManagementEnabled ? normalize(item.getSystemBatchNo()) : null);
        target.setExternalBatchNo(batchManagementEnabled ? normalize(item.getExternalBatchNo()) : null);
        target.setAllocationQuantity(item.getAllocationQty());
        target.setRemark(normalize(item.getRemark()));
        return target;
    }

    /**
     * 保存请求业务校验：按仓位/批次开关口径判定请求内重复货源，并校验分配总量与逐 SKU 足额分配。
     *
     * <p>查重口径：仓库始终参与；仓位仅仓库启用仓位管理时参与（未启用时固定 0，脏仓位值不影响判重）；
     * 系统/外部批次仅组织启用批次管理时参与，空批次（null/空串/空白）统一按空判定，
     * 与 WMS 换配校验的批次号空值口径一致。跨仓库（及启用仓位时跨仓位）的同批次分行允许。</p>
     *
     * @param request                   手工换配请求
     * @param context                   产品行上下文
     * @param batchManagementEnabled    组织批次管理开关
     * @param positionEnabledByWarehouse 仓库级仓位管理开关（warehouseId 到是否启用）
     */
    private void validateSaveRequest(
            WmsPackingAllocationSaveReqVo request,
            PackingAllocationContext context,
            boolean batchManagementEnabled,
            Map<Long, Boolean> positionEnabledByWarehouse) {
        Set<SaveSourceIdentity> sources = new HashSet<>();
        Map<Long, BigDecimal> qtyBySku = new HashMap<>();
        BigDecimal total = ZERO;
        for (WmsPackingAllocationSaveItemReqVo item : request.getAllocationItems()) {
            boolean positionEnabled = positionEnabledByWarehouse.get(item.getWarehouseId());
            SaveSourceIdentity identity = new SaveSourceIdentity(item.getSkuPdId(), item.getWarehouseId(),
                    normalizedPositionId(item, positionEnabled),
                    batchManagementEnabled ? normalize(item.getSystemBatchNo()) : null,
                    batchManagementEnabled ? normalize(item.getExternalBatchNo()) : null);
            if (!sources.add(identity)) {
                throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_DUPLICATE);
            }
            total = total.add(item.getAllocationQty());
            qtyBySku.merge(item.getSkuPdId(), item.getAllocationQty(), BigDecimal::add);
        }
        if (total.signum() <= 0) {
            throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_ZERO);
        }
        // 单次保存必须完成全部分配：逐 SKU 校验分配合计等于拣配量，缺行或数量不一致均拒绝保存。
        for (Long skuPdId : context.skuByPdId().keySet()) {
            if (defaultQuantity(context.skuByPdId().get(skuPdId).getNonDirectDeliveryNum()).signum() <= 0) {
                // 直发行不进入需求快照，无需分配，与 demands() 口径一致。
                continue;
            }
            SkuView sku = resolveSku(context, skuPdId);
            BigDecimal allocated = qtyBySku.getOrDefault(skuPdId, ZERO);
            // 错误提示携带 SKU 编码（页签展示口径），内部 skuPdId 不直接暴露给用户；
            // 不足与超出分别提示，超分时不显示误导性的"缺口 0"
            if (allocated.compareTo(sku.pickingQty()) < 0) {
                throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_INCOMPLETE,
                        context.skuByPdId().get(skuPdId).getSkuPdCode(),
                        sku.pickingQty().subtract(allocated));
            }
            if (allocated.compareTo(sku.pickingQty()) > 0) {
                throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_EXCEEDED,
                        context.skuByPdId().get(skuPdId).getSkuPdCode(),
                        allocated.subtract(sku.pickingQty()));
            }
        }
    }

    /**
     * 保存成功后仅回查分配明细组装 SKU 页签。
     *
     * <p>保存响应只消费页签明细与数量汇总，跳过详情展示专用的静态字段查询
     * （SKU 主档、手动分配参数）与效期冻结逻辑（保存场景单据必为未完成态，实时口径与冻结口径一致），
     * 相比完整详情回查少两次库访问。</p>
     *
     * @param context               产品行上下文
     * @param batchManagementEnabled 组织批次管理开关
     * @return 全部 SKU 页签（含最新分配明细）
     */
    private List<WmsPackingAllocationSkuTabRespVo> savedSkuTabs(PackingAllocationContext context,
                                                                boolean batchManagementEnabled) {
        List<AllocatedInventoryRespDto> allAllocations = allocatedInventory(context, context.skuPdIds(), false);
        return buildSkuTabs(context, currentAllocationItems(allAllocations, batchManagementEnabled));
    }

    private WmsPackingAllocationSaveRespVo saveResponse(PackingAllocationContext context,
                                                        List<WmsPackingAllocationSkuTabRespVo> skuTabs) {
        WmsPackingAllocationSaveRespVo response = new WmsPackingAllocationSaveRespVo();
        response.setPackingId(context.packing().getPackingId());
        response.setPackingProductId(context.product().getPackingProductId());
        response.setPickingQty(context.pickingQty());
        BigDecimal allocated = skuTabs.stream()
                .map(WmsPackingAllocationSkuTabRespVo::getAllocatedQty)
                .map(this::defaultQuantity).reduce(ZERO, BigDecimal::add);
        response.setAllocatedQty(allocated);
        response.setPendingAllocationQty(context.pickingQty().subtract(allocated).max(ZERO));
        response.setAllocationCompleteFlag(response.getPendingAllocationQty().signum() == 0);
        response.setSkuTabs(skuTabs);
        return response;
    }

    /**
     * 批次管理关闭时，按仓别、仓库、仓位合并 WMS 的真实批次拆分结果。
     */
    private List<WmsPackingAllocationItemRespVo> aggregateItems(
            List<WmsPackingAllocationItemRespVo> items,
            boolean batchManagementEnabled) {
        if (batchManagementEnabled) {
            return items;
        }
        Map<String, WmsPackingAllocationItemRespVo> aggregated = new LinkedHashMap<>();
        for (WmsPackingAllocationItemRespVo item : items) {
            String key = item.getWarehouseType() + ":" + rangeKey(item.getWarehouseId(), item.getPositionId());
            WmsPackingAllocationItemRespVo target = aggregated.putIfAbsent(key, item);
            if (target == null) {
                continue;
            }
            target.setAllocationQty(defaultQuantity(target.getAllocationQty()).add(
                    defaultQuantity(item.getAllocationQty())));
            target.setMaxTargetAllocationQty(defaultQuantity(target.getMaxTargetAllocationQty()).add(
                    defaultQuantity(item.getMaxTargetAllocationQty())));
            if (!Objects.equals(target.getRemark(), item.getRemark())) {
                target.setRemark(null);
            }
        }
        return new ArrayList<>(aggregated.values());
    }

    private boolean isBatchOption(String optionType) {
        return "SYSTEM_BATCH".equalsIgnoreCase(optionType)
                || "EXTERNAL_BATCH".equalsIgnoreCase(optionType);
    }

    private Integer frontExpiryStatus(Integer expiryStatus) {
        return expiryStatus == null || Integer.valueOf(3).equals(expiryStatus)
                ? NullDefaultConstants.NULL_INTEGER : expiryStatus;
    }

    private boolean manualAllocationEnabled(Long orgId) {
        SysParamSetting setting = paramSettingService.getParamValueByKeyAndOrg(MANUAL_ALLOCATION_PARAM, orgId);
        return setting != null && Boolean.parseBoolean(setting.getParamValue());
    }

    private WmsPackingProductSkuInfo aggregateSku(List<WmsPackingProductSkuInfo> rows) {
        WmsPackingProductSkuInfo result = new WmsPackingProductSkuInfo();
        WmsPackingProductSkuInfo first = rows.get(0);
        result.setSkuPdId(first.getSkuPdId());
        result.setSkuPdCode(first.getSkuPdCode());
        result.setSkuSnapshotId(first.getSkuSnapshotId());
        result.setSendNum(rows.stream().map(WmsPackingProductSkuInfo::getSendNum)
                .map(this::defaultQuantity).reduce(ZERO, BigDecimal::add));
        result.setDirectDeliveryNum(rows.stream().map(WmsPackingProductSkuInfo::getDirectDeliveryNum)
                .map(this::defaultQuantity).reduce(ZERO, BigDecimal::add));
        result.setNonDirectDeliveryNum(rows.stream().map(WmsPackingProductSkuInfo::getNonDirectDeliveryNum)
                .map(this::defaultQuantity).reduce(ZERO, BigDecimal::add));
        return result;
    }

    /**
     * 生成拣配换配的 WMS 幂等操作号。
     *
     * <p>操作号按次雪花生成，随本地后处理记录先于远程调用落库，同一次请求的未知结果重试复用同一操作号；
     * 跨请求重复提交不再返回首次结果，依赖换配整行替换语义收敛到相同分配状态。</p>
     *
     * @return WMS 幂等操作 ID
     */
    private String operationId() {
        return "ERP-PACK-ALLOC-" + IdWorker.getIdStr();
    }

    /**
     * 批量加载保存行涉及仓库的仓位管理开关。
     *
     * <p>仓位开关是仓库级字段（sys_warehouse.position_management），与组织级批次开关维度不同，
     * 同一次保存可能混合启用与未启用仓位的仓库，须逐仓库判定；仓库不存在或已禁用时直接拒绝，
     * 口径与入库管理开关查询一致。一次批量查询建立映射，供请求内查重与下发仓位归一复用。</p>
     *
     * @param items 保存行集合
     * @return warehouseId 到是否启用仓位管理的映射
     */
    private Map<Long, Boolean> positionManagementByWarehouse(List<WmsPackingAllocationSaveItemReqVo> items) {
        Set<Long> warehouseIds = new HashSet<>();
        for (WmsPackingAllocationSaveItemReqVo item : items) {
            if (!JHLongUtil.isNotNullOrZero(item.getWarehouseId())) {
                throw new ServiceException(WmsErrorCode.PACKING_DATA_INVALID);
            }
            warehouseIds.add(item.getWarehouseId());
        }
        Map<Long, SysWarehouse> warehouseById = sysWarehouseService.listByIds(warehouseIds).stream()
                .collect(Collectors.toMap(SysWarehouse::getWarehouseId, Function.identity(), (left, right) -> left));
        Map<Long, Boolean> result = new HashMap<>();
        for (Long warehouseId : warehouseIds) {
            SysWarehouse warehouse = warehouseById.get(warehouseId);
            if (warehouse == null || Objects.equals(EnableDisableEnum.DISABLE.getValue(),
                    warehouse.getWarehouseStatus())) {
                throw new ServiceException(WmsErrorCode.WAREHOUSE_DELETED_ERROR);
            }
            result.put(warehouseId, Objects.equals(EnableDisableEnum.ENABLE.getValue(),
                    warehouse.getPositionManagement()));
        }
        return result;
    }

    /**
     * 校验并归一保存行仓位 ID。
     *
     * <p>启用仓位管理的仓库仓位必填且必须大于 0，缺失时提前返回明确的仓位错误；
     * 未启用的仓库仓位不参与库存身份，一律归 0，避免前端残留仓位值进入查重键或下发 WMS。</p>
     *
     * @param item            保存行
     * @param positionEnabled 该仓库是否启用仓位管理
     * @return 归一后的仓位 ID
     */
    private Long normalizedPositionId(WmsPackingAllocationSaveItemReqVo item, boolean positionEnabled) {
        Long positionId = defaultLong(item.getPositionId());
        if (positionEnabled && positionId <= 0) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR);
        }
        return positionEnabled ? positionId : 0L;
    }

    private String physicalKey(Long warehouseId, Long positionId, String systemBatchNo, String externalBatchNo) {
        return warehouseId + ":" + defaultLong(positionId) + ":" + normalize(systemBatchNo) + ":"
                + normalize(externalBatchNo);
    }

    private String rangeKey(Long warehouseId, Long positionId) {
        return warehouseId + ":" + defaultLong(positionId);
    }

    private String normalize(String value) {
        return CharSequenceUtil.isBlank(value) ? null : value;
    }

    /**
     * 前端外部批次空值哨兵 -99 转换为 WMS 空外部批次口径 0，其余值原样透传。
     *
     * @param value 前端传入的外部批次 ID
     * @return WMS 远程请求使用的外部批次 ID，null 表示不按外部批次过滤
     */
    private Long remoteExternalBatchId(Long value) {
        if (value == null) {
            return null;
        }
        return NullDefaultConstants.NULL_LONG.equals(value) ? 0L : value;
    }

    private Long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal defaultQuantity(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    /**
     * 产品行级分配上下文：弹窗以 SPU 为入口，SKU 行键与备货方式在 resolveSku 时逐个解析。
     *
     * <p>SKU 主档与手动分配参数不进入上下文，由 baseResult 组装响应时按需查询，
     * 级联选项等纯读路径无需承担这两次串行库访问。</p>
     *
     * @param packing         拣配包装单
     * @param product         拣配包装产品行
     * @param invoice         销售发票（占用单据）
     * @param skuByPdId       产品行全部 SKU 聚合行，按首现顺序索引
     * @param sourceProductId 占用单据产品行 ID
     * @param stockUpBucketsBySku 逐 SKU 有量备货桶（同 SKU 允许多桶，手工分配动作在 resolveSku 单桶取值）
     * @param pickingQty      全部 SKU 拣配合计
     * @param reservationBill WMS 占用单据信息
     * @param executionBill   WMS 执行单据信息
     * @param invoiceProductId 出运计划单产品行 ID
     */
    private record PackingAllocationContext(
            WmsPackingBase packing,
            WmsPackingProduct product,
            WmsInvoiceBase invoice,
            Map<Long, WmsPackingProductSkuInfo> skuByPdId,
            Long sourceProductId,
            Map<String, List<InvoiceStockUpBucket>> stockUpBucketsBySku,
            BigDecimal pickingQty,
            ReservationBillInfoDto reservationBill,
            ExecutionBillInfoDto executionBill,
            Long invoiceProductId) {

        List<Long> skuPdIds() {
            return new ArrayList<>(skuByPdId.keySet());
        }
    }

    /**
     * 单 SKU 视图：行键、备货方式与拣配量（候选、级联选项与保存行按此定位）。
     *
     * @param skuPdId     SKU 产品 ID
     * @param lineKey     该 SKU 的占用/执行行键
     * @param stockUpType 备货方式
     * @param pickingQty  该 SKU 的拣配数量
     */
    private record SkuView(Long skuPdId, String lineKey, Integer stockUpType, BigDecimal pickingQty) {
    }

    /**
     * 保存行请求内查重身份：仓库始终参与；仓位仅仓库启用仓位管理时参与（否则固定 0）；
     * 系统/外部批次仅组织启用批次管理时参与，空批次（null/空白归一为 null）与任何真实批次号互不判重，
     * 外部批次 ID（含前端空批次 -99 哨兵）不参与保存判重。使用 record 等值比较，避免分隔符拼接碰撞。
     *
     * @param skuPdId         SKU 产品 ID
     * @param warehouseId     仓库 ID
     * @param positionId      仓位 ID，未启用仓位管理的仓库固定 0
     * @param systemBatchNo   归一化系统批次号，未启用批次管理时为 null
     * @param externalBatchNo 归一化外部批次号，未启用批次管理时为 null，空批次为 null
     */
    private record SaveSourceIdentity(
            Long skuPdId,
            Long warehouseId,
            Long positionId,
            String systemBatchNo,
            String externalBatchNo) {
    }
}
