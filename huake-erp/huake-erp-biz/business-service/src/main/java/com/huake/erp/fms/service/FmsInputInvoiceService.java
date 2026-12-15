package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizExportOrderTradeService;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.business.vo.resp.BizPurchasePaymentListVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsInputInvoiceMapper;
import com.huake.erp.fms.dao.FmsPaymentCancelBillMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationExpense;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelItem;
import com.huake.erp.fms.entity.FmsInputInvoice;
import com.huake.erp.fms.entity.FmsInputInvoiceCard;
import com.huake.erp.fms.entity.FmsInputInvoiceCardDetail;
import com.huake.erp.fms.entity.FmsInputRelCard;
import com.huake.erp.fms.entity.FmsInputRelCardCost;
import com.huake.erp.fms.entity.FmsInputRelCardProduct;
import com.huake.erp.fms.entity.FmsInvoiceStub;
import com.huake.erp.fms.entity.FmsInvoiceStubWriteOffDetail;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.enums.FmsInvoiceBusinessPartnerEnum;
import com.huake.erp.fms.vo.req.FmsGenerateInvoiceNotificationReqVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceConfirmBaseVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceConfirmRelCardVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceEditConfirmReqVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceQueryVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceRelOrderProductAndCostReqVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceStubConfirmUpdateVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceStubConfirmVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceUpsertBaseVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceUpsertVo;
import com.huake.erp.fms.vo.req.FmsInputRelCardAddVo;
import com.huake.erp.fms.vo.req.FmsInputRelOrderPageVo;
import com.huake.erp.fms.vo.req.FmsInputRelatedDocsQueryVo;
import com.huake.erp.fms.vo.req.FmsInputRelatedOrderFunnelQueryVo;
import com.huake.erp.fms.vo.req.FmsInputRelatedSaleCardQueryVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubInputSelectQueryVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubWriteOffInputConfirmItemVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceCostVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceEditBaseVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceEditDetailResp;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceInvoiceCardVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceItemVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoicePageVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoicePaymentRecordVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceProductVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceRelCardEditVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceRelCardViewVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceRelOrderInfoRespVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceRelOrderProductAndCostRespVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceStubEditVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceStubViewVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceViewBaseVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceViewDetailResp;
import com.huake.erp.fms.vo.resp.FmsInputRelOrderPageRespVo;
import com.huake.erp.fms.vo.resp.FmsInputRelatedDocsEditVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubSelectRespVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubViewVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyBillBaseVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListTypeVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.model.system.entity.SysHsCode;
import com.huake.erp.model.system.enums.SupportCurrencyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysHsCodeService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.entity.WmsSettlementRelateOrders;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsSettlementBaseService;
import com.huake.erp.wms.service.WmsSettlementCallbackService;
import com.huake.erp.wms.service.WmsSettlementRelateOrdersService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;


/**
 * 进项发票(FmsInputInvoice)表服务实现类
 *
 * @author jiangzc
 * @since 2023-06-19
 */

@Service
@Slf4j
@FileObjTypeData(objType = {FileObjTypeEnum.ORIGINAL_INPUT_INVOICE})
public class FmsInputInvoiceService extends ServiceImpl<FmsInputInvoiceMapper, FmsInputInvoice> implements IFileObjService {


    @Resource
    private FmsInputRelCardService fmsInputRelCardService;
    @Resource
    private FmsInputRelCardProductService fmsInputRelCardProductService;
    @Resource
    private FmsInputRelCardCostService fmsInputRelCardCostService;
    @Resource
    private FmsInputInvoiceCardService fmsInputInvoiceCardService;
    @Resource
    private FmsInputInvoiceCardDetailService fmsInputInvoiceCardDetailService;

    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private FmsPaymentBillBaseService paymentBillBaseService;

    @Resource
    private FmsPaymentBillMergeRelationService paymentBillMergeRelationService;

    @Resource
    private FmsPaymentRelationBillService paymentRelationBillService;

    @Resource
    private FmsPaymentApplyBillService paymentApplyBillService;

    @Resource
    private FmsApplyBillRelationOrderService paymentApplyRelationBillService;

    @Resource
    private FmsApplyBillRelationExpenseService paymentApplyRelationExpenseService;

    @Resource
    private FmsExpenseApplyService expenseApplyService;

    @Resource
    private FmsInvoiceNotificationService invoiceNotificationService;

    @Resource
    private FmsExpenseApplyItemService expenseApplyItemService;

    @Resource
    private FmsExpenseApplyTravelItemService expenseApplyTravelItemService;

    @Resource
    private FmsInputInvoiceTravelCostService inputInvoiceTravelCostService;

    @Resource
    private FmsOutputInvoiceRelationOrderProductService outputInvoiceRelationOrderProductService;

    @Resource
    private FmsOutputInvoiceRelationOrderCostService outputInvoiceRelationOrderCostService;

    @Resource
    private FmsOutputInvoiceInfoService outputInvoiceInfoService;

    @Resource
    private FmsConfirmedInvoiceInfoService confirmedInvoiceInfoService;

    @Resource
    private SysParamSettingService sysParamSettingService;

    @Resource
    private BizPurchaseOrderService purchaseOrderService;

    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;

    @Resource
    private BizCostService costService;

    @Resource
    private PdInfoDetailService pdInfoDetailService;

    @Resource
    private WmsSettlementRelateOrdersService settlementRelateOrdersService;

    @Resource
    private WmsOrderTraceService orderTraceService;

    @Resource
    private WmsSettlementCallbackService wmsSettlementCallbackService;

    @Resource
    private WmsSettlementBaseService settlementBaseService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;

    @Resource
    private BizExportOrderTradeService exportOrderTradeService;
    @Resource
    private FmsPaymentCancelBillMapper paymentCancelBillMapper;
    @Resource
    private FmsExpenseApplyItemService fmsExpenseApplyItemService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysAuxiliaryService sysAuxiliaryService;
    @Resource
    private FmsInvoiceStubService fmsInvoiceStubService;
    @Resource
    private FmsInvoiceStubWriteOffDetailService fmsInvoiceStubWriteOffDetailService;
    @Resource
    private SysHsCodeService sysHsCodeService;
    @Resource
    private SysBaseDataService sysBaseDataService;


    /**
     * 查询已被进项发票占用的来源单据id（一个来源单只能对应一张有效进项发票，作废/关闭的发票也视为占用）
     *
     * @param relOrderPairs 来源单据id与类型对（id -> type）
     * @return 已占用的来源单据id集合
     */
    private Set<Long> listOccupiedRelOrderIds(Map<Long, Integer> relOrderPairs) {
        return listOccupiedRelInvoices(relOrderPairs).stream()
                .map(FmsInputInvoice::getRelOrderId).collect(Collectors.toSet());
    }

    /**
     * 查询占用来源单据的进项发票（以"单据类型+关联单据ID"成对匹配，作废/关闭的发票也视为占用）
     *
     * @param relOrderPairs 来源单据id与类型对（id -> type）
     * @return 占用来源单据的进项发票列表
     */
    private List<FmsInputInvoice> listOccupiedRelInvoices(Map<Long, Integer> relOrderPairs) {
        if (CollUtil.isEmpty(relOrderPairs)) {
            return Collections.emptyList();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .and(wrapper -> relOrderPairs.forEach((relOrderId, relOrderType) -> wrapper.or(inner -> inner
                        .eq(FmsInputInvoice::getRelOrderId, relOrderId)
                        .eq(FmsInputInvoice::getRelOrderType, relOrderType)))));
    }

