package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizEcommerceOrderBaseMapper;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizGiveawayOrderBase;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.entity.BizSupplyReturnProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizEcommerceOrderStatusRefreshService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.BizGiveawayOrderBaseService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.BizSupplyReturnCallbackService;
import com.huake.erp.business.service.BizSupplyReturnProductService;
import com.huake.erp.business.service.BizSupplyReturnService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.business.vo.resp.BizSaleFollowerRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductAmountVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductSelectVo;
import com.huake.erp.business.vo.resp.trace.BizSaleAfterTraceVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.service.FmsOutputInvoiceService;
import com.huake.erp.follower.service.FollowerOrderService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.AuxiliaryConstantsEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListTypeVo;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysParamSettingMapper;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.dao.WmsOutboundDeliveryBaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.entity.WmsPackingParcel;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.entity.WmsSettlementRelateOrders;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import com.huake.erp.wms.internal.model.InvoiceOutboundSagaContext;
import com.huake.erp.wms.internal.model.InvoiceOutboundQuantityLine;
import com.huake.erp.wms.internal.model.OutboundDeliveryDetailContext;
import com.huake.erp.wms.internal.model.OutboundExecutionDisplayResult;
import com.huake.erp.wms.internal.model.OutboundProductAssembly;
import com.huake.erp.wms.service.inv.WmsOutboundCostAdjustmentService;
import com.huake.erp.wms.vo.req.WmsOutboundDeliveryEditVo;
import com.huake.erp.wms.vo.req.WmsOutboundSkuUnitPriceVo;
import com.huake.erp.wms.vo.resp.WmsOutboundDeliveryParcelGroupRelationParcelRespVo;
import com.huake.erp.wms.vo.resp.WmsOutboundDeliverySkuSendNumRespVo;
import com.huake.erp.wms.vo.resp.WmsOutboundDeliveryVo;
import com.huake.erp.wms.vo.resp.WmsOutboundFollowerRespVo;
import com.huake.erp.wms.vo.resp.WmsOutboundPrintVo;
import com.huake.erp.wms.vo.resp.WmsOutboundProductMoveVo;
import com.huake.erp.wms.vo.resp.WmsOutboundProductSkuInfoVo;
import com.huake.erp.wms.vo.resp.WmsOutboundProductVo;
import com.huake.erp.wms.vo.resp.WmsPackingProductResp;
import com.huake.erp.wms.vo.resp.WmsSettlementDetailVo;
import com.huake.erp.wms.vo.search.WmsOutboundDeliverySearchVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 出库单基础信息表(WmsOutboundDeliveryBase)表服务实现类
 *
 * @author sunxk
 * @since 2023-05-04
 */
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.OUTBOUND_SHEET, dataCode = "outbound")
public class WmsOutboundDeliveryBaseService extends
        ServiceImpl<WmsOutboundDeliveryBaseMapper, WmsOutboundDeliveryBase> implements IBizPrintService {

    @Resource
    private InvoiceOutboundQuantityService outboundQuantities;
    @Resource
    private InvoiceOutboundQuantityRecordService quantityRecords;

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizOrderTransPlanService orderTransPlanService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private BizEcommerceOrderStatusRefreshService bizEcommerceOrderStatusRefreshService;

    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizExportOrderProductService exportOrderProductService;
    @Resource
    private BizGiveawayOrderBaseService giveawayOrderBaseService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsInvoiceService invoiceService;
    @Resource
    private WmsInvoiceAllocationSupport wmsInvoiceAllocationSupport;
    @Resource
    private WmsSettlementBaseService wmsSettlementBaseService;
    @Resource
    private WmsPackingBaseService packingBaseService;
    @Resource
    private WmsPackingParcelGroupService wmsPackingParcelGroupService;
    @Resource
    private WmsPackingParcelService wmsPackingParcelService;
    @Resource
    private BizSupplyReturnProductService supplyReturnProductService;
    @Resource
    private BizSupplyReturnCallbackService bizSupplyReturnCallbackService;
    @Resource
    private WmsOutboundDeliveryBaseMapper outboundDeliveryBaseMapper;
    @Resource
    private WmsOutboundDeliveryProductService wmsOutboundDeliveryProductService;
    @Resource
    private WmsOutboundDeliveryProductSkuService wmsOutboundDeliveryProductSkuService;
    @Resource
    private WmsOutboundCostAdjustmentService outboundCostAdjustmentService;
    @Resource
    private WmsOutboundSourceTraceService outboundSourceTraceService;
    @Resource
    private WmsOutboundDeliveryParcelGroupRelationService wmsOutboundDeliveryParcelGroupRelationService;
    @Resource
    private BizEcommerceOrderBaseMapper bizEcommerceOrderBaseMapper;
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private BizSupplyReturnService bizSupplyReturnService;

    @Resource
    private BizAfterSalesOrderService bizAfterSalesOrderService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private FollowerOrderService followerOrderService;
    @Resource
    private SysUserService userService;
    @Resource
    private WmsOrderRemarkService orderRemarkService;
    @Resource
    private WmsOutboundDeliveryLockService outboundDeliveryLockService;
    @Resource
    private ObjectProvider<InvoiceOutboundApprovalService> invoiceOutboundApprovalServiceProvider;

    @Resource
    private SysParamSettingMapper sysParamSettingMapper;
    @Resource
    private FmsOutputInvoiceService fmsOutputInvoiceService;

    private static void fillBaseInfo(WmsOutboundPrintVo.PrintBaseInfo printBaseInfo,
                                     BizOrderTransPlanCard transPlanCard,
                                     WmsOutboundDeliveryBase baseVo,
                                     WmsOutboundPrintVo printResp) {
        printBaseInfo.setBillCode(baseVo.getBillCode());
        printBaseInfo.setCreateName(baseVo.getPreparedName());
        printBaseInfo.setBillDate(baseVo.getBillDate());
        printBaseInfo.setRemarks(baseVo.getRemarks());
        printBaseInfo.setSourceBillCode(baseVo.getSourceBillCode());
        if (Objects.equals(baseVo.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                || Objects.equals(baseVo.getSourceBillType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
            printBaseInfo.setSourceBillCode(baseVo.getSaleCode());
        }

        printBaseInfo.setCustomerName(baseVo.getCustomerName());
        if (Objects.nonNull(transPlanCard)) {
            List<BizOrderTransPlan> bizOrderTransPlans = transPlanCard.getTransPlans();
            List<BizOrderTransPlan> plans = bizOrderTransPlans.stream().filter(t ->
                    BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue().equals(t.getTransportationModeId())
                            || BizSchemeNameEnum.RETURN_ADDRESS.getValue().equals(t.getTransportationModeId())).toList();
            if (CollUtil.isNotEmpty(plans)) {
                BizOrderTransPlan plan = plans.get(0);
                printBaseInfo.setAddressee(plan.getAddressee());
                printBaseInfo.setReceivingAddress(plan.getReceivingAddress());
                printBaseInfo.setReceivingNumber(plan.getReceivingNumber());
            } else {
                BizOrderTransPlan plan = bizOrderTransPlans.get(0);
                printBaseInfo.setAddressee(plan.getAddressee());
                printBaseInfo.setReceivingAddress(plan.getReceivingAddress());
                printBaseInfo.setReceivingNumber(plan.getReceivingNumber());
            }
        }
        printResp.setBase(printBaseInfo);
    }

    private static void setQueryParam(WmsOutboundDeliverySearchVo searchVo) {
        if (searchVo.getEndTime() != null) {
            searchVo.setEndTime(DateUtil.offsetDay(searchVo.getEndTime(), 1));
        }
        if (CollUtil.isNotEmpty(searchVo.getFactoryDirectList()) && searchVo.getFactoryDirectList().size() == 1) {
            if (searchVo.getFactoryDirectList().contains(NumberConstants.ZERO)) {
                searchVo.setIsFactoryDirect(Boolean.FALSE);
            } else if (searchVo.getFactoryDirectList().contains(NumberConstants.ONE)) {
                searchVo.setIsFactoryDirect(Boolean.TRUE);
            }
        }
    }

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        WmsOutboundDeliveryBase orderBase = baseMapper.selectById(orderId);
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(orderBase.getBillCode());
        vo.setCollectionAccountId(null);
        return vo;
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        OutboundDeliveryDetailContext detailContext = buildOutboundDetailContext(orderId);
        BaseResult<WmsOutboundDeliveryVo> result = detailContext.getDetailResult();
        if (!result.isSuccess()) {
            return null;
        }
        OutboundExecutionDisplayResult executionDisplay = detailContext.getExecutionDisplay();
        if (!executionDisplay.isComplete()) {
            log.warn("出库打印 WMS 仓库事实不完整，outboundId={}，errors={}", orderId, executionDisplay.getErrors());
            throw new ServiceException(WmsErrorCode.E44491);
        }
        WmsOutboundDeliveryVo infoVo = result.getData();
        WmsOutboundPrintVo printResp = new WmsOutboundPrintVo();
        printResp.setFormId(orderId);
        WmsOutboundDeliveryBase deliveryBase = infoVo.getOutboundDeliveryBase();
        WmsOutboundPrintVo.PrintBaseInfo printBaseInfo = new WmsOutboundPrintVo.PrintBaseInfo();
        fillBaseInfo(printBaseInfo, infoVo.getTransPlanCard(), deliveryBase, printResp);
        List<WmsOutboundProductVo> products = infoVo.getProducts();
        List<WmsOutboundPrintVo.PrintProductInfo> printProductInfos = new ArrayList<>();
        for (WmsOutboundProductVo product : products) {
            List<WmsOutboundProductSkuInfoVo> skuInfoVos = product.getSkuInfoVos();
            if (CollUtil.isEmpty(skuInfoVos)) {
                continue;
            }
            for (WmsOutboundProductSkuInfoVo skuInfoVo : skuInfoVos) {
                WmsOutboundPrintVo.PrintProductInfo printProductInfo = new WmsOutboundPrintVo.PrintProductInfo();
                List<String> names = executionDisplay.warehouseNames(
                        product.getOutboundDeliveryProductId(), skuInfoVo.getSkuPdId());
                fillProductInfo(product, printProductInfo, deliveryBase, names, skuInfoVo);
                printProductInfos.add(printProductInfo);
            }
        }
        printResp.setProducts(printProductInfos);
        WmsOutboundDeliveryBase base = getById(orderId);
        printResp.setPrintOrgId(base.getOrgId());
        printResp.setPrintUserId(base.getPreparedBy());
        printResp.setOrderFlowStatus(base.getApprovalStatus());
        printResp.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(base.getInstanceId()));
        return printResp;
    }

    private void fillProductInfo(WmsOutboundProductVo product,
                                 WmsOutboundPrintVo.PrintProductInfo printProductInfo,
                                 WmsOutboundDeliveryBase baseVo, List<String> names,
                                 WmsOutboundProductSkuInfoVo skuInfoVo) {

        printProductInfo.setPdCode(product.getPdCode());
        printProductInfo.setSkuPdCode(skuInfoVo.getSkuPdCode());
        printProductInfo.setPdCnName(product.getPdCnName());
        printProductInfo.setPdCnModel(product.getPdCnModel());
        if (Objects.equals(baseVo.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                || Objects.equals(baseVo.getSourceBillType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
            printProductInfo.setCount(skuInfoVo.getSendNum());
        } else {
            printProductInfo.setCount(Objects.isNull(product.getReturnsCount())
                    ? null : product.getReturnsCount());
        }
        // 打印模板sku
        printProductInfo.setUnitPrice(skuInfoVo.getOutboundUnitPrice());
        printProductInfo.setMeterUnitName(product.getMeterUnitName());
        printProductInfo.setWarehouseName(CollUtil.join(names, "、"));
        printProductInfo.setPackageUnit(product.getPackageUnit());
        printProductInfo.setPackageCount(product.getPackageCount());
    }

    /**
     * 通过ID查询单条数据
     *
     * @param billId 出库单id
     * @return 实例对象
     */
    public BaseResult<WmsOutboundDeliveryVo> getOutboundDetail(Long billId) {
        return buildOutboundDetailContext(billId).getDetailResult();
    }

    private OutboundDeliveryDetailContext buildOutboundDetailContext(Long billId) {
        WmsOutboundDeliveryBase outboundDeliveryBase = this.outboundDeliveryBaseMapper.queryById(billId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(outboundDeliveryBase) || !Objects.equals(outboundDeliveryBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return new OutboundDeliveryDetailContext(BaseResult.ofFail(WmsErrorCode.OUTBOUND_NOT_EXIST),
                    OutboundExecutionDisplayResult.empty());
        }
        WmsOutboundDeliveryVo outboundDeliveryVo = new WmsOutboundDeliveryVo();
        if (Objects.equals(outboundDeliveryBase.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            Locale locale = UserLocaleContextHolder.getLocale();
            outboundDeliveryBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
        }

        // 出库单基本信息
        outboundDeliveryVo.setOutboundDeliveryBase(outboundDeliveryBase);
        // 出运计划单的运输方案
        BizOrderTransPlanCard card = getTransPlan(outboundDeliveryBase);

        outboundDeliveryVo.setTransPlanCard(card);
        // 出库单产品信息
        Long sourceBillId = outboundDeliveryBase.getSourceBillId();
        Integer sourceBillType = outboundDeliveryBase.getSourceBillType();
        // 出库单上游单据是拣配单时
        if (Objects.equals(BizSourceBillTypeEnum.PACKING_SHEET.getValue(), sourceBillType)) {
            outboundDeliveryVo.setParcels(packingBaseService.getBaseMapper().findParcelGroupsByPackingId(sourceBillId));
            // 下拉选框处理
            outboundDeliveryVo.setTransPlanParcels(packingBaseService.getBaseMapper().findParcelsByPackingId(sourceBillId));
        } else if (Objects.equals(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), sourceBillType)) {
            outboundDeliveryVo.setParcels(wmsOutboundDeliveryParcelGroupRelationService.getBaseMapper().findParcelGroupsByInvoiceId(billId));
        }
        // 产品装配与溯源共用同次加载的数据，避免同请求内重复查询
        OutboundProductAssembly productAssembly = assembleOutboundProducts(outboundDeliveryBase);
        OutboundExecutionDisplayResult executionDisplay = getSkuPdList(productAssembly.getProducts(),
                outboundDeliveryBase, productAssembly);
        outboundDeliveryVo.setProducts(productAssembly.getProducts());
        return new OutboundDeliveryDetailContext(BaseResult.ofSuccess(outboundDeliveryVo), executionDisplay);
    }

    /**
     * 组装出库产品 SKU，并返回同次查询取得的 WMS 执行展示事实。
     *
     * @param pdList       出库产品
     * @param deliveryBase 出库单
     * @param assembly     同次请求的产品装配结果（产品实体行与拣配产品，供溯源复用）
     * @return WMS 执行展示结果
     */
    public OutboundExecutionDisplayResult getSkuPdList(List<WmsOutboundProductVo> pdList,
                                                       WmsOutboundDeliveryBase deliveryBase,
                                                       OutboundProductAssembly assembly) {
        if (Objects.isNull(deliveryBase)) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        OutboundExecutionDisplayResult executionDisplay = getInvoiceProductVos(deliveryBase, pdList, assembly);
        // 产品主图统一在此填充一次，装配阶段不再重复查询
        if (CollUtil.isNotEmpty(pdList)) {
            pdImgAlbumRelationService.setPdMainImgPathByPdIds(
                    pdList, WmsOutboundProductVo::getPdId, "pdMainPath");
        }
        return executionDisplay;
    }

    private OutboundProductAssembly assembleOutboundProducts(WmsOutboundDeliveryBase deliveryBase) {
        // 1. 查询出库单产品实体行，装配与溯源共用，避免同请求重复查询
        List<WmsOutboundDeliveryProduct> wmsOutboundDeliveryProducts = wmsOutboundDeliveryProductService.listByBillId(deliveryBase.getBillId());
        Long sourceBillId = deliveryBase.getSourceBillId();
        Integer sourceBillType = deliveryBase.getSourceBillType();
        List<WmsOutboundProductVo> products = null;
        List<WmsPackingProductResp> productsAndParcels = null;
        // 2. 出库单上游单据是拣配单时
        if (Objects.equals(BizSourceBillTypeEnum.PACKING_SHEET.getValue(), sourceBillType)) {
            productsAndParcels = packingBaseService.getWmsPackingProductResps(sourceBillId);
            if (CollUtil.isEmpty(productsAndParcels)) {
                throw new ServiceException(WmsErrorCode.E44367);
            }
            products = new ArrayList<>();
            Map<String, WmsPackingProductResp> packingProductMap = productsAndParcels.stream()
                    .collect(Collectors.toMap(p -> p.getSaleOrderId() + ":" + p.getPdId(), Function.identity(), (k1, k2) -> k1));
            for (WmsOutboundDeliveryProduct wmsOutboundDeliveryProduct : wmsOutboundDeliveryProducts) {
                WmsOutboundProductVo wmsOutboundProductVo = new WmsOutboundProductVo();
                String key = wmsOutboundDeliveryProduct.getSaleOrderId() + ":" + wmsOutboundDeliveryProduct.getPdId();
                if (packingProductMap.containsKey(key)) {
                    BeanUtil.copyProperties(packingProductMap.get(key), wmsOutboundProductVo);
                }
                BeanUtil.copyProperties(wmsOutboundDeliveryProduct, wmsOutboundProductVo);
                products.add(wmsOutboundProductVo);
            }
        }
        // 3. 出库单上游单据是 采购退货单或生产退货单
        if (Objects.equals(BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue(), sourceBillType)
                || Objects.equals(BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue(), sourceBillType)) {
            List<BizSupplyReturnProduct> supplyReturnProducts = supplyReturnProductService.listByBill(sourceBillId);
            Map<Long, BizSupplyReturnProduct> supplyReturnProductMap = supplyReturnProducts.stream()
                    .collect(Collectors.toMap(BizSupplyReturnProduct::getPdId, Function.identity(), (k1, k2) -> k1));
            products = new ArrayList<>();
            for (WmsOutboundDeliveryProduct wmsOutboundDeliveryProduct : wmsOutboundDeliveryProducts) {
                WmsOutboundProductVo wmsOutboundProductVo = new WmsOutboundProductVo();
                if (supplyReturnProductMap.containsKey(wmsOutboundDeliveryProduct.getPdId())) {
                    BeanUtil.copyProperties(supplyReturnProductMap.get(wmsOutboundDeliveryProduct.getPdId()), wmsOutboundProductVo);
                }
                BeanUtil.copyProperties(wmsOutboundDeliveryProduct, wmsOutboundProductVo);
                products.add(wmsOutboundProductVo);
            }
        }
        // 4. 上游单据是出运计划单
        if (Objects.equals(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), sourceBillType)) {
            products = new ArrayList<>();
            for (WmsOutboundDeliveryProduct wmsOutboundDeliveryProduct : wmsOutboundDeliveryProducts) {
                WmsOutboundProductVo productVo = new WmsOutboundProductVo();
                BeanUtil.copyProperties(wmsOutboundDeliveryProduct, productVo);
                productVo.setPackingProductId(wmsOutboundDeliveryProduct.getOutboundDeliveryProductId());
                productVo.setDirectDeliveryNum(wmsOutboundDeliveryProduct.getSendNum());
                productVo.setNonDirectDeliveryNum(BigDecimal.ZERO);
                products.add(productVo);
            }
            // 设置产品的包裹信息
            List<Long> productIdList = wmsOutboundDeliveryProducts.stream().map(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId).toList();
            List<WmsOutboundDeliveryParcelGroupRelationParcelRespVo> relationParcelList =
                    wmsOutboundDeliveryParcelGroupRelationService.getRelationByProductIds(productIdList);
            for (WmsOutboundProductVo product : products) {
                String parcelCode = relationParcelList.stream().filter(n -> product.getPackingProductId().equals(n.getOutboundDeliveryProductId()))
                        .map(WmsOutboundDeliveryParcelGroupRelationParcelRespVo::getParcelCode)
                        .collect(Collectors.joining(StrPool.COMMA));
                product.setParcelCode(parcelCode);
            }
        }
        // 5. 产品主图不在装配阶段填充，由 getSkuPdList 统一填充一次
        return new OutboundProductAssembly(products, wmsOutboundDeliveryProducts);
    }

    /**
     * 出库单分页列表查询
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<WmsOutboundDeliveryBase>> getOutboundPage(WmsOutboundDeliverySearchVo searchVo) {
        Integer pageNum = searchVo.getPageNum();
        Integer pageSize = searchVo.getPageSize();
        setQueryParam(searchVo);
        List<WmsOutboundDeliveryBase> deliveryBases = baseMapper.getList(searchVo);
        if (CollUtil.isEmpty(deliveryBases)) {
            return BaseResult.ofSuccess(PageUtil.getPage(deliveryBases, pageNum, pageSize));
        }
        // 查询订单收款状态
        queryOrderI18nApplyAndCollectionStatus(deliveryBases);
        // 过滤订单收款状态
        if (CollUtil.isNotEmpty(searchVo.getCollectionStatus()) && CollUtil.size(deliveryBases) > 0) {
            deliveryBases = deliveryBases.stream()
                    .filter(r -> ((searchVo.getCollectionStatus().contains(NullDefaultConstants.NULL_INTEGER) && Objects.isNull(r.getCollectionStatus()))
                            || CollUtil.contains(searchVo.getCollectionStatus(), r.getCollectionStatus())))
                    .toList();
        }
        return BaseResult.ofSuccess(PageUtil.getPage(deliveryBases, pageNum, pageSize));
    }

    /**
     * 出库单分页列表查询无数据权限
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<WmsOutboundFollowerRespVo>> getOutboundPageNoPermission(WmsOutboundDeliverySearchVo searchVo) {
        Integer pageNum = searchVo.getPageNum();
        Integer pageSize = searchVo.getPageSize();
        setQueryParam(searchVo);
        List<WmsOutboundFollowerRespVo> deliveryBases = baseMapper.getListNoPermission(searchVo);
        if (CollUtil.isEmpty(deliveryBases)) {
            return BaseResult.ofSuccess(PageUtil.getPage(deliveryBases, pageNum, pageSize));
        }
        // 查询订单跟单员
        querySaleOrderFollower(deliveryBases, searchVo.getTargetBillType());
        // 过滤订单收款状态
        if (CollUtil.isNotEmpty(searchVo.getCollectionStatus()) && CollUtil.size(deliveryBases) > 0) {
            deliveryBases = deliveryBases.stream().filter(r -> CollUtil.contains(searchVo.getCollectionStatus(),
                    r.getCollectionStatus())).toList();
        }
        return BaseResult.ofSuccess(PageUtil.getPage(deliveryBases, pageNum, pageSize));
    }

    /**
     * 跟单员列表
     *
     * @param condition 查询条件
     * @return 跟单员列表
     */
    public BaseResult<Page<SysUser>> follower(WmsOutboundDeliverySearchVo condition) {
        setQueryParam(condition);
        condition.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<SysUser> page = new Page<>(condition.getPageNum(), condition.getPageSize());
        Page<SysUser> users = baseMapper.follower(condition, page);
        Locale locale = UserLocaleContextHolder.getLocale();
        users.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NullDefaultConstants.NULL_LONG)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(users);
    }

    private void querySaleOrderFollower(List<WmsOutboundFollowerRespVo> outboundDeliveryBases, Integer targetBillType) {
        List<Long> outboundIds =
                outboundDeliveryBases.stream().map(WmsOutboundFollowerRespVo::getBillId).toList();
        List<WmsOutboundProductVo> productVos = baseMapper.getProductsByOutboundIds(outboundIds);
        Map<Long, List<WmsOutboundProductVo>> pdMap = productVos.stream()
                .collect(Collectors.groupingBy(WmsOutboundProductVo::getBillId, Collectors.toList()));
        Map<Integer, List<Long>> saleOrderMap = productVos.stream()
                .filter(r -> Objects.nonNull(r.getSaleOrderId()) && Objects.nonNull(r.getSaleOrderType()))
                .collect(Collectors.groupingBy(
                        WmsOutboundProductVo::getSaleOrderType,
                        Collectors.mapping(WmsOutboundProductVo::getSaleOrderId, Collectors.toList())
                ));
        Map<Long, BizSaleFollowerRespVo> saleFollowerMap = followerOrderService.getSaleFollower(saleOrderMap, targetBillType);
        for (WmsOutboundFollowerRespVo order : outboundDeliveryBases) {
            if (CollUtil.isNotEmpty(pdMap.get(order.getBillId()))) {
                List<WmsOutboundProductVo> pds = pdMap.get(order.getBillId());
                if (pds.stream().map(WmsOutboundProductVo::getSaleOrderId).distinct().toList().size() != 1) {
                    continue;
                }
                BizSaleFollowerRespVo bizSaleFollowerRespVo = saleFollowerMap.getOrDefault(pds.get(0).getSaleOrderId(), new BizSaleFollowerRespVo());
                order.setSaleFollowerId(bizSaleFollowerRespVo.getFollowerId());
                order.setSaleFollowerName(bizSaleFollowerRespVo.getFollowerName());
            }
        }
    }

    /**
     * 查询订单付款状态
     *
     * @param outboundDeliveryBases 出库单信息
     */
    private void queryOrderI18nApplyAndCollectionStatus(List<WmsOutboundDeliveryBase> outboundDeliveryBases) {
        List<Long> outboundIds =
                outboundDeliveryBases.stream().map(WmsOutboundDeliveryBase::getBillId).toList();
        List<WmsOutboundProductVo> productVos = baseMapper.getProductsByOutboundIds(outboundIds);
        dealOrderI18nApplyAndCollectionStatus(outboundDeliveryBases, productVos);
    }

    private void dealOrderI18nApplyAndCollectionStatus(List<WmsOutboundDeliveryBase> outboundDeliveryBases,
                                                       List<WmsOutboundProductVo> productVos) {
        Map<Long, List<WmsOutboundProductVo>> pdMap = productVos.stream()
                .collect(Collectors.groupingBy(WmsOutboundProductVo::getBillId, Collectors.toList()));
        Locale locale = UserLocaleContextHolder.getLocale();
        String convertCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale);
        for (WmsOutboundDeliveryBase order : outboundDeliveryBases) {
            if (Objects.equals(order.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                order.setCreateName(convertCreator);
            }
            if (CollUtil.isNotEmpty(pdMap.get(order.getBillId()))) {
                List<WmsOutboundProductVo> pds = pdMap.get(order.getBillId());
                Set<Integer> receiptStatus = pds.stream().map(WmsOutboundProductVo::getReceiptStatus).collect(Collectors.toSet());
                // 无需收款(3)视同已收款(2)参与聚合
                Set<Integer> normalizedStatus = receiptStatus.stream()
                        .map(r -> Objects.equals(r, NumberConstants.INTEGER_THREE) ? NumberConstants.TWO : r)
                        .collect(Collectors.toSet());
                if (normalizedStatus.stream().allMatch(r -> Objects.equals(r, NumberConstants.ZERO))) {
                    order.setCollectionStatus(NumberConstants.ZERO);
                } else if (normalizedStatus.stream().allMatch(r -> Objects.equals(r, NumberConstants.TWO))) {
                    order.setCollectionStatus(NumberConstants.TWO);
                } else {
                    order.setCollectionStatus(NumberConstants.ONE);
                }
            }
        }
    }

    /**
     * 查询出库单运输方案
     *
     * @param outboundDeliveryBase 出库单信息
     */
    public BizOrderTransPlanCard getTransPlan(WmsOutboundDeliveryBase outboundDeliveryBase) {
        // 出库单自己有，取出库单的运输方案
        BizOrderTransPlanCard card = orderTransPlanService.getTransPlanByBillId(outboundDeliveryBase.getBillId());
        if (Objects.nonNull(card)) {
            return card;
        }
        // 出库单没有，通过订单朔源查询
        if (BizSourceBillTypeEnum.PACKING_SHEET.getValue().equals(outboundDeliveryBase.getSourceBillType())) {
            // 查询出运计划单id
            Long invoiceOrderId = getInvoiceOrderId(outboundDeliveryBase.getBillId());
            if (Objects.nonNull(invoiceOrderId)) {
                // 出运计划单有运输方案,取出运计划单运输方案，合并单一定有自己的运输方案
                BizOrderTransPlanCard card1 = orderTransPlanService.getTransPlanByBillId(invoiceOrderId);
                if (Objects.nonNull(card1)) {
                    return card1;
                }
                WmsInvoiceBase invoiceBase = invoiceService.getById(invoiceOrderId);
                // 出运计划单、工厂发货单都没有，取销售订单运输方案
                return orderTransPlanService.getTransPlanByBillId(invoiceBase.getSaleId());
            }
        }
        // 上游单据是出运计划单
        if (BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue().equals(outboundDeliveryBase.getSourceBillType())) {
            // 出运计划单有运输方案,取出运计划单运输方案，合并单一定有自己的运输方案
            BizOrderTransPlanCard card1 = orderTransPlanService.getTransPlanByBillId(outboundDeliveryBase.getSourceBillId());
            if (Objects.nonNull(card1)) {
                return card1;
            }
            // 出运计划单、工厂发货单都没有，取销售订单运输方案
            return orderTransPlanService.getTransPlanByBillId(outboundDeliveryBase.getOrderId());
        }
        return null;
    }

    /**
     * 编辑出库单
     *
     * @param billId 出库单id
     * @param editVo 出库单编辑数据
     * @return 查询结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateOutboundDelivery(Long billId, WmsOutboundDeliveryEditVo editVo) {
        WmsOutboundDeliveryBase initial = this.outboundDeliveryBaseMapper.queryById(billId);
        if (Objects.isNull(initial)) {
            return BaseResult.ofFail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        outboundDeliveryLockService.acquire(initial.getTenantId(), initial.getOrgId(), billId);
        if (invoiceOutboundApprovalService().isProcessing(billId)) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        return updateOutboundDeliveryAfterLock(billId, editVo);
    }

    /**
     * 在出库单锁内更新主单和运输方案。
     *
     * @param billId 出库单 ID
     * @param editVo 出库单编辑数据
     * @return 更新结果
     */
    private BaseResult<Object> updateOutboundDeliveryAfterLock(Long billId, WmsOutboundDeliveryEditVo editVo) {
        WmsOutboundDeliveryBase outboundDeliveryBase = this.outboundDeliveryBaseMapper.queryById(billId);
        if (Objects.isNull(outboundDeliveryBase)) {
            return BaseResult.ofFail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        // 已完成的出库单不可修改
        if (Objects.equals(outboundDeliveryBase.getBillStatus(), WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_OUTBOUND_ORDERS_CANNOT_BE_MODIFIED);
        }
        // 出库单提交必须有运输方案 否则无法向下游流转
        BizOrderTransPlanCard transPlanCard = editVo.getTransPlanCard();
        validTrans(transPlanCard);

        WmsOutboundDeliveryBase deliveryBase = editVo.getOutboundDeliveryBase();
        if ((Objects.equals(deliveryBase.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                || Objects.equals(deliveryBase.getSourceBillType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()))
                && CharSequenceUtil.isBlank(outboundDeliveryBase.getCustomerName())) {
            throw new ServiceException(WmsErrorCode.E44368);
        }
        if (Objects.nonNull(deliveryBase.getFollowerId())) {
            SysUser user = userService.getById(deliveryBase.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        BeanUtil.copyProperties(deliveryBase, outboundDeliveryBase);
        updateBillStatus(billId, outboundDeliveryBase);
        baseMapper.updateById(outboundDeliveryBase);
        // 出库单处理运输方案
        if (CollUtil.isNotEmpty(transPlanCard.getTransPlans())) {
            List<Long> parcelIds = transPlanCard.getTransPlans().stream().flatMap(t -> t.getParcelIds().stream()).toList();
            if (CollUtil.isNotEmpty(parcelIds)) {
                List<WmsPackingParcel> parcels = wmsPackingParcelService.listByIds(parcelIds);
                Map<Long, String> codeMap = parcels.stream().collect(Collectors.toMap(WmsPackingParcel::getParcelId, WmsPackingParcel::getParcelCode));
                transPlanCard.getTransPlans().forEach(t -> {
                    List<Long> partParcelIds = t.getParcelIds();
                    if (CollUtil.isNotEmpty(partParcelIds)) {
                        t.setParcelStr(CollUtil.join(partParcelIds.stream().map(codeMap::get).filter(Objects::nonNull).toList(), StrPool.COMMA));
                    }
                });
            }
        }
        orderTransPlanService.transPlanManage(transPlanCard);
        return BaseResult.ofSuccess(outboundDeliveryBase);
    }

    private void updateBillStatus(Long billId, WmsOutboundDeliveryBase outboundDeliveryBase) {
        if (Objects.equals(outboundDeliveryBase.getApprovalStatus(), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(billId);
        }
    }


    private void validTrans(BizOrderTransPlanCard transPlanCard) {
        if (Objects.isNull(transPlanCard)) {
            throw new ServiceException(WmsErrorCode.E44369);
        }
        if (CollUtil.isNotEmpty(transPlanCard.getTransPlans())) {
            for (BizOrderTransPlan transPlan : transPlanCard.getTransPlans()) {
                if (ObjectUtil.hasEmpty(transPlan.getCurrencyId(), transPlan.getCurrencyName())) {
                    throw new ServiceException(WmsErrorCode.E44370);
                }
            }
        }
    }

    /**
     * 通过ID查询单条数据
     *
     * @param billId 出库单id
     * @return 实例对象
     */
    public BaseResult<List<WmsOutboundProductVo>> getOutboundPdList(Long billId) {
        WmsOutboundDeliveryBase outboundDeliveryBase = this.outboundDeliveryBaseMapper.queryById(billId);
        if (Objects.isNull(outboundDeliveryBase)) {
            return BaseResult.ofFail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        OutboundProductAssembly productAssembly = assembleOutboundProducts(outboundDeliveryBase);
        getSkuPdList(productAssembly.getProducts(), outboundDeliveryBase, productAssembly);
        return BaseResult.ofSuccess(productAssembly.getProducts());
    }

    /**
     * 出运计划单绑定采购等信息
     *
     * @param deliveryBase 出运计划单
     * @param pdList 出库产品
     * @param assembly 同次请求的产品装配结果（产品实体行与拣配产品，供溯源复用）
     * @return 同次 WMS 查询取得的出库执行展示结果
     */
    private OutboundExecutionDisplayResult getInvoiceProductVos(WmsOutboundDeliveryBase deliveryBase,
                                                                List<WmsOutboundProductVo> pdList,
                                                                OutboundProductAssembly assembly) {
        Integer sourceBillType = deliveryBase.getSourceBillType();
        List<Long> productIdList = pdList.stream().map(WmsOutboundProductVo::getOutboundDeliveryProductId).toList();
        List<WmsOutboundDeliveryProductSku> productSkuInfos = wmsOutboundDeliveryProductSkuService.selectSkuByProductIds(productIdList);
        if (CollUtil.isEmpty(productSkuInfos)) {
            throw new ServiceException(WmsErrorCode.E44371);
        }
        // skuPdId 去重 并累计求和发货数量
        Map<String, List<WmsOutboundDeliveryProductSku>> skuPdMap = productSkuInfos.stream().collect(Collectors.groupingBy(WmsOutboundDeliveryProductSku::groupSkuPdId));
        Map<String, WmsOutboundDeliveryProductSku> skuPdIdMap = new HashMap<>();
        skuPdMap.forEach((k, v) -> {
            if (skuPdIdMap.containsKey(k)) {
                return;
            }
            if (CollUtil.size(v) == 1) {
                skuPdIdMap.put(k, v.get(0));
            } else {
                BigDecimal sendNum = v.stream().map(WmsOutboundDeliveryProductSku::getSendNum).reduce(BigDecimal.ZERO, BigDecimal::add);
                v.get(0).setSendNum(sendNum);
                BigDecimal giveawayQuantity = v.stream().map(WmsOutboundDeliveryProductSku::getGiveawayQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
                v.get(0).setGiveawayQuantity(giveawayQuantity);
                BigDecimal normalQuantity = v.stream().map(WmsOutboundDeliveryProductSku::getNormalQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
                v.get(0).setNormalQuantity(normalQuantity);
                skuPdIdMap.put(k, v.get(0));
            }
        });

        Map<Object, List<WmsOutboundDeliveryProductSku>> productSkuMap = skuPdIdMap.values().stream()
                .collect(Collectors.groupingBy(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductId));

        // 获取销售订单的产品单价
        Map<String, BizSaleOrderProductAmountVo> saleProductUnitPriceAndAmount = getSaleProductUnitPriceAndAmount(pdList);
        pdList.forEach(product -> {
            List<WmsOutboundDeliveryProductSku> productSkuList = productSkuMap.getOrDefault(product.getOutboundDeliveryProductId(), new ArrayList<>());
            List<WmsOutboundProductSkuInfoVo> skuPdInfos = new ArrayList<>(productSkuList.size());
            productSkuList.forEach(s -> {
                WmsOutboundProductSkuInfoVo skuPdInfo = new WmsOutboundProductSkuInfoVo();
                BeanUtil.copyProperties(product, skuPdInfo);
                BeanUtil.copyProperties(s, skuPdInfo);
                skuPdInfo.setQualifiedNum(Objects.isNull(product.getQualifiedNum()) ? BigDecimal.ZERO : product.getQualifiedNum());
                skuPdInfo.setPackingNum(skuPdInfo.getSendNum());
                if (Objects.nonNull(skuPdInfo.getOutboundCost()) || Objects.nonNull(skuPdInfo.getGiveawayOutboundCost())) {
                    skuPdInfo.setTotalCost((Objects.isNull(skuPdInfo.getOutboundCost()) ? BigDecimal.ZERO : skuPdInfo.getOutboundCost())
                            .add(Objects.isNull(skuPdInfo.getGiveawayOutboundCost()) ? BigDecimal.ZERO : skuPdInfo.getGiveawayOutboundCost()));
                }
                // 设置标准品的销售单价和销售金额
                String saleKey = product.getSaleOrderId() + ":" + product.getPdId();
                if (saleProductUnitPriceAndAmount.containsKey(saleKey)) {
                    BizSaleOrderProductAmountVo bizSaleOrderProductAmountVo = saleProductUnitPriceAndAmount.get(saleKey);
                    BigDecimal saleUnitPrice = bizSaleOrderProductAmountVo.getUnitPrice();
                    skuPdInfo.setSaleUnitPrice(saleUnitPrice);
                    BigDecimal standardNum = skuPdInfo.getSendNum().subtract(skuPdInfo.getGiveawayQuantity());
                    BigDecimal saleAmount = AmountUtil.multiplySevenPlaces(saleUnitPrice, standardNum);
                    skuPdInfo.setSaleAmount(settingAmountFormat(saleAmount));
                }
                skuPdInfos.add(skuPdInfo);
            });
            BigDecimal factoryDirectDeliveryNum = BigDecimal.ZERO;
            if (sourceBillType.equals(BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
                factoryDirectDeliveryNum = product.getDirectDeliveryNum();
            } else if (sourceBillType.equals(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
                factoryDirectDeliveryNum = productSkuList.stream().map(WmsOutboundDeliveryProductSku::getSendNum)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
            }
            product.setDirectDeliveryNum(factoryDirectDeliveryNum);
            product.setNonDirectDeliveryNum(product.getSendNum().subtract(factoryDirectDeliveryNum));
            product.setSkuInfoVos(skuPdInfos);
        });
        // 复用装配阶段已加载的产品实体行，溯源阶段不再重复查询
        return outboundSourceTraceService.fillSourceTrace(deliveryBase, pdList,
                assembly == null ? null : assembly.getProductRows());
    }

    /**
     * 出库单提交审核
     *
     * @param billId 出库单 ID
     * @param editVo 实体
     * @return 编辑结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsOutboundDeliveryBase.class, ids = "#billId", statusColumn = "bill_status")
    public BaseResult<Object> submit(Long billId, WmsOutboundDeliveryEditVo editVo) {
        log.info("outbound submit...,params：{}", editVo);
        WmsOutboundDeliveryBase outboundDeliveryBase = this.outboundDeliveryBaseMapper.queryById(billId);
        if (Objects.isNull(outboundDeliveryBase)) {
            throw new ServiceException(WmsErrorCode.E44373);
        }
        outboundDeliveryLockService.acquire(outboundDeliveryBase.getTenantId(),
                outboundDeliveryBase.getOrgId(), billId);
        // 锁内重读状态，防止拿锁前的旧数据覆盖并发审批或完成结果。
        outboundDeliveryBase = this.outboundDeliveryBaseMapper.queryById(billId);
        if (Objects.isNull(outboundDeliveryBase)) {
            throw new ServiceException(WmsErrorCode.E44373);
        }
        if (invoiceOutboundApprovalService().isProcessing(billId)) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        if (Objects.equals(outboundDeliveryBase.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_DOCUMENTS_CANNOT_BE_SUBMITTED);
        }
        if (Objects.equals(outboundDeliveryBase.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.DOCUMENTS_IN_EXECUTION_CANNOT_BE_SUBMITTED_AGAIN);
        }
        // 拣配来源的出库通知在提交时反查拣配分配仓库，命中活动盘点保护则拦截（E44495）；
        // 非拣配来源（直发等）不经过 WMS 分配，无需盘点校验
        wmsInvoiceAllocationSupport.checkOutboundSourceStocktakeGuard(outboundDeliveryBase);
        WmsOutboundDeliveryBase deliveryBase = editVo.getOutboundDeliveryBase();
        if ((Objects.equals(outboundDeliveryBase.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                || Objects.equals(outboundDeliveryBase.getSourceBillType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()))
                && CharSequenceUtil.isBlank(outboundDeliveryBase.getCustomerName())) {
            throw new ServiceException(WmsErrorCode.E44368);
        }
        RecordTimeUtil.task("outbound submit task..");
        RecordTimeUtil.start("outbound update base");
        deliveryBase.setApprovalStatus(PcsFlowStateEnum.PENDING.getCode());
        deliveryBase.setSubmitDate(new Date());
        BaseResult<Object> updateOutboundDelivery = updateOutboundDeliveryAfterLock(billId, editVo);
        if (!updateOutboundDelivery.isSuccess()) {
            return updateOutboundDelivery;
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("outbound prepare products");
        prepareOutboundDeliveryForSubmit(outboundDeliveryBase);
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        processOperation.createProcess(getPcsSubmitParam(outboundDeliveryBase, billId, deliveryBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvedAfter)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectAfter)
                .setStateColumn(WmsOutboundDeliveryBase::getApprovalStatus)
                .start();
        return BaseResult.ofSuccess(true);
    }

    /**
     * 准备出库单提交数据。提交阶段只校验产品和 SKU 数量，不计算或覆盖库存成本。
     *
     * @param outboundDeliveryBase 出库单
     */
    private void prepareOutboundDeliveryForSubmit(WmsOutboundDeliveryBase outboundDeliveryBase) {
        List<WmsOutboundDeliveryProduct> products =
                wmsOutboundDeliveryProductService.listByBillId(outboundDeliveryBase.getBillId());
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.E44386);
        }
        Map<Long, WmsOutboundDeliveryProduct> productMap = products.stream()
                .collect(Collectors.toMap(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId,
                        Function.identity(), (left, right) -> left));
        List<WmsOutboundDeliveryProductSku> productSkuList =
                wmsOutboundDeliveryProductSkuService.selectSkuByProductIds(Lists.newArrayList(productMap.keySet()));
        if (CollUtil.isEmpty(productSkuList)) {
            throw new ServiceException(WmsErrorCode.E44371);
        }
        Map<Long, List<WmsOutboundDeliveryProductSku>> skuByProduct = productSkuList.stream()
                .collect(Collectors.groupingBy(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductId));
        for (WmsOutboundDeliveryProduct product : products) {
            List<WmsOutboundDeliveryProductSku> skus =
                    skuByProduct.getOrDefault(product.getOutboundDeliveryProductId(), List.of());
            BigDecimal productQuantity = product.getSendNum();
            BigDecimal skuQuantity = skus.stream()
                    .map(WmsOutboundDeliveryProductSku::getSendNum)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            // 按原条件顺序拆分校验分支，保持短路判定等价并补充产品行定位信息
            if (productQuantity == null || productQuantity.signum() <= 0) {
                throw new ServiceException(WmsErrorCode.E44362, product.getOutboundDeliveryProductId());
            } else if (skus.isEmpty()) {
                throw new ServiceException(WmsErrorCode.WMS_BATCH_DETAIL_MISSING,
                        outboundDeliveryBase.getBillCode(), product.getOutboundDeliveryProductId());
            } else if (skuQuantity.compareTo(productQuantity) != 0) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_QUANTITY_MISMATCH,
                        outboundDeliveryBase.getBillCode(), product.getOutboundDeliveryProductId(),
                        productQuantity, skuQuantity);
            } else if (skus.stream().anyMatch(this::invalidOutboundSkuQuantity)) {
                // SKU 行数量非法：按原 anyMatch 短路顺序取首个非法 SKU，保留行定位
                for (WmsOutboundDeliveryProductSku sku : skus) {
                    if (invalidOutboundSkuQuantity(sku)) {
                        throw new ServiceException(WmsErrorCode.WMS_LINE_QUANTITY_MISMATCH,
                                outboundDeliveryBase.getBillCode(), sku.getSkuPdCode(),
                                sku.getSendNum(), sku.getGiveawayOutboundCount());
                    }
                }
            }
        }
    }

    private boolean invalidOutboundSkuQuantity(WmsOutboundDeliveryProductSku sku) {
        BigDecimal sendNum = sku.getSendNum();
        BigDecimal giveawayNum = Objects.requireNonNullElse(sku.getGiveawayOutboundCount(), BigDecimal.ZERO);
        return sendNum == null || sendNum.signum() <= 0 || giveawayNum.signum() < 0
                || giveawayNum.compareTo(sendNum) > 0;
    }

    /**
     * 更新出运计划单出运状态
     *
     * @param outboundDeliveryBase 出库单信息
     */
    public void updateShipmentStatus(WmsOutboundDeliveryBase outboundDeliveryBase) {
        // 工厂直发不更新出运计划单的出运状态
        if (Boolean.TRUE.equals(outboundDeliveryBase.getIsFactoryDirect())) {
            // 校验是否生成了拣配包装单
            List<WmsOrderTrace> wmsOrderTraceList = orderTraceService.queryTrace(
                    WmsOrderTraceDirectionEnum.BACKWARD.getValue(),
                    CollUtil.newArrayList(BizSourceBillTypeEnum.PACKING_SHEET.getValue()),
                    outboundDeliveryBase.getSourceBillId()).stream().toList();
            if (CollUtil.isNotEmpty(wmsOrderTraceList)) {
                // 混合出运计划(直发+拣配)的直发出库只是部分出库：不能按整单已出运回写，
                // 否则出运计划会被置为已出运且全量回写出库数量；此处只做部分出运传播，
                // 拣配链出库完成后再走全量回写
                if (Objects.equals(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), outboundDeliveryBase.getSourceBillType())) {
                    invoiceService.updatePartialShipmentStatus(outboundDeliveryBase.getSourceBillId());
                }
                return;
            }
        }
        Long invoiceOrderId = null;
        if (Objects.equals(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), outboundDeliveryBase.getSourceBillType())) {
            invoiceOrderId = outboundDeliveryBase.getSourceBillId();
        }
        if (Objects.isNull(invoiceOrderId)) {
            invoiceOrderId = getInvoiceOrderId(outboundDeliveryBase.getBillId());
        }
        // 更新出运状态 生产退货或者采购退货没有出运计划单 因此不需用更新出运状态
        if (Objects.nonNull(invoiceOrderId)) {
            invoiceService.updateShipmentStatus(invoiceOrderId, outboundDeliveryBase.getBillId());
        }
    }

    /**
     * 通过订单朔源 查询出运计划单id
     *
     * @param outBoundId 出库单id
     * @return orderId 出运计划单id
     */
    private Long getInvoiceOrderId(Long outBoundId) {
        // 通过订单朔源 查询查询拣配包装单出运计划单id
        List<WmsOrderTrace> wmsOrderTraces = orderTraceService.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                Lists.newArrayList(BizSourceBillTypeEnum.PACKING_SHEET.getValue()), outBoundId);
        if (CollUtil.isEmpty(wmsOrderTraces)) {
            return null;
        }
        // 拣配单的前置订单为发货单
        return wmsOrderTraces.get(0).getPreOrderId();
    }

    /**
     * 出库单审核通过之后逻辑
     *
     * @param billId 出库单 ID
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsOutboundDeliveryBase.class, ids = "#billId", statusColumn = "bill_status")
    public PcsBizEventResult approvedAfter(Long billId) {
        WmsOutboundDeliveryBase outbound = outboundDeliveryBaseMapper.queryById(billId);
        if (outbound == null) {
            return PcsBizEventResult.fail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        if (invoiceOutboundApprovalService().isProcessing(billId)) {
            log.info("销售出库审批回调命中活动 Saga，保持当前处理流程，billId={}", billId);
            return PcsBizEventResult.success();
        }
        // 直发销售出库（出运计划来源）的完成只能由出库 Saga 末步推进：走到这里说明无活动 Saga
        // （未登记或已终态失败），直接完成会绕过 WMS 库存动作形成账实错配，必须拒绝重新提交
        if (Objects.equals(outbound.getSourceBillType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
            log.error("直发销售出库审批回调缺少活动 Saga，拒绝直接完成，billId={}", billId);
            return PcsBizEventResult.fail(WmsErrorCode.DIRECT_OUTBOUND_SAGA_MISSING);
        }
        if (isStandardInvoiceOutbound(outbound)) {
            log.info("普通销售出库单审核通过，登记整单 Saga，billId={}", billId);
            invoiceOutboundApprovalService().registerStandardOutbound(billId);
            return PcsBizEventResult.success();
        }
        completeOtherSourceOutbound(billId, outbound);
        return PcsBizEventResult.success();
    }

    /**
     * 完成本轮尚未接入销售出库 Saga 的其它来源出库单。
     *
     * <p>采购、生产退货等来源属于独立业务流程，本次普通销售增量不改变其完成边界；
     * 对应业务后续按清单分别重写为 Saga。</p>
     *
     * @param billId 出库单 ID
     * @param initial 首次读取的出库单
     */
    private void completeOtherSourceOutbound(Long billId, WmsOutboundDeliveryBase initial) {
        outboundDeliveryLockService.acquire(initial.getTenantId(), initial.getOrgId(), billId);
        WmsOutboundDeliveryBase current = outboundDeliveryBaseMapper.queryById(billId);
        if (current == null) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        if (Objects.equals(current.getBillStatus(), WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())
                && Objects.equals(current.getApprovalStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            log.info("其它来源出库审批回调幂等跳过，billId={}，sourceBillType={}",
                    billId, current.getSourceBillType());
            return;
        }
        int rows = outboundDeliveryBaseMapper.updateStateIfCurrent(billId, current.getBillStatus(),
                current.getApprovalStatus(), WmsOutboundStatusEnum.ALL_OUTBOUND.getValue(),
                PcsFlowStateEnum.AGREED.getCode(), new Date());
        if (rows != 1) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        WmsOutboundDeliveryBase completed = outboundDeliveryBaseMapper.queryById(billId);
        if (completed == null) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        if (isSupplyReturnOutbound(completed)) {
            bizSupplyReturnCallbackService.updateOutboundStatus(completed.getSourceBillId());
        }
        updateShipmentStatus(completed);
        bizEcommerceOrderStatusRefreshService.refreshByOutbound(completed);
        outboundToSettlement(billId, completed, saleFollowerId(billId));
        generateOutputInvoiceIfEnabled(completed);
        SagaTransactionSupport.afterCommit(() -> doMessageSend(completed));
    }

    /**
     * 出库单完成后按系统参数生成销项发票（仅内销/出口订单出库；参数关闭或其它订单类型不生成）。
     *
     * @param completed 已完成的出库单
     */
    private void generateOutputInvoiceIfEnabled(WmsOutboundDeliveryBase completed) {
        Integer orderType = completed.getOrderType();
        SysParamKeyEnum paramKey;
        if (orderType.equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            paramKey = SysParamKeyEnum.DOMESTIC_OUTBOUND_SHEET_COMPLETED;
        } else if (orderType.equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            paramKey = SysParamKeyEnum.EXPORT_OUTBOUND_SHEET_COMPLETED;
        } else {
            return;
        }
        SysParamSetting autoStartParamSetting = sysParamSettingMapper.getByParamKeyAndOrgId(
                paramKey.getParamKey(), completed.getOrgId());
        if (ObjectUtil.isNotNull(autoStartParamSetting) && Boolean.TRUE.equals(Boolean.valueOf(autoStartParamSetting.getParamValue()))) {
            // 生成销项发票（失败抛异常，完成事务整体回滚）
            fmsOutputInvoiceService.generateOutputInvoiceFromSystemSetting(completed.getOrderId(), completed.getOrderType(),
                    completed.getOrderId(), BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(),
                    completed.getBillCode(), completed.getCreateName());
        }
    }

    private void doMessageSend(WmsOutboundDeliveryBase outboundDeliveryBase) {
        //条件1： 出库类型为出口订单出库或者内销订单出库
        SecurityUserInfo user = SecurityUtil.getUser();
        if (outboundDeliveryBase.getOrderType().equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())
                || outboundDeliveryBase.getOrderType().equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {

            BizOrderTransPlanCard transPlanCard = getTransPlan(outboundDeliveryBase);
            if (Objects.nonNull(transPlanCard) && CollUtil.isNotEmpty(transPlanCard.getTransPlans())) {
                // 获取出库单对应的销售订单信息（产品信息获取）
                Map<Long, Map<Long, String>> outBoundSaleInfos = wmsOutboundDeliveryProductService.getOutBoundSaleInfos(outboundDeliveryBase.getBillId());

                List<BizOrderTransPlan> transPlans = transPlanCard.getTransPlans();
                // 动态获取来源订单类型，修复跳转BUG
                Integer sourceType = outboundDeliveryBase.getOrderType();

                for (BizOrderTransPlan transPlan : transPlans) {
                    String trackingNumber = transPlan.getTrackingNumber();
                    //条件2： 运输方案-承运商信息-运输单号不为空
                    if (CharSequenceUtil.isNotBlank(trackingNumber)) {
                        // 遍历制单人
                        for (Map.Entry<Long, Map<Long, String>> userEntry : outBoundSaleInfos.entrySet()) {
                            Long saleCreatedUserId = userEntry.getKey();                // 制单人ID
                            List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
                            List<String> saleCodeList = Lists.newArrayList();
                            Map<Long, String> orderMap = userEntry.getValue(); // 该用户的所有销售订单（去重）
                            // 遍历该制单人的销售订单
                            for (Map.Entry<Long, String> orderEntry : orderMap.entrySet()) {
                                Long saleId = orderEntry.getKey();
                                String saleCode = orderEntry.getValue();
                                saleCodeList.add(saleCode);
                                messageJumpParamVos.add(new MessageJumpParamVo(saleId, sourceType, saleCode, saleCreatedUserId));
                            }
                            Object[] contentParams = {CharSequenceUtil.join(StrPool.COMMA, saleCodeList), transPlan.getCarrierName(), trackingNumber};
                            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(saleCreatedUserId), user.getTenantId(), user.getOrgId());
                            pushParam.setBodyParam(new MessageBodyParam(contentParams));
                            pushParam.setMessageJumpParamVos(messageJumpParamVos);
                            MessagePushUtil.asyncPushMessage(MessageKeyEnum.TRANSPORT_TRACKING_NUMBER_MSG, pushParam);
                        }
                    }
                }
            }
        }
    }

    /**
     * 出库单审核驳回之后逻辑
     *
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsOutboundDeliveryBase.class, ids = "#billId", statusColumn = "bill_status")
    public PcsBizEventResult rejectAfter(Long billId) {
        log.info("出库单审核驳回 rejectAfter {}", billId);
        WmsOutboundDeliveryBase outboundDeliveryBase = this.baseMapper.queryById(billId);
        if (Objects.isNull(outboundDeliveryBase)) {
            log.error("出库单审核驳回 rejectAfter billId = {}", billId);
            return PcsBizEventResult.fail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        outboundDeliveryLockService.acquire(outboundDeliveryBase.getTenantId(),
                outboundDeliveryBase.getOrgId(), billId);
        outboundDeliveryBase = this.baseMapper.queryById(billId);
        if (Objects.isNull(outboundDeliveryBase)) {
            return PcsBizEventResult.fail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        if (invoiceOutboundApprovalService().isProcessing(billId)) {
            return PcsBizEventResult.fail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        // 更新出库单状态 为未出库
        int rows = outboundDeliveryBaseMapper.updateStateIfCurrent(billId, outboundDeliveryBase.getBillStatus(),
                outboundDeliveryBase.getApprovalStatus(), WmsOutboundStatusEnum.UN_OUTBOUND.getValue(),
                PcsFlowStateEnum.REJECTED.getCode(), null);
        if (rows != 1) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        return PcsBizEventResult.success();
    }

    /**
     * 在出库处理最后一个ERP本地事务中完成普通销售出库。
     * 只有单据状态仍与执行前一致时，才更新完成状态、刷新相关单据并办理物流结算；任一步失败时全部回滚，重试只执行本地完成步骤。
     *
     * @param context 任务登记时保存的销售出库请求及业务信息
     * @return 本张出库单数量回写明细；使用旧规则或已完成无需重复处理时返回null
     */
    public List<InvoiceOutboundQuantityLine> completeInvoiceOutboundSaga(InvoiceOutboundSagaContext context) {
        // 1. 校验上下文并在稳定单据键上串行化完成处理。
        if (context == null || context.getOutboundBillId() == null) {
            log.warn("普通销售出库 Saga 完成上下文缺失，context={}, outboundBillId={}",
                    context, context == null ? null : context.getOutboundBillId());
            throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        WmsOutboundDeliveryBase initial = outboundDeliveryBaseMapper.queryById(context.getOutboundBillId());
        if (initial == null) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        outboundDeliveryLockService.acquire(initial.getTenantId(), initial.getOrgId(), initial.getBillId());
        WmsOutboundDeliveryBase current = outboundDeliveryBaseMapper.queryById(context.getOutboundBillId());
        if (current == null) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        // 2. 终态幂等返回，否则严格按登记时状态执行 CAS。
        if (isInvoiceOutboundCompleted(current, context)) {
            log.info("普通销售出库 Saga 完成步骤幂等跳过，billId={}", current.getBillId());
            return null;
        }
        // 审批状态旧值必须取锁内重读的行值：审批通过只推进流程引擎侧状态，业务表
        // approval_status 在本 CAS 前仍停在提交时的审批中(0)；若误用稳定值(已同意)作旧值，
        // WHERE 恒不命中、完成步骤无限重试（与退货出库 advanceOutboundStatus 同口径）。
        int rows = outboundDeliveryBaseMapper.updateStateIfCurrent(context.getOutboundBillId(),
                context.getExpectedBillStatus(), current.getApprovalStatus(),
                WmsOutboundStatusEnum.ALL_OUTBOUND.getValue(), context.getStableApprovalStatus(), new Date());
        if (rows != 1) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        WmsOutboundDeliveryBase completed = outboundDeliveryBaseMapper.queryById(context.getOutboundBillId());
        if (completed == null) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        // 3. 已补记直发数量的旧混合出运也按每张出库单分别累计，不能再按整单处理而重复累计原直发数量。
        List<InvoiceOutboundQuantityLine> quantities = null;
        if (Boolean.TRUE.equals(context.getPerOutboundQuantity()) || quantityRecords.usePerOutbound(context)) {
            quantities = outboundQuantities.complete(context);
            List<InvoiceOutboundQuantityLine> allQuantities = quantityRecords.completedLines(context);
            allQuantities.addAll(quantities);
            invoiceService.refreshOutboundProgress(context.getRootInvoiceId(), allQuantities);
        } else {
            updateShipmentStatus(completed);
        }
        bizEcommerceOrderStatusRefreshService.refreshByOutbound(completed);
        outboundToSettlement(completed.getBillId(), completed, saleFollowerId(completed.getBillId()));
        generateOutputInvoiceIfEnabled(completed);
        SagaTransactionSupport.afterCommit(() -> doMessageSend(completed));
        log.info("普通销售出库 Saga 完成步骤已提交，billId={}，approvalStatus={}",
                completed.getBillId(), completed.getApprovalStatus());
        return quantities;
    }

    /**
     * 判断普通销售出库单是否已到达固化目标状态。
     */
    private boolean isInvoiceOutboundCompleted(WmsOutboundDeliveryBase outbound,
                                               InvoiceOutboundSagaContext context) {
        return Objects.equals(outbound.getBillStatus(), WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())
                && Objects.equals(outbound.getApprovalStatus(), context.getStableApprovalStatus());
    }

    /**
     * 按整单产品确定物流结算跟单员。
     */
    private Long saleFollowerId(Long billId) {
        List<WmsOutboundDeliveryProduct> products = wmsOutboundDeliveryProductService.listByBillId(billId);
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.E44378);
        }
        if (products.stream().map(WmsOutboundDeliveryProduct::getSaleOrderId).distinct().count() != 1) {
            return null;
        }
        WmsOutboundDeliveryProduct product = products.get(0);
        return followerOrderService.getSaleFollowerId(product.getSaleOrderId(), product.getSaleOrderType(),
                BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
    }

    /**
     * 出库单取消提交(只能单个取消)
     *
     * @param billId 出库单id
     * @return 取消提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsOutboundDeliveryBase.class, ids = "#billId", statusColumn = "bill_status")
    public BaseResult<Object> cancelSubmit(Long billId) {
        log.info("出库单取消提交开始，billId={}", billId);
        // 1. 查询并锁定单据，校验 Saga 处理中与已出库状态均不允许取消
        WmsOutboundDeliveryBase outboundDeliveryBase = this.outboundDeliveryBaseMapper.queryById(billId);
        if (Objects.isNull(outboundDeliveryBase)) {
            return BaseResult.ofFail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        outboundDeliveryLockService.acquire(outboundDeliveryBase.getTenantId(),
                outboundDeliveryBase.getOrgId(), billId);
        outboundDeliveryBase = this.outboundDeliveryBaseMapper.queryById(billId);
        if (Objects.isNull(outboundDeliveryBase)) {
            return BaseResult.ofFail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        if (invoiceOutboundApprovalService().isProcessing(billId)) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        // 已出库（含无审批流单据）禁止取消提交：库存已扣减且本链路无冲销，复位会造成二次出库
        if (!Objects.equals(outboundDeliveryBase.getBillStatus(), WmsOutboundStatusEnum.UN_OUTBOUND.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }
        // 2. 先收口审批流程：无流程单据取消失败时直接返回，此时尚未做任何状态变更，
        // 避免“返回失败但审批状态已回退”的半提交；后续状态更新失败则随事务整体回滚
        BaseResult<Object> cancelResult = processOperation.cancel(billId);
        if (!cancelResult.isSuccess()) {
            return cancelResult;
        }
        // 3. 回退单据审批状态并刷新关联电商订单状态
        int rows = outboundDeliveryBaseMapper.updateStateIfCurrent(billId, outboundDeliveryBase.getBillStatus(),
                outboundDeliveryBase.getApprovalStatus(), WmsOutboundStatusEnum.UN_OUTBOUND.getValue(),
                PcsFlowStateEnum.NONE_COMMIT.getCode(), null);
        if (rows != 1) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        WmsOutboundDeliveryBase canceled = outboundDeliveryBaseMapper.queryById(billId);
        bizEcommerceOrderStatusRefreshService.refreshByOutbound(canceled);
        log.info("出库单取消提交完成，billId={}", billId);
        return cancelResult;
    }

    /**
     * 获取普通销售出库审批编排服务。
     *
     * <p>延迟获取用于打断“出库基础服务 → 审批编排 → 报文构造 → 出库基础服务”的
     * Bean 创建环，不改变运行期的直接业务调用。</p>
     *
     * @return 普通销售出库审批编排服务
     */
    private InvoiceOutboundApprovalService invoiceOutboundApprovalService() {
        return invoiceOutboundApprovalServiceProvider.getObject();
    }

    /**
     * 判断是否为本轮接入整单 Saga 的普通销售出库。
     */
    private boolean isStandardInvoiceOutbound(WmsOutboundDeliveryBase outbound) {
        return Objects.equals(outbound.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue());
    }

    /**
     * 判断是否为采购或生产退货出库。
     */
    private boolean isSupplyReturnOutbound(WmsOutboundDeliveryBase outbound) {
        return Objects.equals(outbound.getSourceBillType(), BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue())
                || Objects.equals(outbound.getSourceBillType(),
                BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue());
    }

    /**
     * 出库单自动生成物流结算单
     *
     * @param billId 出库单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> outboundToSettlementByTest(Long billId) {
        WmsOutboundDeliveryBase deliveryBase = getById(billId);
        if (Objects.isNull(deliveryBase)) {
            return BaseResult.ofFail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        List<WmsOutboundDeliveryProduct> products = wmsOutboundDeliveryProductService.listByBillId(billId);
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.E44378);
        }
        Long saleFollowerId = null;
        if (products.stream().map(WmsOutboundDeliveryProduct::getSaleOrderId).distinct().toList().size() == 1) {
            saleFollowerId = followerOrderService.getSaleFollowerId(products.get(0).getSaleOrderId(),
                    products.get(0).getSaleOrderType(), BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
        }
        outboundToSettlement(billId, deliveryBase, saleFollowerId);
        return BaseResult.ofSuccess(deliveryBase);
    }

    /**
     * 出库单自动生成物流结算单
     *
     * @param billId         出库单ID
     * @param saleFollowerId 销售跟单员ID
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsOutboundDeliveryBase.class, ids = "#billId", statusColumn = "bill_status")
    public void outboundToSettlement(Long billId, WmsOutboundDeliveryBase outboundDeliveryBase, Long saleFollowerId) {
        log.info("[出库单生成物流结算单] billId = {}, outboundDeliveryBase = {}", billId, JSON.toJSONString(outboundDeliveryBase));
        // 出库单
        if (Objects.isNull(outboundDeliveryBase)) {
            log.info("[出库单自动生成物流结算单] - 出库单 is null.");
            return;
        }
        // 运输方案
        BizOrderTransPlanCard transPlanCard = getTransPlan(outboundDeliveryBase);
        if (Objects.isNull(transPlanCard)) {
            // 没有运输方案
            log.info("[出库单自动生成物流结算单] - 运输方案 is empty.");
            return;
        }
        // 获取出库单的销售订单ID
        WmsOrderTrace orderTrace = orderTraceService.getSaleOrderWithValidation(billId);
        // 销售订单 采购退货单/ 单据编号、制单人、制单人名称
        Object[] saleInfo = getSaleCodeAndCreateBy(orderTrace);
        List<BizOrderTransPlan> transPlanList = transPlanCard.getTransPlans();
        List<WmsSettlementDetailVo> detailVoList = createSettlement(outboundDeliveryBase, transPlanList, saleInfo, saleFollowerId);
        wmsSettlementBaseService.insert(detailVoList);
    }

    /**
     * 生成物流结算单
     *
     * @param outboundDeliveryBase 出库单
     * @param transPlanList        运输方案
     * @param saleInfo             销售订单信息[单据编号、制单人、制单人名称]
     * @param saleFollowerId       销售跟单员ID
     * @return 物流结算单
     */
    private List<WmsSettlementDetailVo> createSettlement(WmsOutboundDeliveryBase outboundDeliveryBase,
                                                         List<BizOrderTransPlan> transPlanList,
                                                         Object[] saleInfo, Long saleFollowerId) {
        // 过滤掉结算类型为厂家结算和客户结算的运输方案 (不生成物流结算单)
        transPlanList = transPlanList.stream().filter(v -> !AuxiliaryConstantsEnum.SETTLEMENT_METHOD_MANUFACTURER.getCnName().equals(v.getSettlementMethodName())
                && !AuxiliaryConstantsEnum.SETTLEMENT_METHOD_CUSTOMER.getCnName().equals(v.getSettlementMethodName())).toList();
        if (CollUtil.isEmpty(transPlanList)) {
            return new ArrayList<>();
        }


        // 对运输方案按照'承运商+结算类型+币别'进行分组
        Map<String, List<BizOrderTransPlan>> transPlanMap = transPlanList.stream().collect(Collectors.groupingBy(tp ->
                CollUtil.toList(tp.getCarrierId(), tp.getSettlementMethodId(), tp.getCurrencyId())
                        .stream()
                        .map(String::valueOf)
                        .collect(Collectors.joining("_"))
        ));

        List<WmsSettlementDetailVo> detailVoList = new ArrayList<>();
        WmsSettlementBase base = new WmsSettlementBase();
        List<WmsSettlementRelateOrders> relateOrders = new ArrayList<>();
        for (List<BizOrderTransPlan> transPlans : transPlanMap.values()) {
            BizOrderTransPlan fTp = transPlans.get(0);

            base.setCurrencyId(fTp.getCurrencyId());
            base.setPlanId(fTp.getId());
            base.setCurrencyName(fTp.getCurrencyName());
            base.setSourceBillType(getOutboundBillType(outboundDeliveryBase).getValue());
            base.setSourceBillId(outboundDeliveryBase.getBillId());
            base.setSourceBillCode(outboundDeliveryBase.getBillCode());
            base.setIsFactoryDirect(outboundDeliveryBase.getIsFactoryDirect());
            base.setCarrierId(fTp.getCarrierId());
            base.setCarrierName(fTp.getCarrierName());
            base.setApplySource(NumberConstants.TWO);
            base.setSourceCreateBy(outboundDeliveryBase.getPreparedBy());
            base.setSourceCreateName(outboundDeliveryBase.getPreparedName());
            base.setSettlementMethodId(fTp.getSettlementMethodId());
            base.setSettlementMethodName(fTp.getSettlementMethodName());
            base.setTrackingNumber(fTp.getTrackingNumber());
            base.setContactPerson(fTp.getContactPerson());
            base.setContactNumber(fTp.getContactNumber());
            base.setFollowerId(saleFollowerId);
            for (BizOrderTransPlan tp : transPlans) {
                WmsSettlementRelateOrders r = new WmsSettlementRelateOrders();
                r.setOrderId(outboundDeliveryBase.getOrderId());
                r.setOrderType(outboundDeliveryBase.getOrderType());
                if (Objects.equals(outboundDeliveryBase.getOrderType(),
                        BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
                        || Objects.equals(outboundDeliveryBase.getOrderType(),
                        BizSourceBillTypeEnum.EXPORT_ORDER.getValue())
                        || Objects.equals(outboundDeliveryBase.getOrderType(),
                        BizSourceBillTypeEnum.ONLINE_ORDER.getValue())
                        || Objects.equals(outboundDeliveryBase.getOrderType(),
                        BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue())
                        || Objects.equals(outboundDeliveryBase.getOrderType(),
                        BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())
                ) {
                    r.setOrderCode((String) saleInfo[0]);
                } else if (Objects.equals(outboundDeliveryBase.getOrderType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
                    BizAfterSalesOrder afterSalesOrder = bizAfterSalesOrderService.getById(outboundDeliveryBase.getOrderId());
                    if (!Objects.isNull(afterSalesOrder)) {
                        r.setOrderCode(afterSalesOrder.getSourceBillCode());
                        r.setOrderType(afterSalesOrder.getSourceBillType());
                        r.setOrderId(afterSalesOrder.getSourceBillId());
                    }
                } else {
                    r.setOrderCode(outboundDeliveryBase.getSourceBillCode());
                }
                r.setSaleCreateBy((Long) saleInfo[1]);
                r.setSaleCreateName((String) saleInfo[2]);
                r.setCostTypeId(tp.getCostTypeId());
                r.setCostTypeName(tp.getCostTypeName());
                r.setAmount(tp.getCostAmount());
                r.setRemark(tp.getRemark());
                relateOrders.add(r);
            }

            WmsSettlementDetailVo detailVo = new WmsSettlementDetailVo();
            detailVo.setBase(base);
            detailVo.setRelateOrders(relateOrders);
            detailVoList.add(detailVo);

            base = new WmsSettlementBase();
            relateOrders = new ArrayList<>();
        }
        return detailVoList;
    }

    /**
     * 获取销售订单单据编号、制单人、制单人名称
     *
     * @return [单据编号、制单人、制单人名称]
     */
    private Object[] getSaleCodeAndCreateBy(WmsOrderTrace orderTrace) {
        String saleCode = "";
        Long saleCreateBy = 0L;
        String saleCreateName = "";
        Long orderId = orderTrace.getOrderId();
        if (Objects.equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), orderTrace.getOrderType())) {
            // 内销订单
            BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(orderId);
            saleCode = domesticOrderBase.getOrderCode();
            saleCreateBy = domesticOrderBase.getPreparedBy();
            saleCreateName = domesticOrderBase.getPreparedName();
        }
        if (Objects.equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), orderTrace.getOrderType())) {
            // 出口订单
            BizExportOrderBase exportOrderBase = exportOrderBaseService.checkAndGetOrder(orderId);
            saleCode = exportOrderBase.getCode();
            saleCreateBy = exportOrderBase.getCreateBy();
            saleCreateName = exportOrderBase.getCreateName();
        }
        if (Objects.equals(BizSourceBillTypeEnum.ONLINE_ORDER.getValue(), orderTrace.getOrderType())
                || Objects.equals(BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue(), orderTrace.getOrderType())) {
            // 电商订单
            BizEcommerceOrderBase ecommerceOrderBase = bizEcommerceOrderBaseMapper.selectById(orderId);
            if (Objects.isNull(ecommerceOrderBase)) {
                throw new ServiceException(WmsErrorCode.E44382, orderId);
            }
            saleCode = ecommerceOrderBase.getOrderCode();
            saleCreateBy = ecommerceOrderBase.getPreparedBy();
            saleCreateName = ecommerceOrderBase.getPreparedName();
        }
        if (Objects.equals(BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue(), orderTrace.getOrderType())) {
            // 赠品订单
            BizGiveawayOrderBase giveawayOrderBase = giveawayOrderBaseService.getById(orderId);
            if (giveawayOrderBase == null) {
                throw new ServiceException(WmsErrorCode.E44382, orderId);
            }
            saleCode = giveawayOrderBase.getOrderCode();
            saleCreateBy = giveawayOrderBase.getCreateBy();
            saleCreateName = giveawayOrderBase.getCreateName();
        }
        if (Objects.equals(BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue(), orderTrace.getOrderType())
                || Objects.equals(BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue(), orderTrace.getOrderType())) {
            BizSupplyReturn returnOrder = bizSupplyReturnService.getById(orderId);
            if (returnOrder == null) {
                throw new ServiceException(WmsErrorCode.E44383, orderId);
            }
            saleCode = returnOrder.getBillCode();
            saleCreateBy = returnOrder.getCreateBy();
            saleCreateName = returnOrder.getCreateName();
        }

        return new Object[]{saleCode, saleCreateBy, saleCreateName};
    }

    public BaseResult<Page<SysUserListVo>> funnelPrepared(WmsOutboundDeliverySearchVo deliverySearchVo) {
        setQueryParam(deliverySearchVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        Page<SysUserListVo> data = baseMapper.funnelPrepared(deliverySearchVo, new Page<>(deliverySearchVo.getPageNum(), deliverySearchVo.getPageSize()));
        data.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<SysUserListVo>> funnelCreators(WmsOutboundDeliverySearchVo deliverySearchVo) {
        setQueryParam(deliverySearchVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        Page<SysUserListVo> data = baseMapper.funnelCreators(deliverySearchVo,
                new Page<>(deliverySearchVo.getPageNum(), deliverySearchVo.getPageSize()));
        data.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<SysUserListVo>> getSaleCreators(WmsOutboundDeliverySearchVo deliverySearchVo) {
        setQueryParam(deliverySearchVo);
        Page<SysUserListVo> saleCreators = baseMapper.getSaleCreators(deliverySearchVo,
                new Page<>(deliverySearchVo.getPageNum(), deliverySearchVo.getPageSize()));
        if (CollUtil.isNotEmpty(saleCreators.getRecords())) {
            // 找到"空"元素并交换到首位
            for (int i = 0; i < saleCreators.getRecords().size(); i++) {
                if (CommonConstants.EMPTY_NAME.equals(saleCreators.getRecords().get(i).getRealName())) {
                    Collections.swap(saleCreators.getRecords(), 0, i);
                    break;
                }
            }
        }
        return BaseResult.ofSuccess(saleCreators);
    }

    public void updateOutboundDeliveryDocumentStatus(List<Long> sourceOrderIds, Integer orderStatus) {
        if (CollUtil.isNotEmpty(sourceOrderIds)) {
            List<WmsOutboundDeliveryBase> deliveryBases = baseMapper.selectList(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                    .in(WmsOutboundDeliveryBase::getSourceBillId, sourceOrderIds));
            if (CollUtil.isNotEmpty(deliveryBases)) {
                List<Long> ids = deliveryBases.stream().map(WmsOutboundDeliveryBase::getBillId).toList();
                update(new LambdaUpdateWrapper<WmsOutboundDeliveryBase>()
                        .set(WmsOutboundDeliveryBase::getDocumentStatus, orderStatus)
                        .in(WmsOutboundDeliveryBase::getBillId, ids));
            }
        }
    }

    /**
     * 获取提交参数
     *
     * @param outboundDeliveryBase 出库单
     * @param billId               出库单ID
     * @param deliveryBase         出库单
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(WmsOutboundDeliveryBase outboundDeliveryBase, Long billId, WmsOutboundDeliveryBase deliveryBase) {
        BizSourceBillTypeEnum outboundBillType = getOutboundBillType(outboundDeliveryBase);
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(outboundDeliveryBase.getInstanceId());
        p.setFormId(billId);
        p.setFormCode(outboundDeliveryBase.getBillCode());
        p.setPreparedBy(deliveryBase.getPreparedBy());
        p.setPreparedName(deliveryBase.getPreparedName());
        p.setBillDate(deliveryBase.getBillDate());
        p.setBillType(outboundBillType.getValue());
        p.setBizFormData(deliveryBase);
        return p;
    }

    /**
     * 判断当前出库单的业务类型
     *
     * @param outboundDeliveryBase 出库单
     * @return 单据类型
     */
    private BizSourceBillTypeEnum getOutboundBillType(WmsOutboundDeliveryBase outboundDeliveryBase) {
        if (Objects.equals(outboundDeliveryBase.getSourceBillType(), BizSourceBillTypeEnum.ONLINE_ORDER.getValue())
                || Objects.equals(outboundDeliveryBase.getSourceBillType(), BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue())) {
            return BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET;
        }
        return BizSourceBillTypeEnum.OUTBOUND_SHEET;
    }

    /**
     * 查询采购退货单对应的出库单
     *
     * @param supplyReturnIds 采购退货单ID集合
     * @return #{@link WmsOutboundDeliveryBase}
     */
    public List<WmsOutboundDeliveryBase> getOutboundByPurchaseReturnOrderIds(List<Long> supplyReturnIds) {
        return list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .in(WmsOutboundDeliveryBase::getSourceBillId, supplyReturnIds)
                .eq(WmsOutboundDeliveryBase::getSourceBillType, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue()));
    }

    /**
     * 出运计划单获取对应的已完成出库单
     *
     * @param invoiceIds 出运计划单ID集合
     */
    public List<BizSaleAfterTraceVo.ExcelInfo> getActualReissueNumByInvoiceIds(List<Long> invoiceIds) {
        return baseMapper.getActualReissueNumByInvoiceIds(invoiceIds);
    }

    /**
     * 根据销售订单获取销售订单的已出库数量
     *
     * @param saleId   销售订单id
     * @param saleType 销售订单类型
     * @return 销售订单的已出库数量
     */
    public int quantityAlreadyShipped(Long saleId, Integer saleType) {
        return baseMapper.countQuantityAlreadyShipped(saleId, saleType);
    }

    /**
     * 修改出库展示成本，实际改价及审计由同事务服务处理；赠品数量由上游单据带入，不允许修改。
     *
     * @param editVo 原有出库 SKU 编辑请求
     * @return 保存结果
     */
    public BaseResult<Object> updateSkuUnitPrice(WmsOutboundSkuUnitPriceVo editVo) {
        if (CollUtil.isNotEmpty(editVo.getSupplyInfos())) {
            return BaseResult.ofFail(WmsErrorCode.OUTBOUND_GIVEAWAY_COUNT_UPSTREAM_ONLY);
        }
        if (editVo.getOutboundUnitPrice() != null || editVo.getGiveawayUnitPrice() != null) {
            outboundCostAdjustmentService.updatePrices(editVo);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 计算剩余赠品数量
     *
     * @param saleOrderProductSelectVos 查询源头单据产品参数
     * @param excludeProductSkuIds      排除的出库产品sku主键
     * @return {@link Map }<{@link String }, {@link BigDecimal }>
     */
    public Map<String, BizSaleOrderProductAmountVo> getRemindGiveawayCount(List<BizSaleOrderProductSelectVo> saleOrderProductSelectVos, List<Long> excludeProductSkuIds) {
        Map<String, BizSaleOrderProductAmountVo> remindGiveawayCountMap = new HashMap<>();
        if (CollUtil.isEmpty(saleOrderProductSelectVos)) {
            return remindGiveawayCountMap;
        }
        Map<Integer, List<BizSaleOrderProductSelectVo>> saleOrderProductSelectVoMap = saleOrderProductSelectVos.stream().collect(Collectors.groupingBy(BizSaleOrderProductSelectVo::getOrderType));
        // 获取销售赠品
        Map<String, BizDomesticOrderProduct> domesticOrderProductMap = new HashMap<>();
        if (saleOrderProductSelectVoMap.containsKey(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            List<BizSaleOrderProductSelectVo> domesticOrderProductSelectVos = saleOrderProductSelectVoMap.get(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            List<Long> orderIds = domesticOrderProductSelectVos.stream().map(BizSaleOrderProductSelectVo::getOrderId).distinct().collect(Collectors.toList());
            List<Long> pdIds = domesticOrderProductSelectVos.stream().map(BizSaleOrderProductSelectVo::getPdId).distinct().collect(Collectors.toList());
            List<BizDomesticOrderProduct> domesticOrderProducts = domesticOrderProductService.selectProductByOrderPdId(orderIds, pdIds);
            domesticOrderProductMap = domesticOrderProducts.stream().collect(Collectors.toMap(d -> d.getOrderId() + ":" + d.getPdId(), Function.identity(), (v1, v2) -> v1));
        }
        Map<String, BizExportOrderProduct> exportOrderProductMap = new HashMap<>();
        if (saleOrderProductSelectVoMap.containsKey(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            List<BizSaleOrderProductSelectVo> exportOrderProductSelectVos = saleOrderProductSelectVoMap.get(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
            List<Long> orderIds = exportOrderProductSelectVos.stream().map(BizSaleOrderProductSelectVo::getOrderId).distinct().collect(Collectors.toList());
            List<Long> pdIds = exportOrderProductSelectVos.stream().map(BizSaleOrderProductSelectVo::getPdId).distinct().collect(Collectors.toList());
            List<BizExportOrderProduct> exportOrderProducts = exportOrderProductService.selectProductByOrderPdId(orderIds, pdIds);
            exportOrderProductMap = exportOrderProducts.stream().collect(Collectors.toMap(d -> d.getExportOdId() + ":" + d.getPdId(), Function.identity(), (v1, v2) -> v1));
        }
        // 获取采购赠品
        Map<String, BizPurchaseOrderProduct> returnPurchaseOrderMap = new HashMap<>();
        if (saleOrderProductSelectVoMap.containsKey(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            List<BizSaleOrderProductSelectVo> purchaseReturnOrderProductSelectVos = saleOrderProductSelectVoMap.get(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
            List<Long> orderIds = purchaseReturnOrderProductSelectVos.stream().map(BizSaleOrderProductSelectVo::getOrderId).distinct().collect(Collectors.toList());
            List<Long> pdIds = purchaseReturnOrderProductSelectVos.stream().map(BizSaleOrderProductSelectVo::getPdId).distinct().collect(Collectors.toList());
            List<Long> skuPdIds = purchaseReturnOrderProductSelectVos.stream().map(BizSaleOrderProductSelectVo::getSkuPdId).distinct().collect(Collectors.toList());
            List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseOrderProductService.selectProductByOrderSkuPdId(orderIds, pdIds, skuPdIds);
            returnPurchaseOrderMap = purchaseOrderProducts.stream().collect(Collectors.toMap(d -> d.getPurchaseId() + ":" + d.getPdId() + ":" + d.getSkuPdId(), Function.identity(), (v1, v2) -> v1));
        }
        // 查询该单据的已生成入库的sku信息
        List<Long> orderIds = saleOrderProductSelectVos.stream().map(BizSaleOrderProductSelectVo::getOrderId).distinct().collect(Collectors.toList());
        List<Integer> orderTypes = saleOrderProductSelectVos.stream().map(BizSaleOrderProductSelectVo::getOrderType).distinct().collect(Collectors.toList());
        List<Long> pdIds = saleOrderProductSelectVos.stream().map(BizSaleOrderProductSelectVo::getPdId).distinct().collect(Collectors.toList());
        List<Long> skuPdIds = saleOrderProductSelectVos.stream().map(BizSaleOrderProductSelectVo::getSkuPdId).distinct().collect(Collectors.toList());
        List<WmsOutboundProductMoveVo> allOutboundDeliveryProductSkus = wmsOutboundDeliveryProductSkuService.getProductSkusByOrderId(orderIds, orderTypes, pdIds, skuPdIds, excludeProductSkuIds);
        Map<String, List<WmsOutboundProductMoveVo>> outboundDeliveryProductSkuMap = new HashMap<>();
        if (CollUtil.isNotEmpty(allOutboundDeliveryProductSkus)) {
            outboundDeliveryProductSkuMap = allOutboundDeliveryProductSkus.stream()
                    .collect(Collectors.groupingBy(w -> w.getOrderId() + ":" + w.getPdId() + ":" + w.getSkuPdId()));
        }
        for (BizSaleOrderProductSelectVo saleOrderProductSelectVo : saleOrderProductSelectVos) {
            Long orderId = saleOrderProductSelectVo.getOrderId();
            Integer orderType = saleOrderProductSelectVo.getOrderType();
            Long pdId = saleOrderProductSelectVo.getPdId();
            Long skuPdId = saleOrderProductSelectVo.getSkuPdId();
            BizSaleOrderProductAmountVo bizSaleOrderProductAmountVo = new BizSaleOrderProductAmountVo();
            bizSaleOrderProductAmountVo.setOrderId(orderId);
            bizSaleOrderProductAmountVo.setPdId(pdId);
            bizSaleOrderProductAmountVo.setSkuPdId(skuPdId);
            BigDecimal orderNum = BigDecimal.ZERO;
            BigDecimal giveawayCount = BigDecimal.ZERO;
            String sourceKey = orderId + ":" + pdId;
            if (orderType.equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
                BizDomesticOrderProduct domesticOrderProduct = domesticOrderProductMap.get(sourceKey);
                if (ObjectUtil.isNotNull(domesticOrderProduct)) {
                    orderNum = Objects.isNull(domesticOrderProduct.getCount()) ? BigDecimal.ZERO : domesticOrderProduct.getCount();
                    giveawayCount = Objects.isNull(domesticOrderProduct.getGiveawayCount()) ? BigDecimal.ZERO : domesticOrderProduct.getGiveawayCount();
                } else {
                    orderNum = BigDecimal.ZERO;
                    giveawayCount = BigDecimal.ZERO;
                }

            } else if (orderType.equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
                BizExportOrderProduct exportOrderProduct = exportOrderProductMap.get(sourceKey);
                if (ObjectUtil.isNotNull(exportOrderProduct)) {
                    orderNum = Objects.isNull(exportOrderProduct.getQuantity()) ? BigDecimal.ZERO : exportOrderProduct.getQuantity();
                    giveawayCount = Objects.isNull(exportOrderProduct.getGiveawayCount()) ? BigDecimal.ZERO : exportOrderProduct.getGiveawayCount();
                } else {
                    orderNum = BigDecimal.ZERO;
                    giveawayCount = BigDecimal.ZERO;
                }
            } else if (orderType.equals(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
                sourceKey = orderId + ":" + pdId + ":" + skuPdId;
                BizPurchaseOrderProduct bizPurchaseOrderProduct = returnPurchaseOrderMap.get(sourceKey);
                if (ObjectUtil.isNotNull(bizPurchaseOrderProduct)) {
                    orderNum = Objects.isNull(bizPurchaseOrderProduct.getPurchaseNum()) ? BigDecimal.ZERO : bizPurchaseOrderProduct.getPurchaseNum();
                    giveawayCount = Objects.isNull(bizPurchaseOrderProduct.getGiveawayNum()) ? BigDecimal.ZERO : bizPurchaseOrderProduct.getGiveawayNum();
                } else {
                    orderNum = BigDecimal.ZERO;
                    giveawayCount = BigDecimal.ZERO;
                }
            }
            String key = orderId + ":" + pdId + ":" + skuPdId;
            BigDecimal outOrderNum = BigDecimal.ZERO;
            BigDecimal outGiveawayCount = BigDecimal.ZERO;
            if (outboundDeliveryProductSkuMap.containsKey(key)) {
                List<WmsOutboundProductMoveVo> outboundDeliveryProductSkus = outboundDeliveryProductSkuMap.get(key);
                for (WmsOutboundProductMoveVo deliveryProductSkus : outboundDeliveryProductSkus) {
                    // 发货/赠品数量按 0 兜底：历史快照行存在 NULL 时直接累加会抛 NPE，中断拣配完成等 Saga 步骤
                    outOrderNum = outOrderNum.add(
                            ObjectUtil.defaultIfNull(deliveryProductSkus.getSendNum(), BigDecimal.ZERO));
                    outGiveawayCount = outGiveawayCount.add(
                            ObjectUtil.defaultIfNull(deliveryProductSkus.getGiveawayOutboundCount(), BigDecimal.ZERO));
                }
            }
            bizSaleOrderProductAmountVo.setRemindNum(orderNum.subtract(outOrderNum.subtract(outGiveawayCount)));
            bizSaleOrderProductAmountVo.setRemindGiveawayCount(giveawayCount.subtract(outGiveawayCount));
            remindGiveawayCountMap.put(key, bizSaleOrderProductAmountVo);
        }
        return remindGiveawayCountMap;
    }

    public Map<String, BizSaleOrderProductAmountVo> getSaleProductUnitPriceAndAmount(List<WmsOutboundProductVo> pdList) {
        List<BizSaleOrderProductSelectVo> saleOrderProductSelectVos = pdList.stream().filter(p ->
                        BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(p.getSaleOrderType()) ||
                                BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(p.getSaleOrderType()))
                .map(p -> {
                    BizSaleOrderProductSelectVo saleOrderProductSelectVo = new BizSaleOrderProductSelectVo();
                    saleOrderProductSelectVo.setOrderId(p.getSaleOrderId());
                    saleOrderProductSelectVo.setOrderType(p.getSaleOrderType());
                    saleOrderProductSelectVo.setPdId(p.getPdId());
                    return saleOrderProductSelectVo;
                }).collect(Collectors.toList());
        if (CollUtil.isEmpty(saleOrderProductSelectVos)) {
            return Collections.emptyMap();
        }
        return getSaleOrderProductAmount(saleOrderProductSelectVos);
    }

    public Map<String, BizSaleOrderProductAmountVo> getSaleProductUnitPrice(List<WmsOutboundDeliveryProduct> products) {
        List<BizSaleOrderProductSelectVo> saleOrderProductSelectVos = products.stream().filter(p ->
                        BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(p.getSaleOrderType()) ||
                                BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(p.getSaleOrderType()))
                .map(p -> {
                    BizSaleOrderProductSelectVo saleOrderProductSelectVo = new BizSaleOrderProductSelectVo();
                    saleOrderProductSelectVo.setOrderId(p.getSaleOrderId());
                    saleOrderProductSelectVo.setOrderType(p.getSaleOrderType());
                    saleOrderProductSelectVo.setPdId(p.getPdId());
                    return saleOrderProductSelectVo;
                }).collect(Collectors.toList());
        if (CollUtil.isEmpty(saleOrderProductSelectVos)) {
            return MapUtil.newHashMap();
        }
        return getSaleOrderProductAmount(saleOrderProductSelectVos);
    }

    public Map<String, BizSaleOrderProductAmountVo> getSaleOrderProductAmount(List<BizSaleOrderProductSelectVo> saleOrderProductSelectVos) {
        Map<String, BizSaleOrderProductAmountVo> saleOrderProductAmountVoMap = new HashMap<>();
        if (CollUtil.isEmpty(saleOrderProductSelectVos)) {
            return saleOrderProductAmountVoMap;
        }
        List<BizSaleOrderProductSelectVo> domesticOrderSelectVo = saleOrderProductSelectVos.stream()
                .filter(e -> Objects.equals(e.getOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())).collect(Collectors.toList());
        List<BizSaleOrderProductSelectVo> exportOrderSelectVo = saleOrderProductSelectVos.stream()
                .filter(e -> Objects.equals(e.getOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())).collect(Collectors.toList());
        List<BizSaleOrderProductSelectVo> purchaseOrderSelectVo = saleOrderProductSelectVos.stream()
                .filter(e -> Objects.equals(e.getOrderType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())).collect(Collectors.toList());
        // 获取销售赠品
        if (CollUtil.isNotEmpty(domesticOrderSelectVo)) {
            List<Long> orderIds = domesticOrderSelectVo.stream().map(BizSaleOrderProductSelectVo::getOrderId).distinct().collect(Collectors.toList());
            List<Long> pdIds = domesticOrderSelectVo.stream().map(BizSaleOrderProductSelectVo::getPdId).distinct().collect(Collectors.toList());
            List<BizDomesticOrderProduct> domesticOrderProducts = domesticOrderProductService.selectProductByOrderPdId(orderIds, pdIds);
            List<BizSaleOrderProductAmountVo> saleProducts = BeanUtil.copyToList(domesticOrderProducts, BizSaleOrderProductAmountVo.class);
            saleOrderProductAmountVoMap = saleProducts.stream().collect(Collectors.toMap(d -> d.getOrderId() + ":" + d.getPdId(), Function.identity(), (v1, v2) -> v1));
        }
        if (CollUtil.isNotEmpty(exportOrderSelectVo)) {
            List<Long> orderIds = exportOrderSelectVo.stream().map(BizSaleOrderProductSelectVo::getOrderId).distinct().collect(Collectors.toList());
            List<Long> pdIds = exportOrderSelectVo.stream().map(BizSaleOrderProductSelectVo::getPdId).distinct().collect(Collectors.toList());
            List<BizExportOrderProduct> exportOrderProducts = exportOrderProductService.selectProductByOrderPdId(orderIds, pdIds);
            List<BizSaleOrderProductAmountVo> saleProducts = BeanUtil.copyToList(exportOrderProducts, BizSaleOrderProductAmountVo.class,
                    CopyOptions.create().setFieldMapping(Map.of("exportOdId", "orderId")));
            saleOrderProductAmountVoMap = saleProducts.stream().collect(Collectors.toMap(d -> d.getOrderId() + ":" + d.getPdId(), Function.identity(), (v1, v2) -> v1));
        }
        if (CollUtil.isNotEmpty(purchaseOrderSelectVo)) {
            List<Long> orderIds = purchaseOrderSelectVo.stream().map(BizSaleOrderProductSelectVo::getOrderId).distinct().collect(Collectors.toList());
            List<Long> pdIds = purchaseOrderSelectVo.stream().map(BizSaleOrderProductSelectVo::getPdId).distinct().collect(Collectors.toList());
            List<Long> skuPdIds = purchaseOrderSelectVo.stream().map(BizSaleOrderProductSelectVo::getSkuPdId).distinct().collect(Collectors.toList());
            List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseOrderProductService.selectProductByOrderSkuPdId(orderIds, pdIds, skuPdIds);
            List<BizSaleOrderProductAmountVo> saleProducts = BeanUtil.copyToList(purchaseOrderProducts, BizSaleOrderProductAmountVo.class,
                    CopyOptions.create().setFieldMapping(Map.of("purchaseId", "orderId")));
            saleOrderProductAmountVoMap = saleProducts.stream().collect(Collectors.toMap(d -> d.getOrderId() + ":" + d.getPdId() + ":" + d.getSkuPdId(), Function.identity(), (v1, v2) -> v1));
        }
        return saleOrderProductAmountVoMap;
    }

    public Map<Integer, List<Long>> getSaleOrderIdsByOutboundDate(Date startTime, Date endTime, Long orgId) {
        List<DownListTypeVo> saleOrderIds = wmsOutboundDeliveryProductService.getSaleOrderIdsByOutboundDate(startTime, endTime, orgId);
        return saleOrderIds.stream()
                .collect(Collectors.groupingBy(
                        DownListTypeVo::getType,
                        Collectors.mapping(DownListTypeVo::getId, Collectors.toList())
                ));
    }

    public List<WmsOutboundDeliveryProduct> getOutboundProductsWithSaleOrderId(Long saleId, Integer saleType) {
        return wmsOutboundDeliveryProductService.getOutboundProductsWithSaleOrderId(saleId, saleType);
    }

    public void updateProducts(List<WmsOutboundDeliveryProduct> outboundProducts) {
        wmsOutboundDeliveryProductService.updateBatchById(outboundProducts, 50);
    }

    public void doDelete(List<Long> outboundIds) {
        // 删除基本信息
        baseMapper.deleteBatchIds(outboundIds);
        // 删除产品信息、包裹组与包裹信息
        wmsOutboundDeliveryProductService.deleteByOutboundIds(outboundIds);
        // 删除运输方案
        orderTransPlanService.deleteByBillIds(outboundIds);
        // 删除溯源记录
        orderTraceService.delete(outboundIds);
        // 删除内部备注信息
        orderRemarkService.batchDeleteRemarkAfterOrderRemove(outboundIds, BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue());
    }

    public List<WmsOutboundDeliverySkuSendNumRespVo> getOutBoundSkuProductSendNum(List<Long> outBoundSheetIds, List<Long> skuPdIds) {
        return wmsOutboundDeliveryProductService.getOutBoundSkuProductSendNum(outBoundSheetIds, skuPdIds);
    }
}
