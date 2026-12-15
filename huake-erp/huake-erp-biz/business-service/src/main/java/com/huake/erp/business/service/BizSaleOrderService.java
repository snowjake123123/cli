package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizSaleOrderMapper;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.serializer.BizSaleOrderCommonUtil;
import com.huake.erp.business.vo.req.BizSaleOrderOwnerProductAndCostReqVo;
import com.huake.erp.business.vo.req.BizSaleOrderPageVo;
import com.huake.erp.business.vo.req.BizSaleOrderTypeProductReqVo;
import com.huake.erp.business.vo.req.BizSaleOrderTypeReqVo;
import com.huake.erp.business.vo.req.BizSaleProductHistoryReqVo;
import com.huake.erp.business.vo.req.BizSalesReconciliationOtherDetailsReqVo;
import com.huake.erp.business.vo.req.BizSalesReconciliationStatisticsReqVo;
import com.huake.erp.business.vo.resp.BizSaleOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductAndCostRespVo;
import com.huake.erp.business.vo.resp.BizSalesDirectDeliverySummary;
import com.huake.erp.business.vo.resp.BizSalesReconciliationCollectionDetailRespVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationInvoiceDetailRespVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationOutBoundDetailRespVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationPdUnitPriceVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationStatisticsRespVo;
import com.huake.erp.common.tools.util.ReqParamUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.BizCommonService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderSaleTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.entity.SysHsCode;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.req.ProductPageSelVo;
import com.huake.erp.product.vo.resp.ProductSpuListResp;
import com.huake.erp.product.vo.resp.SaleProductListResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysHsCodeService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.vo.req.WmsPackingGenerateReq;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.apache.commons.math3.util.Pair;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 销售订单服务类
 *
 * @author heyangyang
 * @since 2023-05-30
 */
@Service
public class BizSaleOrderService {

    @Resource
    private BizSaleOrderMapper bizSaleOrderMapper;
    @Resource
    private BizDomesticOrderBaseService bizDomesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService bizExportOrderBaseService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private BizCommonService bizCommonService;
    @Resource
    private SysHsCodeService sysHsCodeService;
    @Resource
    private SysBaseDataService sysBaseDataService;

    /**
     * 校验执行中订单
     *
     * @return 是否存在 true-存在
     */
    public BaseResult<Boolean> checkOrderInExecution() {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 先查询内销订单是否存在执行中单据，如存在直接返回true，不进行后续查询
        long executionOrderNum = bizDomesticOrderBaseService.checkOrderInExecution(user.getOrgId());
        if (executionOrderNum > 0) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        // 如果内销订单不存在执行中的单据则继续查询出口订单
        executionOrderNum = bizExportOrderBaseService.checkOrderInExecution(user.getOrgId());
        if (executionOrderNum > 0) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        return BaseResult.ofSuccess(Boolean.FALSE);
    }

    /**
     * 分页获取销售订单数据
     *
     * @return 分页的销售订单信息
     */
    public BaseResult<Page<BizSaleOrderPageRespVo>> page(BizSaleOrderPageVo orderPage) {
        if (StringUtils.isNotBlank(orderPage.getKeyword())) {
            // 设置搜索条件范围
            orderPage.setKeywordProperties(Lists.newArrayList(
                    "code", "prepared_name"
            ));
        }
        return BaseResult.ofSuccess(pageData(orderPage));
    }

