package com.huake.erp.wms.service.inv;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.service.currency.BaseCurrencyFreezeService;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysWarehouseI18nConvertService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.api.dto.InventoryBalanceQueryItemDto;
import com.huake.erp.wms.api.dto.InventoryBalanceRespDto;
import com.huake.erp.wms.entity.WmsInventoryCostLayer;
import com.huake.erp.wms.entity.WmsInventoryCostPool;
import com.huake.erp.wms.entity.WmsInvPriceResetRecord;
import com.huake.erp.wms.service.WmsInvPriceResetRecordService;
import com.huake.erp.wms.service.inv.model.InventoryCostDimension;
import com.huake.erp.wms.service.inv.model.InventoryCostLayerChange;
import com.huake.erp.wms.service.inv.model.InventoryCostPoolChange;
import com.huake.erp.wms.vo.req.WmsInvBeginPeriodSettingReqVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvBeginPeriodSettingVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvPriceResetRecordRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 期初成本设置服务。库存数量与可用数量取自 WMS 远程余额（SKU 维度合计）；
 * 期初调价按成本层版本追加口径执行：旧层剩余清零置 REVERSED、追加同源新价层、
 * FIFO/MWAM 双成本池金额差额联动，并保留每仓单价变更记录。
 *
 * @author 杨海生
 * @since 2026-08-19
 */
@Service
@Slf4j
public class WmsInvBeginPeriodService {

    /**
     * WMS 余额查询请求聚合键。期初设置按 SKU 维度聚合全部仓库余额，
     * 前端传入的仓库列表即该 SKU 有库存的全部仓库，两者范围一致。
     */
    private static final String BALANCE_REQUEST_KEY = "beginPeriod";

    /** 人工调价来源类型（wms_inventory_cost_layer.source_type=2 人工）。 */
    private static final int SOURCE_TYPE_MANUAL = 2;

    /** 成本层 REVERSED 状态（被调价新版本替代，保留审计）。 */
    private static final int LAYER_STATUS_REVERSED = 2;

    /** 成本金额与单价精度，与成本域 COST_SCALE 保持一致。 */
    private static final int COST_SCALE = 6;

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private BaseCurrencyFreezeService baseCurrencyFreezeService;
    @Resource
    private WmsInvPriceResetRecordService wmsInvPriceResetRecordService;
    @Resource
    private WmsInventoryCostLayerService costLayerService;
    @Resource
    private WmsInventoryCostPoolService costPoolService;
    @Resource
    private SysWarehouseService sysWarehouseService;
    @Resource
    private SysWarehouseI18nConvertService sysWarehouseI18nConvertService;

