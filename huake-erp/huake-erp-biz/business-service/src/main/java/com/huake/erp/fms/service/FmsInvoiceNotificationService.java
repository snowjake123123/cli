package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsInvoiceNotificationMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotification;
import com.huake.erp.fms.entity.FmsInvoiceNotificationCard;
import com.huake.erp.fms.entity.FmsInvoiceNotificationCardDetail;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelCard;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelCardCost;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelCardProduct;
import com.huake.erp.fms.enums.FmsInvoiceBusinessPartnerEnum;
import com.huake.erp.fms.vo.req.FmsInputInvoiceUpsertBaseVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceUpsertVo;
import com.huake.erp.fms.vo.req.FmsInputRelCardAddVo;
import com.huake.erp.fms.vo.req.FmsInvNotifySelBillReqVo;
import com.huake.erp.fms.vo.req.FmsInvoiceNotificationRelCardAddVo;
import com.huake.erp.fms.vo.req.FmsInvoiceNotificationReqVo;
import com.huake.erp.fms.vo.req.FmsInvoiceNotificationSendVo;
import com.huake.erp.fms.vo.req.FmsInvoiceNotificationUpsertVo;
import com.huake.erp.fms.vo.req.FmsInvoiceNotificationVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationCostVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationDetailPrintVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationDetailVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationInvoiceCardVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationItemVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationPageVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationProductVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationRelCardVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationSourceOrderPageVo;
import com.huake.erp.fms.vo.resp.FmsPurchaseListRespVo;
import com.huake.erp.fms.vo.resp.FmsPurchaseProductListVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.fms.enums.FmsReceiptedInvoiceStatusEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListTypeVo;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.model.system.entity.SysHsCode;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.model.system.vo.resp.SysContactSimpleVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysHsCodeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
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
import java.util.stream.Collectors;