    /**
     * 分页获取销售订单数据
     *
     * @param orderPage 搜索条件
     * @return 销售订单数据
     */
    public Page<BizSaleOrderPageRespVo> pageData(BizSaleOrderPageVo orderPage) {
        if (Objects.nonNull(orderPage.getSaleType())
            && !Objects.equals(orderPage.getSaleType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
            && !Objects.equals(orderPage.getSaleType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            return new Page<>(orderPage.getPageNum(), orderPage.getPageSize());
        }
        setParams(orderPage);
        Page<BizSaleOrderPageRespVo> page = new Page<>(orderPage.getPageNum(), orderPage.getPageSize());
        return bizSaleOrderMapper.page(page, orderPage);
    }

    public BaseResult<Page<BizSaleOrderPageRespVo>> pagePermissionWithCustomerChargeUser(BizSaleOrderPageVo orderPage) {
        orderPage.setDocumentStatusList(List.of(
                BizOrderStatusEnum.EXECUTE.getValue(),
                BizOrderStatusEnum.COMPLETED.getValue(),
                BizOrderStatusEnum.TO_CLOSE.getValue(),
                BizOrderStatusEnum.CLOSED.getValue()));


        ReqParamUtil.formatSort(orderPage, BizSaleOrderPageRespVo.class);
        SecurityUserInfo user = SecurityUtil.getUser();
        orderPage.setOrgId(user.getOrgId());
        Page<BizSaleOrderPageRespVo> page = new Page<>(orderPage.getPageNum(), orderPage.getPageSize());
        if (Objects.equals(orderPage.getSaleType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            if (StringUtils.isNotBlank(orderPage.getKeyword())) {
                // 设置搜索条件范围
                orderPage.setKeywordProperties(Lists.newArrayList(
                        "base.code", "base.customer_name"
                ));
            }
            return BaseResult.ofSuccess(bizSaleOrderMapper.exportPagePermissionWithCustomerChargeUser(page, orderPage, user.getUserId()));
        } else if (Objects.equals(orderPage.getSaleType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            if (StringUtils.isNotBlank(orderPage.getKeyword())) {
                // 设置搜索条件范围
                orderPage.setKeywordProperties(Lists.newArrayList(
                        "base.order_code", "base.customer_name"
                ));
            }
            return BaseResult.ofSuccess(bizSaleOrderMapper.domesticPagePermissionWithCustomerChargeUser(page, orderPage, user.getUserId()));
        } else {
            return BaseResult.ofSuccess(new Page<>(orderPage.getPageNum(), orderPage.getPageSize()));
        }
    }


    /**
     * 一致性判断赋值
     *
     * @param transPlans            所有的运输方案
     * @param bizSourceBillTypeEnum 销售订单单据类型
     */
    public void differentTransPlan(List<BizOrderTransPlanCard> transPlans, BizSourceBillTypeEnum bizSourceBillTypeEnum) {
        if (CollUtil.isEmpty(transPlans)) {
            return;
        }
        Map<Boolean, List<BizOrderTransPlanCard>> transPlanMap = transPlans.stream()
                .collect(Collectors.partitioningBy(t -> bizSourceBillTypeEnum.getValue().equals(t.getBillType())));
        // 出口订单
        List<BizOrderTransPlanCard> exportTransPlanCards = transPlanMap.get(Boolean.TRUE);
        // 其他类型单据
        List<BizOrderTransPlanCard> otherTransPlanCards = transPlanMap.get(Boolean.FALSE);
        if (CollUtil.isEmpty(otherTransPlanCards)) {
            return;
        }
        List<BizOrderTransPlan> exportTransPlans = exportTransPlanCards.stream().flatMap(t -> t.getTransPlans().stream()).collect(Collectors.toList());
        Map<Long, List<BizOrderTransPlanCard>> otherTransPlanMap = otherTransPlanCards.stream().collect(Collectors.groupingBy(BizOrderTransPlanCard::getBillId));
        for (Map.Entry<Long, List<BizOrderTransPlanCard>> entry : otherTransPlanMap.entrySet()) {
            List<BizOrderTransPlanCard> value = entry.getValue();
            List<BizOrderTransPlan> otherTransPlans = entry.getValue().stream().flatMap(t -> t.getTransPlans().stream()).collect(Collectors.toList());
            boolean isSalDifferent = BizOrderTransPlan.diffToStringsEqual(exportTransPlans, otherTransPlans);
            value.forEach(v -> v.setIsTransDifferent(isSalDifferent));
        }
    }

    public Page<BizSalesReconciliationStatisticsRespVo> salesReconciliation(BizSalesReconciliationStatisticsReqVo reqVo,
                                                                            Page<BizSalesReconciliationStatisticsRespVo> reqPage,
                                                                            Long orgId) {
        return bizSaleOrderMapper.salesReconciliation(reqVo, reqPage, orgId);
    }

    public List<BizSalesReconciliationStatisticsRespVo> allSalesReconciliation(BizSalesReconciliationStatisticsReqVo reqVo,
                                                                               Long orgId) {
        return bizSaleOrderMapper.allSalesReconciliation(reqVo, orgId);
    }

    public List<BizSalesDirectDeliverySummary> selectSalesOutStockAmount(List<Long> domesticOrderIds, List<Long> exportOrderIds) {

        List<BizSalesDirectDeliverySummary> factoryDirectDeliveryTotalAmount = bizSaleOrderMapper.factoryDirectDeliveryDalculateDirectDeliveryTotalAmount(domesticOrderIds, exportOrderIds);
        List<BizSalesDirectDeliverySummary> unFactoryDirectDeliveryTotalAmount = bizSaleOrderMapper.unFactoryDirectDeliveryDalculateDirectDeliveryTotalAmount(domesticOrderIds, exportOrderIds);
        List<BizSalesDirectDeliverySummary> mergedList = new ArrayList<>();

        if (CollUtil.isNotEmpty(factoryDirectDeliveryTotalAmount)) {
            mergedList.addAll(factoryDirectDeliveryTotalAmount);
        }

        if (CollUtil.isNotEmpty(unFactoryDirectDeliveryTotalAmount)) {
            mergedList.addAll(unFactoryDirectDeliveryTotalAmount);
        }
        return mergedList;
    }

    public List<SysUser> creators(Long orgId) {
        return bizSaleOrderMapper.creators(orgId, new PermissionParamVo());
    }

    public List<SysDept> depts(Long orgId) {
        return bizSaleOrderMapper.depts(orgId, new PermissionParamVo());
    }

    public Page<BizSalesReconciliationCollectionDetailRespVo> collectionDetail(BizSalesReconciliationOtherDetailsReqVo reqVo,
                                                                               Page<BizSalesReconciliationCollectionDetailRespVo> reqPage) {
        return bizSaleOrderMapper.collectionDetail(reqPage, reqVo);
    }


    public List<BizSalesReconciliationCollectionDetailRespVo> collectionDetailList(List<BizSalesReconciliationStatisticsRespVo> allRecord) {
        return bizSaleOrderMapper.collectionDetailList(allRecord);
    }

    public List<BizSalesReconciliationOutBoundDetailRespVo> outBoundDetail(BizSalesReconciliationOtherDetailsReqVo reqVo) {
        return bizSaleOrderMapper.outBoundDetail(reqVo);
    }

    public List<BizSalesReconciliationOutBoundDetailRespVo> outBoundDetailList(List<BizSalesReconciliationStatisticsRespVo> records) {
        return bizSaleOrderMapper.outBoundDetailList(records);
    }

    public Page<BizSalesReconciliationInvoiceDetailRespVo> invoiceDetail(BizSalesReconciliationOtherDetailsReqVo reqVo,
                                                                         Page<BizSalesReconciliationInvoiceDetailRespVo> reqPage) {
        return bizSaleOrderMapper.invoiceDetail(reqPage, reqVo);
    }


    public List<BizSalesReconciliationPdUnitPriceVo> getPdUnitPrice(List<Long> orderIds, List<String> pdIds) {
        return bizSaleOrderMapper.getPdUnitPrice(orderIds, pdIds);
    }

    public Map<String, Long> getSaleOrderPdPackageSnapshot(Map<Integer, List<WmsPackingGenerateReq.ProductInfo>> saleOrderMap) {
        Map<String, Long> pdSpuMap = new HashMap<>();
        List<WmsPackingGenerateReq.ProductInfo> domesticOrderList = saleOrderMap.getOrDefault(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), new ArrayList<>());
        List<Long> domesticOrderIds = domesticOrderList.stream().map(WmsPackingGenerateReq.ProductInfo::getSaleOrderId).toList();
        List<Long> domesticPdIds = domesticOrderList.stream().map(WmsPackingGenerateReq.ProductInfo::getPdId).toList();
        List<BizDomesticOrderProduct> domesticPds = bizDomesticOrderBaseService.getPdPackageSnapshot(domesticOrderIds, domesticPdIds);
        if (CollUtil.isNotEmpty(domesticPds)) {
            for (BizDomesticOrderProduct domesticPd : domesticPds) {
                if (ObjectUtil.isNotNull(domesticPd.getPackageSnapshotId())) {
                    Long pdId = domesticPd.getPdId();
                    Long orderId = domesticPd.getOrderId();
                    Long spuSnapshotId = domesticPd.getSpuSnapshotId();

                    String join = CharSequenceUtil.join(":", orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), pdId, spuSnapshotId);
                    pdSpuMap.put(join, domesticPd.getPackageSnapshotId());
                }
            }
        }


        List<WmsPackingGenerateReq.ProductInfo> exportOrderList = saleOrderMap.getOrDefault(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), new ArrayList<>());
        List<Long> exportOrderIds = exportOrderList.stream().map(WmsPackingGenerateReq.ProductInfo::getSaleOrderId).toList();
        List<Long> exportPdIds = exportOrderList.stream().map(WmsPackingGenerateReq.ProductInfo::getPdId).toList();
        List<BizExportOrderProduct> exportPds = bizExportOrderBaseService.getPdPackageSnapshot(exportOrderIds, exportPdIds);
        if (CollUtil.isNotEmpty(exportPds)) {
            for (BizExportOrderProduct domesticPd : exportPds) {
                if (ObjectUtil.isNotNull(domesticPd.getPackageSnapshotId())) {
                    Long pdId = domesticPd.getPdId();
                    Long orderId = domesticPd.getExportOdId();
                    Long spuSnapshotId = domesticPd.getSpuSnapshotId();

                    String join = CharSequenceUtil.join(":", orderId, BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), pdId, spuSnapshotId);
                    pdSpuMap.put(join, domesticPd.getPackageSnapshotId());
                }
            }
        }

        return pdSpuMap;

    }