    /**
     * 查询期初设置详情：SKU 维度的 WMS 现存库存、可用数量与历史单价变更记录。
     *
     * @param req 期初设置查询条件（SKU + 仓库列表）
     * @return 现存库存、可用数量与变更记录
     */
    public BaseResult<WmsInvBeginPeriodSettingVo> beginPeriodDetail(WmsInvBeginPeriodSettingReqVo req) {
        // 1. 补充当前组织后查询 WMS 余额（现存库存、可用数量）
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        req.setOrgId(simpleUser.getOrgId());
        WmsInvBeginPeriodSettingVo result = new WmsInvBeginPeriodSettingVo();
        result.setSkuPdId(req.getSkuPdId());
        result.setWhsIdList(req.getWhsIdList());
        fillWmsBalance(simpleUser.getOrgId(), req.getSkuPdId(), result);
        // 2. 查询历史单价变更记录并转换仓库多语言名称
        result.setRecordList(queryResetRecords(req));
        log.info("期初设置详情查询完成，orgId:{}，skuPdId:{}，现存库存:{}，可用数量:{}，变更记录数:{}",
                simpleUser.getOrgId(), req.getSkuPdId(), result.getInvCount(), result.getAvlCount(),
                CollUtil.size(result.getRecordList()));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 期初成本设置保存：按新入库单价对剩余成本层执行版本追加调价。
     * 旧层剩余清零置 REVERSED（保留审计），追加同 sourceKey 新价层承接剩余量，
     * 双成本池按新旧剩余金额差额联动；WMS 现存库存为 0 时拒绝保存，产品确认不再校验 WMS 占用。
     *
     * @param vo 期初设置保存参数（SKU、仓库列表、新单价）
     * @return 保存结果
     * @throws ServiceException 所选仓库不存在或对应库存类型无剩余成本层时抛出 E44317
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> beginPeriodSetting(WmsInvBeginPeriodSettingVo vo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.info("期初设置保存开始，orgId:{}，skuPdId:{}，whsIdList:{}，unitPrice:{}",
                simpleUser.getOrgId(), vo.getSkuPdId(), vo.getWhsIdList(), vo.getUnitPrice());
        // 本位币切换冻结期间阻断期初设置（GGXM-2285 TX-164）
        baseCurrencyFreezeService.checkNotFrozen(simpleUser.getOrgId());
        // 1. WMS 现存库存为 0 时没有成本可重置，直接拒绝
        WmsInvBeginPeriodSettingVo balance = new WmsInvBeginPeriodSettingVo();
        fillWmsBalance(simpleUser.getOrgId(), vo.getSkuPdId(), balance);
        if (balance.getInvCount().compareTo(BigDecimal.ZERO) == 0) {
            return BaseResult.ofFail(WmsErrorCode.INVENTORY_COUNT_IS_ZERO);
        }
        // 2. 解析仓库库存类型并定位公共剩余成本层（写库前校验，避免部分写入）
        Map<Long, Integer> whsTypeMap = loadWarehouseTypes(vo.getWhsIdList());
        Set<Integer> warehouseTypes = new LinkedHashSet<>(whsTypeMap.values());
        List<WmsInventoryCostLayer> layers =
                costLayerService.listPublicRemainingLayers(vo.getSkuPdId(), warehouseTypes);
        Map<Integer, List<WmsInventoryCostLayer>> typeLayerMap = layers.stream()
                .collect(Collectors.groupingBy(WmsInventoryCostLayer::getWarehouseType));
        for (Integer warehouseType : warehouseTypes) {
            if (CollUtil.isEmpty(typeLayerMap.get(warehouseType))) {
                throw new ServiceException(WmsErrorCode.E44317);
            }
        }
        // 3. 版本追加调价：新单价统一按成本域精度归一，保证层内单价×数量=金额
        BigDecimal unitCost = vo.getUnitPrice().setScale(COST_SCALE, RoundingMode.HALF_UP);
        String orderKey = adjustCostLayers(layers, unitCost, simpleUser);
        adjustCostPools(typeLayerMap, unitCost, orderKey);
        // 4. 每仓单价变更记录
        wmsInvPriceResetRecordService.saveBatch(
                buildPriceResetRecords(vo, whsTypeMap, typeLayerMap, simpleUser));
        log.info("期初设置保存完成，orgId:{}，skuPdId:{}，调价成本层数:{}，变更记录数:{}",
                simpleUser.getOrgId(), vo.getSkuPdId(), layers.size(), whsTypeMap.size());
        return BaseResult.ofSuccess(CommonErrorCode.SET_SUCCESSFULLY);
    }

    /**
     * 填充 WMS 远程余额：按 SKU 维度查询现存库存与可用数量。
     * 不携带仓库等物理条件，保证与余额口径一致；WMS 无余额时结果为空，数量按 0 处理。
     *
     * @param orgId   组织 ID
     * @param skuPdId SKU 产品 ID
     * @param target  待填充的返回对象
     */
    private void fillWmsBalance(Long orgId, Long skuPdId, WmsInvBeginPeriodSettingVo target) {
        InventoryBalanceQueryItemDto item = new InventoryBalanceQueryItemDto();
        item.setRequestKey(BALANCE_REQUEST_KEY);
        item.setSkuPdId(skuPdId);
        List<InventoryBalanceRespDto> balances =
                wmsInvRemoteQueryService.balanceBatchQuery(orgId, Collections.singletonList(item));
        BigDecimal invCount = BigDecimal.ZERO;
        BigDecimal avlCount = BigDecimal.ZERO;
        for (InventoryBalanceRespDto balance : balances) {
            invCount = invCount.add(Objects.requireNonNullElse(balance.getInventoryQty(), BigDecimal.ZERO));
            avlCount = avlCount.add(Objects.requireNonNullElse(balance.getAvailableQty(), BigDecimal.ZERO));
        }
        target.setInvCount(invCount);
        target.setAvlCount(avlCount);
    }

    /**
     * 查询历史单价变更记录并转换为返回 VO。
     *
     * @param req 期初设置查询条件（含组织、SKU、仓库列表）
     * @return 仓库多语言名称处理后的变更记录列表
     */
    private List<WmsInvPriceResetRecordRespVo> queryResetRecords(WmsInvBeginPeriodSettingReqVo req) {
        List<WmsInvPriceResetRecord> resetRecords = wmsInvPriceResetRecordService.selectList(req);
        if (CollUtil.isEmpty(resetRecords)) {
            return Collections.emptyList();
        }
        sysWarehouseI18nConvertService.convertWarehouseI18nName(resetRecords,
                WmsInvPriceResetRecord::getWarehouseId, WmsInvPriceResetRecord::setWarehouseName);
        return resetRecords.stream().map(record -> {
            WmsInvPriceResetRecordRespVo respVo = new WmsInvPriceResetRecordRespVo();
            BeanUtil.copyProperties(record, respVo);
            return respVo;
        }).collect(Collectors.toList());
    }

    /**
     * 查询仓库列表对应的库存类型，仓库缺失或类型为空时按仓库数据异常处理。
     *
     * @param whsIdList 仓库 ID 列表
     * @return 仓库 ID 到库存类型的映射
     */
    private Map<Long, Integer> loadWarehouseTypes(List<Long> whsIdList) {
        Map<Long, SysWarehouse> warehouseMap = sysWarehouseService.listByIds(whsIdList).stream()
                .collect(Collectors.toMap(SysWarehouse::getWarehouseId, Function.identity(), (left, right) -> left));
        Map<Long, Integer> whsTypeMap = new LinkedHashMap<>();
        for (Long whsId : whsIdList) {
            SysWarehouse warehouse = warehouseMap.get(whsId);
            if (warehouse == null || warehouse.getWarehouseType() == null) {
                log.warn("期初设置仓库数据异常，whsId:{}", whsId);
                throw new ServiceException(WmsErrorCode.E44317);
            }
            whsTypeMap.put(whsId, warehouse.getWarehouseType());
        }
        return whsTypeMap;
    }

    /**
     * 成本层版本追加调价：每个剩余旧层追加同 sourceKey、costVersion+1 的新价层
     * （剩余量承接、单价换新、来源类型标记人工），旧层剩余清零并置 REVERSED 保留审计。
     *
     * @param layers    公共剩余成本层
     * @param unitCost  归一后的新单价
     * @param simpleUser 当前操作人
     * @return 本次调价的结转顺序键，供成本池联动与追溯
     */
    private String adjustCostLayers(List<WmsInventoryCostLayer> layers, BigDecimal unitCost,
                                    SimpleUserInfo simpleUser) {
        LocalDateTime now = LocalDateTime.now();
        // 调价批次键需落库前生成稳定批次标识，供本次调价的成本池 last_settlement_order_key 共享追溯
        String orderKey = "BEGIN_PERIOD:" + IdWorker.getId();
        List<WmsInventoryCostLayer> newLayers = new ArrayList<>(layers.size());
        List<InventoryCostLayerChange> reverseChanges = new ArrayList<>(layers.size());
        for (WmsInventoryCostLayer layer : layers) {
            newLayers.add(buildAdjustedLayer(layer, unitCost, simpleUser, now));
            reverseChanges.add(buildReverseChange(layer));
        }
        costLayerService.saveBatch(newLayers);
        // 旧层清零置 REVERSED 走批量 CAS，与并发消费互斥
        costLayerService.consumeLayersByPlan(reverseChanges);
        return orderKey;
    }

    /**
     * 构建承接旧层剩余量的新价层：维度、来源与生效时间沿用旧层（保持 FIFO 顺序不重排），
     * 仅版本加一、单价换新、来源类型改人工。
     *
     * @param source     旧剩余成本层
     * @param unitCost   归一后的新单价
     * @param simpleUser 当前操作人
     * @param now        调价时间
     * @return 新价成本层
     */
    private WmsInventoryCostLayer buildAdjustedLayer(WmsInventoryCostLayer source, BigDecimal unitCost,
                                                     SimpleUserInfo simpleUser, LocalDateTime now) {
        WmsInventoryCostLayer layer = new WmsInventoryCostLayer();
        // 层编号依赖成本层主键，批量保存前预生成雪花 ID
        long layerId = IdWorker.getId();
        layer.setId(layerId);
        layer.setLayerNo("L" + layerId);
        layer.setPdId(source.getPdId());
        layer.setSkuPdId(source.getSkuPdId());
        layer.setWarehouseType(source.getWarehouseType());
        layer.setCostScopeType(source.getCostScopeType());
        layer.setRelatedOrderType(source.getRelatedOrderType());
        layer.setRelatedOrderId(source.getRelatedOrderId());
        layer.setRelatedOrderLineId(source.getRelatedOrderLineId());
        layer.setSystemBatchNo(source.getSystemBatchNo());
        layer.setExternalBatchNo(source.getExternalBatchNo());
        layer.setBatchSourceType(source.getBatchSourceType());
        layer.setCostMethod(source.getCostMethod());
        layer.setSourceType(SOURCE_TYPE_MANUAL);
        layer.setSourceKey(source.getSourceKey());
        layer.setLegacyIbdId(source.getLegacyIbdId());
        layer.setSourceWmsInventoryMovementId(source.getSourceWmsInventoryMovementId());
        layer.setSourceWmsInventoryMovementDetailId(source.getSourceWmsInventoryMovementDetailId());
        layer.setInboundBillType(source.getInboundBillType());
        layer.setInboundBillId(source.getInboundBillId());
        layer.setInboundBillLineId(source.getInboundBillLineId());
        layer.setInboundBillCode(source.getInboundBillCode());
        layer.setInboundBillCreatorId(source.getInboundBillCreatorId());
        layer.setSourceEffectiveAt(source.getSourceEffectiveAt());
        layer.setEffectiveAt(source.getEffectiveAt());
        layer.setOriginalQty(source.getRemainingQty());
        layer.setRemainingQty(source.getRemainingQty());
        BigDecimal amount = unitCost.multiply(source.getRemainingQty()).setScale(COST_SCALE, RoundingMode.HALF_UP);
        layer.setOriginalAmount(amount);
        layer.setRemainingAmount(amount);
        layer.setUnitCost(unitCost);
        layer.setCurrency(source.getCurrency() == null ? OrgBaseCurrencyContext.currentBaseCurrency() : source.getCurrency());
        layer.setCostVersion(Objects.requireNonNullElse(source.getCostVersion(), 1L) + 1L);
        layer.setStatus(0);
        layer.setVersion(0L);
        layer.setDeleteFlag(0);
        layer.setCreateTime(now);
        layer.setCreateBy(simpleUser.getUserId());
        layer.setUpdateBy(simpleUser.getUserId());
        layer.setUpdateTime(now);
        layer.setOrgId(simpleUser.getOrgId());
        layer.setTenantId(simpleUser.getTenantId());
        return layer;
    }

    /**
     * 构建旧层的清零冲销变更（REVERSED）。
     *
     * @param layer 旧剩余成本层
     * @return 批量 CAS 冲销变更
     */
    private InventoryCostLayerChange buildReverseChange(WmsInventoryCostLayer layer) {
        InventoryCostLayerChange change = new InventoryCostLayerChange();
        change.setLayerId(layer.getId());
        change.setOldQuantity(layer.getRemainingQty());
        change.setOldAmount(layer.getRemainingAmount());
        change.setNewQuantity(BigDecimal.ZERO);
        change.setNewAmount(BigDecimal.ZERO);
        change.setOldStatus(layer.getStatus());
        change.setNewStatus(LAYER_STATUS_REVERSED);
        change.setOldVersion(Objects.requireNonNullElse(layer.getVersion(), 0L));
        return change;
    }

    /**
     * 双成本池金额联动：按库存类型维度把 FIFO 与 MWAM 池的剩余金额对齐为新价层金额合计
     * （成本数量不变，仅金额校准），批量 CAS 更新。健康池场景等价于差额平移；
     * 池与层历史脱节时顺带把池金额修正到层合计，保证调价后层池可对账。
     *
     * @param typeLayerMap 库存类型分组的旧剩余成本层
     * @param unitCost     归一后的新单价
     * @param orderKey     本次调价结转顺序键
     */
    private void adjustCostPools(Map<Integer, List<WmsInventoryCostLayer>> typeLayerMap,
                                 BigDecimal unitCost, String orderKey) {
        List<InventoryCostPoolChange> poolChanges = new ArrayList<>();
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        for (Map.Entry<Integer, List<WmsInventoryCostLayer>> entry : typeLayerMap.entrySet()) {
            List<WmsInventoryCostLayer> typeLayers = entry.getValue();
            BigDecimal newAmount = typeLayers.stream().map(layer -> unitCost.multiply(layer.getRemainingQty()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(COST_SCALE, RoundingMode.HALF_UP);
            InventoryCostDimension dimension = buildDimension(typeLayers.get(0));
            List<WmsInventoryCostPool> pools = costPoolService.findOrInitializeDualPools(dimension, baseCurrency);
            for (WmsInventoryCostPool pool : pools) {
                poolChanges.add(buildPoolChange(pool, newAmount, orderKey));
            }
        }
        costPoolService.changeBalances(poolChanges);
    }

    /**
     * 构建单个成本池的金额校准变更：数量不变、金额对齐新价层金额合计，平均成本同步重算。
     *
     * @param pool      成本池（FIFO 或 MWAM）
     * @param newAmount 新价层金额合计
     * @param orderKey  本次调价结转顺序键
     * @return 成本池批量 CAS 变更
     */
    private InventoryCostPoolChange buildPoolChange(WmsInventoryCostPool pool, BigDecimal newAmount,
                                                    String orderKey) {
        InventoryCostPoolChange change = new InventoryCostPoolChange();
        change.setPoolId(pool.getId());
        change.setOldQuantity(pool.getCostedQty());
        change.setOldAmount(pool.getTotalAmount());
        change.setOldVersion(Objects.requireNonNullElse(pool.getVersion(), 0L));
        change.setNewQuantity(pool.getCostedQty());
        // 调价只改金额不改数量：池金额对齐新价层合计，保持与成本层可对账
        change.setNewAmount(newAmount.setScale(COST_SCALE, RoundingMode.HALF_UP));
        change.setNewAverageCost(pool.getCostedQty().signum() == 0 ? BigDecimal.ZERO
                : change.getNewAmount().divide(pool.getCostedQty(), COST_SCALE, RoundingMode.HALF_UP));
        change.setSettlementOrderKey(orderKey);
        return change;
    }

    /**
     * 以成本层构建成本核算维度。
     *
     * @param layer 成本层
     * @return 成本核算维度
     */
    private InventoryCostDimension buildDimension(WmsInventoryCostLayer layer) {
        return new InventoryCostDimension(layer.getPdId(), layer.getSkuPdId(), layer.getWarehouseType(),
                layer.getCostScopeType(), layer.getRelatedOrderType(), layer.getRelatedOrderId(),
                layer.getRelatedOrderLineId());
    }

    /**
     * 构建每个仓库的单价变更记录：变更前单价取该仓对应库存类型剩余成本层的加权均价
     * （成本层无仓库维度，同类型下各仓库共用），变更后单价取新单价。
     *
     * @param vo           期初设置保存参数
     * @param whsTypeMap   仓库 ID 到库存类型的映射
     * @param typeLayerMap 库存类型分组的旧剩余成本层
     * @param simpleUser   当前操作人
     * @return 单价变更记录列表
     */
    private List<WmsInvPriceResetRecord> buildPriceResetRecords(WmsInvBeginPeriodSettingVo vo,
                                                                Map<Long, Integer> whsTypeMap,
                                                                Map<Integer, List<WmsInventoryCostLayer>> typeLayerMap,
                                                                SimpleUserInfo simpleUser) {
        Map<Integer, BigDecimal> typeAvgPriceMap = new HashMap<>();
        typeLayerMap.forEach((warehouseType, layers) -> {
            BigDecimal amountTotal = layers.stream().map(WmsInventoryCostLayer::getRemainingAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal qtyTotal = layers.stream().map(WmsInventoryCostLayer::getRemainingQty)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            typeAvgPriceMap.put(warehouseType, AmountUtil.divideSevenPlaces(amountTotal, qtyTotal));
        });
        List<WmsInvPriceResetRecord> resetRecords = new ArrayList<>(whsTypeMap.size());
        whsTypeMap.forEach((whsId, warehouseType) -> {
            WmsInvPriceResetRecord resetRecord = new WmsInvPriceResetRecord();
            resetRecord.setSkuPdId(vo.getSkuPdId());
            resetRecord.setWarehouseId(whsId);
            resetRecord.setBeforePrice(settingAmountFormat(typeAvgPriceMap.get(warehouseType)));
            resetRecord.setAfterPrice(vo.getUnitPrice());
            resetRecord.setCreateBy(simpleUser.getUserId());
            resetRecord.setCreateName(simpleUser.getRealName());
            resetRecord.setCreateTime(new Date());
            resetRecord.setTenantId(simpleUser.getTenantId());
            resetRecord.setOrgId(simpleUser.getOrgId());
            resetRecords.add(resetRecord);
        });
        return resetRecords;
    }
}