    /**
     * 采购订单生成进项发票
     * 基础信息、关联订单卡片及卡片中产品和费用均来源于采购订单，其余数据暂不处理
     *
     * @param purchaseId 采购订单id
     * @return 生成的进项发票id列表
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<Long>> generateInputInvoiceFromPurchase(Long purchaseId, Long sourceOrderId, Integer sourceOrderType, String sourceOrderCode) {
        SecurityUserInfo user = SecurityUtil.getUser();

        BizPurchaseOrderBase purchaseOrder = purchaseOrderService.getById(purchaseId);
        if (ObjectUtil.isNull(purchaseOrder)) {
            // 源单不存在属于真失败，直接抛出异常由调用方事务回滚（已存在进项发票的场景在下方占用校验中跳过）
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 前置校验：一个来源单只能对应一张进项发票；已存在则跳过生成（返回成功空数据）
        if (CollUtil.isNotEmpty(listOccupiedRelOrderIds(Collections.singletonMap(purchaseId, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())))) {
            return BaseResult.ofSuccess();
        }

        // 订单金额为0，则不生成
        if (purchaseOrder.getTotalOrderAmount() == null || purchaseOrder.getTotalOrderAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return BaseResult.ofSuccess();
        }

        long inputInvoiceId = IdWorker.getId();
        FmsInputInvoice newInputEntity = new FmsInputInvoice();
        newInputEntity.setInvoiceId(inputInvoiceId);

        // 将采购订单信息塞到主表
        newInputEntity.setRelOrderId(purchaseOrder.getOrderId());
        newInputEntity.setRelOrderCode(purchaseOrder.getOrderCode());
        newInputEntity.setRelOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        newInputEntity.setRelOrderVersion(purchaseOrder.getVersion());
        newInputEntity.setRelSubmitDateRate(purchaseOrder.getSubmitDateRate());
        newInputEntity.setRelOrderCreateBy(purchaseOrder.getPreparedBy());
        newInputEntity.setRelOrderCreateName(purchaseOrder.getPreparedName());
        newInputEntity.setRelOrderAmount(purchaseOrder.getTotalOrderAmount());
        newInputEntity.setRelOrderCurrency(purchaseOrder.getCurrencyName());
        newInputEntity.setRelBaseCurrencyAmount(purchaseOrder.getBaseCurrencyAmount());
        newInputEntity.setRelBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        newInputEntity.setUnInvoicedAmount(purchaseOrder.getBaseCurrencyAmount());
        newInputEntity.setInvoicedAmount(BigDecimal.ZERO);

        // 业务伙伴取采购订单供货商
        newInputEntity.setBusinessPartnerId(purchaseOrder.getSupplierId());
        newInputEntity.setBusinessPartnerCode(purchaseOrder.getSupplierCode());
        newInputEntity.setBusinessPartnerName(purchaseOrder.getSupplierName());
        newInputEntity.setBusinessPartnerType(FmsInvoiceBusinessPartnerEnum.SUPPLIER.getValue());
        newInputEntity.setCreateName(user.getRealName());
        newInputEntity.setOrgId(user.getOrgId());
        newInputEntity.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        // 单据来源：生成；状态标识与乐观锁版本号给默认值，避免入库后为NULL导致乐观锁失效、展示端判空
        newInputEntity.setSource(BizOrderSourceEnum.GENERATE.getValue());
        newInputEntity.setSourceOrderId(sourceOrderId);
        newInputEntity.setSourceOrderType(sourceOrderType);
        newInputEntity.setSourceOrderCode(sourceOrderCode);

        newInputEntity.setIsAbnormal(0);
        newInputEntity.setIsCancel(0);
        newInputEntity.setIsSourceChanged(0);
        newInputEntity.setIsSourceRevoke(0);
        newInputEntity.setOrderFreezeStatus(false);
        newInputEntity.setFreezeFrequency(0);
        newInputEntity.setVersion(0);

        FmsInputRelCard relCard = new FmsInputRelCard();
        long inputRelCardId = IdWorker.getId();
        relCard.setId(inputRelCardId);
        relCard.setInputInvoiceId(inputInvoiceId);
        relCard.setFeeMergeProduct(1);
        relCard.setAllocationRule(1);
        relCard.setOrgId(user.getOrgId());

        // 卡片产品来源于采购订单产品
        List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseOrderProductService.findProductByOrderIds(Collections.singletonList(purchaseId));
        List<FmsInputRelCardProduct> relCardProducts = new ArrayList<>();
        for (int i = 0; i < purchaseOrderProducts.size(); i++) {
            BizPurchaseOrderProduct product = purchaseOrderProducts.get(i);
            FmsInputRelCardProduct newProductEntity = new FmsInputRelCardProduct();
            // pdId/pdCode/名称/规格/型号/单位在产品快照父类上，字段名一致自动拷贝
            BeanUtil.copyProperties(product, newProductEntity);
            newProductEntity.setId(IdWorker.getId());
            newProductEntity.setInputInvoiceId(inputInvoiceId);
            newProductEntity.setOrderCardId(inputRelCardId);
            newProductEntity.setSourceOrderId(purchaseOrder.getOrderId());

            newProductEntity.setStandardCount(product.getPurchaseNum());
            newProductEntity.setGiveawayCount(product.getGiveawayNum());
            newProductEntity.setPdUnitPrice(product.getUnitPrice());
            newProductEntity.setPdBaseCurrencyUnitAmount(product.getBaseCurrencyUnitPrice());
            newProductEntity.setPdAmount(product.getOrderPrice());
            newProductEntity.setPdBaseCurrencyAmount(product.getBaseCurrencyProductAmount());
            newProductEntity.setSort(i);
            newProductEntity.setOrgId(user.getOrgId());
            relCardProducts.add(newProductEntity);
        }

        // 卡片费用来源于采购订单费用
        List<BizCost> purchaseOrderCosts = costService.getCostListByBillId(purchaseId);
        List<FmsInputRelCardCost> relCardCosts = new ArrayList<>();
        for (int i = 0; i < purchaseOrderCosts.size(); i++) {
            BizCost cost = purchaseOrderCosts.get(i);
            FmsInputRelCardCost newCostEntity = new FmsInputRelCardCost();
            newCostEntity.setId(IdWorker.getId());
            newCostEntity.setInputInvoiceId(inputInvoiceId);
            newCostEntity.setOrderCardId(inputRelCardId);
            newCostEntity.setSourceOrderId(purchaseOrder.getOrderId());

            newCostEntity.setCostId(cost.getCostId());
            newCostEntity.setCostName(cost.getCostName());
            newCostEntity.setCostEnName(cost.getCostEnName());
            newCostEntity.setCostAmount(cost.getCostAmount());
            newCostEntity.setCurrencyId(cost.getCurrencyId());
            newCostEntity.setCurrencyName(cost.getCurrencyName());
            newCostEntity.setCostBaseCurrencyAmount(cost.getBaseCurrencyCostAmount());
            newCostEntity.setSort(i);
            newCostEntity.setOrgId(user.getOrgId());
            relCardCosts.add(newCostEntity);
        }

        // ----------------统一批量落库（开票明细由用户在页面填写，此处不生成）----------------
        this.saveBatch(Collections.singletonList(newInputEntity));
        fmsInputRelCardService.saveBatch(Collections.singletonList(relCard));
        if (CollUtil.isNotEmpty(relCardProducts)) {
            fmsInputRelCardProductService.saveBatch(relCardProducts);
        }
        if (CollUtil.isNotEmpty(relCardCosts)) {
            fmsInputRelCardCostService.saveBatch(relCardCosts);
        }

        return BaseResult.ofSuccess(Collections.singletonList(inputInvoiceId));
    }

    /**
     * 物流结算单生成进项发票
     * 基础信息、关联订单卡片及卡片中费用均来源于物流结算单，其余数据暂不处理
     *
     * @param settlementId 物流结算单id
     * @return 生成的进项发票id列表
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<Long>> generateInputInvoiceFromWmsSettlement(Long settlementId, Long sourceOrderId, Integer sourceOrderType, String sourceOrderCode) {
        SecurityUserInfo user = SecurityUtil.getUser();

        WmsSettlementBase settlement = settlementBaseService.getById(settlementId);
        if (ObjectUtil.isNull(settlement)) {
            // 源单不存在属于真失败，直接抛出异常由调用方事务回滚（已存在进项发票的场景在下方占用校验中跳过）
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 前置校验：一个来源单只能对应一张进项发票；已存在则跳过生成（返回成功空数据）
        if (CollUtil.isNotEmpty(listOccupiedRelOrderIds(Collections.singletonMap(settlementId, BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue())))) {
            return BaseResult.ofSuccess();
        }

        // 订单金额为0，则不生成
        if (settlement.getCostAmount() == null || settlement.getCostAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return BaseResult.ofSuccess();
        }

        long inputInvoiceId = IdWorker.getId();
        FmsInputInvoice newInputEntity = new FmsInputInvoice();
        newInputEntity.setInvoiceId(inputInvoiceId);

        // 将物流结算单信息塞到主表（结算单无版本/汇率字段，暂不设置）
        newInputEntity.setRelOrderId(settlement.getSettlementId());
        newInputEntity.setRelOrderCode(settlement.getBillCode());
        newInputEntity.setRelOrderType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
        newInputEntity.setRelOrderCreateBy(settlement.getCreateBy());
        newInputEntity.setRelOrderCreateName(settlement.getCreateName());
        newInputEntity.setRelOrderAmount(settlement.getCostAmount());
        newInputEntity.setRelOrderCurrency(settlement.getCurrencyName());
        newInputEntity.setRelBaseCurrencyAmount(settlement.getBcCostAmount());
        newInputEntity.setRelBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        newInputEntity.setUnInvoicedAmount(settlement.getBcCostAmount());
        newInputEntity.setInvoicedAmount(BigDecimal.ZERO);

        // 业务伙伴取结算单承运商
        newInputEntity.setBusinessPartnerId(settlement.getCarrierId());
        newInputEntity.setBusinessPartnerName(settlement.getCarrierName());
        newInputEntity.setBusinessPartnerType(FmsInvoiceBusinessPartnerEnum.CARRIER.getValue());
        newInputEntity.setCreateName(user.getRealName());
        newInputEntity.setOrgId(user.getOrgId());
        newInputEntity.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        // 单据来源：生成；状态标识与乐观锁版本号给默认值，避免入库后为NULL导致乐观锁失效、展示端判空
        newInputEntity.setSource(BizOrderSourceEnum.GENERATE.getValue());
        newInputEntity.setSourceOrderId(sourceOrderId);
        newInputEntity.setSourceOrderType(sourceOrderType);
        newInputEntity.setSourceOrderCode(sourceOrderCode);

        newInputEntity.setIsAbnormal(0);
        newInputEntity.setIsCancel(0);
        newInputEntity.setIsSourceChanged(0);
        newInputEntity.setIsSourceRevoke(0);
        newInputEntity.setOrderFreezeStatus(false);
        newInputEntity.setFreezeFrequency(0);
        newInputEntity.setVersion(0);

        FmsInputRelCard relCard = new FmsInputRelCard();
        long inputRelCardId = IdWorker.getId();
        relCard.setId(inputRelCardId);
        relCard.setInputInvoiceId(inputInvoiceId);
        relCard.setFeeMergeProduct(1);
        relCard.setAllocationRule(1);
        relCard.setOrgId(user.getOrgId());

        // 卡片费用来源于结算关联订单的费用行
        List<WmsSettlementRelateOrders> settlementRelateOrders = settlementRelateOrdersService.listBySettlementId(settlementId);
        List<FmsInputRelCardCost> relCardCosts = new ArrayList<>();
        for (int i = 0; i < settlementRelateOrders.size(); i++) {
            WmsSettlementRelateOrders relateOrder = settlementRelateOrders.get(i);
            FmsInputRelCardCost newCostEntity = new FmsInputRelCardCost();
            newCostEntity.setId(IdWorker.getId());
            newCostEntity.setInputInvoiceId(inputInvoiceId);
            newCostEntity.setOrderCardId(inputRelCardId);
            newCostEntity.setSourceOrderId(settlement.getSettlementId());

            newCostEntity.setCostId(relateOrder.getCostTypeId());
            newCostEntity.setCostName(relateOrder.getCostTypeName());
            newCostEntity.setCostAmount(relateOrder.getSettlementAmount());
            newCostEntity.setCostBaseCurrencyAmount(relateOrder.getBcSettlementAmount());
            newCostEntity.setCurrencyId(settlement.getCurrencyId());
            newCostEntity.setCurrencyName(settlement.getCurrencyName());
            newCostEntity.setSort(i + 1);
            newCostEntity.setOrgId(user.getOrgId());
            relCardCosts.add(newCostEntity);
        }

        // ----------------统一批量落库（开票明细由用户在页面填写，此处不生成）----------------
        this.saveBatch(Collections.singletonList(newInputEntity));
        fmsInputRelCardService.saveBatch(Collections.singletonList(relCard));
        if (CollUtil.isNotEmpty(relCardCosts)) {
            fmsInputRelCardCostService.saveBatch(relCardCosts);
        }

        return BaseResult.ofSuccess(Collections.singletonList(inputInvoiceId));
    }

    /**
     * 付款申请单生成进项发票
     * 基础信息、关联订单卡片及卡片中费用均来源于付款申请单，其余数据暂不处理
     *
     * @param billId 付款申请单id
     * @return 生成的进项发票id列表
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<Long>> generateInputInvoiceFromPaymentApply(Long billId) {
        SecurityUserInfo user = SecurityUtil.getUser();

        FmsPaymentApplyBillBase paymentApplyBill = paymentApplyBillService.getById(billId);
        if (ObjectUtil.isNull(paymentApplyBill)) {
            // 源单不存在属于真失败，直接抛出异常由调用方事务回滚（已存在进项发票的场景在下方占用校验中跳过）
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 前置校验：一个来源单只能对应一张进项发票；已存在则跳过生成（返回成功空数据）
        if (CollUtil.isNotEmpty(listOccupiedRelOrderIds(Collections.singletonMap(billId, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue())))) {
            return BaseResult.ofSuccess();
        }

        // 订单金额为0，则不生成
        if (paymentApplyBill.getTotalAmount() == null || paymentApplyBill.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return BaseResult.ofSuccess();
        }

        long inputInvoiceId = IdWorker.getId();
        FmsInputInvoice newInputEntity = new FmsInputInvoice();
        newInputEntity.setInvoiceId(inputInvoiceId);

        // 将付款申请单信息塞到主表（付款申请单无版本/汇率字段，暂不设置）
        newInputEntity.setRelOrderId(paymentApplyBill.getBillId());
        newInputEntity.setRelOrderCode(paymentApplyBill.getBillCode());
        newInputEntity.setRelOrderType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
        newInputEntity.setRelOrderCreateBy(paymentApplyBill.getCreateBy());
        newInputEntity.setRelOrderCreateName(paymentApplyBill.getCreateName());
        newInputEntity.setRelOrderAmount(paymentApplyBill.getTotalAmount());
        newInputEntity.setRelOrderCurrency(paymentApplyBill.getCurrencyName());
        newInputEntity.setRelBaseCurrencyAmount(paymentApplyBill.getBaseCurrencyAmount());
        newInputEntity.setRelBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        newInputEntity.setUnInvoicedAmount(paymentApplyBill.getBaseCurrencyAmount());
        newInputEntity.setInvoicedAmount(BigDecimal.ZERO);

        // 业务伙伴取付款申请单收款账户名
        newInputEntity.setBusinessPartnerId(paymentApplyBill.getAccountId());
        newInputEntity.setBusinessPartnerName(paymentApplyBill.getAccountName());
        newInputEntity.setBusinessPartnerType(FmsInvoiceBusinessPartnerEnum.PAYEE_ACCOUNT.getValue());
        newInputEntity.setCreateName(user.getRealName());
        newInputEntity.setOrgId(user.getOrgId());
        newInputEntity.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        // 单据来源：生成；状态标识与乐观锁版本号给默认值，避免入库后为NULL导致乐观锁失效、展示端判空
        newInputEntity.setSource(BizOrderSourceEnum.GENERATE.getValue());

        newInputEntity.setIsAbnormal(0);
        newInputEntity.setIsCancel(0);
        newInputEntity.setIsSourceChanged(0);
        newInputEntity.setIsSourceRevoke(0);
        newInputEntity.setOrderFreezeStatus(false);
        newInputEntity.setFreezeFrequency(0);
        newInputEntity.setVersion(0);

        FmsInputRelCard relCard = new FmsInputRelCard();
        long inputRelCardId = IdWorker.getId();
        relCard.setId(inputRelCardId);
        relCard.setInputInvoiceId(inputInvoiceId);
        relCard.setFeeMergeProduct(1);
        relCard.setAllocationRule(1);
        relCard.setOrgId(user.getOrgId());

        // 卡片费用来源于付款申请关联单据的费用明细
        List<FmsApplyBillRelationOrder> paymentApplyRelationOrders = paymentApplyRelationBillService.getBaseMapper()
                .listApplyRelationBillByBillId(billId, user.getOrgId());
        List<FmsInputRelCardCost> relCardCosts = new ArrayList<>();
        if (CollUtil.isNotEmpty(paymentApplyRelationOrders)) {
            List<FmsApplyBillRelationExpense> relationExpenses = paymentApplyRelationOrders.stream()
                    .filter(relationOrder -> CollUtil.isNotEmpty(relationOrder.getRelationExpenses()))
                    .flatMap(relationOrder -> relationOrder.getRelationExpenses().stream())
                    .collect(Collectors.toList());
            for (int i = 0; i < relationExpenses.size(); i++) {
                FmsApplyBillRelationExpense expense = relationExpenses.get(i);
                FmsInputRelCardCost newCostEntity = new FmsInputRelCardCost();
                newCostEntity.setId(IdWorker.getId());
                newCostEntity.setInputInvoiceId(inputInvoiceId);
                newCostEntity.setOrderCardId(inputRelCardId);
                newCostEntity.setSourceOrderId(billId);

                newCostEntity.setCostId(expense.getExpenseTypeId());
                newCostEntity.setCostName(expense.getExpenseTypeName());
                newCostEntity.setCostAmount(expense.getAmount());
                // 费用明细为申请单币别原币，本位币按申请单币别换算（申请单币别=本位币时恒等）
                newCostEntity.setCostBaseCurrencyAmount(CurrencyRateConvertUtil.convert(paymentApplyBill.getCurrencyName(), expense.getAmount()));
                newCostEntity.setCurrencyId(paymentApplyBill.getCurrencyId());
                newCostEntity.setCurrencyName(paymentApplyBill.getCurrencyName());
                newCostEntity.setSort(i + 1);
                newCostEntity.setOrgId(user.getOrgId());
                relCardCosts.add(newCostEntity);
            }
        }

        // ----------------统一批量落库（开票明细由用户在页面填写，此处不生成）----------------
        this.saveBatch(Collections.singletonList(newInputEntity));
        fmsInputRelCardService.saveBatch(Collections.singletonList(relCard));
        if (CollUtil.isNotEmpty(relCardCosts)) {
            fmsInputRelCardCostService.saveBatch(relCardCosts);
        }

        return BaseResult.ofSuccess(Collections.singletonList(inputInvoiceId));
    }

    /**
     * 费用报销单生成进项发票
     * 基础信息、关联订单卡片及卡片中费用均来源于费用报销单，其余数据暂不处理
     *
     * @param applyId 费用报销单id
     * @return 生成的进项发票id列表
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<Long>> generateInputInvoiceFromExpenseApply(Long applyId) {
        SecurityUserInfo user = SecurityUtil.getUser();

        FmsExpenseApply expenseApply = expenseApplyService.getById(applyId);
        if (ObjectUtil.isNull(expenseApply)) {
            // 源单不存在属于真失败，直接抛出异常由调用方事务回滚（已存在进项发票的场景在下方占用校验中跳过）
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 前置校验：一个来源单只能对应一张进项发票；已存在则跳过生成（返回成功空数据）
        if (CollUtil.isNotEmpty(listOccupiedRelOrderIds(Collections.singletonMap(applyId, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue())))) {
            return BaseResult.ofSuccess();
        }

        // 订单金额为0，则不生成
        if (expenseApply.getApplyAmount() == null || expenseApply.getApplyAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return BaseResult.ofSuccess();
        }

        long inputInvoiceId = IdWorker.getId();
        FmsInputInvoice newInputEntity = new FmsInputInvoice();
        newInputEntity.setInvoiceId(inputInvoiceId);

        // 将费用报销单信息塞到主表（报销单无版本/汇率字段，暂不设置）
        newInputEntity.setRelOrderId(expenseApply.getApplyId());
        newInputEntity.setRelOrderCode(expenseApply.getApplyCode());
        newInputEntity.setRelOrderType(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
        newInputEntity.setRelOrderCreateBy(expenseApply.getCreateBy());
        newInputEntity.setRelOrderCreateName(expenseApply.getCreateName());
        newInputEntity.setRelOrderAmount(expenseApply.getTotalReimbursement());
        newInputEntity.setRelOrderCurrency(expenseApply.getCurrencyName());
        // 报销单完成时未计算本位币金额，此处按当前汇率换算
        newInputEntity.setRelBaseCurrencyAmount(CurrencyRateConvertUtil.convert(expenseApply.getCurrencyName(), expenseApply.getTotalReimbursement()));
        newInputEntity.setRelBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        newInputEntity.setUnInvoicedAmount(newInputEntity.getRelBaseCurrencyAmount());
        newInputEntity.setInvoicedAmount(BigDecimal.ZERO);

        // 业务伙伴取报销单收款账户名（报销收款人）
        newInputEntity.setBusinessPartnerId(expenseApply.getCreateBy());
        newInputEntity.setBusinessPartnerName(expenseApply.getCreateName());
        newInputEntity.setBusinessPartnerType(FmsInvoiceBusinessPartnerEnum.CREATE_USER.getValue());
        newInputEntity.setCreateName(user.getRealName());
        newInputEntity.setOrgId(user.getOrgId());
        newInputEntity.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        // 单据来源：生成；状态标识与乐观锁版本号给默认值，避免入库后为NULL导致乐观锁失效、展示端判空
        newInputEntity.setSource(BizOrderSourceEnum.GENERATE.getValue());

        newInputEntity.setIsAbnormal(0);
        newInputEntity.setIsCancel(0);
        newInputEntity.setIsSourceChanged(0);
        newInputEntity.setIsSourceRevoke(0);
        newInputEntity.setOrderFreezeStatus(false);
        newInputEntity.setFreezeFrequency(0);
        newInputEntity.setVersion(0);

        FmsInputRelCard relCard = new FmsInputRelCard();
        long inputRelCardId = IdWorker.getId();
        relCard.setId(inputRelCardId);
        relCard.setInputInvoiceId(inputInvoiceId);
        relCard.setFeeMergeProduct(1);
        relCard.setAllocationRule(1);
        relCard.setOrgId(user.getOrgId());

        // 卡片费用来源于报销单明细
        List<FmsExpenseApplyItem> expenseApplyItems = expenseApplyItemService.queryItemsByApplyId(applyId);
        List<FmsInputRelCardCost> relCardCosts = new ArrayList<>();
        for (int i = 0; i < expenseApplyItems.size(); i++) {
            FmsExpenseApplyItem item = expenseApplyItems.get(i);
            FmsInputRelCardCost newCostEntity = new FmsInputRelCardCost();
            newCostEntity.setId(IdWorker.getId());
            newCostEntity.setInputInvoiceId(inputInvoiceId);
            newCostEntity.setOrderCardId(inputRelCardId);
            newCostEntity.setSourceOrderId(applyId);

            newCostEntity.setCostId(item.getCostId());
            newCostEntity.setCostName(item.getCostName());
            newCostEntity.setCostAmount(item.getCostAmount());
            newCostEntity.setCostBaseCurrencyAmount(item.getBaseCurrencyAmount());
            newCostEntity.setCurrencyId(expenseApply.getCurrencyId());
            newCostEntity.setCurrencyName(expenseApply.getCurrencyName());
            newCostEntity.setSort(i + 1);
            newCostEntity.setOrgId(user.getOrgId());
            relCardCosts.add(newCostEntity);
        }

        // ----------------统一批量落库（开票明细由用户在页面填写，此处不生成）----------------
        this.saveBatch(Collections.singletonList(newInputEntity));
        fmsInputRelCardService.saveBatch(Collections.singletonList(relCard));
        if (CollUtil.isNotEmpty(relCardCosts)) {
            fmsInputRelCardCostService.saveBatch(relCardCosts);
        }

        return BaseResult.ofSuccess(Collections.singletonList(inputInvoiceId));
    }

    /**
     * 差旅报销单生成进项发票
     * 基础信息、关联订单卡片及卡片中费用均来源于差旅报销单，其余数据暂不处理
     *
     * @param applyId 差旅报销单id
     * @return 生成的进项发票id列表
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<Long>> generateInputInvoiceFromTravelApply(Long applyId) {
        SecurityUserInfo user = SecurityUtil.getUser();

        FmsExpenseApply expenseApply = expenseApplyService.getById(applyId);
        if (ObjectUtil.isNull(expenseApply)) {
            // 源单不存在属于真失败，直接抛出异常由调用方事务回滚（已存在进项发票的场景在下方占用校验中跳过）
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 前置校验：一个来源单只能对应一张进项发票；已存在则跳过生成（返回成功空数据）
        if (CollUtil.isNotEmpty(listOccupiedRelOrderIds(Collections.singletonMap(applyId, BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue())))) {
            return BaseResult.ofSuccess();
        }

        // 订单金额为0，则不生成
        if (expenseApply.getApplyAmount() == null || expenseApply.getApplyAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return BaseResult.ofSuccess();
        }

        long inputInvoiceId = IdWorker.getId();
        FmsInputInvoice newInputEntity = new FmsInputInvoice();
        newInputEntity.setInvoiceId(inputInvoiceId);

        // 将差旅报销单信息塞到主表（报销单无版本/汇率字段，暂不设置）
        newInputEntity.setRelOrderId(expenseApply.getApplyId());
        newInputEntity.setRelOrderCode(expenseApply.getApplyCode());
        newInputEntity.setRelOrderType(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());
        newInputEntity.setRelOrderCreateBy(expenseApply.getCreateBy());
        newInputEntity.setRelOrderCreateName(expenseApply.getCreateName());
        newInputEntity.setRelOrderAmount(expenseApply.getTotalReimbursement());
        newInputEntity.setRelOrderCurrency(expenseApply.getCurrencyName());
        // 收票额度使用报销合计本位金额，不使用冲销借款后的应付净额。
        newInputEntity.setRelBaseCurrencyAmount(inputInvoiceTravelCostService
                .getBaseCurrencyTotals(Collections.singletonList(expenseApply)).get(applyId));
        newInputEntity.setRelBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        newInputEntity.setUnInvoicedAmount(newInputEntity.getRelBaseCurrencyAmount());
        newInputEntity.setInvoicedAmount(BigDecimal.ZERO);

        // 业务伙伴取报销单收款账户名（报销收款人）
        newInputEntity.setBusinessPartnerId(expenseApply.getCreateBy());
        newInputEntity.setBusinessPartnerName(expenseApply.getCreateName());
        newInputEntity.setBusinessPartnerType(FmsInvoiceBusinessPartnerEnum.CREATE_USER.getValue());
        newInputEntity.setCreateName(user.getRealName());
        newInputEntity.setOrgId(user.getOrgId());
        newInputEntity.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        // 单据来源：生成；状态标识与乐观锁版本号给默认值，避免入库后为NULL导致乐观锁失效、展示端判空
        newInputEntity.setSource(BizOrderSourceEnum.GENERATE.getValue());

        newInputEntity.setIsAbnormal(0);
        newInputEntity.setIsCancel(0);
        newInputEntity.setIsSourceChanged(0);
        newInputEntity.setIsSourceRevoke(0);
        newInputEntity.setOrderFreezeStatus(false);
        newInputEntity.setFreezeFrequency(0);
        newInputEntity.setVersion(0);

        FmsInputRelCard relCard = new FmsInputRelCard();
        long inputRelCardId = IdWorker.getId();
        relCard.setId(inputRelCardId);
        relCard.setInputInvoiceId(inputInvoiceId);
        relCard.setFeeMergeProduct(1);
        relCard.setAllocationRule(1);
        relCard.setOrgId(user.getOrgId());

        // 卡片费用来源于差旅行程明细行（费用类型+金额）
        List<FmsInputRelCardCost> relCardCosts = new ArrayList<>();

        List<FmsExpenseApplyTravelItem> travelItems = expenseApplyTravelItemService.queryItemsByApplyId(applyId);
        List<FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo> travelCosts = inputInvoiceTravelCostService
                .buildCosts(Collections.singletonList(expenseApply), travelItems);
        for (int i = 0; i < travelCosts.size(); i++) {
            FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo sourceCost = travelCosts.get(i);
            FmsInputRelCardCost cost = new FmsInputRelCardCost();
            BeanUtil.copyProperties(sourceCost, cost);
            cost.setInputInvoiceId(inputInvoiceId);
            cost.setOrderCardId(inputRelCardId);
            cost.setSourceOrderId(sourceCost.getRelOrderId());
            cost.setCostBaseCurrencyAmount(sourceCost.getBaseCurrencyCostAmount());
            cost.setSort(i);
            cost.setOrgId(user.getOrgId());
            relCardCosts.add(cost);
        }

        // ----------------统一批量落库（开票明细由用户在页面填写，此处不生成）----------------
        this.saveBatch(Collections.singletonList(newInputEntity));
        fmsInputRelCardService.saveBatch(Collections.singletonList(relCard));
        if (CollUtil.isNotEmpty(relCardCosts)) {
            fmsInputRelCardCostService.saveBatch(relCardCosts);
        }

        return BaseResult.ofSuccess(Collections.singletonList(inputInvoiceId));
    }

    /**
     * 新增收票-供货商下拉列表
     * 数据来源 bp_supplier_archives_base（逻辑与 getBusinessPartners 供货商部分一致），按组织隔离
     *
     * @return 供货商下拉列表
     */
    public BaseResult<Page<DownListVo>> supplierList(PageVO pageVo) {
        Page<DownListVo> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.selectSupplierDownList(page, pageVo, SecurityUtil.getUser().getOrgId()));
    }

    /**
     * 新增收票-承运商下拉列表
     * 数据来源 bp_carrier_archives_base（逻辑与 getBusinessPartners 承运商部分一致），按组织隔离
     *
     * @return 承运商下拉列表
     */
    public BaseResult<Page<DownListVo>> carrierList(PageVO pageVo) {
        Page<DownListVo> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.selectCarrierDownList(page, pageVo, SecurityUtil.getUser().getOrgId()));
    }

    public BaseResult<Page<FmsInputRelOrderPageRespVo>> relateSourceBillList(FmsInputRelOrderPageVo pageVo) {
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        pageVo.setOrgId(userInfo.getOrgId());
        pageVo.setUserId(userInfo.getUserId());
        // 如果是采购订单
        // 查询当前数据权限下 所有单据状态为 执行中、已完成和已关闭的单据，只查询子单，母单不展示，且未生成进项发票的采购订单，本位币金额为不能为0
        if (Objects.equals(pageVo.getRelOrderType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            Page<FmsInputRelOrderPageRespVo> page = purchaseOrderService.selectPurchaseOrderForInputInvoice(pageVo);
            return BaseResult.ofSuccess(fillRelBaseCurrency(page));
        }

        // 如果是物流结算单
        // 查询当前数据权限下 所有单据状态为 执行中、已完成和已关闭的单据，只查询子单，且未生成进项发票的物流结算单
        if (Objects.equals(pageVo.getRelOrderType(), BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue())) {
            pageVo.setUserId(userInfo.getUserId());
            Page<FmsInputRelOrderPageRespVo> page = settlementBaseService.selectSettlementForInputInvoice(pageVo);
            return BaseResult.ofSuccess(fillRelBaseCurrency(page));
        }


        // 付款申请单
        if (Objects.equals(pageVo.getRelOrderType(), BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue())) {
            if (StrUtil.isBlank(pageVo.getAccountName())) {
                return BaseResult.ofFail(FmsErrorCode.FMS_INPUT_PAYMENT_APPLY_CODE_EMPTY);
            }
            Page<FmsInputRelOrderPageRespVo> page = paymentApplyBillService.selectPaymentApplyForInputInvoice(pageVo);
            return BaseResult.ofSuccess(fillRelBaseCurrency(page));
        }


        // 费用报销单、差旅报销单
        if (Objects.equals(pageVo.getRelOrderType(), BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue())
                || Objects.equals(pageVo.getRelOrderType(), BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue())) {
            Page<FmsInputRelOrderPageRespVo> page = expenseApplyService.selectExpenseApplyForInputInvoice(pageVo);
            return BaseResult.ofSuccess(fillRelBaseCurrency(page));
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 源单选择列表的本位币金额列由各源单表 base_currency_amount 口径返回，SQL 不带币别列，
     * 币别标签统一取当前组织本位币补齐
     */
    private Page<FmsInputRelOrderPageRespVo> fillRelBaseCurrency(Page<FmsInputRelOrderPageRespVo> page) {
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        page.getRecords().forEach(vo -> vo.setRelBaseCurrency(baseCurrency));
        return page;
    }

    public BaseResult<Page<SysUser>> relateSourceBillFunnelCreators(FmsInputRelOrderPageVo pageVo) {
        Page<SysUser> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        pageVo.setOrgId(userInfo.getOrgId());
        pageVo.setUserId(userInfo.getUserId());
        Page<SysUser> result;
        // 如果是采购订单
        if (Objects.equals(pageVo.getRelOrderType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            result = purchaseOrderService.selectPurchaseOrderCreatorForInputInvoice(page, pageVo);
        } else if (Objects.equals(pageVo.getRelOrderType(), BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue())) {
            pageVo.setUserId(userInfo.getUserId());
            result = settlementBaseService.selectSettlementCreatorForInputInvoice(page, pageVo);
        } else if (Objects.equals(pageVo.getRelOrderType(), BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue())) {
            if (StrUtil.isBlank(pageVo.getAccountName())) {
                return BaseResult.ofFail(FmsErrorCode.FMS_INPUT_PAYMENT_APPLY_CODE_EMPTY);
            }
            result = paymentApplyBillService.selectPaymentApplyCreatorForInputInvoice(page, pageVo);
        } else if (Objects.equals(pageVo.getRelOrderType(), BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue())
                || Objects.equals(pageVo.getRelOrderType(), BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue())) {
            result = expenseApplyService.selectExpenseApplyCreatorForInputInvoice(page, pageVo);
        } else {
            return BaseResult.ofSuccess(new Page<>());
        }

        if (CollUtil.isEmpty(result.getRecords())) {
            return BaseResult.ofSuccess(result);
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        result.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(systemCreator);
            }
        });
        return BaseResult.ofSuccess(result);
    }

    /**
     * 根据关联订单获取来源单据的产品及费用信息
     *
     * @param reqVo 关联订单id及类型
     * @return 产品及费用信息
     */
    public BaseResult<FmsInputInvoiceRelOrderProductAndCostRespVo> getRelateSourceProductAndCostInfo(FmsInputInvoiceRelOrderProductAndCostReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();

        FmsInputInvoiceRelOrderProductAndCostRespVo respVo = new FmsInputInvoiceRelOrderProductAndCostRespVo();
        List<FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo> productList = new ArrayList<>();
        List<FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo> costList = new ArrayList<>();

        // 采购订单：产品取采购产品快照，费用取订单费用
        if (Objects.equals(reqVo.getRelOrderType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseOrderProductService.findProductByOrderIds(Collections.singletonList(reqVo.getRelOrderId()));
            if (CollUtil.isNotEmpty(purchaseOrderProducts)) {
                productList = purchaseOrderProducts.stream().map(product -> {
                    FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo productVo = new FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo();
                    // pdId/pdCode/名称/规格/型号/单位 在产品快照父类上，字段名一致自动拷贝
                    BeanUtil.copyProperties(product, productVo);
                    productVo.setRelOrderId(reqVo.getRelOrderId());
                    productVo.setStandardCount(product.getPurchaseNum());
                    productVo.setGiveawayCount(product.getGiveawayNum());
                    productVo.setPdUnitPrice(product.getUnitPrice());
                    productVo.setBaseCurrencyPdUnitPrice(product.getBaseCurrencyUnitPrice());
                    productVo.setPdAmount(product.getOrderPrice());
                    productVo.setBaseCurrencyProductAmount(product.getBaseCurrencyProductAmount());
                    return productVo;
                }).collect(Collectors.toList());
            }
            List<BizCost> purchaseOrderCosts = costService.getCostListByBillId(reqVo.getRelOrderId());
            if (CollUtil.isNotEmpty(purchaseOrderCosts)) {
                costList = purchaseOrderCosts.stream().map(cost -> {
                    FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo costVo = new FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo();
                    BeanUtil.copyProperties(cost, costVo);
                    return costVo;
                }).collect(Collectors.toList());
            }
        }

        // 物流结算单：结算关联订单的费用行作为费用信息
        if (Objects.equals(reqVo.getRelOrderType(), BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue())) {
            List<WmsSettlementRelateOrders> settlementRelateOrders = settlementRelateOrdersService.listBySettlementId(reqVo.getRelOrderId());
            if (CollUtil.isNotEmpty(settlementRelateOrders)) {
                costList = settlementRelateOrders.stream().map(relateOrder -> {
                    FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo costVo = new FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo();
                    costVo.setCostId(relateOrder.getCostTypeId());
                    costVo.setCostName(relateOrder.getCostTypeName());
                    costVo.setCostAmount(relateOrder.getSettlementAmount());
                    costVo.setBaseCurrencyCostAmount(relateOrder.getBcSettlementAmount());
                    costVo.setCurrencyName(relateOrder.getCurrency());
                    return costVo;
                }).collect(Collectors.toList());
            }
        }

        // 付款申请单：关联单据的费用明细作为费用信息
        if (Objects.equals(reqVo.getRelOrderType(), BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue())) {
            FmsPaymentApplyBillBase paymentApplyBill = paymentApplyBillService.getById(reqVo.getRelOrderId());
            List<FmsApplyBillRelationOrder> paymentApplyRelationOrders = paymentApplyRelationBillService.getBaseMapper().listApplyRelationBillByBillId(reqVo.getRelOrderId(), user.getOrgId());
            if (CollUtil.isNotEmpty(paymentApplyRelationOrders)) {
                costList = paymentApplyRelationOrders.stream()
                        .filter(relationOrder -> CollUtil.isNotEmpty(relationOrder.getRelationExpenses()))
                        .flatMap(relationOrder -> relationOrder.getRelationExpenses().stream())
                        .map(expense -> {
                            FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo costVo = new FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo();
                            costVo.setCostId(expense.getExpenseTypeId());
                            costVo.setCostName(expense.getExpenseTypeName());
                            costVo.setCostAmount(expense.getAmount());
                            costVo.setCurrencyName(paymentApplyBill == null ? null : paymentApplyBill.getCurrencyName());
                            // 费用明细为申请单币别原币，本位币按申请单币别换算（与生成进项发票路径同口径）
                            costVo.setBaseCurrencyCostAmount(paymentApplyBill == null ? expense.getAmount()
                                    : CurrencyRateConvertUtil.convert(paymentApplyBill.getCurrencyName(), expense.getAmount()));
                            return costVo;
                        }).collect(Collectors.toList());
            }
        }

        // 费用报销单：报销明细作为费用信息
        if (Objects.equals(reqVo.getRelOrderType(), BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue())) {
            List<FmsExpenseApplyItem> expenseApplyItems = expenseApplyItemService.queryItemsByApplyId(reqVo.getRelOrderId());
            if (CollUtil.isNotEmpty(expenseApplyItems)) {
                costList = expenseApplyItems.stream().map(item -> {
                    FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo costVo = new FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo();
                    costVo.setCostId(item.getCostId());
                    costVo.setCostName(item.getCostName());
                    costVo.setCostAmount(item.getCostAmount());
                    costVo.setBaseCurrencyCostAmount(item.getBaseCurrencyAmount());
                    return costVo;
                }).collect(Collectors.toList());
            }
        }

        // 差旅费用与自动生成、编辑刷新共用原币及本位币组装。
        if (Objects.equals(reqVo.getRelOrderType(), BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue())) {
            FmsExpenseApply travelApply = expenseApplyService.getById(reqVo.getRelOrderId());
            List<FmsExpenseApplyTravelItem> travelItems = expenseApplyTravelItemService.queryItemsByApplyId(reqVo.getRelOrderId());
            costList = inputInvoiceTravelCostService.buildCosts(Collections.singletonList(travelApply), travelItems);
        }

        // 需要查询海关编码的税额，用于计算开票明细的单价，税额等数据
        setDefaultRatx(productList, costList);

        respVo.setProductList(productList);
        respVo.setCostList(costList);
        return BaseResult.ofSuccess(respVo);
    }

    private void setDefaultRatx(List<FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo> productList,
                                List<FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo> costList) {
        List<String> pdCnNameList = productList.stream()
                .map(FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo::getPdCnName).distinct().collect(Collectors.toList());
        List<String> costNameList = costList.stream().map(FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo::getCostName)
                .filter(ObjectUtil::isNotNull).distinct().collect(Collectors.toList());
        if (CollUtil.isNotEmpty(costNameList)) {
            pdCnNameList.addAll(costNameList);
        }
        if (CollUtil.isEmpty(pdCnNameList)) {
            return;
        }
        List<SysHsCode> sysHsCodes = sysHsCodeService.queryByListForProduct(SecurityUtil.getUser().getOrgId(), pdCnNameList);
        // 查询出系统当前支持的税率
        SysBaseDataReqVo sysBaseDataReqVo = new SysBaseDataReqVo();
        sysBaseDataReqVo.setBaseDataType("TaxRate");
        sysBaseDataReqVo.setStatus(0);
        sysBaseDataReqVo.setTenantId(SecurityUtil.getUser().getTenantId());
        BaseResult<List<SysBaseDataPageVo>> taxRate = sysBaseDataService.getBaseDataList(sysBaseDataReqVo);
        // 校验基础数据接口返回结果
        if (taxRate.isSuccess()) {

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
            for (FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo productRespVo : productList) {
                List<SysHsCode> pdHsCodes = hsCnNameMap.get(productRespVo.getPdCnName());
                //循环回填
                if (CollUtil.isNotEmpty(pdHsCodes) && pdHsCodes.size() == 1) {
                    SysHsCode code = pdHsCodes.get(0);
                    productRespVo.setDefaultTaxRate(hsTaxCache.get(code));
                    productRespVo.setDefaultTaxRateCnName(hsTaxCacheCnName.get(code));
                    productRespVo.setDefaultBaseDataId(hsTaxBaseDataId.get(code));
                }
            }
            for (FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo costRespVo : costList) {
                List<SysHsCode> pdHsCodes = hsCnNameMap.get(costRespVo.getCostName());
                //循环回填
                if (CollUtil.isNotEmpty(pdHsCodes) && pdHsCodes.size() == 1) {
                    SysHsCode code = pdHsCodes.get(0);
                    costRespVo.setDefaultTaxRate(hsTaxCache.get(code));
                    costRespVo.setDefaultTaxRateCnName(hsTaxCacheCnName.get(code));
                    costRespVo.setDefaultBaseDataId(hsTaxBaseDataId.get(code));
                }
            }
        }
    }


    /**
     * 通知备注（随新增流转为开票通知单备注）最大长度
     */
    private static final int INPUT_INVOICE_NOTIFICATION_REMARK_MAX_LENGTH = 100;

    /**
     * 核销金额比较容差
     */
    private static final BigDecimal INPUT_INVOICE_WRITE_OFF_AMOUNT_TOLERANCE = BigDecimal.valueOf(0.01);

    /**
     * ①新增必填完整性 + 通知备注长度校验
     * 业务伙伴在费用/差旅报销单场景可为空（按报销人组合），其余场景必填；
     * 基本信息其余字段（发票类型/开票名称/纳税人识别号/开户行名称/开户行账号/开票地址/联系方式）均已放开为非必填；
     * 至少一张关联单据由 FmsInputInvoiceInsertVo 上的 @NotEmpty 兜底
     *
     * @param base 开票信息
     * @return 校验不通过返回失败结果，通过返回null
     */
    private BaseResult<List<Long>> validateAddRequired(FmsInputInvoiceUpsertBaseVo base) {
        boolean expenseScenario = BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(base.getRelOrderType())
                || BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(base.getRelOrderType());
        // 业务伙伴：费用/差旅报销单按报销人组合可为空，其余场景必填
        if (!expenseScenario && (ObjectUtil.isNull(base.getBusinessPartnerId()) && CharSequenceUtil.isBlank(base.getBusinessPartnerName()))) {
            return BaseResult.ofFail(FmsErrorCode.INPUT_INVOICE_ADD_REQUIRED_INCOMPLETE);
        }
        // 通知备注≤100字
        if (StrUtil.length(base.getRemark()) > INPUT_INVOICE_NOTIFICATION_REMARK_MAX_LENGTH) {
            return BaseResult.ofFail(FmsErrorCode.INPUT_INVOICE_ADD_NOTIFICATION_REMARK_TOO_LONG);
        }
        return null;
    }

    /**
     * ②新增组合一致性 + 占用/待收票金额/单据有效性校验
     * 组合规则：业务伙伴（费用/差旅报销单为报销人）一致、订单币别一致、本位币别一致、单据类型一致；
     * 跨单据类型组合须开启系统参数（INPUT_INVOICE_ALLOW_MIX_REL_ORDER_TYPE），开启后仍强制业务伙伴、订单币别、本位币别一致；
     * 占用规则：每张关联单据以"单据类型+关联单据ID"成对校验唯一占用；
     * 源单的编号/金额/业务伙伴/币别均以库内值为准，不信任前端回传
     *
     * @param base             开票信息
     * @param relCardVos       关联单据卡片集合
     * @param orgId            组织id
     * @param excludeInvoiceId 修改场景排除自身发票id（发票占用自己的源单属正常），新增传null
     * @return 校验不通过返回失败结果，通过返回null
     */
    private BaseResult<List<Long>> validateAddRelOrders(FmsInputInvoiceUpsertBaseVo base,
                                                        List<FmsInputRelCardAddVo> relCardVos,
                                                        Long orgId,
                                                        Long excludeInvoiceId) {
        Locale locale = UserLocaleContextHolder.getLocale();
        String nullName = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);

        // 卡片类型（未传时回落开票信息单据类型）；同一请求内不允许重复选择同一来源单
        Map<FmsInputRelCardAddVo, Integer> cardTypes = new HashMap<>();
        Set<String> selectedPairKeys = new HashSet<>();
        Set<Integer> typeSet = new HashSet<>();
        Map<Long, Integer> relOrderPairs = new HashMap<>();
        for (FmsInputRelCardAddVo cardVo : relCardVos) {
            Integer cardType = resolveAddCardRelOrderType(base, cardVo);
            cardTypes.put(cardVo, cardType);
            typeSet.add(cardType);
            relOrderPairs.put(cardVo.getRelOrderId(), cardType);
            if (!selectedPairKeys.add(cardType + ":" + cardVo.getRelOrderId())) {
                return BaseResult.ofFailWithArgs(FmsErrorCode.INPUT_INVOICE_ADD_REL_ORDER_DUPLICATE,
                        StrUtil.blankToDefault(cardVo.getRelOrderCode(), String.valueOf(cardVo.getRelOrderId())));
            }
        }

        // 批量查询占用来源单据的进项发票（作废/关闭的发票也视为占用；修改场景排除自身）
        Map<Long, FmsInputInvoice> occupiedInvoiceMap = listOccupiedRelInvoices(relOrderPairs).stream()
                .filter(invoice -> !Objects.equals(invoice.getInvoiceId(), excludeInvoiceId))
                .collect(Collectors.toMap(FmsInputInvoice::getRelOrderId, Function.identity(), (v1, v2) -> v1));

        // 是否纯费用/差旅报销单组合（按报销人组合，业务伙伴可空）
        boolean expenseCombination = typeSet.stream()
                .allMatch(type -> BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(type)
                        || BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(type));

        Set<String> partnerNames = new LinkedHashSet<>();
        Set<String> currencyNames = new LinkedHashSet<>();
        Set<String> baseCurrencyNames = new LinkedHashSet<>();
        Set<Long> reimburserIds = new HashSet<>();
        Set<String> reimburserNames = new LinkedHashSet<>();
        boolean partnerMismatch = false;
        partnerNames.add(StrUtil.blankToDefault(base.getBusinessPartnerName(), nullName));

        for (FmsInputRelCardAddVo cardVo : relCardVos) {
            AddRelOrderSourceInfo sourceInfo = getAddRelOrderSourceInfo(cardTypes.get(cardVo), cardVo.getRelOrderId());
            // 单据有效性：源单不存在或已被删除
            if (ObjectUtil.isNull(sourceInfo)) {
                return BaseResult.ofFailWithArgs(FmsErrorCode.INPUT_INVOICE_ADD_REL_ORDER_NOT_EXIST,
                        StrUtil.blankToDefault(cardVo.getRelOrderCode(), String.valueOf(cardVo.getRelOrderId())));
            }
            // 占用校验：已被进项发票占用（进项发票暂无单号，提示占用发票id）
            FmsInputInvoice occupiedInvoice = occupiedInvoiceMap.get(cardVo.getRelOrderId());
            if (ObjectUtil.isNotNull(occupiedInvoice)) {
                return BaseResult.ofFailWithArgs(FmsErrorCode.INPUT_INVOICE_ADD_REL_ORDER_OCCUPIED,
                        sourceInfo.billCode, String.valueOf(occupiedInvoice.getInvoiceId()));
            }
            // 待收票金额>0
            if (ObjectUtil.isNull(sourceInfo.pendingAmount) || sourceInfo.pendingAmount.compareTo(BigDecimal.ZERO) <= 0) {
                return BaseResult.ofFailWithArgs(FmsErrorCode.INPUT_INVOICE_ADD_REL_ORDER_PENDING_AMOUNT_ZERO, sourceInfo.billCode);
            }

            // 组合一致性取值
            currencyNames.add(StrUtil.blankToDefault(sourceInfo.currencyName, nullName));
            baseCurrencyNames.add(StrUtil.blankToDefault(cardVo.getRelBaseCurrency(), nullName));
            if (expenseCombination) {
                if (ObjectUtil.isNotNull(sourceInfo.reimburserId)) {
                    reimburserIds.add(sourceInfo.reimburserId);
                    reimburserNames.add(StrUtil.blankToDefault(sourceInfo.reimburserName, nullName));
                } else {
                    // 报销人缺失（如历史/迁移数据 create_by 为空）也占一个分组，
                    // 避免"有报销人 + 无报销人"混选时绕过同报销人校验（缺陷：报销人不一致合并开票未拦截）
                    reimburserIds.add(null);
                    reimburserNames.add(nullName);
                }
            } else {
                partnerNames.add(StrUtil.blankToDefault(sourceInfo.partnerName, nullName));
                if (!Objects.equals(sourceInfo.partnerId, base.getBusinessPartnerId())) {
                    partnerMismatch = true;
                }
            }
        }

        // 费用/差旅报销单：按报销人组合
        if (expenseCombination && reimburserIds.size() > 1) {
            return BaseResult.ofFailWithArgs(FmsErrorCode.INPUT_INVOICE_ADD_EXPENSE_SAME_REIMBURSER_ONLY,
                    String.join("、", reimburserNames));
        }
        // 其余场景：业务伙伴一致
        if (!expenseCombination && partnerMismatch) {
            return BaseResult.ofFailWithArgs(FmsErrorCode.INPUT_INVOICE_ADD_SAME_BUSINESS_PARTNER_ONLY,
                    String.join("、", partnerNames));
        }
        // 订单币别一致
        if (currencyNames.size() > 1) {
            return BaseResult.ofFailWithArgs(FmsErrorCode.INPUT_INVOICE_ADD_SAME_CURRENCY_ONLY,
                    String.join("、", currencyNames));
        }
        // 本位币别一致
        if (baseCurrencyNames.size() > 1) {
            return BaseResult.ofFailWithArgs(FmsErrorCode.INPUT_INVOICE_ADD_SAME_BASE_CURRENCY_ONLY,
                    String.join("、", baseCurrencyNames));
        }
        return null;
    }

    /**
     * 解析新增关联单据卡片的单据类型：卡片未传时回落到开票信息上的单据类型
     */
    private Integer resolveAddCardRelOrderType(FmsInputInvoiceUpsertBaseVo base, FmsInputRelCardAddVo cardVo) {
        return ObjectUtil.defaultIfNull(cardVo.getRelOrderType(), base.getRelOrderType());
    }

    /**
     * 按单据类型加载新增关联单据对应源单的库内信息（校验用，不信任前端回传）
     * 待收票金额口径：采购订单=订单金额、物流结算单=费用金额、付款申请单=申请总额、费用/差旅报销单=应付总额
     *
     * @param cardType   单据类型
     * @param relOrderId 源单id
     * @return 源单信息，不存在或类型不符返回null
     */
    private AddRelOrderSourceInfo getAddRelOrderSourceInfo(Integer cardType, Long relOrderId) {
        AddRelOrderSourceInfo info = new AddRelOrderSourceInfo();
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(cardType)) {
            BizPurchaseOrderBase order = purchaseOrderService.getById(relOrderId);
            if (ObjectUtil.isNull(order)) {
                return null;
            }
            info.billCode = order.getOrderCode();
            info.pendingAmount = order.getTotalOrderAmount();
            info.partnerId = order.getSupplierId();
            info.partnerName = order.getSupplierName();
            info.currencyName = order.getCurrencyName();
            return info;
        }
        if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(cardType)) {
            WmsSettlementBase settlement = settlementBaseService.getById(relOrderId);
            if (ObjectUtil.isNull(settlement)) {
                return null;
            }
            info.billCode = settlement.getBillCode();
            info.pendingAmount = settlement.getCostAmount();
            info.partnerId = settlement.getCarrierId();
            info.partnerName = settlement.getCarrierName();
            info.currencyName = settlement.getCurrencyName();
            return info;
        }
        if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(cardType)) {
            FmsPaymentApplyBillBase paymentApply = paymentApplyBillService.getById(relOrderId);
            if (ObjectUtil.isNull(paymentApply)) {
                return null;
            }
            info.billCode = paymentApply.getBillCode();
            info.pendingAmount = paymentApply.getTotalAmount();
            info.partnerId = paymentApply.getAccountId();
            info.partnerName = paymentApply.getAccountName();
            info.currencyName = paymentApply.getCurrencyName();
            return info;
        }
        if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(cardType)
                || BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(cardType)) {
            FmsExpenseApply expenseApply = expenseApplyService.getById(relOrderId);
            if (ObjectUtil.isNull(expenseApply) || !cardType.equals(expenseApply.getBillType())) {
                return null;
            }
            info.billCode = expenseApply.getApplyCode();
            info.pendingAmount = expenseApply.getApplyAmount();
            info.reimburserId = expenseApply.getCreateBy();
            info.reimburserName = expenseApply.getCreateName();
            info.currencyName = expenseApply.getCurrencyName();
            return info;
        }
        return null;
    }

    public List<FmsInputInvoiceCardDetail> getInvoiceDetailItems(Long id) {
        return fmsInputInvoiceCardDetailService.getInvoiceCardDetailByRelOrderId(id);
    }

    public BaseResult<List<FmsInputInvoiceCardDetail>> reconciliationContent(Long relOrderId) {
        return BaseResult.ofSuccess(fmsInputInvoiceCardDetailService.getInvoiceCardDetailByInputInvoiceId(relOrderId));
    }

    /**
     * 新增关联单据对应源单的库内校验信息
     */
    private static class AddRelOrderSourceInfo {
        /**
         * 单据编号
         */
        private String billCode;
        /**
         * 待收票金额
         */
        private BigDecimal pendingAmount;
        /**
         * 业务伙伴id（费用/差旅报销单为null，按报销人组合）
         */
        private Long partnerId;
        /**
         * 业务伙伴名称
         */
        private String partnerName;
        /**
         * 订单币别
         */
        private String currencyName;
        /**
         * 报销人id（仅费用/差旅报销单）
         */
        private Long reimburserId;
        /**
         * 报销人名称
         */
        private String reimburserName;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<Long>> add(FmsInputInvoiceUpsertVo insertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();

        FmsInputInvoiceUpsertBaseVo insertBase = insertVo.getBase();
        List<FmsInputRelCardAddVo> relCardVos = insertVo.getSourceCardList();

        // ①必填完整性（业务伙伴在费用/差旅报销单场景可为空，其余场景必填）+ 通知备注长度
        BaseResult<List<Long>> requiredFail = validateAddRequired(insertBase);
        if (ObjectUtil.isNotNull(requiredFail)) {
            return requiredFail;
        }
        // ②组合一致性（业务伙伴/报销人、订单币别、本位币别、单据类型）+ 以"单据类型+关联单据ID"为键的占用、
        // 待收票金额>0、单据有效性校验（源单信息以库内值为准；新增无自身发票可排除）
        BaseResult<List<Long>> relOrderFail = validateAddRelOrders(insertBase, relCardVos, user.getOrgId(), null);
        if (ObjectUtil.isNotNull(relOrderFail)) {
            return relOrderFail;
        }

        List<FmsInputInvoice> invoiceNews = new ArrayList<>();
        List<FmsInputRelCard> relCards = new ArrayList<>();
        List<FmsInputRelCardProduct> relCardProducts = new ArrayList<>();
        List<FmsInputRelCardCost> relCardCosts = new ArrayList<>();
        List<FmsInputInvoiceCard> invoiceCards = new ArrayList<>();
        List<FmsInputInvoiceCardDetail> invoiceCardDetails = new ArrayList<>();

        List<Long> generatedInvoiceIdList = new ArrayList<>();


        if (CollUtil.isNotEmpty(relCardVos)) {
            for (FmsInputRelCardAddVo relCardVo : relCardVos) {
                FmsInputInvoice newInputEntity = new FmsInputInvoice();
                BeanUtil.copyProperties(insertBase, newInputEntity);
                long inputInvoiceId = IdWorker.getId();
                newInputEntity.setInvoiceId(inputInvoiceId);
                GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OUTPUT_INVOICE,
                        BizSourceBillTypeEnum.INPUT_INVOICE, inputInvoiceId, newInputEntity.getInvoiceCode(), user.getOrgId(), user.getTenantId());
                newInputEntity.setInvoiceCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));

                // 将当前relCard的来源单据信息塞到主表（卡片未传类型时回落到开票信息上的单据类型）
                newInputEntity.setRelOrderId(relCardVo.getRelOrderId());
                newInputEntity.setRelOrderType(resolveAddCardRelOrderType(insertBase, relCardVo));
                newInputEntity.setRelOrderCode(relCardVo.getRelOrderCode());
                newInputEntity.setRelOrderVersion(relCardVo.getRelOrderVersion());
                newInputEntity.setRelOrderCreateBy(relCardVo.getRelOrderCreateBy());
                newInputEntity.setRelOrderCreateName(relCardVo.getRelOrderCreateName());
                newInputEntity.setRelOrderAmount(relCardVo.getRelOrderAmount());
                newInputEntity.setRelOrderCurrency(relCardVo.getRelOrderCurrency());
                newInputEntity.setRelBaseCurrencyAmount(relCardVo.getRelBaseCurrencyAmount());
                newInputEntity.setUnInvoicedAmount(relCardVo.getRelBaseCurrencyAmount());
                newInputEntity.setInvoicedAmount(BigDecimal.ZERO);

                if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(relCardVo.getRelOrderType())
                        || BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(relCardVo.getRelOrderType())) {
                    newInputEntity.setBusinessPartnerId(relCardVo.getRelOrderCreateBy());
                    newInputEntity.setBusinessPartnerName(relCardVo.getRelOrderCreateName());
                    newInputEntity.setBusinessPartnerType(FmsInvoiceBusinessPartnerEnum.CREATE_USER.getValue());
                }

                newInputEntity.setRelBaseCurrency(CharSequenceUtil.blankToDefault(
                        relCardVo.getRelBaseCurrency(), OrgBaseCurrencyContext.currentBaseCurrency()));
                newInputEntity.setCreateName(user.getRealName());
                newInputEntity.setOrgId(user.getOrgId());
                newInputEntity.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                // 单据来源：新建；状态标识与乐观锁版本号给默认值，避免入库后为NULL导致乐观锁失效、展示端判空
                newInputEntity.setSource(BizOrderSourceEnum.CREATE.getValue());
                newInputEntity.setIsAbnormal(0);
                newInputEntity.setIsCancel(0);
                newInputEntity.setIsSourceChanged(0);
                newInputEntity.setIsSourceRevoke(0);
                newInputEntity.setOrderFreezeStatus(false);
                newInputEntity.setFreezeFrequency(0);
                newInputEntity.setVersion(0);
                invoiceNews.add(newInputEntity);

                generatedInvoiceIdList.add(inputInvoiceId);

                buildInputContentBlock(inputInvoiceId, relCardVo, user,
                        relCards, relCardProducts, relCardCosts, invoiceCards, invoiceCardDetails);
            }
        }

        // ----------------内存全部组装完成，统一批量落库----------------
        if (CollUtil.isNotEmpty(invoiceNews)) {
            fillPurchaseSubmitRates(invoiceNews);
            this.saveBatch(invoiceNews);
        }
        if (CollUtil.isNotEmpty(relCards)) {
            fmsInputRelCardService.saveBatch(relCards);
        }
        if (CollUtil.isNotEmpty(relCardProducts)) {
            fmsInputRelCardProductService.saveBatch(relCardProducts);
        }
        if (CollUtil.isNotEmpty(relCardCosts)) {
            fmsInputRelCardCostService.saveBatch(relCardCosts);
        }
        if (CollUtil.isNotEmpty(invoiceCards)) {
            fmsInputInvoiceCardService.saveBatch(invoiceCards);
        }
        if (CollUtil.isNotEmpty(invoiceCardDetails)) {
            fmsInputInvoiceCardDetailService.saveBatch(invoiceCardDetails);
        }

        return BaseResult.ofSuccess(generatedInvoiceIdList);
    }

    /**
     * 修改进项发票
     * 仅覆盖基础信息（开票信息/业务伙伴/备注）与内容块（关联单据卡片、产品、费用、开票卡片、开票明细），
     * 单号/单据来源/制单人/状态类字段不触碰；
     * 内容块整体先删后插（子表无逻辑删除，物理删除重建）与新增共用校验（必填、组合一致性、占用/待收票金额/有效性），占用校验排除自身发票；
     *
     * @param upsertVo 修改入参（与新增同构，base.inputInvoiceId/version 必传）
     * @return 修改的进项发票id
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<Long>> edit(FmsInputInvoiceUpsertVo upsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();

        FmsInputInvoiceUpsertBaseVo editBase = upsertVo.getBase();
        List<FmsInputRelCardAddVo> relCardVos = upsertVo.getSourceCardList();

        // ①单据存在性与状态守卫
        if (ObjectUtil.isNull(editBase) || ObjectUtil.isNull(editBase.getInvoiceId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        FmsInputInvoice invoice = getById(editBase.getInvoiceId());
        if (ObjectUtil.isNull(invoice)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        // 测试和产品确定，此逻辑不需要 20260916 22:36
//        if (!Objects.equals(invoice.getIsCancel(), 0)) {
//            return BaseResult.ofFail(FmsErrorCode.INPUT_INVOICE_EDIT_CANCELLED_NOT_EDIT);
//        }
        if (Boolean.TRUE.equals(invoice.getOrderFreezeStatus())) {
            return BaseResult.ofFail(OrderCancelErrorCode.CANCEL_FREEZING);
        }

        // ②乐观锁前置比对：前端回传版本与库内不一致，说明单据已被其他人修改
        if (!Objects.equals(editBase.getVersion(), invoice.getVersion())) {
            return BaseResult.ofFail(FmsErrorCode.E70987);
        }

        // ③编辑语义：一张进项发票 1:1 关联源单，内容块必须恰好一个
        if (CollUtil.size(relCardVos) != 1) {
            return BaseResult.ofFail(FmsErrorCode.INPUT_INVOICE_EDIT_SINGLE_REL_CARD_ONLY);
        }
        FmsInputRelCardAddVo relCardVo = relCardVos.get(0);

        // ④复用新增校验（必填完整性+通知备注长度、组合一致性、占用[排除自身]/待收票金额/单据有效性）
        BaseResult<List<Long>> requiredFail = validateAddRequired(editBase);
        if (ObjectUtil.isNotNull(requiredFail)) {
            return requiredFail;
        }
        BaseResult<List<Long>> relOrderFail = validateAddRelOrders(editBase, relCardVos, user.getOrgId(), invoice.getInvoiceId());
        if (ObjectUtil.isNotNull(relOrderFail)) {
            return relOrderFail;
        }

        // ⑤主表更新：拷贝开票信息并回填 relOrder 快照（不触碰 invoiceCode/source/createName/状态类字段）
        FmsInputInvoice updateEntity = new FmsInputInvoice();
        BeanUtil.copyProperties(editBase, updateEntity);
        updateEntity.setInvoiceId(invoice.getInvoiceId());
        updateEntity.setVersion(invoice.getVersion());
        updateEntity.setRelOrderId(relCardVo.getRelOrderId());
        updateEntity.setRelOrderType(resolveAddCardRelOrderType(editBase, relCardVo));
        updateEntity.setRelOrderCode(relCardVo.getRelOrderCode());
        updateEntity.setRelOrderVersion(relCardVo.getRelOrderVersion());
        updateEntity.setRelOrderCreateBy(relCardVo.getRelOrderCreateBy());
        updateEntity.setRelOrderCreateName(relCardVo.getRelOrderCreateName());
        updateEntity.setRelOrderAmount(relCardVo.getRelOrderAmount());
        updateEntity.setRelOrderCurrency(relCardVo.getRelOrderCurrency());
        updateEntity.setRelBaseCurrencyAmount(relCardVo.getRelBaseCurrencyAmount());
        updateEntity.setRelBaseCurrency(CharSequenceUtil.blankToDefault(
                relCardVo.getRelBaseCurrency(), OrgBaseCurrencyContext.currentBaseCurrency()));
        fillPurchaseSubmitRates(Collections.singletonList(updateEntity));
        BigDecimal submitRate = updateEntity.getRelSubmitDateRate();
        updateEntity.setRelSubmitDateRate(null);
        // 显式写入快照，改选无提交汇率的源单时也要清除原采购单汇率。
        // @Version 乐观锁：并发修改时 update 命中 0 行返回 false
        // 发票类型被清空（null）时 updateById 默认忽略 null 字段无法落库，合并到同一条 update 中显式置空
        if (!update(updateEntity, new LambdaUpdateWrapper<FmsInputInvoice>()
                .eq(FmsInputInvoice::getInvoiceId, invoice.getInvoiceId())
                .eq(FmsInputInvoice::getVersion, invoice.getVersion())
                .set(FmsInputInvoice::getRelSubmitDateRate, submitRate)
                .set(editBase.getBillType() == null, FmsInputInvoice::getBillType, null))) {
            return BaseResult.ofFail(FmsErrorCode.E70987);
        }

        // ⑥内容块先删后插（与确认核销流程同款删除写法）
        List<FmsInputRelCard> oldRelCards = fmsInputRelCardService.getCardByInvoiceId(invoice.getInvoiceId());
        if (CollUtil.isNotEmpty(oldRelCards)) {
            List<Long> oldCardIds = oldRelCards.stream().map(FmsInputRelCard::getId).collect(Collectors.toList());
            fmsInputInvoiceCardDetailService.remove(new LambdaQueryWrapper<FmsInputInvoiceCardDetail>()
                    .in(FmsInputInvoiceCardDetail::getOrderCardId, oldCardIds));
            fmsInputInvoiceCardService.remove(new LambdaQueryWrapper<FmsInputInvoiceCard>()
                    .in(FmsInputInvoiceCard::getOrderCardId, oldCardIds));
            fmsInputRelCardProductService.remove(new LambdaQueryWrapper<FmsInputRelCardProduct>()
                    .in(FmsInputRelCardProduct::getOrderCardId, oldCardIds));
            fmsInputRelCardCostService.remove(new LambdaQueryWrapper<FmsInputRelCardCost>()
                    .in(FmsInputRelCardCost::getOrderCardId, oldCardIds));
            fmsInputRelCardService.remove(new LambdaQueryWrapper<FmsInputRelCard>()
                    .eq(FmsInputRelCard::getInputInvoiceId, invoice.getInvoiceId()));
        }

        // ⑦按新增同构逻辑重建内容块并落库
        List<FmsInputRelCard> relCards = new ArrayList<>();
        List<FmsInputRelCardProduct> relCardProducts = new ArrayList<>();
        List<FmsInputRelCardCost> relCardCosts = new ArrayList<>();
        List<FmsInputInvoiceCard> invoiceCards = new ArrayList<>();
        List<FmsInputInvoiceCardDetail> invoiceCardDetails = new ArrayList<>();
        buildInputContentBlock(invoice.getInvoiceId(), relCardVo, user,
                relCards, relCardProducts, relCardCosts, invoiceCards, invoiceCardDetails);
        fmsInputRelCardService.saveBatch(relCards);
        if (CollUtil.isNotEmpty(relCardProducts)) {
            fmsInputRelCardProductService.saveBatch(relCardProducts);
        }
        if (CollUtil.isNotEmpty(relCardCosts)) {
            fmsInputRelCardCostService.saveBatch(relCardCosts);
        }
        if (CollUtil.isNotEmpty(invoiceCards)) {
            fmsInputInvoiceCardService.saveBatch(invoiceCards);
        }
        if (CollUtil.isNotEmpty(invoiceCardDetails)) {
            fmsInputInvoiceCardDetailService.saveBatch(invoiceCardDetails);
        }

        return BaseResult.ofSuccess(Collections.singletonList(invoice.getInvoiceId()));
    }

    /**
     * 删除进项发票（支持批量）
     * 基础信息（主表）走 @TableLogic 逻辑删除；内容块（关联单据卡片、产品、费用、开票卡片、开票明细）物理删除；
     * 同时清理发票原件文件关系。已确认收票核销的单据不可删除（发票存根/核销明细不随之处理）。
     * 主表逻辑删除后源单占用自动释放，可重新生成进项发票
     * 边界：关联的开票通知单不联动删除（需产品决策）；单据溯源（orderTrace）未清理
     *
     * @param invoiceIdList 进项发票id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> delete(List<Long> invoiceIdList) {
        if (CollUtil.isEmpty(invoiceIdList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        List<Long> distinctIds = invoiceIdList.stream().distinct().collect(Collectors.toList());
        List<FmsInputInvoice> invoiceList = listByIds(distinctIds);
        if (CollUtil.size(invoiceList) != distinctIds.size()) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        // 已确认收票核销的单据不可删除（发票存根/核销明细已存在，不随内容块物理删除）
        if (invoiceList.stream().anyMatch(f -> ObjectUtil.isNotNull(f.getInvoicedAmount())
                && f.getInvoicedAmount().compareTo(BigDecimal.ZERO) > 0)) {
            return BaseResult.ofFail(FmsErrorCode.E70970);
        }

        // 内容块物理删除（子表实体无逻辑删除，MyBatis-Plus remove 即物理删）
        fmsInputRelCardService.remove(new LambdaQueryWrapper<FmsInputRelCard>()
                .in(FmsInputRelCard::getInputInvoiceId, distinctIds));
        fmsInputRelCardProductService.remove(new LambdaQueryWrapper<FmsInputRelCardProduct>()
                .in(FmsInputRelCardProduct::getInputInvoiceId, distinctIds));
        fmsInputRelCardCostService.remove(new LambdaQueryWrapper<FmsInputRelCardCost>()
                .in(FmsInputRelCardCost::getInputInvoiceId, distinctIds));
        fmsInputInvoiceCardService.remove(new LambdaQueryWrapper<FmsInputInvoiceCard>()
                .in(FmsInputInvoiceCard::getInputInvoiceId, distinctIds));
        fmsInputInvoiceCardDetailService.remove(new LambdaQueryWrapper<FmsInputInvoiceCardDetail>()
                .in(FmsInputInvoiceCardDetail::getInputInvoiceId, distinctIds));

        // 清理发票原件文件关系
        sysFileService.deleteFileByObjIds(distinctIds);

        // 主表逻辑删除
        return BaseResult.ofSuccess(removeByIds(distinctIds));
    }

    /**
     * 采购订单删除校验（供采购订单删除使用）
     * 关联的进项发票中存在已收票/部分收票（已收票金额大于0）的，阻断删除
     *
     * @param purchaseOrderIds 采购订单id列表
     */
    public void doCheckRemoveByPurchaseOrderIds(List<Long> purchaseOrderIds) {
        List<FmsInputInvoice> fmsInputInvoices =
                listRelAndSourceInvoices(purchaseOrderIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        boolean hasReceiptedInvoice = fmsInputInvoices.stream().anyMatch(f -> f.getInvoicedAmount() != null
                && f.getInvoicedAmount().compareTo(BigDecimal.ZERO) > 0);
        if (hasReceiptedInvoice) {
            throw new ServiceException(BusinessCenterErrorCode.PURCHASE_ORDER_REL_INPUT_INVOICE_CANNOT_DELETE);
        }
    }

    /**
     * 采购订单删除后级联删除未收票的关联进项发票（供采购订单删除使用，调用方需已通过 doCheckRemoveByPurchaseOrderIds 校验）
     *
     * @param purchaseOrderIds 采购订单id列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeForPurchaseOrderDelete(List<Long> purchaseOrderIds) {
        List<FmsInputInvoice> fmsInputInvoices =
                listRelAndSourceInvoices(purchaseOrderIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        // 仅未收票（已收票金额为0）的进项发票随采购订单删除
        List<Long> removeInvoiceIds = fmsInputInvoices.stream()
                .filter(f -> f.getInvoicedAmount() == null || f.getInvoicedAmount().compareTo(BigDecimal.ZERO) == 0)
                .map(FmsInputInvoice::getInvoiceId).distinct().collect(Collectors.toList());
        if (CollUtil.isEmpty(removeInvoiceIds)) {
            return;
        }
        delete(removeInvoiceIds);
    }

    /**
     * 查询单据直接关联（relOrderId）与作为生成来源（sourceOrderId）的进项发票，按发票id去重
     * 未删除数据由 @TableLogic 自动过滤
     *
     * @param orderIds  单据id列表
     * @param orderType 单据类型
     * @return 关联的进项发票列表
     */
    private List<FmsInputInvoice> listRelAndSourceInvoices(List<Long> orderIds, Integer orderType) {
        if (CollUtil.isEmpty(orderIds)) {
            return Collections.emptyList();
        }
        List<FmsInputInvoice> relInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getRelOrderId, orderIds)
                .eq(FmsInputInvoice::getRelOrderType, orderType));
        List<FmsInputInvoice> sourceInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getSourceOrderId, orderIds)
                .eq(FmsInputInvoice::getSourceOrderType, orderType));
        Map<Long, FmsInputInvoice> invoiceMap = new LinkedHashMap<>();
        Stream.of(relInvoices, sourceInvoices).flatMap(List::stream)
                .forEach(i -> invoiceMap.putIfAbsent(i.getInvoiceId(), i));
        return new ArrayList<>(invoiceMap.values());
    }

    /**
     * 组装进项发票内容块（关联单据卡片 + 产品明细 + 费用明细 + 开票卡片 + 开票明细行）
     * 新增与修改共用，保证两处组装逻辑一致；组装结果追加到传入的收集列表，由调用方统一落库
     *
     * @param inputInvoiceId     进项发票id
     * @param relCardVo          关联单据卡片入参
     * @param user               当前用户
     * @param relCards           关联单据卡片收集列表
     * @param relCardProducts    产品明细收集列表
     * @param relCardCosts       费用明细收集列表
     * @param invoiceCards       开票卡片收集列表
     * @param invoiceCardDetails 开票明细行收集列表
     */
    private void buildInputContentBlock(Long inputInvoiceId,
                                        FmsInputRelCardAddVo relCardVo,
                                        SecurityUserInfo user,
                                        List<FmsInputRelCard> relCards,
                                        List<FmsInputRelCardProduct> relCardProducts,
                                        List<FmsInputRelCardCost> relCardCosts,
                                        List<FmsInputInvoiceCard> invoiceCards,
                                        List<FmsInputInvoiceCardDetail> invoiceCardDetails) {
        FmsInputRelCard relCard = new FmsInputRelCard();

        long inputRelCardId = IdWorker.getId();
        relCard.setId(inputRelCardId);
        relCard.setInputInvoiceId(inputInvoiceId);
        relCard.setFeeMergeProduct(relCardVo.getFeeMergeProduct());
        relCard.setAllocationRule(relCardVo.getAllocationRule());
        relCard.setOrgId(user.getOrgId());
        relCards.add(relCard);


        List<FmsInputRelCardAddVo.FmsInputRelCardProductAddVo> productAddVos = relCardVo.getProductItemList();
        if (CollUtil.isNotEmpty(productAddVos)) {
            for (FmsInputRelCardAddVo.FmsInputRelCardProductAddVo vo : productAddVos) {
                FmsInputRelCardProduct newProductEntity = new FmsInputRelCardProduct();
                newProductEntity.setId(IdWorker.getId());
                newProductEntity.setInputInvoiceId(inputInvoiceId);
                newProductEntity.setOrderCardId(inputRelCardId);
                newProductEntity.setSourceOrderId(relCardVo.getRelOrderId());

                newProductEntity.setProductId(vo.getPdId());
                newProductEntity.setPdCode(vo.getPdCode());
                newProductEntity.setPdCnName(vo.getPdCnName());
                newProductEntity.setPdEnName(vo.getPdEnName());
                newProductEntity.setSpecsCnName(vo.getSpecsCnName());
                newProductEntity.setSpecsEnName(vo.getSpecsEnName());
                newProductEntity.setPdCnModel(vo.getPdCnModel());
                newProductEntity.setPdEnModel(vo.getPdEnModel());
                newProductEntity.setMeterUnitName(vo.getMeterUnitName());
                newProductEntity.setMeterUnitSymbol(vo.getMeterUnitSymbol());
                newProductEntity.setStandardCount(vo.getStandardCount());
                newProductEntity.setGiveawayCount(vo.getGiveawayCount());
                newProductEntity.setPdUnitPrice(vo.getPdUnitPrice());
                newProductEntity.setPdAmount(vo.getPdAmount());
                newProductEntity.setPdBaseCurrencyAmount(vo.getPdBaseCurrencyAmount());
                newProductEntity.setPdBaseCurrencyUnitAmount(vo.getPdBaseCurrencyUnitAmount());
                newProductEntity.setSort(vo.getSort());

                newProductEntity.setOrgId(user.getOrgId());

                relCardProducts.add(newProductEntity);
            }
        }
        List<FmsInputRelCardAddVo.FmsInputRelCardCostAddVo> costAddVos = relCardVo.getSourceFeeList();
        if (CollUtil.isNotEmpty(costAddVos)) {
            for (FmsInputRelCardAddVo.FmsInputRelCardCostAddVo vo : costAddVos) {
                FmsInputRelCardCost newCostEntity = new FmsInputRelCardCost();
                newCostEntity.setId(IdWorker.getId());
                newCostEntity.setInputInvoiceId(inputInvoiceId);
                newCostEntity.setOrderCardId(inputRelCardId);
                newCostEntity.setSourceOrderId(relCardVo.getRelOrderId());

                newCostEntity.setCostId(vo.getCostId());
                newCostEntity.setCostName(vo.getCostName());
                newCostEntity.setCostEnName(vo.getCostEnName());
                newCostEntity.setCostAmount(vo.getCostAmount());
                newCostEntity.setCurrencyId(vo.getCurrencyId());
                newCostEntity.setCurrencyName(vo.getCurrencyName());
                newCostEntity.setCostBaseCurrencyAmount(vo.getCostBaseCurrencyAmount());
                newCostEntity.setSort(vo.getSort());

                newCostEntity.setOrgId(user.getOrgId());
                relCardCosts.add(newCostEntity);
            }
        }
        List<FmsInputRelCardAddVo.FmsInputInvoiceCardAddVo> invoiceCardAddVos = relCardVo.getInvoiceCardList();

        if (CollUtil.isNotEmpty(invoiceCardAddVos)) {
            for (FmsInputRelCardAddVo.FmsInputInvoiceCardAddVo cardVo : invoiceCardAddVos) {
                FmsInputInvoiceCard newInvoiceCardEntity = new FmsInputInvoiceCard();

                long invoiceCardId = IdWorker.getId();
                newInvoiceCardEntity.setId(invoiceCardId);
                newInvoiceCardEntity.setInputInvoiceId(inputInvoiceId);
                newInvoiceCardEntity.setOrderCardId(inputRelCardId);
                newInvoiceCardEntity.setSourceOrderId(relCardVo.getRelOrderId());

                newInvoiceCardEntity.setEmptySize(cardVo.getEmptySize());
                newInvoiceCardEntity.setTotalAmount(cardVo.getTotalAmount());
                newInvoiceCardEntity.setTotalTaxAmount(cardVo.getTotalTaxAmount());
                newInvoiceCardEntity.setTotalPriceTaxAmount(cardVo.getTotalPriceTaxAmount());
                newInvoiceCardEntity.setSort(cardVo.getSort());
                newInvoiceCardEntity.setOrgId(user.getOrgId());
                newInvoiceCardEntity.setTenantId(user.getTenantId());
                invoiceCards.add(newInvoiceCardEntity);

                List<FmsInputRelCardAddVo.FmsInputInvoiceCardDetailAddVo> detailAddVos = cardVo.getInvoiceItemDetailList();
                if (CollUtil.isNotEmpty(detailAddVos)) {
                    for (FmsInputRelCardAddVo.FmsInputInvoiceCardDetailAddVo detailVo : detailAddVos) {
                        FmsInputInvoiceCardDetail newInvoiceCardDetailEntity = new FmsInputInvoiceCardDetail();
                        newInvoiceCardDetailEntity.setId(IdWorker.getId());
                        newInvoiceCardDetailEntity.setInputInvoiceId(inputInvoiceId);
                        newInvoiceCardDetailEntity.setOrderCardId(inputRelCardId);
                        newInvoiceCardDetailEntity.setSourceOrderId(relCardVo.getRelOrderId());
                        newInvoiceCardDetailEntity.setInvoiceCardId(invoiceCardId);

                        newInvoiceCardDetailEntity.setInvoiceItemName(detailVo.getInvoiceItemName());
                        newInvoiceCardDetailEntity.setInvoiceUnit(detailVo.getInvoiceUnit());
                        newInvoiceCardDetailEntity.setInvoiceCount(detailVo.getInvoiceCount());
                        newInvoiceCardDetailEntity.setInvoiceUnitPrice(detailVo.getInvoiceUnitPrice());
                        newInvoiceCardDetailEntity.setIsManualPrice(detailVo.getIsManualPrice());
                        newInvoiceCardDetailEntity.setInvoiceUnitPricePointTwo(detailVo.getInvoiceUnitPricePointTwo());
                        newInvoiceCardDetailEntity.setBaseDataId(detailVo.getBaseDataId());
                        newInvoiceCardDetailEntity.setTaxRate(detailVo.getTaxRate());
                        newInvoiceCardDetailEntity.setTaxRateCnName(detailVo.getTaxRateCnName());
                        newInvoiceCardDetailEntity.setTaxAmount(detailVo.getTaxAmount());
                        newInvoiceCardDetailEntity.setTotalPriceTax(detailVo.getTotalPriceTax());
                        newInvoiceCardDetailEntity.setTotalAmount(detailVo.getTotalAmount());
                        newInvoiceCardDetailEntity.setSort(detailVo.getSort());

                        newInvoiceCardDetailEntity.setOrgId(user.getOrgId());
                        newInvoiceCardDetailEntity.setTenantId(user.getTenantId());
                        invoiceCardDetails.add(newInvoiceCardDetailEntity);
                    }
                }
            }
        }
    }

    /**
     * 进项发票生成开票通知单前置校验
     * 校验失败直接抛业务异常（由全局异常处理器返回错误码+提示语）：
     * 1. 供货商不一致 → 阻断提示
     * 2. 必填开票信息不一致 → 阻断提示
     * 3. 关联销售订单报关状态不一致 → 返回 70796，前端识别后弹二次确认框，用户确认后调用生成接口传 ignoreDeclareCustomsInconsistent=true 合并生成
     *
     * @param invoiceIds 进项发票id列表
     */
    public void generateInvoiceNotificationCheck(List<Long> invoiceIds) {
        if (CollUtil.isEmpty(invoiceIds)) {
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        List<FmsInputInvoice> invoiceList = baseMapper.selectByIds(invoiceIds);
        if (CollUtil.isEmpty(invoiceList) || invoiceList.size() != invoiceIds.size()) {
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        if (!isSupplierConsistent(invoiceList)) {
            throw new ServiceException(FmsErrorCode.INPUT_INVOICE_NOTIFICATION_SUPPLIER_NOT_CONSISTENT);
        }
        if (!isInvoiceInfoConsistent(invoiceList)) {
            throw new ServiceException(FmsErrorCode.INPUT_INVOICE_NOTIFICATION_INFO_NOT_CONSISTENT);
        }
//        if (!isDeclareCustomsConsistent(invoiceList)) {
//            throw new ServiceException(FmsErrorCode.INPUT_INVOICE_NOTIFICATION_DECLARE_CUSTOMS_NOT_CONSISTENT);
//        }
    }

    /**
     * 进项发票生成开票通知单
     * 根据进项发票id加载发票数据（主表 + 开票内容块），组装为开票通知单生成入参后
     * 调用开票通知单服务完成通知单入库（通知单由进项发票生成而来）
     * 关联销售订单报关状态不一致时，需前端先调前置校验接口弹二次确认框，用户确认后带 ignoreDeclareCustomsInconsistent=true 合并生成
     *
     * @param reqVo 进项发票id列表、是否确认报关状态不一致仍合并生成
     * @return 生成的开票通知单id
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> generateInvoiceNotification(FmsGenerateInvoiceNotificationReqVo reqVo) {
        List<Long> invoiceIds = reqVo.getInvoiceIds();
        List<FmsInputInvoice> invoiceList = baseMapper.selectByIds(invoiceIds);
        if (CollUtil.isEmpty(invoiceList) || invoiceList.size() != invoiceIds.size()) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 前置校验（报关状态不一致在用户二次确认后允许合并生成）
        BaseResult<Boolean> checkResult = generateNotificationCheck(invoiceList, Boolean.TRUE.equals(reqVo.getIgnoreDeclareCustomsInconsistent()));
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFail(checkResult.getCode(), checkResult.getMsg());
        }

        Map<Long, FmsInputInvoice> invoiceMap = invoiceList.stream().collect(Collectors.toMap(FmsInputInvoice::getInvoiceId, Function.identity()));

        // ========== 1.加载开票内容块（源单卡片 + 产品/费用 + 开票明细卡片/明细行）==========
        List<FmsInputRelCardAddVo> relCardAddVos = new ArrayList<>();
        List<FmsInputRelCard> relCards = fmsInputRelCardService.getCardByInvoiceIds(invoiceIds);
        for (FmsInputRelCard relCard : relCards) {
            FmsInputInvoice currentInputInvoice = invoiceMap.get(relCard.getInputInvoiceId());
            FmsInputRelCardAddVo blockVo = new FmsInputRelCardAddVo();
            // 块头relOrder信息取自主表（新增时块与发票1:1，relOrder信息冗余在主表上）
            blockVo.setRelOrderId(currentInputInvoice.getRelOrderId());
            blockVo.setRelOrderCode(currentInputInvoice.getRelOrderCode());
            blockVo.setRelOrderVersion(currentInputInvoice.getRelOrderVersion());
            blockVo.setRelOrderCreateBy(currentInputInvoice.getRelOrderCreateBy());
            blockVo.setRelOrderCreateName(currentInputInvoice.getRelOrderCreateName());
            blockVo.setRelOrderAmount(currentInputInvoice.getRelOrderAmount());
            blockVo.setRelOrderCurrency(currentInputInvoice.getRelOrderCurrency());
            blockVo.setRelBaseCurrencyAmount(currentInputInvoice.getRelBaseCurrencyAmount());
            blockVo.setRelBaseCurrency(currentInputInvoice.getRelBaseCurrency());
            // 分摊配置继承进项发票源卡片
            blockVo.setFeeMergeProduct(relCard.getFeeMergeProduct());
            blockVo.setAllocationRule(relCard.getAllocationRule());

            // 卡片产品
            List<FmsInputRelCardAddVo.FmsInputRelCardProductAddVo> productAddVos = new ArrayList<>();
            for (FmsInputRelCardProduct product : fmsInputRelCardProductService.getProductByCardId(relCard.getId())) {
                FmsInputRelCardAddVo.FmsInputRelCardProductAddVo productAddVo = new FmsInputRelCardAddVo.FmsInputRelCardProductAddVo();
                BeanUtil.copyProperties(product, productAddVo);
                productAddVos.add(productAddVo);
            }
            blockVo.setProductItemList(productAddVos);

            // 卡片费用
            List<FmsInputRelCardAddVo.FmsInputRelCardCostAddVo> costAddVos = new ArrayList<>();
            for (FmsInputRelCardCost cost : fmsInputRelCardCostService.getCostByCardId(relCard.getId())) {
                FmsInputRelCardAddVo.FmsInputRelCardCostAddVo costAddVo = new FmsInputRelCardAddVo.FmsInputRelCardCostAddVo();
                BeanUtil.copyProperties(cost, costAddVo);
                costAddVos.add(costAddVo);
            }
            blockVo.setSourceFeeList(costAddVos);

            // 开票明细卡片 + 明细行
            List<FmsInputRelCardAddVo.FmsInputInvoiceCardAddVo> invoiceCardAddVos = new ArrayList<>();
            List<FmsInputInvoiceCard> invoiceCards = fmsInputInvoiceCardService.list(new LambdaQueryWrapper<FmsInputInvoiceCard>()
                    .eq(FmsInputInvoiceCard::getOrderCardId, relCard.getId()));
            for (FmsInputInvoiceCard invoiceCard : invoiceCards) {
                FmsInputRelCardAddVo.FmsInputInvoiceCardAddVo cardAddVo = new FmsInputRelCardAddVo.FmsInputInvoiceCardAddVo();
                BeanUtil.copyProperties(invoiceCard, cardAddVo);
                List<FmsInputRelCardAddVo.FmsInputInvoiceCardDetailAddVo> detailAddVos = new ArrayList<>();
                List<FmsInputInvoiceCardDetail> invoiceCardDetails = fmsInputInvoiceCardDetailService.list(
                        new LambdaQueryWrapper<FmsInputInvoiceCardDetail>()
                                .eq(FmsInputInvoiceCardDetail::getInvoiceCardId, invoiceCard.getId()));
                for (FmsInputInvoiceCardDetail detail : invoiceCardDetails) {
                    FmsInputRelCardAddVo.FmsInputInvoiceCardDetailAddVo detailAddVo = new FmsInputRelCardAddVo.FmsInputInvoiceCardDetailAddVo();
                    BeanUtil.copyProperties(detail, detailAddVo);
                    detailAddVos.add(detailAddVo);
                }
                cardAddVo.setInvoiceItemDetailList(detailAddVos);
                invoiceCardAddVos.add(cardAddVo);
            }
            blockVo.setInvoiceCardList(invoiceCardAddVos);
            relCardAddVos.add(blockVo);
        }

        // ========== 2.组装新增页参数形态，调用开票通知单服务生成并入库 ==========
        FmsInputInvoiceUpsertVo insertVo = new FmsInputInvoiceUpsertVo();
        FmsInputInvoiceUpsertBaseVo base = new FmsInputInvoiceUpsertBaseVo();
        BeanUtil.copyProperties(invoiceList.get(0), base);
        insertVo.setBase(base);
        insertVo.setSourceCardList(relCardAddVos);
        return invoiceNotificationService.generateInvoiceNotificationFromInputInvoice(insertVo);
    }

    /**
     * 进项发票生成开票通知单前置校验
     * 1. 单据类型必须是采购订单
     * 2. 对应的供货商id必须一致
     * 3. 必填开票信息必须一致
     * 4. 关联销售订单报关状态必须一致（前端二次确认后带 ignoreDeclareCustomsInconsistent=true 可跳过该项合并生成）
     * 5. 单据必须是未开票或者部分开票
     * 6. 单据不能是冻结中
     *
     * @param invoiceList                      勾选的进项发票
     * @param ignoreDeclareCustomsInconsistent 是否忽略报关状态不一致（二次确认后为true）
     * @return 校验结果（失败时返回对应错误码）
     */
    private BaseResult<Boolean> generateNotificationCheck(List<FmsInputInvoice> invoiceList, boolean ignoreDeclareCustomsInconsistent) {
        // 1. 单据类型必须是采购订单
        boolean allPurchaseOrder = invoiceList.stream()
                .allMatch(invoice -> BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(invoice.getRelOrderType()));
        if (!allPurchaseOrder) {
            return BaseResult.ofFail(FmsErrorCode.INPUT_INVOICE_NOTIFICATION_ONLY_PURCHASE_ORDER);
        }

        if (invoiceList.size() > 1) {
            // 2. 对应的供货商id必须一致
            if (!isSupplierConsistent(invoiceList)) {
                return BaseResult.ofFail(FmsErrorCode.INPUT_INVOICE_NOTIFICATION_SUPPLIER_NOT_CONSISTENT);
            }

            // 3. 必填开票信息必须一致（发票类型、开票名称、纳税人识别号、开户行名称、开户行账号），取第一条作为基准
            if (!isInvoiceInfoConsistent(invoiceList)) {
                return BaseResult.ofFail(FmsErrorCode.INPUT_INVOICE_NOTIFICATION_INFO_NOT_CONSISTENT);
            }

            // 4. 关联销售订单报关状态必须一致，前端二次确认后允许合并生成
            if (!ignoreDeclareCustomsInconsistent && !isDeclareCustomsConsistent(invoiceList)) {
                return BaseResult.ofFail(FmsErrorCode.INPUT_INVOICE_NOTIFICATION_DECLARE_CUSTOMS_NOT_CONSISTENT);
            }
        }

        // 5. 单据必须是未开票或者部分开票（源采购订单的开票状态）
        List<Long> relOrderIds = invoiceList.stream().map(FmsInputInvoice::getRelOrderId).collect(Collectors.toList());
        List<BizPurchaseOrderBase> orderBases = purchaseOrderService.listByIds(relOrderIds);
        boolean allInvoicable = orderBases.stream()
                .allMatch(order -> !ObjectUtil.equals(order.getInvoiceStatus(), 3L));
        if (!allInvoicable) {
            return BaseResult.ofFail(FmsErrorCode.INPUT_INVOICE_NOTIFICATION_ALREADY_INVOICED);
        }

        // 6. 单据不能是冻结中
        boolean anyFrozen = invoiceList.stream().anyMatch(invoice -> Boolean.TRUE.equals(invoice.getOrderFreezeStatus()));
        if (anyFrozen) {
            return BaseResult.ofFail(FmsErrorCode.INPUT_INVOICE_NOTIFICATION_ORDER_FREEZE);
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 进项发票对应的供货商是否一致
     *
     * @param invoiceList 勾选的进项发票
     * @return true-一致
     */
    private boolean isSupplierConsistent(List<FmsInputInvoice> invoiceList) {
        return invoiceList.stream().map(FmsInputInvoice::getBusinessPartnerId).distinct().count() <= 1;
    }

    /**
     * 进项发票必填开票信息是否一致（发票类型、开票名称、纳税人识别号、开户行名称、开户行账号），取第一条作为基准
     * <p>
     * 任一方的字段为空（String 为空串或 null、发票类型为 null）时跳过该字段比较，仅双方都有值时比较是否相同
     *
     * @param invoiceList 勾选的进项发票
     * @return true-一致
     */
    private boolean isInvoiceInfoConsistent(List<FmsInputInvoice> invoiceList) {
        FmsInputInvoice base = invoiceList.get(0);
        return invoiceList.stream()
                .skip(1)
                .allMatch(item ->
                        isSameOrEitherEmpty(base.getBillType(), item.getBillType())
                                && isSameOrEitherEmpty(base.getBillingName(), item.getBillingName())
                                && isSameOrEitherEmpty(base.getTaxpayerNo(), item.getTaxpayerNo())
                                && isSameOrEitherEmpty(base.getDepositBankName(), item.getDepositBankName())
                                && isSameOrEitherEmpty(base.getDepositBankAccount(), item.getDepositBankAccount()));
    }

    /**
     * 发票类型一致性比较：任一方为 null 则跳过该字段（视为一致），双方都有值时按值比较
     */
    private boolean isSameOrEitherEmpty(Integer baseValue, Integer itemValue) {
        return baseValue == null || itemValue == null || Objects.equals(baseValue, itemValue);
    }

    /**
     * 字符串开票信息一致性比较：任一方为空串或 null 则跳过该字段（视为一致），双方都有值时按值比较
     */
    private boolean isSameOrEitherEmpty(String baseValue, String itemValue) {
        return StrUtil.isEmpty(baseValue) || StrUtil.isEmpty(itemValue) || Objects.equals(baseValue, itemValue);
    }

    /**
     * 进项发票关联销售订单报关状态是否一致（仅采购订单类型的进项发票存在报关状态，其它类型视为一致）
     * 口径与进项发票列表一致：进项发票关联采购订单 → 出口订单（sale_order_type=13）交易信息按订单聚合取最大值（MAX）；
     * 未关联出口订单、无交易信息或报关状态为空时，跳过该张进项发票的状态比较
     *
     * @param invoiceList 勾选的进项发票
     * @return true-一致
     */
    private boolean isDeclareCustomsConsistent(List<FmsInputInvoice> invoiceList) {
        boolean allPurchaseOrder = invoiceList.stream()
                .allMatch(invoice -> BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(invoice.getRelOrderType()));
        if (!allPurchaseOrder) {
            return true;
        }

        // 采购订单 → 出口订单（sale_order_type=13）
        List<Long> relOrderIds = invoiceList.stream().map(FmsInputInvoice::getRelOrderId).distinct().collect(Collectors.toList());
        Map<Long, BizPurchaseOrderBase> orderMap = purchaseOrderService.listByIds(relOrderIds).stream()
                .collect(Collectors.toMap(BizPurchaseOrderBase::getOrderId, Function.identity()));
        List<Long> exportOrderIds = orderMap.values().stream()
                .filter(order -> BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(order.getSaleOrderType()))
                .map(BizPurchaseOrderBase::getSaleOrderId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        // 出口订单交易信息按订单聚合报关状态（一个订单多条交易取或），等价于列表页 MAX(is_declare_customs)
        Map<Long, Boolean> declareCustomsMap = CollUtil.isEmpty(exportOrderIds) ? Collections.emptyMap()
                : exportOrderTradeService.list(new LambdaQueryWrapper<BizExportOrderTrade>()
                        .select(BizExportOrderTrade::getExportOdId, BizExportOrderTrade::getDeclareCustoms)
                        .in(BizExportOrderTrade::getExportOdId, exportOrderIds)).stream()
                .filter(trade -> ObjectUtil.isNotNull(trade.getDeclareCustoms()))
                .collect(Collectors.toMap(BizExportOrderTrade::getExportOdId, BizExportOrderTrade::getDeclareCustoms, Boolean::logicalOr));

        // 逐张进项发票取报关状态，仅比较有值的状态
        Set<Boolean> declareCustomsSet = invoiceList.stream()
                .map(invoice -> {
                    BizPurchaseOrderBase order = orderMap.get(invoice.getRelOrderId());
                    if (ObjectUtil.isNull(order)
                            || !BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(order.getSaleOrderType())
                            || ObjectUtil.isNull(order.getSaleOrderId())) {
                        return null;
                    }
                    return declareCustomsMap.get(order.getSaleOrderId());
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return declareCustomsSet.size() <= 1;
    }

    /**
     * 进项发票详情(查看)
     *
     * @param invoiceId 进项发票id
     * @return 进项发票详情对象
     */
    public BaseResult<FmsInputInvoiceViewDetailResp> viewDetail(Long invoiceId) {
        FmsInputInvoiceViewDetailResp detailResp = new FmsInputInvoiceViewDetailResp();
        // 获取基本信息
        FmsInputInvoice invoice = baseMapper.selectById(invoiceId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (ObjectUtil.isNull(invoice) || !Objects.equals(invoice.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        FmsInputInvoiceViewBaseVo viewBaseInfo = new FmsInputInvoiceViewBaseVo();
        BeanUtil.copyProperties(invoice, viewBaseInfo);
        // 单据日期和单据状态（口径与列表 getInvoicePage 一致：取源单信息，报销单取创建时间/审批状态）
        Integer relOrderType = invoice.getRelOrderType();
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(relOrderType)) {
            BizPurchaseOrderBase orderBase = purchaseOrderService.getById(invoice.getRelOrderId());
            if (ObjectUtil.isNotNull(orderBase)) {
                viewBaseInfo.setBillDate(orderBase.getOrderDate());
                viewBaseInfo.setBillStatus(orderBase.getOrderStatus());
                viewBaseInfo.setInvoiceStatus(orderBase.getInvoiceStatus());
            }
        } else if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(relOrderType)) {
            WmsSettlementBase settlementBase = settlementBaseService.getById(invoice.getRelOrderId());
            if (ObjectUtil.isNotNull(settlementBase)) {
                viewBaseInfo.setBillDate(settlementBase.getBillDate());
                viewBaseInfo.setBillStatus(settlementBase.getBillStatus());
                viewBaseInfo.setInvoiceStatus(settlementBase.getInvoicingStatus());
            }
        } else if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(relOrderType)) {
            FmsPaymentApplyBillBase paymentApplyBill = paymentApplyBillService.getById(invoice.getRelOrderId());
            if (ObjectUtil.isNotNull(paymentApplyBill)) {
                viewBaseInfo.setBillDate(paymentApplyBill.getBillDate());
                viewBaseInfo.setBillStatus(paymentApplyBill.getBillStatus());
            }
        } else if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(relOrderType)
                || BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(relOrderType)) {
            FmsExpenseApply expenseApply = expenseApplyService.getById(invoice.getRelOrderId());
            if (ObjectUtil.isNotNull(expenseApply)) {
                viewBaseInfo.setBillDate(expenseApply.getCreateTime());
                viewBaseInfo.setBillStatus(expenseApply.getApplyStatus());
            }
        }
        if (ObjectUtil.isNull(viewBaseInfo.getInvoiceStatus())) {
            // 根据收票金额和本位币金额来确认状态
            BigDecimal relBaseCurrencyAmount = viewBaseInfo.getRelBaseCurrencyAmount();
            BigDecimal invoicedAmount = viewBaseInfo.getInvoicedAmount();

            // null 转0
            BigDecimal baseAmt = ObjectUtil.defaultIfNull(relBaseCurrencyAmount, BigDecimal.ZERO);
            BigDecimal invoicedAmt = ObjectUtil.defaultIfNull(invoicedAmount, BigDecimal.ZERO);

            // 已收票为0：未收票
            if (BigDecimal.ZERO.compareTo(invoicedAmt) == 0) {
                viewBaseInfo.setInvoiceStatus(1);
            } else {
                // 计算差额绝对值
                BigDecimal diff = baseAmt.subtract(invoicedAmt).abs();
                // 误差0.01以内认为全部收票
                BigDecimal tolerance = new BigDecimal("0.01");
                if (diff.compareTo(tolerance) <= 0) {
                    viewBaseInfo.setInvoiceStatus(3);
                } else {
                    viewBaseInfo.setInvoiceStatus(2);
                }
            }
        }
        detailResp.setBase(viewBaseInfo);

        // 开票内容
        FmsInputInvoiceRelCardViewVo invoiceContent = new FmsInputInvoiceRelCardViewVo();
        List<FmsInputRelCard> card = fmsInputRelCardService.getCardByInvoiceId(invoiceId);
        if (!CollUtil.isNotEmpty(card) || card.size() > 1) {
            return BaseResult.ofFail(FmsErrorCode.FMS_INPUT_INVOICE_REL_CONTENT_ABNORMAL);
        }
        FmsInputRelCard relCard = card.get(0);
        invoiceContent.setFeeMergeProduct(relCard.getFeeMergeProduct());
        invoiceContent.setAllocationRule(relCard.getAllocationRule());

        // 产品信息
        List<FmsInputRelCardProduct> cardProducts = fmsInputRelCardProductService.getProductByCardId(relCard.getId());
        List<FmsInputInvoiceProductVo> productList = cardProducts.stream().map(cardProduct -> {
            FmsInputInvoiceProductVo productVo = new FmsInputInvoiceProductVo();
            BeanUtil.copyProperties(cardProduct, productVo);
            return productVo;
        }).collect(Collectors.toList());
        invoiceContent.setProductItemList(productList);
        // 费用信息
        List<FmsInputRelCardCost> cardCosts = fmsInputRelCardCostService.getCostByCardId(relCard.getId());
        List<FmsInputInvoiceCostVo> costList = cardCosts.stream().map(cardCost -> {
            FmsInputInvoiceCostVo costVo = new FmsInputInvoiceCostVo();
            BeanUtil.copyProperties(cardCost, costVo);
            return costVo;
        }).collect(Collectors.toList());
        invoiceContent.setSourceFeeList(costList);

        // 开票明细
        List<FmsInputInvoiceCard> invoiceCards = fmsInputInvoiceCardService.getInvoiceCardByCardId(relCard.getId());
        List<FmsInputInvoiceCardDetail> invoiceCardDetails = fmsInputInvoiceCardDetailService.getInvoiceCardDetailByCardId(relCard.getId());
        Map<Long, List<FmsInputInvoiceCardDetail>> invoiceCardMap = invoiceCardDetails.stream().collect(Collectors.groupingBy(FmsInputInvoiceCardDetail::getInvoiceCardId));
        List<FmsInputInvoiceInvoiceCardVo> invoiceCardList = invoiceCards.stream().map(invoiceCard -> {
            FmsInputInvoiceInvoiceCardVo invoiceCardVo = new FmsInputInvoiceInvoiceCardVo();
            BeanUtil.copyProperties(invoiceCard, invoiceCardVo);
            List<FmsInputInvoiceCardDetail> detailList = invoiceCardMap.get(invoiceCard.getId());
            if (CollUtil.isNotEmpty(detailList)) {
                List<FmsInputInvoiceItemVo> items = detailList.stream().map(detail -> {
                    FmsInputInvoiceItemVo detailVo = new FmsInputInvoiceItemVo();
                    BeanUtil.copyProperties(detail, detailVo);
                    return detailVo;
                }).collect(Collectors.toList());
                invoiceCardVo.setInvoiceItemDetailList(items);
            }
            return invoiceCardVo;
        }).collect(Collectors.toList());
        invoiceContent.setInvoiceCardList(invoiceCardList);
        detailResp.setSourceCardList(invoiceContent);

        // 付款记录 (关联单据下推的付款单编号) 【注：此处由于付款单和付款申请单红冲逻辑 记录不够清晰，无法获取到正常的数据，和产品沟通后决定暂时屏蔽掉】
//        List<FmsInputInvoicePaymentRecordVo> paymentRecordList = buildPaymentRecord(invoice.getRelOrderId(), invoice.getRelOrderType());
        detailResp.setPaymentRecordList(new ArrayList<>());

        // 发票存根
        List<FmsOutputInvoiceStubViewVo> outputStubs = fmsInvoiceStubService.getRelInvoiceStubBySaleOrderId(invoiceId, BizSourceBillTypeEnum.INPUT_INVOICE.getValue(),
                invoice.getRelOrderId(), invoice.getRelOrderType(), viewBaseInfo.getSource());
        List<FmsInputInvoiceStubViewVo> relInvoiceStub = outputStubs.stream().map(stub -> {
            FmsInputInvoiceStubViewVo stubVo = new FmsInputInvoiceStubViewVo();
            BeanUtil.copyProperties(stub, stubVo);
            return stubVo;
        }).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(relInvoiceStub)) {
            // 查看本单的核销明细
            List<Long> invoiceSubIds = relInvoiceStub.stream().map(FmsInputInvoiceStubViewVo::getInvoiceStubId).collect(Collectors.toList());
            List<FmsInvoiceStubWriteOffDetail> relInvoiceStubForView = fmsInvoiceStubWriteOffDetailService.getRelInvoiceStubForView(invoiceSubIds, invoiceId,
                    BizSourceBillTypeEnum.INPUT_INVOICE.getValue(), SecurityUtil.getUser().getOrgId(), viewBaseInfo.getSource());
            if (CollUtil.isNotEmpty(relInvoiceStubForView)) {
                Map<Long, List<FmsInvoiceStubWriteOffDetail>> invoiceStubDetailMap = relInvoiceStubForView.stream().collect(Collectors.groupingBy(FmsInvoiceStubWriteOffDetail::getInvoiceStubId));
                for (FmsInputInvoiceStubViewVo stubViewVo : relInvoiceStub) {
                    List<FmsInvoiceStubWriteOffDetail> writeOffDetails = invoiceStubDetailMap.get(stubViewVo.getInvoiceStubId());
                    if (CollUtil.isNotEmpty(writeOffDetails)) {
                        List<FmsInputInvoiceStubViewVo.FmsInvoiceStubWriteOffItem> writeOffItemList = writeOffDetails.stream().map(writeOffDetail -> {
                            FmsInputInvoiceStubViewVo.FmsInvoiceStubWriteOffItem writeOffItem = new FmsInputInvoiceStubViewVo.FmsInvoiceStubWriteOffItem();
                            writeOffItem.setWriteOffDetailId(writeOffDetail.getWriteOffDetailId());
                            writeOffItem.setSourceOrderId(writeOffDetail.getSourceOrderId());
                            writeOffItem.setSourceOrderCode(writeOffDetail.getSourceOrderCode());
                            writeOffItem.setSourceOrderType(writeOffDetail.getSourceOrderType());
                            writeOffItem.setWriteOffAmount(writeOffDetail.getWriteOffAmount());
                            writeOffItem.setWriteOffUser(writeOffDetail.getOperatorName());
                            writeOffItem.setWriteOffTime(writeOffDetail.getWriteOffDate());
                            return writeOffItem;
                        }).collect(Collectors.toList());
                        stubViewVo.setWriteOffSaveDTOs(writeOffItemList);
                    }

                    // ========== 取最近一次核销人、核销时间 start ==========
                    Optional<FmsInvoiceStubWriteOffDetail> latestOpt = writeOffDetails.stream()
                            // 只有效核销，操作人id不为空
                            .filter(detail -> Objects.equals(detail.getStatus(), 1) && detail.getOperatorId() != null)
                            .max(Comparator.comparing(FmsInvoiceStubWriteOffDetail::getWriteOffDate,
                                    Comparator.nullsLast(Comparator.naturalOrder())));
                    if (latestOpt.isPresent()) {
                        FmsInvoiceStubWriteOffDetail latest = latestOpt.get();
                        stubViewVo.setWriteOffUser(latest.getOperatorName());
                        stubViewVo.setWriteOffTime(latest.getWriteOffDate());
                    }
                }
            }
        }
        detailResp.setInvoiceStubList(relInvoiceStub);

        return BaseResult.ofSuccess(detailResp);
    }

    /**
     * 此方法 逻辑不完善，后续处理，不删除，不调用
     *
     * @param relOrderId
     * @param relOrderType
     * @return
     */
    private List<FmsInputInvoicePaymentRecordVo> buildPaymentRecord(Long relOrderId, Integer relOrderType) {
        if (relOrderType.equals(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            // 采购订单——付款申请单——付款单（已完成）
            // 查询当前采购订单生成的付款申请单id合计
            List<BizPurchasePaymentListVo> applyAndPaymentByPurchaseId = paymentApplyBillService.getApplyAndPaymentByPurchaseId(Collections.singletonList(relOrderId));
            // 查询付款申请单idlist内对应的付款单信息
            if (CollUtil.isNotEmpty(applyAndPaymentByPurchaseId)) {
                List<Long> paymentApplyIds = applyAndPaymentByPurchaseId.stream().map(BizPurchasePaymentListVo::getApplyBillId).collect(Collectors.toList());
                // 获取当前采购订单对应的付款单 （此处可能包含红单、红冲单和正常单）
                List<FmsPaymentBillBase> fmsPaymentBillBases = paymentBillBaseService.selectBySourceBill(paymentApplyIds, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());

                // 获取采购订单在付款申请单中的红冲状态（用于判断红单是否需要展示）
                List<FmsApplyBillRelationOrder> relationOrderIds = paymentApplyRelationBillService.getRelationBillsByRelationOrderIds(Collections.singleton(relOrderId), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());

                // 付款申请单中该单据的红冲状态
                Map<Long, Integer> actualPaymentStatusMap = relationOrderIds.stream().collect(Collectors.toMap(FmsApplyBillRelationOrder::getBillId, FmsApplyBillRelationOrder::getActualPaymentStatus));

                return fmsPaymentBillBases.stream().map(paymentBillBase -> {
                            FmsInputInvoicePaymentRecordVo recordVo = new FmsInputInvoicePaymentRecordVo();
                            recordVo.setPaymentId(paymentBillBase.getBillId());
                            recordVo.setPaymentCode(paymentBillBase.getBillCode());
                            recordVo.setPaymentDate(paymentBillBase.getPaymentTime());
                            recordVo.setPaymentStatus(paymentBillBase.getBillStatus());
                            Boolean isRedBill = paymentBillBase.getIsRedBill();
                            // 红单（红冲）记录：只有当付款申请单中该采购订单处于红冲状态时才展示
                            // 注意：付款金额直接取付款单主表 actually_amount，不再从付款申请单关联表取申请金额，
                            //       避免付款申请单金额修改后，历史付款记录金额被错误更新
                            if (isRedBill != null && isRedBill) {
                                if (actualPaymentStatusMap.get(paymentBillBase.getSourceId()) != null && actualPaymentStatusMap.get(paymentBillBase.getSourceId()).equals(3)) {
                                    recordVo.setPaymentAmount(paymentBillBase.getActuallyAmount());
                                } else {
                                    return null;
                                }
                            } else {
                                recordVo.setPaymentAmount(paymentBillBase.getActuallyAmount());
                            }
                            recordVo.setCurrencyName(paymentBillBase.getCurrencyName());
                            recordVo.setRemark(paymentBillBase.getRemark());
                            return recordVo;
                        }).filter(Objects::nonNull)
                        .collect(Collectors.toList());
            }
        }

        if (relOrderType.equals(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue())) {
            // 物流结算单——付款申请单/费用报销单——付款单（已完成）
            List<FmsInputInvoicePaymentRecordVo> recordVos = new ArrayList<>();
            // 查询当前物流结算单生成的付款申请单id合计
            List<FmsPaymentApplyBillBaseVo> paymentApplySettlementIds = paymentApplyBillService.getPaymentApplySettlementIds(Collections.singletonList(relOrderId));
            if (CollUtil.isNotEmpty(paymentApplySettlementIds)) {
                List<Long> paymentApplyIds = paymentApplySettlementIds.stream().map(FmsPaymentApplyBillBaseVo::getBillId).collect(Collectors.toList());
                List<FmsPaymentBillBase> fmsPaymentBillBases = paymentBillBaseService.selectBySourceBill(paymentApplyIds, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
                List<FmsInputInvoicePaymentRecordVo> paymentRecordList = fmsPaymentBillBases.stream().map(paymentBillBase -> {
                    FmsInputInvoicePaymentRecordVo recordVo = new FmsInputInvoicePaymentRecordVo();
                    recordVo.setPaymentId(paymentBillBase.getBillId());
                    recordVo.setPaymentCode(paymentBillBase.getBillCode());
                    recordVo.setPaymentDate(paymentBillBase.getPaymentTime());
                    recordVo.setPaymentStatus(paymentBillBase.getBillStatus());
                    recordVo.setPaymentAmount(paymentBillBase.getActuallyAmount());
                    recordVo.setCurrencyName(paymentBillBase.getCurrencyName());
                    recordVo.setRemark(paymentBillBase.getRemark());
                    return recordVo;
                }).collect(Collectors.toList());
                recordVos.addAll(paymentRecordList);
            }
            // 查询当前物流结算单生成的费用报销单id合集
            List<FmsExpenseApply> expenseApplyList = expenseApplyService.getBaseMapper().selectList(new LambdaQueryWrapper<FmsExpenseApply>()
                    .eq(FmsExpenseApply::getBillType, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue())
                    .eq(FmsExpenseApply::getSourceBillId, relOrderId)
                    .eq(FmsExpenseApply::getSourceBillType, relOrderType));
            // 通过明细表 fms_expense_apply_item 补充查询（兼容主表 source_bill_id 为空的历史数据）
            List<Long> expenseApplyIdsFromItem = expenseApplyItemService.getBaseMapper().selectList(
                            new LambdaQueryWrapper<FmsExpenseApplyItem>()
                                    .select(FmsExpenseApplyItem::getApplyId)
                                    .eq(FmsExpenseApplyItem::getSourceBillId, relOrderId)
                                    .eq(FmsExpenseApplyItem::getSourceBillType, relOrderType))
                    .stream().map(FmsExpenseApplyItem::getApplyId).distinct().collect(Collectors.toList());
            if (CollUtil.isNotEmpty(expenseApplyIdsFromItem)) {
                List<Long> mainApplyIds = expenseApplyList.stream().map(FmsExpenseApply::getApplyId).collect(Collectors.toList());
                // 合并主表和明细表查询结果，去重后批量查询
                Set<Long> allApplyIds = new HashSet<>(mainApplyIds);
                allApplyIds.addAll(expenseApplyIdsFromItem);
                expenseApplyList = expenseApplyService.getBaseMapper().selectBatchIds(allApplyIds);
            }
            if (CollUtil.isNotEmpty(expenseApplyList)) {
                List<Long> expenseApplyIds = expenseApplyList.stream().map(FmsExpenseApply::getApplyId).collect(Collectors.toList());
                List<FmsPaymentBillBase> fmsPaymentBillBases = paymentBillBaseService.selectBySourceBill(expenseApplyIds, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
                List<FmsInputInvoicePaymentRecordVo> paymentRecordList = fmsPaymentBillBases.stream().map(paymentBillBase -> {
                    FmsInputInvoicePaymentRecordVo recordVo = new FmsInputInvoicePaymentRecordVo();
                    recordVo.setPaymentId(paymentBillBase.getBillId());
                    recordVo.setPaymentCode(paymentBillBase.getBillCode());
                    recordVo.setPaymentDate(paymentBillBase.getPaymentTime());
                    recordVo.setPaymentStatus(paymentBillBase.getBillStatus());
                    recordVo.setPaymentAmount(paymentBillBase.getActuallyAmount());
                    recordVo.setCurrencyName(paymentBillBase.getCurrencyName());
                    recordVo.setRemark(paymentBillBase.getRemark());
                    return recordVo;
                }).collect(Collectors.toList());
                recordVos.addAll(paymentRecordList);
            }
            return recordVos;
        }
        if (relOrderType.equals(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue())) {
            // 付款申请单-付款单（已完成）
            List<FmsPaymentBillBase> fmsPaymentBillBases = paymentBillBaseService.selectBySourceBill(Collections.singletonList(relOrderId), BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
            return fmsPaymentBillBases.stream().map(paymentBillBase -> {
                FmsInputInvoicePaymentRecordVo recordVo = new FmsInputInvoicePaymentRecordVo();
                recordVo.setPaymentId(paymentBillBase.getBillId());
                recordVo.setPaymentCode(paymentBillBase.getBillCode());
                recordVo.setPaymentDate(paymentBillBase.getPaymentTime());
                recordVo.setPaymentStatus(paymentBillBase.getBillStatus());
                recordVo.setPaymentAmount(paymentBillBase.getActuallyAmount());
                recordVo.setCurrencyName(paymentBillBase.getCurrencyName());
                recordVo.setRemark(paymentBillBase.getRemark());
                return recordVo;
            }).collect(Collectors.toList());
        }
        if (relOrderType.equals(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue())) {
            // 费用报销单- 付款单（已完成）
            List<FmsPaymentBillBase> fmsPaymentBillBases = paymentBillBaseService.selectBySourceBill(Collections.singletonList(relOrderId), BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
            return fmsPaymentBillBases.stream().map(paymentBillBase -> {
                FmsInputInvoicePaymentRecordVo recordVo = new FmsInputInvoicePaymentRecordVo();
                recordVo.setPaymentId(paymentBillBase.getBillId());
                recordVo.setPaymentCode(paymentBillBase.getBillCode());
                recordVo.setPaymentDate(paymentBillBase.getPaymentTime());
                recordVo.setPaymentStatus(paymentBillBase.getBillStatus());
                recordVo.setPaymentAmount(paymentBillBase.getActuallyAmount());
                recordVo.setCurrencyName(paymentBillBase.getCurrencyName());
                recordVo.setRemark(paymentBillBase.getRemark());
                return recordVo;
            }).collect(Collectors.toList());
        }
        if (relOrderType.equals(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue())) {
            // 差旅报销单-付款单（已完成）
            // 费用报销单- 付款单（已完成）
            List<FmsPaymentBillBase> fmsPaymentBillBases = paymentBillBaseService.selectBySourceBill(Collections.singletonList(relOrderId), BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());
            return fmsPaymentBillBases.stream().map(paymentBillBase -> {
                FmsInputInvoicePaymentRecordVo recordVo = new FmsInputInvoicePaymentRecordVo();
                recordVo.setPaymentId(paymentBillBase.getBillId());
                recordVo.setPaymentCode(paymentBillBase.getBillCode());
                recordVo.setPaymentDate(paymentBillBase.getPaymentTime());
                recordVo.setPaymentStatus(paymentBillBase.getBillStatus());
                recordVo.setPaymentAmount(paymentBillBase.getActuallyAmount());
                recordVo.setCurrencyName(paymentBillBase.getCurrencyName());
                recordVo.setRemark(paymentBillBase.getRemark());
                return recordVo;
            }).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    /**
     * 进项发票编辑详情(收票详情)前置校验
     * 校验所勾选的进项发票：业务伙伴一致、开票信息必填字段一致、不存在冻结单据
     *
     * @param fmsInputInvoices 进项发票列表
     * @return 校验结果
     */
    public BaseResult<Boolean> editDetailCheck(List<FmsInputInvoice> fmsInputInvoices) {
        // 所选单据必须单据类型一致
        long orderTypeCount = fmsInputInvoices.stream().map(FmsInputInvoice::getRelOrderType).distinct().count();
        if (orderTypeCount > 1) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_INVOICE_NOT_CONSISTENT);
        }
        List<Integer> orderTypeSet = fmsInputInvoices.stream().map(FmsInputInvoice::getRelOrderType).collect(Collectors.toList());

        // 业务伙伴一致，否则提示：仅支持同一业务伙伴的订单合并收票
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(orderTypeSet.get(0))
                || BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(orderTypeSet.get(0))) {
            long partnerCount = fmsInputInvoices.stream().map(FmsInputInvoice::getBusinessPartnerId).distinct().count();
            if (partnerCount > 1) {
                return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_BUSINESS_PARTNER_NOT_CONSISTENT);
            }
        }
        if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(orderTypeSet.get(0))
                || BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(orderTypeSet.get(0))) {
            long partnerCount = fmsInputInvoices.stream().map(FmsInputInvoice::getBusinessPartnerId).distinct().count();
            if (partnerCount > 1) {
                return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_BUSINESS_PARTNER_NOT_CONSISTENT);
            }
        }
        if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(orderTypeSet.get(0))) {
            long partnerNameCount = fmsInputInvoices.stream().map(FmsInputInvoice::getBusinessPartnerName).distinct().count();
            if (partnerNameCount > 1) {
                return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_BUSINESS_PARTNER_NOT_CONSISTENT);
            }
        }


        // 所勾选的进项发票开票信息中必填字段值是否一致，必填字段包含：发票类型、开票名称、纳税人识别号、开户行名称、开户行账号
        // 字段值为 null 或空字符串的不参与校验（视为没值），其余有值必须一致
        boolean allSame = isUniformIgnoreNull(fmsInputInvoices, FmsInputInvoice::getBillType)
                && isStringUniformIgnoreBlank(fmsInputInvoices, FmsInputInvoice::getBillingName)
                && isStringUniformIgnoreBlank(fmsInputInvoices, FmsInputInvoice::getTaxpayerNo)
                && isStringUniformIgnoreBlank(fmsInputInvoices, FmsInputInvoice::getDepositBankName)
                && isStringUniformIgnoreBlank(fmsInputInvoices, FmsInputInvoice::getDepositBankAccount);
        if (!allSame) {
            // 已勾选数据，开票信息不一致，不能合并收票！
            return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_INFO_NOT_CONSISTENT);
        }

        // 存在冻结的单据，不可收票
        boolean frozen = fmsInputInvoices.stream().anyMatch(item -> Boolean.TRUE.equals(item.getOrderFreezeStatus()));
        if (frozen) {
            return BaseResult.ofFail(FmsErrorCode.RECEIVE_INVOICING_MERGE_ORDER_FREEZE);
        }

        return BaseResult.ofSuccess();
    }

    public BaseResult<Boolean> invoiceDetailCheck(List<Long> invoiceIdList) {
        List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectByIds(invoiceIdList);
        if (CollUtil.isEmpty(fmsInputInvoices) || fmsInputInvoices.size() != invoiceIdList.size()) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        return editDetailCheck(fmsInputInvoices);
    }

    /**
     * 多张发票中该字段的非空值唯一时返回该值，否则（全空或存在不同值）返回null
     */
    private static String getValueIfUniform(List<FmsInputInvoice> invoices, Function<FmsInputInvoice, String> getter) {
        List<String> values = invoices.stream().map(getter).filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());
        return values.size() == 1 ? values.get(0) : null;
    }

    /**
     * 多张发票中该字段的非空值唯一时返回该值，否则（全空或存在不同值）返回null
     */
    private static Integer getIntValueIfUniform(List<FmsInputInvoice> invoices, Function<FmsInputInvoice, Integer> getter) {
        List<Integer> values = invoices.stream().map(getter).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        return values.size() == 1 ? values.get(0) : null;
    }

    /**
     * 多张发票中该字段非空值是否一致：字段值为 null 或空字符串的不参与校验（视为没值），全为空或非空值唯一时视为一致
     */
    private static boolean isStringUniformIgnoreBlank(List<FmsInputInvoice> invoices, Function<FmsInputInvoice, String> getter) {
        return invoices.stream().map(getter).filter(StrUtil::isNotBlank).distinct().count() <= 1;
    }

    /**
     * 多张发票中该字段非空值是否一致：字段值为 null 或空白字符串的不参与校验，全为空或非空值唯一时视为一致
     */
    private static boolean isUniformIgnoreNull(List<FmsInputInvoice> invoices, Function<FmsInputInvoice, Object> getter) {
        return invoices.stream().map(getter)
                .filter(v -> v instanceof String s ? StrUtil.isNotBlank(s) : Objects.nonNull(v))
                .distinct().count() <= 1;
    }

    /**
     * 两方字段值是否一致：任一方为 null 或空字符串视为一致（视为没值，不参与校验），双方有值时必须相等
     */
    private static boolean isSameIgnoreNull(Object a, Object b) {
        return isBlankValue(a) || isBlankValue(b) || Objects.equals(a, b);
    }

    /**
     * 字段值是否没值：null 或空字符串均视为没值
     */
    private static boolean isBlankValue(Object value) {
        if (value == null) {
            return true;
        }
        return value instanceof String && StrUtil.isBlank((String) value);
    }

    /**
     * 进项发票编辑详情(收票详情)
     *
     * @param invoiceIdList 进项发票id列表
     * @return 进项发票编辑详情对象
     */
    public BaseResult<FmsInputInvoiceEditDetailResp> invoiceDetail(List<Long> invoiceIdList) {
        if (CollUtil.isEmpty(invoiceIdList)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectByIds(invoiceIdList);
        if (CollUtil.isEmpty(fmsInputInvoices) || fmsInputInvoices.size() != invoiceIdList.size()) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        BaseResult<Boolean> checkResult = editDetailCheck(fmsInputInvoices);
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFail(checkResult.getCode(), checkResult.getMsg());
        }
        FmsInputInvoiceEditDetailResp detailResp = new FmsInputInvoiceEditDetailResp();

        // 收票信息（取第一条，多张时部分字段按"非空值唯一则取该值，否则置空"填充）
        FmsInputInvoiceEditBaseVo editBaseVo = new FmsInputInvoiceEditBaseVo();
        FmsInputInvoice tempInputInvoice = fmsInputInvoices.get(0);
        BeanUtil.copyProperties(tempInputInvoice, editBaseVo);
        // 发票类型、开票名称、纳税人识别号、开户行名称、开户行账号、开票地址、联系电话、收票邮箱、收票电话，
        // 有值一致或一方有值一方没值则取有值的数据，不一致则置空
        if (fmsInputInvoices.size() > 1) {
            editBaseVo.setBillType(getIntValueIfUniform(fmsInputInvoices, FmsInputInvoice::getBillType));
            editBaseVo.setBillingName(getValueIfUniform(fmsInputInvoices, FmsInputInvoice::getBillingName));
            editBaseVo.setTaxpayerNo(getValueIfUniform(fmsInputInvoices, FmsInputInvoice::getTaxpayerNo));
            editBaseVo.setDepositBankName(getValueIfUniform(fmsInputInvoices, FmsInputInvoice::getDepositBankName));
            editBaseVo.setDepositBankAccount(getValueIfUniform(fmsInputInvoices, FmsInputInvoice::getDepositBankAccount));
            editBaseVo.setBillingAddress(getValueIfUniform(fmsInputInvoices, FmsInputInvoice::getBillingAddress));
            editBaseVo.setContactPhone(getValueIfUniform(fmsInputInvoices, FmsInputInvoice::getContactPhone));
            editBaseVo.setReceiveEmail(getValueIfUniform(fmsInputInvoices, FmsInputInvoice::getReceiveEmail));
            editBaseVo.setReceivePhone(getValueIfUniform(fmsInputInvoices, FmsInputInvoice::getReceivePhone));
        }
        detailResp.setBase(editBaseVo);
        Map<Long, FmsInputInvoice> invoiceMap = fmsInputInvoices.stream()
                .collect(Collectors.toMap(FmsInputInvoice::getInvoiceId, invoice -> invoice));

        // 源单发生变更/撤回的进项发票ids
        List<Long> changedRelOrderIds = fmsInputInvoices.stream()
                .filter(item -> Objects.equals(item.getIsSourceChanged(), 1) || Objects.equals(item.getIsSourceRevoke(), 1))
                .map(FmsInputInvoice::getRelOrderId)
                .collect(Collectors.toList());
        detailResp.setChangedRelOrderIds(changedRelOrderIds);

        Map<Long, FmsInputInvoiceRelOrderInfoRespVo> realOrderInfo = new HashMap<>();
        Map<Long, List<FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo>> realTimeOrderProductMap = new HashMap<>();
        Map<Long, List<FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo>> realTimeOrderCostMap = new HashMap<>();
        if (CollUtil.isNotEmpty(changedRelOrderIds)) {
            buildRealTimeProductAndCostInfos(fmsInputInvoices, changedRelOrderIds, realOrderInfo, realTimeOrderProductMap, realTimeOrderCostMap);
        }

        // 源单卡片
        List<FmsInputRelCard> relCards = fmsInputRelCardService.getCardByInvoiceIds(invoiceIdList);
        List<Long> cardIds = relCards.stream().map(FmsInputRelCard::getId).collect(Collectors.toList());

        // 产品信息
        Map<Long, List<FmsInputRelCardProduct>> cardProductMap = fmsInputRelCardProductService.getProductByCardIds(cardIds).stream()
                .collect(Collectors.groupingBy(FmsInputRelCardProduct::getOrderCardId));

        // 费用信息
        Map<Long, List<FmsInputRelCardCost>> cardCostMap = fmsInputRelCardCostService.getCostByCardIds(cardIds).stream()
                .collect(Collectors.groupingBy(FmsInputRelCardCost::getOrderCardId));

        // 开票明细卡片及明细行
        Map<Long, List<FmsInputInvoiceCard>> invoiceCardMap = fmsInputInvoiceCardService.getInvoiceCardByCardIds(cardIds).stream()
                .collect(Collectors.groupingBy(FmsInputInvoiceCard::getOrderCardId));
        List<Long> invoiceCardIds = invoiceCardMap.values().stream().flatMap(List::stream).map(FmsInputInvoiceCard::getId).collect(Collectors.toList());
        Map<Long, List<FmsInputInvoiceCardDetail>> invoiceCardDetailMap = new HashMap<>();
        if (CollUtil.isNotEmpty(invoiceCardIds)) {
            invoiceCardDetailMap = fmsInputInvoiceCardDetailService.getInvoiceCardDetailByInvoiceCardIds(invoiceCardIds).stream()
                    .collect(Collectors.groupingBy(FmsInputInvoiceCardDetail::getInvoiceCardId));
        }

        Map<Long, Boolean> orderDeclareCustomMap = new HashMap<>();
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(tempInputInvoice.getRelOrderType())) {
            List<Long> purchaseIds = fmsInputInvoices.stream().map(FmsInputInvoice::getRelOrderId).filter(Objects::nonNull).collect(Collectors.toList());
            if (CollUtil.isNotEmpty(purchaseIds)) {
                List<DownListTypeVo> downListTypeVos = purchaseOrderService.getSourceSaleOrderDeclareCustome(purchaseIds);
                // 防御service返回null
                if (CollUtil.isNotEmpty(downListTypeVos)) {
                    // toMap第三个参数：key重复时取后面的值；第四个参数HashMap接收null value
                    Map<Long, Boolean> collect = new HashMap<>();
                    for (DownListTypeVo vo : downListTypeVos) {
                        Long id = vo.getId();
                        if (id == null) {
                            continue;
                        }
                        // HashMap原生支持value=null，不会报错
                        collect.put(id, vo.getIsTrue());
                    }
                    orderDeclareCustomMap.putAll(collect);
                }
            }
        }

        // 组装开票内容信息
        List<FmsInputInvoiceRelCardEditVo> cards = new ArrayList<>();
        for (FmsInputRelCard relCard : relCards) {
            FmsInputInvoiceRelCardEditVo cardVo = new FmsInputInvoiceRelCardEditVo();
            BeanUtil.copyProperties(relCard, cardVo);
            FmsInputInvoice currentInvoice = invoiceMap.get(relCard.getInputInvoiceId());
            cardVo.setSourceOrderId(currentInvoice.getRelOrderId());
            cardVo.setSourceOrderNo(currentInvoice.getRelOrderCode());
            cardVo.setSourceOrderType(currentInvoice.getRelOrderType());
            if (changedRelOrderIds.contains(currentInvoice.getRelOrderId())) {
                FmsInputInvoiceRelOrderInfoRespVo relOrderInfoRespVo = realOrderInfo.get(currentInvoice.getRelOrderId());
                cardVo.setSourceOrderVersion(relOrderInfoRespVo.getSourceOrderVersion());
                cardVo.setSubmitRate(relOrderInfoRespVo.getSubmitRate());
                cardVo.setRelOrderAmount(relOrderInfoRespVo.getRelOrderAmount());
                cardVo.setRelOrderCurrency(relOrderInfoRespVo.getRelOrderCurrency());
                cardVo.setBaseCurrencyAmount(relOrderInfoRespVo.getBaseCurrencyAmount());
                cardVo.setBaseCurrency(relOrderInfoRespVo.getBaseCurrency());
                BigDecimal hisInvoicedAmount = currentInvoice.getInvoicedAmount();
                BigDecimal baseCurrencyAmount = relOrderInfoRespVo.getBaseCurrencyAmount();
                cardVo.setUnInvoicedAmount(AmountUtil.subtractContainNull(baseCurrencyAmount, hisInvoicedAmount));
            } else {
                cardVo.setSourceOrderVersion(currentInvoice.getRelOrderVersion());
                cardVo.setSubmitRate(currentInvoice.getRelSubmitDateRate());
                cardVo.setRelOrderAmount(currentInvoice.getRelOrderAmount());
                cardVo.setRelOrderCurrency(currentInvoice.getRelOrderCurrency());
                cardVo.setBaseCurrencyAmount(currentInvoice.getRelBaseCurrencyAmount());
                cardVo.setBaseCurrency(currentInvoice.getRelBaseCurrency());
                cardVo.setUnInvoicedAmount(currentInvoice.getUnInvoicedAmount());
            }
            cardVo.setInvoicedAmount(currentInvoice.getInvoicedAmount());
            cardVo.setIsAbnormal(currentInvoice.getIsAbnormal());
            cardVo.setIsCancel(currentInvoice.getIsCancel());
            cardVo.setIsSourceChanged(currentInvoice.getIsSourceChanged());
            cardVo.setIsSourceRevoke(currentInvoice.getIsSourceRevoke());
            cardVo.setIsFreeze(Boolean.TRUE.equals(currentInvoice.getOrderFreezeStatus()) ? 1 : 0);
            cardVo.setFreezeFrequency(currentInvoice.getFreezeFrequency());
            cardVo.setVersion(currentInvoice.getVersion());
            if (orderDeclareCustomMap.containsKey(currentInvoice.getRelOrderId())) {
                cardVo.setIsDeclareCustoms(orderDeclareCustomMap.get(currentInvoice.getRelOrderId()));
            }

            // 产品信息
            if (changedRelOrderIds.contains(currentInvoice.getRelOrderId())) {
                List<FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo> productRespVos = realTimeOrderProductMap.get(currentInvoice.getRelOrderId());
                if (CollUtil.isNotEmpty(productRespVos)) {
                    List<FmsInputInvoiceProductVo> productList = productRespVos.stream().map(productRespVo -> {
                        FmsInputInvoiceProductVo productVo = new FmsInputInvoiceProductVo();
                        BeanUtil.copyProperties(productRespVo, productVo);
                        productVo.setProductId(productRespVo.getPdId());
                        productVo.setPdBaseCurrencyUnitAmount(productRespVo.getBaseCurrencyPdUnitPrice());
                        productVo.setPdBaseCurrencyAmount(productRespVo.getBaseCurrencyProductAmount());
                        return productVo;
                    }).collect(Collectors.toList());
                    cardVo.setProductItemList(productList);
                }
            } else {
                List<FmsInputRelCardProduct> currentCardProducts = cardProductMap.get(relCard.getId());
                if (CollUtil.isNotEmpty(currentCardProducts)) {
                    List<FmsInputInvoiceProductVo> productList = currentCardProducts.stream().map(cardProduct -> {
                        FmsInputInvoiceProductVo productVo = new FmsInputInvoiceProductVo();
                        BeanUtil.copyProperties(cardProduct, productVo);
                        return productVo;
                    }).collect(Collectors.toList());
                    cardVo.setProductItemList(productList);
                }
            }

            // 费用信息
            if (changedRelOrderIds.contains(currentInvoice.getRelOrderId())) {
                List<FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo> costRespVos = realTimeOrderCostMap.get(currentInvoice.getRelOrderId());
                if (CollUtil.isNotEmpty(costRespVos)) {
                    List<FmsInputInvoiceCostVo> costList = costRespVos.stream().map(costRespVo -> {
                        FmsInputInvoiceCostVo costVo = new FmsInputInvoiceCostVo();
                        BeanUtil.copyProperties(costRespVo, costVo);
                        costVo.setCostId(costRespVo.getCostId());
                        costVo.setCostBaseCurrencyAmount(costRespVo.getBaseCurrencyCostAmount());
                        return costVo;
                    }).collect(Collectors.toList());
                    cardVo.setSourceFeeList(costList);
                }
            } else {
                List<FmsInputRelCardCost> currentCardCosts = cardCostMap.get(relCard.getId());
                if (CollUtil.isNotEmpty(currentCardCosts)) {
                    List<FmsInputInvoiceCostVo> costList = currentCardCosts.stream().map(cardCost -> {
                        FmsInputInvoiceCostVo costVo = new FmsInputInvoiceCostVo();
                        BeanUtil.copyProperties(cardCost, costVo);
                        return costVo;
                    }).collect(Collectors.toList());
                    cardVo.setSourceFeeList(costList);
                }
            }

            // 开票明细
            List<FmsInputInvoiceCard> currentCardInvoiceCards = invoiceCardMap.get(relCard.getId());
            if (CollUtil.isNotEmpty(currentCardInvoiceCards)) {
                Map<Long, List<FmsInputInvoiceCardDetail>> finalInvoiceCardDetailMap = invoiceCardDetailMap;
                List<FmsInputInvoiceInvoiceCardVo> invoiceCardVoList = currentCardInvoiceCards.stream().map(invoiceCard -> {
                    FmsInputInvoiceInvoiceCardVo invoiceCardVo = new FmsInputInvoiceInvoiceCardVo();
                    BeanUtil.copyProperties(invoiceCard, invoiceCardVo);
                    if (CollUtil.isNotEmpty(finalInvoiceCardDetailMap)) {
                        List<FmsInputInvoiceCardDetail> currentInvoiceCardDetails = finalInvoiceCardDetailMap.get(invoiceCard.getId());
                        if (CollUtil.isNotEmpty(currentInvoiceCardDetails)) {
                            List<FmsInputInvoiceItemVo> items = currentInvoiceCardDetails.stream().map(detail -> {
                                FmsInputInvoiceItemVo detailVo = new FmsInputInvoiceItemVo();
                                BeanUtil.copyProperties(detail, detailVo);
                                return detailVo;
                            }).collect(Collectors.toList());
                            invoiceCardVo.setInvoiceItemDetailList(items);
                        }
                    }
                    return invoiceCardVo;
                }).collect(Collectors.toList());
                cardVo.setInvoiceCardList(invoiceCardVoList);
            }

            // 付款记录
//            List<FmsInputInvoicePaymentRecordVo> recordVos = buildPaymentRecord(currentInvoice.getRelOrderId(), currentInvoice.getRelOrderType());
            cardVo.setPaymentRecordList(new ArrayList<>());
            cards.add(cardVo);
        }
        detailResp.setSourceCardList(cards);

        // 选择发票总数（进项：未核销金额大于0的进项发票存根数）
        detailResp.setInvoiceStubCount(fmsInvoiceStubService.getInputUsableInvoiceStubCount());

        // 发票存根（当前所选进项发票已核销关联的发票存根，含核销明细、发票原件附件）
        detailResp.setInvoiceStubList(fmsInvoiceStubService.getRelInvoiceStubForEditForInput(fmsInputInvoices,
                BizSourceBillTypeEnum.INPUT_INVOICE.getValue(), SecurityUtil.getUser().getOrgId()));

        // 相关单据列表
        // 进项发票-核销页面-相关单据，查询范围：
        //    进项发票列表中，未收票/部分收票的，且关联单据符合以下条件的：
        //    单据类型为：采购订单，相同供货商的单据
        //    单据类型为：物流结算单，相同承运商的单据
        //    单据类型为：付款申请单，相同收款账户名的单据
        //    单据类型为：费用报销单/差旅报销单，相同报销人的单据
        FmsInputRelatedDocsQueryVo queryVo = new FmsInputRelatedDocsQueryVo();
        queryVo.setRelOrderType(tempInputInvoice.getRelOrderType());
        queryVo.setBusinessPartnerId(tempInputInvoice.getBusinessPartnerId());
        queryVo.setBusinessPartnerType(tempInputInvoice.getBusinessPartnerType());
        queryVo.setBusinessPartnerName(tempInputInvoice.getBusinessPartnerName());
        queryVo.setSelectedRelOrderIds(Collections.singletonList(tempInputInvoice.getRelOrderId()));
        BaseResult<List<FmsInputRelatedDocsEditVo>> listBaseResult = queryRelDocsList(queryVo);
        if (listBaseResult.isSuccess()) {
            detailResp.setRelatedDocs(listBaseResult.getData());
            detailResp.setRelatedDocsCount(listBaseResult.getData().size());
        }

        return BaseResult.ofSuccess(detailResp);
    }

    private void buildRealTimeProductAndCostInfos(List<FmsInputInvoice> fmsInputInvoices,
                                                  List<Long> changedRelOrderIds,
                                                  Map<Long, FmsInputInvoiceRelOrderInfoRespVo> realOrderInfo,
                                                  Map<Long, List<FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo>> realTimeOrderProductMap,
                                                  Map<Long, List<FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo>> realTimeOrderCostMap) {
        // 获取当前订单的单据类型
        FmsInputInvoice inputInvoice = fmsInputInvoices.get(0);
        Integer relOrderType = inputInvoice.getRelOrderType();
        // 获取变更的订单产品和费用
        List<FmsInputInvoiceRelOrderInfoRespVo> realTimeOrders = new ArrayList<>();
        List<FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo> realTimeProductList = new ArrayList<>();
        List<FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo> realTimeCostList = new ArrayList<>();

        // 采购订单：产品取采购产品快照，费用取订单费用
        if (Objects.equals(relOrderType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            List<BizPurchaseOrderBase> bizPurchaseOrderBases = purchaseOrderService.getBaseMapper().selectByIds(changedRelOrderIds);
            if (CollUtil.isNotEmpty(bizPurchaseOrderBases)) {
                realTimeOrders = bizPurchaseOrderBases.stream().map(purchaseOrderBase -> {
                    FmsInputInvoiceRelOrderInfoRespVo orderInfo = new FmsInputInvoiceRelOrderInfoRespVo();
                    orderInfo.setSourceOrderVersion(purchaseOrderBase.getVersion());
                    orderInfo.setSourceOrderId(purchaseOrderBase.getOrderId());
                    orderInfo.setSourceOrderNo(purchaseOrderBase.getOrderCode());
                    orderInfo.setSourceOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
                    orderInfo.setSubmitRate(purchaseOrderBase.getSubmitDateRate());
                    orderInfo.setRelOrderAmount(purchaseOrderBase.getTotalOrderAmount());
                    orderInfo.setRelOrderCurrency(purchaseOrderBase.getCurrencyName());
                    orderInfo.setBaseCurrencyAmount(purchaseOrderBase.getBaseCurrencyAmount());
                    // 本位币标签随组织本位币切换（GGXM-2285），与 baseCurrencyAmount 口径一致
                    orderInfo.setBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
                    return orderInfo;
                }).collect(Collectors.toList());
            }

            List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseOrderProductService.findProductByOrderIds(changedRelOrderIds);
            if (CollUtil.isNotEmpty(purchaseOrderProducts)) {
                realTimeProductList = purchaseOrderProducts.stream().map(product -> {
                    FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo productVo = new FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo();
                    // pdId/pdCode/名称/规格/型号/单位 在产品快照父类上，字段名一致自动拷贝
                    BeanUtil.copyProperties(product, productVo);
                    productVo.setRelOrderId(product.getPurchaseId());
                    productVo.setStandardCount(product.getPurchaseNum());
                    productVo.setGiveawayCount(product.getGiveawayNum());
                    productVo.setPdUnitPrice(product.getUnitPrice());
                    productVo.setBaseCurrencyPdUnitPrice(product.getBaseCurrencyUnitPrice());
                    productVo.setPdAmount(product.getOrderPrice());
                    productVo.setBaseCurrencyProductAmount(product.getBaseCurrencyProductAmount());
                    return productVo;
                }).collect(Collectors.toList());
            }
            List<BizCost> purchaseOrderCosts = costService.getCostListByBillId(changedRelOrderIds);
            if (CollUtil.isNotEmpty(purchaseOrderCosts)) {
                realTimeCostList = purchaseOrderCosts.stream().map(cost -> {
                    FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo costVo = new FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo();
                    BeanUtil.copyProperties(cost, costVo);
                    costVo.setRelOrderId(cost.getBillId());
                    return costVo;
                }).collect(Collectors.toList());
            }
        }

        // 物流结算单：结算关联订单的费用行作为费用信息
        if (Objects.equals(relOrderType, BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue())) {
            List<WmsSettlementBase> wmsSettlementBases = settlementBaseService.getBaseMapper().selectByIds(changedRelOrderIds);
            if (CollUtil.isNotEmpty(wmsSettlementBases)) {
                realTimeOrders = wmsSettlementBases.stream().map(settlementBase -> {
                    FmsInputInvoiceRelOrderInfoRespVo orderInfo = new FmsInputInvoiceRelOrderInfoRespVo();
                    orderInfo.setSourceOrderId(settlementBase.getSettlementId());
                    orderInfo.setSourceOrderNo(settlementBase.getBillCode());
                    orderInfo.setSourceOrderType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
                    orderInfo.setRelOrderAmount(settlementBase.getCostAmount());
                    orderInfo.setRelOrderCurrency(settlementBase.getCurrencyName());
                    orderInfo.setBaseCurrencyAmount(settlementBase.getBcCostAmount());
                    // 本位币标签随组织本位币切换（GGXM-2285），与 baseCurrencyAmount 口径一致
                    orderInfo.setBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
                    return orderInfo;
                }).collect(Collectors.toList());
            }

            List<WmsSettlementRelateOrders> settlementRelateOrders = settlementRelateOrdersService.listBySettlementIds(changedRelOrderIds);
            if (CollUtil.isNotEmpty(settlementRelateOrders)) {
                realTimeCostList = settlementRelateOrders.stream().map(relateOrder -> {
                    FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo costVo = new FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo();
                    costVo.setRelOrderId(relateOrder.getSettlementId());
                    costVo.setCostId(relateOrder.getCostTypeId());
                    costVo.setCostName(relateOrder.getCostTypeName());
                    costVo.setCostAmount(relateOrder.getAmount());
                    costVo.setBaseCurrencyCostAmount(relateOrder.getBcAmount());
                    costVo.setCurrencyName(relateOrder.getCurrency());
                    return costVo;
                }).collect(Collectors.toList());
            }
        }

        // 付款申请单：关联单据的费用明细作为费用信息
        if (Objects.equals(relOrderType, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue())) {
            List<FmsPaymentApplyBillBase> paymentApplyBills = paymentApplyBillService.getBaseMapper().selectByIds(changedRelOrderIds);
            if (CollUtil.isNotEmpty(paymentApplyBills)) {
                realTimeOrders = paymentApplyBills.stream().map(applyBill -> {
                    FmsInputInvoiceRelOrderInfoRespVo orderInfo = new FmsInputInvoiceRelOrderInfoRespVo();
                    orderInfo.setSourceOrderId(applyBill.getBillId());
                    orderInfo.setSourceOrderNo(applyBill.getBillCode());
                    orderInfo.setSourceOrderType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
                    orderInfo.setRelOrderAmount(applyBill.getTotalAmount());
                    orderInfo.setRelOrderCurrency(applyBill.getCurrencyName());
                    orderInfo.setBaseCurrencyAmount(applyBill.getBaseCurrencyAmount());
                    // 本位币标签随组织本位币切换（GGXM-2285），与 baseCurrencyAmount 口径一致
                    orderInfo.setBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
                    return orderInfo;
                }).collect(Collectors.toList());
            }

            List<FmsApplyBillRelationOrder> paymentApplyRelationOrders = paymentApplyRelationBillService.getBaseMapper().listApplyRelationBillByBillIds(changedRelOrderIds, SecurityUtil.getUser().getOrgId());
            if (CollUtil.isNotEmpty(paymentApplyRelationOrders)) {
                realTimeCostList = paymentApplyRelationOrders.stream()
                        .filter(relationOrder -> CollUtil.isNotEmpty(relationOrder.getRelationExpenses()))
                        .flatMap(relationOrder -> relationOrder.getRelationExpenses().stream())
                        .map(expense -> {
                            FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo costVo = new FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo();
                            costVo.setCostId(expense.getExpenseTypeId());
                            costVo.setCostName(expense.getExpenseTypeName());
                            costVo.setCostAmount(expense.getAmount());
                            return costVo;
                        }).collect(Collectors.toList());
            }
        }

        // 费用报销单：报销明细作为费用信息
        if (Objects.equals(relOrderType, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue())) {
            List<FmsExpenseApply> expenseApplyBills = expenseApplyService.getBaseMapper().selectByIds(changedRelOrderIds);
            if (CollUtil.isNotEmpty(expenseApplyBills)) {
                realTimeOrders = expenseApplyBills.stream().map(applyBill -> {
                    FmsInputInvoiceRelOrderInfoRespVo orderInfo = new FmsInputInvoiceRelOrderInfoRespVo();
                    orderInfo.setSourceOrderId(applyBill.getApplyId());
                    orderInfo.setSourceOrderNo(applyBill.getApplyCode());
                    orderInfo.setSourceOrderType(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
                    orderInfo.setRelOrderAmount(applyBill.getTotalReimbursement());
                    orderInfo.setRelOrderCurrency(applyBill.getCurrencyName());
                    orderInfo.setBaseCurrencyAmount(applyBill.getBaseCurrencyAmount());
                    // 本位币标签随组织本位币切换（GGXM-2285），与 baseCurrencyAmount 口径一致
                    orderInfo.setBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
                    return orderInfo;
                }).collect(Collectors.toList());
            }
            List<FmsExpenseApplyItem> expenseApplyItems = expenseApplyItemService.queryItemsByApplyIds(changedRelOrderIds);
            if (CollUtil.isNotEmpty(expenseApplyItems)) {
                realTimeCostList = expenseApplyItems.stream().map(item -> {
                    FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo costVo = new FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo();
                    costVo.setCostId(item.getCostId());
                    costVo.setCostName(item.getCostName());
                    costVo.setCostAmount(item.getCostAmount());
                    costVo.setBaseCurrencyCostAmount(item.getBaseCurrencyAmount());
                    return costVo;
                }).collect(Collectors.toList());
            }
        }

        // 差旅报销单：源单映射、币别及本位金额与选单、生成路径一致。
        if (Objects.equals(relOrderType, BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue())) {
            List<FmsExpenseApply> expenseApplyBills = expenseApplyService.getBaseMapper().selectByIds(changedRelOrderIds);
            if (expenseApplyBills.size() != new HashSet<>(changedRelOrderIds).size()) {
                throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
            }
            Map<Long, BigDecimal> baseCurrencyTotals = inputInvoiceTravelCostService.getBaseCurrencyTotals(expenseApplyBills);
            realTimeOrders = expenseApplyBills.stream().map(applyBill -> {
                FmsInputInvoiceRelOrderInfoRespVo orderInfo = new FmsInputInvoiceRelOrderInfoRespVo();
                orderInfo.setSourceOrderId(applyBill.getApplyId());
                orderInfo.setSourceOrderNo(applyBill.getApplyCode());
                orderInfo.setSourceOrderType(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());
                orderInfo.setRelOrderAmount(applyBill.getTotalReimbursement());
                orderInfo.setRelOrderCurrency(applyBill.getCurrencyName());
                orderInfo.setBaseCurrencyAmount(baseCurrencyTotals.get(applyBill.getApplyId()));
                orderInfo.setBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
                return orderInfo;
            }).collect(Collectors.toList());
            List<FmsExpenseApplyTravelItem> travelItems = expenseApplyTravelItemService.queryItemsByApplyIds(changedRelOrderIds);
            realTimeCostList = inputInvoiceTravelCostService.buildCosts(expenseApplyBills, travelItems);
        }

        if (CollUtil.isNotEmpty(realTimeOrders)) {
            Map<Long, FmsInputInvoiceRelOrderInfoRespVo> productGroup = realTimeOrders.stream().collect(Collectors.toMap(FmsInputInvoiceRelOrderInfoRespVo::getSourceOrderId, i -> i));
            realOrderInfo.putAll(productGroup);
        }

        // 需要查询海关编码的税额，用于计算开票明细的单价，税额等数据
        setDefaultRatx(realTimeProductList, realTimeCostList);
        if (CollUtil.isNotEmpty(realTimeProductList)) {
            Map<Long, List<FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo>> productGroup = realTimeProductList.stream().collect(Collectors.groupingBy(FmsInputInvoiceRelOrderProductAndCostRespVo.ProductRespVo::getRelOrderId));
            realTimeOrderProductMap.putAll(productGroup);
        }
        if (CollUtil.isNotEmpty(realTimeCostList)) {
            Map<Long, List<FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo>> costGroup = realTimeCostList.stream().collect(Collectors.groupingBy(FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo::getRelOrderId));
            realTimeOrderCostMap.putAll(costGroup);
        }
    }

    /**
     * 获取进项发票相关单据列表
     *
     * @param queryVo 查询入参（当前选中的单据类型、业务伙伴id、业务伙伴类型、已选中的单据id列表）
     * @return 相关单据列表
     */
    public BaseResult<List<FmsInputRelatedDocsEditVo>> queryRelDocsList(FmsInputRelatedDocsQueryVo queryVo) {
        queryVo.setOrgId(SecurityUtil.getUser().getOrgId());
        // 相关单据列表的金额为本位币口径，币别标签统一取当前组织本位币（SQL 不返回该列）
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();

        // 采购订单
        if (Objects.equals(queryVo.getRelOrderType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            // 只查询已经关联进项发票的采购订单；已选中的单据id在SQL中排除，不再展示
            List<FmsInputRelatedDocsEditVo> relatedDocsEditVos = baseMapper.selectRelPurchaseOrdersBySupplierId(queryVo);
            relatedDocsEditVos.forEach(vo -> vo.setBaseCurrency(baseCurrency));
            return BaseResult.ofSuccess(relatedDocsEditVos);
        }

        // 物流结算单
        if (Objects.equals(queryVo.getRelOrderType(), BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue())) {
            // 只查询已经关联进项发票的物流结算单；已选中的单据id在SQL中排除，不再展示
            List<FmsInputRelatedDocsEditVo> relatedDocsEditVos = baseMapper.selectRelWmsSettlementsByCarrierId(queryVo);
            relatedDocsEditVos.forEach(vo -> vo.setBaseCurrency(baseCurrency));
            return BaseResult.ofSuccess(relatedDocsEditVos);
        }

        // 付款申请单
        if (Objects.equals(queryVo.getRelOrderType(), BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue())) {
            // 只查询已经关联进项发票的付款申请单；已选中的单据id在SQL中排除，不再展示
            List<FmsInputRelatedDocsEditVo> relatedDocsEditVos = baseMapper.selectRelPaymentApplyBillsByAccountId(queryVo);
            relatedDocsEditVos.forEach(vo -> vo.setBaseCurrency(baseCurrency));
            buildInvoicedStatus(relatedDocsEditVos);
            if (queryVo.getInvoicedStatus() != null && !queryVo.getInvoicedStatus().isEmpty()) {
                relatedDocsEditVos = relatedDocsEditVos.stream()
                        .filter(item -> queryVo.getInvoicedStatus().contains(item.getInvoicedStatus()))
                        .collect(Collectors.toList());
            }
            return BaseResult.ofSuccess(relatedDocsEditVos);
        }

        // 费用报销单、差旅报销单
        if (Objects.equals(queryVo.getRelOrderType(), BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue())
                || Objects.equals(queryVo.getRelOrderType(), BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue())) {
            // 只查询已经关联进项发票的报销单（按业务伙伴ID匹配，名称可修改故不作为匹配条件）；已选中的单据id在SQL中排除，不再展示
            List<FmsInputRelatedDocsEditVo> relatedDocsEditVos = baseMapper.selectRelExpenseAppliesByAccountName(queryVo);
            relatedDocsEditVos.forEach(vo -> vo.setBaseCurrency(baseCurrency));
            buildInvoicedStatus(relatedDocsEditVos);
            if (queryVo.getInvoicedStatus() != null && !queryVo.getInvoicedStatus().isEmpty()) {
                relatedDocsEditVos = relatedDocsEditVos.stream()
                        .filter(item -> queryVo.getInvoicedStatus().contains(item.getInvoicedStatus()))
                        .collect(Collectors.toList());
            }
            return BaseResult.ofSuccess(relatedDocsEditVos);
        }
        return BaseResult.ofSuccess(new ArrayList<>());
    }

    private static void buildInvoicedStatus(List<FmsInputRelatedDocsEditVo> relatedDocsEditVos) {
        for (FmsInputRelatedDocsEditVo vo : relatedDocsEditVos) {
            BigDecimal unInvoicedAmount = vo.getUnInvoicedAmount();
            BigDecimal baseAmount = vo.getRelBaseCurrencyAmount();

            // null安全处理：未收票金额为null，视作全部收票
            if (unInvoicedAmount == null) {
                vo.setInvoicedStatus(3);
                continue;
            }
            // 本位币为空保护：如果本位币金额为空，默认部分收票，按业务实际可调整
            if (baseAmount == null) {
                vo.setInvoicedStatus(3);
                continue;
            }

            // 规则1：未收票金额 <0.01 → 全部收票 3（等于0.01不判已收票）
            if (unInvoicedAmount.compareTo(BigDecimal.valueOf(0.01)) < 0) {
                vo.setInvoicedStatus(3);
            }
            // 规则2：未收票金额 等于 本位币金额 → 未收票 1
            else if (unInvoicedAmount.compareTo(baseAmount) == 0) {
                vo.setInvoicedStatus(1);
            }
            // 规则3：其余情况 → 部分收票 2
            else {
                vo.setInvoicedStatus(2);
            }
        }
    }


    public BaseResult<Page<DownListVo>> getOrderCurrencyDownList(FmsInputRelatedOrderFunnelQueryVo queryVo) {
        queryVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.selectOrderCurrencyDownList(page, queryVo));
    }


    /**
     * 获取进项发票相关单据列表对应卡片信息（对应销项 queryRelSaleCardList）
     * 用于收票编辑页"添加单据"时，按选中的进项发票回显其源单卡片（开票内容）
     *
     * @param queryVo 查询入参（选中的进项发票id、业务伙伴id及开票信息）
     * @return 该进项发票的卡片信息
     */
    public BaseResult<FmsInputInvoiceRelCardEditVo> queryRelCardList(FmsInputRelatedSaleCardQueryVo queryVo) {
        // 1.查询选中的进项发票
        FmsInputInvoice selectedInvoice = baseMapper.selectById(queryVo.getSelectedInvoiceId());
        if (ObjectUtil.isNull(selectedInvoice)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 2.校验业务伙伴一致（仅支持同一业务伙伴的订单合并收票）
        if (!Objects.equals(selectedInvoice.getBusinessPartnerId(), queryVo.getBusinessPartnerId())) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_BUSINESS_PARTNER_NOT_CONSISTENT);
        }

        // 3.校验开票信息必填字段一致：发票类型、开票名称、纳税人识别号、开户行名称、开户行账号
        // 字段值为 null 或空字符串的不参与校验（视为没值），双方有值时必须一致
        boolean allSame = isSameIgnoreNull(selectedInvoice.getBillType(), queryVo.getBillType())
                && isSameIgnoreNull(selectedInvoice.getBillingName(), queryVo.getBillingName())
                && isSameIgnoreNull(selectedInvoice.getTaxpayerNo(), queryVo.getTaxpayerNo())
                && isSameIgnoreNull(selectedInvoice.getDepositBankName(), queryVo.getDepositBankName())
                && isSameIgnoreNull(selectedInvoice.getDepositBankAccount(), queryVo.getDepositBankAccount());
        if (!allSame) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_INFO_NOT_CONSISTENT);
        }

        // 4.查询源单卡片（一张进项发票对应一张源单卡片）
        List<FmsInputRelCard> relCards = fmsInputRelCardService.getCardByInvoiceId(queryVo.getSelectedInvoiceId());
        if (!CollUtil.isNotEmpty(relCards) || relCards.size() > 1) {
            return BaseResult.ofFail(FmsErrorCode.FMS_INPUT_INVOICE_REL_CONTENT_ABNORMAL);
        }
        FmsInputRelCard currentRelCard = relCards.get(0);

        // 5.查询卡片下的产品/费用/开票明细卡片/明细行
        List<FmsInputRelCardProduct> cardProducts = fmsInputRelCardProductService.getProductByCardId(currentRelCard.getId());
        List<FmsInputRelCardCost> cardCosts = fmsInputRelCardCostService.getCostByCardId(currentRelCard.getId());
        List<FmsInputInvoiceCard> invoiceCards = fmsInputInvoiceCardService.getInvoiceCardByCardId(currentRelCard.getId());
        Map<Long, List<FmsInputInvoiceCardDetail>> invoiceCardDetailMap = fmsInputInvoiceCardDetailService
                .getInvoiceCardDetailByCardId(currentRelCard.getId()).stream()
                .collect(Collectors.groupingBy(FmsInputInvoiceCardDetail::getInvoiceCardId));

        Map<Long, Boolean> orderDeclareCustomMap = new HashMap<>();
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(selectedInvoice.getRelOrderType())) {
            Long relOrderId = selectedInvoice.getRelOrderId();
            if (ObjectUtil.isNotNull(relOrderId)) {
                List<DownListTypeVo> downListTypeVos = purchaseOrderService.getSourceSaleOrderDeclareCustome(Collections.singletonList(relOrderId));
                // 防御service返回null
                if (CollUtil.isNotEmpty(downListTypeVos)) {
                    // toMap第三个参数：key重复时取后面的值；第四个参数HashMap接收null value
                    Map<Long, Boolean> collect = new HashMap<>();
                    for (DownListTypeVo vo : downListTypeVos) {
                        Long id = vo.getId();
                        if (id == null) {
                            continue;
                        }
                        // HashMap原生支持value=null，不会报错
                        collect.put(id, vo.getIsTrue());
                    }
                    orderDeclareCustomMap.putAll(collect);
                }
            }
        }

        // 6.组装卡片信息（头部取自主表，产品/费用/开票明细取自卡片）
        FmsInputInvoiceRelCardEditVo cardVo = new FmsInputInvoiceRelCardEditVo();
        BeanUtil.copyProperties(currentRelCard, cardVo);

        cardVo.setSourceOrderId(selectedInvoice.getRelOrderId());
        cardVo.setSourceOrderNo(selectedInvoice.getRelOrderCode());
        cardVo.setSourceOrderType(selectedInvoice.getRelOrderType());
        cardVo.setSourceOrderVersion(selectedInvoice.getRelOrderVersion());
        cardVo.setSubmitRate(selectedInvoice.getRelSubmitDateRate());
        cardVo.setBaseCurrencyAmount(selectedInvoice.getRelBaseCurrencyAmount());
        cardVo.setBaseCurrency(selectedInvoice.getRelBaseCurrency());
        cardVo.setUnInvoicedAmount(selectedInvoice.getUnInvoicedAmount());
        cardVo.setInvoicedAmount(selectedInvoice.getInvoicedAmount());
        cardVo.setIsAbnormal(selectedInvoice.getIsAbnormal());
        cardVo.setIsCancel(selectedInvoice.getIsCancel());
        cardVo.setIsSourceChanged(selectedInvoice.getIsSourceChanged());
        cardVo.setIsSourceRevoke(selectedInvoice.getIsSourceRevoke());
        cardVo.setIsFreeze(Boolean.TRUE.equals(selectedInvoice.getOrderFreezeStatus()) ? 1 : 0);
        cardVo.setFreezeFrequency(selectedInvoice.getFreezeFrequency());
        cardVo.setVersion(selectedInvoice.getVersion());
        if (orderDeclareCustomMap.containsKey(cardVo.getSourceOrderId())) {
            cardVo.setIsDeclareCustoms(orderDeclareCustomMap.get(cardVo.getSourceOrderId()));
        }

        // 产品信息
        if (CollUtil.isNotEmpty(cardProducts)) {
            List<FmsInputInvoiceProductVo> productList = cardProducts.stream().map(cardProduct -> {
                FmsInputInvoiceProductVo productVo = new FmsInputInvoiceProductVo();
                BeanUtil.copyProperties(cardProduct, productVo);
                return productVo;
            }).collect(Collectors.toList());
            cardVo.setProductItemList(productList);
        }
        // 费用信息
        if (CollUtil.isNotEmpty(cardCosts)) {
            List<FmsInputInvoiceCostVo> costList = cardCosts.stream().map(cardCost -> {
                FmsInputInvoiceCostVo costVo = new FmsInputInvoiceCostVo();
                BeanUtil.copyProperties(cardCost, costVo);
                return costVo;
            }).collect(Collectors.toList());
            cardVo.setSourceFeeList(costList);
        }
        // 开票明细
        if (CollUtil.isNotEmpty(invoiceCards)) {
            List<FmsInputInvoiceInvoiceCardVo> invoiceCardVoList = invoiceCards.stream().map(invoiceCard -> {
                FmsInputInvoiceInvoiceCardVo invoiceCardVo = new FmsInputInvoiceInvoiceCardVo();
                BeanUtil.copyProperties(invoiceCard, invoiceCardVo);
                List<FmsInputInvoiceCardDetail> currentInvoiceCardDetails = invoiceCardDetailMap.get(invoiceCard.getId());
                if (CollUtil.isNotEmpty(currentInvoiceCardDetails)) {
                    List<FmsInputInvoiceItemVo> items = currentInvoiceCardDetails.stream().map(detail -> {
                        FmsInputInvoiceItemVo detailVo = new FmsInputInvoiceItemVo();
                        BeanUtil.copyProperties(detail, detailVo);
                        return detailVo;
                    }).collect(Collectors.toList());
                    invoiceCardVo.setInvoiceItemDetailList(items);
                }
                return invoiceCardVo;
            }).collect(Collectors.toList());
            cardVo.setInvoiceCardList(invoiceCardVoList);
        }

        // 7.付款记录
        // TODO 付款记录数据获取逻辑待补充，当前先返回空集合
        cardVo.setPaymentRecordList(new ArrayList<>());

        return BaseResult.ofSuccess(cardVo);
    }

    /**
     * 进项发票确认核销（对应销项 editInvoiceConfirm）
     * 整体流程：
     * 1.校验并回填主表收票信息（主表 version 带 @Version，updateBatchById 时自动做乐观锁校验）
     * 2.更新源单卡片（费用并入/分摊规则），重建产品/费用（仅源单变更卡片）与开票明细（所有卡片）
     * 3.回填源单收票状态
     * 4.新增的发票存根：创建存根（invoice_type=1）+ 核销明细 + 发票原件文件关系
     * 5.修改的发票存根：删除核销生成负向冲销流水并对冲原记录、新增核销明细
     * 6.刷新存根的核销金额/未核销金额/核销状态
     * 注意：页面上的"红冲"操作走独立的红冲流程，不在本方法处理
     *
     * @param queryVo 确认核销入参
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> invoiceConfirm(FmsInputInvoiceEditConfirmReqVo queryVo) {
        List<Long> changedIds = queryVo.getChangedIds();
        SecurityUserInfo user = SecurityUtil.getUser();

        // ========== 0.新增发票号码唯一性校验（发票存根同组织下号码唯一，重复录入提前拦截，避免落库触发唯一键冲突）==========
        if (CollUtil.isNotEmpty(queryVo.getNewStubs())) {
            Set<String> submittedNums = new HashSet<>();
            for (FmsInputInvoiceStubConfirmVo newStub : queryVo.getNewStubs()) {
                if (CharSequenceUtil.isBlank(newStub.getInvoiceNum())) {
                    continue;
                }
                if (!submittedNums.add(newStub.getInvoiceNum().trim())) {
                    // 本次提交的多个新增发票号码重复
                    return BaseResult.ofFail(FmsErrorCode.E70964);
                }
            }
            for (String invoiceNum : submittedNums) {
                // 与已有发票存根的号码重复（同组织，租户由拦截器隔离）
                if (fmsInvoiceStubService.checkExistingInvoiceNumber(invoiceNum, null, user.getOrgId())) {
                    return BaseResult.ofFail(FmsErrorCode.E70964);
                }
            }
        }

        // ========== 1.进项发票与源单卡片 ==========
        // 涉及的进项发票/源单卡片按id升序加行级锁（FOR UPDATE），以库内当前值重算校验，防止并发提交超额收票
        List<FmsInputInvoiceConfirmRelCardVo> relCards = queryVo.getSourceCardList();
        List<Long> inputInvoiceIds = relCards.stream().map(FmsInputInvoiceConfirmRelCardVo::getInputInvoiceId)
                .distinct().sorted().collect(Collectors.toList());
        List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getInvoiceId, inputInvoiceIds)
                .orderByAsc(FmsInputInvoice::getInvoiceId)
                .last("FOR UPDATE"));
        Map<Long, FmsInputInvoice> inputInvoiceMap = fmsInputInvoices.stream()
                .collect(Collectors.toMap(FmsInputInvoice::getInvoiceId, invoice -> invoice));

        List<Long> cardIds = relCards.stream().map(FmsInputInvoiceConfirmRelCardVo::getId)
                .distinct().sorted().collect(Collectors.toList());
        List<FmsInputRelCard> fmsInputCards = fmsInputRelCardService.list(new LambdaQueryWrapper<FmsInputRelCard>()
                .in(FmsInputRelCard::getId, cardIds)
                .orderByAsc(FmsInputRelCard::getId)
                .last("FOR UPDATE"));
        Map<Long, FmsInputRelCard> inputRelCardMap = fmsInputCards.stream()
                .collect(Collectors.toMap(FmsInputRelCard::getId, card -> card));

        // 锁定涉及源单（当前回填收票状态的采购订单/物流结算单；付款申请单/费用报销单/差旅报销单无收票状态字段不加锁）
        List<Long> purchaseOrderIds = filterSourceOrderIds(relCards, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        if (CollUtil.isNotEmpty(purchaseOrderIds)) {
            purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                    .in(BizPurchaseOrderBase::getOrderId, purchaseOrderIds)
                    .orderByAsc(BizPurchaseOrderBase::getOrderId)
                    .last("FOR UPDATE"));
        }
        List<Long> settlementIds = filterSourceOrderIds(relCards, BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
        if (CollUtil.isNotEmpty(settlementIds)) {
            settlementBaseService.list(new LambdaQueryWrapper<WmsSettlementBase>()
                    .in(WmsSettlementBase::getSettlementId, settlementIds)
                    .orderByAsc(WmsSettlementBase::getSettlementId)
                    .last("FOR UPDATE"));
        }
        // 涉及的发票存根按id升序加行级锁（修改存根的新增核销与删除冲销都依赖存根当前未核销金额）
        List<Long> updateStubIds = CollUtil.isEmpty(queryVo.getUpdateStubs()) ? new ArrayList<>()
                : queryVo.getUpdateStubs().stream().map(FmsInputInvoiceStubConfirmUpdateVo::getInvoiceStubId)
                .distinct().sorted().collect(Collectors.toList());
        Map<Long, FmsInvoiceStub> updateStubMap = new HashMap<>();
        if (CollUtil.isNotEmpty(updateStubIds)) {
            updateStubMap = fmsInvoiceStubService.list(new LambdaQueryWrapper<FmsInvoiceStub>()
                            .in(FmsInvoiceStub::getInvoiceStubId, updateStubIds)
                            .orderByAsc(FmsInvoiceStub::getInvoiceStubId)
                            .last("FOR UPDATE")).stream()
                    .collect(Collectors.toMap(FmsInvoiceStub::getInvoiceStubId, stub -> stub));
        }

        // 产品、费用：仅源单变更的卡片才删除重建；开票明细：所有卡片全部删除重建
        List<Long> deleteProductCostCardIds = new ArrayList<>();
        List<Long> deleteInvoiceCardRelCardIds = new ArrayList<>();
        List<FmsInputRelCard> updateRelCardList = new ArrayList<>();
        List<FmsInputRelCardProduct> insertProductList = new ArrayList<>();
        List<FmsInputRelCardCost> insertCostList = new ArrayList<>();
        List<FmsInputInvoiceCard> insertInvoiceCardList = new ArrayList<>();
        List<FmsInputInvoiceCardDetail> insertInvoiceCardDetailList = new ArrayList<>();

        for (FmsInputInvoiceConfirmRelCardVo relCardVo : relCards) {
            FmsInputInvoice fmsInputInvoice = inputInvoiceMap.get(relCardVo.getInputInvoiceId());
            if (ObjectUtil.isNull(fmsInputInvoice)) {
                return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
            }
            // 主表乐观锁校验：前端回传版本与库内不一致，说明单据已被其他人修改
            if (!Objects.equals(relCardVo.getVersion(), fmsInputInvoice.getVersion())) {
                return BaseResult.ofFail(FmsErrorCode.FMS_INPUT_INVOICE_DATA_MODIFIED);
            }

            // 回填主表收票信息
            resetInputBaseInfo(queryVo, relCardVo, fmsInputInvoice, changedIds);

            // 卡片信息（费用并入产品/分摊规则回填）
            FmsInputRelCard currentRelCard = inputRelCardMap.get(relCardVo.getId());
            if (ObjectUtil.isNull(currentRelCard)) {
                return BaseResult.ofFail(FmsErrorCode.FMS_INPUT_INVOICE_REL_CONTENT_ABNORMAL);
            }
            currentRelCard.setFeeMergeProduct(relCardVo.getFeeMergeProduct());
            currentRelCard.setAllocationRule(relCardVo.getAllocationRule());
            updateRelCardList.add(currentRelCard);

            // 产品、费用：仅源单变更的卡片才删除重建（重建数据取编辑详情返回、前端回传的产品/费用列表）
            if (CollUtil.isNotEmpty(changedIds) && changedIds.contains(fmsInputInvoice.getRelOrderId())) {
                deleteProductCostCardIds.add(currentRelCard.getId());
                if (CollUtil.isNotEmpty(relCardVo.getProductItemList())) {
                    for (FmsInputInvoiceProductVo productVo : relCardVo.getProductItemList()) {
                        FmsInputRelCardProduct product = new FmsInputRelCardProduct();
                        BeanUtil.copyProperties(productVo, product);
                        product.setId(IdWorker.getId());
                        product.setInputInvoiceId(fmsInputInvoice.getInvoiceId());
                        product.setOrderCardId(currentRelCard.getId());
                        product.setSourceOrderId(fmsInputInvoice.getRelOrderId());
                        product.setOrgId(fmsInputInvoice.getOrgId());
                        product.setTenantId(fmsInputInvoice.getTenantId());
                        insertProductList.add(product);
                    }
                }
                if (CollUtil.isNotEmpty(relCardVo.getSourceFeeList())) {
                    for (FmsInputInvoiceCostVo costVo : relCardVo.getSourceFeeList()) {
                        FmsInputRelCardCost cost = new FmsInputRelCardCost();
                        BeanUtil.copyProperties(costVo, cost);
                        cost.setId(IdWorker.getId());
                        cost.setInputInvoiceId(fmsInputInvoice.getInvoiceId());
                        cost.setOrderCardId(currentRelCard.getId());
                        cost.setSourceOrderId(fmsInputInvoice.getRelOrderId());
                        cost.setOrgId(fmsInputInvoice.getOrgId());
                        cost.setTenantId(fmsInputInvoice.getTenantId());
                        insertCostList.add(cost);
                    }
                }
            }

            // 开票明细：允许为空（清空开票明细）；待删除的卡片id统一收集，
            // 全部校验通过后、在下方新增之前统一删除
            deleteInvoiceCardRelCardIds.add(currentRelCard.getId());
            if (CollUtil.isNotEmpty(relCardVo.getInvoiceCardList())) {
                for (FmsInputInvoiceInvoiceCardVo invoiceCardVo : relCardVo.getInvoiceCardList()) {
                    long invoiceCardId = IdWorker.getId();
                    FmsInputInvoiceCard newInvoiceCard = new FmsInputInvoiceCard();
                    newInvoiceCard.setId(invoiceCardId);
                    newInvoiceCard.setInputInvoiceId(fmsInputInvoice.getInvoiceId());
                    newInvoiceCard.setOrderCardId(currentRelCard.getId());
                    newInvoiceCard.setSourceOrderId(fmsInputInvoice.getRelOrderId());
                    newInvoiceCard.setEmptySize(invoiceCardVo.getEmptySize());
                    newInvoiceCard.setTotalAmount(invoiceCardVo.getTotalAmount());
                    newInvoiceCard.setTotalTaxAmount(invoiceCardVo.getTotalTaxAmount());
                    newInvoiceCard.setTotalPriceTaxAmount(invoiceCardVo.getTotalPriceTaxAmount());
                    newInvoiceCard.setSort(invoiceCardVo.getSort());
                    newInvoiceCard.setOrgId(fmsInputInvoice.getOrgId());
                    newInvoiceCard.setTenantId(fmsInputInvoice.getTenantId());
                    insertInvoiceCardList.add(newInvoiceCard);

                    if (CollUtil.isNotEmpty(invoiceCardVo.getInvoiceItemDetailList())) {
                        for (FmsInputInvoiceItemVo itemVo : invoiceCardVo.getInvoiceItemDetailList()) {
                            FmsInputInvoiceCardDetail newDetail = new FmsInputInvoiceCardDetail();
                            newDetail.setId(IdWorker.getId());
                            newDetail.setInputInvoiceId(fmsInputInvoice.getInvoiceId());
                            newDetail.setOrderCardId(currentRelCard.getId());
                            newDetail.setSourceOrderId(fmsInputInvoice.getRelOrderId());
                            newDetail.setInvoiceCardId(invoiceCardId);
                            BeanUtil.copyProperties(itemVo, newDetail);
                            newDetail.setOrgId(fmsInputInvoice.getOrgId());
                            newDetail.setTenantId(fmsInputInvoice.getTenantId());
                            insertInvoiceCardDetailList.add(newDetail);
                        }
                    }
                }
            }
        }

        // ========== 统一删除开票明细卡片/明细行（所有校验通过后才执行删除） ==========
        // 原为循环内逐块删除：多块提交时"前面块已删、后面块版本校验失败后正常返回"会导致删除被提交、明细被清空
        if (CollUtil.isNotEmpty(deleteInvoiceCardRelCardIds)) {
            fmsInputInvoiceCardService.remove(new LambdaQueryWrapper<FmsInputInvoiceCard>()
                    .in(FmsInputInvoiceCard::getOrderCardId, deleteInvoiceCardRelCardIds));
            fmsInputInvoiceCardDetailService.remove(new LambdaQueryWrapper<FmsInputInvoiceCardDetail>()
                    .in(FmsInputInvoiceCardDetail::getOrderCardId, deleteInvoiceCardRelCardIds));
        }

        // ========== 2.统一批量落库（子表先删后插，主表/卡片批量更新）==========
        if (CollUtil.isNotEmpty(deleteProductCostCardIds)) {
            fmsInputRelCardProductService.remove(new LambdaQueryWrapper<FmsInputRelCardProduct>()
                    .in(FmsInputRelCardProduct::getOrderCardId, deleteProductCostCardIds));
            fmsInputRelCardCostService.remove(new LambdaQueryWrapper<FmsInputRelCardCost>()
                    .in(FmsInputRelCardCost::getOrderCardId, deleteProductCostCardIds));
        }
        // 仅在确认源单变更时同步其已存快照，普通核销保留原提交时点。
        fillPurchaseSubmitRates(fmsInputInvoices.stream()
                .filter(invoice -> CollUtil.isNotEmpty(changedIds) && changedIds.contains(invoice.getRelOrderId()))
                .collect(Collectors.toList()));
        updateBatchById(fmsInputInvoices);
        // 收票信息中被清空（null）的字段：updateById 默认忽略 null 字段无法落库，需显式置空，避免确认后仍显示旧值
        // （前端清空传空字符串的可随批量更新正常落库，此处仅处理 null）
        FmsInputInvoiceConfirmBaseVo confirmBase = queryVo.getBase();
        if (ObjectUtil.isNotNull(confirmBase)) {
            LambdaUpdateWrapper<FmsInputInvoice> clearWrapper = new LambdaUpdateWrapper<FmsInputInvoice>()
                    .in(FmsInputInvoice::getInvoiceId, inputInvoiceIds);
            boolean hasClear = false;
            if (confirmBase.getBillType() == null) {
                clearWrapper.set(FmsInputInvoice::getBillType, null);
                hasClear = true;
            }
            if (confirmBase.getBillingName() == null) {
                clearWrapper.set(FmsInputInvoice::getBillingName, null);
                hasClear = true;
            }
            if (confirmBase.getTaxpayerNo() == null) {
                clearWrapper.set(FmsInputInvoice::getTaxpayerNo, null);
                hasClear = true;
            }
            if (confirmBase.getDepositBankName() == null) {
                clearWrapper.set(FmsInputInvoice::getDepositBankName, null);
                hasClear = true;
            }
            if (confirmBase.getDepositBankAccount() == null) {
                clearWrapper.set(FmsInputInvoice::getDepositBankAccount, null);
                hasClear = true;
            }
            if (confirmBase.getBillingAddress() == null) {
                clearWrapper.set(FmsInputInvoice::getBillingAddress, null);
                hasClear = true;
            }
            if (confirmBase.getContactPhone() == null) {
                clearWrapper.set(FmsInputInvoice::getContactPhone, null);
                hasClear = true;
            }
            if (confirmBase.getReceiveEmail() == null) {
                clearWrapper.set(FmsInputInvoice::getReceiveEmail, null);
                hasClear = true;
            }
            if (confirmBase.getReceivePhone() == null) {
                clearWrapper.set(FmsInputInvoice::getReceivePhone, null);
                hasClear = true;
            }
            if (hasClear) {
                update(clearWrapper);
            }
        }
        fmsInputRelCardService.updateBatchById(updateRelCardList);
        if (CollUtil.isNotEmpty(insertProductList)) {
            fmsInputRelCardProductService.saveBatch(insertProductList);
        }
        if (CollUtil.isNotEmpty(insertCostList)) {
            fmsInputRelCardCostService.saveBatch(insertCostList);
        }
        if (CollUtil.isNotEmpty(insertInvoiceCardList)) {
            fmsInputInvoiceCardService.saveBatch(insertInvoiceCardList);
        }
        if (CollUtil.isNotEmpty(insertInvoiceCardDetailList)) {
            fmsInputInvoiceCardDetailService.saveBatch(insertInvoiceCardDetailList);
        }

        // ========== 3.回填源单收票状态 ==========
        resetSourceOrderReceiptStatus(relCards);

        // ========== 4.新增的发票存根 ==========
        List<FmsInvoiceStub> insertStubs = new ArrayList<>();
        List<FmsInvoiceStubWriteOffDetail> insertWriteOffDetails = new ArrayList<>();
        if (CollUtil.isNotEmpty(queryVo.getNewStubs())) {
            for (FmsInputInvoiceStubConfirmVo newStub : queryVo.getNewStubs()) {
                FmsInvoiceStub stub = new FmsInvoiceStub();
                long stubId = IdWorker.getId();
                stub.setInvoiceStubId(stubId);
                stub.setInvoiceNum(newStub.getInvoiceNum());
                stub.setInvoiceDate(newStub.getInvoiceDate());
                stub.setSellerName(newStub.getSellerName());
                stub.setTotalAmount(newStub.getTotalAmount());
                stub.setWrittenOffAmount(newStub.getWrittenOffAmount());
                // 统一重算未核销金额与核销状态：0未核销 1部分核销 2已核销（含0.01容差）
                FmsInvoiceStubService.recalcWriteOffFields(stub);
                stub.setOrgId(user.getOrgId());
                // 发票流向：1进项发票
                stub.setInvoiceType(1);

                // 核销明细（该存根分摊到各进项发票的核销金额）
                if (CollUtil.isNotEmpty(newStub.getStubWriteOffItemList())) {
                    for (FmsInvoiceStubWriteOffInputConfirmItemVo itemVo : newStub.getStubWriteOffItemList()) {
                        FmsInputInvoice invoice = inputInvoiceMap.get(itemVo.getInputInvoiceId());
                        insertWriteOffDetails.add(buildNewInputWriteOffDetail(stubId, itemVo, invoice, user));
                    }
                }
                // 保存发票原件文件关系
                sysFileService.updateFileRelated(newStub.getFileReq(), stubId);
                insertStubs.add(stub);
            }
        }

        // ========== 5.修改的核销记录（删除生成负向冲销 + 新增核销明细）==========
        List<FmsInvoiceStubWriteOffDetail> insertMinusList = new ArrayList<>();
        List<FmsInvoiceStubWriteOffDetail> updateOldList = new ArrayList<>();
        List<FmsInputInvoiceStubConfirmUpdateVo> updateStubs = queryVo.getUpdateStubs();
        if (CollUtil.isNotEmpty(updateStubs)) {
            buildUpdateInputStubsInfos(updateStubs, user, insertMinusList, updateOldList, inputInvoiceMap, insertWriteOffDetails);
        }

        // 批量插入发票存根
        if (CollUtil.isNotEmpty(insertStubs)) {
            fmsInvoiceStubService.saveBatch(insertStubs);
        }
        // 批量插入负向冲销流水
        if (CollUtil.isNotEmpty(insertMinusList)) {
            fmsInvoiceStubWriteOffDetailService.saveBatch(insertMinusList);
        }
        // 批量插入核销明细
        if (CollUtil.isNotEmpty(insertWriteOffDetails)) {
            fmsInvoiceStubWriteOffDetailService.saveBatch(insertWriteOffDetails);
        }
        // 批量更新原核销记录的对冲标记
        if (CollUtil.isNotEmpty(updateOldList)) {
            fmsInvoiceStubWriteOffDetailService.updateBatchById(updateOldList);
        }

        // ========== 6.刷新修改过的发票存根核销金额/未核销金额/核销状态 ==========
        if (CollUtil.isNotEmpty(updateStubIds)) {
            fmsInvoiceStubService.refreshStubWrittenOffStatus(updateStubIds);
        }

        return BaseResult.ofSuccess(true);
    }

    /**
     * 过滤指定类型的关联单据id（去重升序，用于源单行级锁）
     */
    private List<Long> filterSourceOrderIds(List<FmsInputInvoiceConfirmRelCardVo> relCards, Integer sourceOrderType) {
        return relCards.stream()
                .filter(relCard -> sourceOrderType.equals(relCard.getSourceOrderType()))
                .map(FmsInputInvoiceConfirmRelCardVo::getSourceOrderId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * 批量复制采购订单提交汇率，新增、编辑及源单变更确认均不采用页面回传率。
     *
     * @param invoices 本次需要同步源单快照的进项发票
     */
    private void fillPurchaseSubmitRates(List<FmsInputInvoice> invoices) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> purchaseIds = invoices.stream()
                .filter(invoice -> BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(invoice.getRelOrderType()))
                .map(FmsInputInvoice::getRelOrderId).distinct().collect(Collectors.toList());
        Map<Long, BizPurchaseOrderBase> orders = new HashMap<>();
        if (CollUtil.isNotEmpty(purchaseIds)) {
            orders = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .select(BizPurchaseOrderBase::getOrderId, BizPurchaseOrderBase::getSubmitDateRate)
                            .eq(BizPurchaseOrderBase::getOrgId, simpleUser.getOrgId())
                            .in(BizPurchaseOrderBase::getOrderId, purchaseIds)).stream()
                    .collect(Collectors.toMap(BizPurchaseOrderBase::getOrderId, Function.identity()));
        }
        for (FmsInputInvoice invoice : invoices) {
            if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(invoice.getRelOrderType())) {
                BizPurchaseOrderBase order = orders.get(invoice.getRelOrderId());
                if (order == null) {
                    throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
                }
                invoice.setRelSubmitDateRate(order.getSubmitDateRate());
            } else {
                // 其他来源没有订单提交汇率，不能遗留之前关联采购单的快照。
                invoice.setRelSubmitDateRate(null);
            }
        }
    }

    /**
     * 回填主表收票信息（对应销项 resetOutputBaseInfo）
     */
    private void resetInputBaseInfo(FmsInputInvoiceEditConfirmReqVo queryVo, FmsInputInvoiceConfirmRelCardVo relCardVo,
                                    FmsInputInvoice fmsInputInvoice, List<Long> changedIds) {
        FmsInputInvoiceConfirmBaseVo base = queryVo.getBase();
        // 源单变更的发票确认后回归正常状态
        if (CollUtil.isNotEmpty(changedIds) && changedIds.contains(fmsInputInvoice.getRelOrderId())) {
            fmsInputInvoice.setIsSourceChanged(0);
            fmsInputInvoice.setIsSourceRevoke(0);
            // 源单变更后关联单据版本同步为源单当前版本
            fmsInputInvoice.setRelOrderVersion(relCardVo.getSourceOrderVersion());
            fmsInputInvoice.setRelOrderAmount(relCardVo.getRelOrderAmount());
            fmsInputInvoice.setRelOrderCurrency(relCardVo.getRelOrderCurrency());
            fmsInputInvoice.setRelBaseCurrencyAmount(relCardVo.getBaseCurrencyAmount());
            fmsInputInvoice.setRelBaseCurrency(CharSequenceUtil.blankToDefault(
                    relCardVo.getBaseCurrency(), OrgBaseCurrencyContext.currentBaseCurrency()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        fmsInputInvoice.setReceiverId(user.getUserId());
        fmsInputInvoice.setReceiverName(user.getRealName());
        fmsInputInvoice.setIsAbnormal(0);
        fmsInputInvoice.setBillType(base.getBillType());
        fmsInputInvoice.setBillingName(base.getBillingName());
        fmsInputInvoice.setTaxpayerNo(base.getTaxpayerNo());
        fmsInputInvoice.setDepositBankName(base.getDepositBankName());
        fmsInputInvoice.setDepositBankAccount(base.getDepositBankAccount());
        fmsInputInvoice.setBillingAddress(base.getBillingAddress());
        fmsInputInvoice.setContactPhone(base.getContactPhone());
        fmsInputInvoice.setReceiveEmail(base.getReceiveEmail());
        fmsInputInvoice.setReceivePhone(base.getReceivePhone());
        fmsInputInvoice.setUnInvoicedAmount(relCardVo.getUnInvoicedAmount());
        fmsInputInvoice.setInvoicedAmount(relCardVo.getInvoicedAmount());
    }

    /**
     * 收票金额容差：已收票金额与订单本位币金额差值的绝对值不超过该值时，视为全额收票
     */
    private static final BigDecimal RECEIPT_AMOUNT_TOLERANCE = new BigDecimal("0.01");

    /**
     * 回填源单收票状态（对应销项 resetSaleOrderInvoiceStatus）
     * 普通订单按有效收票金额判断未收票、部分收票、已收票；采购订单当前原币金额为零时保持无需收票。
     *
     * @param relCards 本次确认的源单收票卡片
     */
    private void resetSourceOrderReceiptStatus(List<FmsInputInvoiceConfirmRelCardVo> relCards) {
        Map<Integer, List<Long>> purchaseStatusGroup = new HashMap<>();
        // 采购订单/结算单收票状态口径为1-未收票 2-部分收票 3-已收票
        Map<Integer, List<Long>> settlementStatusGroup = new HashMap<>();
        for (FmsInputInvoiceConfirmRelCardVo relCard : relCards) {
            Long sourceOrderId = relCard.getSourceOrderId();
            Integer sourceOrderType = relCard.getSourceOrderType();
            if (sourceOrderId == null || sourceOrderType == null) {
                continue;
            }
            BigDecimal baseAmt = Optional.ofNullable(relCard.getBaseCurrencyAmount()).orElse(BigDecimal.ZERO);
            BigDecimal invoicedAmt = Optional.ofNullable(relCard.getInvoicedAmount()).orElse(BigDecimal.ZERO);
            // 作废卡片：已收票金额取负
//            if (Integer.valueOf(1).equals(relCard.getIsCancel())) {
//                invoicedAmt = invoicedAmt.negate();
//            }
            int receiptStatus;
            if (invoicedAmt.compareTo(BigDecimal.ZERO) == 0) {
                receiptStatus = 1; // 未收票
            } else if (baseAmt.subtract(invoicedAmt).compareTo(RECEIPT_AMOUNT_TOLERANCE) < 0) {
                // 本位币金额-已收票金额 < 0.01 视为全额收票；超额收票时差值为负恒成立；等于0.01不判已收票
                receiptStatus = 3; // 已收票
            } else {
                receiptStatus = 2; // 部分收票
            }
            if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrderType)) {
                purchaseStatusGroup.computeIfAbsent(receiptStatus, k -> new ArrayList<>()).add(sourceOrderId);
            } else if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(sourceOrderType)) {
                settlementStatusGroup.computeIfAbsent(receiptStatus, k -> new ArrayList<>()).add(sourceOrderId);
            }
            // 付款申请单/费用报销单/差旅报销单源单无收票状态字段，不回填（收票金额记录在进项发票主表）
        }

        // 批量更新采购订单收票状态（invoice_status：1未收票 2部分收票 3已收票，FmsReceiptedInvoiceStatusEnum）
        for (Map.Entry<Integer, List<Long>> entry : purchaseStatusGroup.entrySet()) {
            // 采购单按当前原币金额保护无需收票状态，不影响物流结算单及其他源单。
            purchaseOrderService.updateInvoicingStatus(entry.getValue(), entry.getKey());
        }

        // 批量更新物流结算单收票状态（invoicing_status：1未收票 2部分收票 3已收票）
        for (Map.Entry<Integer, List<Long>> entry : settlementStatusGroup.entrySet()) {
            settlementBaseService.lambdaUpdate()
                    .set(WmsSettlementBase::getInvoicingStatus, entry.getKey())
                    .in(WmsSettlementBase::getSettlementId, entry.getValue())
                    .update();
        }
    }

    /**
     * 组装修改发票存根的核销记录（对应销项 buildUpdateStubsInfos）
     * 删除的核销：生成负向冲销流水，原记录仅置 offsetFlag=1（status 保持不变）
     * 新增的核销：构建新的核销明细
     */
    private void buildUpdateInputStubsInfos(List<FmsInputInvoiceStubConfirmUpdateVo> updateStubs, SecurityUserInfo user,
                                            List<FmsInvoiceStubWriteOffDetail> insertMinusList,
                                            List<FmsInvoiceStubWriteOffDetail> updateOldList,
                                            Map<Long, FmsInputInvoice> inputInvoiceMap,
                                            List<FmsInvoiceStubWriteOffDetail> insertWriteOffDetails) {
        for (FmsInputInvoiceStubConfirmUpdateVo updateStub : updateStubs) {
            // 删除的核销记录
            List<Long> delWriteOffDetailIds = updateStub.getDelWriteOffDetailIds();
            if (CollUtil.isNotEmpty(delWriteOffDetailIds)) {
                // 已对冲（offsetFlag=1）的明细不重复生成负向流水，防止重复回退未核销金额
                List<FmsInvoiceStubWriteOffDetail> writeOffDetails = fmsInvoiceStubWriteOffDetailService.getBaseMapper().selectByIds(delWriteOffDetailIds)
                        .stream()
                        .filter(detail -> !Integer.valueOf(1).equals(detail.getOffsetFlag()))
                        .collect(Collectors.toList());
                for (FmsInvoiceStubWriteOffDetail oldDetail : writeOffDetails) {
                    insertMinusList.add(buildInputMinusWriteOffDetail(oldDetail, user));
                    // 更新原始记录：只修改offsetFlag，status保持1不变！！
                    oldDetail.setOffsetFlag(1);
                    updateOldList.add(oldDetail);
                }
            }
            // 新增的核销记录
            List<FmsInvoiceStubWriteOffInputConfirmItemVo> addWriteOffItemList = updateStub.getAddWriteOffItemList();
            if (CollUtil.isNotEmpty(addWriteOffItemList)) {
                for (FmsInvoiceStubWriteOffInputConfirmItemVo itemVo : addWriteOffItemList) {
                    FmsInputInvoice invoice = inputInvoiceMap.get(itemVo.getInputInvoiceId());
                    insertWriteOffDetails.add(buildNewInputWriteOffDetail(itemVo.getInvoiceStubId(), itemVo, invoice, user));
                }
            }
        }
    }

    /**
     * 构建进项发票核销明细（对应销项 buildNewWriteOffDetail；sourceInvoiceType=1 进项）
     */
    private FmsInvoiceStubWriteOffDetail buildNewInputWriteOffDetail(Long invoiceStubId,
                                                                     FmsInvoiceStubWriteOffInputConfirmItemVo itemVo,
                                                                     FmsInputInvoice fmsInputInvoice,
                                                                     SecurityUserInfo user) {
        FmsInvoiceStubWriteOffDetail writeOffDetail = new FmsInvoiceStubWriteOffDetail();
        writeOffDetail.setInvoiceStubId(invoiceStubId);
        // 进项发票
        writeOffDetail.setSourceInvoiceType(1);
        writeOffDetail.setSourceInvoiceId(itemVo.getInputInvoiceId());
        // 源单信息
        writeOffDetail.setSourceOrderId(itemVo.getSourceOrderId());
        writeOffDetail.setSourceOrderCode(itemVo.getSourceOrderCode());
        writeOffDetail.setSourceOrderType(itemVo.getSourceOrderType());
        if (ObjectUtil.isNotNull(fmsInputInvoice)) {
            // 存根法定人民币口径：发票本位币金额折算为 CNY 面额落库（CNY 本位组织恒等，行为不变）
            writeOffDetail.setSourceAmount(
                    CurrencyRateConvertUtil.convertMultiCurrency(SupportCurrencyEnum.CNY.getCurrencyNameEn(), fmsInputInvoice.getRelBaseCurrencyAmount()));
            writeOffDetail.setSourcePreparedBy(fmsInputInvoice.getRelOrderCreateBy());
            writeOffDetail.setSourcePreparedName(fmsInputInvoice.getRelOrderCreateName());
        }
        // 币种口径与销项一致，固定人民币
        writeOffDetail.setCurrencyType("CNY");
        writeOffDetail.setWriteOffAmount(itemVo.getWriteOffAmount());
        writeOffDetail.setOperatorId(user.getUserId());
        writeOffDetail.setOperatorName(user.getRealName());
        writeOffDetail.setWriteOffDate(new Date());
        writeOffDetail.setOrgId(user.getOrgId());
        writeOffDetail.setStatus(1);
        writeOffDetail.setOffsetFlag(0);
        // 幂等键口径与销项一致：进项发票类型(1) + 存根id + 进项发票id + 源单id
        writeOffDetail.setIdempotentKey(String.format("%d%d%d%d", 1, invoiceStubId, itemVo.getInputInvoiceId(), itemVo.getSourceOrderId()));
        return writeOffDetail;
    }

    /**
     * 构建负向冲销核销流水（对应销项 bulidMinusWriteOffDetail）
     * 金额取负并关联被冲销的原核销明细
     */
    private FmsInvoiceStubWriteOffDetail buildInputMinusWriteOffDetail(FmsInvoiceStubWriteOffDetail oldDetail, SecurityUserInfo user) {
        FmsInvoiceStubWriteOffDetail minusDetail = new FmsInvoiceStubWriteOffDetail();
        BeanUtil.copyProperties(oldDetail, minusDetail);
        minusDetail.setWriteOffDetailId(IdWorker.getId());
        minusDetail.setWriteOffAmount(oldDetail.getWriteOffAmount() == null ? null : oldDetail.getWriteOffAmount().negate());
        // 关联被冲销的原核销明细
        minusDetail.setRefWriteOffDetailId(oldDetail.getWriteOffDetailId());
        minusDetail.setOperatorId(user.getUserId());
        minusDetail.setOperatorName(user.getRealName());
        minusDetail.setWriteOffDate(new Date());
        minusDetail.setStatus(1);
        minusDetail.setOffsetFlag(1);
        // 幂等键口径与销项一致：与被冲销的原核销明细相同
        minusDetail.setIdempotentKey(String.format("%d%d%d%d", oldDetail.getSourceInvoiceType(), oldDetail.getInvoiceStubId(),
                oldDetail.getSourceInvoiceId(), oldDetail.getSourceOrderId()));
        return minusDetail;
    }

    /**
     * 刷新进项发票发票存根列表（对应销项 queryRelInvoiceReceiptList）
     * 根据来源单据id列表查询对应进项发票已核销关联的发票存根（含核销明细、发票原件附件）
     *
     * @param relOrderIds 来源单据id列表
     * @return 发票存根列表
     */
    public BaseResult<List<FmsInputInvoiceStubEditVo>> queryRelInvoiceReceiptList(List<Long> relOrderIds) {
        // 1.查询来源单据对应的进项发票
        List<FmsInputInvoice> fmsInputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getRelOrderId, relOrderIds)
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        // 2.查询进项发票已核销关联的发票存根
        return BaseResult.ofSuccess(fmsInvoiceStubService.getRelInvoiceStubForEditForInput(fmsInputInvoices,
                BizSourceBillTypeEnum.INPUT_INVOICE.getValue(), SecurityUtil.getUser().getOrgId()));
    }

    /**
     * 发票存根-选择发票分页（对应销项 allInvoiceStubList）
     * 查询可选择发票存根：发票流向为进项（invoice_type=1）且未核销金额>0，并填充发票原件附件
     *
     * @param queryVo 筛选条件
     * @return 可选发票存根分页
     */
    public BaseResult<Page<FmsInvoiceStubSelectRespVo>> allInvoiceStubList(FmsInvoiceStubInputSelectQueryVo queryVo) {
        Page<FmsInvoiceStubSelectRespVo> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        queryVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (CollUtil.isNotEmpty(queryVo.getDrawers())) {
            boolean hasNullFlag = queryVo.getDrawers().contains("-99");
            if (hasNullFlag) {
                queryVo.setDrawerNameIsNull(Boolean.TRUE);
            }
        }
        if (CollUtil.isNotEmpty(queryVo.getSellerNames())) {
            boolean hasNullFlag = queryVo.getSellerNames().contains("-99");
            if (hasNullFlag) {
                queryVo.setSellerNameIsNull(Boolean.TRUE);
            }
        }
        if (CollUtil.isNotEmpty(queryVo.getBuyerNames())) {
            boolean hasNullFlag = queryVo.getBuyerNames().contains("-99");
            if (hasNullFlag) {
                queryVo.setBuyerNameIsNull(Boolean.TRUE);
            }
        }
        return BaseResult.ofSuccess(fmsInvoiceStubService.getUsableInputInvoiceStubPage(page, queryVo));
    }

    /**
     * 发票存根-根据发票号码回填存根（对应销项 getInvoiceStubByInvoiceNo）
     * 查询发票流向为进项（invoice_type=1）的发票存根，返回第一条并填充发票原件附件
     *
     * @param invoiceNum 发票号码
     * @return 发票存根信息
     */
    public BaseResult<FmsInvoiceStubSelectRespVo> getInvoiceStubByInvoiceNo(String invoiceNum) {
        // 1.按发票号码查询进项发票存根（invoice_type=1）
        List<FmsInvoiceStub> invoiceStubs = fmsInvoiceStubService.getInvoiceStubByInvoiceNo(invoiceNum.trim(), SecurityUtil.getUser().getOrgId(), 1);
        if (CollUtil.isNotEmpty(invoiceStubs)) {
            FmsInvoiceStub invoiceStub = invoiceStubs.get(0);
            // 2.转换为反参
            FmsInvoiceStubSelectRespVo respVo = new FmsInvoiceStubSelectRespVo();
            respVo.setInvoiceStubId(invoiceStub.getInvoiceStubId());
            respVo.setInvoiceNum(invoiceStub.getInvoiceNum());
            respVo.setInvoiceDate(invoiceStub.getInvoiceDate());
            respVo.setDrawerName(invoiceStub.getDrawerName());
            respVo.setSellerName(invoiceStub.getSellerName());
            respVo.setBuyerName(invoiceStub.getBuyerName());
            respVo.setTotalAmount(invoiceStub.getTotalAmount());
            respVo.setUnwrittenOffAmount(invoiceStub.getUnwrittenOffAmount());
            // 3.填充发票原件附件
            Map<Long, List<BizFileResp>> fileVoMap = fileRelatedSearchService
                    .getFullFileMapByObjId(Collections.singletonList(invoiceStub.getInvoiceStubId()),
                            FileObjTypeEnum.INVOICE_STUB.getObjType());
            respVo.setFileResp(fileVoMap.get(invoiceStub.getInvoiceStubId()));
            return BaseResult.ofSuccess(respVo);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 发票存根选择发票-开票人漏斗（对应销项 allInvoiceStubDrawerFunnelList，invoice_type=1）
     *
     * @param queryVo 筛选条件
     * @return 去重开票人列表
     */
    public BaseResult<Page<String>> allInvoiceStubDrawerFunnelList(FmsInvoiceStubInputSelectQueryVo queryVo) {
        Page<String> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return BaseResult.ofSuccess(fmsInvoiceStubService.allInputInvoiceStubDrawerFunnelList(page, queryVo));
    }

    /**
     * 发票存根选择发票-销售方名称漏斗（对应销项 allInvoiceStubSellerFunnelList，invoice_type=1）
     *
     * @param queryVo 筛选条件
     * @return 去重销售方名称列表
     */
    public BaseResult<Page<String>> allInvoiceStubSellerFunnelList(FmsInvoiceStubInputSelectQueryVo queryVo) {
        Page<String> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return BaseResult.ofSuccess(fmsInvoiceStubService.allInputInvoiceStubSellerFunnelList(page, queryVo));
    }

    /**
     * 发票存根选择发票-购买方名称漏斗（对应销项 allInvoiceStubBuyerFunnelList，invoice_type=1）
     *
     * @param queryVo 筛选条件
     * @return 去重购买方名称列表
     */
    public BaseResult<Page<String>> allInvoiceStubBuyerFunnelList(FmsInvoiceStubInputSelectQueryVo queryVo) {
        Page<String> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return BaseResult.ofSuccess(fmsInvoiceStubService.allInputInvoiceStubBuyerFunnelList(page, queryVo));
    }

    /**
     * 查询进项发票分页列表
     * 一行 = 一张进项发票（1:1 关联源单），单据编号/类型/状态/日期取自源单，
     * 付款信息按源单实时关联，收票信息为发票自身核销金额
     *
     * @param queryReq 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<FmsInputInvoicePageVo>> getInvoicePage(FmsInputInvoiceQueryVo queryReq) {
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }
        queryReq.setOrgId(SecurityUtil.getUser().getOrgId());
        // 收票人漏斗的 -99 代表"空"（receiverFunnel 以 IFNULL(x,-99) 返回空选项），
        // -99 混在 IN 里会导致检索结果为空，这里拆分为"空值标记 + 真实收票人id"（缺陷：按空枚举值检索结果为空）
        List<Long> receiverIds = queryReq.getReceiverIds();
        if (CollUtil.isNotEmpty(receiverIds) && receiverIds.contains(-99L)) {
            queryReq.setReceiverEmptySelected(Boolean.TRUE);
            queryReq.setReceiverIds(receiverIds.stream()
                    .filter(id -> !Objects.equals(id, -99L))
                    .collect(Collectors.toList()));
        }
        // 排序字段转换
        List<SortVO> sorts = queryReq.getSorts();
        if (CollUtil.isNotEmpty(sorts)) {
            for (SortVO sort : sorts) {
                // 将驼峰转下划线
                String dbKey = StrUtil.toUnderlineCase(sort.getSortKey());
                sort.setSortKey(dbKey);
            }
        }

        Page<FmsInputInvoicePageVo> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<FmsInputInvoicePageVo> invoicePage = baseMapper.getInvoicePage(queryReq, page);
        if (CollUtil.isEmpty(invoicePage.getRecords())) {
            return BaseResult.ofSuccess(invoicePage);
        }
//        Locale locale = UserLocaleContextHolder.getLocale();
//        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
//        invoicePage.getRecords().forEach(i -> {
//            if (ObjectUtil.equals(i.getRelOrderCreateBy(), CommonConstants.SYSTEM_BY)) {
//                i.setRelOrderCreateName(systemCreator);
//            }
//        });
        return BaseResult.ofSuccess(invoicePage);
    }

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    public BaseResult<Page<SysUser>> creatorsFunnel(FmsInputInvoiceQueryVo queryReq) {
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }
        queryReq.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<SysUser> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<SysUser> data = baseMapper.selectCreators(page, queryReq);
        if (CollUtil.isEmpty(data.getRecords())) {
            return BaseResult.ofSuccess(page);
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        data.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(systemCreator);
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<String>> currenciesFunnel(FmsInputInvoiceQueryVo queryReq) {
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }
        queryReq.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<String> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<String> data = baseMapper.selectCurrencies(page, queryReq);
        return BaseResult.ofSuccess(data);

    }

    public BaseResult<Page<SysUser>> receiverFunnel(FmsInputInvoiceQueryVo queryReq) {
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }
        queryReq.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<SysUser> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<SysUser> data = baseMapper.receiverFunnel(page, queryReq);
        if (CollUtil.isEmpty(data.getRecords())) {
            return BaseResult.ofSuccess(page);
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        data.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(systemCreator);
            }
        });
        return BaseResult.ofSuccess(data);
    }


    public BaseResult<Page<DownListTypeVo>> sourceTypeFunnel(FmsInputInvoiceQueryVo queryReq) {
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }
        queryReq.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListTypeVo> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<DownListTypeVo> data = baseMapper.sourceTypeFunnel(page, queryReq);
        if (CollUtil.isEmpty(data.getRecords())) {
            return BaseResult.ofSuccess(page);
        }
        List<DownListTypeVo> records = data.getRecords();
        records.forEach(i -> {
            Integer type = i.getType();
            BizSourceBillTypeEnum byValue = BizSourceBillTypeEnum.getByValue(type);
            if (byValue != null) {
                i.setValue(byValue.getDesc());
            }
        });

        return BaseResult.ofSuccess(data);
    }


    /**
     * 业务伙伴漏斗
     *
     * @return 业务伙伴漏斗
     */
    public BaseResult<List<String>> businessPartners() {
        List<String> data = baseMapper.selectBusinessPartners(new PermissionParamVo(), SecurityUtil.getUser().getOrgId());

        // 将 null 值排序到第一个位置
        data.sort((s1, s2) -> {
            if (CharSequenceUtil.isBlank(s1) && CharSequenceUtil.isBlank(s2)) {
                return 0;
            }
            if (CharSequenceUtil.isBlank(s1)) {
                return -1;
            }
            if (CharSequenceUtil.isBlank(s2)) {
                return 1;
            }
            return 0;
        });

        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        data.replaceAll(s -> CharSequenceUtil.isBlank(s) ? nullStr : s);
        return BaseResult.ofSuccess(data);
    }

    /**
     * 获取业务单据编码（文件管理-发票原件展示单据编号）
     *
     * @param ids 进项发票主键集合
     * @return 业务信息集合
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<FmsInputInvoice> manages = this.list(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getInvoiceId, ids));
        for (FmsInputInvoice info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getInvoiceCode());
            model.setObjId(info.getInvoiceId());
            codes.add(model);
        }
        return codes;
    }


}