    /**
     * 设置参数调整
     *
     * @param orderPage 查询参数
     */
    public void setParams(BizSaleOrderPageVo orderPage) {
        ReqParamUtil.formatSort(orderPage, BizSaleOrderPageRespVo.class);
        if (Objects.nonNull(orderPage.getDocumentDate())) {
            if (Objects.isNull(orderPage.getDocumentDateEnd())) {
                orderPage.setDocumentDateEnd(orderPage.getDocumentDate());
            }
            orderPage.setDocumentDateEnd(DateUtils.addDays(orderPage.getDocumentDateEnd(),
                    NumberConstants.INTEGER_ONE));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        orderPage.setOrgId(user.getOrgId());
        orderPage.setCreateBy(user.getUserId());
    }

    public BaseResult<Page<SaleProductListResp>> saleHistoryPd(BizSaleProductHistoryReqVo reqVo) {
        Page<SaleProductListResp> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
//        Boolean value = sysParamSettingService.getBooleanValue(SysParamKeyEnum.IS_DEFAULT_GET_LAST_PD_INFOS, SecurityUtil.getUser().getOrgId());
//        if (Boolean.FALSE.equals(value)) {
//            reqVo.setType(0);
//        }
        if (reqVo.getType() == 0) {
            ProductPageSelVo productPageSelVo = new ProductPageSelVo();
            BeanUtil.copyProperties(reqVo, productPageSelVo);
            productPageSelVo.setPdIds(CollUtil.toList(reqVo.getPdId()));
            Page<ProductSpuListResp> findPdSpuPage = pdInfoSpuService.findPdSpuPage(productPageSelVo);
            if (CollUtil.isEmpty(findPdSpuPage.getRecords())) {
                return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
            }
            BeanUtil.copyProperties(findPdSpuPage, page);
            page.setRecords(findPdSpuPage.getRecords().stream().map(item -> {
                SaleProductListResp saleProductListResp = new SaleProductListResp();
                BeanUtil.copyProperties(item, saleProductListResp);
                return saleProductListResp;
            }).toList());
        }
        if (reqVo.getType() == 1) {
            page = bizSaleOrderMapper.saleHistoryPd(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
            pdImgAlbumRelationService.setPdMainImgPathByPdIds(page.getRecords(), SaleProductListResp::getPdId, "pdMainPath");
        }
        return BaseResult.ofSuccess(page);
    }

    public BaseResult<List<SaleProductListResp>> saleLastPdInfos(BizSaleProductHistoryReqVo reqVo) {
        List<Long> pdIds = reqVo.getPdIds();
        List<SaleProductListResp> allPdInfos = new ArrayList<>(pdIds.size());
        if (CollUtil.isEmpty(pdIds)) {
            return BaseResult.ofFail(ProductErrorCode.PLEASE_SELECT_THE_PRODUCT);
        }
        Boolean value = sysParamSettingService.getBooleanValue(SysParamKeyEnum.IS_DEFAULT_GET_LAST_PD_INFOS, SecurityUtil.getUser().getOrgId());

        if (Boolean.TRUE.equals(value)) {
            List<SaleProductListResp> lastPdInfos = bizSaleOrderMapper.saleLastPdInfos(reqVo.getCustomerId(), pdIds, CollUtil.join(pdIds, StrPool.COMMA));
            if (CollUtil.isNotEmpty(lastPdInfos)) {
                allPdInfos.addAll(lastPdInfos);
                Set<Long> hasLastPdIds = lastPdInfos.stream().map(SaleProductListResp::getPdId).collect(Collectors.toSet());
                pdIds = pdIds.stream().filter(pdId -> !hasLastPdIds.contains(pdId)).collect(Collectors.toList());
            }
        }
        if (CollUtil.isNotEmpty(pdIds)) {
            ProductPageSelVo productPageSelVo = new ProductPageSelVo();
            productPageSelVo.setPdIds(pdIds);
            productPageSelVo.setPageNum(1);
            productPageSelVo.setPageSize(pdIds.size());
            Page<ProductSpuListResp> findPdSpuPage = pdInfoSpuService.findPdSpuPage(productPageSelVo);
            if (CollUtil.isNotEmpty(findPdSpuPage.getRecords())) {
                allPdInfos.addAll(findPdSpuPage.getRecords().stream().map(item -> {
                    SaleProductListResp saleProductListResp = new SaleProductListResp();
                    BeanUtil.copyProperties(item, saleProductListResp);
                    return saleProductListResp;
                }).collect(Collectors.toList()));
            }
        }
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(allPdInfos, SaleProductListResp::getPdId, "pdMainPath");
        return BaseResult.ofSuccess(allPdInfos);
    }

    public Integer getSaleOrderStatus(Long saleId, Integer saleType) {
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(saleType)) {
            BizDomesticOrderBase domesticOrderBase = bizDomesticOrderBaseService.checkAndGetOrder(saleId);
            return domesticOrderBase.getOrderStatus();
        }
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(saleType)) {
            BizExportOrderBase exportOrderBase = bizExportOrderBaseService.checkAndGetOrder(saleId);
            return exportOrderBase.getDocumentStatus();
        }
        return null;
    }