/**
 * 开票通知单基础信息表(FmsInvoiceNotification)表服务实现类
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.INVOICE_NOTIFICATION, dataCode = "invoiceNotification")
public class FmsInvoiceNotificationService extends ServiceImpl<FmsInvoiceNotificationMapper, FmsInvoiceNotification> implements IBizPrintService {

    /**
     * 发送状态：已发送
     */
    private static final Integer SEND_STATUS_SENT = 1;

    /**
     * 可发起开票通知的采购订单状态：执行中/已完成/已关闭（口径同选单下拉 order_status in (2,3,4)）
     */
    private static final List<Integer> FILLABLE_ORDER_STATUSES = CollUtil.toList(
            BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.CLOSED.getValue());

    /**
     * 可发起开票通知的采购订单开票状态：未收票/部分收票（口径同选单下拉 invoice_status in (1,2)）
     */
    private static final List<Integer> FILLABLE_INVOICE_STATUSES = CollUtil.toList(
            FmsReceiptedInvoiceStatusEnum.NOT_RECEIPTED_INVOICE.getStatus(), FmsReceiptedInvoiceStatusEnum.PART_RECEIPTED_INVOICE.getStatus());

    @Resource
    private FmsInvoiceNotificationRelCardService relCardService;
    @Resource
    private FmsInvoiceNotificationRelCardProductService relCardProductService;
    @Resource
    private FmsInvoiceNotificationRelCardCostService relCardCostService;
    @Resource
    private FmsInvoiceNotificationCardService invoiceCardService;
    @Resource
    private FmsInvoiceNotificationCardDetailService invoiceCardDetailService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;

    @Resource
    private BizCostService costService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysHsCodeService sysHsCodeService;
    @Resource
    private SysBaseDataService sysBaseDataService;

    @Resource
    private SysContactService sysContactService;

    @Resource
    private I18nConverter i18nConverter;


    public static final List<Integer> CON_NOT_SELECT_STATUS = CollUtil.toList(BizOrderStatusEnum.TO_CLOSE.getValue(), BizOrderStatusEnum.TO_CANCEL.getValue(), BizOrderStatusEnum.CANCELLED.getValue());

    /**
     * 进项发票生成开票通知单
     * 进项发票新增/生成后调用，将进项发票新增页参数（开票信息 + 开票内容块含relOrder信息）转换为开票通知单并入库
     * 通知单初始状态：未完成、来源=生成，申请人/申请部门等页面字段由用户在通知单上补充
     *
     * @param insertVo 进项发票新增入参（开票信息 + 开票内容块）
     * @return 生成的开票通知单id
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> generateInvoiceNotificationFromInputInvoice(FmsInputInvoiceUpsertVo insertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsInputInvoiceUpsertBaseVo insertBase = insertVo.getBase();
        List<FmsInputRelCardAddVo> relCardAddVos = insertVo.getSourceCardList();

        // ========== 1.通知单主表 ==========
        FmsInvoiceNotification notification = new FmsInvoiceNotification();
        long invoiceNotificationId = IdWorker.getId();
        notification.setInvoiceId(invoiceNotificationId);
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.INVOICE_NOTIFICATION, BizSourceBillTypeEnum.INVOICE_NOTIFICATION,
                invoiceNotificationId, null, user.getOrgId(), user.getTenantId());
        notification.setInvoiceCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 开票信息（与进项发票新增页字段一一对应）
        notification.setBillType(insertBase.getBillType());
        notification.setBillingName(insertBase.getBillingName());
        notification.setTaxpayerNo(insertBase.getTaxpayerNo());
        notification.setDepositBankName(insertBase.getDepositBankName());
        notification.setDepositBankAccount(insertBase.getDepositBankAccount());
        notification.setBillingAddress(insertBase.getBillingAddress());
        notification.setContactPhone(insertBase.getContactPhone());
        notification.setReceiveEmail(insertBase.getReceiveEmail());
        notification.setReceivePhone(insertBase.getReceivePhone());
        notification.setRemark(insertBase.getRemark());
        // 业务伙伴为供货商时映射为通知单供应商
        if (Objects.equals(insertBase.getBusinessPartnerType(), FmsInvoiceBusinessPartnerEnum.SUPPLIER.getValue())) {
            notification.setBusinessPartnerId(insertBase.getBusinessPartnerId());
            notification.setBusinessPartnerCode(insertBase.getBusinessPartnerCode());
            notification.setBusinessPartnerName(insertBase.getBusinessPartnerName());
            notification.setBusinessPartnerType(1);
        }
        // 开票人填充当前用户
        notification.setApplicantId(user.getUserId());
        notification.setApplicantName(user.getRealName());
        notification.setCreateName(user.getRealName());
        notification.setOrderDate(new Date());
        notification.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        notification.setOrgId(user.getOrgId());
        notification.setSource(String.valueOf(BizOrderSourceEnum.GENERATE.getValue()));
        notification.setIsAbnormal(0);
        notification.setIsCancel(0);
        notification.setIsSourceChanged(0);
        notification.setIsSourceRevoke(0);
        notification.setOrderFreezeStatus(false);
        notification.setFreezeFrequency(0);
        notification.setVersion(0);

        // ========== 2.开票内容块（开票内容块 + 卡片产品/费用 + 开票明细卡片/明细行）==========
        List<FmsInvoiceNotificationRelCard> relCards = new ArrayList<>();
        List<FmsInvoiceNotificationRelCardProduct> relCardProducts = new ArrayList<>();
        List<FmsInvoiceNotificationRelCardCost> relCardCosts = new ArrayList<>();
        List<FmsInvoiceNotificationCard> invoiceCards = new ArrayList<>();
        List<FmsInvoiceNotificationCardDetail> invoiceCardDetails = new ArrayList<>();
        if (CollUtil.isNotEmpty(relCardAddVos)) {
            buildInputRelCardBlocks(insertBase, relCardAddVos, invoiceNotificationId,
                    relCards, relCardProducts, relCardCosts, invoiceCards, invoiceCardDetails);
        }

        // ========== 3.统一落库 ==========
        // 申请开票总额 = 各开票内容块申请开票金额之和
        notification.setTotalInvoiceAmount(relCards.stream()
                .map(FmsInvoiceNotificationRelCard::getApplyInvoiceAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        baseMapper.insert(notification);
        if (CollUtil.isNotEmpty(relCards)) {
            relCardService.saveBatch(relCards);
        }
        if (CollUtil.isNotEmpty(relCardProducts)) {
            relCardProductService.saveBatch(relCardProducts);
        }
        if (CollUtil.isNotEmpty(relCardCosts)) {
            relCardCostService.saveBatch(relCardCosts);
        }
        if (CollUtil.isNotEmpty(invoiceCards)) {
            invoiceCardService.saveBatch(invoiceCards);
        }
        if (CollUtil.isNotEmpty(invoiceCardDetails)) {
            invoiceCardDetailService.saveBatch(invoiceCardDetails);
        }
        return BaseResult.ofSuccess(invoiceNotificationId);
    }

    /**
     * 组装进项发票开票内容块：开票内容块 + 卡片产品/费用 + 开票明细卡片/明细行
     *
     * @param insertBase            进项发票开票信息（取单据类型）
     * @param relCardAddVos         开票内容块集合
     * @param invoiceNotificationId 通知单id
     * @param relCards              开票内容块集合（出参）
     * @param relCardProducts       卡片产品集合（出参）
     * @param relCardCosts          卡片费用集合（出参）
     * @param invoiceCards          开票明细卡片集合（出参）
     * @param invoiceCardDetails    开票明细行集合（出参）
     */
    private void buildInputRelCardBlocks(FmsInputInvoiceUpsertBaseVo insertBase, List<FmsInputRelCardAddVo> relCardAddVos,
                                         Long invoiceNotificationId,
                                         List<FmsInvoiceNotificationRelCard> relCards,
                                         List<FmsInvoiceNotificationRelCardProduct> relCardProducts,
                                         List<FmsInvoiceNotificationRelCardCost> relCardCosts,
                                         List<FmsInvoiceNotificationCard> invoiceCards,
                                         List<FmsInvoiceNotificationCardDetail> invoiceCardDetails) {
        SecurityUserInfo user = SecurityUtil.getUser();
        for (FmsInputRelCardAddVo blockVo : relCardAddVos) {
            // 开票内容块（源单=进项发票的relOrder信息）
            FmsInvoiceNotificationRelCard relCard = new FmsInvoiceNotificationRelCard();
            relCard.setId(IdWorker.getId());
            relCard.setInvoiceId(invoiceNotificationId);
            relCard.setSourceOrderId(blockVo.getRelOrderId());
            relCard.setSourceOrderCode(blockVo.getRelOrderCode());
            relCard.setSourceOrderType(insertBase.getRelOrderType());
            relCard.setSourceCreateBy(blockVo.getRelOrderCreateBy());
            relCard.setSourceCreateName(blockVo.getRelOrderCreateName());
            relCard.setTotalOrderAmount(blockVo.getRelOrderAmount());
            relCard.setTotalOrderBaseCurrencyAmount(blockVo.getRelBaseCurrencyAmount());
            relCard.setCurrencyType(blockVo.getRelOrderCurrency());
            relCard.setBaseCurrency(CharSequenceUtil.blankToDefault(
                    blockVo.getRelBaseCurrency(), OrgBaseCurrencyContext.currentBaseCurrency()));
            // 该块申请开票金额 = 块内开票明细卡片价税合计之和
            BigDecimal applyInvoiceAmount = BigDecimal.ZERO;
            if (CollUtil.isNotEmpty(blockVo.getInvoiceCardList())) {
                applyInvoiceAmount = blockVo.getInvoiceCardList().stream()
                        .map(FmsInputRelCardAddVo.FmsInputInvoiceCardAddVo::getTotalPriceTaxAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
            }
            relCard.setApplyInvoiceAmount(applyInvoiceAmount);
            relCard.setFeeMergeProduct(Objects.nonNull(blockVo.getFeeMergeProduct()) ? blockVo.getFeeMergeProduct() : 1);
            relCard.setAllocationRule(Objects.nonNull(blockVo.getAllocationRule()) ? blockVo.getAllocationRule() : 1);
            relCard.setOrgId(user.getOrgId());
            relCard.setTenantId(user.getTenantId());
            relCards.add(relCard);

            // 卡片产品
            if (CollUtil.isNotEmpty(blockVo.getProductItemList())) {
                for (FmsInputRelCardAddVo.FmsInputRelCardProductAddVo productVo : blockVo.getProductItemList()) {
                    FmsInvoiceNotificationRelCardProduct product = new FmsInvoiceNotificationRelCardProduct();
                    BeanUtil.copyProperties(productVo, product);
                    product.setId(IdWorker.getId());
                    product.setInvoiceId(invoiceNotificationId);
                    product.setOrderCardId(relCard.getId());
                    product.setSourceOrderId(blockVo.getRelOrderId());
                    product.setOrgId(user.getOrgId());
                    product.setTenantId(user.getTenantId());
                    relCardProducts.add(product);
                }
            }
            // 卡片费用
            if (CollUtil.isNotEmpty(blockVo.getSourceFeeList())) {
                for (FmsInputRelCardAddVo.FmsInputRelCardCostAddVo costVo : blockVo.getSourceFeeList()) {
                    FmsInvoiceNotificationRelCardCost cost = new FmsInvoiceNotificationRelCardCost();
                    BeanUtil.copyProperties(costVo, cost);
                    cost.setId(IdWorker.getId());
                    cost.setInvoiceId(invoiceNotificationId);
                    cost.setOrderCardId(relCard.getId());
                    cost.setSourceOrderId(blockVo.getRelOrderId());
                    cost.setOrgId(user.getOrgId());
                    cost.setTenantId(user.getTenantId());
                    relCardCosts.add(cost);
                }
            }
            // 开票明细卡片 + 明细行
            if (CollUtil.isNotEmpty(blockVo.getInvoiceCardList())) {
                for (FmsInputRelCardAddVo.FmsInputInvoiceCardAddVo cardVo : blockVo.getInvoiceCardList()) {
                    FmsInvoiceNotificationCard invoiceCard = new FmsInvoiceNotificationCard();
                    BeanUtil.copyProperties(cardVo, invoiceCard);
                    invoiceCard.setId(IdWorker.getId());
                    invoiceCard.setInvoiceId(invoiceNotificationId);
                    invoiceCard.setOrderCardId(relCard.getId());
                    invoiceCard.setSourceOrderId(blockVo.getRelOrderId());
                    invoiceCard.setOrgId(user.getOrgId());
                    invoiceCard.setTenantId(user.getTenantId());
                    invoiceCards.add(invoiceCard);
                    if (CollUtil.isNotEmpty(cardVo.getInvoiceItemDetailList())) {
                        for (FmsInputRelCardAddVo.FmsInputInvoiceCardDetailAddVo detailVo : cardVo.getInvoiceItemDetailList()) {
                            FmsInvoiceNotificationCardDetail detail = new FmsInvoiceNotificationCardDetail();
                            BeanUtil.copyProperties(detailVo, detail);
                            detail.setId(IdWorker.getId());
                            detail.setInvoiceId(invoiceNotificationId);
                            detail.setOrderCardId(relCard.getId());
                            detail.setSourceOrderId(blockVo.getRelOrderId());
                            detail.setInvoiceCardId(invoiceCard.getId());
                            detail.setIsManualPrice(0);
                            detail.setOrgId(user.getOrgId());
                            detail.setTenantId(user.getTenantId());
                            invoiceCardDetails.add(detail);
                        }
                    }
                }
            }
        }
    }


    /**
     * 选单：数据权限范围内、未全部开票（未开票金额大于 0）且未生成有效进项发票的，单据状态为执行中、已完成的采购订单
     *
     * @return 查询结果
     */
    public Page<FmsPurchaseListRespVo> getSelectOrderList(FmsInvNotifySelBillReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        Page<FmsPurchaseListRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<FmsPurchaseListRespVo> selectOrderPage = purchaseOrderService.selectPurchaseOrderForInvoiceNotification(page, reqVo);
        // 列表金额为本位币口径，SQL 不返回币别列，标签统一取当前组织本位币
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        selectOrderPage.getRecords().forEach(vo -> vo.setRelBaseCurrency(baseCurrency));
        return selectOrderPage;
    }


    /**
     * 获取开票通知单基制单人
     *
     * @return 查询结果
     */
    public Page<SysUser> getSelectOrderFunnelCreators(FmsInvNotifySelBillReqVo reqVo) {
        log.info("Obtain billing advice based invoicing person");
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        reqVo.setOrgId(userInfo.getOrgId());
        Page<SysUser> data = purchaseOrderService.selectPurchaseOrderCreatorForInvoiceNotification(page, reqVo);
        if (CollUtil.isEmpty(data.getRecords())) {
            return page;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        data.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(systemCreator);
            }
        });
        return data;
    }

    /**
     * 选产品
     *
     * @param relOrderId 采购订单id
     * @return 查询结果
     */
    public FmsPurchaseProductListVo getRelOrderSelectProductAndCostInfo(Long relOrderId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsPurchaseProductListVo respVo = new FmsPurchaseProductListVo();
        List<FmsPurchaseProductListVo.ProductRespVo> productList = new ArrayList<>();
        List<FmsPurchaseProductListVo.CostRespVo> costList = new ArrayList<>();

        List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseOrderProductService.findProductByOrderIds(Collections.singletonList(relOrderId));
        if (CollUtil.isNotEmpty(purchaseOrderProducts)) {
            productList = purchaseOrderProducts.stream().map(product -> {
                FmsPurchaseProductListVo.ProductRespVo productVo = new FmsPurchaseProductListVo.ProductRespVo();
                // pdId/pdCode/名称/规格/型号/单位 在产品快照父类上，字段名一致自动拷贝
                BeanUtil.copyProperties(product, productVo);
                productVo.setRelOrderId(relOrderId);
                productVo.setStandardCount(product.getPurchaseNum());
                productVo.setGiveawayCount(product.getGiveawayNum());
                productVo.setPdUnitPrice(product.getUnitPrice());
                productVo.setBaseCurrencyPdUnitPrice(product.getBaseCurrencyUnitPrice());
                productVo.setPdAmount(product.getOrderPrice());
                productVo.setBaseCurrencyProductAmount(product.getBaseCurrencyProductAmount());
                return productVo;
            }).collect(Collectors.toList());
        }
        List<BizCost> purchaseOrderCosts = costService.getCostListByBillId(relOrderId);
        if (CollUtil.isNotEmpty(purchaseOrderCosts)) {
            costList = purchaseOrderCosts.stream().map(cost -> {
                FmsPurchaseProductListVo.CostRespVo costVo = new FmsPurchaseProductListVo.CostRespVo();
                BeanUtil.copyProperties(cost, costVo);
                return costVo;
            }).collect(Collectors.toList());
        }

        // 需要查询海关编码的税额，用于计算开票明细的单价，税额等数据
        setDefaultRatx(productList, costList);

        respVo.setProductList(productList);
        respVo.setCostList(costList);
        return respVo;
    }

    /**
     * 按采购订单填充开票通知单新增页面数据
     * <p>返回结构与保存入参一致，前端可直接作为新增提交体使用；
     * 传入母单（存在有效子单）时按子单展开，每个子单一个开票内容块（子单快照+子单自己的产品/费用行），
     * 口径同选单下拉：纯采购母单不直接开票，必须按子单开票；传入普通单/子单时返回单卡片</p>
     *
     * @param relOrderId 采购订单id
     * @return 开票通知单新增页面数据
     */
    public FmsInvoiceNotificationUpsertVo fillRelCardByPurchaseOrder(Long relOrderId) {
        BizPurchaseOrderBase purchaseOrder = purchaseOrderService.getById(relOrderId);
        if (Objects.isNull(purchaseOrder)) {
            throw new ServiceException(AdminErrorCode.NOT_EXIST);
        }
        // 前置校验：单据状态与开票状态口径同选单下拉（order_status in (2,3,4)、invoice_status in (1,2)）
        if (!FILLABLE_ORDER_STATUSES.contains(purchaseOrder.getOrderStatus())
                || !FILLABLE_INVOICE_STATUSES.contains(purchaseOrder.getInvoiceStatus())) {
            throw new ServiceException(FmsErrorCode.E74207, purchaseOrder.getOrderCode());
        }
        FmsInvoiceNotificationUpsertVo upsertVo = new FmsInvoiceNotificationUpsertVo();
        // 主表开票抬头由用户填写，预置单据日期与业务伙伴（业务伙伴取母单的供货商信息，传入子单时上溯母单，无母单则取自身）
        FmsInvoiceNotificationVo notificationVo = new FmsInvoiceNotificationVo();
        notificationVo.setOrderDate(new Date());
        BizPurchaseOrderBase partnerOrder = purchaseOrder;
        if (purchaseOrder.getMasterOrderId() != null) {
            BizPurchaseOrderBase masterOrder = purchaseOrderService.getById(purchaseOrder.getMasterOrderId());
            if (Objects.nonNull(masterOrder)) {
                partnerOrder = masterOrder;
            }
        }
        notificationVo.setBusinessPartnerId(partnerOrder.getSupplierId());
        notificationVo.setBusinessPartnerCode(partnerOrder.getSupplierCode());
        notificationVo.setBusinessPartnerName(partnerOrder.getSupplierName());
        upsertVo.setInvoiceNotification(notificationVo);

        // 母单展开符合开票条件的子单（单据状态/开票状态口径同选单下拉，逻辑删除自动过滤）；无子单则当前订单单卡片
        List<BizPurchaseOrderBase> cardOrders = purchaseOrderService.lambdaQuery()
                .eq(BizPurchaseOrderBase::getMasterOrderId, relOrderId)
                .list();
        if (CollUtil.isEmpty(cardOrders)) {
            cardOrders = Collections.singletonList(purchaseOrder);
        }
        List<FmsInvoiceNotificationRelCardAddVo> relCardVos = new ArrayList<>();
        for (BizPurchaseOrderBase cardOrder : cardOrders) {
            relCardVos.add(buildRelCardFromPurchaseOrder(cardOrder));
        }
        upsertVo.setRelCardAddVos(relCardVos);
        return upsertVo;
    }

    /**
     * 按采购订单构建单个开票内容块数据
     * <p>头部快照取订单当前值（口径同发票生成链路），产品/费用行取订单明细；
     * 费用并入产品=1、分摊规则=按数量比例(1)，与进项发票采购订单源单口径一致；
     * 申请开票金额默认取订单本位币金额，由用户在页面调整；
     * 开票明细卡片由用户在页面选产品后生成，不预置</p>
     */
    private FmsInvoiceNotificationRelCardAddVo buildRelCardFromPurchaseOrder(BizPurchaseOrderBase purchaseOrder) {
        Long relOrderId = purchaseOrder.getOrderId();
        FmsInvoiceNotificationRelCardAddVo relCardVo = new FmsInvoiceNotificationRelCardAddVo();
        // 源单头部快照
        relCardVo.setSourceOrderId(relOrderId);
        relCardVo.setSourceOrderCode(purchaseOrder.getOrderCode());
        relCardVo.setSourceOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        relCardVo.setSupplierId(purchaseOrder.getSupplierId());
        relCardVo.setSupplierCode(purchaseOrder.getSupplierCode());
        relCardVo.setSupplierName(purchaseOrder.getSupplierName());
        relCardVo.setTotalOrderAmount(purchaseOrder.getTotalOrderAmount());
        relCardVo.setCurrencyType(purchaseOrder.getCurrencyName());
        relCardVo.setTotalOrderBaseCurrencyAmount(purchaseOrder.getBaseCurrencyAmount());
        relCardVo.setBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        relCardVo.setSourceCreateBy(purchaseOrder.getPreparedBy());
        relCardVo.setSourceCreateName(purchaseOrder.getPreparedName());
        relCardVo.setApplyInvoiceAmount(purchaseOrder.getBaseCurrencyAmount());
        relCardVo.setFeeMergeProduct(1);
        relCardVo.setAllocationRule(1);

        // 源单关闭/作废标记口径同 setRelationIsCancel
        if (BizOrderStatusEnum.CANCELLED.getValue().equals(purchaseOrder.getOrderStatus())) {
            relCardVo.setIsCancel(BizOrderIsCancelEnum.CANCEL.getValue());
        } else if (BizOrderStatusEnum.CLOSED.getValue().equals(purchaseOrder.getOrderStatus())) {
            relCardVo.setIsCancel(BizOrderIsCancelEnum.CLOSE.getValue());
        }
        // 产品行（字段映射口径同 getRelOrderSelectProductAndCostInfo）
        List<BizPurchaseOrderProduct> products = purchaseOrderProductService.findProductByOrderIds(Collections.singletonList(relOrderId));
        if (CollUtil.isNotEmpty(products)) {
            List<FmsInvoiceNotificationRelCardAddVo.RelCardProductAddVo> productVos = new ArrayList<>();
            for (int i = 0; i < products.size(); i++) {
                BizPurchaseOrderProduct product = products.get(i);
                FmsInvoiceNotificationRelCardAddVo.RelCardProductAddVo productVo = new FmsInvoiceNotificationRelCardAddVo.RelCardProductAddVo();
                BeanUtil.copyProperties(product, productVo);
                productVo.setProductId(product.getPdId());
                productVo.setStandardCount(product.getPurchaseNum());
                productVo.setGiveawayCount(product.getGiveawayNum());
                productVo.setPdUnitPrice(product.getUnitPrice());
                productVo.setPdBaseCurrencyUnitAmount(product.getBaseCurrencyUnitPrice());
                productVo.setPdAmount(product.getOrderPrice());
                productVo.setPdBaseCurrencyAmount(product.getBaseCurrencyProductAmount());
                productVo.setSort(i);
                productVos.add(productVo);
            }
            relCardVo.setProductAddVos(productVos);
        }
        // 费用行
        List<BizCost> costs = costService.getCostListByBillId(relOrderId);
        if (CollUtil.isNotEmpty(costs)) {
            List<FmsInvoiceNotificationRelCardAddVo.RelCardCostAddVo> costVos = new ArrayList<>();
            for (int i = 0; i < costs.size(); i++) {
                FmsInvoiceNotificationRelCardAddVo.RelCardCostAddVo costVo = new FmsInvoiceNotificationRelCardAddVo.RelCardCostAddVo();
                BeanUtil.copyProperties(costs.get(i), costVo);
                costVo.setCostBaseCurrencyAmount(costs.get(i).getBaseCurrencyCostAmount());
                costVo.setSort(i);
                costVos.add(costVo);
            }
            relCardVo.setCostAddVos(costVos);
        }
        return relCardVo;
    }

    private void setDefaultRatx(List<FmsPurchaseProductListVo.ProductRespVo> productList,
                                List<FmsPurchaseProductListVo.CostRespVo> costList) {
        List<String> pdCnNameList = productList.stream()
                .map(FmsPurchaseProductListVo.ProductRespVo::getPdCnName).distinct().collect(Collectors.toList());
        List<String> costNameList = costList.stream().map(FmsPurchaseProductListVo.CostRespVo::getCostName)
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
            for (FmsPurchaseProductListVo.ProductRespVo productRespVo : productList) {
                List<SysHsCode> pdHsCodes = hsCnNameMap.get(productRespVo.getPdCnName());
                //循环回填
                if (CollUtil.isNotEmpty(pdHsCodes) && pdHsCodes.size() == 1) {
                    SysHsCode code = pdHsCodes.get(0);
                    productRespVo.setDefaultTaxRate(hsTaxCache.get(code));
                    productRespVo.setDefaultTaxRateCnName(hsTaxCacheCnName.get(code));
                    productRespVo.setDefaultBaseDataId(hsTaxBaseDataId.get(code));
                }
            }
            for (FmsPurchaseProductListVo.CostRespVo costRespVo : costList) {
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
     * 通过ID查询单条数据
     *
     * @param invoiceId 主键
     * @return 实例对象
     */
    public BaseResult<FmsInvoiceNotificationDetailVo> getDetail(Long invoiceId) {
        log.info("Billing notice query single data,id:{}", invoiceId);
        FmsInvoiceNotificationDetailVo detailVo = new FmsInvoiceNotificationDetailVo();
        // 组织参与查询条件，其它组织的单号查不到即按无数据处理
        FmsInvoiceNotificationVo fmsInvoiceNotification = baseMapper.getDetail(invoiceId, SecurityUtil.getUser().getOrgId());
        if (Objects.isNull(fmsInvoiceNotification)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        detailVo.setInvoiceNotification(fmsInvoiceNotification);
        // 开票内容
        List<FmsInvoiceNotificationRelCard> relCards = relCardService.getListByInvoiceId(invoiceId);
        detailVo.setRelCardList(buildRelCardList(relCards,
                relCardProductService.getListByInvoiceId(invoiceId),
                relCardCostService.getListByInvoiceId(invoiceId),
                invoiceCardService.getListByInvoiceId(invoiceId),
                invoiceCardDetailService.getListByInvoiceId(invoiceId)));
        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 组装编辑详情的开票内容：块头取开票内容块本身，
     * 产品/费用/开票明细卡片按源单卡片id归组，开票明细行按开票明细卡片id归组
     */
    private List<FmsInvoiceNotificationRelCardVo> buildRelCardList(List<FmsInvoiceNotificationRelCard> relCards,
                                                                   List<FmsInvoiceNotificationRelCardProduct> relCardProducts,
                                                                   List<FmsInvoiceNotificationRelCardCost> relCardCosts,
                                                                   List<FmsInvoiceNotificationCard> invoiceCards,
                                                                   List<FmsInvoiceNotificationCardDetail> invoiceCardDetails) {
        // 开票明细行按开票明细卡片id归组
        Map<Long, List<FmsInvoiceNotificationCardDetail>> cardDetailMap = invoiceCardDetails.stream()
                .filter(detail -> Objects.nonNull(detail.getInvoiceCardId()))
                .collect(Collectors.groupingBy(FmsInvoiceNotificationCardDetail::getInvoiceCardId));
        // 产品/费用/开票明细卡片按源单卡片id归组
        Map<Long, List<FmsInvoiceNotificationRelCardProduct>> productMap = relCardProducts.stream()
                .filter(product -> Objects.nonNull(product.getOrderCardId()))
                .collect(Collectors.groupingBy(FmsInvoiceNotificationRelCardProduct::getOrderCardId));
        Map<Long, List<FmsInvoiceNotificationRelCardCost>> costMap = relCardCosts.stream()
                .filter(cost -> Objects.nonNull(cost.getOrderCardId()))
                .collect(Collectors.groupingBy(FmsInvoiceNotificationRelCardCost::getOrderCardId));
        Map<Long, List<FmsInvoiceNotificationCard>> cardMap = invoiceCards.stream()
                .filter(card -> Objects.nonNull(card.getOrderCardId()))
                .collect(Collectors.groupingBy(FmsInvoiceNotificationCard::getOrderCardId));

        // 是否报关：采购订单取关联出口订单交易信息，批量查询避免循环查库；未关联出口订单时为null
        Map<Long, Boolean> declareCustomMap = new HashMap<>();
        List<Long> purchaseOrderIds = relCards.stream()
                .filter(relCard -> BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(relCard.getSourceOrderType()))
                .map(FmsInvoiceNotificationRelCard::getSourceOrderId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(purchaseOrderIds)) {
            List<DownListTypeVo> declareCustomList = purchaseOrderService.getSourceSaleOrderDeclareCustome(purchaseOrderIds);
            if (CollUtil.isNotEmpty(declareCustomList)) {
                for (DownListTypeVo vo : declareCustomList) {
                    if (Objects.nonNull(vo.getId())) {
                        declareCustomMap.put(vo.getId(), vo.getIsTrue());
                    }
                }
            }
        }

        List<FmsInvoiceNotificationRelCardVo> relCardList = new ArrayList<>();
        for (FmsInvoiceNotificationRelCard relCard : relCards) {
            List<FmsInvoiceNotificationRelCardProduct> products = productMap.getOrDefault(relCard.getId(), Collections.emptyList());
            List<FmsInvoiceNotificationRelCardCost> costs = costMap.getOrDefault(relCard.getId(), Collections.emptyList());
            List<FmsInvoiceNotificationCard> cards = cardMap.getOrDefault(relCard.getId(), Collections.emptyList());
            FmsInvoiceNotificationRelCardVo relCardVo = new FmsInvoiceNotificationRelCardVo();
            BeanUtil.copyProperties(relCard, relCardVo);
            relCardVo.setInvoiceNotificationId(relCard.getInvoiceId());
            relCardVo.setIsDeclareCustoms(declareCustomMap.get(relCard.getSourceOrderId()));
            relCardVo.setProductList(products.stream()
                    .sorted(Comparator.comparing(FmsInvoiceNotificationRelCardProduct::getSort,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(product -> {
                        FmsInvoiceNotificationProductVo productVo = new FmsInvoiceNotificationProductVo();
                        BeanUtil.copyProperties(product, productVo);
                        productVo.setInvoiceNotificationId(product.getInvoiceId());
                        return productVo;
                    }).collect(Collectors.toList()));
            relCardVo.setCostList(costs.stream()
                    .sorted(Comparator.comparing(FmsInvoiceNotificationRelCardCost::getSort,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(cost -> {
                        FmsInvoiceNotificationCostVo costVo = new FmsInvoiceNotificationCostVo();
                        BeanUtil.copyProperties(cost, costVo);
                        costVo.setInvoiceNotificationId(cost.getInvoiceId());
                        return costVo;
                    }).collect(Collectors.toList()));
            relCardVo.setInvoiceCardList(cards.stream()
                    .sorted(Comparator.comparing(FmsInvoiceNotificationCard::getSort,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(card -> {
                        FmsInvoiceNotificationInvoiceCardVo cardVo = new FmsInvoiceNotificationInvoiceCardVo();
                        BeanUtil.copyProperties(card, cardVo);
                        cardVo.setInvoiceNotificationId(card.getInvoiceId());
                        cardVo.setInvoiceItemDetailList(cardDetailMap.getOrDefault(card.getId(), Collections.emptyList()).stream()
                                .sorted(Comparator.comparing(FmsInvoiceNotificationCardDetail::getSort,
                                        Comparator.nullsLast(Comparator.naturalOrder())))
                                .map(detail -> {
                                    FmsInvoiceNotificationItemVo itemVo = new FmsInvoiceNotificationItemVo();
                                    BeanUtil.copyProperties(detail, itemVo);
                                    itemVo.setInvoiceNotificationId(detail.getInvoiceId());
                                    return itemVo;
                                }).collect(Collectors.toList()));
                        return cardVo;
                    }).collect(Collectors.toList()));
            relCardList.add(relCardVo);
        }
        return relCardList;
    }

    /**
     * 分页查询
     *
     * @return 查询结果
     */

    public BaseResult<Page<FmsInvoiceNotificationPageVo>> findPage(FmsInvoiceNotificationReqVo reqVo) {
        log.info("Billing notice query page data,reqVo:{}", reqVo);
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.nonNull(reqVo.getOrderDateStart())) {
            reqVo.setOrderDateStart(DateUtil.beginOfDay(reqVo.getOrderDateStart()));
        }
        if (Objects.nonNull(reqVo.getOrderDateEnd())) {
            reqVo.setOrderDateEnd(DateUtil.endOfDay(reqVo.getOrderDateEnd()));
        }
        // 排序字段转换
        List<SortVO> sorts = reqVo.getSorts();
        if (CollUtil.isNotEmpty(sorts)) {
            for (SortVO sort : sorts) {
                // 将驼峰转下划线
                String dbKey = StrUtil.toUnderlineCase(sort.getSortKey());
                sort.setSortKey(dbKey);
            }
        }

        Page<FmsInvoiceNotificationPageVo> page = baseMapper.findPage(reqVo,
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        fillNotificationPageData(page.getRecords());
        return BaseResult.ofSuccess(page);
    }


    public BaseResult<Page<SysUser>> creatorFunnel(FmsInvoiceNotificationReqVo reqVo) {
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (Objects.nonNull(reqVo.getOrderDateStart())) {
            reqVo.setOrderDateStart(DateUtil.beginOfDay(reqVo.getOrderDateStart()));
        }
        if (Objects.nonNull(reqVo.getOrderDateEnd())) {
            reqVo.setOrderDateEnd(DateUtil.endOfDay(reqVo.getOrderDateEnd()));
        }
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        reqVo.setOrgId(userInfo.getOrgId());
        Page<SysUser> data = baseMapper.creatorFunnel(page, reqVo);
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


    /**
     * 列表后置组装：源单编号列表、未发送单据的收件人/邮箱（取供货商默认联系人）
     */
    private void fillNotificationPageData(List<FmsInvoiceNotificationPageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> invoiceIds = records.stream().map(FmsInvoiceNotificationPageVo::getInvoiceId).collect(Collectors.toList());
        Map<Long, List<FmsInvoiceNotificationRelCard>> relationMap = relCardService.getListByInvoiceIds(invoiceIds)
                .stream().collect(Collectors.groupingBy(FmsInvoiceNotificationRelCard::getInvoiceId));
        fillSourceOrderList(records, relationMap);
        fillConsignee(records, relationMap);
    }

    /**
     * 组装源单编号列表（采购订单类型的源单回填采购类型）
     */
    private void fillSourceOrderList(List<FmsInvoiceNotificationPageVo> records,
                                     Map<Long, List<FmsInvoiceNotificationRelCard>> relationMap) {
        Set<Long> purchaseOrderIds = relationMap.values().stream()
                .flatMap(List::stream)
                .filter(r -> BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(r.getSourceOrderType()))
                .map(FmsInvoiceNotificationRelCard::getSourceOrderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Integer> purchaseTypeMap = CollUtil.isEmpty(purchaseOrderIds) ? Collections.emptyMap()
                : purchaseOrderService.listByIds(purchaseOrderIds).stream()
                .filter(order -> Objects.nonNull(order.getPurchaseType()))
                .collect(Collectors.toMap(BizPurchaseOrderBase::getOrderId, BizPurchaseOrderBase::getPurchaseType, (a, b) -> a));
        for (FmsInvoiceNotificationPageVo record : records) {
            List<FmsInvoiceNotificationRelCard> relations = relationMap.get(record.getInvoiceId());
            if (CollUtil.isEmpty(relations)) {
                continue;
            }
            List<FmsInvoiceNotificationSourceOrderPageVo> sourceOrders = relations.stream().map(relation -> {
                FmsInvoiceNotificationSourceOrderPageVo sourceOrder = new FmsInvoiceNotificationSourceOrderPageVo();
                sourceOrder.setInvoiceId(record.getInvoiceId());
                sourceOrder.setSourceOrderId(relation.getSourceOrderId());
                sourceOrder.setSourceOrderCode(relation.getSourceOrderCode());
                sourceOrder.setSourceCreateName(relation.getSourceCreateName());
                sourceOrder.setPurchaseType(purchaseTypeMap.get(relation.getSourceOrderId()));
                return sourceOrder;
            }).collect(Collectors.toList());
            record.setSourceOrderList(sourceOrders);
        }
    }

    /**
     * 组装收件人/邮箱：未发送取供货商默认联系人姓名及常用邮箱，已发送取主表落库值
     */
    private void fillConsignee(List<FmsInvoiceNotificationPageVo> records,
                               Map<Long, List<FmsInvoiceNotificationRelCard>> relationMap) {
        List<FmsInvoiceNotificationPageVo> unsentRecords = records.stream()
                .filter(record -> !Objects.equals(record.getSendStatus(), SEND_STATUS_SENT))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(unsentRecords)) {
            return;
        }
        // 记录对应的供货商id：优先取关联单据上的供货商，缺失时回退主表业务伙伴（供货商类型）
        List<Long> fallbackInvoiceIds = unsentRecords.stream()
                .filter(record -> CollUtil.isEmpty(relationMap.get(record.getInvoiceId()))
                        || relationMap.get(record.getInvoiceId()).stream()
                        .allMatch(relation -> Objects.isNull(relation.getSupplierId())))
                .map(FmsInvoiceNotificationPageVo::getInvoiceId)
                .collect(Collectors.toList());
        Map<Long, Long> partnerIdMap = CollUtil.isEmpty(fallbackInvoiceIds) ? Collections.emptyMap()
                : listByIds(fallbackInvoiceIds).stream()
                .filter(notification -> Objects.nonNull(notification.getBusinessPartnerId()))
                .filter(notification -> Objects.equals(FmsInvoiceBusinessPartnerEnum.SUPPLIER.getValue(),
                        notification.getBusinessPartnerType()))
                .collect(Collectors.toMap(FmsInvoiceNotification::getInvoiceId, FmsInvoiceNotification::getBusinessPartnerId, (a, b) -> a));
        Map<Long, Long> recordSupplierMap = new HashMap<>();
        Set<Long> supplierIds = new HashSet<>();
        for (FmsInvoiceNotificationPageVo record : unsentRecords) {
            Long supplierId = Optional.ofNullable(relationMap.get(record.getInvoiceId())).orElse(Collections.emptyList()).stream()
                    .map(FmsInvoiceNotificationRelCard::getSupplierId)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(partnerIdMap.get(record.getInvoiceId()));
            if (Objects.nonNull(supplierId)) {
                recordSupplierMap.put(record.getInvoiceId(), supplierId);
                supplierIds.add(supplierId);
            }
        }
        if (CollUtil.isEmpty(supplierIds)) {
            return;
        }
        // 供货商默认联系人
        Map<Long, SysContactSimpleVo> defaultContactMap = new HashMap<>();
        sysContactService.getSimpleContactByModuleIds(new ArrayList<>(supplierIds))
                .forEach((moduleId, contacts) -> contacts.stream()
                        .filter(contact -> DefaultStatusEnum.THE_DEFAULT.getKey().equals(contact.getIsDefault()))
                        .findFirst()
                        .ifPresent(contact -> defaultContactMap.put(moduleId, contact)));
        for (FmsInvoiceNotificationPageVo record : unsentRecords) {
            SysContactSimpleVo contact = Optional.ofNullable(recordSupplierMap.get(record.getInvoiceId()))
                    .map(defaultContactMap::get)
                    .orElse(null);
            if (Objects.nonNull(contact)) {
                record.setConsignee(contact.getContactName());
                record.setEmail(contact.getCommonMail());
            }
        }
    }

    /**
     * 新增数据
     *
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(FmsInvoiceNotificationUpsertVo upsertVo) {
        log.info("Billing notice insert data,upsertVo:{}", upsertVo);
        FmsInvoiceNotification fmsInvoiceNotification = buildNotification(upsertVo);
        baseMapper.insert(fmsInvoiceNotification);
        return BaseResult.ofSuccess(fmsInvoiceNotification);
    }

    private FmsInvoiceNotification buildNotification(FmsInvoiceNotificationUpsertVo notificationUpsertVo) {
        FmsInvoiceNotificationVo upsertVo = notificationUpsertVo.getInvoiceNotification();
        List<FmsInvoiceNotificationRelCardAddVo> relCardAddVos = notificationUpsertVo.getRelCardAddVos();

        FmsInvoiceNotification fmsInvoiceNotification = new FmsInvoiceNotification();
        BeanUtil.copyProperties(upsertVo, fmsInvoiceNotification);
        SecurityUserInfo user = SecurityUtil.getUser();
        fmsInvoiceNotification.setInvoiceId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.INVOICE_NOTIFICATION, BizSourceBillTypeEnum.INVOICE_NOTIFICATION,
                fmsInvoiceNotification.getInvoiceId(), upsertVo.getInvoiceCode(), user.getOrgId(), user.getTenantId());
        fmsInvoiceNotification.setInvoiceCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        fmsInvoiceNotification.setCreateName(SecurityUtil.getUser().getRealName());
        fmsInvoiceNotification.setOrderDate(new Date());
        fmsInvoiceNotification.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        fmsInvoiceNotification.setOrgId(user.getOrgId());
        if (CollUtil.isNotEmpty(relCardAddVos)) {
            // 设置关联单据是否关闭
            setRelationIsCancel(relCardAddVos);
            // 保存关联单据及开票内容块
            saveRelCards(fmsInvoiceNotification, relCardAddVos);
        }
        return fmsInvoiceNotification;
    }

    /**
     * 保存开票内容块：开票内容块 + 卡片产品/费用 + 开票明细卡片/明细行
     */
    private void saveRelCards(FmsInvoiceNotification fmsInvoiceNotification, List<FmsInvoiceNotificationRelCardAddVo> relCardAddVos) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long invoiceId = fmsInvoiceNotification.getInvoiceId();
        List<FmsInvoiceNotificationRelCard> relCards = new ArrayList<>();
        List<FmsInvoiceNotificationRelCardProduct> relCardProducts = new ArrayList<>();
        List<FmsInvoiceNotificationRelCardCost> relCardCosts = new ArrayList<>();
        List<FmsInvoiceNotificationCard> invoiceCards = new ArrayList<>();
        List<FmsInvoiceNotificationCardDetail> invoiceCardDetails = new ArrayList<>();
        for (FmsInvoiceNotificationRelCardAddVo blockVo : relCardAddVos) {
            // 开票内容块（含源单快照 + 费用分摊配置）
            FmsInvoiceNotificationRelCard relCard = new FmsInvoiceNotificationRelCard();
            BeanUtil.copyProperties(blockVo, relCard);
            relCard.setId(IdWorker.getId());
            relCard.setInvoiceId(invoiceId);
            relCard.setOrgId(user.getOrgId());
            relCard.setTenantId(user.getTenantId());
            relCards.add(relCard);
            // 卡片产品
            if (CollUtil.isNotEmpty(blockVo.getProductAddVos())) {
                for (FmsInvoiceNotificationRelCardAddVo.RelCardProductAddVo productVo : blockVo.getProductAddVos()) {
                    FmsInvoiceNotificationRelCardProduct product = new FmsInvoiceNotificationRelCardProduct();
                    BeanUtil.copyProperties(productVo, product);
                    product.setId(IdWorker.getId());
                    product.setInvoiceId(invoiceId);
                    product.setOrderCardId(relCard.getId());
                    product.setSourceOrderId(blockVo.getSourceOrderId());
                    product.setOrgId(user.getOrgId());
                    product.setTenantId(user.getTenantId());
                    relCardProducts.add(product);
                }
            }
            // 卡片费用
            if (CollUtil.isNotEmpty(blockVo.getCostAddVos())) {
                for (FmsInvoiceNotificationRelCardAddVo.RelCardCostAddVo costVo : blockVo.getCostAddVos()) {
                    FmsInvoiceNotificationRelCardCost cost = new FmsInvoiceNotificationRelCardCost();
                    BeanUtil.copyProperties(costVo, cost);
                    cost.setId(IdWorker.getId());
                    cost.setInvoiceId(invoiceId);
                    cost.setOrderCardId(relCard.getId());
                    cost.setSourceOrderId(blockVo.getSourceOrderId());
                    cost.setOrgId(user.getOrgId());
                    cost.setTenantId(user.getTenantId());
                    relCardCosts.add(cost);
                }
            }
            // 开票明细卡片 + 明细行
            if (CollUtil.isNotEmpty(blockVo.getInvoiceCardAddVos())) {
                for (FmsInvoiceNotificationRelCardAddVo.InvoiceCardAddVo cardVo : blockVo.getInvoiceCardAddVos()) {
                    FmsInvoiceNotificationCard invoiceCard = new FmsInvoiceNotificationCard();
                    BeanUtil.copyProperties(cardVo, invoiceCard);
                    invoiceCard.setId(IdWorker.getId());
                    invoiceCard.setInvoiceId(invoiceId);
                    invoiceCard.setOrderCardId(relCard.getId());
                    invoiceCard.setSourceOrderId(blockVo.getSourceOrderId());
                    invoiceCard.setOrgId(user.getOrgId());
                    invoiceCard.setTenantId(user.getTenantId());
                    invoiceCards.add(invoiceCard);
                    if (CollUtil.isNotEmpty(cardVo.getDetailAddVos())) {
                        for (FmsInvoiceNotificationRelCardAddVo.InvoiceCardDetailAddVo detailVo : cardVo.getDetailAddVos()) {
                            FmsInvoiceNotificationCardDetail detail = new FmsInvoiceNotificationCardDetail();
                            BeanUtil.copyProperties(detailVo, detail);
                            detail.setId(IdWorker.getId());
                            detail.setInvoiceId(invoiceId);
                            detail.setOrderCardId(relCard.getId());
                            detail.setSourceOrderId(blockVo.getSourceOrderId());
                            detail.setInvoiceCardId(invoiceCard.getId());
                            detail.setOrgId(user.getOrgId());
                            detail.setTenantId(user.getTenantId());
                            invoiceCardDetails.add(detail);
                        }
                    }
                }
            }
        }
        relCardService.saveBatch(relCards);
        relCardProductService.saveBatch(relCardProducts);
        relCardCostService.saveBatch(relCardCosts);
        invoiceCardService.saveBatch(invoiceCards);
        invoiceCardDetailService.saveBatch(invoiceCardDetails);
    }


    private void checkFreezeStatus(FmsInvoiceNotification f) {
        if (Boolean.TRUE.equals(f.getOrderFreezeStatus())) {
            throw new ServiceException(OrderCancelErrorCode.CANCEL_FREEZING);
        }
    }

    /**
     * 修改数据
     *
     * @param upsertVo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsInvoiceNotification.class, ids = "#upsertVo.invoiceNotification.invoiceId", statusColumn = "order_status")
    public BaseResult<Object> update(FmsInvoiceNotificationUpsertVo upsertVo) {
        Long invoiceId = upsertVo.getInvoiceNotification().getInvoiceId();
        log.info("Billing notice update data,id:{}, upsertVo:{}", invoiceId, upsertVo);
        FmsInvoiceNotification invoiceNotification = getById(invoiceId);
        if (Objects.isNull(invoiceNotification)) {
            throw new ServiceException(AdminErrorCode.NOT_EXIST);
        }
        checkFreezeStatus(invoiceNotification);
        // 缺陷：开票通知单修改保存被"不可修改别人的单据"拦截；产品口径：开票通知单只有按钮权限，能看到就能操作，故放开制单人限制
        SecurityUserInfo user = SecurityUtil.getUser();
        BeanUtil.copyProperties(upsertVo.getInvoiceNotification(), invoiceNotification);
        // 主键兜底：防止 VO 空值拷贝覆盖实体主键导致 updateById 失败
        invoiceNotification.setInvoiceId(invoiceId);
        // 删除原子表数据及溯源关系
        deleteChildData(CollUtil.toList(invoiceId));
        // 重建开票内容块、开票卡片等子表数据（与 insert 同口径：先按源单状态重算关闭标记再保存）
        if (CollUtil.isNotEmpty(upsertVo.getRelCardAddVos())) {
            setRelationIsCancel(upsertVo.getRelCardAddVos());
            saveRelCards(invoiceNotification, upsertVo.getRelCardAddVos());
        }
        invoiceNotification.setCreateBy(user.getUserId());
        invoiceNotification.setCreateName(user.getRealName());
        // 发票类型被清空（null）时 updateById 默认忽略 null 字段无法落库，合并到同一条 update 中显式置空
        baseMapper.update(invoiceNotification, new LambdaUpdateWrapper<FmsInvoiceNotification>()
                .eq(FmsInvoiceNotification::getInvoiceId, invoiceId)
                .set(upsertVo.getInvoiceNotification().getBillType() == null,
                        FmsInvoiceNotification::getBillType, null));
        return BaseResult.ofSuccess(invoiceNotification);
    }

    /**
     * 删除子表数据及溯源关系
     */
    private void deleteChildData(List<Long> invoiceIds) {
        relCardService.deleteByInvoiceIds(invoiceIds);
        relCardProductService.deleteByInvoiceIds(invoiceIds);
        relCardCostService.deleteByInvoiceIds(invoiceIds);
        invoiceCardService.deleteByInvoiceIds(invoiceIds);
        invoiceCardDetailService.deleteByInvoiceIds(invoiceIds);
    }

    /**
     * 通过主键删除数据
     *
     * @param idList 主键
     * @param
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsInvoiceNotification.class, ids = "#idList", statusColumn = "order_status")
    public BaseResult<Object> delete(List<Long> idList) {
        log.info("Billing notice delete data,idList:{}", idList);
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        List<FmsInvoiceNotification> notificationList = listByIds(idList);
        List<FmsInvoiceNotification> freezeList = notificationList.stream()
                .filter(item -> Boolean.TRUE.equals(item.getOrderFreezeStatus()))
                .toList();
        if (!freezeList.isEmpty()) {
            List<String> freezeCodes = freezeList.stream().map(FmsInvoiceNotification::getInvoiceCode).toList();
            throw new ServiceException(FmsErrorCode.E70897, String.join(",", freezeCodes));
        }

        // 已发送的单据不允许删除
        List<FmsInvoiceNotification> sendedList = notificationList.stream()
                .filter(item -> SEND_STATUS_SENT.equals(item.getSendStatus()))
                .toList();
        if (!sendedList.isEmpty()) {
            List<String> sendCodes = sendedList.stream().map(FmsInvoiceNotification::getInvoiceCode).toList();
            throw new ServiceException(FmsErrorCode.E70898, String.join(",", sendCodes));
        }
        deleteChildData(idList);
        return BaseResult.ofSuccess(baseMapper.deleteByIds(idList));
    }


    @Override
    public PrintModel getPrintData(Long orderId) {
        FmsInvoiceNotification notification = getById(orderId);
        if (Objects.isNull(notification)) {
            return null;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsInvoiceNotificationDetailPrintVo printVo = new FmsInvoiceNotificationDetailPrintVo();
        printVo.setPrintOrgId(user.getOrgId());
        printVo.setPrintUserId(notification.getCreateBy());
        // 开票通知单没有审批流
        printVo.setOrderFlowStatus(PcsFlowStateEnum.EMPTY.getCode());
        printVo.setIsEnableApproval(Boolean.FALSE);

        // 开票抬头（打印字段与库表字段的映射：companyName=开票名称、taxNo=纳税人识别号、bankDeposit=开户行名称、bankAccountNo=开户行账号、address=开票地址、phone=联系电话、totalPriceTax=价税合计）
        FmsInvoiceNotificationDetailPrintVo.InvoiceNoticeBaseVo baseInfo = new FmsInvoiceNotificationDetailPrintVo.InvoiceNoticeBaseVo();
        baseInfo.setCompanyName(notification.getBillingName());
        baseInfo.setTaxNo(notification.getTaxpayerNo());
        baseInfo.setBankDeposit(notification.getDepositBankName());
        baseInfo.setBankAccountNo(notification.getDepositBankAccount());
        baseInfo.setAddress(notification.getBillingAddress());
        baseInfo.setPhone(notification.getContactPhone());
        baseInfo.setRemark(notification.getRemark());
        baseInfo.setTotalPriceTax(notification.getTotalInvoiceAmount());
        printVo.setBase(baseInfo);

        printVo.setInvoiceItemList(buildInvoiceNoticeItems(orderId));
        printVo.setProductList(buildInvoiceNoticeProducts(orderId));
        return printVo;
    }

    /**
     * 组装打印的开票明细列表：以开票明细行为主，附带所属开票内容块的订单信息；
     * 规格/型号按开票品名匹配块内产品行回填，价税合计汇总到开票抬头
     *
     * @param invoiceId 通知单id
     */
    private List<FmsInvoiceNotificationDetailPrintVo.InvoiceNoticeItemVo> buildInvoiceNoticeItems(Long invoiceId) {
        // 获取通知单下所有开票内容块
        List<FmsInvoiceNotificationRelCard> relCards = relCardService.getListByInvoiceId(invoiceId);
        // 块内产品行按 源单卡片id 分组，用于按开票品名回填规格/型号
        Map<Long, List<FmsInvoiceNotificationRelCardProduct>> relCardProductMap = relCardProductService.getListByInvoiceId(invoiceId).stream()
                .collect(Collectors.groupingBy(FmsInvoiceNotificationRelCardProduct::getOrderCardId));
        // 块内开票卡片按 源单卡片id 分组
        Map<Long, List<FmsInvoiceNotificationCard>> cardMap = invoiceCardService.getListByInvoiceId(invoiceId).stream()
                .filter(card -> Objects.nonNull(card.getOrderCardId()))
                .collect(Collectors.groupingBy(FmsInvoiceNotificationCard::getOrderCardId));
        Map<Long, List<FmsInvoiceNotificationCardDetail>> cardDetailMap = invoiceCardDetailService.getListByInvoiceId(invoiceId).stream()
                .filter(detail -> Objects.nonNull(detail.getInvoiceCardId()))
                .collect(Collectors.groupingBy(FmsInvoiceNotificationCardDetail::getInvoiceCardId));

        List<FmsInvoiceNotificationDetailPrintVo.InvoiceNoticeItemVo> itemList = new ArrayList<>();
        for (FmsInvoiceNotificationRelCard relCard : relCards) {
            // 块内产品行按 开票品名 建索引，用于规格/型号回填
            Map<String, FmsInvoiceNotificationRelCardProduct> productNameMap = relCardProductMap
                    .getOrDefault(relCard.getId(), Collections.emptyList()).stream()
                    .filter(p -> Objects.nonNull(p.getPdCnName()))
                    .collect(Collectors.toMap(FmsInvoiceNotificationRelCardProduct::getPdCnName, p -> p, (a, b) -> a));
            for (FmsInvoiceNotificationCard card : cardMap.getOrDefault(relCard.getId(), Collections.emptyList()).stream()
                    .sorted(Comparator.comparing(FmsInvoiceNotificationCard::getSort,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .collect(Collectors.toList())) {
                for (FmsInvoiceNotificationCardDetail detail : cardDetailMap.getOrDefault(card.getId(), Collections.emptyList()).stream()
                        .sorted(Comparator.comparing(FmsInvoiceNotificationCardDetail::getSort,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                        .collect(Collectors.toList())) {
                    FmsInvoiceNotificationDetailPrintVo.InvoiceNoticeItemVo itemVo =
                            new FmsInvoiceNotificationDetailPrintVo.InvoiceNoticeItemVo();
                    itemVo.setOrderCode(relCard.getSourceOrderCode());
                    itemVo.setFactoryNum(relCard.getManufacturerNum());
                    itemVo.setInvoiceItemName(detail.getInvoiceItemName());
                    itemVo.setInvoiceUnitPrice(Objects.nonNull(detail.getInvoiceUnitPricePointTwo())
                            ? detail.getInvoiceUnitPricePointTwo() : detail.getInvoiceUnitPrice());
                    itemVo.setInvoiceNum(detail.getInvoiceCount());
                    itemVo.setMeterUnitName(detail.getInvoiceUnit());
                    itemVo.setTaxRateCnName(detail.getTaxRateCnName());
                    itemVo.setTaxAmount(detail.getTaxAmount());
                    // 打印"金额（不含税）"列取不含税金额，"价税合计"列直接取明细行价税合计
                    itemVo.setTotalPriceTax(detail.getTotalAmount());
                    itemVo.setPriceTax(detail.getTotalPriceTax());
                    // 规格/型号：按开票品名匹配块内产品行回填
                    FmsInvoiceNotificationRelCardProduct matchProduct = productNameMap.get(detail.getInvoiceItemName());
                    if (Objects.nonNull(matchProduct)) {
                        itemVo.setSpecsCnName(matchProduct.getSpecsCnName());
                        itemVo.setPdCnModel(matchProduct.getPdCnModel());
                    }
                    itemList.add(itemVo);
                }
            }
        }
        return itemList;
    }

    /**
     * 组装打印的产品信息列表：块内产品行快照 + 所属开票内容块的源单冗余信息
     *
     * @param invoiceId 通知单id
     */
    private List<FmsInvoiceNotificationDetailPrintVo.InvoiceNoticeProductVo> buildInvoiceNoticeProducts(Long invoiceId) {
        // 块id → 块，用于产品行冗余源单编号与金额
        Map<Long, FmsInvoiceNotificationRelCard> relCardMap = relCardService.getListByInvoiceId(invoiceId).stream()
                .collect(Collectors.toMap(FmsInvoiceNotificationRelCard::getId, relCard -> relCard, (a, b) -> a));
        List<FmsInvoiceNotificationRelCardProduct> relCardProducts = relCardProductService.getListByInvoiceId(invoiceId).stream()
                .sorted(Comparator.comparing(FmsInvoiceNotificationRelCardProduct::getSort,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
        List<FmsInvoiceNotificationDetailPrintVo.InvoiceNoticeProductVo> productList = new ArrayList<>();
        for (FmsInvoiceNotificationRelCardProduct product : relCardProducts) {
            FmsInvoiceNotificationDetailPrintVo.InvoiceNoticeProductVo productVo =
                    new FmsInvoiceNotificationDetailPrintVo.InvoiceNoticeProductVo();
            productVo.setPdCode(product.getPdCode());
            productVo.setPdCnName(product.getPdCnName());
            productVo.setPdEnName(product.getPdEnName());
            productVo.setPdCnModel(product.getPdCnModel());
            productVo.setPdEnModel(product.getPdEnModel());
            productVo.setSpecsCnName(product.getSpecsCnName());
            productVo.setSpecsEnName(product.getSpecsEnName());
            productVo.setMeterUnitName(product.getMeterUnitName());
            productVo.setMeterUnitSymbol(product.getMeterUnitSymbol());
            productVo.setStandardCount(toPrintCount(product.getStandardCount()));
            productVo.setGiveawayCount(toPrintCount(product.getGiveawayCount()));
            productVo.setPdCount(toPrintCount(AmountUtil.addContainNull(product.getStandardCount(), product.getGiveawayCount())));
            productVo.setPdUnitPrice(product.getPdUnitPrice());
            productVo.setPdAmount(product.getPdAmount());
            productVo.setPdBaseCurrencyAmount(product.getPdBaseCurrencyAmount());
            // 明细行冗余源单信息（采购订单号、订单本位币金额、申请开票金额），供打印模板逐行展示
            FmsInvoiceNotificationRelCard relCard = relCardMap.get(product.getOrderCardId());
            if (Objects.nonNull(relCard)) {
                productVo.setSourceOrderNo(relCard.getSourceOrderCode());
                productVo.setSourceOrderBaseAmount(toPrintAmount(relCard.getTotalOrderBaseCurrencyAmount()));
                productVo.setSourceOrderApplyAmount(relCard.getApplyInvoiceAmount());
            }
            productList.add(productVo);
        }
        return productList;
    }

    /**
     * 打印金额统一保留两位小数（四舍五入），金额为空时保持为空
     */
    private BigDecimal toPrintAmount(BigDecimal amount) {
        return Objects.isNull(amount) ? null : AmountUtil.setDecimalTwoScale(amount);
    }

    /**
     * 打印数量统一保留两位小数（四舍五入），数量为空时保持为空
     */
    private BigDecimal toPrintCount(BigDecimal count) {
        return Objects.isNull(count) ? null : AmountUtil.setDecimalTwoScale(count);
    }


    /**
     * 获取关联单据是否关闭（根据源采购订单状态回填到开票内容块）
     *
     * @param relCardAddVos 开票内容块列表
     */
    public void setRelationIsCancel(List<FmsInvoiceNotificationRelCardAddVo> relCardAddVos) {
        List<Long> sourceOrderIds = relCardAddVos.stream()
                .map(FmsInvoiceNotificationRelCardAddVo::getSourceOrderId).collect(Collectors.toList());
        List<BizPurchaseOrderBase> purchaseOrderBases = purchaseOrderService.list(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .in(BizPurchaseOrderBase::getOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(purchaseOrderBases)) {
            throw new ServiceException(FmsErrorCode.E70865);
        }
        // 判断订单状态
        Map<Long, Integer> statusMap = purchaseOrderBases.stream().collect(Collectors
                .toMap(BizPurchaseOrderBase::getOrderId, BizPurchaseOrderBase::getOrderStatus, (a, b) -> a));
        // 产品口径：上游单据逆向（作废/关闭中）不影响已生成的开票通知单保存，去掉状态校验
        // if (CollUtil.isNotEmpty(CollUtil.intersection(statusMap.values(), CON_NOT_SELECT_STATUS))) {
        //     throw new ServiceException(FmsErrorCode.E70866);
        // }
        for (FmsInvoiceNotificationRelCardAddVo blockVo : relCardAddVos) {
            Integer orderStatus = statusMap.get(blockVo.getSourceOrderId());
            if (BizOrderStatusEnum.CLOSED.getValue().equals(orderStatus)) {
                blockVo.setIsCancel(BizOrderIsCancelEnum.CLOSE.getValue());
            } else if (BizOrderStatusEnum.CANCELLED.getValue().equals(orderStatus)) {
                blockVo.setIsCancel(BizOrderIsCancelEnum.CANCEL.getValue());
            } else {
                blockVo.setIsCancel(BizOrderIsCancelEnum.NORMAL.getValue());
            }
        }
    }

    public BaseResult<Object> updateSendStatus(FmsInvoiceNotificationSendVo sendVo) {
        FmsInvoiceNotification invoiceNotification = baseMapper.selectById(sendVo.getInvoiceId());
        if (Objects.isNull(invoiceNotification)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }

        invoiceNotification.setSendStatus(SEND_STATUS_SENT);
        invoiceNotification.setSendDate(sendVo.getSendDate() == null ? new Date() : sendVo.getSendDate());
        Set<String> oldEmailSet = new HashSet<>();
        String consigneeEmail = invoiceNotification.getConsigneeEmail();
        if (StrUtil.isNotBlank(consigneeEmail)) {
            oldEmailSet.addAll(Arrays.stream(consigneeEmail.split(","))
                    .map(String::trim)
                    .filter(StrUtil::isNotBlank)
                    .collect(Collectors.toSet()));
        }

        List<String> consigneeEmailList = sendVo.getConsigneeEmailList();
        if (CollUtil.isNotEmpty(consigneeEmailList)) {
            // 过滤空、空白邮箱
            List<String> validEmail = consigneeEmailList.stream()
                    .map(String::trim)
                    .filter(StrUtil::isNotBlank)
                    .toList();
            oldEmailSet.addAll(validEmail);
            invoiceNotification.setConsigneeEmail(String.join(",", oldEmailSet));
        }

        int update = baseMapper.updateById(invoiceNotification);
        if (update <= 0) {
            // 乐观锁冲突，数据被其他线程修改
            return BaseResult.ofFail(FmsErrorCode.FMS_NOTIFICATION_DATA_MODIFIED);
        }
        return BaseResult.ofSuccess();
    }
}
