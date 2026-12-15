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
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.enums.BizInvoicedStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizSaleOrderCompleteConditionService;
import com.huake.erp.business.service.BizSaleOrderCompleteJudgeService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.business.vo.req.BizSaleOrderOwnerProductAndCostReqVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductAndCostRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.CrmBillingInfoService;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.vo.req.CrmBillingInfoReqVo;
import com.huake.erp.crm.vo.resp.CrmBillingInfoPageVo;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsOutputInvoiceMapper;
import com.huake.erp.fms.entity.FmsInvoiceStub;
import com.huake.erp.fms.entity.FmsInvoiceStubWriteOffDetail;
import com.huake.erp.fms.entity.FmsInvoicingApplication;
import com.huake.erp.fms.entity.FmsInvoicingApplicationCardCost;
import com.huake.erp.fms.entity.FmsInvoicingApplicationCardProduct;
import com.huake.erp.fms.entity.FmsInvoicingApplicationInvoiceCard;
import com.huake.erp.fms.entity.FmsInvoicingApplicationInvoiceCardDetail;
import com.huake.erp.fms.entity.FmsInvoicingApplicationRelationOrderCard;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.entity.FmsOutputInvoiceCard;
import com.huake.erp.fms.entity.FmsOutputInvoiceCardDetail;
import com.huake.erp.fms.entity.FmsOutputRelApply;
import com.huake.erp.fms.entity.FmsOutputRelCard;
import com.huake.erp.fms.entity.FmsOutputRelCardCost;
import com.huake.erp.fms.entity.FmsOutputRelCardProduct;
import com.huake.erp.fms.vo.req.FmsInvoiceStubSelectQueryVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubWriteOffConfirmItemVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceAppendGenerateVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceConfirmBaseVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceConfirmRelCardVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceEditConfirmReqVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceNewGenerateVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceQueryVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceStubConfirmUpdateVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceStubConfirmVo;
import com.huake.erp.fms.vo.req.FmsOutputRelatedSaleCardQueryVo;
import com.huake.erp.fms.vo.req.FmsOutputRelatedSaleOrderFunnelQueryVo;
import com.huake.erp.fms.vo.req.FmsOutputRelatedSaleOrderQueryVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceRelOrderInfoRespVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubSelectRespVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceCostVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceEditBaseVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceEditDetailResp;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceInvoiceCardVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceItemVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoicePageVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceProductVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceReceiveRecordVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceRelCardEditVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceRelCardViewVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubEditVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubViewVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceViewBaseVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceViewDetailResp;
import com.huake.erp.fms.vo.resp.FmsOutputRelatedDocsEditVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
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
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysHsCodeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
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
 * 销项发票(FmsOutputInvoice)表服务实现类
 *
 * @author jiangzc
 * @since 2023-06-15
 */

@Service
@Slf4j
public class FmsOutputInvoiceService extends ServiceImpl<FmsOutputInvoiceMapper, FmsOutputInvoice> {

    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private FmsOutputInvoiceService selfService;
    @Resource
    private FmsOutputRelApplyService invoiceRelApplyService;
    @Resource
    private FmsOutputRelCardService outputRelCardService;
    @Resource
    private FmsOutputRelCardProductService outputRelCardProductService;
    @Resource
    private FmsOutputRelCardCostService outputRelCardCostService;
    @Resource
    private FmsOutputInvoiceCardService outputInvoiceCardService;

    @Resource
    private FmsOutputInvoiceCardDetailService outputInvoiceCardDetailService;


    @Resource
    private FmsInvoicingOrderService invoicingOrderService;

    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;

    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizSaleOrderCompleteConditionService saleOrderCompleteConditionService;
    @Resource
    private BizSaleOrderCompleteJudgeService saleOrderCompleteJudgeService;

    @Resource
    private PdInfoDetailService pdInfoDetailService;

    @Resource
    private FmsOutputInvoiceRelationOrderProductService outputInvoiceRelationOrderProductService;

    @Resource
    private BizCostService bizCostService;

    @Resource
    private FmsOutputInvoiceRelationOrderCostService outputInvoiceRelationOrderCostService;

    @Resource
    private FmsOutputInvoiceInfoService outputInvoiceInfoService;

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private FmsInvoicingApplicationService invoicingApplicationService;

    @Resource
    private WmsOrderTraceService orderTraceService;

    @Resource
    private FmsCollectionClaimService collectionClaimService;
    @Resource
    private FmsCollectionClaimRelateService collectionClaimRelateService;

    @Resource
    private WmsOutboundDeliveryBaseService wmsOutboundDeliveryBaseService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private FmsInputInvoiceService inputInvoiceService;

    @Resource
    private FmsConfirmedInvoiceInfoService confirmedInvoiceInfoService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private FmsInvoiceStubService fmsInvoiceStubService;

    @Resource
    private FmsInvoiceStubWriteOffDetailService fmsInvoiceStubWriteOffDetailService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;

    @Resource
    private BizDomesticOrderBaseService bizDomesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService bizExportOrderBaseService;
    @Resource
    private CrmBillingInfoService crmBillingInfoService;

    @Resource
    private SysHsCodeService sysHsCodeService;
    @Resource
    private SysBaseDataService sysBaseDataService;


