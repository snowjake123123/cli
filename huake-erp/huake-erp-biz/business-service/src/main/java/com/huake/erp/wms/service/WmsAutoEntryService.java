package com.huake.erp.wms.service;


import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.entity.BizArrivalWarnBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizArrivalWarnService;
import com.huake.erp.business.service.BizAutoGenerationOrderService;
import com.huake.erp.business.service.BizDomesticOrderProcessService;
import com.huake.erp.business.service.BizExportOrderProcessService;
import com.huake.erp.business.service.BizGiveawayOrderProcessService;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.supply.BizSupplyPlanProcessService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.OrderQuantityTransmissionVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.service.FmsInputInvoiceService;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.system.dao.SysParamSettingMapper;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryPositionSel;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsEntrySplitReasonEnum;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.enums.WmsInspectionResultEnum;
import com.huake.erp.wms.enums.WmsInspectionStatusEnum;
import com.huake.erp.wms.internal.model.EntryConfirmResult;
import com.huake.erp.wms.service.inv.WmsActualReceiptPositionPersistenceService;
import com.huake.erp.wms.service.inv.WmsInboundCostIntegrationService;
import com.huake.erp.wms.service.wms.WmsEntryInheritBatchService;
import com.huake.erp.wms.service.wms.WmsEntryRemoteService;
import com.huake.erp.wms.vo.req.WmsEntryBaseUpsertVo;
import com.huake.erp.wms.vo.req.WmsInspectionEntryVo;
import com.huake.erp.wms.vo.resp.WmsEntryReceiptBatchRespVo;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 审核通过后入库单的一些自动业务处理
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Slf4j
@Service
public class WmsAutoEntryService {
    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private WmsEntryBaseService entryBaseService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private FmsInputInvoiceService fmsInputInvoiceService;
    @Resource
    private BizExportOrderProcessService exportOrderProcessService;
    @Resource
    private BizGiveawayOrderProcessService giveawayOrderProcessService;
    @Resource
    private BizDomesticOrderProcessService domesticOrderProcessService;
    @Resource
    private WmsEntryProductService entryProductService;
    @Resource
    private BizArrivalWarnService arrivalWarnService;
    @Resource
    private BizAutoGenerationOrderService autoGenerationOrderService;
    @Resource
    private WmsAutoCommonEntryService wmsAutoCommonEntryService;
    @Resource
    private BizSupplyPlanProcessService bizSupplyPlanProcessService;
    @Resource
    private WmsEntryRemoteService entryRemoteService;
    @Resource
    private WmsInboundCostIntegrationService inboundCostIntegrationService;
    @Resource
    private WmsActualReceiptPositionPersistenceService wmsActualReceiptPositionPersistenceService;
    @Resource
    private EntryInboundSagaService entryInboundSagaService;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private WmsEntryInheritBatchService entryInheritBatchService;
    @Resource
    private SysParamSettingMapper sysParamSettingMapper;

