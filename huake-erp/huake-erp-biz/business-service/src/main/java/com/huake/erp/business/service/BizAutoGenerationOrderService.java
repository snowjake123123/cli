package com.huake.erp.business.service;

import com.huake.erp.model.base.msg.CommonErrorCode;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.BizAutoGenerationOrderMapper;
import com.huake.erp.business.dao.BizSupplyPlanGenerateMapper;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizExportOrderProductDetailRespVo;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.BizGiveawayOrderBase;
import com.huake.erp.business.entity.BizGiveawayOrderProduct;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderComplateStatusEnum;
import com.huake.erp.business.enums.BizOrderRelateTypeEnum;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.enums.BizSupplySkuFillBasisEnum;
import com.huake.erp.business.service.supply.BizSupplyPlanAggregateQueryService;
import com.huake.erp.business.service.supply.BizSupplyPlanAggregateQueryService.SkuQuantityAgg;
import com.huake.erp.business.service.supply.BizSupplyPlanAggregateQueryService.SupplyPlanAggregate;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.vo.req.BizOrderProductSubmitCheckVo;
import com.huake.erp.business.vo.req.BizSupplyPlanProductVo;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyPlanProductHistoryVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyPlanProductSkuHistoryVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyProductLatestVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.follower.service.FollowerAllocationService;
import com.huake.erp.follower.service.FollowerConfigService;
import com.huake.erp.follower.service.FollowerOrderService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizOrderSaleTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOrderLogistics;
import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import com.huake.erp.pm.service.PmOutsourcingOrderLogisticsService;
import com.huake.erp.pm.service.PmOutsourcingOrderProductService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.PdInfoSpuTwoService;
import com.huake.erp.product.service.PdPriceSpuService;
import com.huake.erp.product.vo.req.PdGuidePriceReqVo;
import com.huake.erp.product.vo.resp.PdGuidePriceRespVo;
import com.huake.erp.product.vo.resp.PdInfoSpuBrandVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.OrgBaseCurrencyService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.system.util.SystemConfigCache;
import com.huake.erp.user.entity.SysOrgAddressee;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.service.SysOrgAddresseeService;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysDecimalRespVo;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.service.WmsInvoiceProductService;
import com.huake.erp.wms.service.WmsInvoiceProductSkuService;
import com.huake.erp.wms.service.WmsInvoiceService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.vo.req.WmsInvoiceBaseVo;
import com.huake.erp.wms.vo.req.WmsInvoiceProductVo;
import com.huake.erp.wms.vo.req.WmsInvoiceVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.follower.service.FollowerConfigService.DOMESTIC_FOLLOWER_TYPE;
import static com.huake.erp.follower.service.FollowerConfigService.EXPORT_FOLLOWER_TYPE;
import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 审核通过后订单的一些自动业务处理
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-27
 */
@Slf4j
@Service
public class BizAutoGenerationOrderService extends ServiceImpl<BizSupplyPlanGenerateMapper, BizSupplyPlanBase> {

    @Resource
    private BizAutoGenerationOrderMapper generationOrderMapper;
    @Resource
    private BizAutoGenerationOrderService selfService;
    @Resource
    private SysCodeRuleBillService billService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private OrgBaseCurrencyService orgBaseCurrencyService;
    @Resource
    private BizPurchaseOrderProductService orderProductService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizExportOrderProductService exportOrderProductService;
    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;
    @Resource
    private BizProductionOrderProductService productionOrderProductService;
    @Resource
    private SysOrganizationService organizationService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private BizGiveawayOrderBaseService giveawayOrderBaseService;
    @Resource
    private BizGiveawayOrderProductService giveawayOrderProductService;
    @Resource
    private WmsInvoiceService invoiceService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizSupplyPlanService supplyPlanService;
    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;
    @Resource
    private BizSupplyPlanAggregateQueryService supplyPlanAggregateQueryService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsInvoiceProductService wmsInvoiceProductService;
    @Resource
    private WmsInvoiceProductSkuService wmsInvoiceProductSkuService;
    @Resource
    private BizSupplyPlanService bizSupplyPlanService;
    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private BizExportOrderTradeService exportOrderTradeService;
    @Resource
    private PdInfoSpuTwoService pdInfoSpuTwoService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private PmOutsourcingOrderService pmOutsourcingOrderService;
    @Resource
    private PmOutsourcingOrderProductService pmOutsourcingOrderProductService;
    @Resource
    private PmOutsourcingOrderLogisticsService pmOutsourcingOrderLogisticsService;
    @Resource
    private SysOrgAddresseeService sysOrgAddresseeService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private PdPriceSpuService pdPriceSpuService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private FollowerOrderService followerOrderService;
    @Resource
    private FollowerConfigService followerConfigService;
    @Resource
    private FollowerAllocationService followerAllocationService;