    /**
     * 开票申请单 生成销项发票
     *
     * @param newInsertGenerateVos
     * @param appendGenerateVos
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> generateOutputInvoiceFromInvoicingApplication(List<FmsOutputInvoiceNewGenerateVo> newInsertGenerateVos,
                                                                            List<FmsOutputInvoiceAppendGenerateVo> appendGenerateVos) {

        // todo 此处可能需要加锁 （新增的加锁）
        if (CollUtil.isNotEmpty(newInsertGenerateVos)) {

            List<FmsOutputInvoice> outputInvoices = new ArrayList<>();
            List<FmsOutputRelApply> relApplies = new ArrayList<>();
            List<FmsOutputRelCard> relationOrderCards = new ArrayList<>();
            List<FmsOutputRelCardProduct> products = new ArrayList<>();
            List<FmsOutputRelCardCost> costs = new ArrayList<>();
            List<FmsOutputInvoiceCard> invoiceInvoiceCards = new ArrayList<>();
            List<FmsOutputInvoiceCardDetail> invoiceInvoiceCardDetails = new ArrayList<>();

            buildNewGenerateInfos(newInsertGenerateVos, outputInvoices, relApplies,
                    relationOrderCards, products, costs, invoiceInvoiceCardDetails, invoiceInvoiceCards);
            // 新增
            saveBatch(outputInvoices);
            invoiceRelApplyService.saveBatch(relApplies);
            outputRelCardService.saveBatch(relationOrderCards);
            outputRelCardProductService.saveBatch(products);
            outputRelCardCostService.saveBatch(costs);
            outputInvoiceCardService.saveBatch(invoiceInvoiceCards);
            outputInvoiceCardDetailService.saveBatch(invoiceInvoiceCardDetails);
        }

        // 历史存在单据，修改等操作不允许进行
        if (CollUtil.isNotEmpty(appendGenerateVos)) {
            List<Long> saleOrderIds = appendGenerateVos.stream().map(FmsOutputInvoiceAppendGenerateVo::getSaleOrderId).toList();
            Map<Long, FmsOutputInvoiceAppendGenerateVo> saleOrderType = appendGenerateVos.stream().collect(Collectors.toMap(FmsOutputInvoiceAppendGenerateVo::getSaleOrderId, i -> i));
            // 查询现有的销项发票
            List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                    .in(FmsOutputInvoice::getSaleOrderId, saleOrderIds)
                    .eq(FmsOutputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
            if (CollUtil.isNotEmpty(fmsOutputInvoices)) {
                List<Long> invoiceIds = fmsOutputInvoices.stream().map(FmsOutputInvoice::getInvoiceId).toList();
                List<FmsOutputRelCard> relationOrderCards = outputRelCardService.getBaseMapper().selectList(new LambdaQueryWrapper<FmsOutputRelCard>()
                        .in(FmsOutputRelCard::getOutputInvoiceId, invoiceIds));

                Map<Long, Long> invoiceMap = fmsOutputInvoices.stream().collect(Collectors.toMap(FmsOutputInvoice::getInvoiceId, FmsOutputInvoice::getSaleOrderId));

                List<FmsOutputRelApply> relApplies = new ArrayList<>();
                List<FmsOutputInvoiceCard> invoiceInvoiceCards = new ArrayList<>();
                List<FmsOutputInvoiceCardDetail> invoiceInvoiceCardDetails = new ArrayList<>();
                buildAppendInfos(relationOrderCards, saleOrderType, relApplies, invoiceInvoiceCardDetails, invoiceInvoiceCards, invoiceMap);

                // 销项发票历史已生成：用本开票申请单的开票信息覆盖已存在的销项发票
                // （发票类型、开票名称、纳税人识别号、开户行名称、开户行账号、开票地址、联系电话、收票邮箱、收票电话）
                for (FmsOutputInvoice outputInvoice : fmsOutputInvoices) {
                    FmsOutputInvoiceAppendGenerateVo appendVo = saleOrderType.get(invoiceMap.get(outputInvoice.getInvoiceId()));
                    if (ObjectUtil.isNull(appendVo)) {
                        continue;
                    }
                    outputInvoice.setBillType(appendVo.getInvoiceType());
                    outputInvoice.setBillingName(appendVo.getBillingName());
                    outputInvoice.setTaxpayerNo(appendVo.getTaxpayerNo());
                    outputInvoice.setDepositBankName(appendVo.getDepositBankName());
                    outputInvoice.setDepositBankAccount(appendVo.getDepositBankAccount());
                    outputInvoice.setBillingAddress(appendVo.getBillingAddress());
                    outputInvoice.setContactPhone(appendVo.getContactPhone());
                    outputInvoice.setReceiveEmail(appendVo.getReceiveEmail());
                    outputInvoice.setReceivePhone(appendVo.getReceivePhone());
                }
                updateBatchById(fmsOutputInvoices);

                invoiceRelApplyService.saveBatch(relApplies);
                // 添加新的开票明细
                outputInvoiceCardService.saveBatch(invoiceInvoiceCards);
                outputInvoiceCardDetailService.saveBatch(invoiceInvoiceCardDetails);
            }
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 补齐销售订单快照的单据日期与单据状态
     * <p>开票申请单生成路径的 VO 不携带这两个字段，需回查源单补齐，
     * 否则销项发票列表的订单日期/开票状态展示为空。</p>
     */
    private void fillSaleOrderSnapshot(FmsOutputInvoice outputInvoice) {
        if (outputInvoice.getSaleOrderId() == null || outputInvoice.getSaleOrderType() == null) {
            return;
        }
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(outputInvoice.getSaleOrderType())) {
            BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.getById(outputInvoice.getSaleOrderId());
            if (domesticOrderBase != null) {
                outputInvoice.setSaleOrderDate(domesticOrderBase.getOrderDate());
                outputInvoice.setSaleOrderStatus(domesticOrderBase.getOrderStatus());
            }
        } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(outputInvoice.getSaleOrderType())) {
            BizExportOrderBase exportOrderBase = bizExportOrderBaseService.getById(outputInvoice.getSaleOrderId());
            if (exportOrderBase != null) {
                outputInvoice.setSaleOrderDate(exportOrderBase.getDocumentDate());
                outputInvoice.setSaleOrderStatus(exportOrderBase.getDocumentStatus());
            }
        }
    }

    private void buildNewGenerateInfos(List<FmsOutputInvoiceNewGenerateVo> newInsertGenerateVos,
                                       List<FmsOutputInvoice> outputInvoices,
                                       List<FmsOutputRelApply> relApplies,
                                       List<FmsOutputRelCard> relationOrderCards,
                                       List<FmsOutputRelCardProduct> products,
                                       List<FmsOutputRelCardCost> costs,
                                       List<FmsOutputInvoiceCardDetail> invoiceInvoiceCardDetails,
                                       List<FmsOutputInvoiceCard> invoiceInvoiceCards) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        for (FmsOutputInvoiceNewGenerateVo newInsertGenerateVo : newInsertGenerateVos) {

            // 基础信息
            FmsOutputInvoice outputInvoice = new FmsOutputInvoice();
            BeanUtil.copyProperties(newInsertGenerateVo, outputInvoice);

            long invoiceId = IdWorker.getId();
            outputInvoice.setInvoiceId(invoiceId);
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OUTPUT_INVOICE,
                    BizSourceBillTypeEnum.OUTPUT_INVOICE, invoiceId, outputInvoice.getInvoiceCode(), user.getOrgId(), user.getTenantId());
            outputInvoice.setInvoiceCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
            outputInvoice.setBillType(newInsertGenerateVo.getInvoiceType());
            outputInvoice.setOrgId(newInsertGenerateVo.getOrgId());
            outputInvoice.setCreateName(user.getRealName());
            outputInvoice.setBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
            outputInvoice.setUnInvoicedAmount(newInsertGenerateVo.getBaseCurrencyAmount());
            outputInvoice.setInvoicedAmount(BigDecimal.ZERO);

            // 需要从销售订单获取的参数
            outputInvoice.setSaleSubmitDateRate(newInsertGenerateVo.getSaleSubmitDateRate());
            outputInvoice.setSaleOrderCreateBy(newInsertGenerateVo.getSaleOrderCreatorId());
            outputInvoice.setSaleOrderCreateName(newInsertGenerateVo.getSaleOrderCreatorName());
            // 销售订单快照：单据日期/单据状态（生成 VO 不携带，回查源单补齐，避免列表订单日期/开票状态为空）
            fillSaleOrderSnapshot(outputInvoice);

            outputInvoices.add(outputInvoice);

            // 关联关系
            FmsOutputRelApply relApply = new FmsOutputRelApply();
            relApply.setOutputInvoiceId(invoiceId);
            relApply.setInvoicingApplicationId(newInsertGenerateVo.getSourceOrderId());
            relApply.setInvoicingApplicationNo(newInsertGenerateVo.getSourceOrderCode());
            relApply.setOrgId(newInsertGenerateVo.getOrgId());
            relApplies.add(relApply);

            // 卡片信息
            FmsInvoicingApplicationRelationOrderCard card = newInsertGenerateVo.getCard();
            FmsOutputRelCard relationOrderCard = new FmsOutputRelCard();
            BeanUtil.copyProperties(card, relationOrderCard);
            // 更新关联id
            long outputCardId = IdWorker.getId();
            relationOrderCard.setId(outputCardId);
            relationOrderCard.setOutputInvoiceId(invoiceId);
            relationOrderCard.setOrgId(newInsertGenerateVo.getOrgId());
            // 初始化已开票金额为零，未开票金额为订单本位币金额
            relationOrderCards.add(relationOrderCard);

            // 产品信息
            List<FmsInvoicingApplicationCardProduct> saleOrderProducts = newInsertGenerateVo.getSaleOrderProducts();

            for (FmsInvoicingApplicationCardProduct saleOrderProduct : saleOrderProducts) {
                FmsOutputRelCardProduct cardProduct = new FmsOutputRelCardProduct();
                BeanUtil.copyProperties(saleOrderProduct, cardProduct);

                cardProduct.setId(IdWorker.getId());
                cardProduct.setOutputInvoiceId(invoiceId);
                cardProduct.setOrderCardId(outputCardId);
                cardProduct.setOrgId(newInsertGenerateVo.getOrgId());

                products.add(cardProduct);
            }

            // 费用信息
            List<FmsInvoicingApplicationCardCost> saleOrderCosts = newInsertGenerateVo.getSaleOrderCosts();
            for (FmsInvoicingApplicationCardCost saleOrderCost : saleOrderCosts) {
                FmsOutputRelCardCost cardCost = new FmsOutputRelCardCost();
                BeanUtil.copyProperties(saleOrderCost, cardCost);

                cardCost.setId(IdWorker.getId());
                cardCost.setOutputInvoiceId(invoiceId);
                cardCost.setOrderCardId(outputCardId);
                cardCost.setOrgId(newInsertGenerateVo.getOrgId());
                costs.add(cardCost);
            }

            // 开票明细
            List<FmsInvoicingApplicationInvoiceCard> invoiceCards = newInsertGenerateVo.getSaleOrderInvoiceCards();
            List<FmsInvoicingApplicationInvoiceCardDetail> invoiceCardDetails = newInsertGenerateVo.getSaleOrderInvoiceCardDetails();
            Map<Long, List<FmsInvoicingApplicationInvoiceCardDetail>> invoiceCardDetailMap = invoiceCardDetails.stream()
                    .collect(Collectors.groupingBy(FmsInvoicingApplicationInvoiceCardDetail::getInvoiceCardId));

            for (FmsInvoicingApplicationInvoiceCard invoiceCard : invoiceCards) {
                List<FmsInvoicingApplicationInvoiceCardDetail> currentInvoiceCardDetails = invoiceCardDetailMap.get(invoiceCard.getId());

                FmsOutputInvoiceCard invoiceInvoiceCard = new FmsOutputInvoiceCard();
                BeanUtil.copyProperties(invoiceCard, invoiceInvoiceCard);
                long invoiceCardId = IdWorker.getId();
                invoiceInvoiceCard.setId(invoiceCardId);
                invoiceInvoiceCard.setOutputInvoiceId(invoiceId);
                invoiceInvoiceCard.setOrderCardId(outputCardId);
                invoiceInvoiceCard.setOrgId(newInsertGenerateVo.getOrgId());

                for (FmsInvoicingApplicationInvoiceCardDetail invoiceCardDetail : currentInvoiceCardDetails) {
                    FmsOutputInvoiceCardDetail invoiceInvoiceCardDetail = new FmsOutputInvoiceCardDetail();
                    BeanUtil.copyProperties(invoiceCardDetail, invoiceInvoiceCardDetail);

                    invoiceInvoiceCardDetail.setId(IdWorker.getId());
                    invoiceInvoiceCardDetail.setOutputInvoiceId(invoiceId);
                    invoiceInvoiceCardDetail.setOrderCardId(outputCardId);
                    invoiceInvoiceCardDetail.setInvoiceCardId(invoiceCardId);
                    invoiceInvoiceCardDetail.setOrgId(newInsertGenerateVo.getOrgId());
                    invoiceInvoiceCardDetails.add(invoiceInvoiceCardDetail);
                }
                invoiceInvoiceCards.add(invoiceInvoiceCard);
            }

        }
    }

    private static void buildAppendInfos(List<FmsOutputRelCard> relationOrderCards,
                                         Map<Long, FmsOutputInvoiceAppendGenerateVo> saleOrderType,
                                         List<FmsOutputRelApply> relApplies,
                                         List<FmsOutputInvoiceCardDetail> invoiceInvoiceCardDetails,
                                         List<FmsOutputInvoiceCard> invoiceInvoiceCards,
                                         Map<Long, Long> invoiceMap) {
        for (FmsOutputRelCard relationOrderCard : relationOrderCards) {
            Long outputInvoiceId = relationOrderCard.getOutputInvoiceId();
            Long saleOrderId = invoiceMap.get(outputInvoiceId);
            FmsOutputInvoiceAppendGenerateVo appendGenerateVo = saleOrderType.get(saleOrderId);
            if (ObjectUtil.isNull(appendGenerateVo)) {
                continue;
            }

            // 关联关系
            FmsOutputRelApply relApply = new FmsOutputRelApply();
            relApply.setOutputInvoiceId(relationOrderCard.getOutputInvoiceId());
            relApply.setInvoicingApplicationId(appendGenerateVo.getSourceOrderId());
            relApply.setInvoicingApplicationNo(appendGenerateVo.getSourceOrderCode());
            relApply.setOrgId(appendGenerateVo.getOrgId());
            relApplies.add(relApply);

            // 开票明细
            List<FmsInvoicingApplicationInvoiceCard> invoiceCards = appendGenerateVo.getSaleOrderInvoiceCards();
            List<FmsInvoicingApplicationInvoiceCardDetail> invoiceCardDetails = appendGenerateVo.getSaleOrderInvoiceCardDetails();
            Map<Long, List<FmsInvoicingApplicationInvoiceCardDetail>> invoiceCardDetailMap = invoiceCardDetails.stream()
                    .collect(Collectors.groupingBy(FmsInvoicingApplicationInvoiceCardDetail::getInvoiceCardId));
            for (FmsInvoicingApplicationInvoiceCard invoiceCard : invoiceCards) {
                List<FmsInvoicingApplicationInvoiceCardDetail> currentInvoiceCardDetails = invoiceCardDetailMap.get(invoiceCard.getId());

                FmsOutputInvoiceCard invoiceInvoiceCard = new FmsOutputInvoiceCard();
                BeanUtil.copyProperties(invoiceCard, invoiceInvoiceCard);
                long invoiceCardId = IdWorker.getId();
                invoiceInvoiceCard.setId(invoiceCardId);
                invoiceInvoiceCard.setOutputInvoiceId(relationOrderCard.getOutputInvoiceId());
                invoiceInvoiceCard.setOrderCardId(relationOrderCard.getId());
                invoiceInvoiceCard.setOrgId(appendGenerateVo.getOrgId());

                for (FmsInvoicingApplicationInvoiceCardDetail invoiceCardDetail : currentInvoiceCardDetails) {
                    FmsOutputInvoiceCardDetail invoiceInvoiceCardDetail = new FmsOutputInvoiceCardDetail();
                    BeanUtil.copyProperties(invoiceCardDetail, invoiceInvoiceCardDetail);

                    invoiceInvoiceCardDetail.setId(IdWorker.getId());
                    invoiceInvoiceCardDetail.setOutputInvoiceId(relationOrderCard.getOutputInvoiceId());
                    invoiceInvoiceCardDetail.setOrderCardId(relationOrderCard.getId());
                    invoiceInvoiceCardDetail.setInvoiceCardId(invoiceCardId);
                    invoiceInvoiceCardDetail.setOrgId(appendGenerateVo.getOrgId());
                    invoiceInvoiceCardDetails.add(invoiceInvoiceCardDetail);
                }
                invoiceInvoiceCards.add(invoiceInvoiceCard);
            }
        }
    }


    public void generateOutputInvoiceFromSystemSetting(Long saleOrderId, Integer saleOrderType, Long sourceOrderId,
                                                       Integer sourceOrderType, String sourceOrderCode, String sourceCreateName) {
        // 检查是否已经生成过 销项发票，如果生成了则直接跳过
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .eq(FmsOutputInvoice::getSaleOrderId, saleOrderId)
                .eq(FmsOutputInvoice::getSaleOrderType, saleOrderType)
                .eq(FmsOutputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isNotEmpty(fmsOutputInvoices)) {
            return;
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 生成销项发票
        FmsOutputInvoice outputInvoice = new FmsOutputInvoice();
        long outputInvoiceId = IdWorker.getId();
        outputInvoice.setInvoiceId(outputInvoiceId);
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OUTPUT_INVOICE,
                BizSourceBillTypeEnum.OUTPUT_INVOICE, outputInvoiceId, outputInvoice.getInvoiceCode(), user.getOrgId(), user.getTenantId());
        outputInvoice.setInvoiceCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        outputInvoice.setInvoiceDate(new Date());

        outputInvoice.setSaleOrderId(saleOrderId);
        outputInvoice.setSaleOrderType(saleOrderType);

        BizSaleOrderProductAndCostRespVo saleOrderProductAndCostInfo = new BizSaleOrderProductAndCostRespVo();
        // 获取销售订单信息
        copySaleInfos(saleOrderId, saleOrderType, outputInvoice, saleOrderProductAndCostInfo);

        // 校验 （销售订单金额为0，则不生成销项发票）
        if (outputInvoice.getBaseCurrencyAmount() == null || outputInvoice.getBaseCurrencyAmount().compareTo(BigDecimal.ZERO) == 0) {
            return;
        }

        // 卡片信息
        FmsOutputRelCard relCard = new FmsOutputRelCard();
        long relCardId = IdWorker.getId();
        relCard.setId(relCardId);
        relCard.setOutputInvoiceId(outputInvoiceId);
        relCard.setFeeMergeProduct(1);
        relCard.setAllocationRule(1);
        relCard.setOrgId(user.getOrgId());

        List<FmsOutputRelCardProduct> relCardProducts = new ArrayList<>();
        List<FmsOutputRelCardCost> relCardCosts = new ArrayList<>();
        buildCardNewProductAndCost(saleOrderId, saleOrderProductAndCostInfo, outputInvoiceId,
                relCardId, outputInvoice, user, relCardProducts, relCardCosts);

        // 开票明细
        FmsOutputInvoiceCard invoiceCard = new FmsOutputInvoiceCard();
        long invoiceCardId = IdWorker.getId();
        invoiceCard.setId(invoiceCardId);
        invoiceCard.setOutputInvoiceId(outputInvoiceId);
        invoiceCard.setOrderCardId(relCardId);
        invoiceCard.setOrgId(user.getOrgId());
        invoiceCard.setSourceOrderId(saleOrderId);
        invoiceCard.setEmptySize(0);
        invoiceCard.setSort(0);

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalTaxAmount = BigDecimal.ZERO;

        // 需要查询海关编码的税额，用于计算开票明细的单价，税额等数据
        List<FmsOutputInvoiceCardDetail> invoiceInvoiceCardDetails = new ArrayList<>();
        buildNewInvoiceCardInfos(saleOrderProductAndCostInfo,
                user, totalAmount, totalTaxAmount,
                invoiceInvoiceCardDetails, invoiceCard);

        // 开票信息
        Long customerId = outputInvoice.getCustomerId();
        if (ObjectUtil.isNotNull(customerId)) {
            CrmBillingInfoReqVo reqVo = new CrmBillingInfoReqVo();
            reqVo.setCustomerId(customerId);
            BaseResult<List<CrmBillingInfoPageVo>> all = crmBillingInfoService.findAll(reqVo);
            if (all.isSuccess() && CollUtil.isNotEmpty(all.getData())) {
                CrmBillingInfoPageVo crmBillingInfo = all.getData().get(0);
                outputInvoice.setBillingName(crmBillingInfo.getBillingName());
                outputInvoice.setTaxpayerNo(crmBillingInfo.getTaxpayerNo());
                outputInvoice.setDepositBankName(crmBillingInfo.getBankName());
                outputInvoice.setDepositBankAccount(crmBillingInfo.getBankAccount());
                outputInvoice.setBillingAddress(crmBillingInfo.getBillingAddress());
                outputInvoice.setContactPhone(crmBillingInfo.getTelephone());
                outputInvoice.setReceiveEmail(crmBillingInfo.getInvoicingEmail());
                outputInvoice.setReceivePhone(crmBillingInfo.getTelephone());
            }
        }
        // 源单信息
        outputInvoice.setSourceOrderId(sourceOrderId);
        outputInvoice.setSourceOrderType(sourceOrderType);
        outputInvoice.setSourceOrderCode(sourceOrderCode);
        outputInvoice.setSourceCreateName(sourceCreateName);
        outputInvoice.setCreateName(user.getRealName());
        // 开票信息
        outputInvoice.setOrgId(user.getOrgId());

        baseMapper.insert(outputInvoice);
        outputRelCardService.save(relCard);
        outputRelCardProductService.saveBatch(relCardProducts);
        outputRelCardCostService.saveBatch(relCardCosts);
        outputInvoiceCardService.save(invoiceCard);
        outputInvoiceCardDetailService.saveBatch(invoiceInvoiceCardDetails);
    }

    private static void buildNewInvoiceCardInfos(BizSaleOrderProductAndCostRespVo saleOrderProductAndCostInfo,
                                                 SecurityUserInfo user, BigDecimal totalAmount, BigDecimal totalTaxAmount,
                                                 List<FmsOutputInvoiceCardDetail> invoiceInvoiceCardDetails,
                                                 FmsOutputInvoiceCard invoiceCard) {
        List<BizSaleOrderProductAndCostRespVo.ProductRespVo> productList = saleOrderProductAndCostInfo.getProductList();
        for (int i = 0; i < productList.size(); i++) {
            BizSaleOrderProductAndCostRespVo.ProductRespVo currentCardProduct = productList.get(i);
            // 纯赠品单据无需生成开票明细
            if (currentCardProduct.getStandardCount() != null && currentCardProduct.getStandardCount().compareTo(BigDecimal.ZERO) > 0) {
                FmsOutputInvoiceCardDetail cardDetail = new FmsOutputInvoiceCardDetail();
                cardDetail.setOutputInvoiceId(invoiceCard.getOutputInvoiceId());
                cardDetail.setOrderCardId(invoiceCard.getOrderCardId());
                cardDetail.setSourceOrderId(invoiceCard.getSourceOrderId());
                cardDetail.setInvoiceCardId(invoiceCard.getId());
                cardDetail.setOrgId(user.getOrgId());

                cardDetail.setInvoiceItemName(currentCardProduct.getPdCnName());
                cardDetail.setInvoiceUnit(currentCardProduct.getMeterUnitName());
                cardDetail.setInvoiceCount(currentCardProduct.getStandardCount());

                // 如果存在默认汇率，则计算对应的金额
                if (ObjectUtil.isNotNull(currentCardProduct.getDefaultTaxRate())) {
                    cardDetail.setBaseDataId(currentCardProduct.getDefaultBaseDataId());
                    cardDetail.setTaxRate(currentCardProduct.getDefaultTaxRate());
                    cardDetail.setTaxRateCnName(currentCardProduct.getDefaultTaxRateCnName());

                    BigDecimal productAmount = currentCardProduct.getBaseCurrencyProductAmount();
                    BigDecimal standardCount = currentCardProduct.getStandardCount();
                    BigDecimal taxRate = currentCardProduct.getDefaultTaxRate();
                    // 税率为百分比数值（1代表1%），换算为小数后参与计算
                    BigDecimal taxRateDecimal = taxRate.divide(NumberConstants.DECIMAL_ONE_HUNDRED, NumberConstants.SEVEN, RoundingMode.DOWN);

                    // 不含税单价 = （产品本位币金额 / 数量） / (1+ 税率)
                    if (ObjectUtil.isNotNull(standardCount) && standardCount.compareTo(BigDecimal.ZERO) > 0) {
                        // 本位币金额 / 数量 → 含税单价
                        BigDecimal priceTax = AmountUtil.divideSevenPlaces(productAmount, standardCount);
                        BigDecimal oneAddTaxRate = BigDecimal.ONE.add(taxRateDecimal);
                        // 不含税单价 =（产品本位币金额 / 数量） / (1+ 税率)
                        BigDecimal noTaxPrice = AmountUtil.divideSevenPlaces(priceTax, oneAddTaxRate);
                        cardDetail.setInvoiceUnitPrice(noTaxPrice);

                        // 金额（不含税） = 数量* 不含税单价
                        BigDecimal noTaxAmount = AmountUtil.multiplySevenPlaces(standardCount, noTaxPrice);
                        cardDetail.setTotalAmount(noTaxAmount);
                        totalAmount = totalAmount.add(noTaxAmount);

                        // 税额 = 金额（不含税） * 税率
                        BigDecimal taxAmount = AmountUtil.multiplySevenPlaces(noTaxAmount, taxRateDecimal);
                        cardDetail.setTaxAmount(taxAmount);
                        totalTaxAmount = totalTaxAmount.add(taxAmount);

                        // 价税合计 = 不含税金额 + 税额
                        cardDetail.setTotalPriceTax(noTaxAmount.add(taxAmount));
                    }
                }
                invoiceInvoiceCardDetails.add(cardDetail);
            }
        }
        List<BizSaleOrderProductAndCostRespVo.CostRespVo> costList = saleOrderProductAndCostInfo.getCostList();
        for (int i = 0; i < costList.size(); i++) {
            BizSaleOrderProductAndCostRespVo.CostRespVo currentCost = costList.get(i);
            FmsOutputInvoiceCardDetail cardDetail = new FmsOutputInvoiceCardDetail();
            cardDetail.setOutputInvoiceId(invoiceCard.getOutputInvoiceId());
            cardDetail.setOrderCardId(invoiceCard.getOrderCardId());
            cardDetail.setSourceOrderId(invoiceCard.getSourceOrderId());
            cardDetail.setInvoiceCardId(invoiceCard.getId());
            cardDetail.setOrgId(user.getOrgId());

            cardDetail.setInvoiceItemName(currentCost.getCostName());
            cardDetail.setInvoiceCount(BigDecimal.ONE);
            invoiceInvoiceCardDetails.add(cardDetail);
        }

        invoiceCard.setTotalAmount(totalAmount);
        invoiceCard.setTotalTaxAmount(totalTaxAmount);
        invoiceCard.setTotalPriceTaxAmount(totalAmount.add(totalTaxAmount));
    }

    private void copySaleInfos(Long saleOrderId, Integer saleOrderType, FmsOutputInvoice outputInvoice,
                               BizSaleOrderProductAndCostRespVo saleOrderProductAndCostInfo) {
        if (saleOrderType.equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.getById(saleOrderId);
            outputInvoice.setSaleOrderCode(domesticOrderBase.getOrderCode());
            outputInvoice.setSaleOrderVersion(domesticOrderBase.getVersion());
            // 销售订单快照：单据日期/单据状态（列表订单日期、开票状态列展示依赖）
            outputInvoice.setSaleOrderDate(domesticOrderBase.getOrderDate());
            outputInvoice.setSaleOrderStatus(domesticOrderBase.getOrderStatus());
            outputInvoice.setSaleSubmitDateRate(domesticOrderBase.getSubmitDateRate());
            outputInvoice.setSaleOrderCreateBy(domesticOrderBase.getPreparedBy());
            outputInvoice.setSaleOrderCreateName(domesticOrderBase.getPreparedName());
            outputInvoice.setOrderAmount(domesticOrderBase.getTotalOrderAmount());
            outputInvoice.setOrderCurrency(domesticOrderBase.getCurrencyType());
            outputInvoice.setBaseCurrencyAmount(domesticOrderBase.getBaseCurrencyTotalOrderAmount());
            outputInvoice.setBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
            outputInvoice.setUnInvoicedAmount(domesticOrderBase.getBaseCurrencyTotalOrderAmount());
            outputInvoice.setInvoicedAmount(BigDecimal.ZERO);
            // 客户信息
            outputInvoice.setCustomerId(domesticOrderBase.getCustomerId());
            outputInvoice.setCustomerCode(domesticOrderBase.getCustomerCode());
            outputInvoice.setCustomerName(domesticOrderBase.getCustomerName());

            BizSaleOrderOwnerProductAndCostReqVo reqVo = new BizSaleOrderOwnerProductAndCostReqVo();
            reqVo.setSaleOrderId(saleOrderId);
            reqVo.setSaleOrderType(saleOrderType);
            reqVo.setSaleOrderSubmitDateRate(domesticOrderBase.getSubmitDateRate());
            BaseResult<BizSaleOrderProductAndCostRespVo> productAndCostInfo = invoicingApplicationService.getSaleOrderProductAndCostInfo(reqVo);
            if (productAndCostInfo.isSuccess() && ObjectUtil.isNotNull(productAndCostInfo.getData())) {
                saleOrderProductAndCostInfo.setProductList(productAndCostInfo.getData().getProductList());
                saleOrderProductAndCostInfo.setCostList(productAndCostInfo.getData().getCostList());
            }

        } else if (saleOrderType.equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            BizExportOrderBase exportOrderBase = bizExportOrderBaseService.getById(saleOrderId);
            outputInvoice.setSaleOrderCode(exportOrderBase.getCode());
            outputInvoice.setSaleOrderVersion(exportOrderBase.getVersion());
            // 销售订单快照：单据日期/单据状态（列表订单日期、开票状态列展示依赖）
            outputInvoice.setSaleOrderDate(exportOrderBase.getDocumentDate());
            outputInvoice.setSaleOrderStatus(exportOrderBase.getDocumentStatus());
            outputInvoice.setSaleSubmitDateRate(exportOrderBase.getSubmitDateRate());
            outputInvoice.setSaleOrderCreateBy(exportOrderBase.getPreparedBy());
            outputInvoice.setSaleOrderCreateName(exportOrderBase.getPreparedName());
            outputInvoice.setOrderAmount(exportOrderBase.getTotalOrderAmount());
            outputInvoice.setOrderCurrency(exportOrderBase.getCurrencyName());
            outputInvoice.setBaseCurrencyAmount(exportOrderBase.getBaseCurrencyOrderAmount());
            outputInvoice.setBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
            outputInvoice.setUnInvoicedAmount(exportOrderBase.getBaseCurrencyOrderAmount());
            outputInvoice.setInvoicedAmount(BigDecimal.ZERO);
            // 客户信息
            outputInvoice.setCustomerId(exportOrderBase.getCustomerId());
            outputInvoice.setCustomerCode(exportOrderBase.getCustomerCode());
            outputInvoice.setCustomerName(exportOrderBase.getCustomerName());

            BizSaleOrderOwnerProductAndCostReqVo reqVo = new BizSaleOrderOwnerProductAndCostReqVo();
            reqVo.setSaleOrderId(saleOrderId);
            reqVo.setSaleOrderType(saleOrderType);
            reqVo.setSaleOrderSubmitDateRate(exportOrderBase.getSubmitDateRate());
            BaseResult<BizSaleOrderProductAndCostRespVo> productAndCostInfo = invoicingApplicationService.getSaleOrderProductAndCostInfo(reqVo);
            if (productAndCostInfo.isSuccess() && ObjectUtil.isNotNull(productAndCostInfo.getData())) {
                saleOrderProductAndCostInfo.setProductList(productAndCostInfo.getData().getProductList());
                saleOrderProductAndCostInfo.setCostList(productAndCostInfo.getData().getCostList());
            }
        }
    }

    private static void buildCardNewProductAndCost(Long saleOrderId, BizSaleOrderProductAndCostRespVo saleOrderProductAndCostInfo,
                                                   long outputInvoiceId, long relCardId, FmsOutputInvoice outputInvoice,
                                                   SecurityUserInfo user, List<FmsOutputRelCardProduct> relCardProducts,
                                                   List<FmsOutputRelCardCost> relCardCosts) {
        // 产品信息
        List<BizSaleOrderProductAndCostRespVo.ProductRespVo> productList = saleOrderProductAndCostInfo.getProductList();
        if (CollUtil.isNotEmpty(productList)) {
            for (int i = 0; i < productList.size(); i++) {
                BizSaleOrderProductAndCostRespVo.ProductRespVo product = productList.get(i);
                FmsOutputRelCardProduct relCardProduct = new FmsOutputRelCardProduct();
                relCardProduct.setId(IdWorker.getId());
                relCardProduct.setOutputInvoiceId(outputInvoiceId);
                relCardProduct.setOrderCardId(relCardId);
                relCardProduct.setSourceOrderId(saleOrderId);

                relCardProduct.setProductId(product.getPdId());
                relCardProduct.setPdCode(product.getPdCode());
                relCardProduct.setPdCnName(product.getPdCnName());
                relCardProduct.setPdEnName(product.getPdEnName());
                relCardProduct.setSpecsCnName(product.getSpecsCnName());
                relCardProduct.setSpecsEnName(product.getSpecsEnName());
                relCardProduct.setPdCnModel(product.getPdCnModel());
                relCardProduct.setPdEnModel(product.getPdEnModel());
                relCardProduct.setMeterUnitName(product.getMeterUnitName());
                relCardProduct.setMeterUnitSymbol(product.getMeterUnitSymbol());
                relCardProduct.setStandardCount(product.getStandardCount());
                relCardProduct.setGiveawayCount(product.getGiveawayCount());
                relCardProduct.setPdUnitPrice(product.getPdUnitPrice());
                relCardProduct.setPdAmount(product.getPdAmount());

                // 产品本位币单价 = 原币单价 × 提交时汇率
                BigDecimal baseCurrencyPdUnitPrice = AmountUtil.multiplySevenPlaces(product.getPdUnitPrice(), outputInvoice.getSaleSubmitDateRate());
                relCardProduct.setPdBaseCurrencyUnitAmount(baseCurrencyPdUnitPrice);
                relCardProduct.setPdBaseCurrencyAmount(product.getBaseCurrencyProductAmount());
                relCardProduct.setSort(i);
                relCardProduct.setOrgId(user.getOrgId());
                relCardProducts.add(relCardProduct);
            }
        }

        // 费用信息
        List<BizSaleOrderProductAndCostRespVo.CostRespVo> costList = saleOrderProductAndCostInfo.getCostList();
        if (CollUtil.isNotEmpty(costList)) {
            for (int i = 0; i < costList.size(); i++) {
                BizSaleOrderProductAndCostRespVo.CostRespVo cost = costList.get(i);
                FmsOutputRelCardCost relCardCost = new FmsOutputRelCardCost();
                relCardCost.setId(IdWorker.getId());
                relCardCost.setOutputInvoiceId(outputInvoiceId);
                relCardCost.setOrderCardId(relCardId);
                relCardCost.setSourceOrderId(saleOrderId);

                relCardCost.setCostId(cost.getCostId());
                relCardCost.setCostName(cost.getCostName());
                relCardCost.setCostEnName(cost.getCostEnName());
                relCardCost.setCostAmount(cost.getCostAmount());
                relCardCost.setCurrencyId(cost.getCurrencyId());
                relCardCost.setCurrencyName(cost.getCurrencyName());
                relCardCost.setCostBaseCurrencyAmount(cost.getBaseCurrencyCostAmount());
                relCardCost.setSort(i);
                relCardCost.setOrgId(user.getOrgId());
                relCardCosts.add(relCardCost);
            }
        }
    }


    /**
     * 查询报关合同分页列表
     *
     * @param queryReq 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<FmsOutputInvoicePageVo>> getInvoicePage(FmsOutputInvoiceQueryVo queryReq) {
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }
        queryReq.setOrgId(SecurityUtil.getUser().getOrgId());
        // 排序字段转换
        List<SortVO> sorts = queryReq.getSorts();
        if (CollUtil.isNotEmpty(sorts)) {
            for (SortVO sort : sorts) {
                // 将驼峰转下划线
                String dbKey = StrUtil.toUnderlineCase(sort.getSortKey());
                sort.setSortKey(dbKey);
            }
        }

        Page<FmsOutputInvoicePageVo> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<FmsOutputInvoicePageVo> invoicePage = baseMapper.getInvoicePage(queryReq, page);
        if (CollUtil.isEmpty(invoicePage.getRecords())) {
            return BaseResult.ofSuccess(invoicePage);
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        invoicePage.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getSaleOrderCreateBy(), CommonConstants.SYSTEM_BY)) {
                i.setSaleOrderCreateName(systemCreator);
            }
        });
        // 填充开票申请单信息
        List<FmsOutputInvoicePageVo> records = page.getRecords();
        List<Long> invoiceIds = records.stream().map(FmsOutputInvoicePageVo::getInvoiceId).collect(Collectors.toList());
        Map<Long, List<FmsOutputRelApply>> relApplyByInvoiceIds = invoiceRelApplyService.getRelApplyByInvoiceIds(invoiceIds);
        // GGXM-5972 历史迁移数据的开票申请单关联id可能已失效（迁移后开票申请单主键重建），
        // 按编号(invoicingApplicationNo)反查真实applicationId兜底，保证跳转详情可用
        Map<Long, Long> fixedApplicationIdMap = buildFixedApplicationIdMap(relApplyByInvoiceIds.values().stream()
                .flatMap(List::stream).collect(Collectors.toList()));
        for (FmsOutputInvoicePageVo vo : records) {
            Long invoiceId = vo.getInvoiceId();
            List<FmsOutputRelApply> relApplyList = relApplyByInvoiceIds.get(invoiceId);
            if (CollUtil.isNotEmpty(relApplyList)) {
                List<FmsOutputInvoicePageVo.ApplicationOrderInfo> infoList = relApplyList.stream()
                        .map(relApply -> {
                            FmsOutputInvoicePageVo.ApplicationOrderInfo info = new FmsOutputInvoicePageVo.ApplicationOrderInfo();
                            info.setInvoicingApplicationId(fixedApplicationIdMap.getOrDefault(
                                    relApply.getInvoicingApplicationId(), relApply.getInvoicingApplicationId()));
                            info.setInvoicingApplicationCode(relApply.getInvoicingApplicationNo());
                            return info;
                        })
                        .collect(Collectors.toList());
                vo.setInvoicingApplicationList(infoList);
            }
        }
        return BaseResult.ofSuccess(invoicePage);
    }

    /**
     * 开票申请单关联id兜底：rel中id已失效（历史迁移）时，按编号反查真实applicationId
     *
     * @param allRelApplies 销项发票 → 开票申请单关联集合
     * @return 失效id → 真实applicationId
     */
    private Map<Long, Long> buildFixedApplicationIdMap(List<FmsOutputRelApply> allRelApplies) {
        if (CollUtil.isEmpty(allRelApplies)) {
            return Collections.emptyMap();
        }
        List<Long> relIds = allRelApplies.stream().map(FmsOutputRelApply::getInvoicingApplicationId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (CollUtil.isEmpty(relIds)) {
            return Collections.emptyMap();
        }
        List<Long> validApplicationIds = invoicingApplicationService.listByIds(relIds).stream()
                .map(FmsInvoicingApplication::getApplicationId).collect(Collectors.toList());
        List<String> orphanCodes = allRelApplies.stream()
                .filter(rel -> !validApplicationIds.contains(rel.getInvoicingApplicationId()))
                .map(FmsOutputRelApply::getInvoicingApplicationNo)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (CollUtil.isEmpty(orphanCodes)) {
            return Collections.emptyMap();
        }
        Map<String, Long> applicationIdByCode = invoicingApplicationService.list(new LambdaQueryWrapper<FmsInvoicingApplication>()
                        .in(FmsInvoicingApplication::getCode, orphanCodes)).stream()
                .collect(Collectors.toMap(FmsInvoicingApplication::getCode, FmsInvoicingApplication::getApplicationId, (a, b) -> a));
        Map<Long, Long> fixedMap = new HashMap<>();
        for (FmsOutputRelApply rel : allRelApplies) {
            if (!validApplicationIds.contains(rel.getInvoicingApplicationId())) {
                Long realId = applicationIdByCode.get(rel.getInvoicingApplicationNo());
                if (Objects.nonNull(realId)) {
                    fixedMap.put(rel.getInvoicingApplicationId(), realId);
                }
            }
        }
        return fixedMap;
    }

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    public BaseResult<Page<SysUser>> creatorsFunnel(FmsOutputInvoiceQueryVo queryReq) {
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


    public BaseResult<Page<DownListVo>> customersFunnel(FmsOutputInvoiceQueryVo queryReq) {
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }
        queryReq.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<DownListVo> data = baseMapper.selectCustomers(page, queryReq);
        return BaseResult.ofSuccess(data);
    }


    public BaseResult<Page<String>> currenciesFunnel(FmsOutputInvoiceQueryVo queryReq) {
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }
        queryReq.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<String> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<String> data = baseMapper.selectCurrencies(page, queryReq);
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<DownListVo>> sourceInvoiceBy(FmsOutputInvoiceQueryVo queryReq) {
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }
        queryReq.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<DownListVo> data = baseMapper.selectInvoiceBy(page, queryReq);
        return BaseResult.ofSuccess(data);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> urgent(List<Long> invoiceIdList) {
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectByIds(invoiceIdList);
        if (CollUtil.isEmpty(fmsOutputInvoices)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        update(new LambdaUpdateWrapper<>(FmsOutputInvoice.class)
                .set(FmsOutputInvoice::getIsUrgent, 1)
                .in(FmsOutputInvoice::getInvoiceId, invoiceIdList));

        return BaseResult.ofSuccess();
    }


    public BaseResult<Boolean> cancelUrgent(Long invoiceId) {
        FmsOutputInvoice fmsOutputInvoice = baseMapper.selectById(invoiceId);
        if (ObjectUtil.isNull(fmsOutputInvoice)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        update(new LambdaUpdateWrapper<>(FmsOutputInvoice.class)
                .set(FmsOutputInvoice::getIsUrgent, 0)
                .eq(FmsOutputInvoice::getInvoiceId, invoiceId));
        return BaseResult.ofSuccess();
    }

    /**
     * 收款记录沿用发票已存的订单本位币估值比例，同币直接展示，避免将兑CNY快照当作兑本位币汇率。
     *
     * @param records 关联订单的收款记录
     * @param invoice 保留原币和本位币金额快照的销项发票
     */
    private void fillReceiveRecordBaseAmounts(List<FmsOutputInvoiceReceiveRecordVo> records, FmsOutputInvoice invoice) {
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        for (FmsOutputInvoiceReceiveRecordVo record : records) {
            BigDecimal amount = record.getReceiveAmount();
            BigDecimal baseAmount = null;
            if (amount != null && baseCurrency.equals(record.getCurrencyName())) {
                baseAmount = amount;
            } else if (amount != null && invoice != null && baseCurrency.equals(invoice.getBaseCurrency())
                    && invoice.getOrderCurrency() != null && invoice.getOrderCurrency().equals(record.getCurrencyName())
                    && invoice.getOrderAmount() != null && invoice.getOrderAmount().signum() != 0
                    && invoice.getBaseCurrencyAmount() != null) {
                // 沿已存金额比例换算，既不读取今日牌价，也不使用可能仍为兑CNY的旧收款汇率。
                baseAmount = amount.multiply(invoice.getBaseCurrencyAmount())
                        .divide(invoice.getOrderAmount(), NumberConstants.SEVEN, RoundingMode.DOWN);
            }
            record.setBaseCurrencyAmount(baseAmount);
        }
    }

    /**
     * 销项发票详情
     *
     * @param invoiceId 销项发票id
     * @return 销项发票详情对象
     */
    public BaseResult<FmsOutputInvoiceViewDetailResp> viewDetail(Long invoiceId) {
        FmsOutputInvoiceViewDetailResp detailResp = new FmsOutputInvoiceViewDetailResp();
        // 获取基本信息
        // 组织参与查询条件，其它组织的单据查不到即按无数据处理
        FmsOutputInvoiceViewBaseVo viewBaseInfo = baseMapper.getViewBaseInfo(invoiceId, SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNull(viewBaseInfo)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 关联开票申请单
        List<FmsOutputRelApply> relApplyList = invoiceRelApplyService.getRelApplyByInvoiceId(invoiceId);
        List<FmsOutputInvoiceViewBaseVo.RelApplicationVo> invoiceApplications = new ArrayList<>();
        if (CollUtil.isNotEmpty(relApplyList)) {
            // GGXM-5972 历史迁移数据的关联id可能已失效，按编号反查真实applicationId兜底，保证详情页跳转可用
            Map<Long, Long> fixedApplicationIdMap = buildFixedApplicationIdMap(relApplyList);
            invoiceApplications = relApplyList.stream().map(relApply -> {
                FmsOutputInvoiceViewBaseVo.RelApplicationVo relApplicationVo = new FmsOutputInvoiceViewBaseVo.RelApplicationVo();
                relApplicationVo.setApplicationId(fixedApplicationIdMap.getOrDefault(
                        relApply.getInvoicingApplicationId(), relApply.getInvoicingApplicationId()));
                relApplicationVo.setApplicationCode(relApply.getInvoicingApplicationNo());
                return relApplicationVo;
            }).collect(Collectors.toList());
        }
        viewBaseInfo.setInvoiceApplications(invoiceApplications);
        detailResp.setBase(viewBaseInfo);

        // 开票内容
        FmsOutputInvoiceRelCardViewVo invoiceContent = new FmsOutputInvoiceRelCardViewVo();
        List<FmsOutputRelCard> card = outputRelCardService.getCardByInvoiceId(invoiceId);
        if (CollUtil.isNotEmpty(card) && card.size() == 1) {
            FmsOutputRelCard relCard = card.get(0);
            // 产品信息
            List<FmsOutputRelCardProduct> cardProducts = outputRelCardProductService.getProductByCardId(relCard.getId());
            List<FmsOutputInvoiceProductVo> productList = cardProducts.stream().map(cardProduct -> {
                FmsOutputInvoiceProductVo productVo = new FmsOutputInvoiceProductVo();
                BeanUtil.copyProperties(cardProduct, productVo);
                return productVo;
            }).collect(Collectors.toList());
            invoiceContent.setProductList(productList);
            // 费用信息
            List<FmsOutputRelCardCost> cardCosts = outputRelCardCostService.getCostByCardId(relCard.getId());
            List<FmsOutputInvoiceCostVo> costList = cardCosts.stream().map(cardCost -> {
                FmsOutputInvoiceCostVo costVo = new FmsOutputInvoiceCostVo();
                BeanUtil.copyProperties(cardCost, costVo);
                return costVo;
            }).collect(Collectors.toList());
            invoiceContent.setCostList(costList);

            // 开票明细
            List<FmsOutputInvoiceCard> invoiceCards = outputInvoiceCardService.getInvoiceCardByCardId(relCard.getId());
            List<FmsOutputInvoiceCardDetail> invoiceCardDetails = outputInvoiceCardDetailService.getInvoiceCardDetailByCardId(relCard.getId());
            Map<Long, List<FmsOutputInvoiceCardDetail>> invoiceCardMap = invoiceCardDetails.stream().collect(Collectors.groupingBy(FmsOutputInvoiceCardDetail::getInvoiceCardId));
            List<FmsOutputInvoiceInvoiceCardVo> invoiceCardList = invoiceCards.stream().map(invoiceCard -> {
                FmsOutputInvoiceInvoiceCardVo invoiceCardVo = new FmsOutputInvoiceInvoiceCardVo();
                BeanUtil.copyProperties(invoiceCard, invoiceCardVo);
                List<FmsOutputInvoiceCardDetail> detailList = invoiceCardMap.get(invoiceCard.getId());
                if (CollUtil.isNotEmpty(detailList)) {
                    List<FmsOutputInvoiceItemVo> items = detailList.stream().map(detail -> {
                        FmsOutputInvoiceItemVo detailVo = new FmsOutputInvoiceItemVo();
                        BeanUtil.copyProperties(detail, detailVo);
                        return detailVo;
                    }).collect(Collectors.toList());
                    invoiceCardVo.setInvoiceItemDetailList(items);
                }
                return invoiceCardVo;
            }).toList();
            invoiceContent.setInvoiceCardList(invoiceCardList);
            detailResp.setRelCards(invoiceContent);
        }

        // 收款记录(展示该订单关联的已完成收款认领单汇总)
        List<FmsOutputInvoiceReceiveRecordVo> claimList = collectionClaimService.getRelClaimBySaleOrderIds(viewBaseInfo.getSaleOrderId(), viewBaseInfo.getSaleOrderType());
        fillReceiveRecordBaseAmounts(claimList, getById(invoiceId));
        detailResp.setReceiveRecordList(claimList);

        // 发票存根
        List<FmsOutputInvoiceStubViewVo> relInvoiceStub = fmsInvoiceStubService.getRelInvoiceStubBySaleOrderId(invoiceId, BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue(),
                viewBaseInfo.getSaleOrderId(), viewBaseInfo.getSaleOrderType(), 1);
        if (CollUtil.isNotEmpty(relInvoiceStub)) {
            // 查看本单的核销明细
            List<Long> invoiceSubIds = relInvoiceStub.stream().map(FmsOutputInvoiceStubViewVo::getInvoiceStubId).collect(Collectors.toList());
            List<FmsInvoiceStubWriteOffDetail> relInvoiceStubForView = fmsInvoiceStubWriteOffDetailService.getRelInvoiceStubForView(invoiceSubIds, invoiceId,
                    BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue(), SecurityUtil.getUser().getOrgId(), 1);
            Map<Long, List<FmsInvoiceStubWriteOffDetail>> invoiceStubDetailMap = relInvoiceStubForView.stream().collect(Collectors.groupingBy(FmsInvoiceStubWriteOffDetail::getInvoiceStubId));
            for (FmsOutputInvoiceStubViewVo stubViewVo : relInvoiceStub) {
                List<FmsInvoiceStubWriteOffDetail> writeOffDetails = invoiceStubDetailMap.get(stubViewVo.getInvoiceStubId());
                if (CollUtil.isNotEmpty(writeOffDetails)) {
                    List<FmsOutputInvoiceStubViewVo.FmsInvoiceStubWriteOffItem> writeOffItemList = writeOffDetails.stream().map(writeOffDetail -> {
                        FmsOutputInvoiceStubViewVo.FmsInvoiceStubWriteOffItem writeOffItem = new FmsOutputInvoiceStubViewVo.FmsInvoiceStubWriteOffItem();
                        writeOffItem.setWriteOffDetailId(writeOffDetail.getWriteOffDetailId());
                        writeOffItem.setWriteOffAmount(writeOffDetail.getWriteOffAmount());
                        writeOffItem.setSourceOrderId(writeOffDetail.getSourceOrderId());
                        writeOffItem.setSourceOrderCode(writeOffDetail.getSourceOrderCode());
                        writeOffItem.setSourceOrderType(writeOffDetail.getSourceOrderType());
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
        detailResp.setInvoiceStubList(relInvoiceStub);

        return BaseResult.ofSuccess(detailResp);
    }


    public BaseResult<Boolean> editDetailBeforeCheck(List<Long> invoiceIdList) {
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectByIds(invoiceIdList);
        if (CollUtil.isEmpty(fmsOutputInvoices) || fmsOutputInvoices.size() != invoiceIdList.size()) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        return editDetailCheck(fmsOutputInvoices);
    }

    public BaseResult<Boolean> editDetailCheck(List<FmsOutputInvoice> fmsOutputInvoices) {
        // 客户名称一致，否则提示：仅支持同一客户、同一单据类型的订单合并开票；
        long customerCount = fmsOutputInvoices.stream().map(FmsOutputInvoice::getCustomerId).distinct().count();
        if (customerCount > 1) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_CUSTOMER_NOT_CONSISTENT);
        }

        //所勾选的销项发票开票信息中必填字段值是否一致，若存在不一致的值，则提示：已勾选数据，开票信息不一致，不能合并开票！
        // 字段包含：发票类型、开票名称、纳税人识别号、开户行名称、开户行账号
        // 发票类型非必填：五项均空值不参与校验，非空值必须一致
        boolean allSame = isUniformIgnoreNull(fmsOutputInvoices, FmsOutputInvoice::getBillType)
                && isUniformIgnoreNull(fmsOutputInvoices, FmsOutputInvoice::getBillingName)
                && isUniformIgnoreNull(fmsOutputInvoices, FmsOutputInvoice::getTaxpayerNo)
                && isUniformIgnoreNull(fmsOutputInvoices, FmsOutputInvoice::getDepositBankName)
                && isUniformIgnoreNull(fmsOutputInvoices, FmsOutputInvoice::getDepositBankAccount);
        if (!allSame) {
            // 已勾选数据，开票信息不一致，不能合并开票！
            return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_INFO_NOT_CONSISTENT);
        }

        // 存在冻结的单据，不可开票
        long freezeCount = fmsOutputInvoices.stream().filter(item -> item.getOrderFreezeStatus().equals(Boolean.TRUE)).count();
        if (freezeCount > 0) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_ORDER_FREEZE);
        }

        return BaseResult.ofSuccess();
    }


    public BaseResult<FmsOutputInvoiceEditDetailResp> editDetail(List<Long> invoiceIdList) {

        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectByIds(invoiceIdList);
        if (CollUtil.isEmpty(fmsOutputInvoices) || fmsOutputInvoices.size() != invoiceIdList.size()) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        BaseResult<Boolean> booleanBaseResult = editDetailCheck(fmsOutputInvoices);
        if (!booleanBaseResult.isSuccess()) {
            return BaseResult.ofFail(booleanBaseResult.getCode(), booleanBaseResult.getMsg());
        }
        FmsOutputInvoiceEditDetailResp detailResp = new FmsOutputInvoiceEditDetailResp();
        // 合并基本信息处理
        FmsOutputInvoiceEditBaseVo editBaseVo = buildMergeEditBaseVo(fmsOutputInvoices);
        detailResp.setBase(editBaseVo);

        Map<Long, FmsOutputInvoice> invoiceSaleOrderIdMap = fmsOutputInvoices.stream().collect(Collectors.toMap(FmsOutputInvoice::getInvoiceId, Function.identity()));

        // 过滤出当前销项发票对应的销项发票是否已经变更 or 撤回，如果变更则产品信息和费用信息需要重新查询
        List<FmsOutputInvoice> changedInvoices = fmsOutputInvoices.stream()
                .filter(invoice -> (invoice.getIsSourceChanged() != null && invoice.getIsSourceChanged().equals(1))
                        || (invoice.getIsSourceRevoke() != null && invoice.getIsSourceRevoke().equals(1)))
                .collect(Collectors.toList());
        List<Long> changedSaleOrderIds = changedInvoices.stream().map(FmsOutputInvoice::getSaleOrderId).collect(Collectors.toList());
        Map<Long, BigDecimal> orderSubmitRatMap = new HashMap<>();
        Map<Long, FmsInputInvoiceRelOrderInfoRespVo> realOrderInfo = new HashMap<>();
        Map<Long, List<BizSaleOrderProductAndCostRespVo.ProductRespVo>> allProductMap = new HashMap<>();
        Map<Long, List<BizCost>> costMap = new HashMap<>();
        // 获取变更的订单产品和费用信息
        buildChangedOrderProductAndCostInfo(changedInvoices, orderSubmitRatMap, realOrderInfo, allProductMap, costMap);
        detailResp.setChangedIds(changedSaleOrderIds);

        // 卡片对象
        List<FmsOutputRelCard> relCards = outputRelCardService.getCardByInvoiceIds(invoiceIdList);
        List<Long> cardIds = relCards.stream().map(FmsOutputRelCard::getId).toList();

        // 产品信息
        List<FmsOutputRelCardProduct> cardProducts = outputRelCardProductService.getProductByCardIds(cardIds);
        Map<Long, List<FmsOutputRelCardProduct>> cardProductMap = cardProducts.stream().collect(Collectors.groupingBy(FmsOutputRelCardProduct::getOrderCardId));

        List<FmsOutputRelCardCost> cardCosts = outputRelCardCostService.getCostByCardIds(cardIds);
        Map<Long, List<FmsOutputRelCardCost>> cardCostMap = cardCosts.stream().collect(Collectors.groupingBy(FmsOutputRelCardCost::getOrderCardId));

        List<FmsOutputInvoiceCard> invoiceCards = outputInvoiceCardService.getInvoiceCardByCardIds(cardIds);
        Map<Long, List<FmsOutputInvoiceCard>> invoiceCardMap = invoiceCards.stream().collect(Collectors.groupingBy(FmsOutputInvoiceCard::getOrderCardId));
        List<Long> invoiceCardIds = invoiceCards.stream().map(FmsOutputInvoiceCard::getId).toList();
        List<FmsOutputInvoiceCardDetail> invoiceCardDetails = outputInvoiceCardDetailService.getInvoiceCardDetailByInvoiceCardIds(invoiceCardIds);
        Map<Long, List<FmsOutputInvoiceCardDetail>> invoiceCardDetailMap = invoiceCardDetails.stream().collect(Collectors.groupingBy(FmsOutputInvoiceCardDetail::getInvoiceCardId));
        // 收款记录
        List<FmsOutputInvoiceReceiveRecordVo> claimList = collectionClaimService.getRelClaimByOutputInvoices(fmsOutputInvoices);
        Map<String, List<FmsOutputInvoiceReceiveRecordVo>> claimGroupMap = claimList.stream()
                .collect(Collectors.groupingBy(vo -> vo.getRelatedOrderId() + "_" + vo.getSourceOrderType()));

        // 组装开票内容信息
        List<FmsOutputInvoiceRelCardEditVo> cards = new ArrayList<>();
        if (CollUtil.isNotEmpty(relCards)) {
            for (FmsOutputRelCard relCard : relCards) {
                FmsOutputInvoiceRelCardEditVo cardVo = new FmsOutputInvoiceRelCardEditVo();
                BeanUtil.copyProperties(relCard, cardVo);

                FmsOutputInvoice currentOutputInvoice = invoiceSaleOrderIdMap.get(relCard.getOutputInvoiceId());
                cardVo.setIsUrgent(currentOutputInvoice.getIsUrgent());
                cardVo.setIsAbnormal(currentOutputInvoice.getIsAbnormal());
                cardVo.setSourceOrderId(currentOutputInvoice.getSaleOrderId());
                cardVo.setSourceOrderNo(currentOutputInvoice.getSaleOrderCode());
                cardVo.setSourceOrderType(currentOutputInvoice.getSaleOrderType());
                if (changedSaleOrderIds.contains(currentOutputInvoice.getSaleOrderId())) {
                    FmsInputInvoiceRelOrderInfoRespVo relOrderInfoRespVo = realOrderInfo.get(currentOutputInvoice.getSaleOrderId());
                    if (relOrderInfoRespVo != null) {
                        cardVo.setSourceOrderVersion(relOrderInfoRespVo.getSourceOrderVersion());
                        cardVo.setSaleSubmitDateRate(relOrderInfoRespVo.getSubmitRate());
                        cardVo.setOrderAmount(relOrderInfoRespVo.getRelOrderAmount());
                        cardVo.setOrderCurrency(relOrderInfoRespVo.getRelOrderCurrency());
                        cardVo.setBaseCurrencyAmount(relOrderInfoRespVo.getBaseCurrencyAmount());
                    }
                } else {
                    cardVo.setSourceOrderVersion(currentOutputInvoice.getSaleOrderVersion());
                    cardVo.setSaleSubmitDateRate(currentOutputInvoice.getSaleSubmitDateRate());
                    cardVo.setOrderAmount(currentOutputInvoice.getOrderAmount());
                    cardVo.setOrderCurrency(currentOutputInvoice.getOrderCurrency());
                    cardVo.setBaseCurrencyAmount(currentOutputInvoice.getBaseCurrencyAmount());
                }
                cardVo.setVersion(currentOutputInvoice.getVersion());
                cardVo.setUnInvoicedAmount(currentOutputInvoice.getUnInvoicedAmount());
                cardVo.setInvoicedAmount(currentOutputInvoice.getInvoicedAmount());
                cardVo.setIsCancel(currentOutputInvoice.getIsCancel());
                cardVo.setIsSourceChanged(0);
                cardVo.setIsSourceRevoke(currentOutputInvoice.getIsSourceRevoke());
                cardVo.setIsFreeze(currentOutputInvoice.getOrderFreezeStatus().equals(Boolean.FALSE) ? 0 : 1);
                cardVo.setFreezeFrequency(currentOutputInvoice.getFreezeFrequency());

                buildProductAndCost(relCard, changedSaleOrderIds, currentOutputInvoice, allProductMap, cardVo, cardProductMap, costMap, cardCostMap, orderSubmitRatMap);

                List<FmsOutputInvoiceCard> currentCardInvoiceCards = invoiceCardMap.get(relCard.getId());
                if (CollUtil.isNotEmpty(currentCardInvoiceCards)) {
                    List<FmsOutputInvoiceInvoiceCardVo> invoiceCardVoList = currentCardInvoiceCards.stream().map(invoiceCard -> {
                        FmsOutputInvoiceInvoiceCardVo invoiceCardVo = new FmsOutputInvoiceInvoiceCardVo();
                        BeanUtil.copyProperties(invoiceCard, invoiceCardVo);
                        List<FmsOutputInvoiceCardDetail> currentInvoiceCardDetails = invoiceCardDetailMap.get(invoiceCard.getId());
                        if (CollUtil.isNotEmpty(currentInvoiceCardDetails)) {
                            List<FmsOutputInvoiceItemVo> items = currentInvoiceCardDetails.stream().map(detail -> {
                                FmsOutputInvoiceItemVo detailVo = new FmsOutputInvoiceItemVo();
                                BeanUtil.copyProperties(detail, detailVo);
                                return detailVo;
                            }).collect(Collectors.toList());
                            invoiceCardVo.setInvoiceItemDetailList(items);
                        }
                        return invoiceCardVo;

                    }).collect(Collectors.toList());
                    cardVo.setInvoiceCardList(invoiceCardVoList);
                }
                OutputInvoiceEditAmounts.fillGeneratedCard(currentOutputInvoice.getSourceOrderType(), cardVo);
                // 付款信息
                FmsOutputInvoice fmsOutputInvoice = invoiceSaleOrderIdMap.get(relCard.getOutputInvoiceId());
                String key = fmsOutputInvoice.getSaleOrderId() + "_" + fmsOutputInvoice.getSaleOrderType();
                // 取不到则返回空集合
                List<FmsOutputInvoiceReceiveRecordVo> receiveRecordVos = claimGroupMap.getOrDefault(key, Collections.emptyList());
                fillReceiveRecordBaseAmounts(receiveRecordVos, fmsOutputInvoice);
                cardVo.setReceiveRecordList(receiveRecordVos);
                cards.add(cardVo);
            }
        }

        detailResp.setRelCards(cards);
        // 选择发票总数
        Integer outputUsableInvoiceStubCount = fmsInvoiceStubService.getOutputUsableInvoiceStubCount();
        detailResp.setInvoiceStubCount(outputUsableInvoiceStubCount);

        // 发票存根（获取当前所选销项发票对应的销售订单的发票存根）
        List<FmsOutputInvoiceStubEditVo> stubEditVoList = fmsInvoiceStubService.getRelInvoiceStubForEdit(fmsOutputInvoices,
                BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue(), SecurityUtil.getUser().getOrgId());
        detailResp.setInvoiceStubList(stubEditVoList);

        // 相关单据列表 （相同客户id的，未开票/部分开票的销项发票关联的销售订单）
        FmsOutputRelatedSaleOrderQueryVo queryVo = new FmsOutputRelatedSaleOrderQueryVo();
        queryVo.setCustomerId(fmsOutputInvoices.get(0).getCustomerId());
        List<Long> selectedSaleOrderIds = fmsOutputInvoices.stream().map(FmsOutputInvoice::getSaleOrderId).toList();
        queryVo.setSelectedSaleOrderIds(selectedSaleOrderIds);
        queryVo.setOrgId(SecurityUtil.getUser().getOrgId());
        List<FmsOutputRelatedDocsEditVo> relatedDocs = baseMapper.selectRelOrdersByCustomerId(queryVo);
        detailResp.setRelatedDocs(relatedDocs);
        detailResp.setRelatedDocsCount(relatedDocs.size());

        return BaseResult.ofSuccess(detailResp);
    }

    private void buildChangedOrderProductAndCostInfo(List<FmsOutputInvoice> changedInvoices,
                                                     Map<Long, BigDecimal> orderSubmitRatMap,
                                                     Map<Long, FmsInputInvoiceRelOrderInfoRespVo> realOrderInfo,
                                                     Map<Long, List<BizSaleOrderProductAndCostRespVo.ProductRespVo>> allProductMap,
                                                     Map<Long, List<BizCost>> costMap) {
        if (CollUtil.isNotEmpty(changedInvoices)) {
            List<Long> domesticOrderIds = changedInvoices.stream()
                    .filter(item -> item.getSaleOrderType().equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()))
                    .map(FmsOutputInvoice::getSaleOrderId).collect(Collectors.toList());
            List<Long> exportOrderIds = changedInvoices.stream()
                    .filter(item -> item.getSaleOrderType().equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue()))
                    .map(FmsOutputInvoice::getSaleOrderId).collect(Collectors.toList());
            // 查询 产品信息
            if (CollUtil.isNotEmpty(domesticOrderIds)) {
                List<BizDomesticOrderBase> bizDomesticOrderBases = bizDomesticOrderBaseService.listByIds(domesticOrderIds);
                if (CollUtil.isNotEmpty(bizDomesticOrderBases)) {
                    List<FmsInputInvoiceRelOrderInfoRespVo> realTimeOrders = bizDomesticOrderBases.stream().map(purchaseOrderBase -> {
                        FmsInputInvoiceRelOrderInfoRespVo orderInfo = new FmsInputInvoiceRelOrderInfoRespVo();
                        orderInfo.setSourceOrderVersion(purchaseOrderBase.getVersion());
                        orderInfo.setSourceOrderId(purchaseOrderBase.getOrderId());
                        orderInfo.setSourceOrderNo(purchaseOrderBase.getOrderCode());
                        orderInfo.setSourceOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
                        orderInfo.setSubmitRate(purchaseOrderBase.getSubmitDateRate());
                        orderInfo.setRelOrderAmount(purchaseOrderBase.getTotalOrderAmount());
                        orderInfo.setRelOrderCurrency(purchaseOrderBase.getCurrencyType());
                        orderInfo.setBaseCurrencyAmount(purchaseOrderBase.getBaseCurrencyTotalOrderAmount());
                        // 本位币标签随组织本位币切换（GGXM-2285），与 baseCurrencyAmount 口径一致
                        orderInfo.setBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
                        return orderInfo;
                    }).toList();

                    Map<Long, FmsInputInvoiceRelOrderInfoRespVo> productGroup = realTimeOrders.stream().collect(Collectors.toMap(FmsInputInvoiceRelOrderInfoRespVo::getSourceOrderId, i -> i));
                    realOrderInfo.putAll(productGroup);
                }

                // 提交时汇率处理
                Map<Long, BigDecimal> domesticOrderSubmitRateMap = bizDomesticOrderBases.stream().collect(Collectors.toMap(
                        BizDomesticOrderBase::getOrderId,
                        BizDomesticOrderBase::getSubmitDateRate
                ));
                orderSubmitRatMap.putAll(domesticOrderSubmitRateMap);


                Map<Long, List<BizSaleOrderProductAndCostRespVo.ProductRespVo>> saleOrderProductMap = bizDomesticOrderBaseService.getAllProductInfosBySaleOrderIds(domesticOrderIds);
                allProductMap.putAll(saleOrderProductMap);
            }
            if (CollUtil.isNotEmpty(exportOrderIds)) {
                List<BizExportOrderBase> bizExportOrderBases = bizExportOrderBaseService.listByIds(exportOrderIds);

                if (CollUtil.isNotEmpty(bizExportOrderBases)) {
                    List<FmsInputInvoiceRelOrderInfoRespVo> realTimeOrders = bizExportOrderBases.stream().map(purchaseOrderBase -> {
                        FmsInputInvoiceRelOrderInfoRespVo orderInfo = new FmsInputInvoiceRelOrderInfoRespVo();
                        orderInfo.setSourceOrderVersion(purchaseOrderBase.getVersion());
                        orderInfo.setSourceOrderId(purchaseOrderBase.getId());
                        orderInfo.setSourceOrderNo(purchaseOrderBase.getCode());
                        orderInfo.setSourceOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                        orderInfo.setSubmitRate(purchaseOrderBase.getSubmitDateRate());
                        orderInfo.setRelOrderAmount(purchaseOrderBase.getTotalOrderAmount());
                        orderInfo.setRelOrderCurrency(purchaseOrderBase.getCurrencyName());
                        orderInfo.setBaseCurrencyAmount(purchaseOrderBase.getBaseCurrencyOrderAmount());
                        // 本位币标签随组织本位币切换（GGXM-2285），与 baseCurrencyAmount 口径一致
                        orderInfo.setBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
                        return orderInfo;
                    }).toList();

                    Map<Long, FmsInputInvoiceRelOrderInfoRespVo> productGroup = realTimeOrders.stream().collect(Collectors.toMap(FmsInputInvoiceRelOrderInfoRespVo::getSourceOrderId, i -> i));
                    realOrderInfo.putAll(productGroup);
                }
                // 提交时汇率处理
                Map<Long, BigDecimal> exportOrderSubmitRateMap = bizExportOrderBases.stream().collect(Collectors.toMap(
                        BizExportOrderBase::getId,
                        BizExportOrderBase::getSubmitDateRate
                ));
                orderSubmitRatMap.putAll(exportOrderSubmitRateMap);
                Map<Long, List<BizSaleOrderProductAndCostRespVo.ProductRespVo>> exportOrderProductMap = bizExportOrderBaseService.getAllProductInfosBySaleOrderIds(exportOrderIds);
                allProductMap.putAll(exportOrderProductMap);
            }
            List<BizCost> costs = bizCostService.getCostAllAmountListByBillIds(changedInvoices.stream().map(FmsOutputInvoice::getSaleOrderId).collect(Collectors.toList()));
            if (CollUtil.isNotEmpty(costs)) {
                Map<Long, List<BizCost>> newCostInfos = costs.stream().collect(Collectors.groupingBy(BizCost::getBillId));
                costMap.putAll(newCostInfos);
            }
        }
    }

    private void buildProductAndCost(FmsOutputRelCard relCard, List<Long> changedSaleOrderIds,
                                     FmsOutputInvoice currentOutputInvoice, Map<Long, List<BizSaleOrderProductAndCostRespVo.ProductRespVo>> allProductMap,
                                     FmsOutputInvoiceRelCardEditVo cardVo, Map<Long, List<FmsOutputRelCardProduct>> cardProductMap,
                                     Map<Long, List<BizCost>> costMap, Map<Long, List<FmsOutputRelCardCost>> cardCostMap,
                                     Map<Long, BigDecimal> orderSubmitRatMap) {
        // 产品信息
        if (changedSaleOrderIds.contains(currentOutputInvoice.getSaleOrderId())) {
            List<BizSaleOrderProductAndCostRespVo.ProductRespVo> productRespVos = allProductMap.get(currentOutputInvoice.getSaleOrderId());
            if (CollUtil.isNotEmpty(productRespVos)) {
                List<FmsOutputInvoiceProductVo> productList = productRespVos.stream().map(productRespVo -> {
                    FmsOutputInvoiceProductVo productVo = new FmsOutputInvoiceProductVo();
                    BeanUtil.copyProperties(productRespVo, productVo);
                    productVo.setProductId(productRespVo.getPdId());
                    productVo.setBaseCurrencyPdUnitPrice(productRespVo.getBaseCurrencyPdUnitPrice());
                    productVo.setPdBaseCurrencyAmount(productRespVo.getBaseCurrencyProductAmount());
                    return productVo;
                }).collect(Collectors.toList());
                // 统一处理汇率换算
                fillProductBaseCurrencyPrice(productList, currentOutputInvoice.getSaleOrderId(), orderSubmitRatMap);
                cardVo.setProductList(productList);
            }
        } else {
            List<FmsOutputRelCardProduct> currentCardProducts = cardProductMap.get(relCard.getId());
            if (CollUtil.isNotEmpty(currentCardProducts)) {
                List<FmsOutputInvoiceProductVo> productList = currentCardProducts.stream().map(cardProduct -> {
                    FmsOutputInvoiceProductVo productVo = new FmsOutputInvoiceProductVo();
                    BeanUtil.copyProperties(cardProduct, productVo);
                    return productVo;
                }).collect(Collectors.toList());
                // 统一处理汇率换算
                fillProductBaseCurrencyPrice(productList, currentOutputInvoice.getSaleOrderId(), orderSubmitRatMap);
                cardVo.setProductList(productList);
            }
        }

        // 费用信息
        if (changedSaleOrderIds.contains(currentOutputInvoice.getSaleOrderId())) {
            List<BizCost> bizCosts = costMap.get(currentOutputInvoice.getSaleOrderId());
            if (CollUtil.isNotEmpty(bizCosts)) {
                List<FmsOutputInvoiceCostVo> costList = bizCosts.stream().map(bizCost -> {
                    FmsOutputInvoiceCostVo costVo = new FmsOutputInvoiceCostVo();
                    BeanUtil.copyProperties(bizCost, costVo);
                    costVo.setCostBaseCurrencyAmount(bizCost.getBaseCurrencyCostAmount());
                    return costVo;
                }).collect(Collectors.toList());
                cardVo.setCostList(costList);
            }
        } else {
            List<FmsOutputRelCardCost> currentCardCosts = cardCostMap.get(relCard.getId());
            if (CollUtil.isNotEmpty(currentCardCosts)) {
                List<FmsOutputInvoiceCostVo> costList = currentCardCosts.stream().map(cardCost -> {
                    FmsOutputInvoiceCostVo costVo = new FmsOutputInvoiceCostVo();
                    BeanUtil.copyProperties(cardCost, costVo);
                    return costVo;
                }).collect(Collectors.toList());
                cardVo.setCostList(costList);
            }
        }

        List<FmsOutputInvoiceProductVo> productList = cardVo.getProductList();
        List<FmsOutputInvoiceCostVo> costList = cardVo.getCostList();

        // 获取默认海关税率
        buildDefaultTax(productList, costList);
    }

    private void buildDefaultTax(List<FmsOutputInvoiceProductVo> productList, List<FmsOutputInvoiceCostVo> costList) {
        if (CollUtil.isNotEmpty(productList) || CollUtil.isNotEmpty(costList)) {
            List<String> pdCnNameList = productList.stream().map(FmsOutputInvoiceProductVo::getPdCnName).filter(StrUtil::isNotBlank).collect(Collectors.toList());
            List<String> costCnNameList = costList.stream().map(FmsOutputInvoiceCostVo::getCostName).filter(StrUtil::isNotBlank).collect(Collectors.toList());
            if (CollUtil.isNotEmpty(pdCnNameList) || CollUtil.isNotEmpty(costCnNameList)) {
                pdCnNameList.addAll(costCnNameList);
                if (CollUtil.isEmpty(pdCnNameList)) {
                    return;
                }
                // 查询出系统当前支持的产品海关编码
                List<SysHsCode> sysHsCodes = sysHsCodeService.queryByListForProduct(SecurityUtil.getUser().getOrgId(), pdCnNameList);
                // 查询出系统当前支持的税率
                SysBaseDataReqVo sysBaseDataReqVo = new SysBaseDataReqVo();
                sysBaseDataReqVo.setBaseDataType("TaxRate");
                sysBaseDataReqVo.setStatus(0);
                sysBaseDataReqVo.setTenantId(SecurityUtil.getUser().getTenantId());
                BaseResult<List<SysBaseDataPageVo>> taxRate = sysBaseDataService.getBaseDataList(sysBaseDataReqVo);
                if (!taxRate.isSuccess()) {
                    return;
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

                for (FmsOutputInvoiceProductVo productRespVo : productList) {
                    List<SysHsCode> pdHsCodes = hsCnNameMap.get(productRespVo.getPdCnName());
                    //循环回填
                    if (CollUtil.isNotEmpty(pdHsCodes) && pdHsCodes.size() == 1) {
                        SysHsCode code = pdHsCodes.get(0);
                        productRespVo.setDefaultTaxRate(hsTaxCache.get(code));
                        productRespVo.setDefaultTaxRateCnName(hsTaxCacheCnName.get(code));
                        productRespVo.setDefaultBaseDataId(hsTaxBaseDataId.get(code));
                    }
                }

                for (FmsOutputInvoiceCostVo costVo : costList) {
                    List<SysHsCode> costHsCodes = hsCnNameMap.get(costVo.getCostName());
                    if (CollUtil.isNotEmpty(costHsCodes) && costHsCodes.size() == 1) {
                        SysHsCode code = costHsCodes.get(0);
                        costVo.setDefaultTaxRate(hsTaxCache.get(code));
                        costVo.setDefaultTaxRateCnName(hsTaxCacheCnName.get(code));
                        costVo.setDefaultBaseDataId(hsTaxBaseDataId.get(code));
                    }
                }

            }
        }
    }

    /**
     * 填充产品本位币单价 = pdUnitPrice * submitRate
     *
     * @param productList       产品列表
     * @param saleOrderId       销售单ID
     * @param orderSubmitRatMap 提交比例map
     */
    private void fillProductBaseCurrencyPrice(List<FmsOutputInvoiceProductVo> productList,
                                              Long saleOrderId,
                                              Map<Long, BigDecimal> orderSubmitRatMap) {
        if (CollUtil.isEmpty(productList)) {
            return;
        }
        // 取出提交比例，防御null
        BigDecimal submitRate = orderSubmitRatMap.get(saleOrderId);
        if (submitRate == null) {
            // 拿不到提交比例，本位币单价置null，业务可按需调整，也可以抛异常
            productList.forEach(p -> p.setBaseCurrencyPdUnitPrice(null));
            return;
        }
        for (FmsOutputInvoiceProductVo productVo : productList) {
            BigDecimal baseCurrencyPdUnitPrice = AmountUtil.multiplySevenPlaces(productVo.getPdUnitPrice(), submitRate);
            productVo.setBaseCurrencyPdUnitPrice(baseCurrencyPdUnitPrice);
        }
    }

    private FmsOutputInvoiceEditBaseVo buildMergeEditBaseVo(List<FmsOutputInvoice> fmsOutputInvoices) {
        FmsOutputInvoice first = fmsOutputInvoices.get(0);
        // 基本信息（取第一个作为模板，其余信息相同则返回，不同则置为空）
        FmsOutputInvoiceEditBaseVo editBaseVo = new FmsOutputInvoiceEditBaseVo();
        // 客户名称实时查询展示
        CrmCustomerBase customerBase = crmCustomerBaseService.getById(first.getCustomerId());
        editBaseVo.setCustomerId(first.getCustomerId());
        editBaseVo.setCustomerName(customerBase.getCustomerName());

        // ========== 已校验完全一致的必填开票字段，直接复制第一条 ==========
        editBaseVo.setBillType(first.getBillType());
        editBaseVo.setBillingName(first.getBillingName());
        editBaseVo.setTaxpayerNo(first.getTaxpayerNo());
        editBaseVo.setDepositBankName(first.getDepositBankName());
        editBaseVo.setDepositBankAccount(first.getDepositBankAccount());

        // 只有一条：直接复制其余全部字段，不需要对比
        if (fmsOutputInvoices.size() == 1) {
            editBaseVo.setCustomerName(first.getCustomerName());
            editBaseVo.setBillingAddress(first.getBillingAddress());
            editBaseVo.setContactPhone(first.getContactPhone());
            editBaseVo.setReceiveEmail(first.getReceiveEmail());
            editBaseVo.setReceivePhone(first.getReceivePhone());
            return editBaseVo;
        }

        // 开票地址
        boolean allBillingAddressSame = fmsOutputInvoices.stream().allMatch(item -> Objects.equals(first.getBillingAddress(), item.getBillingAddress()));
        editBaseVo.setBillingAddress(allBillingAddressSame ? first.getBillingAddress() : null);

        // 联系电话
        boolean allContactPhoneSame = fmsOutputInvoices.stream().allMatch(item -> Objects.equals(first.getContactPhone(), item.getContactPhone()));
        editBaseVo.setContactPhone(allContactPhoneSame ? first.getContactPhone() : null);

        // 收票邮箱
        boolean allReceiveEmailSame = fmsOutputInvoices.stream().allMatch(item -> Objects.equals(first.getReceiveEmail(), item.getReceiveEmail()));
        editBaseVo.setReceiveEmail(allReceiveEmailSame ? first.getReceiveEmail() : null);

        // 收票电话
        boolean allReceivePhoneSame = fmsOutputInvoices.stream().allMatch(item -> Objects.equals(first.getReceivePhone(), item.getReceivePhone()));
        editBaseVo.setReceivePhone(allReceivePhoneSame ? first.getReceivePhone() : null);
        return editBaseVo;
    }


    public BaseResult<Page<DownListVo>> getOrderCurrencyDownList(FmsOutputRelatedSaleOrderFunnelQueryVo queryVo) {
        Page<DownListVo> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.selectOrderCurrencyDownList(page, queryVo));
    }

    public BaseResult<List<FmsOutputRelatedDocsEditVo>> queryRelSaleOrderList(FmsOutputRelatedSaleOrderQueryVo queryVo) {
        queryVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(baseMapper.selectRelOrdersByCustomerId(queryVo));
    }

    /**
     * 两方字段值是否一致：任一方为 null 视为一致（不参与校验），双方非空时必须相等
     */
    private static boolean isSameIgnoreNull(Object a, Object b) {
        return a == null || b == null || Objects.equals(a, b);
    }

    /**
     * 多张发票中该字段非空值是否一致：字段值为 null 或空白字符串的不参与校验，全为空或非空值唯一时视为一致
     */
    private static boolean isUniformIgnoreNull(List<FmsOutputInvoice> invoices, Function<FmsOutputInvoice, Object> getter) {
        return invoices.stream().map(getter)
                .filter(v -> v instanceof String s ? StrUtil.isNotBlank(s) : Objects.nonNull(v))
                .distinct().count() <= 1;
    }

    public BaseResult<FmsOutputInvoiceRelCardEditVo> queryRelSaleCardList(FmsOutputRelatedSaleCardQueryVo queryVo) {
        //
        Long selectedInvoiceId = queryVo.getSelectedInvoiceId();
        FmsOutputInvoice fmsOutputInvoice = baseMapper.selectById(selectedInvoiceId);
        if (fmsOutputInvoice == null) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 校验
        if (!Objects.equals(fmsOutputInvoice.getCustomerId(), queryVo.getCustomerId())) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_CUSTOMER_NOT_CONSISTENT);
        }
        // 开票信息一致性：发票类型必填且严格一致（不允许空值跳过），其余四项任一方为空不参与校验、双方非空时必须一致
        if (fmsOutputInvoice.getBillType() == null || queryVo.getBillType() == null
                || !Objects.equals(fmsOutputInvoice.getBillType(), queryVo.getBillType())) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_INFO_NOT_CONSISTENT);
        }
        boolean allSame = isSameIgnoreNull(fmsOutputInvoice.getBillingName(), queryVo.getBillingName())
                && isSameIgnoreNull(fmsOutputInvoice.getTaxpayerNo(), queryVo.getTaxpayerNo())
                && isSameIgnoreNull(fmsOutputInvoice.getDepositBankName(), queryVo.getDepositBankName())
                && isSameIgnoreNull(fmsOutputInvoice.getDepositBankAccount(), queryVo.getDepositBankAccount());
        if (!allSame) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_MERGE_INFO_NOT_CONSISTENT);
        }
        // 查询对应的卡片信息


        // 卡片对象
        List<FmsOutputRelCard> relCards = outputRelCardService.getCardByInvoiceId(queryVo.getSelectedInvoiceId());
        if (!CollUtil.isNotEmpty(relCards) || relCards.size() > 1) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OUTPUT_INVOICE_REL_CONTENT_ABNORMAL);
        }
        FmsOutputRelCard currentRelCard = relCards.get(0);

        // 产品信息
        List<FmsOutputRelCardProduct> cardProducts = outputRelCardProductService.getProductByCardId(currentRelCard.getId());
        Map<Long, List<FmsOutputRelCardProduct>> cardProductMap = cardProducts.stream().collect(Collectors.groupingBy(FmsOutputRelCardProduct::getOrderCardId));

        List<FmsOutputRelCardCost> cardCosts = outputRelCardCostService.getCostByCardId(currentRelCard.getId());
        Map<Long, List<FmsOutputRelCardCost>> cardCostMap = cardCosts.stream().collect(Collectors.groupingBy(FmsOutputRelCardCost::getOrderCardId));

        List<FmsOutputInvoiceCard> invoiceCards = outputInvoiceCardService.getInvoiceCardByCardId(currentRelCard.getId());
        Map<Long, List<FmsOutputInvoiceCard>> invoiceCardMap = invoiceCards.stream().collect(Collectors.groupingBy(FmsOutputInvoiceCard::getOrderCardId));
        List<Long> invoiceCardIds = invoiceCards.stream().map(FmsOutputInvoiceCard::getId).toList();
        List<FmsOutputInvoiceCardDetail> invoiceCardDetails = outputInvoiceCardDetailService.getInvoiceCardDetailByInvoiceCardIds(invoiceCardIds);
        Map<Long, List<FmsOutputInvoiceCardDetail>> invoiceCardDetailMap = invoiceCardDetails.stream().collect(Collectors.groupingBy(FmsOutputInvoiceCardDetail::getInvoiceCardId));
        // 收款记录
        List<FmsOutputInvoiceReceiveRecordVo> claimList = collectionClaimService.getRelClaimByOutputInvoices(Collections.singletonList(fmsOutputInvoice));
        fillReceiveRecordBaseAmounts(claimList, fmsOutputInvoice);
        Map<String, List<FmsOutputInvoiceReceiveRecordVo>> claimGroupMap = claimList.stream()
                .collect(Collectors.groupingBy(vo -> vo.getRelatedOrderId() + "_" + vo.getSourceOrderType()));

        // 组装开票内容信息
        FmsOutputInvoiceRelCardEditVo cardVo = new FmsOutputInvoiceRelCardEditVo();
        BeanUtil.copyProperties(currentRelCard, cardVo);

        cardVo.setSourceOrderId(fmsOutputInvoice.getSaleOrderId());
        cardVo.setSourceOrderNo(fmsOutputInvoice.getSaleOrderCode());
        cardVo.setSourceOrderType(fmsOutputInvoice.getSaleOrderType());
        cardVo.setSourceOrderVersion(fmsOutputInvoice.getSaleOrderVersion());
        cardVo.setBaseCurrencyAmount(fmsOutputInvoice.getBaseCurrencyAmount());
        cardVo.setUnInvoicedAmount(fmsOutputInvoice.getUnInvoicedAmount());
        cardVo.setVersion(fmsOutputInvoice.getVersion());

        cardVo.setIsCancel(fmsOutputInvoice.getIsCancel());
        cardVo.setIsSourceChanged(fmsOutputInvoice.getIsSourceChanged());
        cardVo.setIsSourceRevoke(fmsOutputInvoice.getIsSourceRevoke());
        cardVo.setIsFreeze(fmsOutputInvoice.getOrderFreezeStatus().equals(Boolean.FALSE) ? 0 : 1);
        cardVo.setFreezeFrequency(fmsOutputInvoice.getFreezeFrequency());

        List<FmsOutputRelCardProduct> currentCardProducts = cardProductMap.get(currentRelCard.getId());
        if (CollUtil.isNotEmpty(currentCardProducts)) {
            List<FmsOutputInvoiceProductVo> productList = currentCardProducts.stream().map(cardProduct -> {
                FmsOutputInvoiceProductVo productVo = new FmsOutputInvoiceProductVo();
                BeanUtil.copyProperties(cardProduct, productVo);
                return productVo;
            }).collect(Collectors.toList());
            cardVo.setProductList(productList);
        }
        List<FmsOutputRelCardCost> currentCardCosts = cardCostMap.get(currentRelCard.getId());
        if (CollUtil.isNotEmpty(currentCardCosts)) {
            List<FmsOutputInvoiceCostVo> costList = currentCardCosts.stream().map(cardCost -> {
                FmsOutputInvoiceCostVo costVo = new FmsOutputInvoiceCostVo();
                BeanUtil.copyProperties(cardCost, costVo);
                return costVo;
            }).collect(Collectors.toList());
            cardVo.setCostList(costList);
        }
        List<FmsOutputInvoiceCard> currentCardInvoiceCards = invoiceCardMap.get(currentRelCard.getId());
        if (CollUtil.isNotEmpty(currentCardInvoiceCards)) {
            List<FmsOutputInvoiceInvoiceCardVo> invoiceCardVoList = currentCardInvoiceCards.stream().map(invoiceCard -> {
                FmsOutputInvoiceInvoiceCardVo invoiceCardVo = new FmsOutputInvoiceInvoiceCardVo();
                BeanUtil.copyProperties(invoiceCard, invoiceCardVo);
                List<FmsOutputInvoiceCardDetail> currentInvoiceCardDetails = invoiceCardDetailMap.get(invoiceCard.getId());
                if (CollUtil.isNotEmpty(currentInvoiceCardDetails)) {
                    List<FmsOutputInvoiceItemVo> items = currentInvoiceCardDetails.stream().map(detail -> {
                        FmsOutputInvoiceItemVo detailVo = new FmsOutputInvoiceItemVo();
                        BeanUtil.copyProperties(detail, detailVo);
                        return detailVo;
                    }).collect(Collectors.toList());
                    invoiceCardVo.setInvoiceItemDetailList(items);
                }
                return invoiceCardVo;

            }).collect(Collectors.toList());
            cardVo.setInvoiceCardList(invoiceCardVoList);
        }
        // 付款信息
        String key = fmsOutputInvoice.getSaleOrderId() + "_" + fmsOutputInvoice.getSaleOrderType();
        // 取不到则返回空集合
        List<FmsOutputInvoiceReceiveRecordVo> receiveRecordVos = claimGroupMap.getOrDefault(key, Collections.emptyList());
        cardVo.setReceiveRecordList(receiveRecordVos);

        return BaseResult.ofSuccess(cardVo);
    }


    public BaseResult<List<FmsOutputInvoiceStubEditVo>> queryRelInvoiceReceiptList(List<Long> saleOrderIds) {
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .in(FmsOutputInvoice::getSaleOrderId, saleOrderIds)
                .eq(FmsOutputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        // 发票存根（获取当前所选销项发票对应的销售订单的发票存根）
        return BaseResult.ofSuccess(fmsInvoiceStubService.getRelInvoiceStubForEdit(fmsOutputInvoices, BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue(), SecurityUtil.getUser().getOrgId()));
    }


    public BaseResult<Page<FmsInvoiceStubSelectRespVo>> allInvoiceStubList(FmsInvoiceStubSelectQueryVo queryVo) {
        Page<FmsInvoiceStubSelectRespVo> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        queryVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (CollUtil.isNotEmpty(queryVo.getDrawers())) {
            boolean hasNullFlag = queryVo.getDrawers().contains("-99");
            if (hasNullFlag) {
                queryVo.setDrawerNameIsNull(Boolean.TRUE);
            }
        }
        if (CollUtil.isNotEmpty(queryVo.getSellerNames()) && queryVo.getSellerNames().contains("-99")) {
            queryVo.setSellerNameIsNull(Boolean.TRUE);
        }
        if (CollUtil.isNotEmpty(queryVo.getBuyerNames()) && queryVo.getBuyerNames().contains("-99")) {
            queryVo.setBuyerNameIsNull(Boolean.TRUE);
        }
        Page<FmsInvoiceStubSelectRespVo> pageResult = fmsInvoiceStubService.getUsableInvoiceStubPage(page, queryVo);
        return BaseResult.ofSuccess(pageResult);
    }

    public BaseResult<FmsInvoiceStubSelectRespVo> getInvoiceStubByInvoiceNo(String invoiceNum) {
        List<FmsInvoiceStub> invoiceStubByInvoiceNo = fmsInvoiceStubService.getInvoiceStubByInvoiceNo(invoiceNum.trim(), SecurityUtil.getUser().getOrgId(), 2);
        if (CollUtil.isNotEmpty(invoiceStubByInvoiceNo)) {
            FmsInvoiceStub fmsInvoiceStub = invoiceStubByInvoiceNo.get(0);
            FmsInvoiceStubSelectRespVo respVo = new FmsInvoiceStubSelectRespVo();
            respVo.setInvoiceStubId(fmsInvoiceStub.getInvoiceStubId());
            respVo.setInvoiceNum(fmsInvoiceStub.getInvoiceNum());
            respVo.setInvoiceDate(fmsInvoiceStub.getInvoiceDate());
            respVo.setDrawerName(fmsInvoiceStub.getDrawerName());
            respVo.setSellerName(fmsInvoiceStub.getSellerName());
            respVo.setBuyerName(fmsInvoiceStub.getBuyerName());
            respVo.setTotalAmount(fmsInvoiceStub.getTotalAmount());
            respVo.setUnwrittenOffAmount(fmsInvoiceStub.getUnwrittenOffAmount());
            Map<Long, List<BizFileResp>> fileVoMap = fileRelatedSearchService
                    .getFullFileMapByObjId(Collections.singletonList(fmsInvoiceStub.getInvoiceStubId()),
                            FileObjTypeEnum.INVOICE_STUB.getObjType());
            respVo.setFileResp(fileVoMap.get(fmsInvoiceStub.getInvoiceStubId()));
            return BaseResult.ofSuccess(respVo);
        }
        return BaseResult.ofSuccess();
    }


    public BaseResult<Page<String>> allInvoiceStubDrawerFunnelList(FmsInvoiceStubSelectQueryVo queryVo) {
        Page<String> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.allInvoiceStubDrawerFunnelList(page, queryVo));
    }

    public BaseResult<Page<String>> allInvoiceStubSellerFunnelList(FmsInvoiceStubSelectQueryVo queryVo) {
        Page<String> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.allInvoiceStubSellerFunnelList(page, queryVo));
    }

    public BaseResult<Page<String>> allInvoiceStubBuyerFunnelList(FmsInvoiceStubSelectQueryVo queryVo) {
        Page<String> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.allInvoiceStubBuyerFunnelList(page, queryVo));
    }

    public BaseResult<Void> revocationCheck(Long applicationId, List<FmsInvoicingApplicationRelationOrderCard> relationCards) {
        // 获取由当前开票申请单生成的销项发票
        List<FmsOutputRelApply> fmsOutputRelApplies = invoiceRelApplyService.getRelApplyByApplicationId(applicationId);
        if (CollUtil.isEmpty(fmsOutputRelApplies)) {
            // 关联关系为空分两种情况：
            // 1) 下游销项发票已被删除：删除发票时会同步物理删除关联行，此时本单已无下游依赖，应允许撤回；
            // 2) 历史数据：发票仍然存在但没有生成关联记录，无法校验发票开票状态，维持原有口径禁止撤回。
            // 因此按“开票申请单来源”反查仍然存在的销项发票来区分这两种情况。
            List<FmsOutputInvoice> sourceInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                    .eq(FmsOutputInvoice::getSourceOrderType, BizSourceBillTypeEnum.INVOICING_APPLICATION.getValue())
                    .eq(FmsOutputInvoice::getSourceOrderId, applicationId)
                    .eq(FmsOutputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
            if (CollUtil.isEmpty(sourceInvoices)) {
                // 发票已删除，无下游依赖，允许撤回到未提交
                return BaseResult.ofSuccess();
            }
            return BaseResult.ofFail(OrderCancelErrorCode.OUTPUT_INVOICE_REL_NOT_FOUND_FORBID_REVOKE);
        }

        // 如果都生成了，确认是否有多个开票申请单生成了同一个销项发票
        Map<Long, List<FmsOutputRelApply>> outputRelApplyMap = fmsOutputRelApplies.stream().collect(Collectors.groupingBy(FmsOutputRelApply::getOutputInvoiceId));
        for (Map.Entry<Long, List<FmsOutputRelApply>> entry : outputRelApplyMap.entrySet()) {
            List<FmsOutputRelApply> relList = entry.getValue();
            // D‑1：一张销项发票关联多个开票申请单，禁止撤回
            if (relList.size() > 1) {
                return BaseResult.ofFail(OrderCancelErrorCode.OUTPUT_INVOICE_REL_MULTI_APPLICATION);
            }
        }

        List<Long> invoiceIds = fmsOutputRelApplies.stream().map(FmsOutputRelApply::getOutputInvoiceId).collect(Collectors.toList());
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .in(FmsOutputInvoice::getInvoiceId, invoiceIds)
                .eq(FmsOutputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        // 审核通过，但是还没有生成销项发票 →允许撤回，直接返回成功
        if (CollUtil.isEmpty(fmsOutputInvoices)) {
            return BaseResult.ofSuccess();
        }

        // 如果任意销项发票的开票金额大于0，则不允许撤回
        for (FmsOutputInvoice fmsOutputInvoice : fmsOutputInvoices) {
            if (fmsOutputInvoice.getInvoicedAmount() != null && fmsOutputInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) > 0) {
                return BaseResult.ofFail(OrderCancelErrorCode.RELATION_OUTPUT_INVOICE_HAS_BEEN_ISSUED);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 撤回开票申请单时，清理其关联的销项发票，处理规则：
     * 1. 查询本开票申请单的关联关系，不存在则直接返回；
     * 2. 存在则根据关联关系查出对应的销项发票信息；
     * 3. 来源为开票申请单的销项发票：查询该发票全部的开票申请单关联信息，
     *    若只剩一个且是当前开票申请单，删除销项发票的全部信息，否则只删除本单的关联关系；
     * 4. 来源为其余单据的销项发票：只删除本单的关联关系，发票本身不处理。
     */
    public void delOutInvoice(Long applicationId) {
        // 1.本开票申请单的关联关系，不存在则直接返回
        List<FmsOutputRelApply> relApplies = invoiceRelApplyService.getRelApplyByApplicationId(applicationId);
        if (CollUtil.isEmpty(relApplies)) {
            return;
        }

        // 2.根据关联关系查出对应的销项发票信息
        List<Long> invoiceIds = relApplies.stream().map(FmsOutputRelApply::getOutputInvoiceId).distinct().collect(Collectors.toList());
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .in(FmsOutputInvoice::getInvoiceId, invoiceIds)
                .eq(FmsOutputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));

        // 已开票（开票金额>0）的发票禁止撤回：整删会丢失已开票数据，解绑会掩盖已开票事实；
        // 与revocationCheck校验口径一致，作为校验接口与撤回执行之间时间窗内的最终防线
        for (FmsOutputInvoice fmsOutputInvoice : fmsOutputInvoices) {
            if (fmsOutputInvoice.getInvoicedAmount() != null && fmsOutputInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) > 0) {
                throw new ServiceException(OrderCancelErrorCode.RELATION_OUTPUT_INVOICE_HAS_BEEN_ISSUED);
            }
        }

        // 3.每张销项发票全部的开票申请单关联信息（跨申请单，按发票分组一次批量查出，避免循环查库）
        Map<Long, List<FmsOutputRelApply>> invoiceAllRelatesMap = invoiceRelApplyService.getRelApplyByInvoiceIds(invoiceIds);

        // 需要整删的销项发票
        List<Long> delInvoiceIds = CollUtil.newArrayList();
        for (FmsOutputInvoice fmsOutputInvoice : fmsOutputInvoices) {
            // 4.其余单据生成的销项发票：只删除本开票申请单的关联关系，发票本身不处理
            if (!Objects.equals(fmsOutputInvoice.getSourceOrderType(), BizSourceBillTypeEnum.INVOICING_APPLICATION.getValue())) {
                continue;
            }
            // 3.开票申请单生成的销项发票：判断其全部关联关系中是否只剩当前开票申请单一个（按申请单去重）
            List<FmsOutputRelApply> invoiceRelates = invoiceAllRelatesMap.getOrDefault(fmsOutputInvoice.getInvoiceId(), Collections.emptyList());
            long relateApplicationCount = invoiceRelates.stream().map(FmsOutputRelApply::getInvoicingApplicationId).distinct().count();
            if (relateApplicationCount == 1 && applicationId.equals(invoiceRelates.get(0).getInvoicingApplicationId())) {
                // 只剩当前开票申请单一个关联：删除销项发票的全部信息
                delInvoiceIds.add(fmsOutputInvoice.getInvoiceId());
            }
            // 关联了多个申请单的共享发票：不整删，后面统一只删除本单的关联关系
        }

        // 删除只剩本单关联的销项发票全部信息
        if (CollUtil.isNotEmpty(delInvoiceIds)) {
            // 删除基本信息
            baseMapper.deleteByIds(delInvoiceIds);
            // 删除关联信息（整删前提是只剩本单关联，不会影响其他申请单）
            invoiceRelApplyService.deleteByInvoiceIds(delInvoiceIds);
            // 删除卡片信息
            outputRelCardService.deleteByInvoiceIds(delInvoiceIds);
            outputRelCardProductService.deleteByInvoiceIds(delInvoiceIds);
            outputRelCardCostService.deleteByInvoiceIds(delInvoiceIds);
            outputInvoiceCardService.deleteByInvoiceIds(delInvoiceIds);
            outputInvoiceCardDetailService.deleteByInvoiceIds(delInvoiceIds);
        }

        // 兜底解绑：删除本开票申请单剩余的关联关系，发票本身及数据一律保留。
        // 覆盖：多申请单共享的发票上本单的关联、其余单据生成发票上的追加关联、发票已删但关联行尚存的历史数据
        invoiceRelApplyService.deleteByApplicationId(applicationId);
    }

    public void delOutInvoices(List<Long> invoiceIds) {
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .in(FmsOutputInvoice::getInvoiceId, invoiceIds)
                .eq(FmsOutputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(fmsOutputInvoices)) {
            return;
        }
        for (FmsOutputInvoice fmsOutputInvoice : fmsOutputInvoices) {
            if (fmsOutputInvoice.getInvoicedAmount() != null && fmsOutputInvoice.getInvoicedAmount().compareTo(BigDecimal.ZERO) != 0) {
                throw new ServiceException(OrderCancelErrorCode.RELATION_OUTPUT_INVOICE_HAS_BEEN_ISSUED);
            }
        }

        List<Long> delInvoiceIds = fmsOutputInvoices.stream().map(FmsOutputInvoice::getInvoiceId).distinct().collect(Collectors.toList());
        if (CollUtil.isNotEmpty(delInvoiceIds)) {
            // 删除基本信息
            baseMapper.deleteByIds(delInvoiceIds);
            // 删除关联信息
            invoiceRelApplyService.deleteByInvoiceIds(delInvoiceIds);
            // 删除卡片信息
            outputRelCardService.deleteByInvoiceIds(delInvoiceIds);
            outputRelCardProductService.deleteByInvoiceIds(delInvoiceIds);
            outputRelCardCostService.deleteByInvoiceIds(delInvoiceIds);
            outputInvoiceCardService.deleteByInvoiceIds(delInvoiceIds);
            outputInvoiceCardDetailService.deleteByInvoiceIds(delInvoiceIds);
        }
    }

    public List<Long> getOutputInvoiceBySaleOrderIds(List<Long> saleOrderIds) {
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<>(FmsOutputInvoice.class)
                .in(FmsOutputInvoice::getSaleOrderId, saleOrderIds)
                .eq(FmsOutputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(fmsOutputInvoices)) {
            return new ArrayList<>();
        }
        return fmsOutputInvoices.stream().map(FmsOutputInvoice::getSaleOrderId).toList();
    }

    /**
     * 新增发票号码唯一性校验（发票存根同组织下号码唯一）：批内重复或与已有存根号码重复时返回失败结果
     *
     * @param newStubs 本次确认新增的发票存根
     * @return 校验失败结果，通过时返回 null
     */
    private BaseResult<Boolean> checkNewStubInvoiceNumDuplicate(List<FmsOutputInvoiceStubConfirmVo> newStubs) {
        if (CollUtil.isEmpty(newStubs)) {
            return null;
        }
        Set<String> submittedNums = new HashSet<>();
        for (FmsOutputInvoiceStubConfirmVo newStub : newStubs) {
            if (StrUtil.isBlank(newStub.getInvoiceNum())) {
                continue;
            }
            if (!submittedNums.add(newStub.getInvoiceNum().trim())) {
                // 本次提交的多个新增发票号码重复
                return BaseResult.ofFail(FmsErrorCode.E70964);
            }
        }
        Long orgId = SecurityUtil.getUser().getOrgId();
        for (String invoiceNum : submittedNums) {
            // 与已有发票存根的号码重复（同组织，租户由拦截器隔离）
            if (fmsInvoiceStubService.checkExistingInvoiceNumber(invoiceNum, null, orgId)) {
                return BaseResult.ofFail(FmsErrorCode.E70964);
            }
        }
        return null;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> editInvoiceConfirm(FmsOutputInvoiceEditConfirmReqVo queryVo) {
        List<Long> changedIds = queryVo.getChangedIds();

        // ========== 0.新增发票号码唯一性校验（重复录入提前拦截，避免落库触发唯一键冲突）==========
        BaseResult<Boolean> invoiceNumCheck = checkNewStubInvoiceNumDuplicate(queryVo.getNewStubs());
        if (invoiceNumCheck != null) {
            return invoiceNumCheck;
        }

        // 根据卡片信息进行分组处理 销项发票数据
        List<FmsOutputInvoiceConfirmRelCardVo> relCards = queryVo.getRelCards();
        List<Long> outputInvoiceIds = relCards.stream().map(FmsOutputInvoiceConfirmRelCardVo::getOutputInvoiceId).toList();
        // 涉及的销项发票按id升序加行级锁（FOR UPDATE），以库内当前值做乐观锁校验，防止并发确认互相覆盖
        List<FmsOutputInvoice> fmsOutputInvoices = baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .in(FmsOutputInvoice::getInvoiceId, outputInvoiceIds)
                .orderByAsc(FmsOutputInvoice::getInvoiceId)
                .last("FOR UPDATE"));
        Map<Long, FmsOutputInvoice> outputInvoiceMap = fmsOutputInvoices.stream().collect(Collectors.toMap(FmsOutputInvoice::getInvoiceId, Function.identity()));

        // 获取所有的开票内容卡片信息
        List<Long> cardIds = relCards.stream().map(FmsOutputInvoiceConfirmRelCardVo::getId).toList();
        List<FmsOutputRelCard> fmsOutputCards = outputRelCardService.list(new LambdaQueryWrapper<FmsOutputRelCard>()
                .in(FmsOutputRelCard::getId, cardIds)
                .orderByAsc(FmsOutputRelCard::getId)
                .last("FOR UPDATE"));
        Map<Long, FmsOutputRelCard> outputRelCardMap = fmsOutputCards.stream().collect(Collectors.toMap(FmsOutputRelCard::getId, Function.identity()));

        // 涉及的发票存根按id升序加行级锁（修改存根的核销回退与新增核销都依赖存根当前未核销金额）
        List<Long> updateStubIds = CollUtil.isEmpty(queryVo.getUpdateStubs()) ? new ArrayList<>()
                : queryVo.getUpdateStubs().stream().map(FmsOutputInvoiceStubConfirmUpdateVo::getInvoiceStubId)
                .distinct().sorted().collect(Collectors.toList());
        if (CollUtil.isNotEmpty(updateStubIds)) {
            fmsInvoiceStubService.list(new LambdaQueryWrapper<FmsInvoiceStub>()
                    .in(FmsInvoiceStub::getInvoiceStubId, updateStubIds)
                    .orderByAsc(FmsInvoiceStub::getInvoiceStubId)
                    .last("FOR UPDATE"));
        }

        // 产品、费用：仅源单变更的卡片才删除
        List<Long> deleteProductCostRelCardIds = new ArrayList<>();
        // 开票card+detail：所有relCard全部删除
        List<Long> deleteRelCardIds = new ArrayList<>();

        // 收集需要批量更新的卡片
        List<FmsOutputRelCard> updateRelCardList = new ArrayList<>();
        // 收集需要批量插入的产品、费用、开票明细
        List<FmsOutputRelCardProduct> insertProductList = new ArrayList<>();
        List<FmsOutputRelCardCost> insertCostList = new ArrayList<>();
        List<FmsOutputInvoiceCard> insertInvoiceCard = new ArrayList<>();
        List<FmsOutputInvoiceCardDetail> insertInvoiceCardDetail = new ArrayList<>();

        for (FmsOutputInvoiceConfirmRelCardVo relCard : relCards) {
            // 获取当前卡片对应的基本信息
            FmsOutputInvoice fmsOutputInvoice = outputInvoiceMap.get(relCard.getOutputInvoiceId());
            if (fmsOutputInvoice == null) {
                return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
            }
            // 主表乐观锁校验：前端回传版本与库内不一致，说明单据已被其他人修改
            if (!Objects.equals(relCard.getVersion(), fmsOutputInvoice.getVersion())) {
                return BaseResult.ofFail(FmsErrorCode.FMS_OUTPUT_INVOICE_DATA_MODIFIED);
            }
            resetOutputBaseInfo(queryVo, relCard, fmsOutputInvoice, changedIds);

            // 卡片信息
            FmsOutputRelCard currentRelCard = outputRelCardMap.get(relCard.getId());
            currentRelCard.setFeeMergeProduct(relCard.getFeeMergeProduct());
            currentRelCard.setAllocationRule(relCard.getAllocationRule());
            updateRelCardList.add(currentRelCard);

            Long orgId = fmsOutputInvoice.getOrgId();
            // 如果是变更的单据，则需要重置产品信息和费用信息
            resetProductAndCostInfos(relCard, changedIds, fmsOutputInvoice, deleteProductCostRelCardIds, currentRelCard, orgId, insertProductList, insertCostList);

            // 所有单据都需要重置开票明细
            resetInvoiceCardInfos(relCard, deleteRelCardIds, currentRelCard, fmsOutputInvoice, orgId, insertInvoiceCard, insertInvoiceCardDetail);

        }

        outputInvoiceDataProcessing(deleteProductCostRelCardIds, deleteRelCardIds, fmsOutputInvoices, updateRelCardList,
                insertProductList, insertCostList, insertInvoiceCard, insertInvoiceCardDetail);
        // 发票类型被清空（null）时 updateBatchById 默认忽略 null 字段无法落库，需显式置空
        if (queryVo.getBase().getBillType() == null && CollUtil.isNotEmpty(fmsOutputInvoices)) {
            update(new LambdaUpdateWrapper<FmsOutputInvoice>()
                    .set(FmsOutputInvoice::getBillType, null)
                    .in(FmsOutputInvoice::getInvoiceId,
                            fmsOutputInvoices.stream().map(FmsOutputInvoice::getInvoiceId).toList()));
        }

        // 回填 销售订单的开票状态
        resetSaleOrderInvoiceStatus(relCards);

        SecurityUserInfo user = SecurityUtil.getUser();
        // 新增的发票存根
        List<FmsInvoiceStub> insertStubs = new ArrayList<>();
        List<FmsInvoiceStubWriteOffDetail> insertWriteOffDetails = new ArrayList<>();
        if (CollUtil.isNotEmpty(queryVo.getNewStubs())) {
            buildNewOutputStubs(queryVo.getNewStubs(), outputInvoiceMap, insertStubs, insertWriteOffDetails);
        }

        // 修改的核销记录
        List<FmsInvoiceStubWriteOffDetail> insertMinusList = new ArrayList<>();
        List<FmsInvoiceStubWriteOffDetail> updateOldList = new ArrayList<>();

        List<FmsOutputInvoiceStubConfirmUpdateVo> updateStubs = queryVo.getUpdateStubs();
        if (CollUtil.isNotEmpty(updateStubs)) {
            buildUpdateStubsInfos(updateStubs, user, insertMinusList, updateOldList, outputInvoiceMap, insertWriteOffDetails);
        }

        // 批量插入发票存根
        fmsInvoiceStubService.saveBatch(insertStubs);

        // 批量插入负向冲销流水
        if (CollUtil.isNotEmpty(insertMinusList)) {
            fmsInvoiceStubWriteOffDetailService.saveBatch(insertMinusList);
        }

        if (CollUtil.isNotEmpty(insertWriteOffDetails)) {
            fmsInvoiceStubWriteOffDetailService.saveBatch(insertWriteOffDetails);
        }
        // 批量更新原始记录对冲标记
        if (CollUtil.isNotEmpty(updateOldList)) {
            fmsInvoiceStubWriteOffDetailService.updateBatchById(updateOldList);
        }

        // 刷新修改的发票存根核销金额、未核销金额及核销状态
        List<Long> updateStubsIds = updateStubs.stream().map(FmsOutputInvoiceStubConfirmUpdateVo::getInvoiceStubId).toList();
        if (CollUtil.isNotEmpty(updateStubsIds)) {
            fmsInvoiceStubService.refreshStubWrittenOffStatus(updateStubsIds);
        }

        // 确认核销后需要去除单据的异常标志
        for (FmsOutputInvoice fmsOutputInvoice : fmsOutputInvoices) {
            fmsOutputInvoice.setIsAbnormal(0);
        }
        fillChangedSaleSubmitRates(fmsOutputInvoices, changedIds);
        updateBatchById(fmsOutputInvoices);

        // 未开票（已开票金额为0）的销项发票不应保留开票人：updateById 默认忽略 null 字段，
        // 需显式置空，避免未开票单据在列表/详情中仍显示开票人
        List<Long> notInvoicedIds = fmsOutputInvoices.stream()
                .filter(i -> i.getInvoicedAmount() == null || i.getInvoicedAmount().compareTo(BigDecimal.ZERO) == 0)
                .map(FmsOutputInvoice::getInvoiceId)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(notInvoicedIds)) {
            update(new LambdaUpdateWrapper<FmsOutputInvoice>()
                    .set(FmsOutputInvoice::getInvoiceBy, null)
                    .set(FmsOutputInvoice::getInvoiceName, null)
                    .in(FmsOutputInvoice::getInvoiceId, notInvoicedIds));
        }

        return BaseResult.ofSuccess(true);
    }

    private void buildUpdateStubsInfos(List<FmsOutputInvoiceStubConfirmUpdateVo> updateStubs, SecurityUserInfo user,
                                       List<FmsInvoiceStubWriteOffDetail> insertMinusList,
                                       List<FmsInvoiceStubWriteOffDetail> updateOldList,
                                       Map<Long, FmsOutputInvoice> outputInvoiceMap,
                                       List<FmsInvoiceStubWriteOffDetail> insertWriteOffDetails) {
        List<Long> collect = updateStubs.stream().map(FmsOutputInvoiceStubConfirmUpdateVo::getInvoiceStubId).collect(Collectors.toList());
        List<FmsInvoiceStub> fmsInvoiceStubs = fmsInvoiceStubService.getBaseMapper().selectByIds(collect);
        Map<Long, FmsInvoiceStub> fmsInvoiceStubMap = fmsInvoiceStubs.stream().collect(Collectors.toMap(FmsInvoiceStub::getInvoiceStubId, fmsInvoiceStub -> fmsInvoiceStub));
        for (FmsOutputInvoiceStubConfirmUpdateVo updateStub : updateStubs) {
            // 获取需要删除的核销记录
            List<Long> delWriteOffDetailIds = updateStub.getDelWriteOffDetailIds();
            if (CollUtil.isNotEmpty(delWriteOffDetailIds)) {
                List<FmsInvoiceStubWriteOffDetail> writeOffDetails = fmsInvoiceStubWriteOffDetailService.getBaseMapper().selectByIds(delWriteOffDetailIds);
                for (FmsInvoiceStubWriteOffDetail oldDetail : writeOffDetails) {
                    FmsInvoiceStubWriteOffDetail minusWriteOffDetail = bulidMinusWriteOffDetail(oldDetail, user);
                    insertMinusList.add(minusWriteOffDetail);

                    // 更新原始记录：只修改offsetFlag，status保持1不变！！
                    oldDetail.setOffsetFlag(1);
                    updateOldList.add(oldDetail);
                }
            }

            // 获取需要新增的核销记录
            List<FmsInvoiceStubWriteOffConfirmItemVo> addWriteOffItemList = updateStub.getAddWriteOffItemList();
            if (CollUtil.isNotEmpty(addWriteOffItemList)) {
                for (FmsInvoiceStubWriteOffConfirmItemVo stubWriteOffConfirmItemVo : addWriteOffItemList) {
                    FmsOutputInvoice fmsOutputInvoice = outputInvoiceMap.get(stubWriteOffConfirmItemVo.getOutputInvoiceId());
                    FmsInvoiceStubWriteOffDetail stubWriteOffDetail = buildNewWriteOffDetail(stubWriteOffConfirmItemVo.getInvoiceStubId(), stubWriteOffConfirmItemVo, fmsOutputInvoice, user);

                    insertWriteOffDetails.add(stubWriteOffDetail);
                }
            }
        }
    }

    /**
     * 开票金额容差：已开票金额与订单本位币金额差值的绝对值不超过该值时，视为全额开票
     */
    private static final BigDecimal INVOICED_AMOUNT_TOLERANCE = new BigDecimal("0.01");

    /**
     * 回填销售订单开票状态
     * 开票状态口径：本次开票金额=0 未开票(0)；与本位币金额差值小于0.01（不含等于，含超额） 已开票(2)；等于0.01不判已开票，其余 部分开票(1)；作废卡片已开票金额取负
     */
    private void resetSaleOrderInvoiceStatus(List<FmsOutputInvoiceConfirmRelCardVo> relCards) {
        Map<Long, Integer> domesticOrderStatusMap = new HashMap<>();
        Map<Long, BigDecimal> domesticOrderInvoicedAmountMap = new HashMap<>();
        Map<Long, Integer> exportOrderStatusMap = new HashMap<>();
        for (FmsOutputInvoiceConfirmRelCardVo relCard : relCards) {
            Long sourceOrderId = relCard.getSourceOrderId();
            Integer sourceOrderType = relCard.getSourceOrderType();
            if (sourceOrderId == null || sourceOrderType == null) {
                continue;
            }
            BigDecimal baseAmt = Optional.ofNullable(relCard.getBaseCurrencyAmount()).orElse(BigDecimal.ZERO);
            BigDecimal invoicedAmt = Optional.ofNullable(relCard.getInvoicedAmount()).orElse(BigDecimal.ZERO);

            // 作废卡片：已开票金额取负
            if (Integer.valueOf(1).equals(relCard.getIsCancel())) {
                invoicedAmt = invoicedAmt.negate();
            }

            int invoiceStatus;
            if (invoicedAmt.compareTo(BigDecimal.ZERO) == 0) {
                invoiceStatus = BizInvoicedStatusEnum.UN_INVOICED.getValue();
            } else if (baseAmt.subtract(invoicedAmt).compareTo(INVOICED_AMOUNT_TOLERANCE) < 0) {
                // 本位币金额-已开票金额 < 0.01 视为全额开票；超额开票时差值为负恒成立；等于0.01不判已开票
                invoiceStatus = BizInvoicedStatusEnum.ALL_INVOICED.getValue();
            } else {
                invoiceStatus = BizInvoicedStatusEnum.PART_INVOICED.getValue();
            }

            if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(sourceOrderType)) {
                domesticOrderStatusMap.put(sourceOrderId, invoiceStatus);
                domesticOrderInvoicedAmountMap.put(sourceOrderId, invoicedAmt);
            } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(sourceOrderType)) {
                exportOrderStatusMap.put(sourceOrderId, invoiceStatus);
            }
        }

        // 批量更新内销订单开票状态与累计开票金额；归零订单按金额口径区分未开票/无需开票，并联动订单完成判定
        if (CollUtil.isNotEmpty(domesticOrderStatusMap)) {
            // 更新前先取本次开票完成的订单：原状态非"已开票"的才提醒制单人，避免重复确认重复发送
            List<BizDomesticOrderBase> finishedDomesticOrders = listInvoiceFinishedDomesticOrders(domesticOrderStatusMap);
            fillNeedNotInvoicedStatus(domesticOrderStatusMap);
            List<BizDomesticOrderBase> updateEntityList = new ArrayList<>();
            domesticOrderStatusMap.forEach((orderId, invoiceStatus) -> {
                BizDomesticOrderBase domesticUpdate = new BizDomesticOrderBase();
                domesticUpdate.setOrderId(orderId);
                domesticUpdate.setInvoicedStatus(invoiceStatus);
                domesticUpdate.setInvoicedAmount(domesticOrderInvoicedAmountMap.get(orderId));
                updateEntityList.add(domesticUpdate);
            });
            domesticOrderBaseService.updateInvoicedInfos(updateEntityList);

            // 开票状态更新为已开票时，给关联销售订单制单人发提醒消息
            finishedDomesticOrders.stream()
                    .filter(order -> !BizInvoicedStatusEnum.ALL_INVOICED.getValue().equals(order.getInvoicedStatus()))
                    .forEach(order -> pushSaleOrderInvoiceFinishedMessage(
                            BizSourceBillTypeEnum.DOMESTIC_ORDER, order.getOrderId(), order.getOrderCode(),
                            order.getCreateBy(), order.getOrgId(), order.getTenantId()));
        }

        // 批量更新出口订单开票状态（出口无开票金额字段，仅状态）
        if (CollUtil.isNotEmpty(exportOrderStatusMap)) {
            Map<Integer, List<Long>> exportGroup = new HashMap<>();
            for (Map.Entry<Long, Integer> entry : exportOrderStatusMap.entrySet()) {
                exportGroup.computeIfAbsent(entry.getValue(), k -> new ArrayList<>()).add(entry.getKey());
            }
            // 更新前先取本次开票完成的订单：原状态非"已开票"的才提醒制单人，避免重复确认重复发送
            List<Long> finishedExportIds = exportGroup.getOrDefault(
                    BizInvoicedStatusEnum.ALL_INVOICED.getValue(), Collections.emptyList());
            List<BizExportOrderBase> finishedExportOrders = CollUtil.isEmpty(finishedExportIds) ? Collections.emptyList()
                    : bizExportOrderBaseService.listByIds(finishedExportIds);
            for (Map.Entry<Integer, List<Long>> entry : exportGroup.entrySet()) {
                bizExportOrderBaseService.batchUpdateInvoiceStatus(entry.getKey(), entry.getValue());
            }

            // 开票状态更新为已开票时，给关联销售订单制单人发提醒消息
            finishedExportOrders.stream()
                    .filter(order -> !BizInvoicedStatusEnum.ALL_INVOICED.getValue().equals(order.getInvoicedStatus()))
                    .forEach(order -> pushSaleOrderInvoiceFinishedMessage(
                            BizSourceBillTypeEnum.EXPORT_ORDER, order.getId(), order.getCode(),
                            order.getCreateBy(), order.getOrgId(), order.getTenantId()));
        }

        // 实际开票状态变化后联动内销、出口订单完成判定
        handleCompleteJudgeAfterInvoiceChange(domesticOrderStatusMap, exportOrderStatusMap);
    }

    /**
     * 取本次开票状态更新为"已开票"的内销订单（在开票状态落库前调用，用库内当前值作为原状态）
     *
     * @param domesticOrderStatusMap 订单id-重算后的开票状态
     * @return 本次开票完成的内销订单列表
     */
    private List<BizDomesticOrderBase> listInvoiceFinishedDomesticOrders(Map<Long, Integer> domesticOrderStatusMap) {
        List<Long> finishedDomesticIds = domesticOrderStatusMap.entrySet().stream()
                .filter(entry -> BizInvoicedStatusEnum.ALL_INVOICED.getValue().equals(entry.getValue()))
                .map(Map.Entry::getKey).collect(Collectors.toList());
        if (CollUtil.isEmpty(finishedDomesticIds)) {
            return Collections.emptyList();
        }
        return domesticOrderBaseService.listByIds(finishedDomesticIds);
    }

    /**
     * 销售订单开票完成提醒消息
     * 销项发票开票完成后（关联销售订单开票状态更新为已开票时），给销售订单制单人发站内信：
     * 【开票通知】您的{单据类型}{单据编号}，已开票完成，请及时查看！
     *
     * @param billTypeEnum 订单类型（内销订单/出口订单）
     * @param orderId      销售订单id（消息跳转）
     * @param orderCode    销售订单编号
     * @param createBy     销售订单制单人（消息接收人）
     * @param orgId        组织id
     * @param tenantId     租户id
     */
    private static void pushSaleOrderInvoiceFinishedMessage(BizSourceBillTypeEnum billTypeEnum, Long orderId,
                                                            String orderCode, Long createBy, Long orgId, Long tenantId) {
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(Collections.singleton(createBy));
        messagePushParam.setOrgId(orgId);
        messagePushParam.setTenantId(tenantId);
        // 消息模板参数：{0}=单据类型 {1}=单据编号；单据类型传 i18n 占位参数，发送时按语言转换为订单类型名称
        messagePushParam.setBodyParam(new MessageBodyParam(new Object[]{
                CommonI18nParamUtil.getCurlyBracesParam(billTypeEnum.getValue()), orderCode}));
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(orderId, billTypeEnum, orderCode, createBy));
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.SALE_ORDER_INVOICE_FINISHED_MSG, messagePushParam);
    }

    /**
     * 开票金额归零的内销订单按金额口径区分无需开票与未开票：订单本位币金额为0视为无需开票（不参考财务信息"是否开票"）。
     *
     * @param domesticOrderStatusMap 订单id-重算后的开票状态
     */
    private void fillNeedNotInvoicedStatus(Map<Long, Integer> domesticOrderStatusMap) {
        List<Long> zeroInvoicedOrderIds = domesticOrderStatusMap.entrySet().stream()
                .filter(entry -> Objects.equals(entry.getValue(), BizInvoicedStatusEnum.UN_INVOICED.getValue()))
                .map(Map.Entry::getKey).toList();
        if (CollUtil.isEmpty(zeroInvoicedOrderIds)) {
            return;
        }
        Map<Long, BizDomesticOrderBase> orderMap = domesticOrderBaseService.listByIds(zeroInvoicedOrderIds).stream()
                .collect(Collectors.toMap(BizDomesticOrderBase::getOrderId, Function.identity(), (a, b) -> a));
        for (Long orderId : zeroInvoicedOrderIds) {
            BizDomesticOrderBase order = orderMap.get(orderId);
            if (Objects.isNull(order)) {
                continue;
            }
            BigDecimal totalOrderAmount = Optional.ofNullable(order.getBaseCurrencyTotalOrderAmount()).orElse(BigDecimal.ZERO);
            if (totalOrderAmount.compareTo(BigDecimal.ZERO) <= 0) {
                domesticOrderStatusMap.put(orderId, BizInvoicedStatusEnum.NEED_NOT_INVOICED.getValue());
            }
        }
    }

    /**
     * 实际开票状态变化后联动内销、出口订单完成判定：达标的执行中订单重新判定（可能满足全部完成条件）；
     * 不达标且组织勾选"已开票"完成条件的已完成订单回退执行中（解除绑定、红冲归零场景）。
     *
     * @param newDomesticStatusMap 内销订单id-重算后的实际开票状态
     * @param newExportStatusMap   出口订单id-重算后的实际开票状态
     */
    private void handleCompleteJudgeAfterInvoiceChange(Map<Long, Integer> newDomesticStatusMap, Map<Long, Integer> newExportStatusMap) {
        if (CollUtil.isNotEmpty(newDomesticStatusMap)) {
            Map<Long, BizDomesticOrderBase> orderMap = domesticOrderBaseService.listByIds(newDomesticStatusMap.keySet()).stream()
                    .collect(Collectors.toMap(BizDomesticOrderBase::getOrderId, Function.identity(), (a, b) -> a));
            Map<Long, Boolean> invoicedCheckedMap = new HashMap<>();
            newDomesticStatusMap.forEach((orderId, invoicedStatus) -> {
                BizDomesticOrderBase order = orderMap.get(orderId);
                if (Objects.isNull(order)) {
                    return;
                }
                boolean invoicedCompleted = Objects.equals(invoicedStatus, BizInvoicedStatusEnum.ALL_INVOICED.getValue())
                        || Objects.equals(invoicedStatus, BizInvoicedStatusEnum.NEED_NOT_INVOICED.getValue());
                if (invoicedCompleted) {
                    saleOrderCompleteJudgeService.judgeDomestic(orderId);
                    return;
                }
                boolean rollback = Objects.equals(order.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())
                        && invoicedCheckedMap.computeIfAbsent(order.getOrgId(),
                        orgId -> saleOrderCompleteConditionService.isCheckedInvoiced(orgId));
                if (rollback) {
                    saleOrderCompleteJudgeService.rollbackDomesticToExecute(orderId);
                }
            });
        }
        if (CollUtil.isNotEmpty(newExportStatusMap)) {
            Map<Long, BizExportOrderBase> orderMap = bizExportOrderBaseService.listByIds(newExportStatusMap.keySet()).stream()
                    .collect(Collectors.toMap(BizExportOrderBase::getId, Function.identity(), (a, b) -> a));
            Map<Long, Boolean> invoicedCheckedMap = new HashMap<>();
            newExportStatusMap.forEach((orderId, invoicedStatus) -> {
                BizExportOrderBase order = orderMap.get(orderId);
                if (Objects.isNull(order)) {
                    return;
                }
                boolean invoicedCompleted = Objects.equals(invoicedStatus, BizInvoicedStatusEnum.ALL_INVOICED.getValue());
                if (invoicedCompleted) {
                    saleOrderCompleteJudgeService.judgeExport(orderId);
                    return;
                }
                boolean rollback = Objects.equals(order.getDocumentStatus(), BizOrderStatusEnum.COMPLETED.getValue())
                        && invoicedCheckedMap.computeIfAbsent(order.getOrgId(),
                        orgId -> saleOrderCompleteConditionService.isCheckedInvoiced(orgId));
                if (rollback) {
                    saleOrderCompleteJudgeService.rollbackExportToExecute(orderId);
                }
            });
        }
    }

    @NotNull
    private static FmsInvoiceStubWriteOffDetail buildNewWriteOffDetail(Long invoiceStubId,
                                                                       FmsInvoiceStubWriteOffConfirmItemVo stubWriteOffConfirmItemVo1,
                                                                       FmsOutputInvoice fmsOutputInvoice,
                                                                       SecurityUserInfo user) {
        FmsInvoiceStubWriteOffDetail stubWriteOffDetail = new FmsInvoiceStubWriteOffDetail();
        stubWriteOffDetail.setInvoiceStubId(invoiceStubId);
        stubWriteOffDetail.setSourceInvoiceType(2);
        stubWriteOffDetail.setSourceInvoiceId(stubWriteOffConfirmItemVo1.getOutputInvoiceId());
        stubWriteOffDetail.setSourceInvoiceCode(fmsOutputInvoice.getInvoiceCode());

        // 销售订单信息
        stubWriteOffDetail.setSourceOrderId(stubWriteOffConfirmItemVo1.getSourceOrderId());
        stubWriteOffDetail.setSourceOrderCode(stubWriteOffConfirmItemVo1.getSourceOrderCode());
        stubWriteOffDetail.setSourceOrderType(stubWriteOffConfirmItemVo1.getSourceOrderType());
        // 存根法定人民币口径：发票本位币金额折算为 CNY 面额落库（CNY 本位组织恒等，行为不变）
        stubWriteOffDetail.setSourceAmount(
                CurrencyRateConvertUtil.convertMultiCurrency(SupportCurrencyEnum.CNY.getCurrencyNameEn(), fmsOutputInvoice.getBaseCurrencyAmount()));
        stubWriteOffDetail.setSourcePreparedBy(fmsOutputInvoice.getSaleOrderCreateBy());
        stubWriteOffDetail.setSourcePreparedName(fmsOutputInvoice.getSaleOrderCreateName());
        stubWriteOffDetail.setCurrencyType(SupportCurrencyEnum.CNY.getCurrencyNameEn());
        stubWriteOffDetail.setWriteOffAmount(stubWriteOffConfirmItemVo1.getWriteOffAmount());
        stubWriteOffDetail.setOperatorId(user.getUserId());
        stubWriteOffDetail.setOperatorName(user.getRealName());
        stubWriteOffDetail.setWriteOffDate(new Date());
        stubWriteOffDetail.setOrgId(user.getOrgId());
        stubWriteOffDetail.setStatus(1);
        stubWriteOffDetail.setOffsetFlag(0);
        // 幂等键
        String idempotentKey = String.format("%d%d%d%d", 2, invoiceStubId, stubWriteOffConfirmItemVo1.getOutputInvoiceId(), stubWriteOffConfirmItemVo1.getSourceOrderId());
        stubWriteOffDetail.setIdempotentKey(idempotentKey);
        return stubWriteOffDetail;
    }

    private void outputInvoiceDataProcessing(List<Long> deleteProductCostRelCardIds, List<Long> deleteRelCardIds, List<FmsOutputInvoice> fmsOutputInvoices,
                                             List<FmsOutputRelCard> updateRelCardList, List<FmsOutputRelCardProduct> insertProductList,
                                             List<FmsOutputRelCardCost> insertCostList, List<FmsOutputInvoiceCard> insertInvoiceCard,
                                             List<FmsOutputInvoiceCardDetail> insertInvoiceCardDetail) {
        // ----------------循环结束，统一批量删除（子表优先）----------------
        if (CollUtil.isNotEmpty(deleteProductCostRelCardIds)) {
            outputRelCardProductService.batchRemoveByRelOrderCardIds(deleteProductCostRelCardIds);
            outputRelCardCostService.batchRemoveByRelOrderCardIds(deleteProductCostRelCardIds);
        }
        if (CollUtil.isNotEmpty(deleteRelCardIds)) {
            outputInvoiceCardDetailService.batchRemoveByRelOrderCardIds(deleteRelCardIds);
            outputInvoiceCardService.batchRemoveByRelOrderCardIds(deleteRelCardIds);
        }

        updateBatchById(fmsOutputInvoices);
        outputRelCardService.updateBatchById(updateRelCardList);

        if (CollUtil.isNotEmpty(insertProductList)) {
            outputRelCardProductService.saveBatch(insertProductList);
        }
        if (CollUtil.isNotEmpty(insertCostList)) {
            outputRelCardCostService.saveBatch(insertCostList);
        }
        if (CollUtil.isNotEmpty(insertInvoiceCard)) {
            outputInvoiceCardService.saveBatch(insertInvoiceCard);
        }
        if (CollUtil.isNotEmpty(insertInvoiceCardDetail)) {
            outputInvoiceCardDetailService.saveBatch(insertInvoiceCardDetail);
        }
    }

    private static void resetProductAndCostInfos(FmsOutputInvoiceConfirmRelCardVo relCard, List<Long> changedIds,
                                                 FmsOutputInvoice fmsOutputInvoice, List<Long> deleteProductCostRelCardIds,
                                                 FmsOutputRelCard currentRelCard, Long orgId,
                                                 List<FmsOutputRelCardProduct> insertProductList,
                                                 List<FmsOutputRelCardCost> insertCostList) {
        if (changedIds.contains(fmsOutputInvoice.getSaleOrderId())) {
            // 存入需要更新的卡片产品和费用
            deleteProductCostRelCardIds.add(currentRelCard.getId());

            List<FmsOutputInvoiceProductVo> productList = relCard.getProductList();
            if (CollUtil.isNotEmpty(productList)) {
                for (FmsOutputInvoiceProductVo vo : productList) {
                    FmsOutputRelCardProduct product = new FmsOutputRelCardProduct();
                    BeanUtil.copyProperties(vo, product);
                    product.setId(IdWorker.getId());
                    product.setOrderCardId(currentRelCard.getId());
                    product.setOutputInvoiceId(fmsOutputInvoice.getInvoiceId());
                    product.setSourceOrderId(relCard.getSourceOrderId());
                    product.setOrgId(orgId);
                    insertProductList.add(product);
                }
            }

            List<FmsOutputInvoiceCostVo> costList = relCard.getCostList();
            if (CollUtil.isNotEmpty(costList)) {
                for (FmsOutputInvoiceCostVo vo : costList) {
                    FmsOutputRelCardCost cost = new FmsOutputRelCardCost();
                    BeanUtil.copyProperties(vo, cost);
                    cost.setId(IdWorker.getId());
                    cost.setOrderCardId(currentRelCard.getId());
                    cost.setOutputInvoiceId(fmsOutputInvoice.getInvoiceId());
                    cost.setSourceOrderId(relCard.getSourceOrderId());
                    cost.setOrgId(orgId);
                    insertCostList.add(cost);
                }
            }
        }
    }

    @NotNull
    private static FmsInvoiceStubWriteOffDetail bulidMinusWriteOffDetail(FmsInvoiceStubWriteOffDetail oldDetail, SecurityUserInfo user) {
        FmsInvoiceStubWriteOffDetail minusWriteOffDetail = new FmsInvoiceStubWriteOffDetail();
        BeanUtil.copyProperties(oldDetail, minusWriteOffDetail);

        // ❶ 主键重新生成雪花ID，不能复用旧主键
        minusWriteOffDetail.setWriteOffDetailId(IdWorker.getId());
        // ❷ 核销金额取负数
        minusWriteOffDetail.setWriteOffAmount(oldDetail.getWriteOffAmount().negate());
        // ❸ 指向原始核销明细ID
        minusWriteOffDetail.setRefWriteOffDetailId(oldDetail.getWriteOffDetailId());
        // ❹ 负向冲销本身是有效流水 status=1；对冲标记置1
        minusWriteOffDetail.setStatus(1);
        minusWriteOffDetail.setOffsetFlag(1);
        // ❺ 负向记录清空幂等键，幂等只控制正向核销
        // ❻ 更新操作人、核销日期为当前
        minusWriteOffDetail.setOperatorId(user.getUserId());
        minusWriteOffDetail.setOperatorName(user.getRealName());
        minusWriteOffDetail.setWriteOffDate(new Date());
        //
        String idempotentKey = String.format("%d%d%d%d", 2, oldDetail.getInvoiceStubId(), oldDetail.getSourceInvoiceId(), oldDetail.getSourceOrderId());
        minusWriteOffDetail.setIdempotentKey(idempotentKey);
        return minusWriteOffDetail;
    }

    /**
     * 组装新增的发票存根及其核销明细（核销金额按存根分摊到各销项发票）
     */
    private void buildNewOutputStubs(List<FmsOutputInvoiceStubConfirmVo> newStubs, Map<Long, FmsOutputInvoice> outputInvoiceMap,
                                     List<FmsInvoiceStub> insertStubs, List<FmsInvoiceStubWriteOffDetail> insertWriteOffDetails) {
        SecurityUserInfo user = SecurityUtil.getUser();
        for (FmsOutputInvoiceStubConfirmVo newStub : newStubs) {
            FmsInvoiceStub stub = new FmsInvoiceStub();
            long stubId = IdWorker.getId();
            stub.setInvoiceStubId(stubId);
            stub.setInvoiceNum(newStub.getInvoiceNum());
            stub.setBuyerName(newStub.getBuyerName());
            stub.setInvoiceDate(newStub.getInvoiceDate());
            stub.setTotalAmount(newStub.getTotalAmount());
            stub.setWrittenOffAmount(newStub.getWrittenOffAmount());
            // 统一重算未核销金额与核销状态：0未核销 1部分核销 2已核销（含0.01容差）
            FmsInvoiceStubService.recalcWriteOffFields(stub);
            stub.setOrgId(user.getOrgId());
            stub.setInvoiceType(2);

            List<FmsInvoiceStubWriteOffConfirmItemVo> stubWriteOffItemList = newStub.getStubWriteOffItemList();
            if (CollUtil.isNotEmpty(stubWriteOffItemList)) {
                for (FmsInvoiceStubWriteOffConfirmItemVo writeOffConfirmItemVo : stubWriteOffItemList) {
                    FmsOutputInvoice fmsOutputInvoice = outputInvoiceMap.get(writeOffConfirmItemVo.getOutputInvoiceId());
                    FmsInvoiceStubWriteOffDetail stubWriteOffDetail = buildNewWriteOffDetail(stubId, writeOffConfirmItemVo, fmsOutputInvoice, user);
                    insertWriteOffDetails.add(stubWriteOffDetail);
                }
            }
            // 保存发票存根文件关系
            sysFileService.updateFileRelated(newStub.getFileReq(), stubId);

            insertStubs.add(stub);
        }
    }

    /**
     * 源销售单变更确认时批量同步提交汇率，普通开票及红冲保留原快照。
     *
     * @param invoices 本次确认的销项发票
     * @param changedIds 本次确认变更的销售订单 ID
     */
    private void fillChangedSaleSubmitRates(List<FmsOutputInvoice> invoices, List<Long> changedIds) {
        if (CollUtil.isEmpty(changedIds)) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<FmsOutputInvoice> changedInvoices = invoices.stream()
                .filter(invoice -> changedIds.contains(invoice.getSaleOrderId())).collect(Collectors.toList());
        List<Long> domesticIds = changedInvoices.stream()
                .filter(invoice -> BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(invoice.getSaleOrderType()))
                .map(FmsOutputInvoice::getSaleOrderId).distinct().collect(Collectors.toList());
        List<Long> exportIds = changedInvoices.stream()
                .filter(invoice -> BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(invoice.getSaleOrderType()))
                .map(FmsOutputInvoice::getSaleOrderId).distinct().collect(Collectors.toList());
        Map<Long, BigDecimal> rates = new HashMap<>();
        if (CollUtil.isNotEmpty(domesticIds)) {
            bizDomesticOrderBaseService.list(new LambdaQueryWrapper<BizDomesticOrderBase>()
                            .select(BizDomesticOrderBase::getOrderId, BizDomesticOrderBase::getSubmitDateRate)
                            .eq(BizDomesticOrderBase::getOrgId, simpleUser.getOrgId())
                            .in(BizDomesticOrderBase::getOrderId, domesticIds))
                    .forEach(order -> rates.put(order.getOrderId(), order.getSubmitDateRate()));
        }
        if (CollUtil.isNotEmpty(exportIds)) {
            bizExportOrderBaseService.list(new LambdaQueryWrapper<BizExportOrderBase>()
                            .select(BizExportOrderBase::getId, BizExportOrderBase::getSubmitDateRate)
                            .eq(BizExportOrderBase::getOrgId, simpleUser.getOrgId())
                            .in(BizExportOrderBase::getId, exportIds))
                    .forEach(order -> rates.put(order.getId(), order.getSubmitDateRate()));
        }
        for (FmsOutputInvoice invoice : changedInvoices) {
            if (!rates.containsKey(invoice.getSaleOrderId())) {
                throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
            }
            invoice.setSaleSubmitDateRate(rates.get(invoice.getSaleOrderId()));
        }
    }

    private static void resetOutputBaseInfo(FmsOutputInvoiceEditConfirmReqVo queryVo, FmsOutputInvoiceConfirmRelCardVo relCard,
                                            FmsOutputInvoice fmsOutputInvoice, List<Long> changedIds) {
        FmsOutputInvoiceConfirmBaseVo base = queryVo.getBase();
        // 异常单据开票后回归正常状态
        if (CollUtil.isNotEmpty(queryVo.getChangedIds()) && changedIds.contains(fmsOutputInvoice.getSaleOrderId())) {
            fmsOutputInvoice.setIsAbnormal(0);
        }
        fmsOutputInvoice.setBillType(base.getBillType());
        fmsOutputInvoice.setBillingName(base.getBillingName());
        fmsOutputInvoice.setTaxpayerNo(base.getTaxpayerNo());
        fmsOutputInvoice.setDepositBankName(base.getDepositBankName());
        fmsOutputInvoice.setDepositBankAccount(base.getDepositBankAccount());

        // 每次确认开票需要变更开票人；未开票（已开票金额为0）时开票人应为空
        if (relCard.getInvoicedAmount() != null && relCard.getInvoicedAmount().compareTo(BigDecimal.ZERO) > 0) {
            SecurityUserInfo user = SecurityUtil.getUser();
            fmsOutputInvoice.setInvoiceBy(user.getUserId());
            fmsOutputInvoice.setInvoiceName(user.getRealName());
        } else {
            // 未开票不保留开票人（updateById 默认忽略 null，置空动作在落库后另行显式执行）
            fmsOutputInvoice.setInvoiceBy(null);
            fmsOutputInvoice.setInvoiceName(null);
        }

        // 其余信息填充
        if (base.getInvoiceDate() != null) {
            fmsOutputInvoice.setInvoiceDate(base.getInvoiceDate());
        }
        if (CharSequenceUtil.isNotBlank(base.getBillingAddress())) {
            fmsOutputInvoice.setBillingAddress(base.getBillingAddress());
        }
        if (CharSequenceUtil.isNotBlank(base.getContactPhone())) {
            fmsOutputInvoice.setContactPhone(base.getContactPhone());
        }
        if (CharSequenceUtil.isNotBlank(base.getReceiveEmail())) {
            fmsOutputInvoice.setReceiveEmail(base.getReceiveEmail());
        }
        if (CharSequenceUtil.isNotBlank(base.getReceivePhone())) {
            fmsOutputInvoice.setReceivePhone(base.getReceivePhone());
        }

        // 销售订单信息
        if (changedIds.contains(fmsOutputInvoice.getSaleOrderId())) {
            fmsOutputInvoice.setSaleOrderVersion(relCard.getSourceOrderVersion());
        }
        fmsOutputInvoice.setUnInvoicedAmount(relCard.getUnInvoicedAmount());
        fmsOutputInvoice.setInvoicedAmount(relCard.getInvoicedAmount());
    }

    private static void resetInvoiceCardInfos(FmsOutputInvoiceConfirmRelCardVo relCard, List<Long> deleteRelCardIds,
                                              FmsOutputRelCard currentRelCard, FmsOutputInvoice fmsOutputInvoice,
                                              Long orgId, List<FmsOutputInvoiceCard> insertInvoiceCard,
                                              List<FmsOutputInvoiceCardDetail> insertInvoiceCardDetail) {
        deleteRelCardIds.add(currentRelCard.getId());
        List<FmsOutputInvoiceInvoiceCardVo> invoiceCardList = relCard.getInvoiceCardList();
        if (CollUtil.isNotEmpty(invoiceCardList)) {
            for (FmsOutputInvoiceInvoiceCardVo cardVo : invoiceCardList) {
                FmsOutputInvoiceCard invoiceCard = new FmsOutputInvoiceCard();
                BeanUtil.copyProperties(cardVo, invoiceCard);
                long invoiceCardId = IdWorker.getId();
                invoiceCard.setId(invoiceCardId);
                invoiceCard.setOutputInvoiceId(fmsOutputInvoice.getInvoiceId());
                invoiceCard.setOrderCardId(currentRelCard.getId());
                invoiceCard.setSourceOrderId(relCard.getSourceOrderId());
                invoiceCard.setOrgId(orgId);
                insertInvoiceCard.add(invoiceCard);

                List<FmsOutputInvoiceItemVo> detailVoList = cardVo.getInvoiceItemDetailList();
                if (CollUtil.isNotEmpty(detailVoList)) {
                    for (FmsOutputInvoiceItemVo detailVo : detailVoList) {
                        FmsOutputInvoiceCardDetail detail = new FmsOutputInvoiceCardDetail();
                        BeanUtil.copyProperties(detailVo, detail);
                        detail.setId(IdWorker.getId());
                        detail.setOutputInvoiceId(fmsOutputInvoice.getInvoiceId());
                        detail.setOrderCardId(currentRelCard.getId());
                        detail.setSourceOrderId(relCard.getSourceOrderId());
                        detail.setInvoiceCardId(invoiceCardId);
                        detail.setOrgId(orgId);
                        insertInvoiceCardDetail.add(detail);
                    }
                }
            }
        }
    }

    /**
     * 根据订单id列表查询发票id列表
     *
     * @param orderIdList 订单id列表
     * @return 发票id列表
     */
    public List<Long> queryByOrderIdList(List<Long> orderIdList) {
        if (CollUtil.isEmpty(orderIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.queryByOrderIdList(orderIdList);
    }

    public List<FmsOutputInvoice> getPaymentTraceBySaleOrderInfo(Long orderId, Integer orderType) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .eq(FmsOutputInvoice::getSaleOrderId, orderId)
                .eq(FmsOutputInvoice::getSaleOrderType, orderType)
                .eq(FmsOutputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
    }

    public List<FmsOutputInvoiceCardDetail> getInvoiceDetailItems(Long orderId) {
        return outputInvoiceCardDetailService.getInvoiceCardDetailsByOrderId(orderId);
    }
}