    /**
     * 送检审核通过触发
     *
     * @param entryId            入库单id
     * @param inspectionEntryVos 回填数据
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult inspectionEntry(Long entryId,
                                             List<WmsInspectionEntryVo> inspectionEntryVos) {
        log.info("Send inspection audit through trigger，entryId：{}", entryId);
        // 1. 校验入库单存在并回更单据检验状态。
        WmsEntryBase entry = entryBaseService.getById(entryId);
        if (Objects.isNull(entry)) {
            return PcsBizEventResult.fail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        Boolean excessStorageParam = entryBaseService.getExcessStorageParams().getData();
        // 入库单单据状态回更
        entryBaseService.update(new LambdaUpdateWrapper<WmsEntryBase>()
                .eq(WmsEntryBase::getEntryId, entryId)
                .set(WmsEntryBase::getInspectionStatus, WmsInspectionStatusEnum.VERIFIED.getValue()));
        // 2. 按送检结果回填产品行本次入库数量并保存（数量变化时清空不可沿用的仓位批次分配）。
        Map<String, WmsInspectionEntryVo> inspectionMap = inspectionEntryVos
                .stream()
                .collect(Collectors.toMap(WmsInspectionEntryVo::groupPdSkuPd, Function.identity()));
        List<WmsEntryProduct> products = entryProductService.getProductByOrderId(entryId);
        products.forEach(p -> {
            WmsInspectionEntryVo inspectionEntryVo = inspectionMap.get(p.groupPdSkuPd());
            if (Objects.isNull(inspectionEntryVo)) {
                return;
            }
            BeanUtil.copyProperties(inspectionEntryVo, p);
            //未开启超量入库且合格数量>未入库数量，则入库数量=未入库数量
            if (Objects.equals(entry.getEntryType(), WmsEntryTypeEnum.NORM.getEntryType())
                    && Boolean.FALSE.equals(excessStorageParam)
                    && p.getQualifiedNum().compareTo(p.getUnEntryCount()) > 0) {
                p.setWarehouseEntryCount(p.getUnEntryCount());
            } else {
                p.setWarehouseEntryCount(p.getQualifiedNum());
            }
            // 质检后入库数量按合格数量回写，仓位批次分配合计可能不再等于入库数量，按需整行清空
            clearMismatchedPositions(entryId, p);
        });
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
    private void clearMismatchedPositions(Long entryId, WmsEntryProduct product) {
        List<WmsEntryPositionSel> freightSpaceList = product.getFreightSpaceList();
        if (CollUtil.isEmpty(freightSpaceList)) {
            return;
        }
        BigDecimal positionSum = freightSpaceList.stream()
                .map(WmsEntryPositionSel::getCount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal warehouseEntryCount = Objects.requireNonNullElse(product.getWarehouseEntryCount(), BigDecimal.ZERO);
        if (warehouseEntryCount.compareTo(positionSum) == 0) {
            return;
        }
        log.warn("质检回写后仓位批次分配合计与入库数量不一致，整行清空待重新分配，entryId={}，pdCode={}，skuPdId={}，入库数量={}，仓位合计={}",
                entryId, product.getPdCode(), product.getSkuPdId(), warehouseEntryCount, positionSum);
        product.setFreightSpaceList(new ArrayList<>());
    }

    @Nullable
    private PcsBizEventResult purchaseBusiness(WmsEntryBase base, List<WmsEntryProduct> oldProducts,
                                               List<WmsEntryProduct> products, BizArrivalWarnBase arrivalWarnBase,
                                               Locale locale) {
        // 获取采购订单信息
        BizPurchaseOrderBase purchaseOrderBase = purchaseOrderService.checkAndGetOrder(base.getSourceBillId());
        // 标准入库
        if (Objects.equals(base.getEntryType(), WmsEntryTypeEnum.NORM.getEntryType())) {
            log.info("Purchase order warehousing::norm entry");
            // 入库明细同sku可能多行，合并时按sku汇总数量字段，避免下游回写丢失其余行数量
            Map<Long, WmsEntryProduct> productMap = products.stream()
                    .collect(Collectors.toMap(WmsEntryProduct::getSkuPdId, Function.identity(), (p1, p2) -> {
                        p1.setWarehouseEntryCount(AmountUtil.add(p1.getWarehouseEntryCount(), p2.getWarehouseEntryCount()));
                        p1.setUnEntryCount(AmountUtil.add(p1.getUnEntryCount(), p2.getUnEntryCount()));
                        p1.setNeedFreezeNum(AmountUtil.add(p1.getNeedFreezeNum(), p2.getNeedFreezeNum()));
                        return p1;
                    }));
            RecordTimeUtil.start("purchase order business handle");
            // 采购入库逻辑处理
            purchaseOrderBusinessHandle(base, purchaseOrderBase, productMap);
            RecordTimeUtil.stop();
            RecordTimeUtil.start("entry split order");
            // 触发拆单
            entryInferiorQualityHandle(base, oldProducts, locale);
            entryGiftHandle(base, oldProducts, locale);
            entryArrearsHandle(base, oldProducts, locale);
            RecordTimeUtil.stop();
        } else {
            log.info("Purchase order warehousing::abnormal entry");
            if (Objects.equals(base.getEntryType(), WmsEntryTypeEnum.GIFT.getEntryType())
                    && Objects.equals(base.getSource(), BizOrderSourceEnum.CREATE.getValue())) {
                RecordTimeUtil.start("entry split order");
                log.info("gift entry dispose");
                entryInferiorQualityHandle(base, oldProducts, locale);
                RecordTimeUtil.stop();
            }
            log.info("Purchase abnormal entry remote receipt completed");
        }
        // 构建入库通知单数据
        arrivalWarnBase.setPurchaseOrderId(purchaseOrderBase.getOrderId());
        arrivalWarnBase.setPurchaseOrderCode(purchaseOrderBase.getOrderCode());
        arrivalWarnBase.setPurchaseOrderBy(purchaseOrderBase.getPreparedBy());
        arrivalWarnBase.setPurchaseOrderByName(purchaseOrderBase.getPreparedName());
        // 如果采购订单有源单则获取采购订单源单信息
        if (Objects.nonNull(base.getSaleOrderId())) {
            wmsAutoCommonEntryService.buildSaleOrderInfo(purchaseOrderBase.getSaleOrderType(),
                    purchaseOrderBase.getSaleOrderId(), arrivalWarnBase);
        }
        return PcsBizEventResult.success();
    }

    /**

     * 采购订单业务处理
     *
     * @param entryBase         入库单基础信息
     * @param purchaseOrderBase r入参
     * @param productMap        产品入参
     */
    @Transactional(rollbackFor = Exception.class)
    public void purchaseOrderBusinessHandle(WmsEntryBase entryBase, BizPurchaseOrderBase purchaseOrderBase,
                                            Map<Long, WmsEntryProduct> productMap) {
        log.info("Purchase order business processing after warehousing:purchaseId:{}", purchaseOrderBase.getOrderId());
        List<BizPurchaseOrderProduct> productByOrderId = purchaseOrderProductService
                .findProductByOrderIds(List.of(purchaseOrderBase.getOrderId()));
        if (CollUtil.isEmpty(productByOrderId)) {
            return;
        }
        // 采购订单实际入库数量回填
        setPurchaseOrderActualInStorage(productMap, productByOrderId);

        // 采购订单状态处理
        editPurchaseOrderStatus(purchaseOrderBase, productByOrderId);

        if (Objects.nonNull(purchaseOrderBase.getSourceOrderId()) && Objects.nonNull(purchaseOrderBase.getSaleOrderId())) {
            //更改采购订单源单据入库状态
            salesOrderChangeEntryStatus(entryBase, purchaseOrderBase, productMap.values().stream().toList(), productByOrderId);
        }

    }

