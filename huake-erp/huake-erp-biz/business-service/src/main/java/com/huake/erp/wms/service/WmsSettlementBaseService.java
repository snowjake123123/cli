package com.huake.erp.wms.service;

import com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizOrderLockService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.business.vo.resp.BizSettlementInfosForSaleProfitDTO;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.ReqParamUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.enums.FmsReceiptedInvoiceStatusEnum;
import com.huake.erp.fms.service.FmsApplyBillRelationOrderService;
import com.huake.erp.fms.service.FmsExpenseApplyItemService;
import com.huake.erp.fms.service.FmsExpenseApplyService;
import com.huake.erp.fms.service.FmsPaymentApplyBillService;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.req.FmsExpenseApplyVo;
import com.huake.erp.fms.vo.req.FmsGeneratePaymentApplyBillVo;
import com.huake.erp.fms.vo.req.FmsInputRelOrderPageVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.FmsInputRelOrderPageRespVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyBillBaseVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.enums.SysBuildInBaseDataEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.pm.service.PmOutsourcingOutboundService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.MBaseDataService;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.dao.WmsSettlementBaseMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsExpressTrans;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsReturnOutboundDelivery;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.entity.WmsSettlementRelateOrders;
import com.huake.erp.wms.enums.WmsSettlmentGenerateEnum;
import com.huake.erp.wms.vo.req.WmsSettlementAttachmentReqVo;
import com.huake.erp.wms.vo.req.WmsSettlementListReq;
import com.huake.erp.wms.vo.resp.WmsSettlementDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsSettlementDetailVo;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toSet;

/**
 * 物流结算单-基本信息(WmsSettlementBase) 服务实现类
 *
 * @author wangkai
 * @since 2023-05-25
 */
@Slf4j
@Service("wmsSettlementBaseService")
public class WmsSettlementBaseService extends ServiceImpl<WmsSettlementBaseMapper, WmsSettlementBase> {
    @Resource
    private FmsTaxRefundFilingMaterialTriggerService filingMaterialTriggerService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsSettlementRelateOrdersService wmsSettlementRelateOrdersService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private FmsPaymentApplyBillService paymentApplyBillService;
    @Resource
    private FmsExpenseApplyService expenseApplyService;
    @Resource
    private SysBankAccountService bankAccountService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsEntryBaseService wmsEntryBaseService;
    @Resource
    private WmsSaleReturnEntryService wmsSaleReturnEntryService;
    @Resource
    private WmsOutboundDeliveryBaseService wmsOutboundDeliveryBaseService;
    @Resource
    private WmsOutboundDeliveryProductService wmsOutboundDeliveryProductService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private WmsExpressTransService wmsExpressTransService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private MBaseDataService mBaseDataService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizOrderTransPlanService orderTransPlanService;
    @Resource
    private PmOutsourcingOutboundService pmOutsourcingOutboundService;
    @Resource
    private WmsReturnOutboundDeliveryService returnOutboundDeliveryService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysUserService sysUserService;

    @Resource
    private FmsApplyBillRelationOrderService applyRelationBillService;
    @Resource
    private FmsExpenseApplyItemService expenseApplyItemService;

