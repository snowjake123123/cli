package com.huake.erp.fms.service;


import com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.enums.BizOrderCollectionStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderProcessService;
import com.huake.erp.business.service.BizEcommerceOrderReceiptService;
import com.huake.erp.business.service.BizEcommerceOrderService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderProcessService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.imports.ErpService;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.vo.req.OrderPriceTransmissionVo;
import com.huake.erp.business.vo.resp.BizClaimAndArrivesInfosForSaleProfitDTO;
import com.huake.erp.business.vo.resp.BizOrderRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductPageVo;
import com.huake.erp.business.vo.resp.trace.BizCollectionRecordTraceVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmOrderRecordsService;
import com.huake.erp.crm.vo.req.CrmOrderProductSelVo;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsCollectionClaimMapper;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.vo.req.FmsClaimSelOrderReqVo;
import com.huake.erp.fms.vo.req.FmsCollectionClaimReqVo;
import com.huake.erp.fms.vo.req.FmsCollectionClaimUpsertVo;
import com.huake.erp.fms.vo.req.FmsCollectionClaimVo;
import com.huake.erp.fms.vo.req.FmsCollectionConvertVo;
import com.huake.erp.fms.vo.resp.FmsCollectionClaimDetailVo;
import com.huake.erp.fms.vo.resp.FmsCollectionClaimPageVo;
import com.huake.erp.fms.vo.resp.FmsCollectionClaimPublishListVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceReceiveRecordVo;
import com.huake.erp.fms.vo.resp.FmsSaleListVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.inter.ErpServiceFactory;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.constants.PermissionPrefixConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysParamSettingMapper;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserRoleService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 收款认领单基础信息表(FmsCollectionClaim)表服务实现类
 *
 * @author kimi
 * @since 2023-05-25
 */
@Service
@Slf4j
@FileObjTypeData(objType = {FileObjTypeEnum.COLLECTION_CLAIM_BANK_RECEIPT})
public class FmsCollectionClaimService extends ServiceImpl<FmsCollectionClaimMapper, FmsCollectionClaim> implements IFileObjService {
    @Resource
    private FmsTaxRefundFilingMaterialTriggerService filingMaterialTriggerService;
    @Resource
    private CrmOrderRecordsService crmOrderRecordsService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private FmsCollectionClaimRelateService collectionClaimRelateService;
    @Resource
    private FmsCollectionAmountService collectionAmountService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService fileRelatedService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private FmsForeignExchangeToBillService foreignExchangeToBillService;
    @Resource
    private FmsCollectionService collectionService;
    @Resource
    private BizExportOrderProcessService exportOrderProcessService;
    @Resource
    private BizDomesticOrderProcessService domesticOrderProcessService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private SysUserRoleService userRoleService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizSupplyPlanService supplyPlanService;
    @Resource
    private BizExportOrderBaseService exportOrderService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderService;
    @Resource
    private BizEcommerceOrderService bizEcommerceOrderService;
    @Resource
    private BizEcommerceOrderReceiptService bizEcommerceOrderReceiptService;
    @Resource
    private BizAfterSalesOrderService bizAfterSalesOrderService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private ErpServiceFactory erpServiceFactory;
    @Resource
    private I18nConverter i18nConverter;

    @Resource
    private SysParamSettingMapper sysParamSettingMapper;
    @Resource
    private FmsOutputInvoiceService fmsOutputInvoiceService;

    private void checkFreezeStatus(FmsCollectionClaim f) {
        if (Boolean.TRUE.equals(f.getOrderFreezeStatus())) {
            throw new ServiceException(OrderCancelErrorCode.CANCEL_FREEZING);
        }
    }

    private static void emptyRelateListDataHandler(FmsCollectionClaim f, List<String> userPermission, Set<Long> toIds) {
        f.setOrderCount(NumberConstants.ZERO);
        f.setClaimCount(NumberConstants.ZERO);
        f.setExchangeSettlementAmountSum(BigDecimal.ZERO);
        if (Objects.equals(f.getOrderStatus(), BizOrderStatusEnum.CLAIMED.getValue())) {
            toIds.add(f.getCreateBy());
        }
        //财务制单huo未发布认领单据回归未完成状态
        if (userPermission.stream().noneMatch(up ->
                Objects.equals(up, PermissionPrefixConstants.FMS_CLAIM_SUBMIT_PERMISSION)) || Boolean.FALSE.equals(f.getIsPublish())) {
            f.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        } else {
            f.setOrderStatus(BizOrderStatusEnum.TO_CLAIM.getValue());
            f.setIsPublish(Boolean.TRUE);
        }
    }

    /**
     * 根据源单ID集获取数据
     *
     * @param sourceBillIds
     * @return
     */
    public List<FmsCollectionClaim> listOrderIdsBySourceBillIds(List<Long> sourceBillIds) {
        if (CollectionUtils.isEmpty(sourceBillIds)) {
            return Collections.emptyList();
        }

        return baseMapper.listOrderIdsBySourceBillIds(sourceBillIds);
    }

    /**
     * 删除过期水单
     *
     * @param orgId 公司id
     * @param day   参数配置
     */
    public void deleteBankReceipt(Long orgId, int day) {
        log.info("Delete expired vouchers, orgId:{}", orgId);
        List<Long> fileIds = baseMapper.getOverdueFiles(orgId, DateUtil.offsetDay(new Date(), -day));
        if (CollUtil.isEmpty(fileIds)) {
            return;
        }
        fileRelatedService.deleteRelatedByIds(fileIds, orgId, FileObjTypeEnum.COLLECTION_CLAIM_BANK_RECEIPT.getObjType());
    }

    /**
     * 获取收款认领结汇总金额与到账人民币金额误差范围下限
     *
     * @return 收款认领结汇总金额与到账人民币金额误差范围下限
     */
    public BigDecimal getCollectionClaimErrorRangeFloor() {
        return new BigDecimal(sysParamSettingService.
                getParamValueByKeyAndOrg(SysParamKeyEnum.COLLECTION_CLAIM_ERROR_RANGE_FLOOR.getParamKey(),
                        SecurityUtil.getUser().getOrgId()).getParamValue());
    }

    /**
     * 获取收款认领结汇总金额与到账人民币金额误差范围上限
     *
     * @return 收款认领结汇总金额与到账人民币金额误差范围上限
     */
    private BigDecimal getCollectionClaimErrorRangeUpperLimit() {
        return new BigDecimal(sysParamSettingService.
                getParamValueByKeyAndOrg(SysParamKeyEnum.COLLECTION_CLAIM_ERROR_RANGE_UPPER_LIMIT.getParamKey(),
                        SecurityUtil.getUser().getOrgId()).getParamValue());
    }

    /**
     * 查询公告栏认领公告
     *
     * @return 查询结果
     */
    public List<FmsCollectionClaimPublishListVo> getPublishList() {
        return baseMapper.getPublishList(SecurityUtil.getUser().getOrgId());
    }

    /**
     * 获取收款认领单制单人
     *
     * @return 查询结果
     */
    public List<SysUserListVo> getCreateUsers() {
        return baseMapper.getCreateUsers(SecurityUtil.getUser().getOrgId(), new PermissionParamVo());
    }