    private void salesOrderChangeEntryStatus(WmsEntryBase entryBase, BizPurchaseOrderBase purchaseOrderBase,
                                             List<WmsEntryProduct> entryProducts,
                                             List<BizPurchaseOrderProduct> purchaseOrderProducts) {

        // 采购订单产品按 skuPdId 索引，用于普通采购上抛量的标品口径累计封顶
        Map<Long, BizPurchaseOrderProduct> purchaseProductMap = purchaseOrderProducts.stream()
                .collect(Collectors.toMap(BizPurchaseOrderProduct::getSkuPdId, Function.identity(), (left, right) -> left));
        // 供货计划按 SKU 回写入库量，同一 SPU 下的不同 SKU 不能合并。
        Map<String, OrderQuantityTransmissionVo.PdNum> pdNumMap = new HashMap<>(entryProducts.size());
        for (WmsEntryProduct product : entryProducts) {
            BigDecimal entryCount = product.getWarehouseEntryCount();
            if (Objects.isNull(entryCount)) {
                entryCount = BigDecimal.ZERO;
                product.setWarehouseEntryCount(BigDecimal.ZERO);
            }
            // 采购赠品单独透传给销售订单，供货计划仍只累计标品（TX-197）
            BigDecimal strippedCount = BigDecimal.ZERO;
            // 工厂直发超收超发：实际入库量全额上抛，不按未入库数量封顶，保证供货计划入库累计、
            // 销售订单入库数量与出运计划单备货量覆盖实际到货量；普通采购维持封顶口径不变
            if (!Boolean.TRUE.equals(entryBase.getIsFactoryDirect())) {
                if (entryCount.compareTo(product.getUnEntryCount()) > 0) {
                    entryCount = product.getUnEntryCount();
                }
                // 采购订单的未入库数量含赠品数量，仅按未入库数量封顶无法剥离采购赠品；
                // 再按采购标品数量累计封顶，避免赠品抬高供货计划入库数量后经
                // "计划量与累计入库量取大"基数放大出运计划单订单数量、应发数量
                BizPurchaseOrderProduct purchaseProduct = purchaseProductMap.get(product.getSkuPdId());
                if (Objects.nonNull(purchaseProduct)) {
                    BigDecimal cappedCount = capNormalReceiptQuantity(purchaseProduct, product, entryCount);
                    strippedCount = entryCount.subtract(cappedCount);
                    entryCount = cappedCount;
                }
            }
            // 入库数量>冻结数量（采购订单销售数量，即标品+赠品需求合计），则取冻结数量为回填口径，
            // 采购备货与超量入库部分不回填触发（对齐生产/委外入库的回填口径）
            if (Objects.nonNull(product.getNeedFreezeNum()) && entryCount.compareTo(product.getNeedFreezeNum()) > 0) {
                entryCount = product.getNeedFreezeNum();
            }
            String key = skuKey(product.getPdId(), product.getSkuPdId());
            if (pdNumMap.containsKey(key)) {
                OrderQuantityTransmissionVo.PdNum pdNum = pdNumMap.get(key);
                pdNum.setNormalQuantity(entryCount.add(pdNum.getNormalQuantity()));
                pdNum.setGiveawayQuantity(AmountUtil.add(strippedCount, pdNum.getGiveawayQuantity()));
                continue;
            }
            OrderQuantityTransmissionVo.PdNum pdNum = new OrderQuantityTransmissionVo.PdNum();
            pdNum.setPdId(product.getPdId());
            pdNum.setSkuPdId(product.getSkuPdId());
            pdNum.setNormalQuantity(entryCount);
            pdNum.setGiveawayQuantity(strippedCount);
            pdNumMap.put(key, pdNum);
        }
        if (MapUtil.isEmpty(pdNumMap)) {
            return;
        }
        OrderQuantityTransmissionVo transmission = new OrderQuantityTransmissionVo();
        transmission.setId(purchaseOrderBase.getSaleOrderId());
        transmission.setPdNums(pdNumMap.values().stream().toList());

        Integer sourceType = purchaseOrderBase.getSaleOrderType();

        BizSupplyPlanBase bizSupplyPlanBase = bizSupplyPlanProcessService.getById(purchaseOrderBase.getSourceOrderId());
        if (Objects.nonNull(bizSupplyPlanBase)) {
            transmission.setId(purchaseOrderBase.getSourceOrderId());
            bizSupplyPlanProcessService.sourcePurchaseReceiptOrder(transmission);
        } else if (Objects.equals(sourceType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            //1.内销
            domesticOrderProcessService.sourcePurchaseReceiptOrder(transmission);
        } else if (Objects.equals(sourceType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            //2.出口
            exportOrderProcessService.sourcePurchaseReceiptOrder(transmission);
        } else if (Objects.equals(sourceType, BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
            //3.赠品
            giveawayOrderProcessService.sourcePurchaseReceiptOrder(transmission);
        }
        //生成出运计划单
        autoGenerationOrderService.supplyPlanToWmsInvoice(purchaseOrderBase.getSourceOrderId());
    }

    /**
     * 普通采购入库按采购标品数量对上抛数量做累计封顶。
     *
     * <p>供货计划入库量以采购标品数量（purchase_num）为累计上限；剥离的采购赠品量
     * 经传输对象赠品字段透传，销售订单按标品+赠品合计回写（TX-197）。
     * 入参已按本次未入库数量封顶，不包含超收量。
     * 工厂直发不调用本方法，仍按实际到货量全额上抛（超收超发口径）。</p>
     *
     * @param purchaseProduct 采购订单产品（actual_in_storage 已累计本次入库量）
     * @param entryProduct    本次入库单产品
     * @param entryCount      本次上抛数量（已完成未入库数量封顶）
     * @return 按采购标品数量累计封顶后的本次上抛数量
     */
    private BigDecimal capNormalReceiptQuantity(BizPurchaseOrderProduct purchaseProduct,
                                                WmsEntryProduct entryProduct,
                                                BigDecimal entryCount) {
        BigDecimal purchaseNum = Optional.ofNullable(purchaseProduct.getPurchaseNum()).orElse(BigDecimal.ZERO);
        // 本次入库前的累计入库量 = 采购订单产品累计入库量 - 本次入库量
        BigDecimal receivedBefore = Optional.ofNullable(purchaseProduct.getActualInStorage()).orElse(BigDecimal.ZERO)
                .subtract(Optional.ofNullable(entryProduct.getWarehouseEntryCount()).orElse(BigDecimal.ZERO));
        BigDecimal allowed = receivedBefore.add(entryCount).min(purchaseNum)
                .subtract(receivedBefore.min(purchaseNum));
        return allowed.max(BigDecimal.ZERO);
    }

    /**
     * 采购订单状态处理
     *
     * @param purchaseOrderBase     采购订单
     * @param purchaseOrderProducts 采购订单产品
     */
    public void editPurchaseOrderStatus(BizPurchaseOrderBase purchaseOrderBase, List<BizPurchaseOrderProduct> purchaseOrderProducts) {
        log.info("editPurchaseOrderStatus start，orderId：{}", purchaseOrderBase.getOrderId());
        // 1. 按采购订单产品实收数量汇总判定入库状态档位（未入库/全部入库/部分入库）。
        Set<Long> updateOrderIds = new HashSet<>();
        updateOrderIds.add(purchaseOrderBase.getOrderId());
        LambdaUpdateWrapper<BizPurchaseOrderBase> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(BizPurchaseOrderBase::getUpdateBy, SecurityUtil.getUser().getUserId());
        wrapper.set(BizPurchaseOrderBase::getUpdateTime, new Date());
        Integer orderStatus = purchaseOrderBase.getOrderStatus();
        Integer entryStatus;
        if (purchaseOrderProducts.stream().allMatch(p ->
                Objects.isNull(p.getActualInStorage()) || NumberUtil.equals(p.getActualInStorage(), BigDecimal.ZERO))) {
            //  采购订单变为未入库
            entryStatus = WmsEntryStatusEnum.NO_ENTRY.getEntryStatus();
            orderStatus = BizOrderStatusEnum.EXECUTE.getValue();
            wrapper.set(BizPurchaseOrderBase::getEntryStatus, entryStatus);
        } else if (purchaseOrderProducts.stream().allMatch(p ->

                Objects.nonNull(p.getActualInStorage()) && NumberUtil.isGreaterOrEqual(p.getActualInStorage(),
                        AmountUtil.add(p.getPurchaseNum(), p.getGiveawayNum())))) {
            // 全部入库后仅检查付款；零转正且付款未满足时，应从已完成恢复执行中。
            orderStatus = BizOrderStatusEnum.EXECUTE.getValue();
            if (FmsPaymentStatusEnum.PAID.getVal().equals(purchaseOrderBase.getPaymentStatus())
                    || FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal().equals(purchaseOrderBase.getPaymentStatus())) {
                // 如果该采购订单是合并后的子单，校验全部子单状态
                if (Boolean.TRUE.equals(purchaseOrderBase.getSubBill())) {
                    // 获取全部子单信息
                    List<BizPurchaseOrderBase> subOrderList =
                            purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                                    .eq(BizPurchaseOrderBase::getMasterOrderId, purchaseOrderBase.getMasterOrderId()));
                    long completedNum = subOrderList.stream()
                            // 当前子单按本次入库结果判断，不能重复计入其他已完成子单。
                            .filter(i -> !Objects.equals(i.getOrderId(), purchaseOrderBase.getOrderId()))
                            .filter(i -> (FmsPaymentStatusEnum.PAID.getVal().equals(i.getPaymentStatus())
                                    || FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal().equals(i.getPaymentStatus()))
                                    && WmsEntryStatusEnum.IS_ENTRY.getEntryStatus().equals(i.getEntryStatus())
                                    && (BizOrderStatusEnum.EXECUTE.getValue().equals(i.getOrderStatus())
                                    || BizOrderStatusEnum.COMPLETED.getValue().equals(i.getOrderStatus())))
                            .count();
                    if (completedNum == (subOrderList.size() - 1)) {
                        updateOrderIds.add(purchaseOrderBase.getMasterOrderId());
                    }
                }
                orderStatus = BizOrderStatusEnum.COMPLETED.getValue();
            }
            // 采购订单变为已入库
            entryStatus = WmsEntryStatusEnum.IS_ENTRY.getEntryStatus();
            wrapper.set(BizPurchaseOrderBase::getEntryStatus, entryStatus);
        } else {
            //  采购订单变为部分入库
            entryStatus = WmsEntryStatusEnum.PART_ENTRY.getEntryStatus();
            orderStatus = BizOrderStatusEnum.EXECUTE.getValue();
            wrapper.set(BizPurchaseOrderBase::getEntryStatus, entryStatus);
        }
        // 财务状态不改变关闭、作废、冻结等生命周期状态，只允许执行中/已完成订单重算完成状态。
        if (!BizOrderStatusEnum.EXECUTE.getValue().equals(purchaseOrderBase.getOrderStatus())
                && !BizOrderStatusEnum.COMPLETED.getValue().equals(purchaseOrderBase.getOrderStatus())) {
            orderStatus = purchaseOrderBase.getOrderStatus();
            updateOrderIds.remove(purchaseOrderBase.getMasterOrderId());
        }
        log.info("editPurchaseOrderStatus updateOrderIds:{} entryStatus:{} orderStatus:{}", updateOrderIds, entryStatus, orderStatus);
        // 2. 按判定结果更新订单状态；已完成订单走完成处理，合并子单需同步主单状态。
        wrapper.set(BizPurchaseOrderBase::getOrderStatus, orderStatus);
        wrapper.in(BizPurchaseOrderBase::getOrderId, updateOrderIds);
        if (Objects.equals(BizOrderStatusEnum.COMPLETED.getValue(), orderStatus)) {
            // 母单仅在允许完成的生命周期状态下同步完成。
            wrapper.in(BizPurchaseOrderBase::getOrderStatus,
                    BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue());
            purchaseOrderService.completePurchaseOrderByWrapper(wrapper, updateOrderIds);
        } else {
            purchaseOrderService.update(wrapper);
            if (Boolean.TRUE.equals(purchaseOrderBase.getSubBill())
                    && BizOrderStatusEnum.EXECUTE.getValue().equals(orderStatus)) {
                // 子单零转正或入库未完成后，母单不能继续保留已完成状态。
                purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                        .eq(BizPurchaseOrderBase::getOrderId, purchaseOrderBase.getMasterOrderId())
                        .eq(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                        .set(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue()));
            }
        }
    }

    private void setPurchaseOrderActualInStorage(Map<Long, WmsEntryProduct> productMap,
                                                 List<BizPurchaseOrderProduct> productByOrderId) {
        // 入库明细同sku可能多行，先按sku汇总本次入库量，再逐行分摊回写，避免同一入库量重复累加到每一行
        Map<Long, BigDecimal> entryNumMap = new HashMap<>();
        productMap.values().forEach(v -> entryNumMap.merge(v.getSkuPdId(),
                Objects.isNull(v.getWarehouseEntryCount()) ? BigDecimal.ZERO : v.getWarehouseEntryCount(),
                BigDecimal::add));
        Map<Long, List<BizPurchaseOrderProduct> > sameSkuProducts = productByOrderId.stream()
                .filter(p -> Objects.nonNull(p.getSkuPdId()))
                .collect(Collectors.groupingBy(BizPurchaseOrderProduct::getSkuPdId));
        sameSkuProducts.forEach((skuPdId, rows) -> {
            if (!entryNumMap.containsKey(skuPdId)) {
                return;
            }
            BigDecimal remain = entryNumMap.get(skuPdId);
            for (BizPurchaseOrderProduct row : rows) {
                BigDecimal old = Objects.isNull(row.getActualInStorage()) ? BigDecimal.ZERO : row.getActualInStorage();
                BigDecimal planNum = AmountUtil.add(row.getPurchaseNum(), row.getGiveawayNum());
                // 行容量内分摊；最后一行兜底承接超出计划量的余量，保证回写合计与本次入库量一致
                BigDecimal capacity = row == rows.get(rows.size() - 1) ? remain : AmountUtil.subtract(planNum, old);
                BigDecimal cut = capacity.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : capacity.min(remain);
                row.setActualInStorage(old.add(cut));
                remain = remain.subtract(cut);
            }
        });
        purchaseOrderProductService.updateBatchById(productByOrderId);
    }

    /**
     * 拖欠产品入库
     *
     * @param entryBase   入库单基础信息
     * @param oldProducts 入库单产品
     */
    private void entryArrearsHandle(WmsEntryBase entryBase, List<WmsEntryProduct> oldProducts, Locale locale) {
        log.info("Overdue product disassembly data assembly");
        List<WmsEntryProduct> arrearsProducts = oldProducts.stream().filter(p ->
                p.getUnEntryCount().compareTo(p.getWarehouseEntryCount()) > 0).toList();
        if (CollUtil.isNotEmpty(arrearsProducts)) {
            WmsEntryBase newBase = buildNewBase(entryBase, WmsEntryTypeEnum.NORM, locale);
            // 欠入草稿只继承历史来源；下一批必须重新绑定未完成工厂单才可直发。
            newBase.setIsFactoryDirect(Boolean.FALSE);
            newBase.setNoticeId(null);
            markSplit(newBase, entryBase, WmsEntrySplitReasonEnum.REMAINING_STANDARD);
            WmsEntryBaseUpsertVo upsertVo = new WmsEntryBaseUpsertVo();
            upsertVo.setWmsEntryBase(newBase);
            upsertVo.setProducts(CollUtil.trans(arrearsProducts, p -> {
                WmsEntryProduct product = new WmsEntryProduct();
                BeanUtil.copyProperties(p, product);
                product.setSourceEntryProductId(p.getId());
                BigDecimal unEntryCount = p.getUnEntryCount().subtract(p.getWarehouseEntryCount());
                product.setUnEntryCount(unEntryCount);
                product.setArrivalCount(null);
                if (Objects.equals(newBase.getSourceBillType(), BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue())) {
                    product.setNeedFreezeNum(BigDecimal.ZERO);
                    unEntryCount = p.getUnEntryCount().subtract(p.getArrivalCount());
                    product.setUnEntryCount(unEntryCount);
                    product.setArrivalCount(unEntryCount);
                } else {
                    product.setNeedFreezeNum(Objects.isNull(p.getNeedFreezeNum()) || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) == 0
                            ? p.getNeedFreezeNum() : p.getNeedFreezeNum().subtract(p.getWarehouseEntryCount()));
                }
                product.setWarehouseEntryCount(null);
                product.setQualifiedNum(null);
                product.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
                product.setCostUnitPrice(null);
                product.setCostValue(null);
                product.setFreightSpaceList(CollUtil.newArrayList());
                product.setOutboundCost(null);
                product.setEntryCost(null);
                return product;
            }).stream().toList());
            entryBaseService.add(upsertVo, BizOrderSourceEnum.GENERATE.getValue());
        }
    }

    /**
     * 审核通过后入库单的一些自动业务处理
     * 1.订单实际入库数量回填

     * 2.订单状态处理
     * 3.拆单
     * 4.库存余额处理
     * 5.生成入库通知单
     *
     * @param formId 通过的表单id
     * @return 响应
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsEntryBase.class, ids = "#formId", statusColumn = "bill_status")
    public PcsBizEventResult purchaseEntryApprovedBusiness(Long formId) {
        saleQuantityGate.holdEntries(BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), List.of(formId));

        log.info("Some automatic business processing of incoming orders after approval，formId：{}", formId);
        WmsEntryBase base = entryBaseService.getById(formId);
        if (Objects.isNull(base)) {
            return PcsBizEventResult.fail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        List<WmsEntryProduct> oldProducts = entryProductService.getProductByOrderId(formId);
        List<WmsEntryProduct> products = filterEntryProducts(oldProducts);
        if (CollUtil.isEmpty(products)) {
            // 无可入库产品行时保持原同步语义：抛错回滚整个审核事务
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, base.getBillCode());
        }
        // 入库日期为日期粒度时补齐时分秒并回写，库存生效时间不再落在零点
        stampEntryEffectiveTime(base);
        WmsEntryRemoteService.EntryInboundCommand inboundCommand = purchaseInboundCommand(base, products);
        // 审核事务内登记确认 Saga（确认入库 -> ERP 完成回写），提交后再派发 WMS；
        // WMS 失败不再阻断审核事务，由 Saga 按原操作号重试或转人工修复。
        entryInboundSagaService.registerConfirm(inboundCommand, PurchaseEntryCompletionSagaHandler.HANDLER_KEY,
                JSON.toJSONString(entrySagaContext(base)));
        log.info("Purchase entry approved business finished，formId：{}", formId);
        return PcsBizEventResult.success();
    }

    /**
     * 采购入库单入库日期补齐时分秒并回写：零点入库日期按“业务日期当天 + 当前时分秒”
     * 回写单据，本次与后续重复组装报文读取同一落库值，库存生效时间不落在零点。
     *
     * @param base 采购入库单
     */
    private void stampEntryEffectiveTime(WmsEntryBase base) {
        Date stamped = WmsEntryRemoteService.ensureTimeOfDay(base.getEntryDate());
        if (stamped == base.getEntryDate()) {
            return;
        }
        base.setEntryDate(stamped);
        entryBaseService.update(new LambdaUpdateWrapper<WmsEntryBase>()
                .eq(WmsEntryBase::getEntryId, base.getEntryId())
                .set(WmsEntryBase::getEntryDate, stamped));
    }

    /**
     * 组装采购入库确认命令，登记与完成链路共用，保证报文一致。
     */
    private WmsEntryRemoteService.EntryInboundCommand purchaseInboundCommand(WmsEntryBase base,
                                                                             List<WmsEntryProduct> products) {
        WmsEntryRemoteService.EntrySourceContext sourceContext = Objects.equals(base.getSourceBillType(),
                BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                ? entryRemoteService.purchaseSourceContext(base, products) : null;
        return new WmsEntryRemoteService.EntryInboundCommand(
                base, products, BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), null, sourceContext)
                .withTransitRemaining(purchaseTransitRemaining(base, products, sourceContext));
    }

    /**
     * 采购入库各执行行的来源在途余量：采购订单行（采购量+赠品量）− 同订单已确认/执行中
     * 入库量（不含本单）。与采购订单审批形成在途量同口径；无采购订单来源时不提供余量、
     * 不拆分；赠品/次品入库不冲销在途，不参与消耗统计。
     */
    private Map<Long, BigDecimal> purchaseTransitRemaining(WmsEntryBase base, List<WmsEntryProduct> products,
                                                           WmsEntryRemoteService.EntrySourceContext sourceContext) {
        if (sourceContext == null) {
            return null;
        }
        Map<String, BigDecimal> plannedBySku = new HashMap<>();
        for (BizPurchaseOrderProduct source : purchaseOrderProductService.findProductByOrderIds(
                List.of(base.getSourceBillId()))) {
            plannedBySku.merge(skuKey(source.getPdId(), source.getSkuPdId()),
                    nullToZero(source.getPurchaseNum()).add(nullToZero(source.getGiveawayNum())), BigDecimal::add);
        }
        Map<String, BigDecimal> consumedBySku = new HashMap<>();
        List<WmsEntryBase> siblings = entryBaseService.list(new LambdaQueryWrapper<WmsEntryBase>()
                .eq(WmsEntryBase::getSourceBillId, base.getSourceBillId())
                .eq(WmsEntryBase::getSourceBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                .in(WmsEntryBase::getBillStatus, WmsEntryRemoteService.TRANSIT_CONSUMING_STATUSES)
                .ne(WmsEntryBase::getEntryId, base.getEntryId()));
        for (WmsEntryBase sibling : siblings) {
            if (Objects.equals(sibling.getEntryType(), WmsEntryTypeEnum.GIFT.getEntryType())
                    || Objects.equals(sibling.getEntryType(), WmsEntryTypeEnum.INFERIOR.getEntryType())) {
                continue;
            }
            for (WmsEntryProduct row : entryProductService.getProductByOrderId(sibling.getEntryId())) {
                consumedBySku.merge(skuKey(row.getPdId(), row.getSkuPdId()),
                        nullToZero(row.getWarehouseEntryCount()), BigDecimal::add);
            }
        }
        Map<Long, BigDecimal> remaining = new HashMap<>();
        for (WmsEntryProduct product : products) {
            String key = skuKey(product.getPdId(), product.getSkuPdId());
            remaining.put(product.getId(), plannedBySku.getOrDefault(key, BigDecimal.ZERO)
                    .subtract(consumedBySku.getOrDefault(key, BigDecimal.ZERO)).max(BigDecimal.ZERO));
        }
        return remaining;
    }

    private String skuKey(Long pdId, Long skuPdId) {
        return pdId + "|" + skuPdId;
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * 确认入库成功后的 ERP 完成链路：成本结转、实收仓位持久化、系统批次回写、
     * 入库单状态 CAS 推进、采购订单回填拆单和入库通知单生成。
     *
     * <p>由采购入库完成 Saga 步骤调用，全部数据从库内重读，重试幂等。</p>
     *
     * @param entryId 入库单 ID
     * @param action 冻结的确认动作类型（3 或 36）
     * @param resultData 冲销回执还原对象
     */
    @Transactional(rollbackFor = Exception.class)
    public void completePurchaseEntryAfterConfirm(Long entryId, WmsActionTypeEnum action, Object resultData) {
        WmsEntryBase base = entryBaseService.getById(entryId);
        if (Objects.isNull(base)) {
            throw new ServiceException(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            log.info("采购入库已完成，完成步骤幂等跳过，entryId={}", entryId);
            return;
        }
        RecordTimeUtil.task("entry confirm completion...");
        // 1. 库内重读单据与产品行，还原 WMS 确认结果上下文。
        List<WmsEntryProduct> oldProducts = entryProductService.getProductByOrderId(entryId);
        List<WmsEntryProduct> products = filterEntryProducts(oldProducts);
        WmsEntryRemoteService.EntryInboundCommand inboundCommand = purchaseInboundCommand(base, products);
        EntryConfirmResult confirmResult = entryRemoteService.toConfirmResult(inboundCommand, action, resultData);
        // 2. 成本结转与仓位持久化共用一次 WMS 实收明细查询。
        RecordTimeUtil.start("entry inbound cost settle");
        // 一次远程查询采购入库 WMS 实收明细：成本结转过滤本次确认操作行，仓位持久化聚合单据净仓位，共用往返
        List<ActualReceiptRespDto> purchaseReceipts = wmsActualReceiptPositionPersistenceService
                .fetchPurchaseReceipts(base, products);
        inboundCostIntegrationService.settle(inboundCommand, confirmResult, purchaseReceipts);
        RecordTimeUtil.stop();
        wmsActualReceiptPositionPersistenceService.persistPurchase(base, products, purchaseReceipts);
        // 3. 回写系统批次并推进入库单状态与后续采购业务。
        updateSystemBatchNo(confirmResult.getSystemBatchNos());
        // 状态 CAS：执行中 -> 已完成，并按流程配置恢复稳定审核状态（启用审批为已通过，
        // 未启用审批为无审批），避免完成后审核状态停留在审批中；被并发作废时条件更新失败进入人工修复
        boolean completed = entryBaseService.update(new LambdaUpdateWrapper<WmsEntryBase>()
                .set(WmsEntryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(WmsEntryBase::getFlowState, BizCommonCheckUtils.stableApprovalStatus(base.getInstanceId()))
                .eq(WmsEntryBase::getEntryId, entryId)
                .eq(WmsEntryBase::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue()));
        if (!completed) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_STATUS_CHANGED, base.getBillCode());
        }
        if (products.stream().allMatch(p -> Objects.isNull(p.getNeedFreezeNum())
                || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) <= 0)) {
            entryBaseService.update(new LambdaUpdateWrapper<WmsEntryBase>()
                    .set(WmsEntryBase::getSaleOrderId, null)
                    .set(WmsEntryBase::getSaleOrderCode, null)
                    .set(WmsEntryBase::getSaleOrderCreateBy, null)
                    .set(WmsEntryBase::getSaleOrderCreateName, null)
                    .eq(WmsEntryBase::getEntryId, entryId));
        }
        //库存处理 构建入库通知单
        Locale locale = UserLocaleContextHolder.getLocale();
        BizArrivalWarnBase arrivalWarnBase = new BizArrivalWarnBase();
        if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            PcsBizEventResult result = purchaseBusiness(base, oldProducts, products, arrivalWarnBase, locale);
            if (result == null || !result.isResult()) {
                log.error("completePurchaseEntryAfterConfirm purchaseBusiness error entryId = {}", entryId);
                throw new ServiceException(result == null ? WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID
                        : result.errorCode());
            }
            // 采购入库单 完成：生成对应的进项发票（该采购订单已存在进项发票时跳过生成）
            SysParamSetting autoStartParamSetting = sysParamSettingMapper.getByParamKeyAndOrgId(
                    SysParamKeyEnum.PURCHASE_ENTRY_COMPLETED.getParamKey(), base.getOrgId());
            if (ObjectUtil.isNotNull(autoStartParamSetting) && Boolean.TRUE.equals(Boolean.valueOf(autoStartParamSetting.getParamValue()))) {
                fmsInputInvoiceService.generateInputInvoiceFromPurchase(base.getSourceBillId(), base.getEntryId(), BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), base.getBillCode());
            }
        } else if (Objects.isNull(base.getSourceBillId())) {
            log.info("no source order entry");
            if (Objects.equals(base.getEntryType(), WmsEntryTypeEnum.GIFT.getEntryType())) {
                RecordTimeUtil.start("entry split order");
                entryInferiorQualityHandle(base, oldProducts, locale);
                RecordTimeUtil.stop();
            }
        }
        // 生成入库通知单
        arrivalWarnBase.setStorageDate(base.getEntryDate());
        arrivalWarnBase.setWarehouseId(base.getWarehouseId());
        arrivalWarnBase.setWarehouseName(base.getWarehouseName());
        arrivalWarnBase.setEntryOrderId(base.getEntryId());
        arrivalWarnBase.setEntryOrderCode(base.getBillCode());
        arrivalWarnService.generateArrivalWarn(arrivalWarnBase, BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), base.getSourceForMsg());
        RecordTimeUtil.printAndClear();
    }

    /**
     * 规范历史空值并筛出本次实际入库的产品行。
     */
    private List<WmsEntryProduct> filterEntryProducts(List<WmsEntryProduct> oldProducts) {
        oldProducts.forEach(p -> {
            if (Objects.isNull(p.getArrivalCount())) {
                p.setArrivalCount(BigDecimal.ZERO);
            }
            if (Objects.isNull(p.getQualifiedNum()) || Objects.equals(p.getArrivalCount(), BigDecimal.ZERO)) {
                p.setQualifiedNum(BigDecimal.ZERO);
            }
        });
        return oldProducts.stream().filter(p -> Objects.nonNull(p.getWarehouseEntryCount())
                && p.getWarehouseEntryCount().compareTo(BigDecimal.ZERO) > 0).toList();
    }

    /**
     * 组装入库单 Saga 冻结上下文。
     */
    private EntrySagaContext entrySagaContext(WmsEntryBase base) {
        EntrySagaContext context = new EntrySagaContext();
        context.setEntryId(base.getEntryId());
        context.setBillCode(base.getBillCode());
        context.setTenantId(base.getTenantId());
        context.setOrgId(base.getOrgId());
        context.setEntryBillType(BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
        context.setSourceBillType(base.getSourceBillType());
        return context;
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
     * @param locale
     */
    private void entryInferiorQualityHandle(WmsEntryBase entryBase, List<WmsEntryProduct> products, Locale locale) {
        log.info("Substandard product disassembly data assembly entryBase = {}, products = {}",
                JSONObject.toJSONString(entryBase), JSONObject.toJSONString(products));
        // 触发次品拆单
        List<WmsEntryProduct> inferiorQualityProducts = products.stream().filter(p ->
                p.getArrivalCount().compareTo(p.getQualifiedNum()) > 0).toList();
        if (CollUtil.isNotEmpty(inferiorQualityProducts)) {
            WmsEntryBase newBase = buildNewBase(entryBase, WmsEntryTypeEnum.INFERIOR, locale);
            // 次品默认入组织次品仓；次品仓被停用等取不到时保持为空，由用户手工选择
            SysWarehouse defectiveWarehouse = warehouseService.getDefectiveWarehouse(entryBase.getOrgId());
            if (Objects.nonNull(defectiveWarehouse)) {
                newBase.setWarehouseId(defectiveWarehouse.getWarehouseId());
                newBase.setWarehouseName(defectiveWarehouse.getWarehouseName());
            }
            // 拆分行按父（本单）实收批次 FIFO 预填外部批次维度，父实收按父产品行分组
            Map<Long, List<WmsEntryReceiptBatchRespVo>> parentBatches = queryParentReceiptBatches(entryBase);
            markSplit(newBase, entryBase, WmsEntrySplitReasonEnum.QUALITY_DEFECTIVE);
            WmsEntryBaseUpsertVo upsertVo = new WmsEntryBaseUpsertVo();
            newBase.setInspectionStatus(WmsInspectionStatusEnum.VERIFIED.getValue());
            upsertVo.setWmsEntryBase(newBase);
            upsertVo.setProducts(CollUtil.trans(inferiorQualityProducts, p -> {
                WmsEntryProduct product = new WmsEntryProduct();
                BeanUtil.copyProperties(p, product);
                product.setSourceEntryProductId(p.getId());
                BigDecimal inferiorQualityCount = p.getArrivalCount().subtract(p.getQualifiedNum());
                product.setArrivalCount(inferiorQualityCount);
                product.setWarehouseEntryCount(inferiorQualityCount);
                product.setQualifiedNum(BigDecimal.ZERO);

                product.setFreightSpaceList(buildSplitPositions(
                        parentBatches.getOrDefault(p.getId(), List.of()), inferiorQualityCount));
                product.setInspectionResult(WmsInspectionResultEnum.UN_QUALIFIED.getValue());
                product.setEntryUnitPrice(BigDecimal.ZERO);
                product.setEntryCost(BigDecimal.ZERO);
                product.setOutboundUnitPrice(BigDecimal.ZERO);
                product.setOutboundCost(BigDecimal.ZERO);
                product.setCostUnitPrice(null);
                product.setCostValue(null);
                product.setNeedFreezeNum(BigDecimal.ZERO);
                // 明细行仓库同步为次品仓，与主表保持一致
                if (Objects.nonNull(defectiveWarehouse)) {
                    product.setWarehouseId(defectiveWarehouse.getWarehouseId());
                    product.setWarehouseName(defectiveWarehouse.getWarehouseName());
                }
                return product;
            }).stream().toList());
            entryBaseService.add(upsertVo, BizOrderSourceEnum.GENERATE.getValue());
        }
    }

    /**
     * 赠品入库。
     *
     * <p>赠品拆分单与普通入库一致由 WMS 收货时新建系统批次（TX-097 继承契约已下线），
     * 拆单时仅按父实收批次 FIFO 预填外部批次/效期维度；仓库仍保持为空，
     * 由用户补选赠品仓后提交。</p>
     *
     * @param entryBase   入库单基础信息
     * @param oldProducts 入库单产品
     * @param locale
     */
    private void entryGiftHandle(WmsEntryBase entryBase, List<WmsEntryProduct> oldProducts, Locale locale) {
        log.info("Free gift disassembly data assembly");
        List<WmsEntryProduct> giftProducts = oldProducts.stream().filter(p ->
                p.getQualifiedNum().compareTo(p.getWarehouseEntryCount()) > 0).toList();
        if (CollUtil.isNotEmpty(giftProducts)) {
            WmsEntryBase newBase = buildNewBase(entryBase, WmsEntryTypeEnum.GIFT, locale);
            // 拆分行按父（本单）实收批次 FIFO 预填外部批次维度，父实收按父产品行分组
            Map<Long, List<WmsEntryReceiptBatchRespVo>> parentBatches = queryParentReceiptBatches(entryBase);
            markSplit(newBase, entryBase, WmsEntrySplitReasonEnum.QUALITY_GIFT);
            WmsEntryBaseUpsertVo upsertVo = new WmsEntryBaseUpsertVo();
            upsertVo.setWmsEntryBase(newBase);
            upsertVo.setProducts(CollUtil.trans(giftProducts, p -> {
                WmsEntryProduct product = new WmsEntryProduct();
                BeanUtil.copyProperties(p, product);
                product.setSourceEntryProductId(p.getId());
                BigDecimal giftCount = p.getQualifiedNum().subtract(p.getWarehouseEntryCount());
                product.setArrivalCount(giftCount);
                product.setUnEntryCount(BigDecimal.ZERO);
                product.setWarehouseEntryCount(giftCount);
                product.setQualifiedNum(giftCount);
                product.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
                product.setFreightSpaceList(buildSplitPositions(
                        parentBatches.getOrDefault(p.getId(), List.of()), giftCount));
                product.setOutboundCost(BigDecimal.ZERO);
                product.setOutboundUnitPrice(BigDecimal.ZERO);
                product.setEntryUnitPrice(BigDecimal.ZERO);
                product.setEntryCost(BigDecimal.ZERO);
                product.setCostUnitPrice(null);
                product.setCostValue(null);
                product.setNeedFreezeNum(BigDecimal.ZERO);
                return product;
            }).stream().toList());
            entryBaseService.add(upsertVo, BizOrderSourceEnum.GENERATE.getValue());

        }
    }

    /**
     * 查询父入库单（本单）的全部实收批次并按父产品行分组，供拆分行 FIFO 继承
     *
     * @param parent 父入库单（发生质检拆单的源单）
     * @return 父产品行 id -> 实收批次列表
     */
    private Map<Long, List<WmsEntryReceiptBatchRespVo>> queryParentReceiptBatches(WmsEntryBase parent) {
        List<WmsEntryReceiptBatchRespVo> receipts = entryInheritBatchService.queryParentReceiptBatches(
                parent.getOrgId(), BizSourceBillTypeEnum.ENTRY_SHEET.getValue(),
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
    private List<WmsEntryPositionSel> buildSplitPositions(List<WmsEntryReceiptBatchRespVo> batches,
                                                          BigDecimal qty) {
        List<WmsEntryPositionSel> positions = new ArrayList<>();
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
            WmsEntryPositionSel position = new WmsEntryPositionSel();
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
    private WmsEntryBase buildNewBase(WmsEntryBase base,
                                      WmsEntryTypeEnum entryTypeEnum, Locale locale) {
        WmsEntryBase newBase = new WmsEntryBase();
        BeanUtil.copyProperties(base, newBase);
        newBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        newBase.setBillCode(null);
        newBase.setInstanceId(null);
        // 预生成拆单新单据 ID：拆单产品行与关联表需在落库前引用新单主键建立关联
        newBase.setEntryId(IdWorker.getId());
        newBase.setRemarks(null);
        newBase.setBillCode(null);
        newBase.setBillDate(new Date());

        newBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        newBase.setPreparedName(null);
        newBase.setCreateBy(CommonConstants.SYSTEM_BY);

        newBase.setWarehouseName(null);
        newBase.setWarehouseId(null);
        newBase.setEntryType(entryTypeEnum.getEntryType());
        if (Objects.equals(entryTypeEnum.getEntryType(), WmsEntryTypeEnum.NORM.getEntryType())) {
            newBase.setEntryDate(null);
            newBase.setInspectionStatus(WmsInspectionStatusEnum.EMPTY.getValue());
        }
        return newBase;
    }

    private void markSplit(WmsEntryBase target, WmsEntryBase source, WmsEntrySplitReasonEnum reason) {
        target.setSourceEntryId(source.getEntryId());
        target.setSplitReason(reason.name());
    }

    private void updateSystemBatchNo(Map<Long, String> systemBatchNos) {
        if (MapUtil.isEmpty(systemBatchNos)) {
            return;
        }
        List<WmsEntryProduct> updates = systemBatchNos.entrySet().stream().map(item -> {
            WmsEntryProduct product = new WmsEntryProduct();
            product.setId(item.getKey());
            product.setSystemBatchNo(item.getValue());
            return product;
        }).toList();
        entryProductService.updateSystemBatchNo(updates);
    }

}