    /**
     * 校验库存数量
     */
    public void checkPds(List<BizOrderProductSubmitCheckVo> pds) {
        if (CollUtil.isEmpty(pds)) {
            return;
        }
        Map<Long, BigDecimal> pdCount = wmsInvRemoteQueryService.queryPdInventoryMap(
                pds.stream().map(BizOrderProductSubmitCheckVo::getPdId).toList(), null);
        for (BizOrderProductSubmitCheckVo p : pds) {
            if (pdCount.getOrDefault(p.getPdId(), BigDecimal.ZERO).compareTo(p.getCount()) < 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39415, p.getPdCode());
            }
        }
    }

    /**
     * 供货订单生成下游单据
     *
     * @param formId 供货计划单id
     */
    public void supplyDownstreamBill(Long formId, String signPlace) {
        // 采购
        supplyPlanToPurchase(formId, signPlace);
        // 生产
        supplyPlanToProduce(formId);
        // 委外
        supplyPlanToOutsourcing(formId);
    }

    /**
     * 满足条件的情况下销售订单自动生成采购订单
     *
     * @param formId 业务单据id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult supplyPlanToPurchase(Long formId, String signPlace) {
        // 根据供货计划单id获取产品信息
        BizSupplyPlanBase planBase = supplyPlanService.getById(formId);
        List<Integer> stockUpList = Collections.singletonList(BizPdStockUpEnum.PURCHASE.getStockUp());
        List<BizSupplyPlanProductVo> saleOrderProducts = generationOrderMapper.selectProductByOrderId(formId, stockUpList, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isNotEmpty(saleOrderProducts)) {
            SysDecimalRespVo config = SystemConfigCache.getConfig(DecimalFormatUtil.AMOUNT_SETTING_KEY);
            // 关联产品主图
            List<Long> pdIds = saleOrderProducts.stream().map(BizSupplyPlanProductVo::getPdId).distinct().toList();
            Map<Long, String> pdMainImgPathMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
            for (BizSupplyPlanProductVo product : saleOrderProducts) {
                product.setPdMainPath(pdMainImgPathMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
                product.setSalePrice(DecimalFormatUtil.setBigDecimalScale(product.getSalePrice(), config));
            }
            doBuildPurchaseInfosAndSave(saleOrderProducts, planBase, signPlace);
        }
        return PcsBizEventResult.success();
    }

    /**
     * 按供应商生成采购草稿，交易币别默认使用组织本位币。
     *
     * @param supplyPlanProductVos 待采购产品
     * @param planBase 来源供货计划
     */
    public void doBuildPurchaseInfosAndSave(List<BizSupplyPlanProductVo> supplyPlanProductVos, BizSupplyPlanBase planBase) {
        doBuildPurchaseInfosAndSave(supplyPlanProductVos, planBase, resolveRequestSignPlace());
    }

    public void doBuildPurchaseInfosAndSave(List<BizSupplyPlanProductVo> supplyPlanProductVos,
                                            BizSupplyPlanBase planBase, String signPlace) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        //获取跟单员
        Long saleFollowerId = followerOrderService.getSaleFollowerId(planBase.getSaleOrderId(),
                planBase.getSourceOrderType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());

        // 校验供货商信息
        List<Long> supplierIds = supplyPlanProductVos.stream()
                .map(BizSupplyPlanProductVo::getSupplierId).filter(Objects::nonNull).toList();
        Map<Long, Long> makerMap = followerAllocationService.allocatePurchaseOrderMaker(planBase.getSaleOrderId(),
                planBase.getPreparedBy(),
                supplierIds,
                user.getOrgId(),
                user.getTenantId()
        );
        Map<Long, String> userIdNameMapByUserIds = sysUserQueryService.getUserIdNameMapByUserIds(new ArrayList<>(makerMap.values()));
        Map<Long, BpSupplierArchivesBase> supplierMap = new HashMap<>();
        if (CollUtil.isNotEmpty(supplierIds)) {
            List<BpSupplierArchivesBase> supplierInfoByIds = supplierArchivesService.listByIds(supplierIds);
            supplierMap = supplierInfoByIds.stream().collect(Collectors
                    .toMap(BpSupplierArchivesBase::getSupplierId, Function.identity(), (k1, k2) -> k1));
        }
        // 获取签约地点
        List<BizPurchaseOrderBase> purchaseOrderBases = new ArrayList<>();
        List<BizPurchaseOrderProduct> orderProducts = new ArrayList<>();
        List<WmsOrderTrace> orderTraces = new ArrayList<>();
        List<Long> pdIds = supplyPlanProductVos.stream().map(BizSupplyPlanProductVo::getPdId).toList();
        // 查询产品品牌
        List<PdInfoSpuBrandVo> pdInfoSpuBrandVos = pdInfoSpuTwoService.queryPdBrandByPdIds(pdIds);
        Map<Long, PdInfoSpuBrandVo> brandMap = new HashMap<>();
        if (CollUtil.isNotEmpty(pdInfoSpuBrandVos)) {
            brandMap = pdInfoSpuBrandVos.stream().collect(Collectors.toMap(PdInfoSpuBrandVo::getPdId, Function.identity()));
        }
        // 新采购交易独立于销售币别；拆单前统一读取本位币，避免逐单查询。
        MBaseData baseCurrency = orgBaseCurrencyService.getBaseCurrencyData(user.getOrgId(), user.getTenantId());
        if (Objects.isNull(baseCurrency)) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_NOT_SUPPORTED);
        }
        // 根据供应商进行拆单
        Map<Long, BizPurchaseOrderBase> resultMap = Maps.newHashMapWithExpectedSize(supplyPlanProductVos.size());
        Locale locale = UserLocaleContextHolder.getLocale();
        PdGuidePriceReqVo skuPriceReqVo = new PdGuidePriceReqVo();
        for (BizSupplyPlanProductVo e : supplyPlanProductVos) {
            skuPriceReqVo.setSkuPdId(e.getSkuPdId());
            skuPriceReqVo.setQuantity(e.getSkuPdCount());
            PdGuidePriceRespVo supplierSuggestedPrice = pdPriceSpuService.getSupplierSuggestedPrice(skuPriceReqVo);
            if (resultMap.containsKey(e.getSupplierId())) {
                BizPurchaseOrderBase orderBase = resultMap.get(e.getSupplierId());
                orderBase.setTotalOrderAmount(orderBase.getTotalProductAmount());
                // 采购订单相关产品信息
                BizPurchaseOrderProduct orderProduct = new BizPurchaseOrderProduct();
                BeanUtils.copyProperties(e, orderProduct);
                orderProduct.setPackageSnapshotId(e.getPackageSnapshotId());
                orderProduct.setSaleNum(e.getSkuPdCount());
                orderProduct.setPurchaseNum(e.getSkuPdCount());
                orderProduct.setSalePrice(e.getSalePrice());
                orderProduct.setPurchaseId(orderBase.getOrderId());
                // 处理产品品牌
                if (brandMap.containsKey(orderProduct.getPdId())) {
                    PdInfoSpuBrandVo spuBrandVo = brandMap.get(orderProduct.getPdId());
                    orderProduct.setBrandId(spuBrandVo.getBrandId());
                    orderProduct.setBrandNameCn(spuBrandVo.getBrandNameCn());
                    orderProduct.setBrandNameEn(spuBrandVo.getBrandNameEn());
                }
                if (Objects.nonNull(supplierSuggestedPrice) && Objects.nonNull(supplierSuggestedPrice.getPurchaseUnitPrice())) {
                    BigDecimal purchaseUnitPrice = supplierSuggestedPrice.getPurchaseUnitPrice();
                    orderProduct.setUnitPrice(purchaseUnitPrice);
                    BigDecimal multiply = settingAmountFormat(orderProduct.getPurchaseNum().multiply(purchaseUnitPrice));
                    orderProduct.setOrderPrice(multiply);
                }
                orderProducts.add(orderProduct);
            } else {
                // 采购订单基础信息
                BizPurchaseOrderBase orderBase = new BizPurchaseOrderBase();
                buildPurchaseOrderBaseInfo(e, orderBase, user, signPlace, supplierMap, planBase, locale);
                orderBase.setCurrencyId(baseCurrency.getBaseDataId());
                orderBase.setCurrencyName(baseCurrency.getEnName());
                orderBase.setCompanyName(user.getOrgName());
                // 采购订单相关产品信息
                BizPurchaseOrderProduct orderProduct = new BizPurchaseOrderProduct();
                BeanUtils.copyProperties(e, orderProduct);
                orderProduct.setPurchaseId(orderBase.getOrderId());
                orderProduct.setSaleNum(e.getSkuPdCount());
                orderProduct.setPurchaseNum(e.getSkuPdCount());
                orderProduct.setSalePrice(e.getSalePrice());
                if (Objects.nonNull(supplierSuggestedPrice) && Objects.nonNull(supplierSuggestedPrice.getPurchaseUnitPrice())) {
                    BigDecimal purchaseUnitPrice = supplierSuggestedPrice.getPurchaseUnitPrice();
                    orderProduct.setUnitPrice(purchaseUnitPrice);
                    BigDecimal multiply = settingAmountFormat(orderProduct.getPurchaseNum().multiply(purchaseUnitPrice));
                    orderProduct.setOrderPrice(multiply);
                }
                orderProducts.add(orderProduct);
                purchaseOrderBases.add(orderBase);
                resultMap.put(e.getSupplierId(), orderBase);
                // 插入溯源信息
                buildOrderTraceInfo(e, orderBase, orderTraces);
            }
        }

        Map<Long, List<BizPurchaseOrderProduct>> orderPdMap = orderProducts.stream().collect(Collectors.groupingBy(BizPurchaseOrderProduct::getPurchaseId));
        purchaseOrderBases.forEach(i -> {
            i.setFollowerId(saleFollowerId);
            if (orderPdMap.containsKey(i.getOrderId())) {
                List<BizPurchaseOrderProduct> bizPurchaseOrderProducts = orderPdMap.get(i.getOrderId());
                BigDecimal reduce = bizPurchaseOrderProducts.stream().map(BizPurchaseOrderProduct::getOrderPrice)
                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
                i.setTotalProductAmount(reduce);
                i.setTotalOrderAmount(reduce);
            }
            if (makerMap.containsKey(i.getSupplierId())) {
                i.setPreparedBy(makerMap.get(i.getSupplierId()));
                i.setPreparedName(userIdNameMapByUserIds.get(i.getPreparedBy()));
            } else {
                i.setPreparedBy(CommonConstants.SYSTEM_BY);
            }
        });

        orderTraceService.insertBatch(orderTraces);
        // selfService 当前类 此类写法会aop生效
        selfService.savePurchaseOrder(purchaseOrderBases, purchaseOrderBases.stream().map(BizPurchaseOrderBase::getOrderId).toList());
        orderProductService.saveBatch(orderProducts);

        // 发送待采购订单消息给分配到的制单人
        for (BizPurchaseOrderBase purchaseOrder : purchaseOrderBases) {
            if (!CommonConstants.SYSTEM_BY.equals(purchaseOrder.getPreparedBy()) && purchaseOrder.getPreparedBy() != null) {
                MessagePushParam messagePushParam = new MessagePushParam();
                messagePushParam.setToIds(Collections.singleton(purchaseOrder.getPreparedBy()));
                messagePushParam.setOrgId(purchaseOrder.getOrgId());
                messagePushParam.setTenantId(user.getTenantId());
                MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{purchaseOrder.getOrderCode()});
                messagePushParam.setBodyParam(bodyParam);
                messagePushParam.setMessageJumpParamVos(
                        messagePushParam.addMessageJump(purchaseOrder.getOrderId(), BizSourceBillTypeEnum.PURCHASE_ORDER, purchaseOrder.getOrderCode(), purchaseOrder.getPreparedBy()));
                MessagePushUtil.asyncPushMessage(MessageKeyEnum.PENDING_PURCHASE_ORDER_MSG, messagePushParam);
            }
        }

        List<WmsOrderRemark> remarks = new ArrayList<>();
        for (WmsOrderTrace trace : orderTraces) {
            //增加备注传递信息保存
            wmsOrderRemarkService.orderSaveAddRemark(trace.getOrderId(), trace.getOrderCode(), remarks);
        }
    }

    private String resolveRequestSignPlace() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        return purchaseOrderService.getIpAddr(attributes.getRequest());
    }

    /**
     * 供货计划单生成委外订单
     *
     * @param supplyPlanBase       供货计划单id
     * @param supplyPlanProductVos 供货计划单产品信息
     */
    private void doBuildOutsourcingAndSave(BizSupplyPlanBase supplyPlanBase, List<BizSupplyPlanProductVo> supplyPlanProductVos) {
        // 校验供货商信息
        List<Long> supplierIds = supplyPlanProductVos.stream().map(BizSupplyPlanProductVo::getSupplierId).filter(Objects::nonNull).toList();
        Map<Long, BpSupplierArchivesBase> supplierMap = new HashMap<>();
        if (CollUtil.isNotEmpty(supplierIds)) {
            List<BpSupplierArchivesBase> supplierInfoByIds = supplierArchivesService.listByIds(supplierIds);
            supplierMap = supplierInfoByIds.stream().collect(Collectors.toMap(BpSupplierArchivesBase::getSupplierId, Function.identity(), (k1, k2) -> k1));
        }
        // 获取签约地点
        List<PmOutsourcingOrder> outsourcingOrderBases = new ArrayList<>();
        List<PmOutsourcingOrderProduct> orderProducts = new ArrayList<>();
        List<PmOutsourcingOrderLogistics> orderLogistics = new ArrayList<>();
        List<BizOrderTransPlanCard> transPlanCards = new ArrayList<>();
        List<WmsOrderTrace> orderTraces = new ArrayList<>();
        // 根据供应商进行拆单
        Map<Long, PmOutsourcingOrder> resultMap = Maps.newHashMapWithExpectedSize(supplyPlanProductVos.size());
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        for (BizSupplyPlanProductVo supplyPlanProduct : supplyPlanProductVos) {
            if (resultMap.containsKey(supplyPlanProduct.getSupplierId())) {
                PmOutsourcingOrder orderBase = resultMap.get(supplyPlanProduct.getSupplierId());
                // 委外订单
                PmOutsourcingOrderProduct orderProduct = new PmOutsourcingOrderProduct();
                BeanUtils.copyProperties(supplyPlanProduct, orderProduct);
                orderProduct.setOrderId(orderBase.getOrderId());
                orderProducts.add(buildOutsourcingProductInfo(supplyPlanProduct, orderBase.getOrderId()));
                continue;
            }
            // 委外订单基础信息
            PmOutsourcingOrder orderBase = buildOutsourcingOrderInfo(supplyPlanBase, supplyPlanProduct, user, supplierMap);
            // 委外订单相关产品信息
            orderProducts.add(buildOutsourcingProductInfo(supplyPlanProduct, orderBase.getOrderId()));
            outsourcingOrderBases.add(orderBase);
            resultMap.put(supplyPlanProduct.getSupplierId(), orderBase);
            // 物流信息增加
            addOutsourcingOrderLogisticsInfo(orderLogistics, orderBase.getOrderId(), user);
            // 运输方案信息
            BizOrderTransPlanCard orderTransPlanCard = pmOutsourcingOrderService.getOrderTransPlanCard(orderBase);
            if (Objects.nonNull(orderTransPlanCard)) {
                transPlanCards.add(orderTransPlanCard);
            }
            // 插入溯源信息
            buildOutsourcingOrderTraceInfo(supplyPlanProduct, orderBase, orderTraces);
        }
        orderTraceService.insertBatch(orderTraces);
        // selfService 当前类 此类写法会aop生效
        selfService.saveOutsourcingOrder(outsourcingOrderBases, outsourcingOrderBases.stream().map(PmOutsourcingOrder::getOrderId).toList());
        // 新增产品信息
        pmOutsourcingOrderProductService.saveBatch(orderProducts);
        // 新增物流信息
        if (CollUtil.isNotEmpty(orderLogistics)) {
            pmOutsourcingOrderLogisticsService.saveBatch(orderLogistics);
        }
        // 新增运输方案
        if (CollUtil.isNotEmpty(transPlanCards)) {
            bizOrderTransPlanService.saveCardAndPlan(transPlanCards);
        }
        List<WmsOrderRemark> remarks = new ArrayList<>();
        for (WmsOrderTrace trace : orderTraces) {
            //增加备注传递信息保存
            wmsOrderRemarkService.orderSaveAddRemark(trace.getOrderId(), trace.getOrderCode(), remarks);
        }
    }


    /**
     * 供货计划单生成采购订单 保存采购订单
     *
     * @param purchaseOrderBases 采购订单
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.INSERT, ids = "#orderIds")
    public BaseResult<List<Long>> savePurchaseOrder(List<BizPurchaseOrderBase> purchaseOrderBases, List<Long> orderIds) {
        log.info("supplyPlanToPurchase savePurchaseOrder orderIds = {}", orderIds);
        purchaseOrderService.saveBatch(purchaseOrderBases);
        return BaseResult.ofSuccess(orderIds);
    }

    /**
     * 供货计划单生成采购订单 保存采购订单
     *
     * @param outsourcingOrderBases 委外订单
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.INSERT, ids = "#orderIds")
    public BaseResult<List<Long>> saveOutsourcingOrder(List<PmOutsourcingOrder> outsourcingOrderBases, List<Long> orderIds) {
        log.info("supplyPlanToPurchase saveOutsourcingOrder orderIds = {}", orderIds);
        pmOutsourcingOrderService.saveBatch(outsourcingOrderBases);
        return BaseResult.ofSuccess(orderIds);
    }


    private static void buildOrderTraceInfo(BizSupplyPlanProductVo e, BizPurchaseOrderBase orderBase, List<WmsOrderTrace> orderTraces) {
        WmsOrderTrace orderTrace = new WmsOrderTrace();
        orderTrace.setOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        orderTrace.setOrderId(orderBase.getOrderId());
        orderTrace.setOrderCode(orderBase.getOrderCode());
        orderTrace.setPreOrderId(e.getSupplyPlanId());
        orderTraces.add(orderTrace);
    }

    private static void buildOutsourcingOrderTraceInfo(BizSupplyPlanProductVo e, PmOutsourcingOrder orderBase, List<WmsOrderTrace> orderTraces) {
        WmsOrderTrace orderTrace = new WmsOrderTrace();
        orderTrace.setOrderType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        orderTrace.setOrderId(orderBase.getOrderId());
        orderTrace.setOrderCode(orderBase.getBillCode());
        orderTrace.setPreOrderId(orderBase.getSourceOrderId());
        orderTraces.add(orderTrace);
    }

    private void buildPurchaseOrderBaseInfo(BizSupplyPlanProductVo e,
                                            BizPurchaseOrderBase orderBase,
                                            SecurityUserInfo user,
                                            String signPlace,
                                            Map<Long, BpSupplierArchivesBase> supplierMap,
                                            BizSupplyPlanBase planBase,
                                            Locale locale) {
        BeanUtils.copyProperties(e, orderBase);
        long id = IdWorker.getId();
        orderBase.setOrderId(id);
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PURCHASE_ORDER,
                BizSourceBillTypeEnum.PURCHASE_ORDER, id, "", user.getOrgId(), user.getTenantId());
        orderBase.setOrderCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        orderBase.setOrderDate(new Date());
        orderBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        orderBase.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());
        orderBase.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        orderBase.setCreateBy(CommonConstants.SYSTEM_BY);
        orderBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
        orderBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        orderBase.setPreparedName(StringUtils.EMPTY);
        orderBase.setOrgId(user.getOrgId());
        orderBase.setSignPlace(signPlace);
        orderBase.setIsTemp(Boolean.TRUE);
        orderBase.setSourceOrderCreateBy(e.getPreparedBy());
        orderBase.setSourceOrderBy(e.getPreparedName());
        orderBase.setSourceOrderType(BizSourceBillTypeEnum.SUPPLY_PLAN.getValue());

        // 设置冻结关联信息（供货计划单源单信息）
        orderBase.setFreezeRelOrderId(planBase.getSourceOrderId());
        orderBase.setFreezeRelOrderCode(planBase.getSourceOrderCode());
        orderBase.setFreezeRelOrderType(planBase.getSourceOrderType());
        orderBase.setFreezeRelCreateBy(planBase.getSourceOrderBy());
        orderBase.setFreezeRelCreateName(planBase.getSourceOrderByName());

        if (Objects.nonNull(e.getSupplierId()) && supplierMap.containsKey(e.getSupplierId())) {
            BpSupplierArchivesBase supplierBase = supplierMap.get(e.getSupplierId());
            orderBase.setSupplierName(supplierBase.getSupplierName());
            orderBase.setSupplierCode(supplierBase.getSupplierCode());
        }
        orderBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        orderBase.setPreparedName(null);
        orderBase.setSaleInquiryId(planBase.getSaleInquiryId());
        orderBase.setSaleSheetCode(planBase.getSaleSheetCode());
        orderBase.setPurInquiryId(planBase.getPurInquiryId());
        orderBase.setPurSheetCode(planBase.getPurSheetCode());

    }

    /**
     * 组装委外订单信息
     *
     * @param supplyPlanBase 供货计划单
     * @param user           当前用户
     * @param supplierMap    供应商信息
     */
    private PmOutsourcingOrder buildOutsourcingOrderInfo(BizSupplyPlanBase supplyPlanBase,
                                                         BizSupplyPlanProductVo supplyPlanProduct,
                                                         SecurityUserInfo user,
                                                         Map<Long, BpSupplierArchivesBase> supplierMap) {
        PmOutsourcingOrder orderBase = new PmOutsourcingOrder();
        orderBase.setOrderId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OUTSOURCING_ORDER,
                BizSourceBillTypeEnum.OUTSOURCING_ORDER, orderBase.getOrderId(), "", user.getOrgId(), user.getTenantId());
        orderBase.setBillCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        orderBase.setBillDate(new Date());
        orderBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        orderBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        orderBase.setOrderFreezeStatus(false);

        // 销售订单信息
        orderBase.setSaleType(supplyPlanBase.getSaleOrderType());
        orderBase.setSaleId(supplyPlanBase.getSaleOrderId());
        orderBase.setSaleCode(supplyPlanBase.getSaleOrderCode());
        orderBase.setSaleCreateBy(supplyPlanBase.getSaleOrderBy());
        orderBase.setSaleCreateName(supplyPlanBase.getSaleOrderByName());

        // 源单信息
        orderBase.setSourceOrderId(supplyPlanBase.getId());
        orderBase.setSourceOrderType(BizSourceBillTypeEnum.SUPPLY_PLAN.getValue());
        orderBase.setSourceOrderCode(supplyPlanBase.getCode());
        orderBase.setSourceOrderPreparedBy(supplyPlanBase.getPreparedBy());
        orderBase.setSourceOrderPreparedName(supplyPlanBase.getPreparedName());

        // 设置库存冻结关联信息（供货计划单源单信息）
        orderBase.setFreezeRelOrderId(supplyPlanBase.getSourceOrderId());
        orderBase.setFreezeRelOrderCode(supplyPlanBase.getSourceOrderCode());
        orderBase.setFreezeRelOrderType(supplyPlanBase.getSourceOrderType());
        orderBase.setFreezeRelCreateBy(supplyPlanBase.getSourceOrderBy());
        orderBase.setFreezeRelCreateName(supplyPlanBase.getSourceOrderByName());

        if (Objects.nonNull(supplyPlanProduct.getSupplierId()) && supplierMap.containsKey(supplyPlanProduct.getSupplierId())) {
            BpSupplierArchivesBase supplierBase = supplierMap.get(supplyPlanProduct.getSupplierId());
            orderBase.setSupplierName(supplierBase.getSupplierName());
            orderBase.setSupplierId(supplierBase.getSupplierId());
        }
        orderBase.setIssueMaterialStatus(BizOrderComplateStatusEnum.INCOMPLETE.getValue());
        orderBase.setEntryStatus(WmsEntryStatusEnum.NO_ENTRY.getEntryStatus());
        orderBase.setPaymentStatus(BizOrderComplateStatusEnum.INCOMPLETE.getValue());
        orderBase.setSource(BizOrderSourceEnum.GENERATE.getValue());
        orderBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        orderBase.setPreparedName(StringUtils.EMPTY);
        orderBase.setOrgId(user.getOrgId());
        orderBase.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        orderBase.setTenantId(user.getTenantId());
        orderBase.setCreateBy(CommonConstants.SYSTEM_BY);
        orderBase.setCreateTime(new Date());
        orderBase.setUpdateBy(CommonConstants.SYSTEM_BY);
        orderBase.setUpdateTime(new Date());
        return orderBase;
    }

    /**
     * 构建委外订单物流信息
     *
     * @param orderLogistics 委外订单物流信息
     * @param orderId        委外订单ID
     * @param user           当前组织信息
     * @return 委外订单物流信息
     */
    private void addOutsourcingOrderLogisticsInfo(List<PmOutsourcingOrderLogistics> orderLogistics, Long orderId, SecurityUserInfo user) {
        SysOrgAddressee defaultAddress = sysOrgAddresseeService.getListData(Lists.newArrayList())
                .stream().filter(e -> e.getIsDefault().equals(DefaultStatusEnum.THE_DEFAULT.getKey()))
                .findFirst().orElse(null);

        if (Objects.isNull(defaultAddress)) {
            return;
        }

        PmOutsourcingOrderLogistics logistics = new PmOutsourcingOrderLogistics();
        logistics.setLogisticsId(IdWorker.getId());
        logistics.setOrderId(orderId);
        logistics.setReceiveUnit(user.getOrgName());
        logistics.setReceiveAddress(defaultAddress.getAddresseeAddress());
        logistics.setReceiveName(defaultAddress.getAddresseeName());
        logistics.setContactNumber(defaultAddress.getAddresseePhone());
        logistics.setPostcode(defaultAddress.getPostCode());
        orderLogistics.add(logistics);
    }

    /**
     * 委外订单产品信息获取
     *
     * @param supplyPlanProduct 供货计划单产品信息
     * @param orderId           委外订单id
     * @return 委外订单产品信息
     */
    private PmOutsourcingOrderProduct buildOutsourcingProductInfo(BizSupplyPlanProductVo supplyPlanProduct, Long orderId) {
        PmOutsourcingOrderProduct orderProduct = new PmOutsourcingOrderProduct();
        BeanUtils.copyProperties(supplyPlanProduct, orderProduct);
        orderProduct.setOrderId(orderId);
        orderProduct.setSaleNum(supplyPlanProduct.getSkuPdCount());
        orderProduct.setReplenishmentQuantity(BigDecimal.ZERO);
        orderProduct.setProductionNum(supplyPlanProduct.getSkuPdCount());
        return orderProduct;
    }

    /**
     * 根据skuid集合获取生产周期信息
     *
     * @param skuPdIds skuid集合
     * @return 生产周期信息
     */
    private Map<Long, String> getPdProductionCycle(List<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return Maps.newHashMap();
        }
        List<PdInfoSku> pdInfoSkus = pdInfoSkuService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<PdInfoSku>().in(PdInfoSku::getSkuPdId, skuPdIds));
        return pdInfoSkus.stream()
                .collect(HashMap::new, (map, item) ->
                        map.put(item.getSkuPdId(), item.getProductionCycle()), HashMap::putAll);
    }

    /**
     * 供货计划单生成备货方式为生产的下游单据
     *
     * @param formId 订单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult supplyPlanToProduce(Long formId) {
        // 根据供货计划单id获取产品信息
        BizSupplyPlanBase planBase = supplyPlanService.getById(formId);
        List<Integer> stockUpList = Collections.singletonList(BizPdStockUpEnum.PRODUCTION.getStockUp());
        List<BizSupplyPlanProductVo> saleOrderProducts = generationOrderMapper.selectProductByOrderId(formId, stockUpList, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isNotEmpty(saleOrderProducts)) {
            SysDecimalRespVo config = SystemConfigCache.getConfig(DecimalFormatUtil.AMOUNT_SETTING_KEY);
            // 关联产品主图
            List<Long> pdIds = saleOrderProducts.stream().map(BizSupplyPlanProductVo::getPdId).distinct().toList();
            Map<Long, String> pdMainImgPathMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
            for (BizSupplyPlanProductVo product : saleOrderProducts) {
                product.setPdMainPath(pdMainImgPathMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
                product.setSalePrice(DecimalFormatUtil.setBigDecimalScale(product.getSalePrice(), config));
            }
            generateProductionOrder(planBase, saleOrderProducts);
        }
        return PcsBizEventResult.success();

    }

    /**
     * 供货计划单生成委外订单
     *
     * @param formId 供货计划单id
     */
    public PcsBizEventResult supplyPlanToOutsourcing(Long formId) {
        // 根据供货计划单id获取产品信息
        BizSupplyPlanBase supplyPlanBase = supplyPlanService.getById(formId);
        List<Integer> stockUpList = Arrays.asList(BizPdStockUpEnum.OUTSOURCING.getStockUp());
        List<BizSupplyPlanProductVo> saleOrderProducts = generationOrderMapper.selectProductByOrderId(formId, stockUpList, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isNotEmpty(saleOrderProducts)) {
            doBuildOutsourcingAndSave(supplyPlanBase, saleOrderProducts);
        }
        return PcsBizEventResult.success();
    }

    /**
     * 生成生产任务单
     *
     * @param supplyPlanBase     供货计划单基础信息
     * @param supplyPlanProducts 供货计划单产品信息
     */
    private void generateProductionOrder(BizSupplyPlanBase supplyPlanBase, List<BizSupplyPlanProductVo> supplyPlanProducts) {
        if (CollUtil.isEmpty(supplyPlanProducts)) {
            return;
        }
        List<Long> skuPdIds = supplyPlanProducts.stream().map(BizSupplyPlanProductVo::getSkuPdId).distinct().toList();
        // 构建并保存生产任务单基本信息
        long orderId = IdWorker.getId();
        BizProductionOrderBase productionOrderBase = new BizProductionOrderBase();
        buildAndSaveProductionBaseInfo(productionOrderBase, orderId, supplyPlanBase);

        // 构建并保存生产任务单产品信息
        buildAndSaveProductionOrderProduct(skuPdIds, supplyPlanProducts, orderId);
        // 构建并保存订单溯源信息及备注传递信息
        buildAndSaveTraceAndRemarkInfo(supplyPlanBase.getId(), orderId, productionOrderBase);
    }

    private void buildAndSaveTraceAndRemarkInfo(Long formId, long id, BizProductionOrderBase productionOrderBase) {
        //插入订单溯源信息
        orderTraceService.insert(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET, id,
                productionOrderBase.getOrderCode(), formId);
        //增加备注传递信息保存
        List<WmsOrderRemark> wmsOrderRemarkList = new ArrayList<>();
        wmsOrderRemarkService.orderSaveAddRemark(id, productionOrderBase.getOrderCode(), wmsOrderRemarkList);
    }

    private void buildAndSaveProductionOrderProduct(List<Long> skuPdIds, List<BizSupplyPlanProductVo> supplyPlanProducts, long orderId) {
        Map<Long, String> supplierMap = getPdProductionCycle(skuPdIds);
        List<BizProductionOrderProduct> orderProducts = new ArrayList<>(supplyPlanProducts.size());
        supplyPlanProducts.forEach(i -> {
            BizProductionOrderProduct product = new BizProductionOrderProduct();
            BeanUtils.copyProperties(i, product);
            product.setId(IdWorker.getId());
            product.setOrderId(orderId);
            product.setSaleNum(i.getSkuPdCount());
            product.setProductionNum(i.getSkuPdCount());
            // 设置成本单价为空
            product.setUnitPrice(null);
            product.setSource(BizOrderSourceEnum.GENERATE.getValue());
            product.setReplenishmentQuantity(BigDecimal.ZERO);
            product.setProductionCycle(ObjectUtil.isNull(supplierMap) ? null : supplierMap.get(i.getSkuPdId()));
            orderProducts.add(product);
        });
        productionOrderProductService.saveBatch(orderProducts);
    }

    private void buildAndSaveProductionBaseInfo(BizProductionOrderBase productionOrderBase,
                                                long id,
                                                BizSupplyPlanBase supplyPlanBase) {
        productionOrderBase.setId(id);
        SecurityUserInfo user = SecurityUtil.getUser();

        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCTION_TASK_SHEET, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET,
                productionOrderBase.getId(), productionOrderBase.getOrderCode(), supplyPlanBase.getOrgId(), supplyPlanBase.getTenantId());
        productionOrderBase.setOrderCode(billService.getCodeAndValidRepeat(paramVo));

        productionOrderBase.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        productionOrderBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        productionOrderBase.setOrderTime(new Date());
        productionOrderBase.setCreateBy(CommonConstants.SYSTEM_BY);
        productionOrderBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        productionOrderBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        productionOrderBase.setPreparedName("");
        SysOrganization organization = organizationService.getById(user.getOrgId());
        if (ObjectUtil.isNotNull(organization)) {
            productionOrderBase.setOrgId(organization.getOrgId());
            productionOrderBase.setOrgName(organization.getOrgName());
        }
        // 销售订单信息
        productionOrderBase.setSaleId(supplyPlanBase.getSaleOrderId());
        productionOrderBase.setSaleCode(supplyPlanBase.getSaleOrderCode());
        productionOrderBase.setSaleType(supplyPlanBase.getSaleOrderType());
        productionOrderBase.setSaleCreateBy(supplyPlanBase.getSaleOrderBy());
        productionOrderBase.setSaleCreateName(supplyPlanBase.getSaleOrderByName());
        // 源单类型信息
        productionOrderBase.setSourceOrderId(supplyPlanBase.getId());
        productionOrderBase.setSourceOrderCode(supplyPlanBase.getCode());
        productionOrderBase.setSourcePreparedBy(supplyPlanBase.getPreparedBy());
        productionOrderBase.setSourcePreparedName(supplyPlanBase.getPreparedName());
        // 填充库存冻结目标单据信息
        productionOrderBase.setFreezeRelOrderId(supplyPlanBase.getSourceOrderId());
        productionOrderBase.setFreezeRelOrderCode(supplyPlanBase.getSourceOrderCode());
        productionOrderBase.setFreezeRelOrderType(supplyPlanBase.getSourceOrderType());
        productionOrderBase.setFreezeRelCreateBy(supplyPlanBase.getSourceOrderBy());
        productionOrderBase.setFreezeRelCreateName(supplyPlanBase.getSourceOrderByName());

        productionOrderBase.setEstimatedDeliveryDate(new Date());
        productionOrderBase.setCustomerId(supplyPlanBase.getCustomerId());
        productionOrderBase.setOriginalCustomerId(supplyPlanBase.getOriginalCustomerId());
        productionOrderBase.setCustomerCode(supplyPlanBase.getCustomerCode());
        productionOrderBase.setIsTemp(Boolean.TRUE);
        productionOrderBaseService.save(productionOrderBase);
    }

    /**
     * 供货计划单提交生成/合并出运计划单
     * 拆单后多张供货计划单对应一张出运计划单：
     * 1.源单下不存在有效出运计划单 -> 首次生成：要求源单下存在入库可发的货（计划单库存备货行，或生产/采购/委外入库已回写），
     *   否则不建单，等待入库审批链再次触发；整单有货可发时聚合中的产品占行（已全部发完的除外），sku行只建有剩余应发的
     *   （见 shippablePdIds；spu行=订单总量，sku行=累计量）
     * 2.未完成（含执行中待审核/驳回）-> 同pdId+skuPdId+备货方式更新sku标品/赠品/应发数量，无则新增sku行，
     *   整单有货可发时聚合内缺失的产品一律补spu行（判据同 shippablePdIds，没有可发桶的产品补成无sku的纯spu行；
     *   已全部发完的产品不补）
     * 3.已完成/执行中已审批通过 -> 仅更新已存在匹配sku的标品/赠品数量（订单口径=全部计划单累计），无匹配不补；
     *   其已发送数量即已承载量（执行中已审批=本单已发，已完成=实际出库，历史空出库回退计划口径）：
     *   新建/合并的未完成单 应发=聚合累计-已承载、已发=已承载
     * spu行orderNum任何分支都不更新（首次生成带下的即为总量），只调sku数量
     *
     * <p>出运计划单的订单数量与应发数量固定取供货计划指定量（标品+赠品），首次生成后不再变更；
     * 超量入库（含工厂直发超收）带来的超量承诺只体现在备货数量的实时承诺视图，不抬高订单数量
     * 与应发数量，超量部分由拆单的超量兜底路径承接。</p>
     *
     * @param id 供货计划单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void supplyPlanToWmsInvoice(Long id) {
        BizSupplyPlanBase supplyPlanBase = supplyPlanService.checkAndGetById(id);
        rebuildInvoiceBySourceOrder(supplyPlanBase.getSourceOrderId());
    }

    /**
     * 汇总销售订单下全部已提交供货计划，更新或新建出运计划单。
     * 1. 已完成单据及执行中且已审批通过的单据：只更新已有SKU行的标品、赠品数量，保留原产品行和SKU行。
     * 2. 未完成单据：合并为一张，按汇总结果增删产品和SKU行。任一产品有可发库存时，补上仍有待发需求的全部产品；尚无可发库存的产品可只有产品行、没有SKU行，计划发货量为0，入库后再补齐。
     * 3. 没有未完成单据时：有剩余待发产品且存在可发库存才新建出运计划单；已由其他有效出运单全部安排的产品不再补行。
     * SKU订单数量取全部已提交供货计划的累计数量。已发数量取已完成或执行中且已审批出运单已安排的数量，应发数量为订单数量减已发数量。
     *
     * @param sourceOrderId 销售订单id（出运单的源单）
     * @return 合并时删除的多余未完成出运计划单，供调用方发送通知
     */
    @Transactional(rollbackFor = Exception.class)
    public List<WmsInvoiceBase> rebuildInvoiceBySourceOrder(Long sourceOrderId) {
        SupplyPlanAggregate aggregate = supplyPlanAggregateQueryService.aggregateSubmitted(sourceOrderId);
        return rebuildInvoiceBySourceOrder(sourceOrderId, aggregate);
    }

    /**
     * 出运撤回回退状态后，按最新供货恢复待发 SKU；无有效供货来源的单据沿用自身产品。
     * 来源 ID 已由撤回完成链路读取并锁定的本组织出运单取得，不接收前端自由指定的来源。
     */
    @Transactional(rollbackFor = Exception.class)
    public void rebuildRevokedInvoiceBySourceOrder(Long sourceOrderId) {
        SupplyPlanAggregate aggregate = supplyPlanAggregateQueryService.aggregateSubmitted(sourceOrderId);
        if (!aggregate.hasUsableProduct()) {
            return;
        }
        rebuildInvoiceBySourceOrder(sourceOrderId, aggregate);
    }

    private List<WmsInvoiceBase> rebuildInvoiceBySourceOrder(Long sourceOrderId, SupplyPlanAggregate aggregate) {
        List<WmsInvoiceBase> invoiceBaseList = getActiveInvoiceBySourceOrderId(sourceOrderId);
        List<WmsInvoiceBase> finishedList = invoiceBaseList.stream().filter(this::isInvoiceFinished).toList();
        // 已完成/执行中已审批：只刷新标品/赠品数量
        finishedList.forEach(invoice -> refreshFinishedInvoiceSkuQuantity(invoice, aggregate));
        // 已完成/执行中已审批出运单已承载数量：新建/合并的未完成单 应发=累计-已承载、已发=已承载
        Map<String, BigDecimal> carriedByKey = sumCarriedSkuQuantity(finishedList);
        List<WmsInvoiceBase> unFinishedList = invoiceBaseList.stream().filter(invoice -> !isInvoiceFinished(invoice)).toList();
        // 多张未完成单合并为一张：保留最早创建的那张
        WmsInvoiceBase keep = unFinishedList.stream()
                .min(Comparator.comparing(WmsInvoiceBase::getCreateTime, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(WmsInvoiceBase::getInvoiceId))
                .orElse(null);
        // 已全额分派的产品不重复生成新单；已有拆单是否保留，另按实际剩余量判定。
        // 分派量只统计删除后仍留在源单下的单：removed单即将物理删除、分派随删除释放，keep自身的分派也不能算，
        // 全部未完成单都排除，否则多张未完成单合并时会把已释放分派的产品误判成"已发完"、产品整单丢失
        Set<Long> excludeInvoiceIds = unFinishedList.stream()
                .map(WmsInvoiceBase::getInvoiceId).collect(Collectors.toSet());
        Map<Long, BigDecimal> assignedByPdId = sumAssignedByPdId(invoiceBaseList, excludeInvoiceIds);
        Set<Long> fullyCarriedPdIds = fullyCarriedPdIds(aggregate, assignedByPdId);
        // 首次建单和合并时补齐产品行共用一次可发库存判断，避免两处规则不同而漏掉产品；
        // 后提交的供货计划中，尚无可发库存的产品也需补入出运单，避免遗漏商品。
        Set<Long> shippablePdIds = shippablePdIds(aggregate, carriedByKey, fullyCarriedPdIds);
        if (CollUtil.isEmpty(unFinishedList)) {
            // 无未完成单：首次生成/只剩已完成单，按全部已提交计划单聚合新建
            // 没有待发产品或整单都没有可发库存时不建单；可以建单时，补齐所有仍需安排发货的产品行。
            if (shippablePdIds.isEmpty()) {
                log.info("出运计划单按销售订单重建跳过：源单下整单无货可发或产品已全部发完, sourceOrderId = {}", sourceOrderId);
                return Collections.emptyList();
            }
            createInvoiceBySupplyPlan(aggregate, carriedByKey, shippablePdIds);
            return Collections.emptyList();
        }
        if (Objects.isNull(keep)) {
            return Collections.emptyList();
        }
        List<WmsInvoiceBase> removed = unFinishedList.stream()
                .filter(i -> !Objects.equals(i.getInvoiceId(), keep.getInvoiceId())).toList();
        if (CollUtil.isNotEmpty(removed)) {
            // 删除前：取消待审核单的在途审批流；被删单若是合并子单，联动母单（删复制行/拆散合并）
            handleRemovedUnFinishedInvoices(removed, keep);
            invoiceService.physicalDelete(removed.stream().map(WmsInvoiceBase::getInvoiceId).toList());
        }
        // 原单保留全量sku订单量，不能据此清空拆单；当前sku发完但产品未发完时只保留spu。
        Set<Long> fullyShippedPdIds = fullyShippedPdIds(aggregate, carriedByKey, unsubmittedProductIds(keep));
        Set<Long> retainedPdIds = new HashSet<>(aggregate.getProductByPdId().keySet());
        retainedPdIds.removeAll(fullyShippedPdIds);
        ChildSkuFinalState childState = syncInvoiceSkuQuantities(keep, aggregate, true, carriedByKey, retainedPdIds,
                fullyShippedPdIds);
        // 子单被合并发货单引用时，母单上的复制行（产品行sourceInvoiceId=子单id）联动同步
        syncMergedParentInvoice(keep, childState);
        return removed;
    }

    /**
     * 销售变更后同步出运计划的订单数量。已审批批次沿用原已发快照，待安排的单据按生效出运量重算。
     *
     * @param sourceOrderId 原销售订单ID
     */
    public void refreshInvoiceOrderQuantitiesForSaleChange(Long sourceOrderId) {
        log.debug("开始同步销售变更后的出运订单数量，saleId={}", sourceOrderId);
        // 1. 汇总生效批次承接量，用于尚未生效的单据计算待发余量。
        SupplyPlanAggregate aggregate = supplyPlanAggregateQueryService.aggregateSubmitted(sourceOrderId);
        List<WmsInvoiceBase> invoices = getActiveInvoiceBySourceOrderId(sourceOrderId);
        if (invoices.isEmpty()) {
            return;
        }
        Map<Long, WmsInvoiceBase> heads = invoices.stream().collect(Collectors.toMap(WmsInvoiceBase::getInvoiceId, Function.identity()));
        List<WmsInvoiceProduct> products = wmsInvoiceProductService.queryByOrderIdsForRebuild(new ArrayList<>(heads.keySet()));
        Map<String, BigDecimal> carried = new HashMap<>();
        for (WmsInvoiceProduct product : products) {
            WmsInvoiceBase head = heads.get(product.getSourceInvoiceId());
            if (isInvoiceFinished(head)) {
                for (WmsInvoiceProductSku sku : product.getSkuList()) {
                    String key = BizSupplyPlanAggregateQueryService.skuStockUpKey(product.getPdId(), sku.getSkuPdId(), sku.getStockUp());
                    carried.merge(key, carriedSkuQuantity(sku, Objects.equals(head.getBillStatus(),
                            BizOrderStatusEnum.COMPLETED.getValue())), BigDecimal::add);
                }
            }
        }
        // 2. 同步订单量；历史批次与待安排单据分别使用各自的已发口径。
        List<WmsInvoiceProduct> productUpdates = new ArrayList<>();
        List<WmsInvoiceProductSku> skuUpdates = new ArrayList<>();
        for (WmsInvoiceProduct product : products) {
            BizSupplyPlanProduct supplied = aggregate.getProductByPdId().get(product.getPdId());
            WmsInvoiceProduct row = new WmsInvoiceProduct();
            row.setInvoiceProductId(product.getInvoiceProductId());
            row.setOrderNum(supplied == null ? BigDecimal.ZERO : AmountUtil.add(supplied.getNormalQuantity(), supplied.getGiveawayQuantity()));
            productUpdates.add(row);
            boolean keepSentSnapshot = isInvoiceFinished(heads.get(product.getSourceInvoiceId()));
            for (WmsInvoiceProductSku old : product.getSkuList()) {
                String key = BizSupplyPlanAggregateQueryService.skuStockUpKey(product.getPdId(), old.getSkuPdId(), old.getStockUp());
                SkuQuantityAgg agg = aggregate.getSkuQuantityMap().get(key);
                BigDecimal total = agg == null ? BigDecimal.ZERO : agg.total();
                WmsInvoiceProductSku sku = new WmsInvoiceProductSku();
                sku.setInvoiceProductSkuId(old.getInvoiceProductSkuId());
                sku.setSkuNormalQuantity(agg == null ? BigDecimal.ZERO : agg.getNormalQuantity());
                sku.setSkuGiveawayQuantity(agg == null ? BigDecimal.ZERO : agg.getGiveawayQuantity());
                if (keepSentSnapshot) {
                    // 变更可能发生在后续批次出库后，不能将后续发货量回写到原批次。
                    sku.setSkuShouldBeCount(remainingShouldBeCount(total, old.getSkuSentCount()));
                } else {
                    BigDecimal alreadyCarried = carried.getOrDefault(key, BigDecimal.ZERO);
                    if (alreadyCarried.signum() < 0 || alreadyCarried.compareTo(total) > 0) {
                        throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
                    }
                    fillCarriedSentQuantity(sku, alreadyCarried, sku.getSkuNormalQuantity());
                    sku.setSkuShouldBeCount(total.subtract(alreadyCarried));
                }
                skuUpdates.add(sku);
            }
        }
        if (!productUpdates.isEmpty()) {
            wmsInvoiceProductService.updateBatchById(productUpdates);
        }
        if (!skuUpdates.isEmpty()) {
            wmsInvoiceProductSkuService.updateBatchById(skuUpdates);
        }
        log.info("销售变更后出运计划单数量已更新，saleId={}，skuCount={}", sourceOrderId, skuUpdates.size());
    }

    /**
     * 删除需要重建的普通出运计划单后，按剩余待发数量新建出运计划单；保留的单据不合并、不删除，也不重新生成下游单据。
     *
     * @param sourceOrderId 已完成数量回写的原销售订单ID
     * @return 新出运计划单主键，无可发余量时返回 null
     */
    @Transactional(rollbackFor = Exception.class)
    public Long createRemainingInvoiceForSaleChange(Long sourceOrderId) {
        log.debug("开始按销售变更后的剩余待发数量重建出运计划单，saleId={}", sourceOrderId);
        SupplyPlanAggregate aggregate = supplyPlanAggregateQueryService.aggregateSubmitted(sourceOrderId);
        List<WmsInvoiceBase> retained = getActiveInvoiceBySourceOrderId(sourceOrderId);
        // 同时包含普通发货和直发的出运计划单仍占用其已安排数量，新建出运计划单时不能重复分配。
        Map<String, BigDecimal> carried = sumCarriedSkuQuantity(retained);
        // 出运产品上的订单数量不等于本批发货数量；按每个SKU的剩余待发数量判断是否需要新建出运计划单。
        Set<Long> remainingProducts = aggregate.getSkuQuantityMap().values().stream()
                .filter(row -> remainingShouldBeCount(row.total(), carried.get(row.key())).signum() > 0)
                .map(SkuQuantityAgg::getPdId).collect(Collectors.toSet());
        Set<Long> shippable = shippablePdIds(aggregate, carried, Set.of());
        shippable.retainAll(remainingProducts);
        if (shippable.isEmpty()) {
            log.debug("销售变更后无可发余量，saleId={}", sourceOrderId);
            return null;
        }
        Long invoiceId = createInvoiceBySupplyPlan(aggregate, carried, shippable);
        log.info("销售变更后已按剩余待发数量新建出运计划单，saleId={}，invoiceId={}，productCount={}", sourceOrderId, invoiceId, shippable.size());
        return invoiceId;
    }

    /**
     * 只查询当前数据，判断删除指定出运计划单后是否还能生成新的出运计划单。
     * 销售变更会先删除再重建；若删除后没有剩余待发产品或可发库存，就不能生成新单，因此删除前需要检查。
     * 判断规则与重建时共用shippablePdIds。已安排数量只统计删除后保留的出运计划单，避免把待删单据的数量也扣掉，导致误判没有剩余待发数量。
     *
     * @param sourceOrderId   销售订单id
     * @param plannedRemovals 调用方即将物理删除的出运计划单
     * @return true=删除后重建可生成出运计划单
     */
    public boolean canRebuildInvoiceBySourceOrder(Long sourceOrderId, List<WmsInvoiceBase> plannedRemovals) {
        SupplyPlanAggregate aggregate = supplyPlanAggregateQueryService.aggregateSubmitted(sourceOrderId);
        Set<Long> removalIdSet = CollUtil.emptyIfNull(plannedRemovals).stream()
                .map(WmsInvoiceBase::getInvoiceId).collect(Collectors.toSet());
        List<WmsInvoiceBase> invoiceBaseList = getActiveInvoiceBySourceOrderId(sourceOrderId);
        List<WmsInvoiceBase> carriedInvoiceList = invoiceBaseList.stream()
                .filter(this::isInvoiceFinished)
                .filter(invoice -> !removalIdSet.contains(invoice.getInvoiceId()))
                .toList();
        // 已分派量排除即将删除的单，与重建同口径：删除后剩余单的分派才构成"已发完"
        Map<Long, BigDecimal> assignedByPdId = sumAssignedByPdId(invoiceBaseList, removalIdSet);
        Set<Long> fullyCarriedPdIds = fullyCarriedPdIds(aggregate, assignedByPdId);
        return !shippablePdIds(aggregate, sumCarriedSkuQuantity(carriedInvoiceList), fullyCarriedPdIds).isEmpty();
    }

    /**
     * 重建删除多余未完成单前的联动处理：
     * 1.待审核单先取消在途审批流（与出运撤回 doRevoke 语义一致，避免审批任务悬挂在已删单上）
     * 2.被删单若是合并子单（合并校验要求子单未完成，故被删单大概率是子单），母单联动：
     *   母单剩余子单>=2：仅从母单删除被删子单的复制行（sourceInvoiceId=被删子单id的产品/sku行）；
     *   母单剩余子单==1：删除母单、剩余子单还原为普通单（放出，parentId置空、isMerged置false）；
     *   母单剩余子单==0：删除母单
     *
     * @param removed 即将被物理删除的多余未完成出运单
     * @param keep    本次保留的出运单（放出母单唯一剩余子单时若为keep需同步内存对象，供后续母单联动判断）
     */
    private void handleRemovedUnFinishedInvoices(List<WmsInvoiceBase> removed, WmsInvoiceBase keep) {
        // 1、待审核的取消在途审批流
        List<Long> pendingIdList = removed.stream()
                .filter(i -> PcsFlowStateEnum.PENDING.getCode().equals(i.getFlowState()))
                .map(WmsInvoiceBase::getInvoiceId).toList();
        if (CollUtil.isNotEmpty(pendingIdList)) {
            processOperation.batchCancel(pendingIdList);
        }
        // 2、合并母单联动
        Set<Long> removedIds = removed.stream().map(WmsInvoiceBase::getInvoiceId).collect(Collectors.toSet());
        Map<Long, List<WmsInvoiceBase>> removedByParent = removed.stream()
                .filter(i -> Objects.nonNull(i.getParentId()) && !Objects.equals(i.getParentId(), 0L))
                .collect(Collectors.groupingBy(WmsInvoiceBase::getParentId));
        for (Map.Entry<Long, List<WmsInvoiceBase>> entry : removedByParent.entrySet()) {
            Long parentId = entry.getKey();
            WmsInvoiceBase parent = invoiceService.getById(parentId);
            if (Objects.isNull(parent) || !NormalDeleteEnum.NORMAL.getKey().equals(parent.getDeleteFlag())
                    || BizOrderStatusEnum.CANCELLED.getValue().equals(parent.getBillStatus())
                    || BizOrderStatusEnum.CLOSED.getValue().equals(parent.getBillStatus())) {
                continue;
            }
            List<WmsInvoiceBase> survivors = invoiceService.list(new LambdaQueryWrapper<WmsInvoiceBase>()
                    .eq(WmsInvoiceBase::getParentId, parentId)
                    .eq(WmsInvoiceBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                    .notIn(WmsInvoiceBase::getInvoiceId, removedIds));
            if (survivors.size() >= 2) {
                // 母单仍有多个子单：只清理被删子单在母单上的复制行
                removeParentRowsOfChildren(parent, entry.getValue());
                continue;
            }
            if (survivors.size() == 1) {
                // 只剩一个子单：删除母单并把该子单放出为普通单
                WmsInvoiceBase survivor = survivors.get(0);
                invoiceService.update(new LambdaUpdateWrapper<WmsInvoiceBase>()
                        .set(WmsInvoiceBase::getParentId, null)
                        .set(WmsInvoiceBase::getIsMerged, false)
                        .eq(WmsInvoiceBase::getInvoiceId, survivor.getInvoiceId()));
                // keep被放出时同步内存对象，避免后续 syncMergedParentInvoice 用旧parentId误联动
                if (Objects.equals(keep.getInvoiceId(), survivor.getInvoiceId())) {
                    keep.setParentId(null);
                    keep.setIsMerged(false);
                }
            }
            invoiceService.physicalDelete(Collections.singletonList(parentId));
        }
    }

    /**
     * 从合并母单上删除指定子单对应的复制行（产品行sourceInvoiceId=子单id，连同其sku行）
     */
    private void removeParentRowsOfChildren(WmsInvoiceBase parent, List<WmsInvoiceBase> children) {
        Set<Long> childIds = children.stream().map(WmsInvoiceBase::getInvoiceId).collect(Collectors.toSet());
        List<Long> removePdIds = wmsInvoiceProductService.queryByOrderId(parent.getInvoiceId()).stream()
                .filter(pd -> Objects.nonNull(pd.getSourceInvoiceId()) && childIds.contains(pd.getSourceInvoiceId()))
                .map(WmsInvoiceProduct::getInvoiceProductId).toList();
        if (CollUtil.isEmpty(removePdIds)) {
            return;
        }
        List<Long> removeSkuIds = wmsInvoiceProductSkuService.getInvoiceProductSkuListByProductIdList(removePdIds)
                .stream().map(WmsInvoiceProductSku::getInvoiceProductSkuId).toList();
        if (CollUtil.isNotEmpty(removeSkuIds)) {
            wmsInvoiceProductSkuService.removeByIds(removeSkuIds);
        }
        wmsInvoiceProductService.removeByIds(removePdIds);
    }

    /**
     * 重建同步后子单sku终态（同事务内一级缓存会复用旧查询结果，母单联动必须以此为准，不能重查子单）
     */
    private static class ChildSkuFinalState {
        /**
         * pdId -> 子单产品行（含本次新增）
         */
        private final Map<Long, WmsInvoiceProduct> pdByPdId = new LinkedHashMap<>();
        /**
         * pdId -> 子单sku行终值（含本次新增，已删除行不在其中）
         */
        private final Map<Long, List<WmsInvoiceProductSku>> skuListByPdId = new LinkedHashMap<>();

        private void add(WmsInvoiceProduct pd, WmsInvoiceProductSku sku) {
            pdByPdId.putIfAbsent(pd.getPdId(), pd);
            skuListByPdId.computeIfAbsent(pd.getPdId(), k -> new ArrayList<>()).add(sku);
        }
    }

    /**
     * 供货计划单重建同步子单后，联动更新合并母单上属于该子单的产品/sku复制行：
     * 已有行刷新订单口径/应发/已发（计划发货、备货、本次发送等拣配出库字段属母单操作，不覆盖）、
     * 子单新增行补到母单、子单已删除行从母单删除；其他子单对应行不受影响
     */
    private void syncMergedParentInvoice(WmsInvoiceBase child, ChildSkuFinalState childState) {
        if (Objects.isNull(child.getParentId()) || Objects.equals(child.getParentId(), 0L)) {
            return;
        }
        WmsInvoiceBase parent = invoiceService.getById(child.getParentId());
        if (Objects.isNull(parent) || !NormalDeleteEnum.NORMAL.getKey().equals(parent.getDeleteFlag())
                || BizOrderStatusEnum.CANCELLED.getValue().equals(parent.getBillStatus())
                || BizOrderStatusEnum.CLOSED.getValue().equals(parent.getBillStatus())) {
            return;
        }
        List<WmsInvoiceProduct> childParentProducts = wmsInvoiceProductService.queryByOrderIdForAllocation(parent.getInvoiceId())
                .stream().filter(pd -> Objects.equals(pd.getSourceInvoiceId(), child.getInvoiceId())).toList();
        Map<String, WmsInvoiceProductSku> parentSkuByKey = queryInvoiceSkuKeyMap(childParentProducts);
        Map<Long, WmsInvoiceProduct> parentPdByPdId = childParentProducts.stream()
                .collect(Collectors.toMap(WmsInvoiceProduct::getPdId, Function.identity(), (v1, v2) -> v1));

        List<WmsInvoiceProductSku> updateSkuList = new ArrayList<>();
        List<WmsInvoiceProduct> addPdList = new ArrayList<>();
        List<WmsInvoiceProductSku> addSkuList = new ArrayList<>();
        Set<String> validKeys = new HashSet<>();
        for (Map.Entry<Long, WmsInvoiceProduct> entry : childState.pdByPdId.entrySet()) {
            Long pdId = entry.getKey();
            WmsInvoiceProduct parentPd = parentPdByPdId.get(pdId);
            if (Objects.isNull(parentPd)) {
                parentPd = copyParentProductRow(entry.getValue(), parent, child);
                parentPdByPdId.put(pdId, parentPd);
                addPdList.add(parentPd);
            }
            for (WmsInvoiceProductSku childSku : CollUtil.emptyIfNull(childState.skuListByPdId.get(pdId))) {
                String key = BizSupplyPlanAggregateQueryService.skuStockUpKey(pdId, childSku.getSkuPdId(),
                        childSku.getStockUp());
                validKeys.add(key);
                WmsInvoiceProductSku parentSku = parentSkuByKey.get(key);
                if (Objects.nonNull(parentSku)) {
                    parentSku.setSkuNormalQuantity(childSku.getSkuNormalQuantity());
                    parentSku.setSkuGiveawayQuantity(childSku.getSkuGiveawayQuantity());
                    parentSku.setSkuShouldBeCount(childSku.getSkuShouldBeCount());
                    parentSku.setSkuSentCount(childSku.getSkuSentCount());
                    parentSku.setSkuSentNormalQuantity(childSku.getSkuSentNormalQuantity());
                    parentSku.setSkuSentGiveawayQuantity(childSku.getSkuSentGiveawayQuantity());
                    updateSkuList.add(parentSku);
                } else {
                    addSkuList.add(copyParentSkuRow(childSku, parentPd));
                }
            }
        }
        if (CollUtil.isNotEmpty(addPdList)) {
            wmsInvoiceProductService.saveBatch(addPdList);
        }
        if (CollUtil.isNotEmpty(updateSkuList)) {
            wmsInvoiceProductSkuService.updateBatchById(updateSkuList);
        }
        if (CollUtil.isNotEmpty(addSkuList)) {
            wmsInvoiceProductSkuService.saveBatch(addSkuList);
        }
        // 子单已删除的多余行从母单删除（sku按key匹配、spu按pdId匹配）
        Set<Long> validPdIds = childState.pdByPdId.keySet();
        List<Long> removeSkuIds = new ArrayList<>();
        parentSkuByKey.forEach((key, sku) -> {
            if (!validKeys.contains(key)) {
                removeSkuIds.add(sku.getInvoiceProductSkuId());
            }
        });
        List<Long> removePdIds = new ArrayList<>();
        for (WmsInvoiceProduct parentPd : childParentProducts) {
            if (!validPdIds.contains(parentPd.getPdId())) {
                removePdIds.add(parentPd.getInvoiceProductId());
                wmsInvoiceProductSkuService.getInvoiceProductSkuListByProductIdList(
                                Collections.singletonList(parentPd.getInvoiceProductId()))
                        .forEach(sku -> removeSkuIds.add(sku.getInvoiceProductSkuId()));
            }
        }
        if (CollUtil.isNotEmpty(removeSkuIds)) {
            wmsInvoiceProductSkuService.removeByIds(removeSkuIds);
        }
        if (CollUtil.isNotEmpty(removePdIds)) {
            wmsInvoiceProductService.removeByIds(removePdIds);
        }
    }

    /**
     * 母单补产品行：复制子单行，归属母单、溯源指向子单（与合并保存时的复制语义一致）
     */
    private WmsInvoiceProduct copyParentProductRow(WmsInvoiceProduct childPd, WmsInvoiceBase parent, WmsInvoiceBase child) {
        WmsInvoiceProduct parentPd = new WmsInvoiceProduct();
        BeanUtils.copyProperties(childPd, parentPd);
        parentPd.setInvoiceProductId(IdWorker.getId());
        parentPd.setInvoiceId(parent.getInvoiceId());
        parentPd.setSourceInvoiceId(child.getInvoiceId());
        parentPd.setOrgId(parent.getOrgId());
        parentPd.setSkuList(null);
        return parentPd;
    }

    /**
     * 母单补sku行：整行复制子单当前值
     */
    private WmsInvoiceProductSku copyParentSkuRow(WmsInvoiceProductSku childSku, WmsInvoiceProduct parentPd) {
        WmsInvoiceProductSku parentSku = new WmsInvoiceProductSku();
        BeanUtils.copyProperties(childSku, parentSku);
        parentSku.setInvoiceProductSkuId(IdWorker.getId());
        parentSku.setInvoiceProductId(parentPd.getInvoiceProductId());
        return parentSku;
    }

    /**
     * 按销售订单聚合构建出运计划单产品/sku模板（pdId -> 产品行，含sku快照属性）
     * 用于出运侧按销售订单口径重算/拆单，避免依赖单张供货计划单
     *
     * @param sourceOrderId 销售订单id
     * @return pdId -> 出运产品模板
     */
    public Map<Long, WmsInvoiceProduct> buildInvoiceProductTemplateMap(Long sourceOrderId) {
        SupplyPlanAggregate aggregate = supplyPlanAggregateQueryService.aggregateSubmitted(sourceOrderId);
        Map<Long, WmsInvoiceProduct> result = new LinkedHashMap<>();
        for (Map.Entry<Long, BizSupplyPlanProduct> entry : aggregate.getProductByPdId().entrySet()) {
            BizSupplyPlanProduct planProduct = entry.getValue();
            WmsInvoiceProduct product = new WmsInvoiceProduct();
            BeanUtils.copyProperties(planProduct, product);
            product.setPrice(planProduct.getUnitPrice());
            product.setOrderNum(NumberUtil.add(planProduct.getNormalQuantity(), planProduct.getGiveawayQuantity()));
            // 模板仅供出运侧按 key 取快照属性，不做剩余量裁剪
            product.setSkuList(buildAggregateInvoiceSkuList(entry.getKey(), aggregate, Collections.emptyMap()));
            result.put(entry.getKey(), product);
        }
        return result;
    }

    /**
     * 查询源单下可参与合并的出运计划单（普通单、非作废、非已关闭）
     *
     * @param sourceOrderId 源单id（销售订单/售后单）
     * @return 出运计划单集合
     */
    private List<WmsInvoiceBase> getActiveInvoiceBySourceOrderId(Long sourceOrderId) {
        return invoiceService.list(new LambdaQueryWrapper<WmsInvoiceBase>()
                .eq(WmsInvoiceBase::getSourceOrderId, sourceOrderId)
                .eq(WmsInvoiceBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(WmsInvoiceBase::getInvoiceType, BizOrderRelateTypeEnum.NORMAL.getValue())
                .ne(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .ne(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.CLOSED.getValue()));
    }

    /**
     * 已完成或执行中已审批通过
     */
    private boolean isInvoiceFinished(WmsInvoiceBase invoiceBase) {
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(invoiceBase.getBillStatus())) {
            return true;
        }
        return BizOrderStatusEnum.EXECUTE.getValue().equals(invoiceBase.getBillStatus())
                && Boolean.TRUE.equals(PcsFlowStateEnum.agree(invoiceBase.getFlowState()));
    }

    /**
     * 计算新建或重建出运计划单时应包含的产品ID。
     * 有剩余待发数量，且其中任一备货明细为库存备货或已有入库数量时，返回所有仍需安排发货的产品；整单都没有可发库存时返回空集合，等待入库后再次生成。
     * 尚无可发库存的产品也保留产品行，可以没有SKU行；已由其他有效出运计划单全部安排的产品不重复加入。
     *
     * @param aggregate        销售订单下全部已提交供货计划的汇总数据
     * @param carriedByKey     已完成或执行中且已审批出运单已安排的数量
     * @param fullyCarriedPdIds 已由其他有效出运计划单全部安排的产品ID集合
     * @return 应包含的产品ID集合；无待发产品或整单无可发库存时返回空集合
     */
    private Set<Long> shippablePdIds(SupplyPlanAggregate aggregate, Map<String, BigDecimal> carriedByKey,
                                     Set<Long> fullyCarriedPdIds) {
        Set<Long> result = new HashSet<>();
        if (!aggregate.hasUsableProduct()) {
            return result;
        }
        List<Integer> repertoryStockUp = BizPdStockUpEnum.repertoryStockUp();
        // 有货可发按整张供货计划单判定：任一剩余备货桶是库存备货（提交即冻结）或有入库数量，整单产品全部同步
        boolean anyShippable = false;
        for (SkuQuantityAgg agg : aggregate.getSkuQuantityMap().values()) {
            // 已全额被承载的桶不构成"有货可发"，否则历史单会让无货产品永久开进新单
            if (remainingShouldBeCount(agg.total(), carriedByKey.get(agg.key())).compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if (repertoryStockUp.contains(agg.getStockUp())
                    || agg.getReceiptQuantity().compareTo(BigDecimal.ZERO) > 0) {
                anyShippable = true;
                break;
            }
        }
        if (!anyShippable) {
            return result;
        }
        // 产品行不看有无有效供货数据，整单全部占行；sku行只建有供货数量的（见 buildAggregateInvoiceSkuList），
        // 所以出运单上允许出现"有spu行、无sku行"；已全部发完的产品不占行
        result.addAll(aggregate.getProductByPdId().keySet());
        result.removeAll(fullyCarriedPdIds);
        return result;
    }

    /**
     * 已全部发完的产品id集合：产品订单总量（供货拆单复制同一份订单快照，不能跨计划单重复累加）
     * 已被同源其他生效出运计划单全额分派（见 sumAssignedByPdId），剩余应发为0，出运计划单上不再展示该产品。
     * <p>分派口径与拆单 queryAllSourceAssignedSkuTotal 一致（生效单=执行中/已完成/审批中，按桶去重取最大订单量），
     * 不用 carriedByKey：执行中已审批单未出库时实际出库量为0，按承载口径会把它已全额分派的产品判成"未发完"，
     * 新单仍重复展示该产品。</p>
     */
    private Set<Long> fullyCarriedPdIds(SupplyPlanAggregate aggregate, Map<Long, BigDecimal> assignedByPdId) {
        Set<Long> result = new HashSet<>();
        aggregate.getProductByPdId().forEach((pdId, product) -> {
            BigDecimal orderTotal = AmountUtil.add(product.getNormalQuantity(), product.getGiveawayQuantity());
            if (orderTotal.compareTo(BigDecimal.ZERO) <= 0) {
                return;
            }
            if (remainingShouldBeCount(orderTotal, assignedByPdId.get(pdId)).compareTo(BigDecimal.ZERO) <= 0) {
                result.add(pdId);
            }
        });
        return result;
    }

    /**
     * 已有拆单的产品去留按实际承载量判断；未审批供货计划仍有该产品时，保留spu等后续补sku。
     */
    private Set<Long> fullyShippedPdIds(SupplyPlanAggregate aggregate, Map<String, BigDecimal> carriedByKey,
                                        Set<Long> unsubmittedPdIds) {
        Map<Long, BigDecimal> shippedByPdId = new HashMap<>();
        aggregate.getSkuQuantityMap().values().forEach(sku -> shippedByPdId.merge(sku.getPdId(),
                AmountUtil.add(carriedByKey.get(sku.key())), AmountUtil::add));
        Set<Long> result = new HashSet<>();
        aggregate.getProductByPdId().forEach((pdId, product) -> {
            // 供货拆单会复制全量产品订单数，不能累加各张快照，否则全部发完仍被判有剩余。
            BigDecimal total = AmountUtil.add(product.getNormalQuantity(), product.getGiveawayQuantity());
            if (!unsubmittedPdIds.contains(pdId) && total.compareTo(BigDecimal.ZERO) > 0
                    && remainingShouldBeCount(total, shippedByPdId.get(pdId)).compareTo(BigDecimal.ZERO) <= 0) {
                result.add(pdId);
            }
        });
        return result;
    }

    /** 只读取当前出运单组织内的未完成供货计划，草稿数量不参与可发sku汇总。 */
    private Set<Long> unsubmittedProductIds(WmsInvoiceBase invoiceBase) {
        List<BizSupplyPlanBase> plans = supplyPlanService.list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getOrgId, invoiceBase.getOrgId())
                .eq(BizSupplyPlanBase::getSourceOrderId, invoiceBase.getSourceOrderId())
                .eq(BizSupplyPlanBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.UN_COMPLETED.getValue()));
        if (CollUtil.isEmpty(plans)) {
            return Collections.emptySet();
        }
        // 明细仅按上游已隔离组织的供货计划id读取。
        return supplyPlanProductService.listBySupplyPlanIdList(plans.stream().map(BizSupplyPlanBase::getId).toList())
                .stream().filter(product -> AmountUtil.add(product.getNormalQuantity(), product.getGiveawayQuantity())
                        .compareTo(BigDecimal.ZERO) > 0)
                .map(BizSupplyPlanProduct::getPdId).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    /**
     * 同源生效出运计划单已分派订单量（pdId维度）：执行中/已完成/审批中的出运单，
     * 按 pdId:skuPdId:stockUp 桶去重取最大sku订单量后按pdId求和，口径与拆单 queryAllSourceAssignedSkuTotal 一致。
     * <p>excludeInvoiceIds 里的单不计入（重建中的保留单/变更链路即将删除的单），
     * 避免把单自己的分派当成"其他单已发完"的证据。</p>
     */
    private Map<Long, BigDecimal> sumAssignedByPdId(List<WmsInvoiceBase> invoices, Set<Long> excludeInvoiceIds) {
        Map<Long, Map<String, BigDecimal>> maxByPdAndKey = new HashMap<>();
        for (WmsInvoiceBase invoice : invoices) {
            if (excludeInvoiceIds.contains(invoice.getInvoiceId()) || !isEffectiveAssigned(invoice)) {
                continue;
            }
            List<WmsInvoiceProduct> products = wmsInvoiceProductService
                    .queryByOrderIdForAllocation(invoice.getInvoiceId());
            for (WmsInvoiceProduct product : products) {
                if (Objects.isNull(product.getPdId())) {
                    continue;
                }
                for (WmsInvoiceProductSku sku : CollUtil.emptyIfNull(product.getSkuList())) {
                    if (Objects.isNull(sku.getInvoiceProductSkuId()) || Objects.isNull(sku.getSkuPdId())
                            || Objects.isNull(sku.getStockUp()) || Objects.isNull(sku.getSkuOrderNum())) {
                        continue;
                    }
                    String key = BizSupplyPlanAggregateQueryService.skuStockUpKey(
                            product.getPdId(), sku.getSkuPdId(), sku.getStockUp());
                    maxByPdAndKey.computeIfAbsent(product.getPdId(), pdId -> new HashMap<>())
                            .merge(key, sku.getSkuOrderNum(), BigDecimal::max);
                }
            }
        }
        Map<Long, BigDecimal> result = new HashMap<>();
        maxByPdAndKey.forEach((pdId, maxByKey) -> maxByKey.values().forEach(quantity ->
                result.merge(pdId, quantity, AmountUtil::add)));
        return result;
    }

    /**
     * 分派口径的生效出运计划单：执行中/已完成，或审批中
     */
    private boolean isEffectiveAssigned(WmsInvoiceBase invoice) {
        Integer status = invoice.getBillStatus();
        if (Objects.equals(status, BizOrderStatusEnum.EXECUTE.getValue())
                || Objects.equals(status, BizOrderStatusEnum.COMPLETED.getValue())) {
            return true;
        }
        return Objects.equals(invoice.getFlowState(), PcsFlowStateEnum.PENDING.getCode());
    }

    /**
     * 首次生成出运计划单：行=调用方圈定的可发产品（pdId去重的spu行属性取最早提交计划单，允许无sku；sku行取聚合累计量），
     * 主表头取最早提交的供货计划单（订单级字段各单一致）；
     * 源单下已有已完成/执行中已审批出运单时，落库后修正sku已发=已承载量、应发=聚合累计-已承载量
     *
     * @param aggregate         源单下全部已提交计划单聚合（调用方已校验非空）
     * @param carriedByKey      已完成/执行中已审批出运单已承载数量（pdId:skuPdId:stockUp -> 已承载数量）
     * @param shippablePdIds    整单有货可发时的全部产品id（判据见 shippablePdIds），集合外的产品不占行
     */
    /**
     * 按供货计划剩余待发量新建出运计划单。
     *
     * @param aggregate 已提交供货计划的聚合结果
     * @param carriedByKey 按产品、SKU、备货方式汇总的已承载数量
     * @param shippablePdIds 本次可出运的产品 ID
     * @return 新出运计划单主键
     */
    private Long createInvoiceBySupplyPlan(SupplyPlanAggregate aggregate, Map<String, BigDecimal> carriedByKey,
                                          Set<Long> shippablePdIds) {
        WmsInvoiceVo wmsInvoiceVo = new WmsInvoiceVo();
        // 构建出运计划单（头信息取最早提交的供货计划单）
        buildInvoiceBase(aggregate.getPlans().get(0), wmsInvoiceVo);
        List<WmsInvoiceProductVo> pdList = new ArrayList<>();
        for (BizSupplyPlanProduct e : aggregate.getProductByPdId().values()) {
            // 整单有货可发则全部产品都建（含纯赠品这类无货行）：sku行只建有剩余应发的，无货行计划发货填0、到货后由入库链补齐
            if (!shippablePdIds.contains(e.getPdId())) {
                continue;
            }
            WmsInvoiceProductVo wmsInvoiceProductVo = new WmsInvoiceProductVo();
            BeanUtils.copyProperties(e, wmsInvoiceProductVo);
            wmsInvoiceProductVo.setPrice(e.getUnitPrice());
            // 订单数量固定为供货计划指定量（标品+赠品），不随实际入库量变化
            wmsInvoiceProductVo.setOrderNum(NumberUtil.add(e.getNormalQuantity(), e.getGiveawayQuantity()));
            // 构建SKU列表（剩余应发量>0的sku，已完成单发完的桶不再承载）；拆单模型允许spu行暂无sku，必须显式置空列表避免下游NPE
            List<WmsInvoiceProductSku> skuList = buildAggregateInvoiceSkuList(e.getPdId(), aggregate, carriedByKey);
            wmsInvoiceProductVo.setSkuList(skuList);
            pdList.add(wmsInvoiceProductVo);
        }
        wmsInvoiceVo.setPdList(pdList);
        // 源单下可能只剩已完成出运单（历史单不动），这里需要跳过防重校验新建未完成单承载剩余量
        invoiceService.insertInvoice(wmsInvoiceVo, true);
        // convertProducts按标品+赠品全额初始化应发、已发置0，需按已完成/执行中已审批出运单已承载量修正已发/应发
        fixCreatedInvoiceSkuShouldBeCount(pdList, carriedByKey);
        return wmsInvoiceVo.getBase().getInvoiceId();
    }

    /**
     * 汇总已完成/执行中已审批出运单各sku已承载数量（pdId:skuPdId:stockUp -> 已承载数量）
     * 执行中已审批单按本单已发送量（标品+赠品）承载，未发出的备货桶不占位、留给未完成单；
     * 已完成单按实际出库（标品+赠品）承载，实际为空的历史单退回计划口径。
     * 出运单已发字段按系统口径维护为"其他生效出运单已承载量"，再加本单已发会重复计入其他单承载，导致后续拆单膨胀
     *
     * @param finishedList 已完成/执行中已审批出运单
     * @return key -> 已承载数量
     */
    private Map<String, BigDecimal> sumCarriedSkuQuantity(List<WmsInvoiceBase> finishedList) {
        Map<String, BigDecimal> carriedByKey = new HashMap<>();
        for (WmsInvoiceBase invoiceBase : finishedList) {
            boolean completed = Objects.equals(BizOrderStatusEnum.COMPLETED.getValue(), invoiceBase.getBillStatus());
            List<WmsInvoiceProduct> invoiceProducts = wmsInvoiceProductService.queryByOrderId(invoiceBase.getInvoiceId());
            queryInvoiceSkuKeyMap(invoiceProducts).forEach((key, sku) ->
                    carriedByKey.merge(key, carriedSkuQuantity(sku, completed), AmountUtil::add));
        }
        return carriedByKey;
    }

    /**
     * 执行中已审批单只认本单已发送量，为0时不占位（未发出的备货桶留给未完成单）；
     * 已完成单出库未回写时保留有效的本次发送/计划发货承载；只有历史实际字段均为null时才回退应发。
     */
    private BigDecimal carriedSkuQuantity(WmsInvoiceProductSku sku, boolean completed) {
        BigDecimal actualSent = AmountUtil.add(sku.getNormalQuantity(), sku.getGiveawayQuantity());
        if (!completed) {
            return actualSent;
        }
        if (actualSent.compareTo(BigDecimal.ZERO) > 0) {
            return actualSent;
        }
        BigDecimal splitQuantity = AmountUtil.add(sku.getDirectDeliveryNum(), sku.getNonDirectDeliveryNum());
        if (splitQuantity.compareTo(BigDecimal.ZERO) > 0) {
            return splitQuantity;
        }
        BigDecimal planned = AmountUtil.add(sku.getSkuPlannedShipmentCount());
        if (planned.compareTo(BigDecimal.ZERO) > 0) {
            return planned;
        }
        if (Objects.nonNull(sku.getNormalQuantity()) || Objects.nonNull(sku.getGiveawayQuantity())) {
            return actualSent;
        }
        return AmountUtil.add(sku.getSkuShouldBeCount());
    }

    /**
     * 承载单已发数量按"其他生效出运单已承载量"口径写入：
     * 已发标品 = min(承载量, 累计标品)、已发赠品 = 承载量-已发标品（与出库先标品后赠品填充顺序一致），
     * 保证恒等式：sku行订单量(累计) = 应发数量 + 已发数量
     */
    private void fillCarriedSentQuantity(WmsInvoiceProductSku sku, BigDecimal carried, BigDecimal aggNormalQuantity) {
        BigDecimal carriedVal = Objects.isNull(carried) ? BigDecimal.ZERO : carried;
        BigDecimal normal = Objects.isNull(aggNormalQuantity) ? BigDecimal.ZERO : aggNormalQuantity;
        BigDecimal sentNormal = carriedVal.compareTo(normal) <= 0 ? carriedVal : normal;
        sku.setSkuSentCount(carriedVal);
        sku.setSkuSentNormalQuantity(sentNormal);
        sku.setSkuSentGiveawayQuantity(AmountUtil.subtractSevenPlaces(carriedVal, sentNormal));
    }

    /**
     * 新建出运单落库后修正sku已发/应发数量：已发 = 已完成/执行中已审批出运单已承载量、应发 = 聚合累计 - 已承载量（下限0）；
     * sku行订单量(sku_normal/giveaway)保持累计口径不动（审批拆单按"订单量-其他生效单计划发货"重算应发）
     */
    private void fixCreatedInvoiceSkuShouldBeCount(List<WmsInvoiceProductVo> pdList, Map<String, BigDecimal> carriedByKey) {
        if (carriedByKey.isEmpty()) {
            return;
        }
        List<WmsInvoiceProductSku> updateSkuList = new ArrayList<>();
        for (WmsInvoiceProductVo pd : pdList) {
            for (WmsInvoiceProductSku sku : CollUtil.emptyIfNull(pd.getSkuList())) {
                BigDecimal carried = carriedByKey.get(BizSupplyPlanAggregateQueryService.skuStockUpKey(
                        pd.getPdId(), sku.getSkuPdId(), sku.getStockUp()));
                if (Objects.isNull(carried)) {
                    continue;
                }
                fillCarriedSentQuantity(sku, carried, sku.getSkuNormalQuantity());
                // 行内标品+赠品即聚合累计口径
                sku.setSkuShouldBeCount(remainingShouldBeCount(
                        AmountUtil.add(sku.getSkuNormalQuantity(), sku.getSkuGiveawayQuantity()), carried));
                updateSkuList.add(sku);
            }
        }
        if (CollUtil.isNotEmpty(updateSkuList)) {
            wmsInvoiceProductSkuService.updateBatchById(updateSkuList);
        }
    }

    /**
     * 应发数量为当前订单量减去对应口径的已发量，负数归零。
     */
    private BigDecimal remainingShouldBeCount(BigDecimal total, BigDecimal carried) {
        BigDecimal remaining = AmountUtil.subtractSevenPlaces(total, carried);
        return remaining.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : remaining;
    }

    /**
     * 按聚合结果构建出运sku行（未发货状态初始化）
     *
     * @param carriedByKey 已完成/执行中已审批出运单已承载数量，剩余应发为0的备货桶不建行；无已完成/执行中已审批单时传空表
     */
    private List<WmsInvoiceProductSku> buildAggregateInvoiceSkuList(Long pdId, SupplyPlanAggregate aggregate,
                                                                    Map<String, BigDecimal> carriedByKey) {
        List<WmsInvoiceProductSku> skuList = new ArrayList<>();
        for (SkuQuantityAgg agg : aggregate.getSkuQuantityMap().values()) {
            if (!Objects.equals(agg.getPdId(), pdId)
                    || remainingShouldBeCount(agg.total(), carriedByKey.get(agg.key())).compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            WmsInvoiceProductSku invoiceSku = new WmsInvoiceProductSku();
            BeanUtils.copyProperties(agg.getSourceSku(), invoiceSku);
            invoiceSku.setSkuNormalQuantity(agg.getNormalQuantity());
            invoiceSku.setSkuGiveawayQuantity(agg.getGiveawayQuantity());
            invoiceSku.setSkuSentNormalQuantity(BigDecimal.ZERO);
            invoiceSku.setSkuSentGiveawayQuantity(BigDecimal.ZERO);
            invoiceSku.setNormalQuantity(BigDecimal.ZERO);
            invoiceSku.setGiveawayQuantity(BigDecimal.ZERO);
            invoiceSku.setStockUp(agg.getStockUp());
            skuList.add(invoiceSku);
        }
        return skuList;
    }

    /**
     * 供货计划单撤回后重建出运计划单：
     * 同一源单存在多张未提交出运单时合并保留一张（最早创建），其余物理删除；
     * 保留单按剩余已提交计划单全量同步（sku无对应聚合键则删除行、spu在剩余计划单中不存在则删除行）
     *
     * @param sourceOrderId 源单id
     * @return 被删除的出运计划单（供调用方发通知）
     */
    @Transactional(rollbackFor = Exception.class)
    public List<WmsInvoiceBase> rebuildInvoiceBySupplyPlans(Long sourceOrderId) {
        return rebuildInvoiceBySourceOrder(sourceOrderId);
    }

    /**
     * 出运计划单sku数量与供货计划单聚合结果同步
     *
     * @param invoiceBase   出运计划单
     * @param aggregate     聚合结果（剩余已提交计划单）
     * @param removeStale   true=重建语义：聚合中不存在（或数量为0）的sku行删除、
     *                      聚合中不存在的spu行连同其sku行删除；false=提交合并语义（只增改不删）
     * @param carriedByKey  已完成/执行中已审批出运单已承载数量，本单sku行 已发=已承载、应发=聚合累计-已承载
     * @param retainedPdIds 本单应保留的产品集合，没有剩余可发桶但产品未发完时补成纯spu行
     * @param fullyShippedPdIds 已全部发完且无未审批供货产品的集合，重建时连同残留行一并删除
     * @return 子单sku终态（供合并母单联动，同事务一级缓存下不可重查子单）
     */
    private ChildSkuFinalState syncInvoiceSkuQuantities(WmsInvoiceBase invoiceBase, SupplyPlanAggregate aggregate,
                                                        boolean removeStale, Map<String, BigDecimal> carriedByKey,
                                                        Set<Long> retainedPdIds, Set<Long> fullyShippedPdIds) {
        // 必须用不裁剪空产品行的查询：拆单模型下spu行可能暂无sku桶，
        // queryByOrderId 会把这类行过滤掉，导致重建看不到它、每次补行都新建一条同产品行（重复行），且旧空行永远清不掉
        List<WmsInvoiceProduct> invoiceProducts = wmsInvoiceProductService.queryByOrderIdForAllocation(invoiceBase.getInvoiceId());
        Map<Long, WmsInvoiceProduct> pdByPdId = invoiceProducts.stream()
                .collect(Collectors.toMap(WmsInvoiceProduct::getPdId, Function.identity(), (v1, v2) -> v1));
        Map<String, WmsInvoiceProductSku> skuByKey = queryInvoiceSkuKeyMap(invoiceProducts);

        List<WmsInvoiceProductSku> updateSkuList = new ArrayList<>();
        // 需要新增sku行的pd：pdId -> 新增sku行
        Map<Long, List<WmsInvoiceProductSku>> addSkuByPdId = new LinkedHashMap<>();
        // 出运单上缺失的spu：pdId -> 聚合sku
        Map<Long, List<SkuQuantityAgg>> missingPdAggMap = new LinkedHashMap<>();
        Set<String> validKeys = new HashSet<>();
        ChildSkuFinalState childState = new ChildSkuFinalState();
        // 纯spu也是子单终态的一部分，母单同步时不能因其没有sku而删除对应产品行。
        invoiceProducts.stream().filter(product -> retainedPdIds.contains(product.getPdId()))
                .forEach(product -> childState.pdByPdId.putIfAbsent(product.getPdId(), product));
        for (SkuQuantityAgg agg : aggregate.getSkuQuantityMap().values()) {
            // 整个产品已发完才跳过；原单保留全量分派不能作为删掉剩余sku的依据。
            if (fullyShippedPdIds.contains(agg.getPdId())) {
                continue;
            }
            BigDecimal carried = carriedByKey.get(agg.key());
            // 去留按剩余应发判定，不能只看聚合累计量：备货桶在已完成单已全额承载时剩余为0，
            // 该桶对本单已无发货意义，既不建行也不能保留旧行（否则页面出现"已发完"的多余sku行）
            if (remainingShouldBeCount(agg.total(), carried).compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            validKeys.add(agg.key());
            WmsInvoiceProduct invoiceProduct = pdByPdId.get(agg.getPdId());
            if (Objects.isNull(invoiceProduct)) {
                missingPdAggMap.computeIfAbsent(agg.getPdId(), k -> new ArrayList<>()).add(agg);
                continue;
            }
            WmsInvoiceProductSku existsSku = skuByKey.get(agg.key());
            if (Objects.nonNull(existsSku)) {
                existsSku.setSkuNormalQuantity(agg.getNormalQuantity());
                existsSku.setSkuGiveawayQuantity(agg.getGiveawayQuantity());
                // 未完成单不会实际出库，已发字段统一维护为其他已完成/执行中已审批单已承载量（恒等式：订单量=应发+已发）
                fillCarriedSentQuantity(existsSku, carried, agg.getNormalQuantity());
                existsSku.setSkuShouldBeCount(remainingShouldBeCount(agg.total(), carried));
                updateSkuList.add(existsSku);
                childState.add(invoiceProduct, existsSku);
            } else {
                WmsInvoiceProductSku addSku = buildNewInvoiceSku(agg, invoiceProduct, invoiceBase, carried);
                addSkuByPdId.computeIfAbsent(invoiceProduct.getInvoiceProductId(), k -> new ArrayList<>()).add(addSku);
                childState.add(invoiceProduct, addSku);
            }
        }
        // 聚合里应保留、本单还没有的产品行一律补齐，不看该产品自身有没有可发桶：
        // 只给"有剩余应发桶"的产品补行，会让后提交的计划单里整行无货的产品（纯赠品）永远进不了单；
        // 已全部发完且无未审批供货产品的行已排除，不补行
        if (CollUtil.isNotEmpty(retainedPdIds)) {
            for (Long pdId : retainedPdIds) {
                if (!pdByPdId.containsKey(pdId)) {
                    // 保留主循环已经设置的SKU集合；只为没有SKU的缺失产品补空集合，避免覆盖已有明细。
                    missingPdAggMap.putIfAbsent(pdId, new ArrayList<>());
                }
            }
        }
        if (CollUtil.isNotEmpty(updateSkuList)) {
            wmsInvoiceProductSkuService.updateBatchById(updateSkuList);
        }
        addSkuByPdId.values().forEach(wmsInvoiceProductSkuService::saveBatch);
        if (!missingPdAggMap.isEmpty()) {
            addMissingInvoiceProducts(invoiceBase, missingPdAggMap, aggregate, carriedByKey, childState);
        }
        if (removeStale) {
            removeStaleInvoiceRows(invoiceProducts, skuByKey, validKeys, aggregate, fullyShippedPdIds);
        }
        return childState;
    }

    /**
     * 重建语义下清理多余行：聚合中不存在或剩余应发为0的sku行删除；
     * spu行在剩余计划单中已无此产品、或产品已全部发完时连同剩余sku行删除——
     * 行下暂无可发sku桶不删，货未到的产品以"有spu行、无sku行"的形态留在单上
     */
    private void removeStaleInvoiceRows(List<WmsInvoiceProduct> invoiceProducts, Map<String, WmsInvoiceProductSku> skuByKey,
                                        Set<String> validKeys, SupplyPlanAggregate aggregate,
                                        Set<Long> fullyShippedPdIds) {
        List<Long> removeSkuIds = new ArrayList<>();
        List<Long> removePdIds = new ArrayList<>();
        // 已在上一步被删除的行不重复处理（skuByKey为删除前快照，key不在validKeys的即多余）
        skuByKey.forEach((key, sku) -> {
            if (!validKeys.contains(key)) {
                removeSkuIds.add(sku.getInvoiceProductSkuId());
            }
        });
        for (WmsInvoiceProduct pd : invoiceProducts) {
            if (aggregate.getProductByPdId().containsKey(pd.getPdId())
                    && !fullyShippedPdIds.contains(pd.getPdId())) {
                continue;
            }
            removePdIds.add(pd.getInvoiceProductId());
        }
        if (CollUtil.isNotEmpty(removePdIds)) {
            // 一次 in 查询收齐待删spu行下的sku行，避免逐行查库
            wmsInvoiceProductSkuService.getInvoiceProductSkuListByProductIdList(removePdIds)
                    .forEach(sku -> removeSkuIds.add(sku.getInvoiceProductSkuId()));
        }
        if (CollUtil.isNotEmpty(removeSkuIds)) {
            wmsInvoiceProductSkuService.removeByIds(removeSkuIds);
        }
        if (CollUtil.isNotEmpty(removePdIds)) {
            wmsInvoiceProductService.removeByIds(removePdIds);
        }
    }

    /**
     * 已完成/执行中已审批通过出运计划单：仅更新已存在匹配sku的标品/赠品数量（订单口径）
     */
    private void refreshFinishedInvoiceSkuQuantity(WmsInvoiceBase invoiceBase, SupplyPlanAggregate aggregate) {
        List<WmsInvoiceProduct> invoiceProducts = wmsInvoiceProductService.queryByOrderId(invoiceBase.getInvoiceId());
        if (CollUtil.isEmpty(invoiceProducts)) {
            return;
        }
        Map<String, WmsInvoiceProductSku> skuByKey = queryInvoiceSkuKeyMap(invoiceProducts);
        List<WmsInvoiceProductSku> updateSkuList = new ArrayList<>();
        for (SkuQuantityAgg agg : aggregate.getSkuQuantityMap().values()) {
            WmsInvoiceProductSku existsSku = skuByKey.get(BizSupplyPlanAggregateQueryService.skuStockUpKey(
                    agg.getPdId(), agg.getSkuPdId(), agg.getStockUp()));
            if (Objects.isNull(existsSku)) {
                // 已发完历史单不补新增
                continue;
            }
            existsSku.setSkuNormalQuantity(agg.getNormalQuantity());
            existsSku.setSkuGiveawayQuantity(agg.getGiveawayQuantity());
            updateSkuList.add(existsSku);
        }
        if (CollUtil.isNotEmpty(updateSkuList)) {
            wmsInvoiceProductSkuService.updateBatchById(updateSkuList);
        }
    }

    /**
     * 出运计划单sku行按 pdId:skuPdId:stockUp 建索引
     * 必须复用 queryByOrderId 带出的 skuList（XML join biz_product_sku_snapshot 取到 skuPdId）；
     * skuPdId 在父类上是 @TableField(exist=false)，普通MP查询恒 null，key 会全部错配
     */
    private Map<String, WmsInvoiceProductSku> queryInvoiceSkuKeyMap(List<WmsInvoiceProduct> invoiceProducts) {
        Map<String, WmsInvoiceProductSku> skuByKey = new HashMap<>();
        for (WmsInvoiceProduct invoiceProduct : invoiceProducts) {
            Long pdId = invoiceProduct.getPdId();
            if (Objects.isNull(pdId)) {
                continue;
            }
            for (WmsInvoiceProductSku invoiceSku : CollUtil.emptyIfNull(invoiceProduct.getSkuList())) {
                if (Objects.isNull(invoiceSku.getStockUp()) || Objects.isNull(invoiceSku.getSkuPdId())) {
                    continue;
                }
                skuByKey.put(BizSupplyPlanAggregateQueryService.skuStockUpKey(pdId, invoiceSku.getSkuPdId(),
                        invoiceSku.getStockUp()), invoiceSku);
            }
        }
        return skuByKey;
    }

    /**
     * 未完成出运计划单下新增sku行（已发=已完成/执行中已审批单已承载量、应发=聚合累计-已承载量）
     */
    private WmsInvoiceProductSku buildNewInvoiceSku(SkuQuantityAgg agg, WmsInvoiceProduct invoiceProduct,
                                                    WmsInvoiceBase invoiceBase, BigDecimal carried) {
        WmsInvoiceProductSku addSku = new WmsInvoiceProductSku();
        BeanUtils.copyProperties(agg.getSourceSku(), addSku);
        addSku.setInvoiceProductSkuId(IdWorker.getId());
        addSku.setInvoiceProductId(invoiceProduct.getInvoiceProductId());
        addSku.setSkuNormalQuantity(agg.getNormalQuantity());
        addSku.setSkuGiveawayQuantity(agg.getGiveawayQuantity());
        fillCarriedSentQuantity(addSku, carried, agg.getNormalQuantity());
        addSku.setSkuShouldBeCount(remainingShouldBeCount(agg.total(), carried));
        addSku.setSkuPlannedShipmentCount(BigDecimal.ZERO);
        addSku.setSkuFreezeCount(BigDecimal.ZERO);
        addSku.setDirectDeliveryNum(BigDecimal.ZERO);
        addSku.setNonDirectDeliveryNum(BigDecimal.ZERO);
        addSku.setNormalQuantity(BigDecimal.ZERO);
        addSku.setGiveawayQuantity(BigDecimal.ZERO);
        addSku.setStockUp(agg.getStockUp());
        addSku.setOrgId(invoiceBase.getOrgId());
        addSku.setTenantId(invoiceBase.getTenantId());
        return addSku;
    }

    /**
     * 为未完成出运计划单补齐缺少的产品行及其SKU行。
     * 整单满足可发库存条件后，尚无可发库存的产品也保留产品行；没有SKU明细时只建产品行，计划发货量为0，入库后再补齐。
     */
    private void addMissingInvoiceProducts(WmsInvoiceBase invoiceBase, Map<Long, List<SkuQuantityAgg>> missingPdAggMap,
                                           SupplyPlanAggregate aggregate, Map<String, BigDecimal> carriedByKey,
                                           ChildSkuFinalState childState) {
        List<WmsInvoiceProduct> addPdList = new ArrayList<>();
        List<WmsInvoiceProductSku> addSkuList = new ArrayList<>();
        for (Map.Entry<Long, List<SkuQuantityAgg>> entry : missingPdAggMap.entrySet()) {
            BizSupplyPlanProduct planProduct = aggregate.getProductByPdId().get(entry.getKey());
            if (Objects.isNull(planProduct)) {
                continue;
            }
            WmsInvoiceProduct invoiceProduct = new WmsInvoiceProduct();
            BeanUtils.copyProperties(planProduct, invoiceProduct);
            invoiceProduct.setInvoiceProductId(IdWorker.getId());
            invoiceProduct.setInvoiceId(invoiceBase.getInvoiceId());
            invoiceProduct.setSourceInvoiceId(invoiceBase.getInvoiceId());
            invoiceProduct.setSaleId(invoiceBase.getSaleId());
            invoiceProduct.setSaleCode(invoiceBase.getSaleCode());
            invoiceProduct.setSaleType(invoiceBase.getSaleType());
            invoiceProduct.setSalePreparedBy(invoiceBase.getSourceCreateBy());
            invoiceProduct.setSalePreparedName(invoiceBase.getSourceCreateName());
            invoiceProduct.setPrice(planProduct.getUnitPrice());
            invoiceProduct.setOrderNum(NumberUtil.add(planProduct.getNormalQuantity(), planProduct.getGiveawayQuantity()));
            invoiceProduct.setAmount(BigDecimal.ZERO);
            invoiceProduct.setBcAmount(BigDecimal.ZERO);
            invoiceProduct.setOrgId(invoiceBase.getOrgId());
            // 清理copyProperties带过来的供货计划单sku行引用（泛型不兼容，且非表字段不落库）
            invoiceProduct.setSkuList(null);
            addPdList.add(invoiceProduct);
            childState.pdByPdId.putIfAbsent(invoiceProduct.getPdId(), invoiceProduct);
            for (SkuQuantityAgg agg : entry.getValue()) {
                WmsInvoiceProductSku addSku = buildNewInvoiceSku(agg, invoiceProduct, invoiceBase,
                        carriedByKey.get(agg.key()));
                addSkuList.add(addSku);
                childState.add(invoiceProduct, addSku);
            }
        }
        if (CollUtil.isNotEmpty(addPdList)) {
            wmsInvoiceProductService.saveBatch(addPdList);
        }
        if (CollUtil.isNotEmpty(addSkuList)) {
            wmsInvoiceProductSkuService.saveBatch(addSkuList);
        }
    }


    private void buildInvoiceBase(BizSupplyPlanBase supplyPlanBase, WmsInvoiceVo wmsInvoiceVo) {
        WmsInvoiceBaseVo wmsInvoiceBaseVo = new WmsInvoiceBaseVo();
        // 销售订单信息
        wmsInvoiceBaseVo.setSaleType(supplyPlanBase.getSaleOrderType());
        wmsInvoiceBaseVo.setSaleId(supplyPlanBase.getSaleOrderId());
        wmsInvoiceBaseVo.setSaleCode(supplyPlanBase.getSaleOrderCode());
        if (Objects.nonNull(supplyPlanBase.getDeliveryDate())) {
            wmsInvoiceBaseVo.setDeliveryDate(supplyPlanBase.getDeliveryDate().getTime());
        }
        // 源单信息（并非供货计划单，是供货计划单的上游单据）
        wmsInvoiceBaseVo.setSourcePreparedBy(supplyPlanBase.getSourceOrderBy());
        wmsInvoiceBaseVo.setSourcePreparedName(supplyPlanBase.getSourceOrderByName());
        wmsInvoiceBaseVo.setSourceOrderId(supplyPlanBase.getSourceOrderId());
        wmsInvoiceBaseVo.setSourceOrderCode(supplyPlanBase.getSourceOrderCode());
        wmsInvoiceBaseVo.setSourceOrderType(supplyPlanBase.getSourceOrderType());

        // 客户信息
        wmsInvoiceBaseVo.setCustomerId(supplyPlanBase.getCustomerId());
        wmsInvoiceBaseVo.setOriginalCustomerId(supplyPlanBase.getOriginalCustomerId());
        wmsInvoiceBaseVo.setCustomerName(supplyPlanBase.getCustomerName());
        wmsInvoiceBaseVo.setCurrencyId(supplyPlanBase.getCurrencyId());
        wmsInvoiceBaseVo.setCurrencyName(supplyPlanBase.getCurrencyName());
        wmsInvoiceBaseVo.setShipmentDate(supplyPlanBase.getShipmentDate());
        wmsInvoiceBaseVo.setCountryName(supplyPlanBase.getCustomerCountry());
        // 如果源单类型为出口订单，则设置出口订单的港口等信息
        setWmsInvoiceExportInfo(supplyPlanBase.getSaleOrderType(), supplyPlanBase.getSaleOrderId(), wmsInvoiceBaseVo);

        // 跟单员
        Long saleFollowerId = followerOrderService.getSaleFollowerId(supplyPlanBase.getSaleOrderId(),
                supplyPlanBase.getSaleOrderType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        wmsInvoiceBaseVo.setFollowerId(saleFollowerId);
        wmsInvoiceVo.setBase(wmsInvoiceBaseVo);
    }

    /**
     * 设置生成出运计划单设置的出口订单部分信息信息
     *
     * @param sourceOrderType  源单类型
     * @param sourceOrderId    出口订单id
     * @param wmsInvoiceBaseVo 发票基础信息
     */
    public void setWmsInvoiceExportInfo(Integer sourceOrderType, Long sourceOrderId, WmsInvoiceBaseVo wmsInvoiceBaseVo) {
        if (!BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(sourceOrderType)) {
            return;
        }
        // 获取出口订单报关信息
        BizExportOrderTrade exportOrderTrade = exportOrderTradeService
                .getOne(new LambdaQueryWrapper<BizExportOrderTrade>()
                        .eq(BizExportOrderTrade::getExportOdId, sourceOrderId));
        if (Objects.nonNull(exportOrderTrade)) {
            wmsInvoiceBaseVo.setIsDeclareCustoms(exportOrderTrade.getDeclareCustoms());
            wmsInvoiceBaseVo.setDestinationCountryId(exportOrderTrade.getDestinationCountryId());
            wmsInvoiceBaseVo.setDestinationCountryName(exportOrderTrade.getDestinationCountryCnName());
            wmsInvoiceBaseVo.setDestinationPortId(exportOrderTrade.getDestinationPortId());
            wmsInvoiceBaseVo.setDestinationPortName(exportOrderTrade.getDestinationPortCnName());

            wmsInvoiceBaseVo.setPortShipmentId(exportOrderTrade.getPortShipmentId());
            wmsInvoiceBaseVo.setPortShipmentName(exportOrderTrade.getPortShipmentCnName());

        }
    }

    public PcsBizEventResult giveawayToPurchase(Long formId) {
        BizSupplyPlanBase planBase = supplyPlanService.getById(formId);
        List<BizSupplyPlanProductVo> saleOrderProduct = generationOrderMapper.selectGiveawayProductByOrderId(formId);
        doBuildPurchaseInfosAndSave(saleOrderProduct, planBase);
        return PcsBizEventResult.success();
    }


    public PcsBizEventResult giveawayToInvoice(Long formId) {
        // 赠品订单
        List<BizGiveawayOrderProduct> giveawayProductList = giveawayOrderProductService.getProductsByOrderId(formId);
        List<BizGiveawayOrderProduct> productsWithProduction = giveawayProductList.stream()
                .filter(item -> BizPdStockUpEnum.REPERTORY.getStockUp().equals(item.getStockUp())).toList();
        if (CollUtil.isEmpty(productsWithProduction)) {
            return PcsBizEventResult.success();
        }
        WmsInvoiceVo wmsInvoiceVo = new WmsInvoiceVo();

        BizGiveawayOrderBase orderBase = giveawayOrderBaseService.getById(formId);
        WmsInvoiceBaseVo wmsInvoiceBaseVo = new WmsInvoiceBaseVo();
        wmsInvoiceBaseVo.setSaleType(BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue());
        wmsInvoiceBaseVo.setSaleId(formId);
        wmsInvoiceBaseVo.setSaleCode(orderBase.getOrderCode());
        wmsInvoiceBaseVo.setGiveSaleType(orderBase.getSaleOrderType());
        wmsInvoiceBaseVo.setGiveSaleId(orderBase.getSaleOrderId());
        wmsInvoiceBaseVo.setGiveSaleCode(orderBase.getSaleOrderCode());
        wmsInvoiceBaseVo.setSourcePreparedBy(orderBase.getCreateBy());
        wmsInvoiceBaseVo.setSourcePreparedName(orderBase.getCreateName());
        if (Objects.nonNull(orderBase.getDeliveryDate())) {
            wmsInvoiceBaseVo.setDeliveryDate(orderBase.getDeliveryDate().getTime());
        }
        wmsInvoiceBaseVo.setCustomerId(orderBase.getCustomerId());
        wmsInvoiceBaseVo.setCustomerName(orderBase.getCustomerName());
        wmsInvoiceBaseVo.setCountryId(orderBase.getCountryId());
        wmsInvoiceBaseVo.setCountryName(orderBase.getCountryName());
        wmsInvoiceBaseVo.setCurrencyId(orderBase.getCurrencyTypeId());
        wmsInvoiceBaseVo.setCurrencyName(orderBase.getCurrencyType());
        wmsInvoiceBaseVo.setShipmentDate(orderBase.getShipmentDate());
        //主单为出口订单填充是否报关
        setWmsInvoiceExportInfo(orderBase.getSaleOrderType(), orderBase.getSaleOrderId(), wmsInvoiceBaseVo);
        wmsInvoiceVo.setBase(wmsInvoiceBaseVo);

        List<Long> list = giveawayProductList.stream().map(BizGiveawayOrderProduct::getPdId).toList();
        Map<Long, PdInfoSku> skuMap = getDefaultSkuInfo(list);
        List<WmsInvoiceProductVo> pdList = new ArrayList<>();
        for (BizGiveawayOrderProduct product : giveawayProductList) {
            WmsInvoiceProductVo wmsInvoiceProductVo = new WmsInvoiceProductVo();
            wmsInvoiceProductVo.setPdId(product.getPdId());
            wmsInvoiceProductVo.setPdCode(product.getPdCode());
            wmsInvoiceProductVo.setPrice(product.getUnitPrice());
            wmsInvoiceProductVo.setPdCnName(product.getPdCnName());
            wmsInvoiceProductVo.setPdEnName(product.getPdEnName());
            wmsInvoiceProductVo.setPdCnModel(product.getPdCnModel());
            wmsInvoiceProductVo.setPdEnModel(product.getPdEnModel());
            wmsInvoiceProductVo.setSpecsCnName(product.getSpecsCnName());
            wmsInvoiceProductVo.setSpecsEnName(product.getSpecsEnName());
            wmsInvoiceProductVo.setOrderNum(ObjectUtils.isEmpty(product.getGiveawayCount()) ? BigDecimal.ZERO : product.getGiveawayCount());
            wmsInvoiceProductVo.setMeterUnitName(product.getMeterUnitName());
            PdInfoSku pdInfoSku = skuMap.get(product.getPdId());
            if (ObjectUtil.isNotNull(pdInfoSku)) {
                WmsInvoiceProductSku sku = new WmsInvoiceProductSku();
                sku.setSkuPdId(pdInfoSku.getSkuPdId());
                sku.setSkuPdCode(pdInfoSku.getSkuPdCode());
//                sku.setSkuOrderNum(ObjectUtils.isEmpty(product.getGiveawayCount()) ? BigDecimal.ZERO : product.getGiveawayCount());
                wmsInvoiceProductVo.setSkuList(Collections.singletonList(sku));
            }
            pdList.add(wmsInvoiceProductVo);
        }
        wmsInvoiceVo.setPdList(pdList);
//        invoiceService.insertInvoice(wmsInvoiceVo);
        log.info("出运计划单快照生成注释掉代码：历史数据赠品订单直接生成处于计划单注释掉： wmsInvoiceVo：{}", JSON.toJSONString(wmsInvoiceVo));

        return PcsBizEventResult.success();
    }

    /**
     * 内销订单生成供货计划单
     *
     * @param orderId 内销订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void domesticOrderToSupplyPlan(Long orderId) {
        BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.getBaseMapper().selectById(orderId);

        List<BizDomesticOrderProduct> domesticOrderProducts = domesticOrderProductService.getProductDetailListByOrderId(orderId);
        BizSupplyPlanVo bizSupplyPlanVo = new BizSupplyPlanVo();

        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        //构建供货计划单基本信息
        BizSupplyPlanBase bizSupplyPlanBase = buildSupplyPlanBaseInfoFromDomestic(domesticOrderBase, simpleUser);
        bizSupplyPlanVo.setSupplyPlanBase(bizSupplyPlanBase);

        //构建供货计划单产品信息
        //根据客户id以及产品SPU获取该客户最近购买的历史SKU编码
        List<BizSupplyPlanProduct> pdEntities = buildSupplyPlanAllPdEntities(domesticOrderBase, domesticOrderProducts, simpleUser);
        bizSupplyPlanVo.setSupplyPlanProducts(pdEntities);

        bizSupplyPlanService.generate(bizSupplyPlanVo);
    }

    /**
     * 根据国内订单产品列表构建供应计划产品实体列表
     *
     * @param domesticOrderBase     内销订单信息
     * @param domesticOrderProducts 国内订单产品列表
     * @param simpleUser            当前用户信息
     * @return 构建的供应计划产品实体列表
     */
    @NotNull
    private List<BizSupplyPlanProduct> buildSupplyPlanAllPdEntities(BizDomesticOrderBase domesticOrderBase, List<BizDomesticOrderProduct> domesticOrderProducts, SimpleUserInfo simpleUser) {
        // 需要生成的供货计划单产品信息
        List<BizSupplyPlanProduct> pdEntities = new ArrayList<>();
        List<Long> pdIds = domesticOrderProducts.stream().map(BizDomesticOrderProduct::getPdId).collect(Collectors.toList());

        // 复购产品处理
        handlerSupplyDomesticRepurchase(domesticOrderBase.getSaleType(), domesticOrderBase.getCustomerId(), domesticOrderProducts, pdIds, pdEntities, simpleUser);

        // 询价产品处理
        handlerSupplyDomesticQuote(domesticOrderBase.getOrderId(), BizSourceBillTypeEnum.DOMESTIC_ORDER, domesticOrderProducts, pdIds, pdEntities, simpleUser);

        // 新增产品处理
        handlerSupplyDomesticAddProduct(pdIds, domesticOrderProducts, pdEntities, simpleUser);

        // 供货计划单sku数量处理
        handlerSupplySkuCount(pdEntities);
        return pdEntities;
    }

    /**
     * 构建供货计划单产品SKU信息
     *
     * @param productSku       历史SKU信息
     * @param skuFillBasisEnum 填充数据枚举类型
     * @return 构建的供货计划单产品SKU信息
     */
    public BizSupplyPlanProductSku buildSupplyPlanProductSkuInfo(BizSupplyPlanProductSkuHistoryVo productSku, BizSupplySkuFillBasisEnum skuFillBasisEnum) {
        BizSupplyPlanProductSku bizSupplyPlanProductSku = new BizSupplyPlanProductSku();
        bizSupplyPlanProductSku.setSkuSnapshotId(null);
        bizSupplyPlanProductSku.setProductId(null);
        bizSupplyPlanProductSku.setStockUp(null);
        bizSupplyPlanProductSku.setSkuNormalQuantity(null);
        bizSupplyPlanProductSku.setSkuGiveawayQuantity(null);
        bizSupplyPlanProductSku.setReceiptQuantity(BigDecimal.ZERO);
        bizSupplyPlanProductSku.setNormalOutboundQuantity(BigDecimal.ZERO);
        bizSupplyPlanProductSku.setGiveawayOutboundQuantity(BigDecimal.ZERO);
        bizSupplyPlanProductSku.setFillBasis(skuFillBasisEnum.getValue());
        if (Objects.nonNull(productSku)) {
            bizSupplyPlanProductSku.setSupplierId(productSku.getSupplierId());
            bizSupplyPlanProductSku.setSupplierCode(productSku.getSupplierCode());
            bizSupplyPlanProductSku.setSupplierName(productSku.getSupplierName());
            bizSupplyPlanProductSku.setSupplierType(productSku.getSupplierType());
            bizSupplyPlanProductSku.setSupplyGrade(productSku.getSupplyGrade());
            bizSupplyPlanProductSku.setSkuPdId(productSku.getSkuPdId());
            bizSupplyPlanProductSku.setSkuSnapshotId(NumberConstants.LONG_ZERO);
            bizSupplyPlanProductSku.setSkuPdCode(productSku.getSkuPdCode());
            bizSupplyPlanProductSku.setReplenishSpecs(productSku.getReplenishSpecs());
        }
        return bizSupplyPlanProductSku;
    }

    private BizSupplyPlanBase buildSupplyPlanBaseInfoFromDomestic(BizDomesticOrderBase domesticOrderBase, SimpleUserInfo simpleUser) {
        BizSupplyPlanBase bizSupplyPlanBase = new BizSupplyPlanBase();
        bizSupplyPlanBase.setSaleType(domesticOrderBase.getSaleType());
        bizSupplyPlanBase.setCustomerId(domesticOrderBase.getCustomerId());
        bizSupplyPlanBase.setOriginalCustomerId(domesticOrderBase.getOriginalCustomerId());
        bizSupplyPlanBase.setCustomerCode(domesticOrderBase.getCustomerCode());
        bizSupplyPlanBase.setCustomerName(domesticOrderBase.getCustomerName());
        bizSupplyPlanBase.setCreateBy(CommonConstants.SYSTEM_BY);
        bizSupplyPlanBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        bizSupplyPlanBase.setSourceOrderId(domesticOrderBase.getOrderId());
        bizSupplyPlanBase.setSourceOrderCode(domesticOrderBase.getOrderCode());
        bizSupplyPlanBase.setSourceOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        bizSupplyPlanBase.setSourceOrderBy(domesticOrderBase.getPreparedBy());
        bizSupplyPlanBase.setSourceOrderByName(domesticOrderBase.getPreparedName());
        bizSupplyPlanBase.setSaleOrderId(domesticOrderBase.getOrderId());
        bizSupplyPlanBase.setSaleOrderCode(domesticOrderBase.getOrderCode());
        bizSupplyPlanBase.setSaleOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        bizSupplyPlanBase.setSaleOrderBy(domesticOrderBase.getPreparedBy());
        bizSupplyPlanBase.setSaleOrderByName(domesticOrderBase.getPreparedName());

        bizSupplyPlanBase.setOrgId(simpleUser.getOrgId());
        bizSupplyPlanBase.setTenantId(simpleUser.getTenantId());
        bizSupplyPlanBase.setDeliveryDate(domesticOrderBase.getDeliveryDate());
        bizSupplyPlanBase.setCurrencyId(domesticOrderBase.getCurrencyTypeId());
        bizSupplyPlanBase.setCurrencyName(domesticOrderBase.getCurrencyType());
        bizSupplyPlanBase.setShipmentDate(domesticOrderBase.getShipmentDate());
        bizSupplyPlanBase.setCustomerCountry(domesticOrderBase.getCustomerCountryName());
        if (followerConfigService.isConfigEnabledAndBillTypeInScope(simpleUser.getOrgId(), simpleUser.getTenantId(),
                DOMESTIC_FOLLOWER_TYPE, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())) {
            bizSupplyPlanBase.setFollowerId(domesticOrderBase.getFollowerId());
        }
        return bizSupplyPlanBase;
    }

    @NotNull
    private BizSupplyPlanProduct buildSupplyPlanBaseProductInfo(BizDomesticOrderProduct domesticOrderProduct) {
        BizSupplyPlanProduct newSupplyPlanProduct = new BizSupplyPlanProduct();
        newSupplyPlanProduct.setSpuSnapshotId(domesticOrderProduct.getSpuSnapshotId());
        newSupplyPlanProduct.setUnitPrice(domesticOrderProduct.getUnitPrice());
        newSupplyPlanProduct.setPdId(domesticOrderProduct.getPdId());
        return newSupplyPlanProduct;
    }

    /**
     * 出口订单生成供货计划单
     *
     * @param id 出口订单id
     */
    public void exportOrderToSupplyPlan(Long id) {
        BizExportOrderBase exportBase = exportOrderBaseService.checkAndGetOrder(id);

        List<BizExportOrderProductDetailRespVo> exportProducts = exportOrderProductService.getProductByExportOrdIdWithPdImg(id);

        BizSupplyPlanVo generateEntity = new BizSupplyPlanVo();

        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        BizSupplyPlanBase entityBase = buildSupplyGenerateEntityBaseFromExport(exportBase, simpleUser);
        generateEntity.setSupplyPlanBase(entityBase);

        List<BizSupplyPlanProduct> entityProducts = buildSupplyGenerateEntityProductsFromExport(exportBase, exportProducts, simpleUser);
        generateEntity.setSupplyPlanProducts(entityProducts);

        bizSupplyPlanService.generate(generateEntity);

    }

    @NotNull
    private BizSupplyPlanBase buildSupplyGenerateEntityBaseFromExport(BizExportOrderBase exportBase, SimpleUserInfo simpleUser) {
        BizSupplyPlanBase entityBase = new BizSupplyPlanBase();
        entityBase.setSaleType(exportBase.getSaleType());
        entityBase.setCustomerId(exportBase.getCustomerId());
        entityBase.setOriginalCustomerId(exportBase.getOriginalCustomerId());
        entityBase.setCustomerCode(exportBase.getCustomerCode());
        entityBase.setCustomerName(exportBase.getCustomerName());
        entityBase.setCreateBy(CommonConstants.SYSTEM_BY);
        entityBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        entityBase.setSourceOrderId(exportBase.getId());
        entityBase.setSourceOrderCode(exportBase.getCode());
        entityBase.setSourceOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        entityBase.setSourceOrderBy(exportBase.getPreparedBy());
        entityBase.setSourceOrderByName(exportBase.getPreparedName());
        // 填充销售订单信息
        entityBase.setSaleOrderId(exportBase.getId());
        entityBase.setSaleOrderCode(exportBase.getCode());
        entityBase.setSaleOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        entityBase.setSaleOrderBy(exportBase.getPreparedBy());
        entityBase.setSaleOrderByName(exportBase.getPreparedName());
        entityBase.setOrgId(simpleUser.getOrgId());
        entityBase.setTenantId(simpleUser.getTenantId());
        entityBase.setDeliveryDate(exportBase.getDeliveryDate());
        entityBase.setCurrencyId(exportBase.getCurrencyId());
        entityBase.setCurrencyName(exportBase.getCurrencyName());
        entityBase.setShipmentDate(exportBase.getShipmentDate());
        entityBase.setCustomerCountry(exportBase.getCustomerCountryName());
        if (followerConfigService.isConfigEnabledAndBillTypeInScope(simpleUser.getOrgId(), simpleUser.getTenantId(),
                EXPORT_FOLLOWER_TYPE, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())) {
            entityBase.setFollowerId(exportBase.getFollowerId());
        }
        return entityBase;
    }

    /**
     * 出口订单生成供货计划单商品
     *
     * @param orderBase           出口订单基础信息
     * @param exportOrderProducts 出口订单产品信息
     * @param simpleUser          当前用户
     * @return 出口订单产品信息
     */
    @NotNull
    private List<BizSupplyPlanProduct> buildSupplyGenerateEntityProductsFromExport(BizExportOrderBase orderBase,
                                                                                   List<BizExportOrderProductDetailRespVo> exportOrderProducts, SimpleUserInfo simpleUser) {
        List<BizSupplyPlanProduct> pdEntities = new ArrayList<>();
        List<Long> pdIds = exportOrderProducts.stream().map(BizExportOrderProductDetailRespVo::getPdId).collect(Collectors.toList());

        // 复购产品处理
        handlerSupplyExportRepurchase(orderBase.getSaleType(), orderBase.getCustomerId(), exportOrderProducts, pdIds, pdEntities, simpleUser);

        // 询价产品处理
        handlerSupplyExportQuote(orderBase.getId(), BizSourceBillTypeEnum.EXPORT_ORDER, exportOrderProducts, pdIds, pdEntities, simpleUser);

        // 新增产品处理
        handlerSupplyExportAddProduct(pdIds, exportOrderProducts, pdEntities, simpleUser);

        // 供货计划单sku数量处理
        handlerSupplySkuCount(pdEntities);
        return pdEntities;
    }

    private BizSupplyPlanProduct buildSupplyProductFromExportPd(BizExportOrderProduct exportOrderProduct) {
        BizSupplyPlanProduct newSupplyPlanProduct = new BizSupplyPlanProduct();
        newSupplyPlanProduct.setSpuSnapshotId(exportOrderProduct.getSpuSnapshotId());
        newSupplyPlanProduct.setUnitPrice(exportOrderProduct.getUnitPrice());
        newSupplyPlanProduct.setPdId(exportOrderProduct.getPdId());
        return newSupplyPlanProduct;
    }

    /**
     * 历史数据获取默认sku信息
     *
     * @param pdIdList 产品id集合
     * @return sku信息
     */
    private Map<Long, PdInfoSku> getDefaultSkuInfo(List<Long> pdIdList) {
        Map<Long, PdInfoSku> result = Maps.newHashMap();
        Map<Long, PdInfoSku> skuInfoMap = pdInfoSkuService.getDefaultSkuInfoByPdIds(pdIdList)
                .stream().collect(Collectors.toMap(PdInfoSku::getPdId, Function.identity()));
        for (Long pdId : pdIdList) {
            PdInfoSku pdInfoSku = skuInfoMap.get(pdId);
            if (Objects.isNull(pdInfoSku)) {
                throw new ServiceException(BusinessCenterErrorCode.E39416);
            }
            result.put(pdId, pdInfoSku);
        }
        return result;
    }

    /**
     * 供货计划单复购产品处理
     *
     * @param saleType              销售类型
     * @param customerId            客户id
     * @param domesticOrderProducts 内销订单产品信息
     * @param pdIds                 需要查询的产品id集合
     * @param pdEntities            新增的供货计划单产品信息
     * @param simpleUser
     */
    private void handlerSupplyDomesticRepurchase(Integer saleType, Long customerId, List<BizDomesticOrderProduct> domesticOrderProducts,
                                                 List<Long> pdIds, List<BizSupplyPlanProduct> pdEntities, SimpleUserInfo simpleUser) {
        if (ObjectUtil.hasNull(saleType, customerId, simpleUser) || CollUtil.isEmpty(pdIds)) {
            return;
        }
        // 非复购订单不执行复订单的逻辑
        if (!Objects.equals(BizOrderSaleTypeEnum.REPURCHASE_ORDER.getValue(), saleType)) {
            return;
        }

        Map<Long, BizDomesticOrderProduct> pdIdProductMap = domesticOrderProducts.stream().collect(Collectors.toMap(BizDomesticOrderProduct::getPdId, Function.identity()));
        List<BizSupplyProductLatestVo> supplyProductLatestVoList = baseMapper.getLatestSupplyByCustomerAndProduct(pdIds, customerId, simpleUser.getOrgId());
        // 无可用的产品信息
        if (CollUtil.isEmpty(supplyProductLatestVoList)) {
            return;
        }

        // 组装有效数据
        List<Long> productIdList = supplyProductLatestVoList.stream().map(BizSupplyProductLatestVo::getProductId).toList();
        List<BizSupplyPlanProductHistoryVo> historyProduct = baseMapper.getHistoryProduct(productIdList);
        Map<Long, BizSupplyPlanProductHistoryVo> pdIdmap = historyProduct.stream().filter(product -> CollUtil.isNotEmpty(product.getSkuList()))
                .collect(Collectors.toMap(BizSupplyPlanProductHistoryVo::getPdId, Function.identity()));
        if (CollUtil.isEmpty(pdIdmap)) {
            return;
        }

        // 新增产品信息
        for (Map.Entry<Long, BizSupplyPlanProductHistoryVo> entry : pdIdmap.entrySet()) {
            BizDomesticOrderProduct domesticOrderProduct = pdIdProductMap.get(entry.getKey());
            pdEntities.add(getBizSupplyPlanDomesticProduct(domesticOrderProduct, entry.getValue().getSkuList(), BizSupplySkuFillBasisEnum.REPEAT));
        }
        // 扣减复购产品，剩余产品继续往下走流程
        pdIds.removeIf(pdIdmap::containsKey);
    }

    /**
     * 供货计划单询价产品处理
     *
     * @param orderId               单据id
     * @param billTypeEnum          单据类型
     * @param domesticOrderProducts 内销订单的产品信息
     * @param pdIds                 需要比对的产品id集合
     * @param pdEntities            新增的供货计划单产品信息
     * @param simpleUser
     */
    private void handlerSupplyDomesticQuote(Long orderId, BizSourceBillTypeEnum billTypeEnum, List<BizDomesticOrderProduct> domesticOrderProducts,
                                            List<Long> pdIds, List<BizSupplyPlanProduct> pdEntities, SimpleUserInfo simpleUser) {
        if (CollUtil.isEmpty(pdIds)) {
            return;
        }
        // 获取当前单据的询价产品信息以及有效sku信息
        List<BizSupplyPlanProductSkuHistoryVo> quoteProduct = baseMapper.selectQuoteByOrderAndProduct(billTypeEnum.getValue(), orderId, pdIds, simpleUser.getOrgId());
        if (CollUtil.isEmpty(quoteProduct)) {
            return;
        }
        List<Long> existsPdIdList = quoteProduct.stream().map(BizSupplyPlanProductSkuHistoryVo::getPdId).toList();

        // 组装询价产品信息
        Map<Long, BizDomesticOrderProduct> pdIdProductMap = domesticOrderProducts.stream().collect(Collectors.toMap(BizDomesticOrderProduct::getPdId, Function.identity()));
        for (BizSupplyPlanProductSkuHistoryVo skuHistoryVo : quoteProduct) {
            BizDomesticOrderProduct domesticOrderProduct = pdIdProductMap.get(skuHistoryVo.getPdId());
            pdEntities.add(getBizSupplyPlanDomesticProduct(domesticOrderProduct, Collections.singletonList(skuHistoryVo), BizSupplySkuFillBasisEnum.INQUIRY));
        }

        // 过滤掉询价的产品
        pdIds.removeIf(existsPdIdList::contains);
    }

    /**
     * 供货计划单新增产品处理
     *
     * @param pdIds                 需要处理的产品id集合
     * @param domesticOrderProducts 内销订单产品信息
     * @param pdEntities            新增的供货计划单产品信息
     * @param simpleUser            当前用户信息
     */
    private void handlerSupplyDomesticAddProduct(List<Long> pdIds, List<BizDomesticOrderProduct> domesticOrderProducts, List<BizSupplyPlanProduct> pdEntities, SimpleUserInfo simpleUser) {
        if (CollUtil.isEmpty(pdIds)) {
            return;
        }
        // 获取产品对应的sku信息，产品下没有启用的sku时查询结果里不会带出该产品
        List<BizSupplyPlanProductSkuHistoryVo> skuList = baseMapper.selectSkuByPdId(pdIds, simpleUser.getOrgId());
        Map<Long, List<BizSupplyPlanProductSkuHistoryVo>> pdIdMap = skuList.stream().collect(Collectors.groupingBy(BizSupplyPlanProductSkuHistoryVo::getPdId));

        // 批量获取产品sku对应的可用库存
        List<Long> skuPdIds = skuList.stream().map(BizSupplyPlanProductSkuHistoryVo::getSkuPdId).toList();
        Map<Long, BigDecimal> pdInvMap = wmsInvRemoteQueryService.querySkuPdInventoryMap(skuPdIds);

        Map<Long, BizDomesticOrderProduct> pdIdProductMap = domesticOrderProducts.stream().collect(Collectors.toMap(BizDomesticOrderProduct::getPdId, Function.identity()));
        for (Long pdId : pdIds) {
            BizDomesticOrderProduct domesticOrderProduct = pdIdProductMap.get(pdId);
            List<BizSupplyPlanProductSkuHistoryVo> productSkuList = pdIdMap.getOrDefault(pdId, Collections.emptyList());
            BizSupplyPlanProductSkuHistoryVo skuHistoryVo = null;
            // 只有一个sku直接进行数据处理
            if (productSkuList.size() == 1) {
                skuHistoryVo = productSkuList.get(0);
            } else {
                List<Long> skuPdIdList = productSkuList.stream().map(BizSupplyPlanProductSkuHistoryVo::getSkuPdId).toList();
                List<Long> invPdIdList = pdInvMap.entrySet().stream().filter(inv -> skuPdIdList.contains(inv.getKey())).map(Map.Entry::getKey).toList();
                // 存在多个sku且多个sku都存在可用库存，不进行数据的补充
                if (invPdIdList.size() == 1) {
                    skuHistoryVo = productSkuList.stream().filter(skuHistory -> invPdIdList.contains(skuHistory.getSkuPdId())).findFirst().orElse(null);
                }
            }
            // 产品必须带到供货计划单，无sku或无法唯一确定sku时sku留空由人工补充
            pdEntities.add(getBizSupplyPlanDomesticProduct(domesticOrderProduct, Collections.singletonList(skuHistoryVo), BizSupplySkuFillBasisEnum.ADD));
        }
    }

    /**
     * 产品的备货数量处理
     *
     * @param pdEntities 供货计划单产品信息
     */
    public void handlerSupplySkuCount(List<BizSupplyPlanProduct> pdEntities) {
        if (CollUtil.isEmpty(pdEntities)) {
            return;
        }
        List<BizSupplyPlanProduct> needCountProductList = pdEntities.stream().filter(product -> product.getSkuList().size() == 1).toList();
        if (CollUtil.isEmpty(needCountProductList)) {
            return;
        }

        List<Long> skuPdIdList = needCountProductList.stream().flatMap(product -> product.getSkuList().stream()).map(BizSupplyPlanProductSku::getSkuPdId).toList();
        Map<Long, BigDecimal> pdInvMap = wmsInvRemoteQueryService.querySkuPdInventoryMap(skuPdIdList);

        // 遍历数据进行数据调整
        for (BizSupplyPlanProduct product : needCountProductList) {
            for (BizSupplyPlanProductSku bizSupplyPlanProductSku : product.getSkuList()) {
                if (Objects.isNull(bizSupplyPlanProductSku.getSkuPdId())) {
                    break;
                }
                BigDecimal pdCount = pdInvMap.get(bizSupplyPlanProductSku.getSkuPdId());
                if (Objects.isNull(pdCount) || pdCount.compareTo(BigDecimal.ZERO) == 0) {
                    bizSupplyPlanProductSku.setStockUp(BizPdStockUpEnum.convertToStockUp(bizSupplyPlanProductSku.getSupplierType()));
                    bizSupplyPlanProductSku.setSkuNormalQuantity(product.getNormalQuantity());
                    bizSupplyPlanProductSku.setSkuGiveawayQuantity(product.getGiveawayQuantity());
                    break;
                }
                bizSupplyPlanProductSku.setStockUp(BizPdStockUpEnum.REPERTORY.getStockUp());
                BigDecimal quantity = AmountUtil.add(product.getNormalQuantity(), product.getGiveawayQuantity());
                if (pdCount.compareTo(quantity) >= 0) {
                    bizSupplyPlanProductSku.setSkuNormalQuantity(product.getNormalQuantity());
                    bizSupplyPlanProductSku.setSkuGiveawayQuantity(product.getGiveawayQuantity());
                    break;
                }
                // 新增sku信息
                BizSupplyPlanProductSku productSku = new BizSupplyPlanProductSku();
                BeanUtil.copyProperties(bizSupplyPlanProductSku, productSku);
                productSku.setStockUp(BizPdStockUpEnum.convertToStockUp(bizSupplyPlanProductSku.getSupplierType()));

                // 判断发送的标准品  > 库存余额
                if (AmountUtil.compareGreater(product.getNormalQuantity(), pdCount)) {
                    // 标品数量 = 客户余额  赠品数量 = 0
                    bizSupplyPlanProductSku.setSkuNormalQuantity(pdCount);
                    bizSupplyPlanProductSku.setSkuGiveawayQuantity(BigDecimal.ZERO);
                    // 标品数量 = 销售订单标品数量 - 库存余额 赠品数量 = 销售订单赠品数量
                    productSku.setSkuNormalQuantity(product.getNormalQuantity().subtract(pdCount));
                    productSku.setSkuGiveawayQuantity(product.getGiveawayQuantity());
                } else {
                    // 标品数量 = 销售订单标品数量 赠品数量 = 库存余额 - 销售订单标品数量
                    bizSupplyPlanProductSku.setSkuNormalQuantity(product.getNormalQuantity());
                    BigDecimal subtract = pdCount.subtract(product.getNormalQuantity());
                    bizSupplyPlanProductSku.setSkuGiveawayQuantity(subtract);
                    // 标品数量 = 0 赠品数量 = 库存余额 - 上一个sku的赠品数量
                    productSku.setSkuNormalQuantity(BigDecimal.ZERO);
                    productSku.setSkuGiveawayQuantity(product.getGiveawayQuantity().subtract(subtract));
                }
                product.getSkuList().add(productSku);
                break;
            }
        }

    }

    /**
     * 获取供货计划单的产品信息
     *
     * @param domesticOrderProduct 内销订单产品信息
     * @param skuHistoryVoList     sku信息
     * @param skuFillBasisEnum     填充依据
     * @return 供货计划单的产品信息
     */
    private BizSupplyPlanProduct getBizSupplyPlanDomesticProduct(BizDomesticOrderProduct domesticOrderProduct, List<BizSupplyPlanProductSkuHistoryVo> skuHistoryVoList,
                                                                 BizSupplySkuFillBasisEnum skuFillBasisEnum) {
        BizSupplyPlanProduct newSupplyPlanProduct = buildSupplyPlanBaseProductInfo(domesticOrderProduct);
        newSupplyPlanProduct.setNormalQuantity(AmountUtil.add(domesticOrderProduct.getCount()));
        newSupplyPlanProduct.setGiveawayQuantity(AmountUtil.add(domesticOrderProduct.getGiveawayCount()));
        newSupplyPlanProduct.setSentNormalQuantity(BigDecimal.ZERO);
        newSupplyPlanProduct.setSentGiveawayQuantity(BigDecimal.ZERO);
        newSupplyPlanProduct.setReceiptQuantity(BigDecimal.ZERO);
        newSupplyPlanProduct.setNormalOutboundQuantity(BigDecimal.ZERO);
        newSupplyPlanProduct.setGiveawayOutboundQuantity(BigDecimal.ZERO);
        return getBizSupplyPlanProduct(skuHistoryVoList, skuFillBasisEnum, newSupplyPlanProduct);
    }

    /**
     * 出口订单复购产品
     *
     * @param saleType            销售订单的类型
     * @param customerId          客户id
     * @param exportOrderProducts 出口订单产品信息
     * @param pdIds               出口订单产品id集合
     * @param pdEntities          供货计划单产品集合
     * @param simpleUser          当前用户信息
     */
    private void handlerSupplyExportRepurchase(Integer saleType, Long customerId, List<BizExportOrderProductDetailRespVo> exportOrderProducts,
                                               List<Long> pdIds, List<BizSupplyPlanProduct> pdEntities, SimpleUserInfo simpleUser) {
        if (ObjectUtil.hasNull(saleType, customerId, simpleUser) || CollUtil.isEmpty(pdIds)) {
            return;
        }
        // 非复购订单不执行复订单的逻辑
        if (!Objects.equals(BizOrderSaleTypeEnum.REPURCHASE_ORDER.getValue(), saleType)) {
            return;
        }

        Map<Long, BizExportOrderProductDetailRespVo> pdIdProductMap = mergeExportProductsByPdId(exportOrderProducts);
        List<BizSupplyProductLatestVo> supplyProductLatestVoList = baseMapper.getLatestSupplyByCustomerAndProduct(pdIds, customerId, simpleUser.getOrgId());
        // 无可用的产品信息
        if (CollUtil.isEmpty(supplyProductLatestVoList)) {
            return;
        }

        // 组装有效数据
        List<Long> productIdList = supplyProductLatestVoList.stream().map(BizSupplyProductLatestVo::getProductId).toList();
        List<BizSupplyPlanProductHistoryVo> historyProduct = baseMapper.getHistoryProduct(productIdList);
        Map<Long, BizSupplyPlanProductHistoryVo> pdIdmap = historyProduct.stream().filter(product -> CollUtil.isNotEmpty(product.getSkuList()))
                .collect(Collectors.toMap(BizSupplyPlanProductHistoryVo::getPdId, Function.identity()));
        if (CollUtil.isEmpty(pdIdmap)) {
            return;
        }

        // 新增产品信息
        for (Map.Entry<Long, BizSupplyPlanProductHistoryVo> entry : pdIdmap.entrySet()) {
            BizExportOrderProductDetailRespVo exportOrderProductDetailRespVo = pdIdProductMap.get(entry.getKey());
            pdEntities.add(getBizSupplyPlanExportProduct(exportOrderProductDetailRespVo, entry.getValue().getSkuList(), BizSupplySkuFillBasisEnum.REPEAT));
        }
        // 扣减复购产品，剩余产品继续往下走流程
        pdIds.removeIf(pdIdmap::containsKey);
    }

    /**
     * 出口订单询价产品
     *
     * @param orderId             出口订单id
     * @param billTypeEnum        单据类型
     * @param exportOrderProducts 出口订单产品信息
     * @param pdIds               出口订单产品id集合
     * @param pdEntities          供货计划单产品信息
     * @param simpleUser          当前用户
     */
    private void handlerSupplyExportQuote(Long orderId, BizSourceBillTypeEnum billTypeEnum, List<BizExportOrderProductDetailRespVo> exportOrderProducts,
                                          List<Long> pdIds, List<BizSupplyPlanProduct> pdEntities, SimpleUserInfo simpleUser) {
        if (CollUtil.isEmpty(pdIds)) {
            return;
        }
        // 获取当前单据的询价产品信息以及有效sku信息
        List<BizSupplyPlanProductSkuHistoryVo> quoteProduct = baseMapper.selectQuoteByOrderAndProduct(billTypeEnum.getValue(), orderId, pdIds, simpleUser.getOrgId());
        if (CollUtil.isEmpty(quoteProduct)) {
            return;
        }
        List<Long> existsPdIdList = quoteProduct.stream().map(BizSupplyPlanProductSkuHistoryVo::getPdId).toList();

        // 组装询价产品信息
        Map<Long, BizExportOrderProductDetailRespVo> pdIdProductMap = mergeExportProductsByPdId(exportOrderProducts);
        for (BizSupplyPlanProductSkuHistoryVo skuHistoryVo : quoteProduct) {
            BizExportOrderProductDetailRespVo exportOrderProductDetailRespVo = pdIdProductMap.get(skuHistoryVo.getPdId());
            pdEntities.add(getBizSupplyPlanExportProduct(exportOrderProductDetailRespVo, Collections.singletonList(skuHistoryVo), BizSupplySkuFillBasisEnum.INQUIRY));
        }
        // 过滤掉询价的产品
        pdIds.removeIf(existsPdIdList::contains);
    }

    /**
     * 出口订单产品按pdId建索引：同pdId存在多行（拆单场景）时数量累加合并，避免toMap重复键异常
     *
     * @param exportOrderProducts 出口订单产品信息
     * @return pdId -> 合并后的产品信息
     */
    private Map<Long, BizExportOrderProductDetailRespVo> mergeExportProductsByPdId(List<BizExportOrderProductDetailRespVo> exportOrderProducts) {
        return exportOrderProducts.stream().collect(Collectors.toMap(BizExportOrderProductDetailRespVo::getPdId, Function.identity(),
                (first, second) -> {
                    BizExportOrderProductDetailRespVo merged = BeanUtil.copyProperties(first, BizExportOrderProductDetailRespVo.class);
                    merged.setQuantity(AmountUtil.add(merged.getQuantity(), second.getQuantity()));
                    merged.setGiveawayCount(AmountUtil.add(merged.getGiveawayCount(), second.getGiveawayCount()));
                    return merged;
                }));
    }

    /**
     * 出口订单新增产品
     *
     * @param pdIds               出口订单产品id集合
     * @param exportOrderProducts 出口订单产品信息
     * @param pdEntities          供货计划单产品信息
     * @param simpleUser          当前用户
     */
    private void handlerSupplyExportAddProduct(List<Long> pdIds, List<BizExportOrderProductDetailRespVo> exportOrderProducts, List<BizSupplyPlanProduct> pdEntities, SimpleUserInfo simpleUser) {
        if (CollUtil.isEmpty(pdIds)) {
            return;
        }
        // 获取产品对应的sku信息，产品下没有启用的sku时查询结果里不会带出该产品
        List<BizSupplyPlanProductSkuHistoryVo> skuList = baseMapper.selectSkuByPdId(pdIds, simpleUser.getOrgId());
        Map<Long, List<BizSupplyPlanProductSkuHistoryVo>> pdIdMap = skuList.stream().collect(Collectors.groupingBy(BizSupplyPlanProductSkuHistoryVo::getPdId));

        // 批量获取产品sku对应的可用库存
        List<Long> skuPdIds = skuList.stream().map(BizSupplyPlanProductSkuHistoryVo::getSkuPdId).toList();
        Map<Long, BigDecimal> pdInvMap = wmsInvRemoteQueryService.querySkuPdInventoryMap(skuPdIds);

        Map<Long, BizExportOrderProductDetailRespVo> pdIdProductMap = mergeExportProductsByPdId(exportOrderProducts);
        for (Long pdId : pdIds.stream().distinct().toList()) {
            BizExportOrderProductDetailRespVo exportOrderProductDetailRespVo = pdIdProductMap.get(pdId);
            List<BizSupplyPlanProductSkuHistoryVo> productSkuList = pdIdMap.getOrDefault(pdId, Collections.emptyList());
            BizSupplyPlanProductSkuHistoryVo skuHistoryVo = null;
            // 只有一个sku直接进行数据处理
            if (productSkuList.size() == 1) {
                skuHistoryVo = productSkuList.get(0);
            } else {
                List<Long> skuPdIdList = productSkuList.stream().map(BizSupplyPlanProductSkuHistoryVo::getSkuPdId).toList();
                List<Long> invPdIdList = pdInvMap.entrySet().stream().filter(inv -> skuPdIdList.contains(inv.getKey())).map(Map.Entry::getKey).toList();
                // 存在多个sku且多个sku都存在可用库存，不进行数据的补充
                if (invPdIdList.size() == 1) {
                    skuHistoryVo = productSkuList.stream().filter(skuHistory -> invPdIdList.contains(skuHistory.getSkuPdId())).findFirst().orElse(null);
                }
            }
            // 产品必须带到供货计划单，无sku或无法唯一确定sku时sku留空由人工补充
            pdEntities.add(getBizSupplyPlanExportProduct(exportOrderProductDetailRespVo, Collections.singletonList(skuHistoryVo), BizSupplySkuFillBasisEnum.ADD));
        }
    }

    /**
     * 出口订单产品组装供货计划单产品信息
     *
     * @param exportOrderProductDetailRespVo 出口订单产品信息
     * @param skuList                        sku集合
     * @param skuFillBasisEnum               填充依据类型
     * @return 供货计划单产品信息
     */
    private BizSupplyPlanProduct getBizSupplyPlanExportProduct(BizExportOrderProductDetailRespVo exportOrderProductDetailRespVo,
                                                               List<BizSupplyPlanProductSkuHistoryVo> skuList, BizSupplySkuFillBasisEnum skuFillBasisEnum) {
        BizSupplyPlanProduct newSupplyPlanProduct = buildSupplyProductFromExportPd(exportOrderProductDetailRespVo);
        newSupplyPlanProduct.setNormalQuantity(AmountUtil.add(exportOrderProductDetailRespVo.getQuantity()));
        newSupplyPlanProduct.setGiveawayQuantity(AmountUtil.add(exportOrderProductDetailRespVo.getGiveawayCount()));
        newSupplyPlanProduct.setSentNormalQuantity(BigDecimal.ZERO);
        newSupplyPlanProduct.setSentGiveawayQuantity(BigDecimal.ZERO);
        newSupplyPlanProduct.setReceiptQuantity(BigDecimal.ZERO);
        newSupplyPlanProduct.setNormalOutboundQuantity(BigDecimal.ZERO);
        newSupplyPlanProduct.setGiveawayOutboundQuantity(BigDecimal.ZERO);
        return getBizSupplyPlanProduct(skuList, skuFillBasisEnum, newSupplyPlanProduct);
    }

    /**
     * 销售订单提供公共方法
     *
     * @param skuList              供货计划单信息
     * @param skuFillBasisEnum     填充依据类型
     * @param newSupplyPlanProduct 供货计划单产品信息
     * @return 供货计划单产品设置sku信息
     */
    private @NotNull BizSupplyPlanProduct getBizSupplyPlanProduct(List<BizSupplyPlanProductSkuHistoryVo> skuList, BizSupplySkuFillBasisEnum skuFillBasisEnum,
                                                                  BizSupplyPlanProduct newSupplyPlanProduct) {
        List<BizSupplyPlanProductSku> newSupplyPlanProductSkus = new ArrayList<>();
        for (BizSupplyPlanProductSkuHistoryVo bizSupplyPlanProductSkuHistoryVo : skuList) {
            newSupplyPlanProductSkus.add(buildSupplyPlanProductSkuInfo(bizSupplyPlanProductSkuHistoryVo, skuFillBasisEnum));
        }
        newSupplyPlanProduct.setSkuList(newSupplyPlanProductSkus);
        return newSupplyPlanProduct;
    }
}