    /**
     * 列表-分页查询
     *
     * @param req 查询参数
     * @return 查询结果
     */
    public BaseResult<Page<WmsSettlementBase>> page(WmsSettlementListReq req) {
        // 校验排序字段
        ReqParamUtil.formatSort(req, WmsSettlementBase.class);
        setQueryParam(req);
        Locale locale = UserLocaleContextHolder.getLocale();
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);
        if (CollUtil.isNotEmpty(req.getCarriers()) && CollUtil.contains(req.getCarriers(), nullStr)) {
            req.getCarriers().add("");
        }
        if (CollUtil.isNotEmpty(req.getGeneratedOrderStatus()) && req.getGeneratedOrderStatus().contains(WmsSettlmentGenerateEnum.GENERATED_PAYMENT_APPLY.getKey())) {
                req.getGeneratedOrderStatus().add(WmsSettlmentGenerateEnum.GENERATED_EXPENSE_APPLY.getKey());
        }
        Page<WmsSettlementBase> page = this.baseMapper.pageAll(req, new Page<>(req.getPageNum(), req.getPageSize()));
        List<WmsSettlementBase> records = page.getRecords();
        // 处理付款申请单状态和编号等信息
        dealPaymentApplyBill(records);
        // 处理是否工厂直发
        // 获取物流结算单对应销售订单号
        List<Long> settlementIds = records.stream().map(WmsSettlementBase::getSettlementId).toList();
        if (CollUtil.isNotEmpty(settlementIds)) {
            List<WmsSettlementRelateOrders> settlementRelateOrders =
                    wmsSettlementRelateOrdersService.list(new LambdaQueryWrapper<WmsSettlementRelateOrders>()
                            .in(WmsSettlementRelateOrders::getSettlementId, settlementIds)
                            .in(WmsSettlementRelateOrders::getOrderType,
                                    List.of(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
                                            BizSourceBillTypeEnum.EXPORT_ORDER.getValue(),
                                            BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())));
            Map<Long, List<WmsSettlementRelateOrders>> relateOrderMap = settlementRelateOrders.stream()
                    .collect(Collectors.groupingBy(WmsSettlementRelateOrders::getSettlementId));
            records.forEach(i -> {
                if (relateOrderMap.containsKey(i.getSettlementId())) {
                    List<WmsSettlementRelateOrders> relateOrders = relateOrderMap.get(i.getSettlementId());
                    List<String> orderCodes =
                            relateOrders.stream().map(WmsSettlementRelateOrders::getOrderCode).distinct().toList();
                    i.setSaleOrderCodes(orderCodes);
                }
            });
        }
        return BaseResult.ofSuccess(page);
    }


    /**
     * 填充付款申请单状态和编号等信息
     *
     * @param records 物流结算单据
     */
    private void dealPaymentApplyBill(List<WmsSettlementBase> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> settlementIds = records.stream().map(WmsSettlementBase::getSettlementId).toList();
        List<FmsPaymentApplyBillBaseVo> applyBillBaseVos = paymentApplyBillService.getPaymentApplySettlementIds(settlementIds);
        Map<Long, List<FmsPaymentApplyBillBaseVo>> settlementMap = applyBillBaseVos.stream().collect(Collectors.groupingBy(FmsPaymentApplyBillBaseVo::getSettlementId));
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        records.forEach(i -> {
            i.setSourceBillTypeName(i18nConverter.convertConstant(i.getSourceBillType(), locale));
            if (Objects.equals(i.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                i.setCreateName(systemCreator);
            }
            List<FmsPaymentApplyBillBaseVo> paymentApplyBillBaseVos = settlementMap.get(i.getSettlementId());
            if (WmsSettlmentGenerateEnum.GENERATED_PAYMENT_APPLY.getKey().equals(i.getGeneratedOrderStatus()) && CollUtil.isNotEmpty(paymentApplyBillBaseVos)) {
                i.setPaymentApplyOrderId(paymentApplyBillBaseVos.get(0).getBillId());
                i.setPaymentApplyOrderCode(paymentApplyBillBaseVos.get(0).getBillCode());
            }
        });
    }


    /**
     * 查询详情
     *
     * @param id 物流结算单ID
     * @return 详情
     */
    public BaseResult<WmsSettlementDetailRespVo> getDetail(Long id) {
        WmsSettlementBase base = this.baseMapper.selectById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(base)
                || !Objects.equals(base.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.E44414);
        }
        List<WmsSettlementRelateOrders> relateOrders = wmsSettlementRelateOrdersService.listBySettlementId(id);
        if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue())) {
            // 出库
            // 查询出库单
            WmsOutboundDeliveryBase outBase = wmsOutboundDeliveryBaseService.getById(base.getSourceBillId());
            if (Objects.nonNull(outBase)) {
                base.setSourceBizType(outBase.getOrderType());
            }
        } else if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue())) {
            // 出库
            // 查询出库单
            PmOutsourcingOutbound outBase = pmOutsourcingOutboundService.getById(base.getSourceBillId());
            if (Objects.nonNull(outBase)) {
                base.setSourceBizType(outBase.getSaleType());
            }
        } else if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.ENTRY_SHEET.getValue())) {
            // 入库
            // 查询入库单
            WmsEntryBase entryBase = wmsEntryBaseService.getById(base.getSourceBillId());
            if (Objects.nonNull(entryBase)) {
                base.setSourceBizType(entryBase.getSourceBillType());
            }
        } else if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue())) {
            // 入库
            // 查询入库单
            WmsSaleReturnEntry entryBase = wmsSaleReturnEntryService.getById(base.getSourceBillId());
            if (Objects.nonNull(entryBase)) {
                base.setSourceBizType(entryBase.getSourceBillType());
            }
        } else if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.RETURN_OUTBOUND_DELIVERY.getValue())) {
            // 入库
            // 查询入库单
            WmsReturnOutboundDelivery outBase = returnOutboundDeliveryService.getById(base.getSourceBillId());
            if (Objects.nonNull(outBase)) {
                base.setSourceBizType(outBase.getSourceOrderType());
            }
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        base.setSourceBillTypeName(i18nConverter.convertConstant(base.getSourceBillType(), locale));
        if (Objects.equals(base.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            base.setCreateName(systemCreator);
        }
        if (Objects.nonNull(base.getFollowerId())) {
            SysUser user = sysUserService.getById(base.getFollowerId());
            base.setFollowerName(Objects.nonNull(user) ? user.getRealName() : org.apache.commons.lang3.StringUtils.EMPTY);
        }
        WmsSettlementDetailRespVo resp = new WmsSettlementDetailRespVo();
        resp.setBase(base);
        resp.setRelateOrders(relateOrders);
        List<BizFileResp> fullFileByObjId = fileRelatedSearchService.queryFileRespByObj(Lists.newArrayList(id), FileObjTypeEnum.WMS_SETTLEMENT_ORDER.getObjType());
        resp.setFileReq(fullFileByObjId);
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 保存
     *
     * @param detailVo 保存参数
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsSettlementBase.class, ids = "#detailVo.base.settlementId", statusColumn = "bill_status")
    public BaseResult<WmsSettlementBase> save(WmsSettlementDetailVo detailVo, Boolean isSubmit) {
        WmsSettlementBase upsertBase = detailVo.getBase();

        if (Objects.nonNull(upsertBase.getFollowerId())) {
            SysUser user = sysUserService.getById(upsertBase.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        if (Objects.isNull(detailVo) || Objects.isNull(upsertBase)) {
            throw new ServiceException(WmsErrorCode.E44408);
        }
        if (isSubmit && StrUtil.isEmpty(upsertBase.getTrackingNumber())) {
            throw new ServiceException(WmsErrorCode.E44409);
        }
        if (isSubmit && StrUtil.isEmpty(upsertBase.getCurrencyName())) {
            throw new ServiceException(WmsErrorCode.E44489);
        }
        boolean isInsert = false;
        WmsSettlementBase base;
        if (Objects.nonNull(upsertBase.getSettlementId())) {
            base = saveUpdate(detailVo);
            //先删除后新增
        } else {
            //新增的
            isInsert = true;
            base = saveInsert(detailVo);
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        base.setUpdateBy(user.getUserId());
        base.setUpdateName(user.getRealName());
        base.setUpdateTime(new Date());
        base.setCostAmount(base.getTotalSettlementAmount());
        if (base.getCurrencyName() != null && base.getCostAmount() != null) {
            base.setBcCostAmount(CurrencyRateConvertUtil.convert(base.getCurrencyName(), base.getCostAmount()));
        }
        // 如果是提交 修改状态为 已完成
        if (Boolean.TRUE.equals(isSubmit)) {
            base.setBillStatus(BizOrderStatusEnum.COMPLETED.getValue());
            base.setSubmitDate(new Date());
        }
        this.saveOrUpdate(base);
        if (!isInsert) {
            updateNullableFields(upsertBase);
        }
        wmsSettlementRelateOrdersService.save(base, detailVo.getRelateOrders());
        if (base.getSourceBillId() != null) {
            if (isInsert) {
                // 订单溯源
                orderTraceService.insert(BizSourceBillTypeEnum.WMS_SETTLEMENT,
                        base.getSettlementId(), base.getBillCode(), base.getSourceBillId());
                //增加备注传递信息保存
                wmsOrderRemarkService.orderSaveAddRemark(base.getSettlementId(), base.getBillCode(), detailVo.getWmsOrderRemark());
            } else {
                orderTraceService.delete(base.getSettlementId());
                orderTraceService.insert(BizSourceBillTypeEnum.WMS_SETTLEMENT,
                        base.getSettlementId(), base.getBillCode(), base.getSourceBillId());
                //关联单据修改后，备注信息的重新绑定
                wmsOrderRemarkService.updateRemarkAfterOrderUpdateRelationOrders(base.getSettlementId(), base.getBillCode(), BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
            }
        }
        // 附件处理
        sysFileService.updateFileRelated(detailVo.getFileReq(), upsertBase.getSettlementId());
        filingMaterialTriggerService.syncDocuments(FilingMaterialTypeEnum.WAYBILL,
                List.of(base.getSettlementId()), base.getOrgId());

        Integer sourceBillType = base.getSourceBillType();
        if (isSubmit && Objects.equals(sourceBillType, BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue())) {
            // 消息推送
            messagePush(base, user);
            // 更新出库单运输方案物流单号
            if (Objects.nonNull(base.getPlanId())) {
                updateTracknumber(base);
            }
        }
        return BaseResult.ofSuccess(base);
    }

    /**
     * 更新允许被清空的字段。
     *
     * <p>前端清空是否开票后会传空字符串，反序列化到 Boolean 字段时值为 null。
     * 使用更新实体保存时，部分 MyBatis-Plus 版本会忽略 null，因此需要显式更新为 NULL。</p>
     *
     * @param upsertBase 保存入参
     */
    private void updateNullableFields(WmsSettlementBase upsertBase) {
        if (Objects.isNull(upsertBase.getIsInvoice())) {
            this.update(new LambdaUpdateWrapper<WmsSettlementBase>()
                    .eq(WmsSettlementBase::getSettlementId, upsertBase.getSettlementId())
                    .set(WmsSettlementBase::getIsInvoice, null));
        }
    }

    private void messagePush(WmsSettlementBase base, SecurityUserInfo user) {
        String trackingNumber = base.getTrackingNumber();
        if (CharSequenceUtil.isNotBlank(trackingNumber)) {
            // 查询销售出库单
            WmsOutboundDeliveryBase outboundDeliveryBase = wmsOutboundDeliveryBaseService.getById(base.getSourceBillId());
            // 查询销售出库单所有运输方案
            BizOrderTransPlanCard outboundTransPlanCard = wmsOutboundDeliveryBaseService.getTransPlan(outboundDeliveryBase);
            if (Objects.nonNull(outboundTransPlanCard) && CollUtil.isNotEmpty(outboundTransPlanCard.getTransPlans())) {
                Map<Long, Map<Long, String>> outBoundSaleInfos = wmsOutboundDeliveryProductService.getOutBoundSaleInfos(base.getSourceBillId());
                List<BizOrderTransPlan> transPlans = outboundTransPlanCard.getTransPlans();
                Long planId = base.getPlanId();
                // 对比当前物流结算单中的运输单号，如果和出库单运输方案物流单号不一致（多个运输方案都对比，任意一个不匹配，则重新发送），则发送消息给出库单的负责人
                // 找到本单据对应的运输方案计划
                BizOrderTransPlan currentPlan = transPlans.stream()
                        .filter(Objects::nonNull)
                        .filter(plan -> ObjectUtil.equals(planId, plan.getId()))
                        .findFirst()
                        .orElse(null);

                if (currentPlan == null) {
                    // 和产品沟通，如果单据为新增，且为匹配到对应的运输方案，则发送给对应的物流结算单的销售订单制单人
                    if (base.getApplySource() == NumberConstants.ONE) {
                        // 消息推送
                        Integer sourceType = outboundDeliveryBase.getOrderType();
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
                            Object[] contentParams = {CharSequenceUtil.join(StrPool.COMMA, saleCodeList), base.getCarrierName(), trackingNumber};
                            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(saleCreatedUserId), user.getTenantId(), user.getOrgId());
                            pushParam.setBodyParam(new MessageBodyParam(contentParams));
                            pushParam.setMessageJumpParamVos(messageJumpParamVos);
                            MessagePushUtil.asyncPushMessage(MessageKeyEnum.TRANSPORT_TRACKING_NUMBER_MSG, pushParam);
                        }
                    }
                    return;
                }
                // 运单号不一致则发消息
                boolean needSendMessage = !Objects.equals(currentPlan.getTrackingNumber(), trackingNumber);

                if (needSendMessage) {
                    // 消息推送z
                    Integer sourceType = outboundDeliveryBase.getOrderType();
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
                        Object[] contentParams = {CharSequenceUtil.join(StrPool.COMMA, saleCodeList), base.getCarrierName(), trackingNumber};
                        MessagePushParam pushParam = new MessagePushParam(Collections.singleton(saleCreatedUserId), user.getTenantId(), user.getOrgId());
                        pushParam.setBodyParam(new MessageBodyParam(contentParams));
                        pushParam.setMessageJumpParamVos(messageJumpParamVos);
                        MessagePushUtil.asyncPushMessage(MessageKeyEnum.TRANSPORT_TRACKING_NUMBER_MSG, pushParam);
                    }
                }
            }
        }
    }

    private void updateTracknumber(WmsSettlementBase base) {
        // 更新出库单运输方案物流单号
        if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue())) {
            WmsOutboundDeliveryBase outboundDeliveryBase = wmsOutboundDeliveryBaseService.getById(base.getSourceBillId());
            if (Objects.nonNull(outboundDeliveryBase)) {
                BizOrderTransPlanCard transPlanCard = wmsOutboundDeliveryBaseService.getTransPlan(outboundDeliveryBase);
                if (Objects.nonNull(transPlanCard)) {
                    transPlanCard.getTransPlans().forEach(t -> {
                        if (Objects.equals(t.getId(), base.getPlanId())) {
                            t.setTrackingNumber(base.getTrackingNumber());
                        }
                    });
                    orderTransPlanService.transPlanManage(transPlanCard);
                }
            }
        }
    }

    /**
     * 保存更新
     *
     * @param detailVo 参数
     * @return 基本信息
     */
    @CancelOrderOperateCheck(objClass = WmsSettlementBase.class, ids = "#detailVo.base.settlementId", statusColumn = "bill_status")
    private WmsSettlementBase saveUpdate(WmsSettlementDetailVo detailVo) {
        WmsSettlementBase base = this.getById(detailVo.getBase().getSettlementId());
        // 校验订单锁状态，仅当当前单据有锁且锁是自己所有，则不进if，正常保存；
        BizOrderLockService.verifyLock(base.getSettlementId(), base.getCreateBy(), BizSourceBillTypeEnum.WMS_SETTLEMENT);
        // 将保存入参的值复制到查询出的对象中，且过滤不需要复制的字段，防止前端修改
        // setIgnoreNullValue(false)：允许将入参中的 null 值复制到目标对象，避免删除字段值后保存不生效
        BeanUtil.copyProperties(detailVo.getBase(),
                base,
                CopyOptions.create().setIgnoreNullValue(false)
                        .setIgnoreProperties(ColumnUtil.getFieldNames(WmsSettlementBase::getSettlementId,
                                WmsSettlementBase::getBillCode, WmsSettlementBase::getBillDate,
                                WmsSettlementBase::getBillStatus, WmsSettlementBase::getDeleteFlag,
                                WmsSettlementBase::getCreateTime, WmsSettlementBase::getInvoicingStatus,
                                WmsSettlementBase::getPaymentStatus, WmsSettlementBase::getOrgId)
                                .toArray(new String[0])));
        if (Objects.equals(base.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
            base.setCreateBy(user.getUserId());
            base.setCreateName(user.getRealName());
        } else {
            base.setCreateBy(null);
            base.setCreateName(null);
        }
        return base;
    }


    /**
     * 保存新增
     *
     * @param detailVo 参数
     * @return 基本信息
     */
    private WmsSettlementBase saveInsert(WmsSettlementDetailVo detailVo) {
        WmsSettlementBase base = detailVo.getBase();
        Long sourceBillId = base.getSourceBillId();
        // 查询源单是否存在
        long sourceCount = 0L;
        if (BizSourceBillTypeEnum.ENTRY_SHEET.getValue().equals(base.getSourceBillType())) {
            sourceCount = wmsEntryBaseService.count(new LambdaQueryWrapper<WmsEntryBase>().eq(WmsEntryBase::getEntryId, sourceBillId));
        } else if (BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue().equals(base.getSourceBillType())) {
            sourceCount = wmsOutboundDeliveryBaseService.count(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                    .eq(WmsOutboundDeliveryBase::getBillId, sourceBillId));
        } else if (BizSourceBillTypeEnum.EXPRESS_SHIPPING.getValue().equals(base.getSourceBillType())) {
            sourceCount = wmsExpressTransService.count(new LambdaQueryWrapper<WmsExpressTrans>().eq(WmsExpressTrans::getTransId, sourceBillId));
        } else if (BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue().equals(base.getSourceBillType())) {
            sourceCount = pmOutsourcingOutboundService.count(new LambdaQueryWrapper<PmOutsourcingOutbound>().eq(PmOutsourcingOutbound::getOutboundId, sourceBillId));
        } else if (BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue().equals(base.getSourceBillType())) {
            sourceCount = wmsSaleReturnEntryService.count(new LambdaQueryWrapper<WmsSaleReturnEntry>()
                    .eq(WmsSaleReturnEntry::getEntryId, sourceBillId));
        } else if (BizSourceBillTypeEnum.RETURN_OUTBOUND_DELIVERY.getValue().equals(base.getSourceBillType())) {
            sourceCount = returnOutboundDeliveryService.count(new LambdaQueryWrapper<WmsReturnOutboundDelivery>().eq(WmsReturnOutboundDelivery::getBillId, sourceBillId));
        }
        base.setGeneratedOrderStatus(WmsSettlmentGenerateEnum.NOT_GENERATE.getKey());
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        base.setSettlementId(IdWorker.getId());
        base.setBillCode(getCode(base.getSettlementId(), base.getBillCode(), user.getOrgId(), user.getTenantId()));
        base.setBillDate(new Date());
        base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        base.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        base.setCreateBy(user.getUserId());
        base.setCreateName(user.getRealName());
        base.setCreateTime(new Date());
        base.setInvoicingStatus(FmsReceiptedInvoiceStatusEnum.NOT_RECEIPTED_INVOICE.getStatus());
        base.setOrgId(user.getOrgId());
        base.setCostAmount(BigDecimal.ZERO);
        base.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());
        return base;
    }

    /**
     * 生成物流结算单 - 供出库单/快递运输单 调用
     *
     * @param detailVo 生成参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void insert(List<WmsSettlementDetailVo> detailVo) {
        log.info("[生成物流结算单 param = {}]", JSONObject.toJSONString(detailVo));
        if (CollUtil.isEmpty(detailVo)) {
            return;
        }
        List<WmsSettlementBase> baseList = new ArrayList<>();
        Map<WmsSettlementBase, List<WmsSettlementRelateOrders>> relateOrdersMap = new HashMap<>();
        detailVo.forEach(d -> {
            WmsSettlementBase base = getInsertBase(d.getBase(), d.getRelateOrders());
            relateOrdersMap.put(base, d.getRelateOrders());
            if (StringUtils.isNotBlank(base.getCurrencyName()) && Objects.nonNull(base.getCostAmount())) {
                base.setBcCostAmount(CurrencyRateConvertUtil.convert(base.getCurrencyName(), base.getCostAmount()));
            }
            baseList.add(base);
        });
        if (CollUtil.isEmpty(baseList)) {
            log.info("[生成物流结算单] - baseList is empty.");
            return;
        }
        // 保存物流结算单
        this.saveBatch(baseList);
        List<WmsSettlementRelateOrders> relateOrders = new ArrayList<>();
        for (Map.Entry<WmsSettlementBase, List<WmsSettlementRelateOrders>> entry : relateOrdersMap.entrySet()) {
            WmsSettlementBase baseForRelateOrders = baseList.stream()
                    .filter(b -> CharSequenceUtil.equals(b.getBillCode(), entry.getKey().getBillCode()))
                    .findFirst().orElse(null);
            if (baseForRelateOrders == null) {
                continue;
            }
            entry.getValue().forEach(r -> {
                r.setSettlementId(baseForRelateOrders.getSettlementId());
                r.setCurrency(baseForRelateOrders.getCurrencyName());
            });
            relateOrders.addAll(entry.getValue());
        }
        if (CollUtil.isNotEmpty(relateOrders)) {
            // 保存关联订单
            wmsSettlementRelateOrdersService.insertRelateOrders(relateOrders);
        } else {
            log.info("[生成物流结算单] - 关联订单 is empty.");
        }

        // 订单溯源
        List<WmsOrderTrace> traceList = new ArrayList<>();
        baseList.forEach(b -> {
            WmsOrderTrace trace = new WmsOrderTrace();
            trace.setOrderType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
            trace.setOrderId(b.getSettlementId());
            trace.setOrderCode(b.getBillCode());
            trace.setPreOrderId(b.getSourceBillId());
            traceList.add(trace);
        });

        //增加备注传递信息保存
        orderTraceService.insertBatch(traceList);
        List<WmsOrderRemark> remarks = new ArrayList<>();
        baseList.forEach(b -> wmsOrderRemarkService.orderSaveAddRemark(b.getSettlementId(), b.getBillCode(), remarks));
    }

    /**
     * 新增物流结算单
     *
     * @param base         基本信息
     * @param relateOrders 关联订单
     * @return 物流结算单
     */
    public WmsSettlementBase getInsertBase(WmsSettlementBase base,
                                           List<WmsSettlementRelateOrders> relateOrders) {

        base.setSettlementId(IdWorker.getId());
        base.setBillDate(new Date());
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CharSequenceUtil.isEmpty(base.getBillCode())) {
            // 单据编号
            base.setBillCode(getCode(base.getSettlementId(), base.getBillCode(), user.getOrgId(), user.getTenantId()));
        }
        base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        base.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        if (Objects.equals(base.getApplySource(), BizSourceBillTypeEnum.ENTRY_SHEET.getValue())) {
            // 入库单的手动生成/新增，制单人为当前登录人
            base.setCreateBy(user.getUserId());
            base.setCreateName(user.getRealName());
        } else {
            // 出库单/快递运输单的自动生成，制单人为系统制单
            base.setCreateBy(CommonConstants.SYSTEM_BY);
            base.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale));
        }
        base.setCreateTime(new Date());
        // 源单类型名称
        base.setSourceBillTypeName(i18nConverter.convertConstant(base.getSourceBillType(), locale));
        // 费用金额=关联订单的所有金额总和
        base.setCostAmount(BigDecimal.ZERO);
        base.setIsInvoice(false);
        base.setInvoicingStatus(FmsReceiptedInvoiceStatusEnum.NOT_RECEIPTED_INVOICE.getStatus());
        base.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());
        base.setOrgId(user.getOrgId());
        base.setUpdateBy(user.getUserId());
        base.setUpdateName(user.getRealName());
        base.setUpdateTime(new Date());
        base.setGeneratedOrderStatus(WmsSettlmentGenerateEnum.NOT_GENERATE.getKey());
        return base;
    }

    /**
     * 统计关联订单的金额
     * mapper:
     * 金额：WmsSettlementRelateOrders::getAmount
     * 结算金额: WmsSettlementRelateOrders::getSettlementAmount
     * 费用分摊额: WmsSettlementRelateOrders::getApportionedAmount
     *
     * @param relateOrders 关联订单数据
     * @param mapper       需统计字段的映射
     * @return 统计金额
     */
    private BigDecimal getTotalAmount(List<WmsSettlementRelateOrders> relateOrders,
                                      SFunction<WmsSettlementRelateOrders, BigDecimal> mapper,
                                      BigDecimal defaultValue) {
        if (CollUtil.isEmpty(relateOrders)) {
            return defaultValue;
        }
        return relateOrders.stream()
                .map(mapper)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * 删除-可删除入库单生成的结算单
     *
     * @param idList 结算单ID
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsSettlementBase.class, ids = "#idList", statusColumn = "bill_status")
    public BaseResult<Object> delete(List<Long> idList) {
        List<WmsSettlementBase> baseList = this.baseMapper.selectByIds(idList);
        if (baseList.stream().anyMatch(b -> Objects.equals(b.getBillStatus(), BizOrderStatusEnum.CANCELLED.getValue()))) {
            throw new ServiceException(WmsErrorCode.E44411);
        }
        if (baseList.stream().anyMatch(b -> Objects.equals(b.getApplySource(), NumberConstants.TWO) &&
                (Objects.equals(b.getSourceBillType(), BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue())
                        || Objects.equals(b.getSourceBillType(), BizSourceBillTypeEnum.EXPRESS_SHIPPING.getValue())))) {
            throw new ServiceException(WmsErrorCode.E44412);
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        for (Long id : idList) {
            WmsSettlementBase wmsSettlementBase = this.baseMapper.selectById(id);
            if (wmsSettlementBase.getCreateBy().equals(CommonConstants.SYSTEM_BY)) {
                continue;
            }
            List<Long> userSuperiorIds = sysUserQueryService.selectUserAllSuperiorIds(wmsSettlementBase.getCreateBy(), wmsSettlementBase.getOrgId());
            if (!(user.getUserId().equals(wmsSettlementBase.getCreateBy()) || userSuperiorIds.contains(user.getUserId()))) {
                throw new ServiceException(WmsErrorCode.E44413);
            }
        }
        wmsSettlementRelateOrdersService.deleteBySettlementId(idList);
        // 删除物流结算单
        QuickSqlUtil.deleteBatch(ColumnUtil.getFieldNameToUnderlineCase(WmsSettlementBase::getBillCode),
                ColumnUtil.getFieldNameToUnderlineCase(WmsSettlementBase::getSettlementId), idList, user.getUserId(), baseMapper);
        //删除溯源记录
        orderTraceService.delete(idList);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(idList, BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
        filingMaterialTriggerService.syncDocuments(FilingMaterialTypeEnum.WAYBILL, idList, user.getOrgId());
        return BaseResult.ofSuccess();
    }


    /**
     * 校验是否可以生成费用报销单
     *
     * @param idList 物流结算单ID集合
     * @return 结果
     */
    public List<WmsSettlementBase> validSettlementToExpenseApply(List<Long> idList) {
        // 校验费用名称、金额、结算金额
        validRelateOrders(idList, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER);
        return validSettlementsExpenseApply(idList);
    }


    /**
     * 物流结算单生成付款申请单
     *
     * @param idList 物流结算单ID集合
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> settlementToPaymentApplyOrder(List<Long> idList) {
        // 校验费用名称、金额、结算金额
        validRelateOrders(idList, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL);
        List<WmsSettlementBase> baseList = validSettlementsPaymentApply(idList);
        // 生成付款申请单
        // 获取承运商银行信息
        List<Long> carrierIds = baseList.stream().map(WmsSettlementBase::getCarrierId).distinct()
                .toList();
        List<SysBankAccount> bankAccountList = bankAccountService.list(new LambdaQueryWrapper<SysBankAccount>()
                .eq(SysBankAccount::getAccountStatus, EnableDisableEnum.ENABLE.getValue())
                .eq(SysBankAccount::getIsDefault, DefaultStatusEnum.THE_DEFAULT.getKey())
                .in(SysBankAccount::getModuleId, carrierIds));
        // 对银行信息按照承运商分组
        Map<Long, SysBankAccount> bankAccountMap = bankAccountList.stream()
                .collect(Collectors.toMap(SysBankAccount::getModuleId, v -> v));
        // 对物流结算单按照'承运商+币别'进行分组
        Map<String, List<WmsSettlementBase>> baseMap = baseList.stream().collect(Collectors.groupingBy(b ->
                CollUtil.toList(b.getCarrierId(), b.getCurrencyName())
                        .stream()
                        .map(String::valueOf)
                        .collect(Collectors.joining("_"))
        ));
        SecurityUserInfo user = SecurityUtil.getUser();
        List<FmsGeneratePaymentApplyBillVo> paymentApplyBillVoList = new ArrayList<>();
        for (List<WmsSettlementBase> baseGroup : baseMap.values()) {
            if (baseGroup.stream().anyMatch(w -> w.getCostAmount().compareTo(BigDecimal.ZERO) > 0)) {
                WmsSettlementBase settlementBase = baseGroup.get(0);
                // 承运商
                Long carrierId = settlementBase.getCarrierId();
                // 承运商的银行信息
                SysBankAccount bankAccount = bankAccountMap.get(carrierId);
                FmsGeneratePaymentApplyBillVo paymentApplyBillVo = new FmsGeneratePaymentApplyBillVo();
                if (!Objects.isNull(bankAccount)) {
                    paymentApplyBillVo.setAccountId(bankAccount.getAccountId());
                    paymentApplyBillVo.setAccountName(bankAccount.getAccountName());
                    paymentApplyBillVo.setBankAccount(bankAccount.getBankAccount());
                    paymentApplyBillVo.setBankOfDeposit(bankAccount.getBankOfDeposit());
                } else {
                    //如果承运商没有默认的银行信息，则不关联银行信息，传递为-1是为了隐藏下游付款申请单savePaymentInfo字段，不在页面显示  2025-2-10
                    paymentApplyBillVo.setAccountId(-1L);
                }
                paymentApplyBillVo.setBillId(IdWorker.getId());
                paymentApplyBillVo.setSourceBillType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
                paymentApplyBillVo.setCurrencyId(settlementBase.getCurrencyId());
                paymentApplyBillVo.setCurrencyName(settlementBase.getCurrencyName());
                // 关联订单
                List<FmsApplyBillRelationOrder> billList = new ArrayList<>();
                BigDecimal totalAmount = BigDecimal.ZERO;
                for (WmsSettlementBase b : baseGroup) {
                    if (b.getCostAmount().compareTo(BigDecimal.ZERO) <= 0) {
                        continue;
                    }
                    FmsApplyBillRelationOrder rb = new FmsApplyBillRelationOrder();
                    rb.setId(IdWorker.getId());
                    rb.setBillId(paymentApplyBillVo.getBillId());
                    rb.setBillType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
                    rb.setRelationId(b.getSettlementId());
                    rb.setRelationCode(b.getBillCode());
                    rb.setRelationBillType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
                    rb.setRelationBy(b.getCreateName());
                    rb.setRelationById(b.getCreateBy());
                    rb.setRelationAmount(b.getCostAmount());
                    rb.setApplyAmount(rb.getRelationAmount());
                    if (Objects.nonNull(rb.getApplyAmount())) {
                        totalAmount = totalAmount.add(rb.getApplyAmount());
                    }
                    rb.setOrgId(user.getOrgId());
                    billList.add(rb);
                }
                paymentApplyBillVo.setTotalAmount(settingAmountFormat(totalAmount));
                paymentApplyBillVo.setRelationBillList(billList);
                // 期望付款日期
                Date paymentDate = null;
                Optional<WmsSettlementBase> first = baseGroup.stream().filter(v -> v.getPaymentDate() != null).min(Comparator.comparing(WmsSettlementBase::getPaymentDate));
                if (first.isPresent()) {
                    paymentDate = first.get().getPaymentDate();
                }
                paymentApplyBillVo.setExpectDate(paymentDate);
                paymentApplyBillVoList.add(paymentApplyBillVo);
            }
        }
        // 更新物流结算单付款申请单状态
        updatePaymentApply2Generated(baseList, WmsSettlmentGenerateEnum.GENERATED_PAYMENT_APPLY);
        // 生成付款申请单 ps:结算金额总额为0的不生成付款申请单
        return paymentApplyBillService.settlementGenerate(paymentApplyBillVoList.stream().filter(v -> v.getTotalAmount().compareTo(BigDecimal.ZERO) > 0).toList());
    }

    /**
     * 生成费用报销单
     *
     * @param idList 物流结算单ID集合
     * @return 结果
     */
    @Deprecated
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> generateExpenseApplyOrder(List<Long> idList) {
        // 校验费用名称、金额、结算金额
        validRelateOrders(idList, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER);
        // 物流结算单信息
        List<WmsSettlementBase> settlementBases = validSettlementsExpenseApply(idList);
        SecurityUserInfo user = SecurityUtil.getUser();
        Long deptId = null;
        String deptName = null;
        if (CollUtil.isNotEmpty(user.getDeptList())) {
            deptId = user.getDeptList().get(0).getDeptId();
            deptName = user.getDeptList().get(0).getDeptName();
        }
        //   一个物流结算单生成一个费用报销单
        List<FmsExpenseApplyVo> expenseApplyVos = Lists.newArrayList();
        for (WmsSettlementBase settlementBase : settlementBases) {
            // 结算金额总额为0的不生成付款申请单
            if (settlementBase.getCostAmount().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            List<FmsExpenseApplyItem> expenseApplyItems = Lists.newArrayList();
            FmsExpenseApplyVo applyVo = new FmsExpenseApplyVo();
            applyVo.setSourceBillType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
            applyVo.setSourceBillId(settlementBase.getSettlementId());
            applyVo.setSourceBillCode(settlementBase.getBillCode());
            applyVo.setSourceBillCreatorId(settlementBase.getCreateBy());
            applyVo.setSourceBillCreatorName(settlementBase.getCreateName());
            applyVo.setCurrencyId(settlementBase.getCurrencyId());
            applyVo.setCurrencyName(settlementBase.getCurrencyName());
            applyVo.setBankAccountName(settlementBase.getCreateName());
            applyVo.setApplyAmount(settlementBase.getCostAmount());

            applyVo.setDeptId(deptId);
            applyVo.setDeptName(deptName);

            FmsExpenseApplyItem item = new FmsExpenseApplyItem();
            item.setCostAmount(settlementBase.getCostAmount());
            item.setCostId(SysBuildInBaseDataEnum.WMS_SETTLEMENT_COST.getKey());
            item.setCostName(SysBuildInBaseDataEnum.WMS_SETTLEMENT_COST.getValue());
            expenseApplyItems.add(item);

            applyVo.setExpenseApplyItems(expenseApplyItems);
            expenseApplyVos.add(applyVo);
        }

        // 生成费用报销单，过滤结算金额总额为0
        expenseApplyService.generateExpenseApply(expenseApplyVos);
        // 更新物流结算单付款申请单状态
        updatePaymentApply2Generated(settlementBases, WmsSettlmentGenerateEnum.GENERATED_EXPENSE_APPLY);
        return BaseResult.ofSuccess();
    }

    private List<WmsSettlementBase> validSettlementsPaymentApply(List<Long> idList) {
        List<WmsSettlementBase> settlementBases = this.baseMapper.selectByIds(idList);
        if (CollUtil.isEmpty(settlementBases)) {
            throw new ServiceException(WmsErrorCode.E44414);
        }
        List<WmsSettlementBase> finishedList =
                settlementBases.stream().filter(v -> BizOrderStatusEnum.UN_COMPLETED.getValue().equals(v.getBillStatus()))
                        .toList();
        if (CollUtil.isNotEmpty(finishedList)) {
            throw new ServiceException(WmsErrorCode.E44415);
        }
        settlementBases.forEach(v -> {
            if (v.getGeneratedOrderStatus() == null) {
                v.setGeneratedOrderStatus(WmsSettlmentGenerateEnum.NOT_GENERATE.getKey());
            }
        });
        // 已生成下游单据的结算单不能再次生成
        List<WmsSettlementBase> generatedList = settlementBases.stream().filter(v -> !WmsSettlmentGenerateEnum.NOT_GENERATE.getKey().equals(v.getGeneratedOrderStatus())).toList();
        if (CollUtil.isNotEmpty(generatedList)) {
            throw new ServiceException(WmsErrorCode.E44416);
        }
        return settlementBases;
    }


    /**
     * 校验所选物流结算单是否可以生成费用报销单
     *
     * @param idList 物流结算单id
     * @return
     */
    public List<WmsSettlementBase> validSettlementsExpenseApply(List<Long> idList) {
        List<WmsSettlementBase> settlementBases = this.baseMapper.selectByIds(idList);
        if (CollUtil.isEmpty(settlementBases)) {
            throw new ServiceException(WmsErrorCode.E44414);
        }
        List<WmsSettlementBase> finishedList =
                settlementBases.stream().filter(v -> BizOrderStatusEnum.UN_COMPLETED.getValue().equals(v.getBillStatus()))
                        .toList();
        if (CollUtil.isNotEmpty(finishedList)) {
            throw new ServiceException(WmsErrorCode.E44417);
        }
        settlementBases.forEach(v -> {
            if (v.getGeneratedOrderStatus() == null) {
                v.setGeneratedOrderStatus(WmsSettlmentGenerateEnum.NOT_GENERATE.getKey());
            }
        });
        // 已生成下游单据的结算单不能再次生成
        List<WmsSettlementBase> generatedList = settlementBases.stream().filter(v -> !WmsSettlmentGenerateEnum.NOT_GENERATE.getKey().equals(v.getGeneratedOrderStatus())).toList();
        if (CollUtil.isNotEmpty(generatedList)) {
            throw new ServiceException(WmsErrorCode.E44418);
        }
        // 生成费用报销单时要判断结算单源单制单人是不是同一个人
        if (settlementBases.stream().map(WmsSettlementBase::getCreateBy).distinct().count() > 1) {
            throw new ServiceException(WmsErrorCode.E44419);
        }
        // 生成费用报销单时要判断结算单是不是同一种币别
        if (settlementBases.stream().map(WmsSettlementBase::getCurrencyName).distinct().count() > 1) {
            throw new ServiceException(WmsErrorCode.E44420);
        }
        return settlementBases;
    }


    /**
     * 更新物流结算单付款申请单状态
     *
     * @param baseList 物流结算单集合
     */
    public void updatePaymentApply2Generated(List<WmsSettlementBase> baseList, WmsSettlmentGenerateEnum generateEnum) {
        if (CollUtil.isEmpty(baseList)) {
            return;
        }
        baseList.forEach(b -> b.setGeneratedOrderStatus(generateEnum.getKey()));
        this.updateBatchById(baseList);
    }

    /**
     * 更新物流结算单付款申请单状态
     *
     * @param idList 物流结算单集合
     */
    public void updatePaymentApplyOrder2UnGenerated(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return;
        }
        List<WmsSettlementBase> baseList = this.baseMapper.selectByIds(idList);
        if (CollUtil.isEmpty(baseList)) {
            return;
        }
        baseList.forEach(b -> b.setGeneratedOrderStatus(WmsSettlmentGenerateEnum.NOT_GENERATE.getKey()));
        this.updateBatchById(baseList);
    }

    /**
     * 校验费用名称、金额、结算金额
     *
     * @param idList 物流结算单ID集合
     */
    public void validRelateOrders(List<Long> idList, BizSourceBillTypeEnum billTypeEnum) {
        List<WmsSettlementRelateOrders> relateOrdersList = wmsSettlementRelateOrdersService.listBySettlementIds(idList);
        if (CollUtil.isEmpty(relateOrdersList)) {
            throw new ServiceException(WmsErrorCode.E44421);
        }
        // 校验费用名称、金额、结算金额
        WmsSettlementRelateOrders errRelateOrders = null;
        if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.equals(billTypeEnum)) {
            BigDecimal settlementAmount = relateOrdersList.stream()
                    .map(WmsSettlementRelateOrders::getSettlementAmount)
                    .reduce(BigDecimal.ZERO, (sum, amount) -> sum.add(amount == null ? BigDecimal.ZERO : amount));
            if (NumberUtil.isLessOrEqual(settlementAmount, BigDecimal.ZERO)) {
                throw new ServiceException(WmsErrorCode.E44422);
            }
            errRelateOrders = relateOrdersList.stream().filter(r ->
                    Objects.isNull(r.getCostTypeId())
            ).findFirst().orElse(null);
        } else if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.equals(billTypeEnum)) {
            // 付款申请单 无需校验金额和结算金额
            errRelateOrders = relateOrdersList.stream().filter(r ->
                    Objects.isNull(r.getCostTypeId())
            ).findFirst().orElse(null);
        }
        if (Objects.isNull(errRelateOrders)) {
            return;
        }
        WmsSettlementBase base = this.baseMapper.selectById(errRelateOrders.getSettlementId());
        throw new ServiceException(WmsErrorCode.E44423,
                base.getBillCode());
    }

    public DownListVo getBpIdByOrderId(Long moduleId) {
        return getBaseMapper().getBpIdByOrderId(moduleId);
    }

    public List<Long> listCarrierIdsBySettlementIds(List<Long> relationIds) {
        return baseMapper.listCarrierIdsBySettlementIds(relationIds);
    }


    /**
     * 获取物流结算单的关联订单转费用明细
     *
     * @param settlementIds 物流结算单ID集合
     * @return #{@link FmsExpenseApplyItem}
     */
    public BaseResult<List<FmsExpenseApplyItem>> relateOrder2ExpenseItem(List<Long> settlementIds) {
        List<WmsSettlementBase> settlementBases = this.baseMapper.selectByIds(settlementIds);
        if (CollUtil.isEmpty(settlementBases)) {
            throw new ServiceException(WmsErrorCode.E44414);
        }
        List<WmsSettlementRelateOrders> relateOrdersList = wmsSettlementRelateOrdersService.listBySettlementIds(settlementIds);
        if (CollUtil.isEmpty(relateOrdersList)) {
            throw new ServiceException(WmsErrorCode.E44421);
        }
        Map<Long, WmsSettlementBase> settlementBaseMap = settlementBases.stream().collect(Collectors.toMap(WmsSettlementBase::getSettlementId, Function.identity()));
        List<FmsExpenseApplyItem> itemList = new ArrayList<>();
        for (WmsSettlementRelateOrders relateOrders : relateOrdersList) {
            FmsExpenseApplyItem item = new FmsExpenseApplyItem();
            Long settlementId = relateOrders.getSettlementId();
            WmsSettlementBase settlementBase = settlementBaseMap.get(settlementId);
            if (Objects.nonNull(settlementBase)) {
                item.setSourceBillType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
                item.setSourceBillId(settlementId);
                item.setSourceBillCode(settlementBase.getBillCode());
            }
            item.setCostId(relateOrders.getCostTypeId());
            item.setCostName(relateOrders.getCostTypeName());
            item.setCostUseTo("物流结算费用");
            item.setCostAmount(relateOrders.getSettlementAmount());
            item.setRemarks(relateOrders.getRemark());
            itemList.add(item);
        }
        return BaseResult.ofSuccess(itemList);
    }


    public List<BizSettlementInfosForSaleProfitDTO> selectSettlementInfosBySaleId(List<Long> purchaseIds, List<Long> productionIds, List<Long> saleIds) {
        //查询入库单生成的物流结算单中结算金额之和
        List<Long> combinedIds = new ArrayList<>(purchaseIds);
        combinedIds.addAll(productionIds);
        List<BizSettlementInfosForSaleProfitDTO> entrySettlementInfos = baseMapper.selectEntrySettlementInfosBySaleId(combinedIds);

        //查询出库单生成的物流结算单中结算金额之和
        List<BizSettlementInfosForSaleProfitDTO> outSettlementInfos = baseMapper.selectOutSettlementInfosBySaleId(saleIds);
        if (outSettlementInfos != null) {
            entrySettlementInfos.addAll(outSettlementInfos);
        }
        return entrySettlementInfos;
    }

    public List<BizOrderCreatorVO> getOrderCreator(Set<Long> parentOrderIds) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }
        List<WmsSettlementBase> settlementBases = list(new LambdaQueryWrapper<WmsSettlementBase>()
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds)
                .in(WmsSettlementBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isEmpty(settlementBases)) {
            return CollUtil.newArrayList();
        }
        return settlementBases.stream().map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getSettlementId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getCreateBy());
            bizOrderCreatorVo.setCreateName(e.getCreateName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
    }

    /**
     * 检查物流结算单源头单据是否已经关闭
     *
     * @param settlementIds 物流结算单id
     * @return {@link BaseResult }<{@link Boolean }>
     */
    public List<WmsSettlementBase> getSourceBillClosed(List<Long> settlementIds) {
        List<WmsSettlementBase> settlementBases = listByIds(settlementIds);
        if (CollUtil.isEmpty(settlementBases) || settlementBases.size() != settlementIds.size()) {
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        List<WmsSettlementBase> closedOrderIds = new ArrayList<>();
        for (WmsSettlementBase settlementBase : settlementBases) {
            List<WmsOrderTrace> firstOrders = orderTraceService.getFirst(settlementBase.getSettlementId());
            if (CollUtil.isEmpty(firstOrders)) {
                throw new ServiceException(WmsErrorCode.E44424, settlementBase.getBillCode());
            }
            if (checkSourceBillClosed(firstOrders)) {
                closedOrderIds.add(settlementBase);
            }
        }
        return closedOrderIds;
    }

    public boolean checkSourceBillClosed(List<WmsOrderTrace> firstOrders) {
        Map<Integer, Set<Long>> firstOrderByOrderTypeMap = firstOrders.stream().collect(Collectors.groupingBy(WmsOrderTrace::getOrderType,
                mapping(WmsOrderTrace::getOrderId, toSet())));
        for (Map.Entry<Integer, Set<Long>> entry : firstOrderByOrderTypeMap.entrySet()) {
            Integer orderType = entry.getKey();
            Set<Long> orderIds = entry.getValue();
            if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(orderType)) {
                long closedCount = domesticOrderBaseService.count(new LambdaQueryWrapper<BizDomesticOrderBase>()
                        .in(BizDomesticOrderBase::getOrderId, orderIds)
                        .eq(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.CLOSED.getValue()));
                if (closedCount > NumberConstants.ZERO) {
                    return Boolean.TRUE;
                }
            } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderType)) {
                long closedCount = exportOrderBaseService.count(new LambdaQueryWrapper<BizExportOrderBase>()
                        .in(BizExportOrderBase::getId, orderIds)
                        .eq(BizExportOrderBase::getDocumentStatus, BizOrderStatusEnum.CLOSED.getValue()));
                if (closedCount > NumberConstants.ZERO) {
                    return Boolean.TRUE;
                }
            } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(orderType)) {
                long closedCount = purchaseOrderService.count(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                        .in(BizPurchaseOrderBase::getOrderId, orderIds)
                        .eq(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.CLOSED.getValue()));
                if (closedCount > NumberConstants.ZERO) {
                    return Boolean.TRUE;
                }
            }
        }
        return Boolean.FALSE;
    }

    /**
     * 生成物流结算单编号
     *
     * @param settlementId 结算单id
     * @param code         结算单编码
     * @param orgId        组织id
     * @param tenantId     租户id
     * @return 物流结算单编码
     */
    private String getCode(Long settlementId, String code, Long orgId, Long tenantId) {
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.WMS_SETTLEMENT,
                BizSourceBillTypeEnum.WMS_SETTLEMENT, settlementId, code, orgId, tenantId);
        return sysCodeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    /**
     * 获取制单人漏斗数据
     *
     * @return 制单人漏斗数据
     */
    public BaseResult<Page<SysUser>> getCreatorFunnelData(WmsSettlementListReq req) {
        setQueryParam(req);
        Page<SysUser> data = baseMapper.getCreatorFunnelData(req, new Page<>(req.getPageNum(), req.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        data.getRecords().forEach(e -> {
            if (Objects.equals(e.getUserId(), CommonConstants.SYSTEM_BY)) {
                e.setRealName(systemCreator);
            }
        });
        return BaseResult.ofSuccess(data);
    }


    /**
     * 获取承运商名称漏斗数据
     *
     * @return 承运商名称漏斗数据
     */
    public BaseResult<Page<DownListVo>> getCarrierFunnelData(WmsSettlementListReq req) {
        setQueryParam(req);
        Page<DownListVo> data = baseMapper.getCarrierFunnelData(req, new Page<>(req.getPageNum(), req.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);
        // 去重、空项置顶和排序均在 SQL 分页前完成，此处仅转换显示名称。
        data.setRecords(data.getRecords().stream().filter(Objects::nonNull).peek(e -> {
            if (CharSequenceUtil.isBlank(e.getValue())) {
                e.setValue(nullStr);
            }
        }).toList());
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<SysUser>> follower(WmsSettlementListReq queryReq) {
        setQueryParam(queryReq);
        Page<SysUser> data = baseMapper.follower(queryReq, new Page<>(queryReq.getPageNum(), queryReq.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NumberConstants.LONG_ZERO)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page, FmsApplyBillSelectBillReqVO reqVO) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVO.setOrgId(user.getOrgId());
        reqVO.setUserId(user.getUserId());
        reqVO.setUserIdsPermission(null);
        return baseMapper.choiceBill(page, reqVO);
    }

    /**
     * 列表及漏斗共用当前登录人、组织和日期参数，权限范围由 Mapper 切面设置。
     *
     * @param req 查询条件
     */
    private void setQueryParam(WmsSettlementListReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        req.setUserIdsPermission(null);
        if (Objects.nonNull(req.getStartTime()) && Objects.nonNull(req.getEndTime())) {
            req.setEndTime(DateUtil.endOfDay(req.getEndTime()));
        }
    }

    /**
     * 更新附件
     *
     * @param reqVo 附件更新请求
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateAttachment(WmsSettlementAttachmentReqVo reqVo) {
        // 校验结算单是否存在
        WmsSettlementBase settlementBase = this.getById(reqVo.getSettlementId());
        if (settlementBase == null) {
            throw new ServiceException(WmsErrorCode.E44424);
        }
        // 更新附件
        sysFileService.updateFileRelated(reqVo.getFileReq(), reqVo.getSettlementId());
        filingMaterialTriggerService.syncDocuments(FilingMaterialTypeEnum.WAYBILL,
                List.of(reqVo.getSettlementId()), settlementBase.getOrgId());
        List<BizFileResp> fullFileByObjId = fileRelatedSearchService.queryFileRespByObj(Lists.newArrayList(reqVo.getSettlementId()), FileObjTypeEnum.WMS_SETTLEMENT_ORDER.getObjType());
        return BaseResult.ofSuccess(fullFileByObjId);
    }


    /**
     * 处理付款单冲销流程逻辑
     *
     * @param settlementIds 结算ID列表
     */
    public void paymentBillWriteOffProcessLogic(List<Long> settlementIds) {
        // 根据采购订单ID查询采购订单信息
        List<WmsSettlementBase> settlementBases = listByIds(settlementIds);
        if (CollUtil.isEmpty(settlementBases)) {
            return;
        }

        // ====================== 1. 收集所有【已付款】关联单据的 settlementId ======================
        Set<Long> paidSettlementIds = new HashSet<>();

        // ========== A. 查询 付款申请单 中已付款的结算单 ID ==========
        List<FmsApplyBillRelationOrder> relationOrders = applyRelationBillService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getRelationId, settlementIds)
                .eq(FmsApplyBillRelationOrder::getActualPaymentStatus, 1)
                .ne(FmsApplyBillRelationOrder::getIsCancel, BizOrderIsCancelEnum.CANCEL.getValue()));

        if (CollUtil.isNotEmpty(relationOrders)) {
            List<Long> paymentApplyIds = relationOrders.stream()
                    .map(FmsApplyBillRelationOrder::getBillId)
                    .filter(Objects::nonNull)
                    .toList();

            List<FmsPaymentApplyBillBase> paidPaymentApplies = paymentApplyBillService.list(new LambdaQueryWrapper<FmsPaymentApplyBillBase>()
                    .eq(FmsPaymentApplyBillBase::getPaymentStatus, FmsPaymentStatusEnum.PAID.getVal())
                    .ne(FmsPaymentApplyBillBase::getSourceBillType, BizSourceBillTypeEnum.NONE.getValue())
                    .in(FmsPaymentApplyBillBase::getBillId, paymentApplyIds));

            if (CollUtil.isNotEmpty(paidPaymentApplies)) {
                Set<Long> paidApplyIds = paidPaymentApplies.stream().map(FmsPaymentApplyBillBase::getBillId).collect(Collectors.toSet());
                // 把已付款的结算单ID加入集合
                Set<Long> ids = relationOrders.stream()
                        .filter(ro -> paidApplyIds.contains(ro.getBillId()))
                        .map(FmsApplyBillRelationOrder::getRelationId)
                        .collect(Collectors.toSet());
                paidSettlementIds.addAll(ids);
            }
        }

        // ========== B. 查询 费用报销单 中已付款的结算单 ID ==========
        List<FmsExpenseApplyItem> applyItems = expenseApplyItemService.list(new LambdaQueryWrapper<FmsExpenseApplyItem>()
                .in(FmsExpenseApplyItem::getSourceBillId, settlementIds));

        if (CollUtil.isNotEmpty(applyItems)) {
            List<Long> expenseApplyIds = applyItems.stream()
                    .map(FmsExpenseApplyItem::getApplyId)
                    .filter(Objects::nonNull)
                    .toList();

            List<FmsExpenseApply> paidExpenseApplies = expenseApplyService.list(new LambdaQueryWrapper<FmsExpenseApply>()
                    .in(FmsExpenseApply::getApplyId, expenseApplyIds)
                    .eq(FmsExpenseApply::getDeleteFlag, 0)
                    .eq(FmsExpenseApply::getPaymentStatus, FmsPaymentStatusEnum.PAID.getVal())
                    .ne(FmsExpenseApply::getSourceBillType, BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue()));

            if (CollUtil.isNotEmpty(paidExpenseApplies)) {
                Set<Long> paidExpenseIds = paidExpenseApplies.stream().map(FmsExpenseApply::getApplyId).collect(Collectors.toSet());
                // 把已付款的结算单ID加入集合
                Set<Long> ids = applyItems.stream()
                        .filter(item -> paidExpenseIds.contains(item.getApplyId()))
                        .map(FmsExpenseApplyItem::getSourceBillId)
                        .collect(Collectors.toSet());
                paidSettlementIds.addAll(ids);
            }
        }

        // ====================== 2. 统一判断：已付款 → 部分付款；未付款 → 未付款 ======================
        List<Long> partialPayment = new ArrayList<>(paidSettlementIds);
        List<Long> unPaid = settlementIds.stream()
                .filter(id -> !paidSettlementIds.contains(id))
                .toList();

        // ====================== 3. 批量更新状态 ======================
        Long userId = SecurityUtil.getUser().getUserId();
        Date now = new Date();

        if (CollUtil.isNotEmpty(unPaid)) {
            update(new LambdaUpdateWrapper<WmsSettlementBase>()
                    .set(WmsSettlementBase::getPaymentStatus, FmsPaymentStatusEnum.UNPAID.getVal())
                    .set(WmsSettlementBase::getUpdateBy, userId)
                    .set(WmsSettlementBase::getUpdateTime, now)
                    .in(WmsSettlementBase::getSettlementId, unPaid));
        }

        if (CollUtil.isNotEmpty(partialPayment)) {
            update(new LambdaUpdateWrapper<WmsSettlementBase>()
                    .set(WmsSettlementBase::getPaymentStatus, FmsPaymentStatusEnum.PARTIAL_PAYMENT.getVal())
                    .set(WmsSettlementBase::getUpdateBy, userId)
                    .set(WmsSettlementBase::getUpdateTime, now)
                    .in(WmsSettlementBase::getSettlementId, partialPayment));
        }
    }

    public Page<FmsInputRelOrderPageRespVo> selectSettlementForInputInvoice(FmsInputRelOrderPageVo pageVo) {
        Page<FmsInputRelOrderPageRespVo> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        return baseMapper.selectSettlementForInputInvoice(page, pageVo);
    }

    public Page<SysUser> selectSettlementCreatorForInputInvoice(Page<SysUser> page, FmsInputRelOrderPageVo pageVo) {
        return baseMapper.selectSettlementCreatorForInputInvoice(page, pageVo);
    }
}