    public DownListVo getSalePreparedInfo(Long saleId, Integer saleType) {
        DownListVo downListVo = new DownListVo();
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(saleType)) {
            BizDomesticOrderBase domesticOrderBase = bizDomesticOrderBaseService.getById(saleId);
            if (ObjectUtil.isNotNull(domesticOrderBase)) {
                downListVo.setId(domesticOrderBase.getPreparedBy());
                downListVo.setValue(domesticOrderBase.getPreparedName());
            }
        }
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(saleType)) {
            BizExportOrderBase exportOrderBase = bizExportOrderBaseService.getById(saleId);
            if (ObjectUtil.isNotNull(exportOrderBase)) {
                downListVo.setId(exportOrderBase.getPreparedBy());
                downListVo.setValue(exportOrderBase.getPreparedName());
            }
        }
        return downListVo;
    }

    /**
     * 获取销售订单类型
     *
     * @param saleOrderTypeReqVo 传参
     * @return 销售类型
     */
    public BaseResult<Integer> getSaleType(BizSaleOrderTypeReqVo saleOrderTypeReqVo) {
        if (Objects.nonNull(saleOrderTypeReqVo) && Objects.nonNull(saleOrderTypeReqVo.getOrderId())) {
            if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(saleOrderTypeReqVo.getBillType())) {
                BizDomesticOrderBase domesticOrderBase = bizDomesticOrderBaseService.getById(saleOrderTypeReqVo.getOrderId());
                List<Integer> statusList = Arrays.asList(BizOrderStatusEnum.TO_CLOSE.getValue(), BizOrderStatusEnum.TO_CANCEL.getValue(), BizOrderStatusEnum.EXECUTE.getValue(),
                        BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.CLOSED.getValue(), BizOrderStatusEnum.CANCELLED.getValue());
                if (Objects.nonNull(domesticOrderBase) && statusList.contains(domesticOrderBase.getOrderStatus())) {
                    return BaseResult.ofSuccess(domesticOrderBase.getSaleType());
                }
            } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(saleOrderTypeReqVo.getBillType())) {
                BizExportOrderBase exportOrderBase = bizExportOrderBaseService.getById(saleOrderTypeReqVo.getOrderId());
                List<Integer> statusList = Arrays.asList(BizOrderStatusEnum.TO_CLOSE.getValue(), BizOrderStatusEnum.TO_CANCEL.getValue(), BizOrderStatusEnum.EXECUTE.getValue(),
                        BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.CLOSED.getValue(), BizOrderStatusEnum.CANCELLED.getValue());
                if (Objects.nonNull(exportOrderBase) && statusList.contains(exportOrderBase.getDocumentStatus())) {
                    return BaseResult.ofSuccess(exportOrderBase.getSaleType());
                }
            }
        }

        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        setSaleTypeAmount(saleOrderTypeReqVo);
        SysParamSetting saleTypeOrderAmount = sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.SALE_TYPE_ORDER_AMOUNT.getParamKey(), user.getOrgId());

        // 获取有效完成的产品id集合
        List<Long> pdIdList = saleOrderTypeReqVo.getProductList().stream().map(BizSaleOrderTypeProductReqVo::getPdId).distinct().toList();
        List<Long> salePdIds = bizCommonService.queryProductIdByCustomer(saleOrderTypeReqVo.getOrderId(), saleOrderTypeReqVo.getCustomerId(), pdIdList);

        // 没有获取到对应的产品信息则为新签订单
        if (CollUtil.isEmpty(salePdIds)) {
            return BaseResult.ofSuccess(BizOrderSaleTypeEnum.NEWLY_SIGNED_ORDERS.getValue());
        }

        // 获取复购、新增产品的订单金额
        Pair<BigDecimal, BigDecimal> pair = BizSaleOrderCommonUtil.getOldAndNewProductAmount(salePdIds, saleOrderTypeReqVo.getProductList(),
                BizSaleOrderTypeProductReqVo::getPdId, BizSaleOrderTypeProductReqVo::getProductType, BizSaleOrderTypeProductReqVo::getOrderAmount, null);

        Integer saleType = BizSaleOrderCommonUtil.getCommonSaleTyp(saleOrderTypeReqVo.getBaseCurrencyOrderAmount(),
                saleOrderTypeReqVo.getCurrencyName(), salePdIds, saleTypeOrderAmount, pair.getKey(), pair.getValue());
        return BaseResult.ofSuccess(saleType);
    }

    /**
     * 设置订单金额的本位币信息
     *
     * @param saleOrderTypeReqVo 获取销售订单类型信息
     */
    private void setSaleTypeAmount(BizSaleOrderTypeReqVo saleOrderTypeReqVo) {
        if (StringUtils.isBlank(saleOrderTypeReqVo.getCurrencyName())) {
            return;
        }

        // 设置订单总金额
        saleOrderTypeReqVo.setBaseCurrencyOrderAmount(BigDecimal.ZERO);
        if (Objects.nonNull(saleOrderTypeReqVo.getTotalOrderAmount())) {
            BigDecimal baseCurrencyOrderAmount = CurrencyRateConvertUtil.convert(saleOrderTypeReqVo.getCurrencyName(), saleOrderTypeReqVo.getTotalOrderAmount());
            saleOrderTypeReqVo.setBaseCurrencyOrderAmount(baseCurrencyOrderAmount);
        }

        // 设置产品本位币金额
        for (BizSaleOrderTypeProductReqVo productReqVo : saleOrderTypeReqVo.getProductList()) {
            productReqVo.setBaseCurrencyOrderAmount(BigDecimal.ZERO);
            if (Objects.nonNull(productReqVo.getOrderAmount())) {
                BigDecimal baseCurrencyOrderAmount = CurrencyRateConvertUtil.convert(saleOrderTypeReqVo.getCurrencyName(), productReqVo.getOrderAmount());
                productReqVo.setBaseCurrencyOrderAmount(baseCurrencyOrderAmount);
            }
        }
    }

    /**
     * 查询跨境、在线订单、出口订单、内销订单 数量
     *
     * @param customerId 客户id
     * @return 查询客户的数量
     */
    public int countSaleOrder(Long customerId) {
        return bizSaleOrderMapper.countSaleOrder(customerId);
    }

    public List<BizSaleOrderProductAndCostRespVo.ProductRespVo> getSaleOrderProductInfos(BizSaleOrderOwnerProductAndCostReqVo reqVo) {
        List<BizSaleOrderProductAndCostRespVo.ProductRespVo> returnList = new ArrayList<>();
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(reqVo.getSaleOrderType())) {
            returnList = bizDomesticOrderBaseService.getAllProductInfosBySaleOrderId(reqVo.getSaleOrderId());
        }
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(reqVo.getSaleOrderType())) {
            returnList = bizExportOrderBaseService.getAllProductInfosBySaleOrderId(reqVo.getSaleOrderId());
        }
        // 查询海关编码税额
        List<String> pdCnNameList = returnList.stream().map(BizSaleOrderProductAndCostRespVo.ProductRespVo::getPdCnName).distinct().toList();
        List<SysHsCode> sysHsCodes = sysHsCodeService.queryByListForProduct(SecurityUtil.getUser().getOrgId(), pdCnNameList);
        // 查询出系统当前支持的税率
        SysBaseDataReqVo sysBaseDataReqVo = new SysBaseDataReqVo();
        sysBaseDataReqVo.setBaseDataType("TaxRate");
        sysBaseDataReqVo.setStatus(0);
        sysBaseDataReqVo.setTenantId(SecurityUtil.getUser().getTenantId());
        BaseResult<List<SysBaseDataPageVo>> taxRate = sysBaseDataService.getBaseDataList(sysBaseDataReqVo);
        // 校验基础数据接口返回结果
        if (!taxRate.isSuccess()) {
            return returnList;
        }
        List<SysBaseDataPageVo> data = taxRate.getData();
        // 保留完整vo对象，不要只抽税率，需要cnName
        List<SysBaseDataPageVo> sysTaxRateVoList = data.stream()
                .filter(vo -> vo.getTaxRate() != null)
                .toList();

        // key:海关编码对象  value:字典税率
        Map<SysHsCode, BigDecimal> hsTaxCache = new HashMap<>();
        // key:海关编码对象  value：来自SysBaseDataPageVo的cnName（你要的）
        Map<SysHsCode, String> hsTaxCacheCnName = new HashMap<>();
        Map<SysHsCode, Long> hsTaxBaseDataId = new HashMap<>();

        List<SysHsCode> filteredHsCodes = sysHsCodes.stream()
                .filter(hsCode -> {
                    String taxStr = hsCode.getHsValueAddedTax();
                    if (taxStr == null || taxStr.isBlank()) {
                        return false;
                    }
                    BigDecimal hsTax;
                    try {
                        hsTax = new BigDecimal(taxStr.trim());
                    } catch (NumberFormatException e) {
                        return false;
                    }
                    // 判断是否存在系统配置的税率
                    return sysTaxRateVoList.stream()
                            .anyMatch(vo -> vo.getTaxRate().compareTo(hsTax) == 0);
                })
                .toList();

        // 把缓存put移到filter外面，循环匹配拿字典cnName
        for (SysHsCode hsCode : filteredHsCodes) {
            String taxStr = hsCode.getHsValueAddedTax().trim();
            BigDecimal hsTax = new BigDecimal(taxStr);
            // 找到匹配税率的字典vo
            Optional<SysBaseDataPageVo> matchTaxVo = sysTaxRateVoList.stream()
                    .filter(vo -> vo.getTaxRate().compareTo(hsTax) == 0)
                    .findFirst();

            if (matchTaxVo.isPresent()) {
                SysBaseDataPageVo taxVo = matchTaxVo.get();
                hsTaxCache.put(hsCode, hsTax);
                // 这里取值：SysBaseDataPageVo 的 cnName
                hsTaxCacheCnName.put(hsCode, taxVo.getCnName());
                hsTaxBaseDataId.put(hsCode, taxVo.getBaseDataId());
            }
        }
        // 根据海关编码查询税率
        Map<String, List<SysHsCode>> hsCnNameMap = filteredHsCodes.stream().collect(Collectors.groupingBy(SysHsCode::getHsCnName));
        for (BizSaleOrderProductAndCostRespVo.ProductRespVo productRespVo : returnList) {
            List<SysHsCode> pdHsCodes = hsCnNameMap.get(productRespVo.getPdCnName());
            //循环回填
            if (CollUtil.isNotEmpty(pdHsCodes) && pdHsCodes.size() == 1) {
                SysHsCode code = pdHsCodes.get(0);
                productRespVo.setDefaultTaxRate(hsTaxCache.get(code));
                productRespVo.setDefaultTaxRateCnName(hsTaxCacheCnName.get(code));
                productRespVo.setDefaultBaseDataId(hsTaxBaseDataId.get(code));
            }
        }

        return returnList;
    }
}
