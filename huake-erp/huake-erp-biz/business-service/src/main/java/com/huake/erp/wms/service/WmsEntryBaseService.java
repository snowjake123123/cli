package com.huake.erp.wms.service;

import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.dao.BizPurchaseOrderProductMapper;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderTrade;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.BizFactoryInvoiceOrderService;
import com.huake.erp.business.service.BizPurchaseOrderTradeService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderProductRespVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderSaleFollowerRespVo;
import com.huake.erp.business.vo.resp.BizSaleFollowerRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.BizOrderPreAuthorizeService;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizOrderOperationBatchAuthorizeVo;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.follower.service.FollowerOrderService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.model.system.enums.DocCategoryAuthTypeEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.product.entity.PdInfoInventory;
import com.huake.erp.product.service.PdInfoInventoryService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.req.ProductPageSelVo;
import com.huake.erp.product.vo.resp.ProductSkuListResp;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaInstanceStatusEnum;
import com.huake.erp.saga.enums.SagaStepPhaseEnum;
import com.huake.erp.saga.enums.SagaStepStatusEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.DocCategoryAuthorizeService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.SysWarehouseI18nConvertService;
import com.huake.erp.system.service.SysWarehousePositionService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.dao.WmsEntryBaseMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryPositionSel;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.enums.WmsInspectionResultEnum;
import com.huake.erp.wms.enums.WmsInspectionStatusEnum;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import com.huake.erp.wms.service.inv.WmsActualReceiptPositionAssembler;
import com.huake.erp.wms.util.WmsBatchDimensionValidator;
import com.huake.erp.wms.util.WmsInboundBatchDisplayUtil;
import com.huake.erp.wms.vo.req.WmsActualReceiptPositionQueryReqVo;
import com.huake.erp.wms.vo.req.WmsActualReceiptProductLineReqVo;
import com.huake.erp.wms.vo.req.WmsEntryBaseReqVo;
import com.huake.erp.wms.vo.req.WmsEntryBaseUpsertVo;
import com.huake.erp.wms.vo.req.WmsEntryManagementSwitchReqVo;
import com.huake.erp.wms.vo.req.WmsEntryPageReqVo;
import com.huake.erp.wms.vo.req.WmsInQualityInspectionGenerateVo;
import com.huake.erp.wms.vo.req.WmsInspectionEntryVo;
import com.huake.erp.wms.vo.req.WmsOrderProductSelVo;
import com.huake.erp.wms.vo.req.WmsTransferOrderVo;
import com.huake.erp.wms.vo.resp.WmsActualReceiptPositionRespVo;
import com.huake.erp.wms.vo.resp.WmsEntryManagementSwitchRespVo;
import com.huake.erp.wms.vo.resp.WmsEntryProductRespVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryBaseVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryFollowerRespVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryInfoVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryPageRespVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryPageVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryPrintVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.time.DateUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 入库单业务层
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.ENTRY_SHEET, dataCode = "entry")
@FileObjTypeData(objType = {FileObjTypeEnum.WSM_ENTRY})
public class WmsEntryBaseService extends ServiceImpl<WmsEntryBaseMapper, WmsEntryBase>
        implements IBizPrintService, IFileObjService {
    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsEntryBaseMapper entryBaseMapper;
    @Resource
    private WmsEntryProductService entryProductService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SagaCoordinatorService sagaCoordinatorService;
    @Resource
    private SagaStepService sagaStepService;
    @Resource
    private BizPurchaseOrderBaseMapper purchaseOrderBaseMapper;
    @Resource
    private BizPurchaseOrderProductMapper purchaseOrderProductMapper;
    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;
    @Resource
    private BizPurchaseOrderTradeService purchaseOrderTradeService;
    @Resource
    private WmsInQualityInspectionService inQualityInspectionService;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private WmsTakeStockBillService takeStockBillService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private WmsBatchSwitchService wmsBatchSwitchService;
    @Resource
    private WmsAutoEntryService wmsAutoEntryService;
    @Resource
    private PdInfoInventoryService pdInfoInventoryService;
    @Resource
    private WmsSettlementBaseService settlementBaseService;
    @Resource
    private SysWarehousePositionService warehousePositionService;
    @Resource
    private BizFactoryInvoiceOrderService factoryInvoiceOrderService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsInvoiceService invoiceService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private SysWarehouseI18nConvertService sysWarehouseI18nConvertService;
    @Resource
    private BizOrderPreAuthorizeService preAuthorizeService;
    @Resource
    private DocCategoryAuthorizeService categoryAuthorizeService;
    @Resource
    private FollowerOrderService followerOrderService;
    @Resource
    private WmsActualReceiptPositionAssembler wmsActualReceiptPositionAssembler;

    private static void fillBaseInfo(WmsEntryPrintVo.PrintBaseInfo printBaseInfo,
                                     WmsEntryBaseVo baseVo,
                                     WmsEntryPrintVo printResp) {
        printBaseInfo.setBillCode(baseVo.getBillCode());
        printBaseInfo.setPreparedName(baseVo.getPreparedName());
        printBaseInfo.setBillDate(baseVo.getBillDate());
        printBaseInfo.setSourceBillCode(baseVo.getSourceBillCode());
        printBaseInfo.setSaleOrderCode(baseVo.getSaleOrderCode());
        printResp.setBaseInfo(printBaseInfo);
    }

    @NotNull
    private static WmsEntryProductRespVo buildPd(ProductSkuListResp p,
                                                 Map<Long, BizPurchaseOrderProductRespVo> purchaseOrderProductMap) {
        WmsEntryProductRespVo product = new WmsEntryProductRespVo();
        BeanUtil.copyProperties(p, product);
        product.setUnEntryCount(BigDecimal.ZERO);
        product.setIsRelateSourceOrder(Boolean.FALSE);
        product.setMeterUnitName(p.getMeterUnitName());
        product.setCategoryName(p.getCategoryCnName());
        product.setEntryUnitPrice(BigDecimal.ZERO);
        product.setEntryCost(BigDecimal.ZERO);
        product.setOutboundUnitPrice(p.getUnitPrice());
        if (MapUtil.isNotEmpty(purchaseOrderProductMap) && purchaseOrderProductMap.containsKey(p.getSkuPdId())) {
            BizPurchaseOrderProductRespVo bizPurchaseOrderProduct = purchaseOrderProductMap.get(p.getSkuPdId());
            if (Objects.nonNull(bizPurchaseOrderProduct)) {
                product.setIsRelateSourceOrder(Boolean.TRUE);
                product.setOrderNum(bizPurchaseOrderProduct.getTotalNum());
                product.setPackageSnapshotId(bizPurchaseOrderProduct.getPackageSnapshotId());
                product.setPackageModes(bizPurchaseOrderProduct.getPackageModes());
                product.setPackageCount(bizPurchaseOrderProduct.getPackageCount());
                product.setPackageUnit(bizPurchaseOrderProduct.getPackageUnit());
                product.setPdPackageId(bizPurchaseOrderProduct.getPdPackageId());
            }
        }
        return product;
    }

    private void calPurchaseAndProductionUnitPrice(List<WmsEntryProduct> products, Long sourceBillId) {
        // 根据sourceBillId查询采购订单下已入库的产品列表
        List<WmsEntryProduct> alreadyEntryProducts = entryProductService.listAlreadyEntryProductsBySourceBillId(sourceBillId);
        Map<Long, BigDecimal> alreadyEntryCostMap = new HashMap<>(alreadyEntryProducts.size());
        if (CollUtil.isNotEmpty(alreadyEntryProducts)) {
            // 已入库产品成本合计
            alreadyEntryCostMap = alreadyEntryProducts.stream().collect(Collectors
                    .toMap(WmsEntryProduct::getSkuPdId, WmsEntryProduct::getEntryCost, AmountUtil::add));
        }
        // 根据sourceBillId查询采购订单产品信息
        List<BizPurchaseOrderProductRespVo> purchaseOrderProducts = purchaseOrderProductMapper.findProductByOrderId(sourceBillId);
        log.info("直发入库计算成本单价 calPurchaseAndProductionUnitPrice：purchaseOrderProducts:{}", purchaseOrderProducts);
        // 同一skuPdId可能存在多行采购明细，采购成本金额按sku累加
        Map<Long, BigDecimal> purchaseOrderProductMap = purchaseOrderProducts.stream()
                .filter(v -> Objects.nonNull(v.getSkuPdId()))
                .collect(Collectors.toMap(BizPurchaseOrderProductRespVo::getSkuPdId,
                        v -> Objects.requireNonNullElse(v.getBaseCurrencyProductAmount(), BigDecimal.ZERO), AmountUtil::add));
        for (WmsEntryProduct p : products) {
            if (NumberUtil.equals(p.getWarehouseEntryCount(), BigDecimal.ZERO)) {
                p.setEntryCost(BigDecimal.ZERO);
                p.setCostValue(BigDecimal.ZERO);
                p.setCostUnitPrice(BigDecimal.ZERO);
                p.setEntryUnitPrice(BigDecimal.ZERO);
                continue;
            }
            BigDecimal alreadyEntryCost = alreadyEntryCostMap.getOrDefault(p.getSkuPdId(), BigDecimal.ZERO);
            BigDecimal purchaseOrderProductAmount = purchaseOrderProductMap.getOrDefault(p.getSkuPdId(), BigDecimal.ZERO);
            if (Objects.isNull(purchaseOrderProductAmount)) {
                throw new ServiceException(WmsErrorCode.E44326);
            }
            //剩余采购成本
            BigDecimal remainingPurchaseCost = AmountUtil.subtract(purchaseOrderProductAmount, alreadyEntryCost);
            //如果剩余采购成本小于等于零，则设置入库成本、成本货值、成本单价、入库单价为零
            if (NumberUtil.isLessOrEqual(remainingPurchaseCost, BigDecimal.ZERO)) {
                p.setEntryCost(BigDecimal.ZERO);
                p.setCostValue(BigDecimal.ZERO);
                p.setCostUnitPrice(BigDecimal.ZERO);
                p.setEntryUnitPrice(BigDecimal.ZERO);
                continue;
            }
            //计算超量和刚好已入库产品成本单价、成本货值、入库单价、入库成本
            if (p.getWarehouseEntryCount().compareTo(p.getUnEntryCount()) >= 0) {
                //成本货值=入库成本=剩余采购成本
                BigDecimal formatCost = settingAmountFormat(remainingPurchaseCost);
                p.setEntryCost(formatCost);
                p.setCostValue(formatCost);
                //入库单价=剩余采购成本/入库数量
                BigDecimal entryUnitPrice =
                        remainingPurchaseCost.divide(p.getWarehouseEntryCount(), NumberConstants.SEVEN, RoundingMode.DOWN);
                BigDecimal formatUnitPrice = settingAmountFormat(entryUnitPrice);
                p.setCostUnitPrice(formatUnitPrice);
                p.setEntryUnitPrice(formatUnitPrice);
            } else {
                //部分入库 剩余采购成本/待入库数量=入库单价
                BigDecimal entryUnitPrice = AmountUtil.divideSevenPlaces(remainingPurchaseCost, p.getUnEntryCount());
                BigDecimal unitPrice = settingAmountFormat(entryUnitPrice);
                p.setCostUnitPrice(unitPrice);
                p.setEntryUnitPrice(unitPrice);
                //成本货值=入库成本=入库单价*入库数量
                BigDecimal cost = AmountUtil.multiplySevenPlaces(entryUnitPrice, p.getWarehouseEntryCount());
                BigDecimal formatCost = settingAmountFormat(cost);
                p.setEntryCost(formatCost);
                p.setCostValue(formatCost);
            }
        }

    }

    private static void setQueryParam(WmsEntryBaseReqVo reqVo) {
        if (Objects.nonNull(reqVo.getCreateTimeStart())) {
            reqVo.setCreateTimeStart(DateUtil.beginOfDay(reqVo.getCreateTimeStart()));
        }
        if (Objects.nonNull(reqVo.getCreateTimeEnd())) {
            reqVo.setCreateTimeEnd(DateUtil.endOfDay(reqVo.getCreateTimeEnd()));
        }
        if (CollUtil.isNotEmpty(reqVo.getFactoryDirectList()) && reqVo.getFactoryDirectList().size() == 1) {
            if (reqVo.getFactoryDirectList().contains(NumberConstants.ZERO)) {
                reqVo.setIsFactoryDirect(Boolean.FALSE);
            } else if (reqVo.getFactoryDirectList().contains(NumberConstants.ONE)) {
                reqVo.setIsFactoryDirect(Boolean.TRUE);
            }
        }
    }

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        WmsEntryBase orderBase = baseMapper.selectById(orderId);
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(orderBase.getBillCode());
        return vo;
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        WmsEntryInfoVo infoVo = getInfo(orderId).getData();
        if (infoVo == null) {
            return null;
        }
        WmsEntryPrintVo printResp = new WmsEntryPrintVo();
        printResp.setFormId(orderId);
        WmsEntryBaseVo wmsEntryBase = infoVo.getWmsEntryBase();
        WmsEntryPrintVo.PrintBaseInfo printBaseInfo = new WmsEntryPrintVo.PrintBaseInfo();
        fillBaseInfo(printBaseInfo, wmsEntryBase, printResp);
        List<WmsEntryProductRespVo> products = infoVo.getProducts();
        List<WmsEntryPrintVo.PrintProductInfo> printProductInfos = new ArrayList<>();
        for (WmsEntryProductRespVo product : products) {
            WmsEntryPrintVo.PrintProductInfo printProductInfo = new WmsEntryPrintVo.PrintProductInfo();
            fillProductInfo(product, printProductInfo, wmsEntryBase);
            printProductInfos.add(printProductInfo);
        }
        printResp.setProducts(printProductInfos);
        //修改装箱单打印状态及打印次数
        WmsEntryBase base = baseMapper.selectById(orderId);
        printResp.setPrintOrgId(wmsEntryBase.getOrgId());
        printResp.setPrintUserId(base.getCreateBy());
        printResp.setOrderFlowStatus(wmsEntryBase.getFlowState());
        printResp.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(wmsEntryBase.getInstanceId()));
        return printResp;
    }

    /**
     * 选单
     *
     * @return 选单列表
     */

    private void fillProductInfo(WmsEntryProductRespVo product,
                                 WmsEntryPrintVo.PrintProductInfo printProductInfo,
                                 WmsEntryBaseVo baseVo) {
        printProductInfo.setPdCode(product.getPdCode());
        printProductInfo.setSkuPdCode(product.getSkuPdCode());
        printProductInfo.setPdCnName(product.getPdCnName());
        printProductInfo.setPdCnModel(product.getPdCnModel());
        printProductInfo.setWarehouseName(baseVo.getWarehouseName());
        printProductInfo.setWarehouseEntryCount(Objects.isNull(product.getWarehouseEntryCount())
                ? null : product.getWarehouseEntryCount().stripTrailingZeros().toPlainString());
        printProductInfo.setEntryUnitPrice(product.getEntryUnitPrice());
        printProductInfo.setPackageCount(product.getPackageCount());
        printProductInfo.setPackageUnit(product.getPackageUnit());
        printProductInfo.setPackageModes(product.getPackageModes());
        if (Objects.nonNull(product.getWarehouseEntryCount())
                && product.getWarehouseEntryCount().compareTo(BigDecimal.ZERO) > 0
                && Objects.nonNull(product.getPackageCount())) {
            BigDecimal packageNum = product.getWarehouseEntryCount();
            if (product.getPackageCount().compareTo(BigDecimal.ZERO) != 0) {
                packageNum = product.getWarehouseEntryCount()
                        .divide(product.getPackageCount(), 0, RoundingMode.UP);
            }
            printProductInfo.setPackageNum(packageNum.intValue());
        }
    }

    /**
     * 查询入库仓位、批次和效期开关及产品保质期。
     *
     * @param reqVo 可选的仓库和 SPU 产品查询条件
     * @return 当前实时管理开关和产品保质期，未提供对应查询条件的字段返回空
     * @throws ServiceException 已提供的仓库不存在、仓库已禁用或产品不存在时抛出
     */
    public WmsEntryManagementSwitchRespVo getManagementSwitches(WmsEntryManagementSwitchReqVo reqVo) {
        // 1. 批次开关只与当前组织有关，始终返回实时值
        WmsEntryManagementSwitchRespVo response = new WmsEntryManagementSwitchRespVo();
        response.setBatchEnabled(wmsBatchSwitchService.enabled());

        // 2. 已选择仓库时才查询仓位管理开关
        if (JHLongUtil.isNotNullOrZero(reqVo.getWarehouseId())) {
            SysWarehouse warehouse = warehouseService.getById(reqVo.getWarehouseId());
            if (Objects.isNull(warehouse) || Objects.equals(EnableDisableEnum.DISABLE.getValue(),
                    warehouse.getWarehouseStatus())) {
                throw new ServiceException(WmsErrorCode.WAREHOUSE_DELETED_ERROR);
            }
            response.setPositionManagementEnabled(Objects.equals(EnableDisableEnum.ENABLE.getValue(),
                    warehouse.getPositionManagement()));
        }

        // 3. 已选择产品时才查询效期管理开关和保质期
        if (JHLongUtil.isNotNullOrZero(reqVo.getPdId())) {
            if (Objects.isNull(pdInfoSpuService.getById(reqVo.getPdId()))) {
                throw new ServiceException(ProductErrorCode.BASE_NOT_EXIST);
            }
            PdInfoInventory inventory = pdInfoInventoryService.getInventoryByPdId(reqVo.getPdId());
            response.setExpiryEnabled(Objects.nonNull(inventory)
                    && Objects.equals(NumberConstants.ONE, inventory.getExpiryEnabled()));
            if (Objects.nonNull(inventory)) {
                response.setSellByDate(inventory.getSellByDate());
                response.setSellDateUnit(inventory.getSellDateUnit());
            }
        }
        return response;
    }

    public BizSaleFollowerRespVo saleFollower(Long entryId) {
        WmsEntryBase byId = getById(entryId);
        if (Objects.isNull(byId)) {
            throw new ServiceException(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        if (Objects.isNull(byId.getSourceBillId())) {
            return new BizSaleFollowerRespVo();
        }
        BizPurchaseOrderBase bizPurchaseOrderBase = purchaseOrderBaseMapper.selectById(byId.getSourceBillId());
        if (Objects.isNull(bizPurchaseOrderBase)) {
            return new BizSaleFollowerRespVo();
        }
        Map<Integer, List<Long>> saleOrderMap = new HashMap<>(1);

        saleOrderMap.put(bizPurchaseOrderBase.getSaleOrderType(),
                CollUtil.toList(bizPurchaseOrderBase.getSaleOrderId()));
        return followerOrderService.getSaleFollower(saleOrderMap,
                BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue()).get(bizPurchaseOrderBase.getSaleOrderId());
    }

    /**
     * 选单
     *
     * @return 选单列表
     */
    public List<BizPurchaseOrderSaleFollowerRespVo> selectOrder(Long supplierId) {
        log.info("entryOrder query the purchase order with supplierId, supplierId:{}", supplierId);
        List<BizPurchaseOrderBase> purchaseOrderBases = purchaseOrderBaseMapper.selectList(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                .in(BizPurchaseOrderBase::getFlowState, CollUtil.newArrayList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode()))
                .and(p -> p.isNull(BizPurchaseOrderBase::getMasterOrderId)
                        .or()
                        .eq(BizPurchaseOrderBase::getMasterOrderId, NumberConstants.LONG_ZERO))
                .eq(BizPurchaseOrderBase::getSupplierId, supplierId)
                .eq(BizPurchaseOrderBase::getSubBill, Boolean.FALSE)
                .eq(BizPurchaseOrderBase::getOrgId, SecurityUtil.getUser().getOrgId())
                .orderByDesc(BizPurchaseOrderBase::getCreateTime));
        List<BizPurchaseOrderSaleFollowerRespVo> respVos = BeanUtil.copyToList(purchaseOrderBases, BizPurchaseOrderSaleFollowerRespVo.class);
        Map<Integer, List<Long>> saleOrderMap = purchaseOrderBases.stream()
                .filter(r -> Objects.nonNull(r.getSaleOrderId()) && Objects.nonNull(r.getSaleOrderType()))
                .collect(Collectors.groupingBy(
                        BizPurchaseOrderBase::getSaleOrderType,
                        Collectors.mapping(BizPurchaseOrderBase::getSaleOrderId, Collectors.toList())
                ));
        Map<Long, BizSaleFollowerRespVo> orderTypeConfigMap = followerOrderService.getSaleFollower(saleOrderMap, BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
        respVos.forEach(r -> {
            BizSaleFollowerRespVo saleFollower = orderTypeConfigMap.getOrDefault(r.getSaleOrderId(), new BizSaleFollowerRespVo());
            if (Objects.nonNull(saleFollower)) {
                r.setSaleFollowerId(saleFollower.getFollowerId());
                r.setSaleFollowerName(saleFollower.getFollowerName());
            }
        });
        return respVos;
    }


    /**
     * 选产品
     *
     * @param selVo 入库单选产品查询入参
     * @return 选产品
     */
    public Page<WmsEntryProductRespVo> selectPd(WmsOrderProductSelVo selVo) {
        log.info("entryOrder query the product, selVo:{}", selVo);
        //调取产品档案供货商所有产品
        ProductPageSelVo productPageSelVo = new ProductPageSelVo();
        productPageSelVo.setMainSupplierId(selVo.getSupplierId());
        BeanUtil.copyProperties(selVo, productPageSelVo);

        Map<Long, BizPurchaseOrderProductRespVo> purchaseOrderProductMap = MapUtil.newHashMap();
        if (Objects.nonNull(selVo.getSourceOrderId())) {
            //获取采购订单产品
            List<BizPurchaseOrderProductRespVo> productByOrderId =
                    purchaseOrderProductMapper.findProductByOrderId(selVo.getSourceOrderId());
            if (CollUtil.isNotEmpty(productByOrderId)) {
                purchaseOrderProductMap.putAll(productByOrderId.stream()
                        .collect(Collectors.toMap(BizPurchaseOrderProductRespVo::getSkuPdId,
                                Function.identity(), (p1, p2) -> p1)));
            }
        }
        productPageSelVo.setIsCategoryAuth(false);
        Page<ProductSkuListResp> pds = pdInfoSpuService.findPdSkuPage(productPageSelVo);
        Page<WmsEntryProductRespVo> productPage = new Page<>(selVo.getPageNum(), selVo.getPageSize());
        if (CollUtil.isEmpty(pds.getRecords())) {
            return productPage;
        }
        BeanUtil.copyProperties(pds, productPage);
        List<WmsEntryProductRespVo> entryProducts = CollUtil.trans(pds.getRecords(),
                p -> buildPd(p, purchaseOrderProductMap)).stream().toList();
        pdInfoSpuService.setCategoryName(entryProducts.stream().map(WmsEntryProductRespVo::getPdId).toList(),
                entryProducts,
                SecurityUtil.getUser().isOrgGeneralManager(),
                categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY),
                WmsEntryProductRespVo::getPdId,
                "categoryName");
        productPage.setRecords(entryProducts);
        return productPage;
    }

    /**
     * 送检
     *
     * @param upsertVo rucan
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsEntryBase.class, ids = "#upsertVo.wmsEntryBase.entryId", statusColumn = "bill_status")
    public BaseResult<Object> sendInspection(WmsEntryBaseUpsertVo upsertVo) {
        log.info("entryOrder sendInspection, upsertVo:{}", upsertVo);
        List<WmsEntryProduct> products = upsertVo.getProducts();
        WmsEntryBase newBase = upsertVo.getWmsEntryBase();
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        Locale locale = UserLocaleContextHolder.getLocale();
        if (newBase.getEntryId() == null || newBase.getEntryId() == 0) {
            newBase.setInspectionStatus(WmsInspectionStatusEnum.SUBMITTED_INSPECTION.getValue());
            newBase.setCreateBy(user.getUserId());
            newBase.setEntryId(IdWorker.getId());
            BaseResult<Object> addResult = add(upsertVo, BizOrderSourceEnum.CREATE.getValue());
            if (!addResult.isSuccess()) {
                return addResult;
            }

        } else {
            WmsEntryBase oldBase = getById(newBase.getEntryId());
            // 生成入库检验单
            BaseResult<Object> result = checkInspection(oldBase, upsertVo.getProducts(), newBase);
            if (!result.isSuccess()) {
                return result;
            }
            Integer dbInspectionStatus = oldBase.getInspectionStatus();
            BeanUtil.copyProperties(newBase, oldBase);
            if (products.stream()
                    .allMatch(p -> Objects.isNull(p.getNeedFreezeNum())
                            || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) <= 0)) {
                oldBase.setSaleOrderId(null);
                oldBase.setSaleOrderCode(null);
                oldBase.setSaleOrderCreateBy(null);
                oldBase.setSaleOrderCreateName(null);
            }
            oldBase.setInspectionStatus(WmsInspectionStatusEnum.SUBMITTED_INSPECTION.getValue());
            // 检验状态变化时回滚本次操作，避免覆盖新状态或重复生成检验单
            if (!update(oldBase, new LambdaUpdateWrapper<WmsEntryBase>()
                    .eq(WmsEntryBase::getEntryId, oldBase.getEntryId())
                    .eq(dbInspectionStatus != null, WmsEntryBase::getInspectionStatus, dbInspectionStatus)
                    .isNull(dbInspectionStatus == null, WmsEntryBase::getInspectionStatus))) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
            entryProductService.editProducts(products, oldBase.getEntryId());
        }
        //全部免檢則直接为已检验已合格,无需生成检验单
        Set<Long> pdIds = products.stream().map(WmsEntryProduct::getPdId).collect(Collectors.toSet());
        List<PdInfoInventory> inventoryByPdIds = pdInfoInventoryService
                .getInventoryByPdIds(CollUtil.newArrayList(pdIds));
        if ((CollUtil.isEmpty(inventoryByPdIds) || inventoryByPdIds.size() != pdIds.size())) {
            throw new ServiceException(ProductErrorCode.E59307);
        }
        if (inventoryByPdIds.stream().allMatch(p -> Objects.equals(p.getInWarehouseType(),
                WmsInspectionTypeEnum.FREE_INSPECTION.getValue()))) {
            List<WmsInspectionEntryVo> entryVos = CollUtil.trans(products, p -> {
                WmsInspectionEntryVo entryVo = new WmsInspectionEntryVo();
                entryVo.setPdId(p.getPdId());
                entryVo.setSkuPdId(p.getSkuPdId());
                entryVo.setQualifiedNum(p.getArrivalCount());
                entryVo.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
                return entryVo;
            }).stream().collect(Collectors.toList());
            // 回填入库单数据
            wmsAutoEntryService.inspectionEntry(newBase.getEntryId(), entryVos);
            return BaseResult.ofSuccess(i18nConverter.convertConstant(WmsErrorCode.IN_QUALITY_INSPECTION_ALL_FREE_PRODUCTS.getCode(), locale));
        }
        WmsEntryBase entryBase = getById(newBase.getEntryId());
        WmsInQualityInspectionGenerateVo generateVo = new WmsInQualityInspectionGenerateVo();
        generateVo.setSourceBillId(entryBase.getEntryId());
        generateVo.setSourceBillCode(entryBase.getBillCode());
        generateVo.setEntrySourceType(entryBase.getSourceBillType());
        generateVo.setSourceBillType(BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
        generateVo.setEntryType(entryBase.getEntryType());
        generateVo.setSourceBillUserName(entryBase.getPreparedName());
        generateVo.setSourceBillUserId(entryBase.getPreparedBy());
        inQualityInspectionService.generateInQualityInspection(generateVo);
        return BaseResult.ofSuccess(i18nConverter.convertConstant(WmsErrorCode.PLEASE_START_THE_QUALITY_INSPECTION.getCode(), locale));

    }

    private void checkFreezeStatus(WmsEntryBase f) {
        if (Boolean.TRUE.equals(f.getOrderFreezeStatus())) {
            throw new ServiceException(OrderCancelErrorCode.CANCEL_FREEZING);
        }
    }

    /**
     * 获取是否开启超量入库
     *
     * @return true开启false否
     */
    public BaseResult<Boolean> getExcessStorageParams() {
        String paramKey = SysParamKeyEnum.ALLOW_EXCESS_PUT_STORAGE.getParamKey();
        Long orgId = SecurityUtil.getUser().getOrgId();
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(paramKey, orgId);
        return BaseResult.ofSuccess(Boolean.valueOf(paramSetting.getParamValue()));
    }

    /**
     * 获取是否开启超量入库
     *
     * @return true开启false否
     */
    public Boolean getInQualityParams() {
        String paramKey = SysParamKeyEnum.IN_QUALITY_INSPECTION.getParamKey();
        Long orgId = SecurityUtil.getUser().getOrgId();
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(paramKey, orgId);
        return Boolean.valueOf(paramSetting.getParamValue());
    }

    /**
     * 查询源制单人
     *
     * @return 制单人
     */
    public BaseResult<Page<SysUserListVo>> getPrepared(WmsEntryBaseReqVo reqVo) {
        Page<SysUserListVo> preparedList = entryBaseMapper.getPrepared(reqVo,
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);
        preparedList.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(systemCreator);
            }
        });
        return BaseResult.ofSuccess(preparedList);
    }

    /**
     * 查询源制单人
     *
     * @param reqVo 查询参数
     * @return 制单人
     */
    public BaseResult<Page<SysUserListVo>> getSourceCreate(WmsEntryBaseReqVo reqVo) {
        setQueryParam(reqVo);
        Page<SysUserListVo> sysUserListVos = entryBaseMapper.getSourceCreate(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        if (CollUtil.isNotEmpty(sysUserListVos.getRecords())) {
            Locale locale = UserLocaleContextHolder.getLocale();
            String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);
            // 找到“空”元素并交换到首位
            for (int i = 0; i < sysUserListVos.getRecords().size(); i++) {
                if (CommonConstants.SYSTEM_BY.equals(sysUserListVos.getRecords().get(i).getUserId())) {
                    sysUserListVos.getRecords().get(i).setRealName(nullStr);
                    Collections.swap(sysUserListVos.getRecords(), 0, i);
                    break;
                }
            }
        }
        return BaseResult.ofSuccess(sysUserListVos);
    }

    /**
     * 跟单员列表
     *
     * @param reqVo 查询参数
     * @return 跟单员列表
     */
    public BaseResult<Page<com.huake.erp.user.entity.SysUser>> follower(WmsEntryBaseReqVo reqVo) {
        setQueryParam(reqVo);
        Page<com.huake.erp.user.entity.SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<com.huake.erp.user.entity.SysUser> users = entryBaseMapper.follower(reqVo, page);
        Locale locale = UserLocaleContextHolder.getLocale();
        users.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NumberConstants.LONG_ZERO)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(users);
    }

    public BaseResult<Page<SysUserListVo>> funnelCreator(WmsEntryBaseReqVo reqVo) {
        setQueryParam(reqVo);
        Page<SysUserListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<SysUserListVo> users = entryBaseMapper.funnelCreator(reqVo, page);
        Locale locale = UserLocaleContextHolder.getLocale();
        users.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(users);
    }

    /**
     * 查询入库单产品信息
     *
     * @param id 单据主键
     * @return 查询结果
     */
    public BaseResult<Page<WmsEntryProductRespVo>> getProductPage(Long id, PageVO pageVO) {
        WmsEntryBase base = getById(id);
        if (Objects.isNull(base)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        Page<WmsEntryProductRespVo> resultPage = entryProductService.getProductPage(id,
                new Page<>(pageVO.getPageNum(), pageVO.getPageSize()));
        List<WmsEntryProductRespVo> currentProducts = resultPage.getRecords();
        if (CollUtil.isNotEmpty(currentProducts)) {
            for (WmsEntryProductRespVo wmsEntryProductRespVo : currentProducts) {
                wmsEntryProductRespVo.setWarehouseId(base.getWarehouseId());
                wmsEntryProductRespVo.setWarehouseName(base.getWarehouseName());
            }
        }
        if (CollUtil.isNotEmpty(currentProducts)
                && Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            applyWmsActualPositions(base.getOrgId(), base.getEntryId(), base.getBillCode(),
                    base.getPreparedBy(), currentProducts);
        } else {
            entryProductService.fillPositions(currentProducts);
            Integer status = processOperation.getFlowStateMap(CollUtil.toList(id)).get(id);
            if (CollUtil.isNotEmpty(currentProducts) && (Objects.equals(PcsFlowStateEnum.NONE_COMMIT.getCode(), status)
                    || Objects.equals(PcsFlowStateEnum.REJECTED.getCode(), status))) {
                SysWarehouse warehouse = warehouseService.getById(base.getWarehouseId());
                if (Objects.nonNull(warehouse) && Objects.equals(warehouse.getWarehouseStatus(),
                        EnableDisableEnum.DISABLE.getValue())) {
                    positionFilter(currentProducts);
                }
            }
        }
        if (!wmsBatchSwitchService.enabled()) {
            currentProducts.forEach(product -> {
                product.setSystemBatchNo(null);
                product.setFreightSpaceList(
                        WmsInboundBatchDisplayUtil.mergeEntryPositions(product.getFreightSpaceList()));
            });
        }
        return BaseResult.ofSuccess(resultPage);
    }

    /**
     * 过滤被禁用仓位、获取主键集合
     *
     * @param productList 产品
     */
    private Set<Long> positionFilter(List<WmsEntryProductRespVo> productList) {
        // 筛除已禁用仓位
        //转化为一维列表
        List<WmsEntryPositionSel> freightSpaceList = productList.stream()
                .filter(p -> CollUtil.isNotEmpty(p.getFreightSpaceList()))
                .flatMap(p -> p.getFreightSpaceList().stream())
                .toList();
        // 如果没有选仓位就跳过
        if (CollUtil.isEmpty(freightSpaceList)) {
            return CollUtil.newHashSet();
        }
        //获取所有仓位id
        Set<Long> fIds = freightSpaceList.stream()
                .map(WmsEntryPositionSel::getPositionId)
                .filter(positionId -> Objects.nonNull(positionId) && positionId > 0)
                .collect(Collectors.toSet());

        // positionId=0 表示仓库未启用仓位管理，不参与真实仓位状态检查
        if (CollUtil.isEmpty(fIds)) {
            return CollUtil.newHashSet();
        }

        //查询仓位
        List<SysWarehousePosition> positions = warehousePositionService.listByIds(fIds);
        Set<Long> delIds = new HashSet<>();
        if (CollUtil.isEmpty(positions)) {
            productList.forEach(p -> {
                if (CollUtil.isNotEmpty(p.getFreightSpaceList())) {
                    p.setFreightSpaceList(new ArrayList<>());
                    delIds.addAll(new ArrayList<>(p.getFreightSpaceList().stream()
                            .map(WmsEntryPositionSel::getPositionSelId).toList()));
                }
            });
        }
        //过滤已禁用仓位
        positions = positions.stream()
                .filter(p -> Objects.equals(EnableDisableEnum.DISABLE.getValue(), p.getStatus()))
                .toList();
        if (CollUtil.isEmpty(positions)) {
            return CollUtil.newHashSet();
        }
        //获取已禁用仓位id
        fIds = positions.stream().map(SysWarehousePosition::getId).collect(Collectors.toSet());
        Set<Long> finalFIds = fIds;
        productList.forEach(p -> {
            List<WmsEntryPositionSel> freightSpaces = p.getFreightSpaceList();
            if (CollUtil.isEmpty(freightSpaces)) {
                return;
            }
            //删除已禁用仓位,保留启用仓位
            delIds.addAll(new ArrayList<>(freightSpaces.stream()
                    .filter(f -> CollUtil.contains(finalFIds, f.getPositionId()))
                    .map(WmsEntryPositionSel::getPositionSelId).toList()));
            p.setFreightSpaceList(freightSpaces.stream()
                    .filter(f -> !CollUtil.contains(delIds, f.getPositionSelId()))
                    .toList());
        });
        return delIds;
    }

    /**
     * 已完成入库单以 WMS 实际入库落位为事实来源，按仓位、系统批次、外部批次汇总后替换产品行的本地落位。
     *
     * <p>超量入库拆分的合成行实收一并查询并归并回产品行，避免仓位数量缺少超量部分。</p>
     */
    private void applyWmsActualPositions(Long orgId, Long entryId, String billCode, Long preparedBy,
                                         List<? extends WmsEntryProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 查询行只传产品行本身：超量拆分冻结合成行由 queryNetPositionsWithFrozenOverLines 内部统一补入，
        // 调用方预补会使合成行查询两次、超量部分在仓位数量中翻倍多计
        WmsActualReceiptPositionQueryReqVo command = WmsActualReceiptPositionQueryReqVo.of(orgId,
                BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), entryId, billCode, preparedBy,
                products.stream().map(product -> WmsActualReceiptProductLineReqVo.of(product.getId(),
                        product.getPdId(), product.getSkuPdId())).toList());
        Map<Long, List<WmsActualReceiptPositionRespVo>> positionByProduct =
                wmsActualReceiptPositionAssembler.queryNetPositionsWithFrozenOverLines(command);
        products.forEach(product -> {
            List<WmsActualReceiptPositionRespVo> productPositions = positionByProduct.get(product.getId());
            if (CollUtil.isEmpty(productPositions)) {
                // 批次开启时 WMS 无实收明细则保留本地仓位批次明细（无仓位仓库、缺流水的存量单据），避免详情被清空；
                // 批次关闭时清空为既有口径
                if (wmsBatchSwitchService.enabled()) {
                    return;
                }
                product.setFreightSpaceList(new ArrayList<>());
                return;
            }
            List<WmsEntryPositionSel> positionSels = productPositions.stream().map(position -> {
                WmsEntryPositionSel sel = new WmsEntryPositionSel();
                sel.setOrderRelatedId(product.getId());
                sel.setPositionId(position.getPositionId());
                sel.setSystemBatchNo(position.getSystemBatchNo());
                sel.setSystemBatchType(position.getSystemBatchType());
                sel.setExternalBatchNo(position.getExternalBatchNo());
                sel.setProductionDate(position.getProductionDate());
                sel.setExpiryDate(position.getExpiryDate());
                sel.setCount(position.getQuantity());
                sel.setPositionCode(position.getPositionCode());
                sel.setWarehouseAreaId(position.getWarehouseAreaId());
                sel.setWarehouseShelfId(position.getWarehouseShelfId());
                // 区域、货架名称一并回填，供详情仓位查看弹窗展示（与其他入库类单据口径一致）
                sel.setWarehouseAreaName(position.getWarehouseAreaName());
                sel.setWarehouseShelfName(position.getWarehouseShelfName());
                return sel;
            }).toList();
            product.setFreightSpaceList(positionSels);
        });
    }

    /**
     * 仅本次入库数量均为零时允许换货重检，避免旧页面回退已检验状态。
     *
     * @param currentStatus 库中检验状态
     * @param request 页面单头
     * @return 允许保存的检验状态
     */
    private Integer resolveSaveInspectionStatus(Integer currentStatus, WmsEntryBase request) {
        if (Objects.equals(currentStatus, WmsInspectionStatusEnum.VERIFIED.getValue())
                && Objects.equals(request.getInspectionStatus(), WmsInspectionStatusEnum.NO_INSPECTION.getValue())) {
            List<WmsEntryProduct> savedProducts = entryProductService.list(new LambdaQueryWrapper<WmsEntryProduct>()
                    .select(WmsEntryProduct::getWarehouseEntryCount)
                    .eq(WmsEntryProduct::getOrderId, request.getEntryId()));
            if (CollUtil.isEmpty(savedProducts) || savedProducts.stream().anyMatch(p ->
                    p.getWarehouseEntryCount() != null && p.getWarehouseEntryCount().compareTo(BigDecimal.ZERO) != 0)) {
                return currentStatus;
            }
        }
        return WmsInspectionStatusEnum.resolveSaveStatus(currentStatus, request.getInspectionStatus());
    }

    private BaseResult<Object> checkInspection(WmsEntryBase oldBase,
                                               List<WmsEntryProduct> products,
                                               WmsEntryBase wmsEntryBase) {
        if (ObjectUtil.isNull(oldBase)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        checkFreezeStatus(oldBase);
        if (Boolean.TRUE.equals(oldBase.getIsFactoryDirect())) {
            throw new ServiceException(WmsErrorCode.E44323);
        }
        if (Objects.nonNull(wmsEntryBase.getFollowerId())) {
            SysUser user = userQueryService.getById(wmsEntryBase.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        if (CollUtil.isEmpty(products)) {
            return BaseResult.ofFail(WmsErrorCode.CANNOT_SEND_FOR_INSPECTION_PD_EMPTY);
        }
        if (Objects.equals(oldBase.getInspectionStatus(), WmsInspectionStatusEnum.SUBMITTED_INSPECTION.getValue())
                || (Objects.equals(oldBase.getInspectionStatus(), WmsInspectionStatusEnum.VERIFIED.getValue())
                && !Objects.equals(resolveSaveInspectionStatus(oldBase.getInspectionStatus(), wmsEntryBase),
                        WmsInspectionStatusEnum.NO_INSPECTION.getValue()))) {
            return BaseResult.ofFail(WmsErrorCode.CURRENT_DOCUMENTS_HAVE_BEEN_SENT_FOR_INSPECTION);
        }
//        if (!oldBase.getPreparedBy().equals(CommonConstants.SYSTEM_BY) && !oldBase.getPreparedBy().equals(user.getUserId())) {
//            return BaseResult.ofFail(WmsErrorCode.ONLY_THE_PERSON_WHO_PREPARES_THE_DOCUMENT_MAY_SEND_IT_FOR_INSPECTION);
//        }
        return BaseResult.ofSuccess();
    }

    /**
     * 物流结算单获取入库单
     *
     * @param reqVo 查询参数包装类
     * @return 入库单列表
     */
    public BaseResult<Page<WmsEntryPageRespVo>> pageOrder(WmsEntryPageReqVo reqVo) {
        if (Objects.nonNull(reqVo.getBillDate())) {
            reqVo.setBillDateEnd(DateUtils.addDays(reqVo.getBillDate(), NumberConstants.INTEGER_ONE));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<WmsEntryPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());

        Page<WmsEntryPageRespVo> result = baseMapper.pageOrder(page, reqVo);
        setBusinessTypeName(result.getRecords());
        return BaseResult.ofSuccess(result);
    }

    /**
     * @param id 主键
     * @return 详情
     */
    public BaseResult<WmsEntryInfoVo> getInfo(Long id) {
        WmsEntryInfoVo info = new WmsEntryInfoVo();
        WmsEntryBase byId = getById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(byId)
                || !Objects.equals(byId.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        WmsEntryBaseVo baseVo = entryBaseMapper.getWmsEntryInfoById(id);
        Locale locale = UserLocaleContextHolder.getLocale();
        baseVo.setEntryTypeName(i18nConverter.convertConstant(WmsEntryTypeEnum.getI18nKeyByType(baseVo.getEntryType()), locale));
        baseVo.setSourceBillTypeName(i18nConverter.convertConstant(baseVo.getSourceBillType(), locale));
        if (Objects.equals(baseVo.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            baseVo.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
        }
        List<WmsEntryProductRespVo> productList = entryProductService.getProductRespByOrderId(id);
        if (CollUtil.isNotEmpty(productList)
                && Objects.equals(baseVo.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            applyWmsActualPositions(baseVo.getOrgId(), baseVo.getEntryId(), baseVo.getBillCode(),
                    baseVo.getPreparedBy(), productList);
        } else {
            Integer status = baseVo.getFlowState();
            if (CollUtil.isNotEmpty(productList)
                    && (Objects.equals(PcsFlowStateEnum.REJECTED.getCode(), status)
                    || Objects.equals(PcsFlowStateEnum.NONE_COMMIT.getCode(), status))) {
                SysWarehouse warehouse = warehouseService.getById(baseVo.getWarehouseId());
                if (Objects.isNull(warehouse) || Objects.equals(warehouse.getWarehouseStatus(),
                        EnableDisableEnum.DISABLE.getValue())) {
                    baseVo.setWarehouseId(null);
                    baseVo.setWarehouseName(null);
                    productList.forEach(p -> p.setFreightSpaceList(CollUtil.newArrayList()));
                } else {
                    positionFilter(productList);
                }
            }
        }
        sysWarehouseI18nConvertService.convertWarehouseI18nName(Collections.singletonList(baseVo), WmsEntryBaseVo::getWarehouseId, WmsEntryBaseVo::setWarehouseName);
        boolean batchEnabled = wmsBatchSwitchService.enabled();
        if (!batchEnabled) {
            productList.forEach(product -> {
                product.setSystemBatchNo(null);
                product.setFreightSpaceList(
                        WmsInboundBatchDisplayUtil.mergeEntryPositions(product.getFreightSpaceList()));
            });
        }
        info.setWmsEntryBase(baseVo);
        info.setProducts(productList);
        return BaseResult.ofSuccess(info);
    }

    /**
     * @param upsertVo 修改入参
     * @return 修改是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsEntryBase.class, ids = "#upsertVo.wmsEntryBase.entryId", statusColumn = "bill_status")
    public BaseResult<Object> edit(WmsEntryBaseUpsertVo upsertVo) {
        saleQuantityGate.holdEntries(BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), List.of(upsertVo.getWmsEntryBase().getEntryId()));

        WmsEntryBase base = upsertVo.getWmsEntryBase();
        WmsEntryBase entryBase = entryBaseMapper.selectById(base.getEntryId());
        if (Objects.isNull(entryBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (Objects.nonNull(base.getFollowerId())) {
            SysUser user = userQueryService.getById(base.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        // 校验是否冻结
        checkFreezeStatus(entryBase);
        Integer dbInspectionStatus = entryBase.getInspectionStatus();
        // 数据校验取当前用户信息
//        SecurityUserInfo user = SecurityUtil.getUser();
//        if (!Objects.equals(entryBase.getPreparedBy(), CommonConstants.SYSTEM_BY)
//                && !Objects.equals(entryBase.getPreparedBy(), user.getUserId())) {
//            return BaseResult.ofFail(WmsErrorCode.CANNOT_MODIFY_SOMEONE_ELSE_DOCUMENT);
//        }
        List<WmsEntryProduct> products = upsertVo.getProducts();
        //将审核驳回的流程改为未提交
        if (Objects.equals(processOperation.getFlowStateMap(CollUtil.toList(base.getEntryId())).get(base.getEntryId()),
                PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(base.getEntryId());
        }
        //校验是否可修改
        BaseResult<Object> checkProcessResult = processOperation
                .checkProcessStatusIsCanBeEdit(base.getEntryId());
        if (!checkProcessResult.isSuccess()) {
            return checkProcessResult;
        }

        if (Objects.equals(BizOrderStatusEnum.EXECUTE.getValue(), entryBase.getBillStatus())
                && Objects.equals(base.getFlowState(), PcsFlowStateEnum.NONE_COMMIT.getCode())) {
            base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        BeanUtil.copyProperties(base, entryBase);
        // 保留已送检状态，兼容质检开关调整与既有换货重检
        entryBase.setInspectionStatus(resolveSaveInspectionStatus(dbInspectionStatus, base));
        SecurityUserInfo originalUser = SecurityUtil.getUser().getOriginalUser();
        // 制单人取原始用户信息
        if (entryBase.getPreparedBy().equals(CommonConstants.SYSTEM_BY)) {
            entryBase.setPreparedName(originalUser.getRealName());
            entryBase.setPreparedBy(originalUser.getUserId());
        }
        if (products.stream()
                .allMatch(p -> Objects.isNull(p.getNeedFreezeNum())
                        || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) <= 0)) {
            entryBase.setSaleOrderId(null);
            entryBase.setSaleOrderCode(null);
            entryBase.setSaleOrderCreateBy(null);
            entryBase.setSaleOrderCreateName(null);
        }
        // 检验状态变化时回滚本次操作，避免覆盖新状态或重复生成检验单
        if (!update(entryBase, new LambdaUpdateWrapper<WmsEntryBase>()
                .eq(WmsEntryBase::getEntryId, entryBase.getEntryId())
                .eq(dbInspectionStatus != null, WmsEntryBase::getInspectionStatus, dbInspectionStatus)
                .isNull(dbInspectionStatus == null, WmsEntryBase::getInspectionStatus))) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        if (CollUtil.isNotEmpty(products)) {
            // 保存即校验数量与仓位（与提交同口径），校验失败不得保存
            // 质检拆分单（次品/赠品）已不继承父实收批次（TX-097 下线），仓位系统批次由 WMS 收货时新建
            checkProduct(products, base.getWarehouseId());
            entryProductService.editProducts(products, base.getEntryId());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 采购、生产任务单生成入库单
     *
     * @param transferOrderVo 转单入参
     */
    @Transactional(rollbackFor = Exception.class)
    public void transferEntryOrder(WmsTransferOrderVo transferOrderVo) {
        log.info("entry transfer the order,{}", transferOrderVo);
        WmsEntryBase entryBase = new WmsEntryBase();
        entryBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        WmsEntryBaseUpsertVo upsertVo = new WmsEntryBaseUpsertVo();
        if (Objects.equals(transferOrderVo.getSourceBillType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            // 采购订单
            upsertVo = buildPurchaseWmsEntryUpsert(transferOrderVo.getSourceBillId(), entryBase);
        }
        if (Objects.isNull(upsertVo)) {
            throw new ServiceException(WmsErrorCode.ORDER_DATA_ERROR_CONNOT_GENERATE_ENTRY_ORDER);
        }
        add(upsertVo, BizOrderSourceEnum.GENERATE.getValue());
    }

    private WmsEntryBaseUpsertVo buildPurchaseWmsEntryUpsert(Long sourceBillId,
                                                             WmsEntryBase entryBase) {
        BizPurchaseOrderBase purchaseOrder = purchaseOrderBaseMapper.selectById(sourceBillId);
        if (Objects.isNull(purchaseOrder)) {
            return null;
        }
        BizPurchaseOrderTrade purchaseOrderTrade = purchaseOrderTradeService
                .getOne(new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                        .eq(BizPurchaseOrderTrade::getPurchaseId, sourceBillId));
        //  采购订单数据获取
        entryBase.setEntryId(IdWorker.getId());
        entryBase.setOrgId(purchaseOrder.getOrgId());
        entryBase.setSourceBillCode(purchaseOrder.getOrderCode());
        entryBase.setSourceBillPreparedId(purchaseOrder.getPreparedBy());
        entryBase.setSourceBillPreparedName(purchaseOrder.getPreparedName());
        entryBase.setCorporationId(purchaseOrder.getSupplierId());
        entryBase.setCorporationName(purchaseOrder.getSupplierName());
        entryBase.setBillDate(new Date());
        entryBase.setEntryType(WmsEntryTypeEnum.NORM.getEntryType());
        entryBase.setEntryTypeName(WmsEntryTypeEnum.NORM.getEntryTypeName());
        entryBase.setSourceBillId(purchaseOrder.getOrderId());
        entryBase.setSourceBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        entryBase.setSourceBillTypeName(BizSourceBillTypeEnum.PURCHASE_ORDER.getDesc());
        entryBase.setArrivalDate(purchaseOrderTrade.getDeliveryDate());
        entryBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        entryBase.setCreateBy(CommonConstants.SYSTEM_BY);
        entryBase.setInspectionStatus(WmsInspectionStatusEnum.EMPTY.getValue());
        if (NumberUtil.equals(purchaseOrder.getSaleOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()) ||
                NumberUtil.equals(purchaseOrder.getSaleOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            entryBase.setSaleOrderId(purchaseOrder.getSaleOrderId());
            entryBase.setSaleOrderCode(purchaseOrder.getSaleOrderCode());
            entryBase.setSaleOrderCreateBy(purchaseOrder.getSaleOrderCreateBy());
            entryBase.setSaleOrderCreateName(purchaseOrder.getSaleOrderBy());
            if (Objects.nonNull(purchaseOrder.getSaleOrderId())) {
                Long saleFollowerId = followerOrderService
                        .getSaleFollowerId(purchaseOrder.getSaleOrderId(),
                                purchaseOrder.getSaleOrderType(), BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
                entryBase.setFollowerId(saleFollowerId);
            }
        }

        // 按供货计划剩余待入库量计算可补占的库存；采购订单行的销售数量包含整批数量，
        // 分批转入库单时，使用供货计划数量减该计划已入库量，避免按采购订单总量重复补占；
        // 采购单不来源于供货计划时，继续使用订单行的销售数量。
        boolean supplyPlanSourced = Objects.equals(purchaseOrder.getSourceOrderType(),
                BizSourceBillTypeEnum.SUPPLY_PLAN.getValue()) && Objects.nonNull(purchaseOrder.getSourceOrderId());
        Map<Long, BigDecimal> supplyPlanPdMap = MapUtil.newHashMap();
        Map<Long, BigDecimal> entryInCountMap = MapUtil.newHashMap();
        if (supplyPlanSourced) {
            List<BizSupplyPlanProduct> supplyPlanProducts = supplyPlanProductService
                    .listBySupplyPlanId(purchaseOrder.getSourceOrderId());
            if (CollUtil.isNotEmpty(supplyPlanProducts)) {
                supplyPlanProducts.stream().flatMap(p -> p.getSkuList().stream()).forEach(p -> {
                    // 库存的不统计
                    if (BizPdStockUpEnum.REPERTORY.getStockUp().equals(p.getStockUp())) {
                        return;
                    }
                    if (supplyPlanPdMap.containsKey(p.getSkuPdId())) {
                        return;
                    }
                    supplyPlanPdMap.put(p.getSkuPdId(),
                            AmountUtil.add(p.getSkuNormalQuantity(), p.getSkuGiveawayQuantity()));
                });
            }
            if (CollUtil.isNotEmpty(supplyPlanPdMap)) {
                List<BizPurchaseOrderProduct> entryInCounts = purchaseOrderProductMapper
                        .queryEntryInCountBySupplyPlanId(purchaseOrder.getSourceOrderId(), supplyPlanPdMap.keySet());
                entryInCountMap = entryInCounts.stream()
                        .filter(v -> Objects.nonNull(v.getSkuPdId()) && Objects.nonNull(v.getActualInStorage()))
                        .collect(Collectors.toMap(BizPurchaseOrderProduct::getSkuPdId,
                                BizPurchaseOrderProduct::getActualInStorage, AmountUtil::add));
            }
        }

        WmsEntryBaseUpsertVo upsertVo = new WmsEntryBaseUpsertVo();
        upsertVo.setWmsEntryBase(entryBase);
        List<WmsEntryProduct> products = buildPurchaseProducts(sourceBillId, purchaseOrder, supplyPlanSourced,
                supplyPlanPdMap, entryInCountMap);
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.E44324);
        }
        upsertVo.setProducts(products);
        return upsertVo;
    }

    private List<WmsEntryProduct> buildPurchaseProducts(Long orderId, BizPurchaseOrderBase purchaseOrder,
                                                        boolean supplyPlanSourced,
                                                        Map<Long, BigDecimal> supplyPlanPdMap,
                                                        Map<Long, BigDecimal> entryInCountMap) {
        List<BizPurchaseOrderProduct> orderProducts = purchaseOrderProductMapper.getPurchaseOrderProducts(Lists.newArrayList(orderId));
        List<WmsEntryProduct> products = CollUtil.newArrayList();
        // 同一SKU有多行时，共用该供货计划的剩余待入库数量并逐行扣减，避免每行重复补占全部数量。
        Map<Long, BigDecimal> remainingPdMap = MapUtil.newHashMap();
        supplyPlanPdMap.forEach((skuPdId, quantity) -> remainingPdMap.put(skuPdId,
                AmountUtil.subtract(quantity, entryInCountMap.getOrDefault(skuPdId, BigDecimal.ZERO))));

        orderProducts.forEach(op -> {
            WmsEntryProduct product = new WmsEntryProduct();
            BeanUtil.copyProperties(op, product);
            BigDecimal actualSentNum = AmountUtil.addSevenPlaces(op.getPurchaseNum(), op.getGiveawayNum());
            product.setOrderNum(actualSentNum);
            BigDecimal warehouseEntryCount = actualSentNum.subtract(Objects.isNull(op.getActualInStorage())
                    ? BigDecimal.ZERO : op.getActualInStorage());
            if (warehouseEntryCount.compareTo(BigDecimal.ZERO) < NumberConstants.INTEGER_ZERO) {
                warehouseEntryCount = BigDecimal.ZERO;
            }
            product.setUnEntryCount(warehouseEntryCount);
            product.setWarehouseEntryCount(null);
            if (actualSentNum.compareTo(BigDecimal.ZERO) == 0) {
                throw new ServiceException(WmsErrorCode.E44325);
            }
            if (Objects.isNull(op.getBaseCurrencyProductAmount())) {
                throw new ServiceException(WmsErrorCode.E44326);
            }
            product.setPackageSnapshotId(op.getPackageSnapshotId());
            product.setCurrencyId(purchaseOrder.getCurrencyId());
            product.setCurrencyName(OrgBaseCurrencyContext.currentBaseCurrency());
            product.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
            // 供货计划来源的可补占数量＝该计划SKU数量－该计划已入库数量，且不超过本行尚未入库数量。
            if (!supplyPlanSourced) {
                product.setNeedFreezeNum(op.getSaleNum());
            } else {
                BigDecimal needFreezeNum = BigDecimal.ZERO;
                if (Objects.nonNull(op.getSkuPdId()) && remainingPdMap.containsKey(op.getSkuPdId())) {
                    BigDecimal remaining = remainingPdMap.get(op.getSkuPdId());
                    needFreezeNum = remaining.min(warehouseEntryCount).max(BigDecimal.ZERO);
                    remainingPdMap.put(op.getSkuPdId(), remaining.subtract(needFreezeNum));
                }
                product.setNeedFreezeNum(needFreezeNum);
            }
            products.add(product);
        });
        BigDecimal reduce = products.stream().map(WmsEntryProduct::getUnEntryCount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (reduce.compareTo(BigDecimal.ZERO) == 0) {
            return CollUtil.newArrayList();
        }
        return products;
    }

    /**
     * 新增
     *
     * @param upsertVo   新增入参
     * @param sourceEnum 来源
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> add(@Validated WmsEntryBaseUpsertVo upsertVo, Integer sourceEnum) {
        WmsEntryBase base = upsertVo.getWmsEntryBase();
        SecurityUserInfo userInfo = SecurityUtil.getUser().getOriginalUser();
        List<WmsEntryProduct> products = upsertVo.getProducts();
        if (BizCommonCheckUtils.isNewOrder(base.getEntryId())) {
            base.setEntryId(IdWorker.getId());
        }
        if (Objects.nonNull(base.getFollowerId())) {
            SysUser user = userQueryService.getById(base.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        base.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(SysRuleBillCodeEnum.ENTRY_SHEET,
                BizSourceBillTypeEnum.ENTRY_SHEET, base.getEntryId(), base.getBillCode(), userInfo.getOrgId(), userInfo.getTenantId())));
        base.setOrgId(userInfo.getOrgId());
        base.setTenantId(userInfo.getTenantId());
        base.setIsFactoryDirect(Boolean.FALSE);
        base.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        if (Objects.isNull(base.getBillStatus())) {
            base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        base.setSource(sourceEnum);
        // 如果是新增
        boolean isCreate = Objects.equals(sourceEnum, BizOrderSourceEnum.CREATE.getValue());
        if (isCreate) {
            base.setCreateBy(userInfo.getUserId());
        } else {
            base.setCreateBy(CommonConstants.SYSTEM_CREATE_BY);
        }
        base.setBillDate(new Date());
        if (products.stream().allMatch(p -> Objects.isNull(p.getNeedFreezeNum())
                || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) <= 0)) {
            base.setSaleOrderId(null);
            base.setSaleOrderCode(null);
            base.setSaleOrderCreateBy(null);
            base.setSaleOrderCreateName(null);
        }
        //新生成单据获取检验参数
        if (Objects.equals(sourceEnum, BizOrderSourceEnum.GENERATE.getValue())
                && !Objects.equals(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), base.getSourceBillType())) {
            products.forEach(p -> {
                p.setIsRelateSourceOrder(Boolean.TRUE);
                p.setEntryUnitPrice(BigDecimal.ZERO);
                p.setEntryCost(BigDecimal.ZERO);
            });
        }
        // 保存入库单关联产品&更新入库产品库存信息
        products.forEach(product -> product.setWarehouseId(base.getWarehouseId()));
        // 先落单据头再存产品/仓位：updateFreightSpaces 依赖单据头判定质检拆分身份，
        // 头未落库时拆单预填的继承批次会被 normalizePositionList 按普通单据清空（TX-097，与 PM 两条链路插入顺序对齐）
        int insertResult = entryBaseMapper.insert(base);
        entryProductService.saveEntryProductAndFreightSpaces(isCreate, products, base.getEntryId());
        orderTraceService.insert(BizSourceBillTypeEnum.ENTRY_SHEET, base.getEntryId(), base.getBillCode(), base.getSourceBillId());
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(base.getEntryId(), base.getBillCode(), upsertVo.getWmsOrderRemark());
        return BaseResult.ofSuccess(insertResult);
    }

    /**
     * 取消提交入库单(只能单个取消)
     *
     * @param id 主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsEntryBase.class, ids = "#id", statusColumn = "bill_status")
    public BaseResult<Object> countermandSubmit(Long id) {
        // 1. 查询单据并校验操作权限
        WmsEntryBase entryBase = entryBaseMapper.selectById(id);
        if (Objects.isNull(entryBase)) {
            throw new ServiceException(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        log.info("撤回提交入库单，entryId={}", id);
        BizOrderOperationBatchAuthorizeVo authorizeVo = new BizOrderOperationBatchAuthorizeVo()
                .buildWithUser(entryBase.getCreateBy(), entryBase.getPreparedBy(), null);
        BaseResult<Object> baseResult = preAuthorizeService.checkOperationOrderWithCurrentUser(authorizeVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        // 2. 明确失败时复位免审批单据，否则按原流程撤回
        if (canResetNoApprovalFailure(entryBase)) {
            return resetNoApprovalFailure(id);
        }
        BaseResult<Object> cancel = processOperation.cancel(id);
        if (cancel.isSuccess()) {
            update(new LambdaUpdateWrapper<WmsEntryBase>()
                    .set(WmsEntryBase::getBillStatus,
                            BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(WmsEntryBase::getFlowState,
                            PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .eq(WmsEntryBase::getEntryId, id));
        }
        log.info("入库单撤回提交处理完成，entryId={}，success={}", id, cancel.isSuccess());
        return cancel;
    }

    /**
     * 判断免审批入库单是否满足明确失败复位条件。
     *
     * @param entryBase 入库单
     * @return 仅无流程实例且全部确认 Saga 都明确失败时返回 true
     */
    private boolean canResetNoApprovalFailure(WmsEntryBase entryBase) {
        return Objects.equals(entryBase.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                && Objects.equals(entryBase.getFlowState(), PcsFlowStateEnum.EMPTY.getCode())
                && Objects.equals(entryBase.getInstanceId(), 0L)
                && hasOnlyDefinitiveConfirmFailures(entryBase.getEntryId());
    }

    /**
     * 用旧状态 CAS 将免审批明确失败的入库单复位为可编辑草稿。
     *
     * @param entryId 入库单 ID
     * @return 复位结果
     */
    private BaseResult<Object> resetNoApprovalFailure(Long entryId) {
        boolean restored = update(new LambdaUpdateWrapper<WmsEntryBase>()
                .set(WmsEntryBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(WmsEntryBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .eq(WmsEntryBase::getEntryId, entryId)
                .eq(WmsEntryBase::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .eq(WmsEntryBase::getFlowState, PcsFlowStateEnum.EMPTY.getCode())
                .eq(WmsEntryBase::getInstanceId, 0L));
        if (!restored) {
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        }
        log.info("免审批入库确认明确失败，单据已复位为未提交，entryId={}", entryId);
        return BaseResult.ofSuccess();
    }

    /**
     * 检查该入库单的全部确认任务是否均因WMS明确拒绝而以失败结束。
     *
     * @param entryId 入库单 ID
     * @return 全部确认任务均由WMS明确拒绝后的失败处理结束时返回true
     */
    private boolean hasOnlyDefinitiveConfirmFailures(Long entryId) {
        List<SagaInstance> sagas = sagaCoordinatorService.lambdaQuery()
                .eq(SagaInstance::getBusinessId, entryId)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.SUBMIT.getEventType())
                .list();
        if (CollUtil.isEmpty(sagas)) {
            return false;
        }
        List<Long> sagaIds = sagas.stream().map(SagaInstance::getId).toList();
        Map<Long, SagaStep> confirmSteps = sagaStepService.lambdaQuery()
                .in(SagaStep::getSagaInstanceId, sagaIds)
                .eq(SagaStep::getStepNo, 1)
                .eq(SagaStep::getStepPhase, SagaStepPhaseEnum.FORWARD.getValue())
                .list().stream()
                .collect(Collectors.toMap(SagaStep::getSagaInstanceId, Function.identity(), (first, next) -> first));
        return sagas.stream().allMatch(saga -> {
            SagaStep step = confirmSteps.get(saga.getId());
            return Objects.equals(saga.getSagaStatus(), SagaInstanceStatusEnum.FAILED.getValue())
                    && step != null
                    && EntryInboundFailureSagaHandler.HANDLER_KEY.equals(step.getFailureHandlerKey())
                    && Objects.equals(step.getStepStatus(), SagaStepStatusEnum.FAILED_FINAL.getValue())
                    && step.getOperationId() != null;
        });
    }

    /**
     * @param reqVo 请求入参对象
     * @return 详情
     */

    public BaseResult<Page<WmsEntryPageVo>> getPage(WmsEntryBaseReqVo reqVo) {
        setQueryParam(reqVo);
        Page<WmsEntryPageVo> page = entryBaseMapper.getWmsEntryBaseList(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        String setCreateName = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale);

        if (CollUtil.isNotEmpty(page.getRecords())) {
            //实时获取对应的订单的物流单号及承运商名称
            //fillRealTimeAccessInfos(page);
            page.getRecords().forEach(r -> {
                r.setEntryTypeName(i18nConverter.convertConstant(WmsEntryTypeEnum.getI18nKeyByType(r.getEntryType()), locale));
                r.setSourceBillTypeName(i18nConverter.convertConstant(r.getSourceBillType(), locale));
                if (Objects.equals(r.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                    r.setCreateName(setCreateName);
                }
            });
        }
        sysWarehouseI18nConvertService.convertWarehouseI18nName(page.getRecords(), WmsEntryPageVo::getWarehouseId, WmsEntryPageVo::setWarehouseName);
        return BaseResult.ofSuccess(page);
    }

    public BaseResult<Page<WmsEntryFollowerRespVo>> getPageNoPermission(WmsEntryBaseReqVo reqVo) {
        if (Objects.nonNull(reqVo.getCreateTimeStart())) {
            reqVo.setCreateTimeStart(DateUtil.beginOfDay(reqVo.getCreateTimeStart()));
        }
        if (Objects.nonNull(reqVo.getCreateTimeEnd())) {
            reqVo.setCreateTimeEnd(DateUtil.endOfDay(reqVo.getCreateTimeEnd()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (CollUtil.isNotEmpty(reqVo.getFactoryDirectList()) && reqVo.getFactoryDirectList().size() == 1) {
            if (reqVo.getFactoryDirectList().contains(NumberConstants.ZERO)) {
                reqVo.setIsFactoryDirect(Boolean.FALSE);
            } else if (reqVo.getFactoryDirectList().contains(NumberConstants.ONE)) {
                reqVo.setIsFactoryDirect(Boolean.TRUE);
            }
        }
        Page<WmsEntryFollowerRespVo> page = entryBaseMapper.getWmsEntryBaseListNoPermission(reqVo,
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        List<WmsEntryFollowerRespVo> records = page.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            Map<Integer, List<Long>> saleOrderMap = records.stream()
                    .filter(r -> Objects.nonNull(r.getSaleOrderId()) && Objects.nonNull(r.getSaleOrderType()))
                    .collect(Collectors.groupingBy(
                            WmsEntryPageVo::getSaleOrderType,
                            Collectors.mapping(WmsEntryPageVo::getSaleOrderId, Collectors.toList())
                    ));

            Map<Long, BizSaleFollowerRespVo> orderTypeConfigMap = followerOrderService.getSaleFollower(saleOrderMap, reqVo.getTargetBillType());
            records.forEach(r -> {
                r.setEntryTypeName(WmsEntryTypeEnum.getNameByType(r.getEntryType()));
                r.setSourceBillTypeName(BizSourceBillTypeEnum.getDescByValue(r.getSourceBillType()));
                BizSaleFollowerRespVo followerRespVo = orderTypeConfigMap.getOrDefault(r.getSaleOrderId(), new BizSaleFollowerRespVo());
                r.setSaleFollowerId(followerRespVo.getFollowerId());
                r.setSaleFollowerName(followerRespVo.getFollowerName());
            });
        }
        return BaseResult.ofSuccess(page);
    }

    /**
     * @param upsertVo 提交审核入参对象
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsEntryBase.class, ids = "#upsertVo.wmsEntryBase.entryId", statusColumn = "bill_status")
    public BaseResult<Object> submit(WmsEntryBaseUpsertVo upsertVo) {
        saleQuantityGate.holdEntries(BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), List.of(upsertVo.getWmsEntryBase().getEntryId()));

        log.info("entry submit...,params：{}", upsertVo);
        WmsEntryBase entryBase = upsertVo.getWmsEntryBase();
        entryBase.setSourceForMsg(BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
        // 校验当前是否有盘点单正在盘点,如果有则不允许提交
        RecordTimeUtil.task("entry submit task..");
        RecordTimeUtil.start("entry check warehouse..");
        // 全盘判断该仓库是否已结束盘点
        takeStockBillService.checkWarehouse(entryBase.getWarehouseId());
        RecordTimeUtil.stop();
        RecordTimeUtil.start("entry update base...");
        List<WmsEntryProduct> products = upsertVo.getProducts();
        if (CollUtil.isEmpty(products)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_PRODUCT_NOT_EMPTY);
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("entry check product...");
        // 质检拆分单（次品/赠品）已不继承父实收批次（TX-097 下线），仓位系统批次由 WMS 收货时新建
        checkProduct(products, entryBase.getWarehouseId());
        RecordTimeUtil.stop();
        String lockKey = RedisDataKeyEnum.WMS_ENTRY_IS_OPERATING
                .getRealKey(entryBase.getTenantId(), entryBase.getOrgId(), entryBase.getEntryId());
        // 尝试获取分布式锁
        if (!RedisUtil.strSetIfAbsent(lockKey, "1", RedisDataKeyEnum.WMS_ENTRY_IS_OPERATING.getExpire())) {
            //键不存在：设置键值对,并返回 true 表示设置成功。
            //键已存在：不进行任何操作,并返回 false 表示设置失败
            return BaseResult.ofFail(WmsErrorCode.ENTRY_IS_BEING_OPERATED);
        }

        try {
            if (BizCommonCheckUtils.isNewOrder(entryBase.getEntryId())) {
                log.info("entry direction submit...");
                entryBase.setEntryId(IdWorker.getId());
                entryBase.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
                BaseResult<Object> addResult = add(upsertVo, BizOrderSourceEnum.CREATE.getValue());
                if (!addResult.isSuccess()) {
                    return addResult;
                }
            } else {
                if (Objects.nonNull(entryBase.getFollowerId())) {
                    SysUser user = userQueryService.getById(entryBase.getFollowerId());
                    if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                        throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
                    }
                }
                WmsEntryBase base = entryBaseMapper.selectById(entryBase.getEntryId());
                //校验已删除数据
                BaseResult<Object> result = checkSubmitEntry(base);
                if (!result.isSuccess()) {
                    return result;
                }
                //  2023/4/4 更新数据入库
                entryBase.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
                Integer dbInspectionStatus = base.getInspectionStatus();
                BeanUtil.copyProperties(entryBase, base);
                base.setInspectionStatus(resolveSaveInspectionStatus(dbInspectionStatus, entryBase));
                entryBase.setInspectionStatus(base.getInspectionStatus());
                if (products.stream()
                        .allMatch(p -> Objects.isNull(p.getNeedFreezeNum())
                                || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) <= 0)) {
                    base.setSaleOrderId(null);
                    base.setSaleOrderCode(null);
                    base.setSaleOrderCreateBy(null);
                    base.setSaleOrderCreateName(null);
                }
                // 检验状态变化时回滚本次操作，避免覆盖新状态或重复生成检验单
                if (!update(base, new LambdaUpdateWrapper<WmsEntryBase>()
                        .eq(WmsEntryBase::getEntryId, base.getEntryId())
                        .eq(dbInspectionStatus != null, WmsEntryBase::getInspectionStatus, dbInspectionStatus)
                        .isNull(dbInspectionStatus == null, WmsEntryBase::getInspectionStatus))) {
                    throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
                }
            }
            RecordTimeUtil.start("entry product update unit price...");
            updateUnitPrice(entryBase, products);
            RecordTimeUtil.stop();
            RecordTimeUtil.start("entry submit process...");
            // 提交审核
            processOperation
                    // 创建流程参数 流程ID, 单据ID, 单据编码, 单据类型, 单据数据
                    .createProcess(getPcsSubmitParam(entryBase))
                    // 内置触发器 - 通过, 多个触发器add多次
                    .addTrigger(PcsHiTriggerEnum.AGREE, wmsAutoEntryService::purchaseEntryApprovedBusiness)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                    .setStateColumn(WmsEntryBase::getFlowState)
                    // 启动流程
                    .start();
            RecordTimeUtil.stop();
            RecordTimeUtil.printAndClear();
            return BaseResult.ofSuccess();
        } finally {
            // 释放分布式锁
            RedisUtil.delete(lockKey);
        }
    }

    /**
     * 工厂直发自动提交
     *
     * @param entryBase           入库单
     * @param factoryInvoiceOrder
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsEntryBase.class, ids = "#entryBase.entryId", statusColumn = "bill_status")
    public void factorySubmit(WmsEntryBase entryBase, List<WmsEntryProduct> products, BizFactoryInvoiceOrder factoryInvoiceOrder) {
        if (Objects.isNull(entryBase)) {
            log.info("entry factorySubmit...,params is null ");
            return;
        }
        saleQuantityGate.holdEntries(BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), List.of(entryBase.getEntryId()));
        RecordTimeUtil.task("entry factorySubmit task..");
        Long entryId = entryBase.getEntryId();
        log.info("entry factorySubmit...,params：{}", entryId);
        // 校验状态是否可以被提交
        RecordTimeUtil.start("factory invoice submit checkSubmitEntry");
        checkSubmitEntry(entryBase);
        RecordTimeUtil.stop();
        // 判断仓库是否在盘点
        RecordTimeUtil.start("factory invoice submit checkWarehouse");
        takeStockBillService.checkWarehouse(entryBase.getWarehouseId());
        RecordTimeUtil.stop();
        // 未启用仓位管理仓库的 0 仓位占位行数量与最终入库数量对齐，
        // 避免入库单创建时生成的 count=0 占位行导致下方仓位合计校验（45031）误报
        entryProductService.refreshPlaceholderPositions(entryBase.getWarehouseId(), products);
        // 校验产品信息
        RecordTimeUtil.start("factory invoice submit checkProduct");
        checkProduct(products, entryBase.getWarehouseId());
        RecordTimeUtil.stop();
        String lockKey = RedisDataKeyEnum.WMS_ENTRY_IS_OPERATING.getRealKey(entryBase.getTenantId(), entryBase.getOrgId(), entryId);
        // 尝试获取分布式锁
        if (!RedisUtil.strSetIfAbsent(lockKey, "1", RedisDataKeyEnum.WMS_ENTRY_IS_OPERATING.getExpire())) {
            //键不存在：设置键值对,并返回 true 表示设置成功。
            //键已存在：不进行任何操作,并返回 false 表示设置失败
            log.error("entry factorySubmit is busying");
            throw new ServiceException(WmsErrorCode.ENTRY_IS_BEING_OPERATED);
        }

        try {
            RecordTimeUtil.start("factory invoice submit update-pd");
            // 设置入库单价
            updateUnitPrice(entryBase, products);
            entryBase.setEntryDate(new Date());
            Long updateByUserId = Objects.nonNull(SecurityUtil.getUser().getOriginalUser())
                    ? SecurityUtil.getUser().getOriginalUser().getUserId()
                    : SecurityUtil.getUser().getUserId();
            LambdaUpdateWrapper<WmsEntryBase> updateWrapper = new LambdaUpdateWrapper<WmsEntryBase>()
                    .set(WmsEntryBase::getEntryDate, new Date())
                    .set(WmsEntryBase::getUpdateBy, updateByUserId)
                    .set(WmsEntryBase::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                    .set(WmsEntryBase::getUpdateTime, new Date())
                    .set(WmsEntryBase::getPreparedBy, factoryInvoiceOrder.getPreparedBy())
                    .set(WmsEntryBase::getPreparedName, factoryInvoiceOrder.getPreparedName())
                    .set(WmsEntryBase::getSourceForMsg, BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue())
                    .eq(WmsEntryBase::getEntryId, entryId);
            update(updateWrapper);
            RecordTimeUtil.stop();
            RecordTimeUtil.printAndClear();
            // 直接审批通过操作
            wmsAutoEntryService.purchaseEntryApprovedBusiness(entryId);

            // 更新入库单为已审批
            updateWrapper = new LambdaUpdateWrapper<WmsEntryBase>()
                    .set(WmsEntryBase::getFlowState, PcsFlowStateEnum.EMPTY.getCode())
                    .eq(WmsEntryBase::getEntryId, entryId);
            update(updateWrapper);
        } finally {
            // 释放分布式锁
            RedisUtil.delete(lockKey);
        }
    }

    private BaseResult<Object> checkSubmitEntry(WmsEntryBase base) {
        if (Objects.isNull(base)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        checkFreezeStatus(base);
        if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_DOCUMENTS_CANNOT_BE_SUBMITTED);
        }
//        if (!Objects.equals(base.getPreparedBy(), CommonConstants.SYSTEM_BY)
//                && !Objects.equals(base.getPreparedBy(), SecurityUtil.getUser().getUserId())) {
//            return BaseResult.ofFail(WmsErrorCode.CANNOT_SUBMIT_OTHER_PEOPLE_DOCUMENTS);
//        }
        if (Objects.equals(base.getFlowState(), PcsFlowStateEnum.AGREED.getCode())
                || Objects.equals(base.getFlowState(), PcsFlowStateEnum.EMPTY.getCode())
                || Objects.equals(base.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(WmsErrorCode.NOT_SUBMITTED);
        }

        if (Boolean.TRUE.equals(base.getIsFactoryDirect())) {
            // 工厂直发数据调整查询工厂发货单
            BizFactoryInvoiceOrder noticeOrder = factoryInvoiceOrderService.getById(base.getNoticeId());
            if (Objects.isNull(noticeOrder)) {
                return BaseResult.ofFail(WmsErrorCode.CORRESPONDING_FACTORY_SHIPPING_NOTE_CANNOT_BE_FOUND);
            }
            if (!Objects.equals(noticeOrder.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                return BaseResult.ofFail(WmsErrorCode.FACTORY_SHIPPING_ORDER_HAS_NOT_BEEN_COMPLETED);
            }
            WmsOrderTrace saleOrder = orderTraceService.getSaleOrderWithValidation(base.getEntryId());
            List<WmsOrderTrace> orderTraces = orderTraceService.queryTrace(WmsOrderTraceDirectionEnum.BACKWARD.getValue(),
                    CollUtil.toList(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()), saleOrder.getPreOrderId());
            if (CollUtil.isNotEmpty(orderTraces)) {
                List<Long> invoiceIds = orderTraces.stream().map(WmsOrderTrace::getOrderId).toList();
                List<WmsInvoiceBase> invoiceBases = invoiceService.listByIds(invoiceIds);
                if (invoiceBases.stream().noneMatch(i -> Objects.equals(i.getBillStatus(),
                        BizOrderStatusEnum.UN_COMPLETED.getValue()))) {
                    return BaseResult.ofFail(WmsErrorCode.SHIPMENT_PLAN_IS_BEING_EXECUTED);
                }
            }
        }
        return BaseResult.ofSuccess();
    }

    private void updateUnitPrice(WmsEntryBase entryBase, List<WmsEntryProduct> products) {
        if (CollUtil.isNotEmpty(products)) {
            if (Objects.equals(entryBase.getEntryType(), WmsEntryTypeEnum.NORM.getEntryType())
                    && Objects.equals(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), entryBase.getSourceBillType())) {
                calPurchaseAndProductionUnitPrice(products, entryBase.getSourceBillId());
            }
            entryProductService.editProducts(products, entryBase.getEntryId());

        }
    }


    /**
     * 修改单据审核状态位审核驳回
     *
     * @param orderId 单据id
     * @return 任务执行是否成功
     */
    @CancelOrderOperateCheck(objClass = WmsEntryBase.class, ids = "#orderId", statusColumn = "bill_status")
    public PcsBizEventResult reject(Long orderId) {
        log.info("Modify the document review status bit review rejected, orderId:{}", orderId);
        update(new LambdaUpdateWrapper<WmsEntryBase>()
                .set(WmsEntryBase::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .set(WmsEntryBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(WmsEntryBase::getEntryId, orderId));
        return PcsBizEventResult.success();
    }

    private void checkProduct(List<WmsEntryProduct> products, Long wareHouseId) {
        log.info("entry submit checkProduct,products:{}", products);
        if (products.stream().map(WmsEntryProduct::getWarehouseEntryCount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(WmsErrorCode.ENTER_INVENTORY_TOTAL_COUNT_ZERO_ERROR);
        }
        SysWarehouse warehouse = warehouseService.getById(wareHouseId);
        if (Objects.isNull(warehouse) || Objects.equals(EnableDisableEnum.DISABLE.getValue(),
                warehouse.getWarehouseStatus())) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_DELETED_ERROR);
        }
        if (Objects.equals(EnableDisableEnum.ENABLE.getValue(),
                warehouse.getPositionManagement()) && products.stream().anyMatch(p ->
                Objects.nonNull(p.getWarehouseEntryCount())
                        && p.getWarehouseEntryCount().compareTo(BigDecimal.ZERO) > 0
                        && (CollUtil.isEmpty(p.getFreightSpaceList())
                        || p.getFreightSpaceList().stream().anyMatch(position ->
                        Objects.isNull(position.getPositionId())
                                || position.getPositionId().compareTo(NumberConstants.LONG_ZERO) <= 0)))) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR);
        }
        products.forEach(p -> {
            List<WmsEntryPositionSel> freightSpaceList = p.getFreightSpaceList();
            if (CollUtil.isNotEmpty(freightSpaceList)) {
                BigDecimal count = freightSpaceList.stream().map(WmsEntryPositionSel::getCount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                if (Objects.nonNull(p.getWarehouseEntryCount()) && p.getWarehouseEntryCount().compareTo(count) != 0) {
                    throw new ServiceException(WmsErrorCode.PD_SELECT_POS_TOTAL_COUNT_ERROR, p.getPdCode());
                }
                // 批次管理关闭时不管理批次，跳过同仓位外部批次查重与批次效期一致性校验（44950）；
                // 同一仓位（含未启用仓位管理的仓库级 0 仓位）不允许输入相同的外部批次号（44956）；
                // 开启时同一批次（系统+外部批次号，含空批次号）的生产/失效日期必须一致，口径与 WMS 外部批次效期快照对齐
                if (wmsBatchSwitchService.enabled()) {
                    WmsBatchDimensionValidator.checkPositionExternalBatchDuplicate(freightSpaceList,
                            WmsEntryPositionSel::getPositionId, WmsEntryPositionSel::getExternalBatchNo);
                    WmsBatchDimensionValidator.checkExternalBatchExpiry(freightSpaceList,
                            WmsEntryPositionSel::getSystemBatchNo, WmsEntryPositionSel::getExternalBatchNo,
                            WmsEntryPositionSel::getProductionDate, WmsEntryPositionSel::getExpiryDate,
                            p.getPdCode());
                }
            }
        });

    }

    /**
     * 设置业务类型
     *
     * @param records 页面返回数据
     */
    private void setBusinessTypeName(List<WmsEntryPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        records.forEach(r -> r.setEntryTypeName(WmsEntryTypeEnum.getNameByType(r.getEntryType())));
    }

    /**
     * 删除
     *
     * @param idList idList
     * @return 是否成功
     */
    @CancelOrderOperateCheck(objClass = WmsEntryBase.class, ids = "#idList", statusColumn = "bill_status")
    public BaseResult<Object> delete(List<Long> idList) {
        log.info("delete entry idList:{}", idList);
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        List<WmsEntryBase> entryBases = listByIds(idList);
        //
        if (entryBases.stream().anyMatch(base -> Objects.equals(base.getBillStatus(),
                BizOrderStatusEnum.EXECUTE.getValue())
                || Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())
                || (Objects.nonNull(base.getSourceBillId())
                && !Objects.equals(base.getEntryType(), WmsEntryTypeEnum.GIFT.getEntryType())
                && !Objects.equals(base.getEntryType(),
                WmsEntryTypeEnum.INFERIOR.getEntryType())))) {
            return BaseResult.ofFail(WmsErrorCode.THERE_ARE_ONGOING_BUSINESS_INBOUND_DOCUMENTS);
        }
        if (entryBases.stream().anyMatch(f -> Boolean.TRUE.equals(f.getOrderFreezeStatus()))) {
            throw new ServiceException(OrderCancelErrorCode.EXIST_CANCEL_FREEZING);
        }
        if (entryBases.stream().anyMatch(f -> Objects.equals(f.getBillStatus(), BizOrderStatusEnum.CANCELLED.getValue()))) {
            throw new ServiceException(OrderCancelErrorCode.EXIST_CANCEL);
        }
        //删除溯源记录
        orderTraceService.delete(idList);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(idList, BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
        return BaseResult.ofSuccess(removeByIds(idList));
    }

    public BaseResult<WmsEntryProduct> getProductDetail(Long id) {
        BaseResult<WmsEntryProduct> result = entryProductService.queryById(id);
        if (!result.isSuccess() || result.getData() == null) {
            return result;
        }
        WmsEntryProduct product = result.getData();
        WmsEntryBase entry = getById(product.getOrderId());
        if (entry != null && Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            applyWmsActualPositions(entry.getOrgId(), entry.getEntryId(), entry.getBillCode(), entry.getPreparedBy(),
                    Collections.singletonList(product));
        }
        if (!wmsBatchSwitchService.enabled()) {
            product.setSystemBatchNo(null);
            product.setFreightSpaceList(
                    WmsInboundBatchDisplayUtil.mergeEntryPositions(product.getFreightSpaceList()));
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateProduct(WmsEntryProduct product) {
        saleQuantityGate.holdEntries(BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), List.of(product.getOrderId()));

        entryProductService.editProduct(product);
        WmsEntryBase entryBase = baseMapper.selectById(product.getOrderId());
        if (Objects.isNull(entryBase)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        if (Objects.equals(entryBase.getFlowState(), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(product.getOrderId());
            // 保存时 如果审核状态是驳回时  修改入库单单据状态为 未完成
            entryBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        entryBase.setWarehouseId(product.getWarehouseId());
        entryBase.setWarehouseName(product.getWarehouseName());
        entryBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        return BaseResult.ofSuccess(baseMapper.updateById(entryBase));
    }

    /**
     * @param reqVo 请求入参对象
     * @return 详情
     */

    public BaseResult<Page<WmsEntryPageVo>> getAppPage(WmsEntryBaseReqVo reqVo) {
        log.info("entry query the order app page,reqVo:{}", reqVo);
        if (Objects.nonNull(reqVo.getCreateTimeStart())) {
            reqVo.setCreateTimeStart(DateUtil.beginOfDay(reqVo.getCreateTimeStart()));
        }
        if (Objects.nonNull(reqVo.getCreateTimeEnd())) {
            reqVo.setCreateTimeEnd(DateUtil.endOfDay(reqVo.getCreateTimeEnd()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<WmsEntryPageVo> page = entryBaseMapper.getWmsEntryAppList(reqVo,
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        if (CollUtil.isNotEmpty(page.getRecords())) {
            page.getRecords().forEach(r -> {
                r.setEntryTypeName(WmsEntryTypeEnum.getNameByType(r.getEntryType()));
                r.setSourceBillTypeName(BizSourceBillTypeEnum.getDescByValue(r.getSourceBillType()));

            });
        }
        return BaseResult.ofSuccess(page);
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        // 主键集合为空时跳过查询，避免生成 entry_id IN () 非法 SQL
        if (CollUtil.isEmpty(ids)) {
            return codes;
        }
        List<WmsEntryBase> manages = this.list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getEntryId, ids));
        for (WmsEntryBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getBillCode());
            model.setObjId(info.getEntryId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 通过上游单据id查询入库单
     *
     * @param sourceOrderIds 上游单据id集合
     * @return #{@return BizPurchaseOrderBase}
     */
    public List<WmsEntryBase> getOrdersBySourceOrderId(Set<Long> sourceOrderIds) {
        return list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds)
                .in(WmsEntryBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.COMPLETED.getValue()));
    }

    /**
     * 通过采购订单id查询入库单
     *
     * @param purchaseIds 采购订单id
     * @return #{@return BizPurchaseOrderBase}
     */
    public List<WmsEntryBase> getOrdersByPurchaseId(List<Long> purchaseIds) {
        return list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, purchaseIds)
                .ne(WmsEntryBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .eq(WmsEntryBase::getEntryType, WmsEntryTypeEnum.NORM.getEntryType())
                .eq(WmsEntryBase::getSourceBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue()));
    }

    /**
     * 查询采购订单入库追踪记录，包含已作废入库单。
     *
     * @param purchaseIds 采购订单id
     * @return 入库单列表
     */
    public List<WmsEntryBase> getTraceOrdersByPurchaseId(List<Long> purchaseIds) {
        return list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, purchaseIds)
                .eq(WmsEntryBase::getEntryType, WmsEntryTypeEnum.NORM.getEntryType())
                .eq(WmsEntryBase::getSourceBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue()));
    }


    public List<BizOrderCreatorVO> getOrderCreator(Set<Long> sourceOrderIds) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return CollUtil.newArrayList();
        }
        List<WmsEntryBase> entryBases = getOrdersBySourceOrderId(sourceOrderIds);
        if (CollUtil.isEmpty(entryBases)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> creatorVos = entryBases.stream().filter(e ->
                !CommonConstants.SYSTEM_BY.equals(e.getCreateBy())).map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getEntryId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
        List<BizOrderCreatorVO> settlementOrderCreators = settlementBaseService.getOrderCreator(entryBases.stream()
                .map(WmsEntryBase::getEntryId).collect(Collectors.toSet()));
        if (CollUtil.isNotEmpty(settlementOrderCreators)) {
            creatorVos.addAll(settlementOrderCreators);
        }
        return creatorVos;
    }

    /**
     * 获取提交流程参数
     *
     * @param entryBase 入库单
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(WmsEntryBase entryBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(entryBase.getInstanceId());
        p.setFormId(entryBase.getEntryId());
        p.setFormCode(entryBase.getBillCode());
        p.setPreparedBy(entryBase.getPreparedBy());
        p.setPreparedName(entryBase.getPreparedName());
        p.setBillDate(entryBase.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
        p.setBizFormData(entryBase);
        return p;
    }

    /**
     * 库存操作保护确认结束后，清除入库单上记录的保护操作号。
     * 使用条件更新，避免重复执行时再次清除；若旧操作号残留，后续冻结库存时可能误用上一次已结束的保护记录。
     *
     * @param entryId 入库单 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void clearWmsGuardPrepareOperationId(Long entryId) {
        update(new LambdaUpdateWrapper<WmsEntryBase>()
                .set(WmsEntryBase::getWmsGuardPrepareOperationId, null)
                .eq(WmsEntryBase::getEntryId, entryId)
                .isNotNull(WmsEntryBase::getWmsGuardPrepareOperationId));
    }

}