    /**
     * 获取收款认领单认领人
     *
     * @return 查询结果
     */
    public List<SysUserListVo> getClaimantUsers(FmsCollectionClaimReqVo reqVo) {
        setQueryParam(reqVo);
        List<SysUserListVo> data = baseMapper.getClaimantUsers(reqVo);
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(nullStr);
            }
        });
        return data;
    }

    /**
     * 查询分页列表
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public Page<FmsCollectionClaimPageVo> getPage(FmsCollectionClaimReqVo reqVo) {
        setQueryParam(reqVo);
        Page<FmsCollectionClaimPageVo> page = baseMapper.getPage(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        List<FmsCollectionClaimPageVo> records = page.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> claimIds = records.stream().map(FmsCollectionClaimPageVo::getOrderId).toList();
            List<FmsCollectionClaimRelate> relateList = collectionClaimRelateService.getBaseMapper().selectAllByOrderIds(claimIds);
            if (CollUtil.isNotEmpty(relateList)) {
                Map<Long, List<FmsCollectionClaimRelate>> relateMap = relateList.stream().collect(Collectors.groupingBy(FmsCollectionClaimRelate::getOrderId));
                records.forEach(r -> {
                    List<FmsCollectionClaimRelate> relates = relateMap.get(r.getOrderId());
                    if (CollUtil.isNotEmpty(relates)) {
                        r.setSaleOrdes(relates.stream().map(i -> {
                            BizOrderRespVo bizOrderRespVo = new BizOrderRespVo();
                            bizOrderRespVo.setOrderCode(i.getSourceOrderCode());
                            bizOrderRespVo.setOrderType(i.getSourceOrderType());
                            bizOrderRespVo.setOrderId(i.getRelatedOrderId());
                            bizOrderRespVo.setPreparedBy(i.getSourceOrderCreateBy());
                            return bizOrderRespVo;
                        }).toList());
                    }
                });
            }
        }
        return page;
    }

    private static void setQueryParam(FmsCollectionClaimReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        //  2023/6/1 销售只能看自己的和财务的待认领，财务可以看所有的
        if (Objects.nonNull(reqVo.getOrderDateStart())) {
            reqVo.setOrderDateStart(DateUtil.beginOfDay(reqVo.getOrderDateStart()));
        }
        if (Objects.nonNull(reqVo.getOrderDateEnd())) {
            reqVo.setOrderDateEnd(DateUtil.endOfDay(reqVo.getOrderDateEnd()));
        }
        reqVo.setOrgId(user.getOrgId());
    }

    /**
     * 根据收款认领单ID集统计到账人民币总金额
     *
     * @param orderIds
     * @return
     */
    public BigDecimal totalReceivedAmountRmb(List<Long> orderIds) {
        if (CollectionUtils.isEmpty(orderIds)) {
            return BigDecimal.ZERO;
        }

        return baseMapper.totalReceivedAmountRmb(orderIds);
    }

    /**
     * 详情
     *
     * @param id 主键
     * @return 详情
     */
    public BaseResult<FmsCollectionClaimDetailVo> detail(Long id) {
        FmsCollectionClaimDetailVo detailVo = new FmsCollectionClaimDetailVo();
        // 组织参与查询条件，其它组织的单号查不到即按无数据处理
        FmsCollectionClaim collectionClaim = baseMapper.getDetailById(id, SecurityUtil.getUser().getOrgId());
        if (Objects.isNull(collectionClaim)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        collectionClaim.setBankReceiptFileVo(sysFileService.getFileByFileId(collectionClaim.getBankReceipt()));
        detailVo.setCollectionClaim(collectionClaim);
        detailVo.setRelatedList(collectionClaimRelateService.getAuthRelateList(CollUtil.toList(id),
                !Objects.equals(collectionClaim.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())));
        detailVo.setFiles(fileRelatedSearchService.getFullFileByObjId(id));
        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 付款名称（客户名称冗余快照）兜底回填
     * <p>
     * 背景：付款名称取自客户档案，客户掉入公海后客户选择列表（仅私海客户）回显不到该客户，
     * 前端提交时付款名称为空；叠加实体上的空值覆盖策略，会把库中已有名称写空，
     * 导致详情页「付款名称」展示为空。此处按客户id（不限制客户状态）反查客户名称补全，
     * 保证冗余名称始终有值。
     * <p>
     * 查询异常时仅告警不阻断，避免影响单据保存主流程。
     *
     * @param claim 待补全的单据
     */
    private void fillPaymentNameIfBlank(FmsCollectionClaim claim) {
        if (Objects.isNull(claim) || StrUtil.isNotBlank(claim.getPaymentName())
                || Objects.isNull(claim.getPaymentAccountId())) {
            return;
        }
        try {
            String customerName = crmCustomerBaseService.getCustomerNameById(claim.getPaymentAccountId());
            if (StrUtil.isNotBlank(customerName)) {
                claim.setPaymentName(customerName);
            }
        } catch (Exception e) {
            log.warn("付款名称兜底回填失败, orderId:{}, customerId:{}",
                    claim.getOrderId(), claim.getPaymentAccountId(), e);
        }
    }

    /**
     * 新增数据
     *
     * @param upsertVo 实体
     * @return 新增结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<FmsCollectionClaim> insert(FmsCollectionClaimUpsertVo upsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();

        FmsCollectionClaimVo collectionClaim = upsertVo.getCollectionClaim();
        List<FmsCollectionClaimRelate> relatedList = upsertVo.getRelatedList();
        FmsCollectionClaim claim = new FmsCollectionClaim();
        BeanUtil.copyProperties(collectionClaim, claim);
        // 付款名称（客户名称）兜底：前端因客户掉公海回显不到客户时会带空值
        fillPaymentNameIfBlank(claim);
        claim.setOrderId(IdWorker.getId());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.COLLECTION_CLAIM, BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM,
                claim.getOrderId(), claim.getOrderCode(), user.getOrgId(), user.getTenantId());
        claim.setOrderCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        claim.setCreateBy(user.getUserId());
        claim.setCreateName(user.getRealName());
        claim.setOrgId(user.getOrgId());
        claim.setTenantId(user.getTenantId());
        claim.setOrderDate(new Date());
        claim.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        claim.setOrderType(BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue());
        claim.setIsPublish(Boolean.FALSE);
        collectionAmountService.prepareClaim(claim, null, relatedList == null ? Collections.emptyList() : relatedList,
                Collections.emptyList());
        if (CollUtil.isNotEmpty(relatedList)) {
            Set<Long> customerIds = relatedList.stream().map(FmsCollectionClaimRelate::getCustomerId).collect(Collectors.toSet());
            if (customerIds.size() > 1) {
                throw new ServiceException(FmsErrorCode.E70853);
            }
            if (relatedList.stream().anyMatch(r -> Objects.equals(r.getSourceOrderStatus(), BizOrderStatusEnum.CANCELLED.getValue()))) {
                throw new ServiceException(FmsErrorCode.E70854);
            }
            relateOrderStatusCheck(relatedList);
            collectionClaimRelateService.insertAll(relatedList, claim.getOrderId());

            // 计算结汇总金额
            BigDecimal exchangeSettlementAmountSum = relatedList.stream()
                    .map(FmsCollectionClaimRelate::getExchangeSettlementAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            claim.setExchangeSettlementAmountSum(exchangeSettlementAmountSum);
            summarizeBaseAmounts(claim, relatedList);

            BigDecimal rangeUpperLimit = getCollectionClaimErrorRangeUpperLimit();
            if (exchangeSettlementAmountSum.compareTo(claim.getReceivedAmountCNY().multiply(rangeUpperLimit)) > 0) {
                throw new ServiceException(FmsErrorCode.CLAIM_AMOUNT_EXCESS_OF_TOTAL_AMOUNT);
            }
            claim.setOrderCount(relatedList.size());
            claim.setClaimCount(relatedList.stream().filter(r -> Objects.nonNull(r.getClaimantId())).toList().size());
            //金额上限
            BigDecimal upperLimit = claim.getReceivedAmountCNY().multiply(rangeUpperLimit);
            //金额超出范围
            if (exchangeSettlementAmountSum.compareTo(upperLimit) > 0) {
                throw new ServiceException(FmsErrorCode.CLAIM_AMOUNT_EXCESS_OF_TOTAL_AMOUNT);
            }
            //金额下限
            BigDecimal lowerLimit = claim.getReceivedAmountCNY().multiply(getCollectionClaimErrorRangeFloor());
            List<String> userPermission = userRoleService.queryUserPermissionMenuByUserId(claim.getOrgId(), claim.getCreateBy());
            //财务制单
            if (userPermission.stream().anyMatch(up ->
                    Objects.equals(up, PermissionPrefixConstants.FMS_CLAIM_SUBMIT_PERMISSION))) {
                //未完成不改状态
                //认领进度100%且结汇总金额在到账金额的上下限之间则变为已认领，否则待认领
                if (claim.getClaimCount().equals(claim.getOrderCount())
                        && NumberUtil.isIn(exchangeSettlementAmountSum, lowerLimit, upperLimit)) {
                    claim.setOrderStatus(BizOrderStatusEnum.CLAIMED.getValue());
                }
            } else {
                //销售制单，认领进度100%则变为已认领，否则未完成
                if (claim.getClaimCount().equals(claim.getOrderCount())) {
                    claim.setOrderStatus(BizOrderStatusEnum.CLAIMED.getValue());
                }
            }
        }
        // 收款认领单溯源关系添加：必须在 if 之外调用，新建时未关联订单也要写「单据自身」节点，
        // 否则「关联单据」弹窗查不到任何节点
        insertTrace(claim.getOrderId(), claim, relatedList);
        // 附件处理
        sysFileService.updateFileRelated(upsertVo.getFileReq(), claim.getOrderId());
        baseMapper.insert(claim);
        filingMaterialTriggerService.syncDocuments(FilingMaterialTypeEnum.RECEIPT_VOUCHER,
                List.of(claim.getOrderId()), claim.getOrgId());
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(claim.getOrderId(), claim.getOrderCode(), upsertVo.getWmsOrderRemark());
        return BaseResult.ofSuccess(claim);
    }

    private void relateOrderStatusCheck(List<FmsCollectionClaimRelate> relatedList) {
        Map<Long, Integer> statusMap = new HashMap<>();
        List<Long> domIds = relatedList.stream()
                .filter(r -> Objects.equals(r.getSourceOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()))
                .map(FmsCollectionClaimRelate::getRelatedOrderId).toList();
        if (CollUtil.isNotEmpty(domIds)) {
            List<BizDomesticOrderBase> domOrders = domesticOrderService.listByIds(domIds);
            statusMap.putAll(domOrders.stream().collect(Collectors.toMap(BizDomesticOrderBase::getOrderId, BizDomesticOrderBase::getOrderStatus)));
        }
        List<Long> exIds = relatedList.stream()
                .filter(r -> Objects.equals(r.getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue()))
                .map(FmsCollectionClaimRelate::getRelatedOrderId).toList();
        if (CollUtil.isNotEmpty(exIds)) {
            List<BizExportOrderBase> exOrders = exportOrderService.listByIds(exIds);
            statusMap.putAll(exOrders.stream().collect(Collectors.toMap(BizExportOrderBase::getId, BizExportOrderBase::getDocumentStatus)));
        }
        List<Long> ecommerceIds = relatedList.stream()
                .filter(r -> Objects.equals(r.getSourceOrderType(), BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue())
                        || Objects.equals(r.getSourceOrderType(), BizSourceBillTypeEnum.ONLINE_ORDER.getValue()))
                .map(FmsCollectionClaimRelate::getRelatedOrderId).toList();
        if (CollUtil.isNotEmpty(ecommerceIds)) {
            List<BizEcommerceOrderBase> ecommerceOrders = bizEcommerceOrderService.listByIds(ecommerceIds);
            statusMap.putAll(ecommerceOrders.stream().collect(Collectors.toMap(BizEcommerceOrderBase::getOrderId,
                    BizEcommerceOrderBase::getOrderStatus)));
        }
        if (CollUtil.isNotEmpty(CollUtil.intersection(statusMap.values(), BizOrderStatusEnum.CON_NOT_SELECT_STATUS))) {
            throw new ServiceException(FmsErrorCode.E70855);
        }
        if (CollUtil.isNotEmpty(statusMap)) {
            relatedList.forEach(r -> {
                Integer orderStatus = statusMap.get(r.getRelatedOrderId());
                if (Objects.equals(orderStatus, BizOrderStatusEnum.CLOSED.getValue())) {
                    r.setIsCancel(BizOrderIsCancelEnum.CLOSE.getValue());
                } else if (Objects.equals(orderStatus, BizOrderStatusEnum.CANCELLED.getValue())) {
                    r.setIsCancel(BizOrderIsCancelEnum.CANCEL.getValue());
                } else {
                    r.setIsCancel(BizOrderIsCancelEnum.NORMAL.getValue());
                }
            });
        }
    }

    /**
     * 编辑数据
     *
     * @param id       主键
     * @param upsertVo 实体
     * @return 编辑结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsCollectionClaim.class, ids = "#id", statusColumn = "order_status")
    public BaseResult<Object> edit(Long id, FmsCollectionClaimUpsertVo upsertVo) {
        log.info("Edit claim order, id:{}, upsertVo:{}", id, upsertVo.toString());
        FmsCollectionClaim f = baseMapper.selectById(id);
        checkFreezeStatus(f);
        FmsCollectionClaimVo collectionClaim = upsertVo.getCollectionClaim();
        List<FmsCollectionClaimRelate> upsertRelateList = upsertVo.getRelatedList();
        log.info("claim editHandle, f:{}", f);
        checkIsEnabledEdit(f);
        //处理附件
        sysFileService.updateFileRelated(upsertVo.getFileReq(), f.getOrderId());
        FmsCollectionClaim before = BeanUtil.toBean(f, FmsCollectionClaim.class);
        BeanUtil.copyProperties(collectionClaim, f);
        // 付款名称（客户名称）兜底：防止客户掉公海后名称被空值覆盖
        fillPaymentNameIfBlank(f);
        List<FmsCollectionClaimRelate> authRelateList = collectionClaimRelateService.getAuthRelateList(CollUtil.toList(id), false);
        collectionAmountService.prepareClaim(f, before, upsertRelateList, authRelateList);
        if (upsertRelateList.stream().anyMatch(r -> Objects.equals(r.getSourceOrderStatus(), BizOrderStatusEnum.CANCELLED.getValue()))) {
            throw new ServiceException(FmsErrorCode.E70854);
        }
        relateEditHandler(f.getOrderId(), upsertRelateList, authRelateList);
        List<FmsCollectionClaimRelate> allRelateList = collectionClaimRelateService.getAllRelateList(CollUtil.toList(id));
        if (upsertRelateList.stream().anyMatch(r -> allRelateList.stream().noneMatch(r1 -> Objects.equals(r.getId(), r1.getId()))
                && !Objects.equals(r.getId(), NumberConstants.LONG_ZERO) && Objects.nonNull(r.getId()))) {
            throw new ServiceException(FmsErrorCode.E70856);
        }
        Set<Long> customerIds = allRelateList.stream().map(FmsCollectionClaimRelate::getCustomerId).collect(Collectors.toSet());
        if (customerIds.size() > 1) {
            throw new ServiceException(FmsErrorCode.E70853);
        }
        List<String> userPermission = userRoleService.queryUserPermissionMenuByUserId(f.getOrgId(), f.getCreateBy());
        Set<Long> toIds = CollUtil.newHashSet();
        //删除溯源关系
        orderTraceService.delete(id);
        //关联订单全部为空
        if (CollUtil.isEmpty(allRelateList)) {
            emptyRelateListDataHandler(f, userPermission, toIds);
        } else {
            notEmptyRelateListDataHandler(f, allRelateList, userPermission, toIds);
        }
        // 统一重建溯源关系（无关联订单时会写入「单据自身」节点，保证关联单据弹窗不空白）
        insertTrace(id, f, allRelateList);
        if (CollUtil.isNotEmpty(toIds)) {
            pushClaimOrderChangeMessage(id, f.getOrderCode(), toIds, BizOrderStatusEnum.CLAIMED.getValue(), f.getOrderStatus(), f.getCreateBy());
        }
        f.setIsAbnormal(Boolean.FALSE);
        //关联单据修改后，备注信息的重新绑定
        wmsOrderRemarkService.updateRemarkAfterOrderUpdateRelationOrders(f.getOrderId(), f.getOrderCode(), f.getOrderType());
        int updated = baseMapper.updateById(f);
        if (updated > 0) {
            filingMaterialTriggerService.syncDocuments(FilingMaterialTypeEnum.RECEIPT_VOUCHER,
                    List.of(f.getOrderId()), f.getOrgId());
        }
        return BaseResult.ofSuccess(updated);
    }

    /**
     * 汇总已校准的本位币金额，不使用页面传入的主单合计。
     */
    private void summarizeBaseAmounts(FmsCollectionClaim claim, List<FmsCollectionClaimRelate> rows) {
        claim.setTroubleCharge(rows.stream().map(FmsCollectionClaimRelate::getTroubleCharge)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        claim.setRealIncomeAmount(rows.stream().map(FmsCollectionClaimRelate::getRealIncomeAmount)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private void notEmptyRelateListDataHandler(FmsCollectionClaim f,
                                               List<FmsCollectionClaimRelate> allRelateList,
                                               List<String> userPermission,
                                               Set<Long> toIds) {
        //关联订单不为空
        f.setOrderCount(allRelateList.size());
        f.setClaimCount(allRelateList.stream().filter(r -> Objects.nonNull(r.getClaimantId())).toList().size());
        //结汇总金额
        BigDecimal exchangeSettlementAmountSum = allRelateList.stream()
                .map(FmsCollectionClaimRelate::getExchangeSettlementAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        f.setExchangeSettlementAmountSum(exchangeSettlementAmountSum);
        summarizeBaseAmounts(f, allRelateList);
        //金额上限
        BigDecimal upperLimit = f.getReceivedAmountCNY().multiply(getCollectionClaimErrorRangeUpperLimit());
        //金额超出范围
        if (exchangeSettlementAmountSum.compareTo(upperLimit) > 0) {
            throw new ServiceException(FmsErrorCode.CLAIM_AMOUNT_EXCESS_OF_TOTAL_AMOUNT);
        }
        //金额下限
        BigDecimal lowerLimit = f.getReceivedAmountCNY().multiply(getCollectionClaimErrorRangeFloor());
        // 2023/6/7 财务制的单子财务自己修改 ：1.未完成修改不变状态，2.待认领和已认领的需要校验金额和认领人在待认领和已认领之间切换状态
        //  2023/6/7 财务制的单子销售修改：1.未完成销售看不到不能改，2.待认领和已认领的需要校验金额和认领人在待认领和已认领之间切换状态
        //  2023/6/7 销售制的单子销售自己改：1.未完成修改不变状态，2.已认领修改校验认领人和关联订单是否为空在未完成和已认领之间切换状态
        //  2023/6/7 销售制的单子财务改：2.未完成修改不变状态，2.已认领修改校验认领人和关联订单是否为空在未完成和已认领之间切换状态
        //财务制单
        if (userPermission.stream().anyMatch(up ->
                Objects.equals(up, PermissionPrefixConstants.FMS_CLAIM_SUBMIT_PERMISSION))) {
            //未完成不改状态
            //认领进度100%且结汇总金额在到账金额的上下限之间则变为已认领，否则待认领
            if (f.getClaimCount().equals(f.getOrderCount())
                    && NumberUtil.isIn(exchangeSettlementAmountSum, lowerLimit, upperLimit)) {
                f.setOrderStatus(BizOrderStatusEnum.CLAIMED.getValue());
            } else {
                if (Objects.equals(f.getOrderStatus(), BizOrderStatusEnum.CLAIMED.getValue())) {
                    toIds.add(f.getCreateBy());
                }
                if (Boolean.FALSE.equals(f.getIsPublish())) {
                    f.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
                } else {
                    f.setOrderStatus(BizOrderStatusEnum.TO_CLAIM.getValue());
                }
            }
        } else {
            //销售制单，认领进度100%则变为已认领，否则未完成
            if (f.getClaimCount().equals(f.getOrderCount())) {
                f.setOrderStatus(BizOrderStatusEnum.CLAIMED.getValue());
            } else {
                if (Objects.equals(f.getOrderStatus(), BizOrderStatusEnum.CLAIMED.getValue())) {
                    toIds.addAll(new ArrayList<>(allRelateList.stream().map(FmsCollectionClaimRelate::getClaimantId).filter(Objects::nonNull).toList()));
                    toIds.add(f.getCreateBy());
                }
                f.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            }
        }
    }

    public void pushClaimOrderChangeMessage(Long id, String orderCode, Set<Long> toIds, Integer oldStatus, Integer newStatus, Long createBy) {
        BizSourceBillTypeEnum typeEnum = BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM;
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(toIds)) {
            Object[] contentParams = {orderCode, i18nConverter.convertConstant(BizOrderStatusEnum.getI18nKeyByValue(oldStatus, typeEnum.getValue()), locale),
                    i18nConverter.convertConstant(BizOrderStatusEnum.getI18nKeyByValue(newStatus, typeEnum.getValue()), locale)};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(toIds);
            pushParam.setBodyParam(bodyParam);
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(id, typeEnum, orderCode, createBy));
            MessagePushUtil.syncPushMessage(MessageKeyEnum.CLAIM_STATUS_CHANGE_MSG, pushParam);
        }
    }

    private void checkIsEnabledEdit(FmsCollectionClaim f) {
        if (Objects.isNull(f)) {
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        if (Objects.equals(f.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            throw new ServiceException(FmsErrorCode.COLLECTION_CLAIM_COMPLETED_FORBID_EDIT);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void relateEditHandler(Long id,
                                  List<FmsCollectionClaimRelate> upsertRelateList,
                                  List<FmsCollectionClaimRelate> authRelateList) {

        log.info("claim relateHandler, id:{}", id);
        relateOrderStatusCheck(upsertRelateList);
        //过滤出新增关联订单
        List<FmsCollectionClaimRelate> addRelateList = upsertRelateList.stream().filter(r ->
                Objects.isNull(r.getId()) || Objects.equals(r.getId(), NumberConstants.LONG_ZERO)).toList();
        if (CollUtil.isNotEmpty(addRelateList)) {
            collectionClaimRelateService.insertAll(addRelateList, id);
        }
        //旧数据不为空只需新增
        if (CollUtil.isEmpty(authRelateList)) {
            return;
        }
        //过滤出删除关联订单ids
        List<Long> deleteRelateIds = new ArrayList<>();
        //过滤出需要更新的关联订单
        List<Long> updateRelateIds = new ArrayList<>();
        //新数据为空，说明将旧数据全部删除
        if (CollUtil.isEmpty(upsertRelateList)) {
            deleteRelateIds = authRelateList.stream().map(FmsCollectionClaimRelate::getId).toList();
        } else {
            //新数据不为空，说明有既有更新数据，也有删除数据
            List<Long> upsertRelateIds = upsertRelateList.stream().map(FmsCollectionClaimRelate::getId).toList();
            for (FmsCollectionClaimRelate r : authRelateList) {
                //新数据中已经不包含的id，说明是删除
                if (!upsertRelateIds.contains(r.getId())) {
                    deleteRelateIds.add(r.getId());
                } else {
                    //新数据中包含的id，说明是更新
                    updateRelateIds.add(r.getId());
                }
            }
        }
        //删除
        if (CollUtil.isNotEmpty(deleteRelateIds)) {
            collectionClaimRelateService.removeByIds(deleteRelateIds);
        }
        List<FmsCollectionClaimRelate> addOrUpdateRelateList = new ArrayList<>(addRelateList);
        //更新
        if (CollUtil.isNotEmpty(updateRelateIds)) {
            addOrUpdateRelateList.addAll(new ArrayList<>(upsertRelateList.stream().filter(r ->
                    updateRelateIds.contains(r.getId())).toList()));
        }
        if (CollUtil.isNotEmpty(addOrUpdateRelateList)) {
            collectionClaimRelateService.addOrUpdateBatch(addOrUpdateRelateList);
        }
    }


    /**
     * 计算结汇总金额
     */
    private BigDecimal getExchangeSettlementAmountSum(
            List<FmsCollectionClaimRelate> allRelateList) {
        return allRelateList.stream().map(FmsCollectionClaimRelate::getExchangeSettlementAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsCollectionClaim.class, ids = "#idList", statusColumn = "order_status")
    public BaseResult<Object> delete(List<Long> idList) {
        log.info("claim delete, idList:[{}]", idList);

        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        List<FmsCollectionClaim> fmsCollectionClaims = listByIds(idList);
        if (fmsCollectionClaims.stream().anyMatch(f -> Boolean.TRUE.equals(f.getOrderFreezeStatus()))) {
            throw new ServiceException(OrderCancelErrorCode.EXIST_CANCEL_FREEZING);
        }
        if (fmsCollectionClaims.stream().anyMatch(f -> BizOrderStatusEnum.CON_NOT_DELETE_STATUS.contains(f.getOrderStatus()))) {
            throw new ServiceException(FmsErrorCode.E70857);
        }
        deleteCheck(fmsCollectionClaims);
        sysFileService.deleteFileByObjIds(idList);
        collectionClaimRelateService.deleteByOrderIds(idList);
        //删除溯源关系
        orderTraceService.delete(idList);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(idList, BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue());
        boolean deleted = removeByIds(idList);
        if (deleted) {
            filingMaterialTriggerService.syncDocuments(FilingMaterialTypeEnum.RECEIPT_VOUCHER,
                    idList, SecurityUtil.getUser().getOrgId());
        }
        return BaseResult.ofSuccess(deleted);
    }

    private void deleteCheck(List<FmsCollectionClaim> fmsCollectionClaims) {
        if (CollUtil.isEmpty(fmsCollectionClaims)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        if (fmsCollectionClaims.stream().anyMatch(f ->
                Objects.equals(f.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))) {
            throw new ServiceException(FmsErrorCode.COLLECTION_CLAIM_COMPLETED_FORBID_DEL);
        }
        if (fmsCollectionClaims.stream().anyMatch(f ->
                Objects.equals(f.getOrderStatus(), BizOrderStatusEnum.CLAIMED.getValue()))) {
            throw new ServiceException(FmsErrorCode.CLAIM_FORBID_DEL);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (fmsCollectionClaims.stream().anyMatch(r ->
                !Objects.equals(r.getCreateBy(), user.getUserId()))) {
            throw new ServiceException(FmsErrorCode.FORBID_EDIT_OTHER_ORDER);
        }
    }

    /**
     * 提交收款认领单(只能单个提交审核)
     *
     * @param id       主键
     * @param upsertVo 入参实体
     * @return 提交的订单数
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsCollectionClaim.class, ids = "#id", statusColumn = "order_status")
    public BaseResult<Object> submit(Long id, FmsCollectionClaimUpsertVo upsertVo) {
        log.info("提交收款认领单，claimId={}，relatedCount={}", id,
                Objects.isNull(upsertVo) || CollUtil.isEmpty(upsertVo.getRelatedList())
                        ? 0 : upsertVo.getRelatedList().size());
        if (Objects.isNull(id) || Objects.equals(id, NumberConstants.LONG_ZERO)) {
            return BaseResult.ofFail(FmsErrorCode.PLEASE_SEND_THE_CLAIM_FIRST);
        }
        // 校验
        //  1.订单的关联订单信息是否全部确认，√
        //  2.校验金额：结汇总金额是否在到账金额的范围内
        List<FmsCollectionClaimRelate> upsertRelateList = upsertVo.getRelatedList();
        if (CollUtil.isEmpty(upsertRelateList)) {
            return BaseResult.ofFail(FmsErrorCode.RELATE_IS_EMPTY_FORBID_SUBMIT);
        }
        SecurityUserInfo user = SecurityUtil.getUser();

        FmsCollectionClaim f = baseMapper.selectById(id);
        checkFreezeStatus(f);
        FmsCollectionClaimVo collectionClaim = upsertVo.getCollectionClaim();
        log.info("收款认领单载入，claimId={}，claimCode={}，orderStatus={}",
                f.getOrderId(), f.getOrderCode(), f.getOrderStatus());
        if (Objects.equals(collectionClaim.getArrivalAmount(), BigDecimal.ZERO)) {
            throw new ServiceException(FmsErrorCode.ARRIVAL_AMOUNT_CAN_NOT_ZERO);
        }
        checkIsEnabledEdit(f);
        //文件处理
        sysFileService.updateFileRelated(upsertVo.getFileReq(), f.getOrderId());
        FmsCollectionClaim before = BeanUtil.toBean(f, FmsCollectionClaim.class);
        BeanUtil.copyProperties(collectionClaim, f);
        // 付款名称（客户名称）兜底：防止客户掉公海后名称被空值覆盖
        fillPaymentNameIfBlank(f);
        List<FmsCollectionClaimRelate> authRelateList = collectionClaimRelateService.getAuthRelateList(Collections.singletonList(id), false);
        collectionAmountService.prepareClaim(f, before, upsertRelateList, authRelateList);
        relateEditHandler(f.getOrderId(), upsertRelateList, authRelateList);
        List<FmsCollectionClaimRelate> allRelateList = collectionClaimRelateService.getAllRelateList(Collections.singletonList(id));
        if (allRelateList.stream().anyMatch(r -> Objects.equals(r.getSourceOrderStatus(), BizOrderStatusEnum.CANCELLED.getValue()))) {
            throw new ServiceException(FmsErrorCode.E70854);
        }
        if (upsertRelateList.stream().anyMatch(r -> allRelateList.stream().noneMatch(r1 -> Objects.equals(r.getId(), r1.getId()))
                && !Objects.equals(r.getId(), NumberConstants.LONG_ZERO) && Objects.nonNull(r.getId()))) {
            throw new ServiceException(FmsErrorCode.E70858);
        }
        Set<Long> customerIds = allRelateList.stream().map(FmsCollectionClaimRelate::getCustomerId).collect(Collectors.toSet());
        if (customerIds.size() > 1) {
            throw new ServiceException(FmsErrorCode.E70853);
        }
        if (allRelateList.stream().anyMatch(r -> Objects.isNull(r.getRemittanceAmount())
                || r.getRemittanceAmount().compareTo(BigDecimal.ZERO) == 0)) {
            throw new ServiceException(FmsErrorCode.E70859);
        }
        f.setClaimCount(allRelateList.stream().filter(r -> Objects.nonNull(r.getClaimantId())).toList().size());
        f.setOrderCount(allRelateList.size());
        if (!f.getOrderCount().equals(f.getClaimCount())) {
            throw new ServiceException(FmsErrorCode.CLAIM_IS_UNFINISHED);
        }
        // 到账本位币已按本次请求传入的主单汇率计算。
        // 金额校验
        //获取结汇总金额与到账人民币金额误差范围下限
        BigDecimal collectionClaimErrorRangeFloor = getCollectionClaimErrorRangeFloor();
        //获取结汇总金额与到账人民币金额误差范围上限
        BigDecimal collectionClaimErrorRangeUpperLimit = getCollectionClaimErrorRangeUpperLimit();
        //计算结汇总金额,,直接取前端数据
        BigDecimal exchangeSettlementAmountSum = getExchangeSettlementAmountSum(allRelateList);
        f.setExchangeSettlementAmountSum(exchangeSettlementAmountSum);
        summarizeBaseAmounts(f, allRelateList);
        //判断结汇总金额与到账人民币金额误差是否超过上线
        if (exchangeSettlementAmountSum.compareTo(f.getReceivedAmountCNY()
                .multiply(collectionClaimErrorRangeUpperLimit)) > 0) {
            throw new ServiceException(FmsErrorCode.CLAIM_AMOUNT_EXCESS_OF_TOTAL_AMOUNT);
        }
        //判断结汇总金额与到账人民币金额误差是否超过下线
        if (exchangeSettlementAmountSum.compareTo(f.getReceivedAmountCNY()
                .multiply(collectionClaimErrorRangeFloor)) < 0) {
            throw new ServiceException(FmsErrorCode.CLAIM_AMOUNT_DEFICIENCY_TOTAL_AMOUNT);
        }
        //单据状态修改为已完成
        f.setOrderStatus(BizOrderStatusEnum.COMPLETED.getValue());
        f.setSubmitTime(new Date());
        f.setSubmitBy(user.getUserId());
        f.setSubmitName(user.getRealName());
        f.setIsAbnormal(Boolean.FALSE);
        updateById(f);
        filingMaterialTriggerService.syncDocuments(FilingMaterialTypeEnum.RECEIPT_VOUCHER,
                List.of(f.getOrderId()), f.getOrgId());

        //删除溯源关系
        orderTraceService.delete(id);
        //添加新溯源关系
        insertTrace(id, f, allRelateList);
        //关联单据修改后，备注信息的重新绑定
        wmsOrderRemarkService.updateRemarkAfterOrderUpdateRelationOrders(f.getOrderId(), f.getOrderCode(), f.getOrderType());
        ErpService erpService = (ErpService) erpServiceFactory.getErpService(PvEnum.parseValue(user.getPvId()).name());
        String erpHandler = erpService.getClass().getSimpleName();
        log.info("收款认领单开始回写关联订单，claimId={}，pvId={}，handler={}", id, user.getPvId(), erpHandler);
        erpService.claimDown(id);
        log.info("收款认领单关联订单回写处理完成，claimId={}，pvId={}，handler={}", id, user.getPvId(), erpHandler);
        return BaseResult.ofSuccess();
    }

    private void insertTrace(Long id, FmsCollectionClaim f, List<FmsCollectionClaimRelate> relatedList) {
        Collection<WmsOrderTrace> traces =
                CollUtil.trans(relatedList,
                        productListVo -> {
                            WmsOrderTrace trace =
                                    new WmsOrderTrace();
                            trace.setOrderId(id);
                            trace.setOrderCode(f.getOrderCode());
                            trace.setPreOrderId(productListVo.getRelatedOrderId());
                            trace.setOrderType(BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue());
                            return trace;
                        });
        if (CollUtil.isEmpty(traces)) {
            // 没有关联订单（新建即未关联、编辑时清空关联、或销售订单撤回后解除关联）时，
            // 补写一条「单据自身」的溯源记录（pre_order_id = 0，自身作为根节点），
            // 否则「关联单据」全景图/列表查不到任何节点，页面会空白
            traces = CollUtil.newArrayList(buildSelfTrace(f));
        }
        orderTraceService.insertBatch(CollUtil.newArrayList(traces));
    }

    /**
     * 构建「单据自身」的溯源节点（pre_order_id = 0，自身即根节点）
     *
     * @param claim 收款认领单
     * @return 溯源记录
     */
    private WmsOrderTrace buildSelfTrace(FmsCollectionClaim claim) {
        WmsOrderTrace selfTrace = new WmsOrderTrace();
        selfTrace.setOrderId(claim.getOrderId());
        selfTrace.setOrderCode(claim.getOrderCode());
        selfTrace.setPreOrderId(NumberConstants.LONG_ZERO);
        selfTrace.setOrderType(BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue());
        selfTrace.setTraceTime(System.currentTimeMillis());
        selfTrace.setOrgId(claim.getOrgId());
        return selfTrace;
    }

    public void pushMsgToSaleAndPurchase(Long id,
                                         List<FmsCollectionClaimRelate> upsertRelateList,
                                         Map<Long, Integer> receiptStateMap) {
        try {
            // 每个销售订单都要进行消息推送，关联了几个单子推送几条消息
            // 获取销售订单对应的采购订单信息
            Set<Long> saleOrderIds = upsertRelateList.stream().map(FmsCollectionClaimRelate::getRelatedOrderId)
                    .collect(Collectors.toSet());
            List<BizSupplyPlanBase> supplyPlanBases = supplyPlanService
                    .list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                            .ne(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue())
                            .in(BizSupplyPlanBase::getSourceOrderId, saleOrderIds));
            upsertRelateList.forEach(i -> {
                MessagePushParam messagePushParam = new MessagePushParam();
                messagePushParam.setToIds(Collections.singleton(i.getSourceOrderCreateBy()));
                MessageBodyParam messageBodyParam = new MessageBodyParam();
                messageBodyParam.setContentParams(new Object[]{getSaleCollectionNoticeBillNameParam(i.getSourceOrderType()),
                        i.getSourceOrderCode(), getCollectionStatusI18nParam(receiptStateMap.get(i.getRelatedOrderId()))});
                messagePushParam.setBodyParam(messageBodyParam);
                messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(i.getRelatedOrderId(),
                        BizSourceBillTypeEnum.getByValue(i.getSourceOrderType()), i.getSourceOrderCode(), i.getSourceOrderCreateBy()));
                MessagePushUtil
                        .syncPushMessage(MessageKeyEnum.COLLECTION_CLAIM_FORM_SALE_COLLECTION_NOTICE, messagePushParam);
            });
            if (CollUtil.isNotEmpty(supplyPlanBases)) {
                MessagePushParam messagePushParam = new MessagePushParam();
                List<BizPurchaseOrderBase> purchaseOrderList = purchaseOrderService
                        .list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                                .in(BizPurchaseOrderBase::getSaleOrderId, saleOrderIds));
                Map<Long, List<BizPurchaseOrderBase>> purchaseMap = purchaseOrderList.stream().collect(Collectors.groupingBy(BizPurchaseOrderBase::getSourceOrderId));
                supplyPlanBases.forEach(i -> {
                    List<BizPurchaseOrderBase> purchaseOrderBases = purchaseMap.get(i.getId());
                    MessageBodyParam messageBodyParam = new MessageBodyParam();
                    messagePushParam.setToIds(Collections.singleton(i.getCreateBy()));
                    Integer collectionStatus = receiptStateMap.get(i.getSourceOrderId());
                    String receiptState = "";
                    // 消息体占位符
                    if (Objects.nonNull(collectionStatus)) {
                        receiptState = getCollectionStatusI18nParam(collectionStatus);
                    }
                    Object[] contentParams = {i.getCode(), i.getSourceOrderCode(), receiptState, ""};
                    List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
                    messageJumpParamVos.add(new MessageJumpParamVo(i.getId(),
                            BizSourceBillTypeEnum.SUPPLY_PLAN.getValue(), i.getCode(), i.getCreateBy()));
                    messageJumpParamVos.add(new MessageJumpParamVo(i.getSourceOrderId(),
                            i.getSourceOrderType(), i.getSourceOrderCode(), i.getCreateBy()));
                    MessageKeyEnum keyEnum = MessageKeyEnum.COLLECTION_CLAIM_FORM_SUPPLY_COLLECTION_NOTICE;
                    if (CollUtil.isNotEmpty(purchaseOrderBases)) {
                        contentParams[3] = CharSequenceUtil.join(StrPool.COMMA, purchaseOrderBases.stream().map(BizPurchaseOrderBase::getOrderCode).collect(Collectors.toList()));
                        for (BizPurchaseOrderBase purchaseOrderBase : purchaseOrderBases) {
                            messageJumpParamVos.add(new MessageJumpParamVo(purchaseOrderBase.getOrderId(),
                                    BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), purchaseOrderBase.getOrderCode(), purchaseOrderBase.getCreateBy()));
                        }
                        keyEnum = MessageKeyEnum.COLLECTION_CLAIM_FORM_PURCHASE_COLLECTION_NOTICE;
                    }
                    messageBodyParam.setContentParams(contentParams);
                    messagePushParam.setBodyParam(messageBodyParam);
                    messagePushParam.setMessageJumpParamVos(messageJumpParamVos);
                    MessagePushUtil.syncPushMessage(keyEnum,
                            messagePushParam);
                });
            }
        } catch (Exception e) {
            log.error(">>>  给收款认领单相关销售、供货采购人员推送消息失败：id[{}], 错误信息：{} >>>", id, e.toString());
        }
    }

    /**
     * 电商单据沿用实际单据名，其他销售单据保持原“销售订单”口径。
     */
    private String getSaleCollectionNoticeBillNameParam(Integer sourceOrderType) {
        if (Objects.equals(sourceOrderType, BizSourceBillTypeEnum.ONLINE_ORDER.getValue())
                || Objects.equals(sourceOrderType, BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue())) {
            return CommonI18nParamUtil.getCurlyBracesParam(sourceOrderType);
        }
        return CommonI18nParamUtil.getCurlyBracesParam("menu.SALES_ORDER");
    }

    /**
     * 收款状态按国际化占位符传递，避免消息模板中英文混用。
     */
    private String getCollectionStatusI18nParam(Integer collectionStatus) {
        String i18nKey = BizOrderCollectionStatusEnum.getI18nKeyByValue(collectionStatus);
        if (CharSequenceUtil.isBlank(i18nKey)) {
            return StrUtil.EMPTY;
        }
        return CommonI18nParamUtil.getCurlyBracesParam(i18nKey);
    }

    @Transactional(rollbackFor = Exception.class)
    public void downstreamHandle(FmsCollectionClaim claim,
                                 List<FmsCollectionClaimRelate> relatedList) {
        log.info("claim downstreamHandle, data:{}, relatedList:[{}]", claim, relatedList);
        if (relatedList.stream().anyMatch(r -> Objects.isNull(r.getRealIncomeAmount()))) {
            foreignExchangeToBillService.generateForeignExchangeToBill(claim, relatedList);
        } else {
            FmsCollectionConvertVo fmsCollectionConvert = new FmsCollectionConvertVo();
            FmsCollectionConvertVo.FmsReceivedClaim fmsReceivedClaim = new FmsCollectionConvertVo.FmsReceivedClaim();
            BeanUtil.copyProperties(claim, fmsReceivedClaim);
            fmsReceivedClaim.setSourceBillId(claim.getOrderId());
            Collection<FmsCollectionConvertVo.FmsReceivedClaimRelate> fmsReceivedClaimRelates =
                    CollUtil.trans(relatedList,
                            productListVo -> {
                                FmsCollectionConvertVo.FmsReceivedClaimRelate product =
                                        new FmsCollectionConvertVo.FmsReceivedClaimRelate();
                                BeanUtil.copyProperties(productListVo, product);
                                return product;
                            });
            fmsCollectionConvert.setClaim(fmsReceivedClaim);
            fmsCollectionConvert.setRelates(CollUtil.newArrayList(fmsReceivedClaimRelates));
            collectionService.claimGenerateCollection(fmsCollectionConvert);
        }

        // 根据系统配置生成 销项发票
        List<FmsCollectionClaimRelate> domesticOrderRelates = relatedList.stream().filter(item -> item.getSourceOrderType().equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())).toList();
        if (CollUtil.isNotEmpty(domesticOrderRelates)) {
            SysParamSetting autoStartParamSetting = sysParamSettingMapper.getByParamKeyAndOrgId(
                    SysParamKeyEnum.DOMESTIC_OUTBOUND_SHEET_COMPLETED.getParamKey(), claim.getOrgId());
            if (ObjectUtil.isNotNull(autoStartParamSetting) && Boolean.TRUE.equals(Boolean.valueOf(autoStartParamSetting.getParamValue()))) {
                for (FmsCollectionClaimRelate domesticOrderRelate : domesticOrderRelates) {
                    // 生成销项发票
                    fmsOutputInvoiceService.generateOutputInvoiceFromSystemSetting(domesticOrderRelate.getRelatedOrderId(), domesticOrderRelate.getSourceOrderType(),
                            claim.getOrderId(), BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue(),
                            claim.getOrderCode(), claim.getCreateName());
                }
            }
        }
        List<FmsCollectionClaimRelate> exportOrderRelates = relatedList.stream().filter(item -> item.getSourceOrderType().equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())).toList();
        if (CollUtil.isNotEmpty(exportOrderRelates)) {
            SysParamSetting autoStartParamSetting = sysParamSettingMapper.getByParamKeyAndOrgId(
                    SysParamKeyEnum.EXPORT_OUTBOUND_SHEET_COMPLETED.getParamKey(), claim.getOrgId());
            if (ObjectUtil.isNotNull(autoStartParamSetting) && Boolean.TRUE.equals(Boolean.valueOf(autoStartParamSetting.getParamValue()))) {
                for (FmsCollectionClaimRelate exportOrderRelate : exportOrderRelates) {
                    // 生成销项发票
                    fmsOutputInvoiceService.generateOutputInvoiceFromSystemSetting(exportOrderRelate.getRelatedOrderId(), exportOrderRelate.getSourceOrderType(),
                            claim.getOrderId(), BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue(),
                            claim.getOrderCode(), claim.getCreateName());
                }
            }
        }
    }

    /**
     * 按关联单据类型回写收款状态，并按当前版本策略联动销售订单状态。
     *
     * @param claim 已提交的收款认领单
     * @param relatedList 收款认领关联单据
     * @param receiptStateMap 回写后的关联单据收款状态
     * @param updateSaleOrderStatus 是否联动更新销售订单状态
     */
    public void handleSaleOrder(FmsCollectionClaim claim,
                                List<FmsCollectionClaimRelate> relatedList,
                                Map<Long, Integer> receiptStateMap, boolean updateSaleOrderStatus) {
        // 1. 按来源单据类型分组，保留认领单和版本策略上下文
        log.info("收款认领单开始同步关联单据，claimId={}，claimCode={}，relatedCount={}，updateSaleOrderStatus={}",
                claim.getOrderId(), claim.getOrderCode(), relatedList.size(), updateSaleOrderStatus);
        Map<Integer, List<FmsCollectionClaimRelate>> relateMap = relatedList.stream()
                .collect(Collectors.groupingBy(FmsCollectionClaimRelate::getSourceOrderType));
        //  2023/6/28 内出口业务处理
        List<OrderPriceTransmissionVo> transmissionVos = CollUtil.newArrayList();
        // 2. 逐类回写关联订单收款状态并记录处理结果
        List<FmsCollectionClaimRelate> exportList = relateMap.get(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        if (CollUtil.isNotEmpty(exportList)) {
            log.info("收款认领单同步出口订单收款状态，claimId={}，orderIds={}，updateSaleOrderStatus={}",
                    claim.getOrderId(), exportList.stream().map(FmsCollectionClaimRelate::getRelatedOrderId).toList(),
                    updateSaleOrderStatus);
            exportList.forEach(r -> transmissionVos.add(buildTransmissionVo(claim, r)));
            List<StatTimeOrderCollection> statTimeCollections = fillStatTimeOrderInfo(claim, exportList);
            exportOrderProcessService.receiptStatus(transmissionVos, statTimeCollections, receiptStateMap, updateSaleOrderStatus);
            log.info("收款认领单出口订单收款状态处理完成，claimId={}，orderIds={}", claim.getOrderId(),
                    exportList.stream().map(FmsCollectionClaimRelate::getRelatedOrderId).toList());
        }
        transmissionVos.clear();
        //  2023/6/28 内销业务处理
        List<FmsCollectionClaimRelate> demesticList = relateMap.get(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        if (CollUtil.isNotEmpty(demesticList)) {
            log.info("收款认领单同步内销订单收款状态，claimId={}，orderIds={}，updateSaleOrderStatus={}",
                    claim.getOrderId(), demesticList.stream().map(FmsCollectionClaimRelate::getRelatedOrderId).toList(),
                    updateSaleOrderStatus);
            demesticList.forEach(r -> transmissionVos.add(buildTransmissionVo(claim, r)));
            //构建
            List<StatTimeOrderCollection> statTimeCollections = fillStatTimeOrderInfo(claim, demesticList);
            domesticOrderProcessService.updateReceiptStatus(transmissionVos, statTimeCollections, receiptStateMap, updateSaleOrderStatus);
            log.info("收款认领单内销订单收款状态处理完成，claimId={}，orderIds={}", claim.getOrderId(),
                    demesticList.stream().map(FmsCollectionClaimRelate::getRelatedOrderId).toList());
        }
        transmissionVos.clear();
        List<FmsCollectionClaimRelate> crossBorderList = relateMap.get(BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue());
        if (CollUtil.isNotEmpty(crossBorderList)) {
            crossBorderList.forEach(r -> transmissionVos.add(buildTransmissionVo(claim, r)));
            List<StatTimeOrderCollection> statTimeCollections = fillStatTimeOrderInfo(claim, crossBorderList);
            bizEcommerceOrderReceiptService.updateReceiptStatus(BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue(),
                    transmissionVos, statTimeCollections, receiptStateMap, updateSaleOrderStatus);
        }
        transmissionVos.clear();
        List<FmsCollectionClaimRelate> onlineList = relateMap.get(BizSourceBillTypeEnum.ONLINE_ORDER.getValue());
        if (CollUtil.isNotEmpty(onlineList)) {
            onlineList.forEach(r -> transmissionVos.add(buildTransmissionVo(claim, r)));
            List<StatTimeOrderCollection> statTimeCollections = fillStatTimeOrderInfo(claim, onlineList);
            bizEcommerceOrderReceiptService.updateReceiptStatus(BizSourceBillTypeEnum.ONLINE_ORDER.getValue(),
                    transmissionVos, statTimeCollections, receiptStateMap, updateSaleOrderStatus);
        }
        // 售后服务单 收款状态回填
        transmissionVos.clear();
        List<FmsCollectionClaimRelate> afterSaleList = relateMap.get(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue());
        if (CollUtil.isNotEmpty(afterSaleList)) {
            afterSaleList.forEach(r -> transmissionVos.add(buildTransmissionVo(claim, r)));
            List<StatTimeOrderCollection> statTimeCollections = fillStatTimeOrderInfo(claim, afterSaleList);
            bizAfterSalesOrderService.updateReceiptStatus(transmissionVos, statTimeCollections, receiptStateMap);
        }

    }

    private OrderPriceTransmissionVo buildTransmissionVo(FmsCollectionClaim claim, FmsCollectionClaimRelate claimRelate) {
        OrderPriceTransmissionVo transmissionVo = new OrderPriceTransmissionVo();
        transmissionVo.setId(claimRelate.getRelatedOrderId());
        transmissionVo.setPrice(claimRelate.getClaimAmount());
        transmissionVo.setClaimantId(claimRelate.getClaimantId());
        transmissionVo.setSubmitTime(claim.getSubmitTime());
        transmissionVo.setReceiveDate(claim.getReceiveDate());
        transmissionVo.setExchangeSettlementAmount(claimRelate.getExchangeSettlementAmount());
        return transmissionVo;
    }

    private List<StatTimeOrderCollection> fillStatTimeOrderInfo(FmsCollectionClaim collectionClaim,
                                                                List<FmsCollectionClaimRelate> saleList) {
        List<StatTimeOrderCollection> targetList = new ArrayList<>(saleList.size());
        SecurityUserInfo user = SecurityUtil.getUser();
        for (FmsCollectionClaimRelate claimRelate : saleList) {
            StatTimeOrderCollection statTimeOrderCollection = new StatTimeOrderCollection();
            statTimeOrderCollection.setUserId(claimRelate.getClaimantId());
            statTimeOrderCollection.setUserName(claimRelate.getClaimantName());
            statTimeOrderCollection.setSaleOrderId(claimRelate.getRelatedOrderId());
            statTimeOrderCollection.setSaleOrderCode(claimRelate.getSourceOrderCode());
            statTimeOrderCollection.setSaleOrderType(claimRelate.getSourceOrderType());
            statTimeOrderCollection.setSaleOrderCreateBy(claimRelate.getSourceOrderCreateBy());
            statTimeOrderCollection.setSaleOrderCreateName(claimRelate.getSourceOrderCreateName());
            statTimeOrderCollection.setSaleOrderCustomerId(claimRelate.getCustomerId());
            statTimeOrderCollection.setOriginalCustomerId(claimRelate.getOriginalCustomerId());
            statTimeOrderCollection.setSaleOrderCustomerName(claimRelate.getCustomerName());
            if (claimRelate.getSourceOrderType().equals(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
                statTimeOrderCollection.setSourceTrueSaleOrderId(claimRelate.getSourceTrueSaleOrderId());
                statTimeOrderCollection.setSourceTrueSaleOrderType(claimRelate.getSourceTrueSaleOrderType());
            }
            statTimeOrderCollection.setCountryName(claimRelate.getCountryName());
            statTimeOrderCollection.setRemittanceAmount(claimRelate.getRemittanceAmount());
            statTimeOrderCollection.setCurrencyName(claimRelate.getCurrencyName());
            statTimeOrderCollection.setArrivalAmount(claimRelate.getExchangeSettlementAmount());
            statTimeOrderCollection.setStandardCurrencyName(claimRelate.getStandardCurrencyName());
            statTimeOrderCollection.setCollectionClaimOrderDate(collectionClaim.getOrderDate());
            statTimeOrderCollection.setCollectionClaimOrderId(collectionClaim.getOrderId());
            statTimeOrderCollection.setCollectionClaimOrderCode(collectionClaim.getOrderCode());
            statTimeOrderCollection.setReceiveDate(collectionClaim.getReceiveDate());
            statTimeOrderCollection.setSubmitTime(collectionClaim.getSubmitTime());
            statTimeOrderCollection.setCreateTime(new Date());
            statTimeOrderCollection.setTenantId(user.getTenantId());
            statTimeOrderCollection.setOrgId(user.getOrgId());
            statTimeOrderCollection.setIsCancel(BizOrderIsCancelEnum.NORMAL.getValue());
            targetList.add(statTimeOrderCollection);
        }
        return targetList;
    }


    /**
     * 发布收款认领单(只能单个发布)
     *
     * @param id       主键
     * @param upsertVo 入参实体
     * @return 提交的订单数
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsCollectionClaim.class, ids = "#id", statusColumn = "order_status")
    public BaseResult<Object> publish(Long id, FmsCollectionClaimUpsertVo upsertVo) {
        log.info("claim publish, id:{}, upsertVo:{}", id, upsertVo);
        if (Objects.isNull(id) || Objects.equals(id, NumberConstants.LONG_ZERO)) {
            BaseResult<FmsCollectionClaim> insert = insert(upsertVo);
            if (!insert.isSuccess()) {
                return BaseResult.ofFail(insert.getCode(), insert.getMsg());
            }
            id = insert.getData().getOrderId();
            upsertVo.getCollectionClaim().setOrderCode(insert.getData().getOrderCode());
        } else {
            BaseResult<Object> edit = edit(id, upsertVo);
            if (!edit.isSuccess()) {
                return BaseResult.ofFail(edit.getCode(), edit.getMsg());
            }
        }
        FmsCollectionClaim f = baseMapper.selectById(id);
        claimCheck(upsertVo.getCollectionClaim(), f);
        List<FmsCollectionClaimRelate> relatedList = upsertVo.getRelatedList();
        //单据状态修改为待认领
        if (!Objects.equals(f.getOrderStatus(), BizOrderStatusEnum.CLAIMED.getValue())) {
            f.setOrderStatus(BizOrderStatusEnum.TO_CLAIM.getValue());
            // 2023/5/31 如果有关联单据，直接发给源制单人，待办事项，
            //  点击弹出单据，选择”收款认领或取消认领“，源制单人点击”取消认领“，单据发布到认领公告；√
            //  如果源制单人点击”收款认领“，自动修改对应单据认领人；点击收款认领，必须选择关联单据后操作；√
            //  如果没有关联单据，发布到认领公告，等待收款认领；√
            pushWaitClaimMessage(id, upsertVo.getCollectionClaim(), relatedList);
        }
        f.setIsPublish(Boolean.TRUE);
        updateById(f);
        return BaseResult.ofSuccess(CommonErrorCode.PUBLISHED_SUCCESSFULLY);

    }

    private void claimCheck(FmsCollectionClaimVo collectionClaim, FmsCollectionClaim f) {
        //  2023/6/7 销售制的单子不能发送认领
        if (Objects.equals(collectionClaim.getArrivalAmount(), BigDecimal.ZERO)) {
            throw new ServiceException(FmsErrorCode.ARRIVAL_AMOUNT_CAN_NOT_ZERO);
        }
        List<String> userPermission = userRoleService.queryUserPermissionMenuByUserId(f.getOrgId(), f.getCreateBy());
        if (userPermission.stream().noneMatch(up ->
                Objects.equals(up, PermissionPrefixConstants.FMS_CLAIM_SUBMIT_PERMISSION))) {
            throw new ServiceException(FmsErrorCode.SALE_CREATE_FORBID_PUBLISH);
        }
    }

    private void pushWaitClaimMessage(Long id, FmsCollectionClaimVo claim, List<FmsCollectionClaimRelate> relatedList) {
        log.info("claim pushMessage, id:{}, claim:{}", id, claim);
        if (CollUtil.isNotEmpty(relatedList)) {
            Set<Long> toIds = relatedList.stream()
                    .map(FmsCollectionClaimRelate::getSourceOrderCreateBy)
                    .filter(Objects::nonNull).collect(Collectors.toSet());
            Object[] contentParams = {claim.getOrderCode()};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(toIds);
            pushParam.setBodyParam(bodyParam);
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(id, BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM, claim.getOrderCode(), claim.getCreateBy()));
            MessagePushUtil.syncPushMessage(MessageKeyEnum.COLLECTION_CLAIM_MSG, pushParam);
        }
    }

    /**
     * 收款未完成的销售订单列表
     *
     * @param reqVo 入参
     * @return 收款未完成的销售订单列表
     */
    public Page<FmsSaleListVo> getSaleList(FmsClaimSelOrderReqVo reqVo) {
        log.info("claim getSaleList, reqVo:{}", reqVo.toString());
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (Objects.nonNull(reqVo.getOrderDateStart())) {
            reqVo.setOrderDateStart(DateUtil.beginOfDay(reqVo.getOrderDateStart()));
        }
        if (Objects.nonNull(reqVo.getOrderDateEnd())) {
            reqVo.setOrderDateEnd(DateUtil.endOfDay(reqVo.getOrderDateEnd()));
        }
        Page<FmsSaleListVo> salePage = baseMapper.getSaleList(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        List<FmsSaleListVo> records = salePage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return salePage;
        }
        Set<Long> saleIds = records.stream().map(FmsSaleListVo::getRelatedOrderId).collect(Collectors.toSet());
        //  获取未收金额，利用本订单关联的收款单累计实收金额查询
        Map<Long, FmsCollectionClaimRelate> historicalRelateMap = collectionClaimRelateService.getHistoricalRelateMap(saleIds);
        // 可认领人=源制单人+源协作人+源创建人
        Map<Long, SysUserListVo> userMap = getClaimantMap(records);
        records.forEach(s -> {
            FmsCollectionClaimRelate relateHistorical = historicalRelateMap.get(s.getRelatedOrderId());
            BigDecimal unreceivedAmount = s.getOrderAmount();
            if (Objects.nonNull(relateHistorical)) {
                s.setReceivedAmount(relateHistorical.getRemittanceAmount().add(relateHistorical.getForeignExchangeCollectionFee()));
                unreceivedAmount = s.getOrderAmount().subtract(s.getReceivedAmount());
            } else {
                s.setReceivedAmount(BigDecimal.ZERO);
            }
            s.setUnreceivedAmount(unreceivedAmount.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : unreceivedAmount);
            if (!Objects.equals(s.getSourceCreateBy(), CommonConstants.SYSTEM_BY)
                    && userMap.containsKey(s.getSourceCreateBy())) {
                s.getClaimantList().add(userMap.get(s.getSourceCreateBy()));
            }
            if (s.getClaimantList().stream().filter(Objects::nonNull).noneMatch(u -> u.getUserId().equals(s.getSourceOrderCooperationBy()))
                    && !Objects.equals(s.getSourceOrderCooperationBy(), CommonConstants.ZERO_LONG)
                    && Objects.nonNull(s.getSourceOrderCooperationBy())
                    && userMap.containsKey(s.getSourceOrderCooperationBy())) {
                s.getClaimantList().add(userMap.get(s.getSourceOrderCooperationBy()));
            }
            if (s.getClaimantList().stream().filter(Objects::nonNull).noneMatch(u -> u.getUserId().equals(s.getSourceOrderCreateBy()))
                    && !Objects.equals(s.getSourceOrderCreateBy(), CommonConstants.SYSTEM_BY)
                    && Objects.nonNull(s.getSourceOrderCreateBy())
                    && userMap.containsKey(s.getSourceOrderCreateBy())) {
                s.getClaimantList().add(userMap.get(s.getSourceOrderCreateBy()));
            }
            if (s.getClaimantList().stream().filter(Objects::nonNull).noneMatch(u -> u.getUserId().equals(user.getUserId()))) {
                s.getClaimantList().add(BeanUtil.copyProperties(user, SysUserListVo.class));
            }
            if (s.getClaimantList().stream().filter(Objects::nonNull).noneMatch(u -> u.getUserId().equals(user.getOriginalUser().getUserId()))) {
                s.getClaimantList().add(BeanUtil.copyProperties(user.getOriginalUser(), SysUserListVo.class));
            }
        });
        return salePage;
    }

    @NotNull
    private Map<Long, SysUserListVo> getClaimantMap(List<FmsSaleListVo> records) {
        Set<Long> userIds = new HashSet<>();
        Set<Long> preparedIds = records.stream()
                .filter(r -> Objects.nonNull(r.getSourceOrderCreateBy())
                        && !Objects.equals(r.getSourceOrderCreateBy(), CommonConstants.SYSTEM_BY))
                .map(FmsSaleListVo::getSourceOrderCreateBy).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(preparedIds)) {
            userIds.addAll(preparedIds);
        }
        Set<Long> creatorIds = records.stream()
                .filter(r -> Objects.nonNull(r.getSourceCreateBy())
                        && !Objects.equals(r.getSourceCreateBy(), CommonConstants.SYSTEM_BY))
                .map(FmsSaleListVo::getSourceCreateBy).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(creatorIds)) {
            userIds.addAll(creatorIds);
        }
        Set<Long> coopIds = records.stream()
                .filter(r -> Objects.nonNull(r.getSourceOrderCooperationBy())
                        && !Objects.equals(r.getSourceOrderCooperationBy(), CommonConstants.ZERO_LONG))
                .map(FmsSaleListVo::getSourceOrderCooperationBy).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(coopIds)) {
            userIds.addAll(coopIds);
        }
        Set<SysUserListVo> userSet = userQueryService.getUserListVoByIds(userIds);
        return userSet.stream().collect(Collectors.toMap(SysUserListVo::getUserId, u -> u));
    }

    /**
     * 查询关联订单产品信息
     *
     * @param selVo 入参
     * @return 查询结果
     */
    public Page<BizSaleOrderProductPageVo> getSaleProductList(CrmOrderProductSelVo selVo) {
        log.info("claim getSaleProductList, selVo:{}", selVo);
        return crmOrderRecordsService.getSaleProductList(selVo);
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
        List<FmsCollectionClaim> manages = this.list(new LambdaQueryWrapper<FmsCollectionClaim>()
                .in(FmsCollectionClaim::getOrderId, ids));
        for (FmsCollectionClaim info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getOrderCode());
            model.setObjId(info.getOrderId());
            codes.add(model);
        }
        return codes;
    }

    public List<SysUserListVo> getSaleListCreateUsers() {
        return baseMapper.getSaleListCreateUsers(SecurityUtil.getUser().getOrgId(), new PermissionParamVo());
    }

    public List<DownListVo> getSaleListCustomers() {
        return baseMapper.getSaleListCustomers(SecurityUtil.getUser().getOrgId(), new PermissionParamVo());
    }

    public List<String> getSaleListCountries() {
        return baseMapper.getSaleListCountries(SecurityUtil.getUser().getOrgId(), new PermissionParamVo());
    }

    public List<BizClaimAndArrivesInfosForSaleProfitDTO> selectClaimAndArrivesInfosBySaleId(List<Long> saleIds) {
        return baseMapper.selectClaimAndArrivesInfosBySaleId(saleIds);
    }

    public List<BizClaimAndArrivesInfosForSaleProfitDTO> selectReceiptAndArrivesInfosBySaleId(List<Long> saleIds) {
        return baseMapper.selectReceiptAndArrivesInfosBySaleId(saleIds);
    }

    public List<BizCollectionRecordTraceVo.CollectionClaimTraceVo> getCollectionClaimTraceVoBySaleOrderId(Long orderId, Integer orderType) {
        List<BizCollectionRecordTraceVo.CollectionClaimTraceVo> collectionClaimTraceVos = baseMapper.getCollectionClaimTraceVoBySaleOrderId(orderId, orderType);
        if (CollUtil.isNotEmpty(collectionClaimTraceVos)) {
            List<Long> fileIds = collectionClaimTraceVos.stream().map(BizCollectionRecordTraceVo.CollectionClaimTraceVo::getBankReceipt).toList();
            List<SysFile> sysFiles = sysFileService.selectUnDelFileByFileIds(fileIds);
            Map<Long, SysFile> fileMap = sysFiles.stream().collect(Collectors.toMap(SysFile::getFileId, p -> p));
            for (BizCollectionRecordTraceVo.CollectionClaimTraceVo collectionClaimTraceVo : collectionClaimTraceVos) {
                collectionClaimTraceVo.setBankReceiptFileVo(fileMap.get(collectionClaimTraceVo.getBankReceipt()));
            }

        }
        return collectionClaimTraceVos;
    }

    public List<BizCollectionRecordTraceVo.ForeignExchangeToBillTraceVo> getForeignTraceVoBySaleOrderId(Long orderId, Integer orderType) {
        return baseMapper.getForeignTraceVoBySaleOrderId(orderId, orderType);
    }

    public List<BizCollectionRecordTraceVo.CollectionTraceVo> getCollectionOrderTraceVoBySaleOrderId(Long orderId, Integer orderType) {
        return baseMapper.getCollectionOrderTraceVoBySaleOrderId(orderId, orderType);
    }

    @Transactional(rollbackFor = Exception.class)
    public void orderStatusHandle(List<FmsCollectionClaim> claims, List<Long> orderIds) {
        orderTraceService.delete(orderIds);
        List<FmsCollectionClaimRelate> allRelateList = collectionClaimRelateService.getAllRelateList(orderIds);
        BizSourceBillTypeEnum typeEnum = BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM;
        Map<Integer, String> statusI18nMap = i18nStatusConvert(typeEnum.getValue());
        List<MessagePushParam> msgParams = CollUtil.newArrayList();
        if (CollUtil.isEmpty(allRelateList)) {
            // 关联订单已全部解除（如销售订单逆向撤回）时，方法开头的 delete 会把溯源记录清空，
            // 此时需补一条「单据自身」的溯源记录（pre_order_id = 0，自身作为根节点），
            // 否则「关联单据」全景图/列表查不到任何节点，页面会整页空白
            List<WmsOrderTrace> selfTraces = new ArrayList<>();
            claims.forEach(c -> {
                Set<Long> toIds = new HashSet<>();
                Integer orderStatus = Boolean.TRUE.equals(c.getIsPublish()) ? BizOrderStatusEnum.TO_CLAIM.getValue() : BizOrderStatusEnum.UN_COMPLETED.getValue();
                if (!Objects.equals(orderStatus, c.getOrderStatus())) {
                    toIds.add(c.getCreateBy());
                    buildStatusMessage(c, toIds, typeEnum, statusI18nMap.get(c.getOrderStatus()), statusI18nMap.get(orderStatus), msgParams);
                    c.setOrderStatus(orderStatus);
                }
                c.setOrderCount(0);
                c.setClaimCount(0);
                c.setExchangeSettlementAmountSum(BigDecimal.ZERO);
                selfTraces.add(buildSelfTrace(c));
            });
            if (CollUtil.isNotEmpty(selfTraces)) {
                orderTraceService.insertBatch(selfTraces);
            }
        } else {
            Map<Long, List<FmsCollectionClaimRelate>> relateMap = allRelateList.stream().collect(Collectors.groupingBy(FmsCollectionClaimRelate::getOrderId));
            //获取结汇总金额与到账人民币金额误差范围下限
            BigDecimal lowerLimit = getCollectionClaimErrorRangeFloor();
            //获取结汇总金额与到账人民币金额误差范围上限
            BigDecimal upperLimit = getCollectionClaimErrorRangeUpperLimit();
            List<WmsOrderTrace> traces = new ArrayList<>();
            claims.forEach(c -> {
                Set<Long> toIds = new HashSet<>();
                List<FmsCollectionClaimRelate> relateList = relateMap.get(c.getOrderId());
                if (CollUtil.isEmpty(relateList)) {
                    Integer orderStatus = Boolean.TRUE.equals(c.getIsPublish()) ? BizOrderStatusEnum.TO_CLAIM.getValue() : BizOrderStatusEnum.UN_COMPLETED.getValue();
                    if (!Objects.equals(orderStatus, c.getOrderStatus())) {
                        toIds.add(c.getCreateBy());
                        buildStatusMessage(c, toIds, typeEnum, statusI18nMap.get(c.getOrderStatus()), statusI18nMap.get(orderStatus), msgParams);
                        c.setOrderStatus(orderStatus);
                    }
                    c.setOrderCount(0);
                    c.setClaimCount(0);
                    c.setExchangeSettlementAmountSum(BigDecimal.ZERO);
                } else {
                    c.setOrderCount(relateList.size());
                    c.setClaimCount(relateList.stream().filter(r -> Objects.nonNull(r.getClaimantId())).toList().size());
                    BigDecimal exchangeSettlementAmountSum = getExchangeSettlementAmountSum(relateList);
                    c.setExchangeSettlementAmountSum(exchangeSettlementAmountSum);
                    List<String> userPermission = userRoleService.queryUserPermissionMenuByUserId(c.getOrgId(), c.getCreateBy());
                    //财务制单
                    if (userPermission.stream().anyMatch(up ->
                            Objects.equals(up, PermissionPrefixConstants.FMS_CLAIM_SUBMIT_PERMISSION))) {
                        //认领进度100%且结汇总金额在到账金额的上下限之间则变为已认领，否则待认领
                        if (c.getClaimCount().equals(c.getOrderCount())
                                && NumberUtil.isIn(AmountUtil.divideSevenPlaces(exchangeSettlementAmountSum, c.getReceivedAmountCNY()),
                                lowerLimit, upperLimit)) {
                            c.setOrderStatus(BizOrderStatusEnum.CLAIMED.getValue());
                        } else {
                            Integer orderStatus = Boolean.TRUE.equals(c.getIsPublish()) ? BizOrderStatusEnum.TO_CLAIM.getValue() : BizOrderStatusEnum.UN_COMPLETED.getValue();
                            if (!Objects.equals(orderStatus, c.getOrderStatus())) {
                                toIds.add(c.getCreateBy());
                                buildStatusMessage(c, toIds, typeEnum, statusI18nMap.get(c.getOrderStatus()), statusI18nMap.get(orderStatus), msgParams);
                            }
                            c.setOrderStatus(orderStatus);
                        }
                    } else {
                        //销售制单，认领进度100%则变为已认领，否则未完成
                        if (c.getClaimCount().equals(c.getOrderCount())) {
                            c.setOrderStatus(BizOrderStatusEnum.CLAIMED.getValue());
                        } else {
                            toIds.add(c.getCreateBy());
                            toIds.addAll(new ArrayList<>(relateList.stream().map(FmsCollectionClaimRelate::getClaimantId).filter(Objects::nonNull).toList()));
                            buildStatusMessage(c, toIds,
                                    typeEnum, statusI18nMap.get(c.getOrderStatus()), statusI18nMap.get(BizOrderStatusEnum.UN_COMPLETED.getValue()), msgParams);
                            c.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
                        }
                    }
                    if (CollUtil.isNotEmpty(relateList)) {
                        Collection<WmsOrderTrace> relateTraces =
                                CollUtil.trans(relateList,
                                        r -> {
                                            WmsOrderTrace trace =
                                                    new WmsOrderTrace();
                                            trace.setOrderId(c.getOrderId());
                                            trace.setOrderCode(c.getOrderCode());
                                            trace.setPreOrderId(r.getRelatedOrderId());
                                            trace.setOrderType(BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue());
                                            return trace;
                                        });
                        traces.addAll(relateTraces);
                    }
                }
            });
            if (CollUtil.isNotEmpty(traces)) {
                orderTraceService.insertBatch(traces);
            }
        }
        updateBatchById(claims);
        claims.forEach(c -> wmsOrderRemarkService.updateRemarkAfterOrderUpdateRelationOrders(c.getOrderId(), c.getOrderCode(), c.getOrderType()));
        if (CollUtil.isNotEmpty(msgParams)) {
            msgParams.forEach(msgParam -> MessagePushUtil.syncPushMessage(MessageKeyEnum.CLAIM_STATUS_CHANGE_MSG, msgParam));
        }
    }

    private void buildStatusMessage(FmsCollectionClaim c, Set<Long> toIds, BizSourceBillTypeEnum typeEnum, String oldStatus, String newStatus, List<MessagePushParam> msgParams) {
        if (CollUtil.isNotEmpty(toIds)) {
            Object[] contentParams = {c.getOrderCode(), oldStatus, newStatus};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(toIds);
            pushParam.setBodyParam(bodyParam);
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(c.getOrderId(), typeEnum, c.getOrderCode(), c.getCreateBy()));
            msgParams.add(pushParam);
        }
    }

    private @NonNull Map<Integer, String> i18nStatusConvert(Integer type) {
        Locale locale = UserLocaleContextHolder.getLocale();
        Map<Integer, String> statusI18nMap = new HashMap<>();
        String toClaim = i18nConverter.convertConstant(BizOrderStatusEnum.getI18nKeyByValue(BizOrderStatusEnum.TO_CLAIM.getValue(),
                type), locale);
        statusI18nMap.put(BizOrderStatusEnum.TO_CLAIM.getValue(), toClaim);
        String unCompleted = i18nConverter.convertConstant(BizOrderStatusEnum.getI18nKeyByValue(BizOrderStatusEnum.UN_COMPLETED.getValue(),
                type), locale);
        statusI18nMap.put(BizOrderStatusEnum.UN_COMPLETED.getValue(), unCompleted);
        String claim = i18nConverter.convertConstant(BizOrderStatusEnum.getI18nKeyByValue(BizOrderStatusEnum.CLAIMED.getValue(),
                type), locale);
        statusI18nMap.put(BizOrderStatusEnum.CLAIMED.getValue(), claim);
        return statusI18nMap;
    }

/**
 * 根据销售订单ID和类型获取关联的收款认领单
 *
 * @param saleOrderId 销售订单ID，用于查询关联的索赔记录
 * @param saleOrderType 销售订单类型，用于筛选特定类型的订单关联索赔
 * @return 返回FmsOutputInvoiceReceiveRecordVo列表，包含与指定销售订单相关的索赔记录信息
 */
    public List<FmsOutputInvoiceReceiveRecordVo> getRelClaimBySaleOrderIds(Long saleOrderId, Integer saleOrderType) {
    // 调用基础数据访问层的方法，获取与指定销售订单ID和类型相关的索赔记录
        return baseMapper.getRelClaimBySaleOrderIds(saleOrderId, saleOrderType);
    }

    public List<FmsOutputInvoiceReceiveRecordVo> getRelClaimByOutputInvoices(List<FmsOutputInvoice> fmsOutputInvoices) {
        return baseMapper.getRelClaimByOutputInvoices(fmsOutputInvoices);
    }
}
