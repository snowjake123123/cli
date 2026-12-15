package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizOrderLockService;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.fms.dao.FmsCollectionMapper;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.vo.req.FmsCollectionConvertVo;
import com.huake.erp.fms.vo.req.FmsCollectionPageReqVo;
import com.huake.erp.fms.vo.req.FmsCollectionUpsertVo;
import com.huake.erp.fms.vo.resp.FmsCollectionClaimVo;
import com.huake.erp.fms.vo.resp.FmsCollectionDetailVo;
import com.huake.erp.fms.vo.resp.FmsCollectionPageRespVo;
import com.huake.erp.fms.vo.resp.FmsCollectionPrintVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DownListTypeVo;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 收款单服务类
 *
 * @author heyangyang
 * @since 2023-06-01
 */
@Service
@Slf4j
@PrintTemplateData(billType = SysRuleBillCodeEnum.COLLECTION_SHEET, dataCode = "collection")
public class FmsCollectionService extends ServiceImpl<FmsCollectionMapper, FmsCollectionClaim>
        implements IBizPrintService {
    @Resource
    private FmsCollectionClaimRelateService fmsCollectionClaimRelateService;
    @Resource
    private FmsCollectionAmountService collectionAmountService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private BizOrderLockService orderLockService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        FmsCollectionClaim orderBase = baseMapper.selectById(orderId);
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(orderBase.getOrderCode());
        return vo;
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<FmsCollectionDetailVo> detail = detail(orderId);
        if (!detail.isSuccess()) {
            return null;
        }
        FmsCollectionDetailVo data = detail.getData();
        FmsCollectionPrintVo printVo = new FmsCollectionPrintVo();
        printVo.setFormId(orderId);
        printVo.setPrintUserId(data.getCollectionClaim().getCreateBy());
        FmsCollectionPrintVo.PrintBaseInfo printBaseInfo = new FmsCollectionPrintVo.PrintBaseInfo();
        BeanUtil.copyProperties(data.getCollectionClaim(), printBaseInfo);
        List<FmsCollectionPrintVo.PrintSourceOrderInfo> orderInfos =
                BeanUtil.copyToList(data.getRelatedList(), FmsCollectionPrintVo.PrintSourceOrderInfo.class);
        printVo.setBase(printBaseInfo);
        printVo.setOrderInfos(orderInfos);
        return printVo;

    }

    /**
     * 分页查询收款单
     *
     * @param collectionPageReqVo 查询条件
     * @return 收款单分页数据
     */
    public BaseResult<Page<FmsCollectionPageRespVo>> page(FmsCollectionPageReqVo collectionPageReqVo) {
        collectionPageReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        collectionPageReqVo.setOrderType(BizSourceBillTypeEnum.RECEIPT.getValue());

        Page<FmsCollectionPageRespVo> page = new Page<>(collectionPageReqVo.getPageNum(),
                collectionPageReqVo.getPageSize());
        Page<FmsCollectionPageRespVo> pageResult;
        if (CollUtil.isEmpty(collectionPageReqVo.getOrderIdList())) {
            pageResult = baseMapper.page(page, collectionPageReqVo);
        } else {
            pageResult = baseMapper.page(collectionPageReqVo, page);
        }
        return BaseResult.ofSuccess(pageResult);
    }

    /**
     * 新增收款单
     *
     * @param upsertVo 入参
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(FmsCollectionUpsertVo upsertVo) {
        if (upsertVo.getRelates() == null || upsertVo.getRelates().size() != NumberConstants.ONE) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_RELATE_NUMBER_ERROR);
        }
        FmsCollectionClaim claim = getClaim(upsertVo.getClaim());
        List<FmsCollectionUpsertVo.Relate> relates = upsertVo.getRelates();
        // 到账派生金额由服务端计算，人工实收和手续费仍按本位币录入。
        collectionAmountService.prepareReceipt(claim, null);
        // 汇总金额
        summaryData(claim, relates);
        // 新增收款单
        save(claim);

        FmsCollectionUpsertVo.Relate relate = relates.get(0);
        FmsCollectionClaimRelate claimRelate = new FmsCollectionClaimRelate();
        BeanUtil.copyProperties(relate, claimRelate);
        claimRelate.setOrderId(claim.getOrderId());
        collectionAmountService.stampBaseCurrency(Collections.singletonList(claimRelate));
        fmsCollectionClaimRelateService.save(claimRelate);
        upsertVo.getClaim().setOrderId(claim.getOrderId());
        // 生成订单追溯信息
        orderTraceService.insert(BizSourceBillTypeEnum.RECEIPT, claim.getOrderId(),
                claim.getOrderCode(), null);
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(claim.getOrderId(), claim.getOrderCode(), upsertVo.getWmsOrderRemark());
        return BaseResult.ofSuccess(claim);
    }

    /**
     * 收款单-编辑
     *
     * @param upsertVo 编辑的数据
     * @param submit   是否提交操作
     * @return 是否编辑成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(FmsCollectionUpsertVo upsertVo, boolean submit) {
        BaseResult<Object> result = checkData(upsertVo, submit);
        if (Objects.nonNull(result)) {
            return result;
        }

        FmsCollectionClaim before = getById(upsertVo.getClaim().getOrderId());
        FmsCollectionClaim claim = BeanUtil.toBean(before, FmsCollectionClaim.class);
        BeanUtil.copyProperties(upsertVo.getClaim(), claim);
        // 付款名称（客户名称）兜底：防止客户掉公海后名称被空值覆盖
        fillPaymentNameIfBlank(claim);
        List<FmsCollectionUpsertVo.Relate> relates = upsertVo.getRelates();
        // 到账派生金额由服务端计算，人工实收和手续费仍按本位币录入。
        claim.setOrgId(before.getOrgId());
        claim.setTenantId(before.getTenantId());
        collectionAmountService.prepareReceipt(claim, before);
        // 汇总金额
        summaryData(claim, relates);
        // 新增收款单
        updateById(claim);

        // 更新关联订单数据
        List<FmsCollectionClaimRelate> relateUpdateBatch = getRelate(upsertVo.getRelates());
        fmsCollectionClaimRelateService.updateBatchById(relateUpdateBatch);
        return BaseResult.ofSuccess();
    }

    /**
     * 批量删除
     *
     * @param orderIds 订单id集合
     * @return 是否删除成功
     */
    public BaseResult<Object> delete(List<Long> orderIds) {
        BaseResult<Object> result = checkDeleteData(orderIds);
        if (Objects.nonNull(result)) {
            return result;
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 删除收款单数据
        QuickSqlUtil.deleteBatch(ColumnUtil.getFieldNameToUnderlineCase(FmsCollectionClaim::getOrderCode),
                ColumnUtil.getFieldNameToUnderlineCase(FmsCollectionClaim::getOrderId), orderIds, user.getUserId(), baseMapper);
        //删除溯源记录
        orderTraceService.delete(orderIds);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(orderIds, BizSourceBillTypeEnum.RECEIPT.getValue());
        return BaseResult.ofSuccess();
    }

    /**
     * 收款单-提交
     *
     * @param upsertVo 入参
     * @return 返回是否提交成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(FmsCollectionUpsertVo upsertVo) {
        BaseResult<Object> result;
        Long orderId = upsertVo.getClaim().getOrderId();
        if (Objects.isNull(orderId)) {
            result = insert(upsertVo);
        } else {
            result = edit(upsertVo, Boolean.TRUE);
        }

        if (!result.isSuccess()) {
            return result;
        }

        // 校验是否达到提交的条件
        result = checkSubmit(upsertVo);
        if (Objects.nonNull(result)) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return result;
        }

        // 更新单据状态
        FmsCollectionClaim claim = getById(upsertVo.getClaim().getOrderId());
        claim.setOrderId(upsertVo.getClaim().getOrderId());
        claim.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
        updateById(claim);
        // 提交审核
        processOperation.createProcess(getPcsSubmitParam(claim))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvePass)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                .setStateColumn(FmsCollectionClaim::getFlowState)
                .start();
        return BaseResult.ofSuccess();
    }

    private PcsSubmitParam getPcsSubmitParam(FmsCollectionClaim claim) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(claim.getInstanceId());
        p.setFormId(claim.getOrderId());
        p.setFormCode(claim.getOrderCode());
        p.setPreparedBy(claim.getCreateBy());
        p.setPreparedName(claim.getCreateName());
        p.setBillDate(claim.getOrderDate());
        p.setBillType(BizSourceBillTypeEnum.RECEIPT.getValue());
        p.setBizFormData(claim);
        return p;
    }

    public PcsBizEventResult approvePass(Long formId) {
        FmsCollectionClaim claim = baseMapper.selectById(formId);
        claim.setOrderStatus(BizOrderStatusEnum.COMPLETED.getValue());
        claim.setFlowState(PcsFlowStateEnum.AGREED.getCode());
        updateById(claim);
        return PcsBizEventResult.success();
    }


    /**
     * 取消提交
     *
     * @param id 付款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelSubmit(Long id) {
        FmsCollectionClaim claim = baseMapper.selectById(id);
        if (ObjectUtil.isNull(claim)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        if (!PcsFlowStateEnum.PENDING.getCode().equals(claim.getFlowState())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_CANCEL_SUBMIT);
        }

        BaseResult<Object> result = processOperation.cancel(id);
        if (result.isSuccess()) {
            update(new LambdaUpdateWrapper<FmsCollectionClaim>()
                    .set(FmsCollectionClaim::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(FmsCollectionClaim::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .eq(FmsCollectionClaim::getOrderId, id));
        }

        return result;
    }

    /**
     * 付款单审核驳回触发业务
     *
     * @param formId 付款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult reject(Long formId) {
        update(new LambdaUpdateWrapper<FmsCollectionClaim>()
                .set(FmsCollectionClaim::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .set(FmsCollectionClaim::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(FmsCollectionClaim::getOrderId, formId));
        return PcsBizEventResult.success();
    }

    /**
     * 收款单-详情获取
     *
     * @param orderId 订单id
     * @return 收款单详情
     */
    public BaseResult<FmsCollectionDetailVo> detail(Long orderId) {
        FmsCollectionDetailVo detailVo = new FmsCollectionDetailVo();
        FmsCollectionClaim collectionClaim = getById(orderId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(collectionClaim) || !Objects.equals(collectionClaim.getOrderType(),
                BizSourceBillTypeEnum.RECEIPT.getValue())
                || !Objects.equals(collectionClaim.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_NOT_EXIST);
        }


        detailVo.setCollectionClaim(getDetailClaim(collectionClaim));
        detailVo.setRelatedList(fmsCollectionClaimRelateService.getAllRelateList(CollUtil.toList(orderId)));
        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 关联订单查询
     *
     * @param orderId 收款单id
     * @return 关联订单信息
     */
    public BaseResult<List<FmsCollectionClaimRelate>> relateOrder(Long orderId) {
        return BaseResult.ofSuccess(fmsCollectionClaimRelateService.getAllRelateList(CollUtil.toList(orderId)));
    }

    /**
     * 收款认领单生成收款单
     *
     * @param fmsCollectionConvert 参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void claimGenerateCollection(FmsCollectionConvertVo fmsCollectionConvert) {
        log.info("收款认领单生成收款单，参数：{}", JSON.toJSONString(fmsCollectionConvert));
        fmsCollectionConvert.getClaim().setOrderStatus(BizOrderStatusEnum.COMPLETED.getValue());
        generateBase(Collections.singletonList(fmsCollectionConvert),
                BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue());
    }

    /**
     * 外汇到账单生成收款单
     *
     * @param fmsCollectionConvertList 参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void foreignExchangeToBillGenerateCollection(List<FmsCollectionConvertVo> fmsCollectionConvertList) {
        log.info("外汇到账单生成收款单，参数：{}", JSON.toJSONString(fmsCollectionConvertList));
        for (FmsCollectionConvertVo fmsCollectionConvert : fmsCollectionConvertList) {
            fmsCollectionConvert.getClaim().setOrderStatus(BizOrderStatusEnum.COMPLETED.getValue());
        }
        generateBase(fmsCollectionConvertList, BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue());
    }


    /**
     * 统一自动生成收款单逻辑增加
     *
     * @param fmsCollectionConvertList 批量增加收款单信息
     * @param sourceBillType           來源订单类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateBase(List<FmsCollectionConvertVo> fmsCollectionConvertList, Integer sourceBillType) {
        if (CollUtil.isEmpty(fmsCollectionConvertList)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }

        List<FmsCollectionClaim> claims = transCollection(fmsCollectionConvertList, sourceBillType);
        saveBatch(claims);

        List<FmsCollectionClaimRelate> relates = transRelate(claims, fmsCollectionConvertList);
        fmsCollectionClaimRelateService.saveBatch(relates);

        // 新增溯源订单
        wmsOrderTraces(claims);

    }

    /**
     * 根据订单id列表查询收款单id列表
     *
     * @param orderIdList 订单id列表
     * @return 收款单id列表
     */
    public List<Long> queryByOrderIdList(List<Long> orderIdList) {
        if (CollUtil.isEmpty(orderIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.queryByOrderIdList(orderIdList);
    }

    /**
     * 新增溯源订单
     *
     * @param claims 收款单
     */
    private void wmsOrderTraces(List<FmsCollectionClaim> claims) {
        List<WmsOrderTrace> wmsOrderTraces = Lists.newArrayList();
        // 批量新增溯源单
        for (FmsCollectionClaim claim : claims) {
            WmsOrderTrace wmsOrderTrace = new WmsOrderTrace();
            wmsOrderTrace.setOrderType(BizSourceBillTypeEnum.RECEIPT.getValue());
            wmsOrderTrace.setOrderId(claim.getOrderId());
            wmsOrderTrace.setOrderCode(claim.getOrderCode());
            wmsOrderTrace.setPreOrderId(claim.getSourceBillId());
            wmsOrderTraces.add(wmsOrderTrace);
        }
        orderTraceService.insertBatch(wmsOrderTraces);

        //增加备注传递信息保存
        List<WmsOrderRemark> remarks = new ArrayList<>();
        for (WmsOrderTrace trace : wmsOrderTraces) {
            wmsOrderRemarkService.orderSaveAddRemark(trace.getOrderId(), trace.getOrderCode(), remarks);
        }
    }

    /**
     * 传入的数据转换收款单数据
     *
     * @param fmsCollectionConvertList 入参
     * @param sourceBillType           来源订单类型
     * @return 收款单数据
     */
    private List<FmsCollectionClaim> transCollection(List<FmsCollectionConvertVo> fmsCollectionConvertList,
                                                     Integer sourceBillType) {
        List<FmsCollectionClaim> claims = Lists.newArrayList();
        SecurityUserInfo user = SecurityUtil.getUser();
        Locale locale = UserLocaleContextHolder.getLocale();
        for (FmsCollectionConvertVo fmsCollectionConvertVo : fmsCollectionConvertList) {
            FmsCollectionConvertVo.FmsReceivedClaim claim = fmsCollectionConvertVo.getClaim();
            FmsCollectionClaim collectionClaim = new FmsCollectionClaim();
            // 获取单据编码
            collectionClaim.setOrderId(IdWorker.getId());
            BeanUtil.copyProperties(claim, collectionClaim);
            // 获取单据编码z
            collectionClaim.setOrderCode(getCode(collectionClaim.getOrderId(), StringUtils.EMPTY, user.getOrgId(), user.getTenantId()));
            collectionClaim.setOrderType(BizSourceBillTypeEnum.RECEIPT.getValue());
            collectionClaim.setOrderDate(DateUtil.beginOfDay(new Date()));
            collectionClaim.setCreateBy(CommonConstants.SYSTEM_BY);
            collectionClaim.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale));
            collectionClaim.setFlowState(PcsFlowStateEnum.EMPTY.getCode());
            // 制单人为上游单据提交人
            if (Objects.nonNull(claim.getSubmitBy())) {
                collectionClaim.setCreateBy(claim.getSubmitBy());
            }
            if (Objects.nonNull(claim.getSubmitName())) {
                collectionClaim.setCreateName(claim.getSubmitName());
            }
            collectionClaim.setSubmitTime(new Date());
            collectionClaim.setSourceBillType(sourceBillType);
            collectionClaim.setOrgId(user.getOrgId());

            List<FmsCollectionConvertVo.FmsReceivedClaimRelate> relates = fmsCollectionConvertVo.getRelates();
            // 无作废时直接沿用已落位值；有作废时按原单归属取有效金额。
            if (relates.stream().anyMatch(item -> BizOrderIsCancelEnum.CANCEL.getValue().equals(item.getIsCancel()))) {
                List<FmsCollectionClaimRelate> allRows = BeanUtil.copyToList(relates, FmsCollectionClaimRelate.class);
                List<FmsCollectionClaimRelate> activeRows = allRows.stream()
                        .filter(row -> !BizOrderIsCancelEnum.CANCEL.getValue().equals(row.getIsCancel())).toList();
                FmsCollectionClaim source = BeanUtil.toBean(claim, FmsCollectionClaim.class);
                source.setOrgId(user.getOrgId());
                collectionAmountService.copyArrivalPart(source, allRows, activeRows, collectionClaim);
                collectionClaim.setExchangeSettlementAmountSum(activeRows.stream()
                        .map(FmsCollectionClaimRelate::getExchangeSettlementAmount).filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
            } else {
                collectionClaim.setArrivalAmount(settingAmountFormat(claim.getArrivalAmount()));
                collectionClaim.setReceivedAmountCNY(settingAmountFormat(claim.getReceivedAmountCNY()));
            }

            // 手续费累计
            BigDecimal troubleCharge = relates.stream()
                    .filter(item -> !BizOrderIsCancelEnum.CANCEL.getValue().equals(item.getIsCancel()) && Objects.nonNull(item.getTroubleCharge()))
                    .map(FmsCollectionConvertVo.FmsReceivedClaimRelate::getTroubleCharge)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            collectionClaim.setTroubleCharge(settingAmountFormat(troubleCharge));

            // 实收金额累计
            BigDecimal realIncomeAmount = relates.stream()
                    .filter(item -> !BizOrderIsCancelEnum.CANCEL.getValue().equals(item.getIsCancel()))
                    .map(FmsCollectionConvertVo.FmsReceivedClaimRelate::getRealIncomeAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            collectionClaim.setRealIncomeAmount(settingAmountFormat(realIncomeAmount));
            claims.add(collectionClaim);
        }

        return claims;
    }

    /**
     * 转换数据
     *
     * @param claims                   已入单据信息
     * @param fmsCollectionConvertList 入参信息
     * @return 关联单据集合
     */
    private List<FmsCollectionClaimRelate> transRelate(List<FmsCollectionClaim> claims,
                                                       List<FmsCollectionConvertVo> fmsCollectionConvertList) {
        List<FmsCollectionClaimRelate> result = Lists.newArrayList();
        for (int i = 0; i < fmsCollectionConvertList.size(); i++) {
            FmsCollectionConvertVo fmsCollectionConvertVo = fmsCollectionConvertList.get(i);
            Long orderId = claims.get(i).getOrderId();
            for (FmsCollectionConvertVo.FmsReceivedClaimRelate relate : fmsCollectionConvertVo.getRelates()) {
                // 过滤掉已作废的管理按订单
                if (Objects.nonNull(relate.getIsCancel()) && BizOrderIsCancelEnum.CANCEL.getValue().equals(relate.getIsCancel())) {
                    continue;
                }
                FmsCollectionClaimRelate claimRelate = new FmsCollectionClaimRelate();
                BeanUtil.copyProperties(relate, claimRelate);
                claimRelate.setOrderId(orderId);
                claimRelate.setOrderFreezeStatus(Boolean.FALSE);
                result.add(claimRelate);
            }
        }
        return result;
    }

    /**
     * 生成基础信息
     *
     * @param claim 入参
     * @return 收款单数据
     */
    private FmsCollectionClaim getClaim(FmsCollectionUpsertVo.Claim claim) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        FmsCollectionClaim result = getBaseClaim(claim);
        // 主从保存前统一使用同一个预生成ID。
        claim.setOrderId(IdWorker.getId());
        result.setOrderId(claim.getOrderId());
        result.setOrderCode(getCode(claim.getOrderId(), claim.getOrderCode(), user.getOrgId(), user.getTenantId()));
        result.setOrgId(user.getOrgId());
        result.setTenantId(user.getTenantId());
        result.setOrderType(BizSourceBillTypeEnum.RECEIPT.getValue());
        result.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        result.setCreateBy(user.getUserId());
        result.setCreateName(user.getRealName());
        return result;
    }

    /**
     * 生成基础信息
     *
     * @param claim 入参
     * @return 收款单数据
     */
    private FmsCollectionClaim getBaseClaim(FmsCollectionUpsertVo.Claim claim) {
        FmsCollectionClaim result = new FmsCollectionClaim();
        BeanUtil.copyProperties(claim, result);
        return result;
    }

    /**
     * 付款名称（客户名称冗余快照）兜底回填
     * <p>
     * 客户掉入公海后前端客户选择列表（仅私海客户）回显不到该客户，提交时付款名称为空，
     * 叠加实体上的空值覆盖策略会把库中已有名称写空。此处按客户id（不限制客户状态）
     * 反查客户名称补全。查询异常时仅告警不阻断，不影响单据保存主流程。
     *
     * @param claim 待补全的单据
     */
    private void fillPaymentNameIfBlank(FmsCollectionClaim claim) {
        if (Objects.isNull(claim) || StringUtils.isNotBlank(claim.getPaymentName())
                || Objects.isNull(claim.getPaymentAccountId())) {
            return;
        }
        try {
            String customerName = crmCustomerBaseService.getCustomerNameById(claim.getPaymentAccountId());
            if (StringUtils.isNotBlank(customerName)) {
                claim.setPaymentName(customerName);
            }
        } catch (Exception e) {
            log.warn("付款名称兜底回填失败, orderId:{}, customerId:{}",
                    claim.getOrderId(), claim.getPaymentAccountId(), e);
        }
    }

    /**
     * 汇总费用信息
     *
     * @param claim   收款单
     * @param relates 关联单据信息
     */
    private void summaryData(FmsCollectionClaim claim, List<FmsCollectionUpsertVo.Relate> relates) {
        // 手续费
        BigDecimal troubleCharge = relates.stream().map(FmsCollectionUpsertVo.Relate::getTroubleCharge)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        claim.setTroubleCharge(troubleCharge);
        // 实收金额 todo 小数位调整暂时注释
        BigDecimal realIncomeAmount = relates.stream().map(FmsCollectionUpsertVo.Relate::getRealIncomeAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        claim.setRealIncomeAmount(realIncomeAmount);
    }

    /**
     * 校验数据的合理性
     *
     * @param upsertVo 入参数据
     * @param submit   是否提交
     * @return 是否有错
     */
    private BaseResult<Object> checkData(FmsCollectionUpsertVo upsertVo, boolean submit) {
        BaseResult<Object> result = checkClaim(upsertVo, submit);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 校验关联订单是否存在
        List<Long> relateIds = upsertVo.getRelates().stream()
                .map(FmsCollectionUpsertVo.Relate::getId).toList();
        List<FmsCollectionClaimRelate> fmsCollectionClaimRelates = fmsCollectionClaimRelateService.listByIds(relateIds);
        if (!NumberUtil.equals(fmsCollectionClaimRelates.size(), relateIds.size())) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_RELATE_NOT_EXISTS);
        }

        Long orderId = upsertVo.getClaim().getOrderId();
        // 校验收款单和关联订单的关系
        if (fmsCollectionClaimRelates.stream().anyMatch(relate -> !Objects.equals(relate.getOrderId(), orderId))) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_RELATE_ASSOCIATION_ERROR);
        }
        return null;
    }

    /**
     * 校验收款单信息
     *
     * @param upsertVo 请求参数
     * @param submit   是否提交
     */
    private BaseResult<Object> checkClaim(FmsCollectionUpsertVo upsertVo, boolean submit) {
        // 校验订单是否存在
        Long orderId = upsertVo.getClaim().getOrderId();
        FmsCollectionClaim collectionClaim = getById(orderId);
        if (Objects.isNull(collectionClaim) || !Objects.equals(collectionClaim.getOrderType(),
                BizSourceBillTypeEnum.RECEIPT.getValue())) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_NOT_EXIST);
        }
        // 校验单据状态
        if (NumberUtil.equals(collectionClaim.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            ErrorCodeModel errorCodeModel = submit ? FmsErrorCode.COLLECTION_STATUS_SUBMIT_ERROR
                    : FmsErrorCode.COLLECTION_STATUS_MODIFY_ERROR;
            return BaseResult.ofFail(errorCodeModel);
        }

        // 校验制单人是否为当前本人
        boolean operation = orderLockService.billCanBeEdit(collectionClaim.getOrderId(),
                BizSourceBillTypeEnum.RECEIPT.getValue(), collectionClaim.getCreateBy());
        if (!operation) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_ORDER_LOCK);
        }

        // 非系统制单 修改人是否为当前操作人
        if (!Objects.equals(collectionClaim.getCreateBy(), CommonConstants.SYSTEM_BY)
                && !Objects.equals(collectionClaim.getCreateBy(), SecurityUtil.getUser().getUserId())) {
            ErrorCodeModel errorCodeModel = submit ? FmsErrorCode.COLLECTION_CREATOR_CANNOT_SUBMIT
                    : FmsErrorCode.COLLECTION_CREATOR_CANNOT_MODIFY;
            return BaseResult.ofFail(errorCodeModel);
        }
        return null;
    }


    /**
     * 转换关联订单数据类型
     *
     * @param relates 关联订单信息
     * @return 转换后的关联订单数据
     */
    private List<FmsCollectionClaimRelate> getRelate(List<FmsCollectionUpsertVo.Relate> relates) {
        List<FmsCollectionClaimRelate> rows = fmsCollectionClaimRelateService.listByIds(
                relates.stream().map(FmsCollectionUpsertVo.Relate::getId).toList());
        Map<Long, FmsCollectionUpsertVo.Relate> inputMap = relates.stream()
                .collect(Collectors.toMap(FmsCollectionUpsertVo.Relate::getId, row -> row));
        for (FmsCollectionClaimRelate row : rows) {
            FmsCollectionUpsertVo.Relate input = inputMap.get(row.getId());
            row.setTroubleCharge(input.getTroubleCharge());
            row.setRealIncomeAmount(input.getRealIncomeAmount());
        }
        collectionAmountService.stampBaseCurrency(rows);
        return rows;
    }

    /**
     * 校验删除的数据是否合法
     *
     * @param orderIds 订单id
     * @return 是否有误
     */
    private BaseResult<Object> checkDeleteData(List<Long> orderIds) {
        List<FmsCollectionClaim> claims = listByIds(orderIds);
        // 校验数量是否相等
        if (!NumberUtil.equals(claims.size(), orderIds.size())) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_NOT_EXIST);
        }

        // 校验是否全部都是收款单
        if (claims.stream().anyMatch(claim ->
                !Objects.equals(claim.getOrderType(), BizSourceBillTypeEnum.RECEIPT.getValue()))) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_NOT_EXIST);
        }

        // 校验单据状态
        if (claims.stream().anyMatch(claim ->
                NumberUtil.equals(claim.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_COMPLETED_DELETE_ERROR);
        }

        // 校验是否存在上游单据
        if (claims.stream().anyMatch(claim ->
                Objects.nonNull(claim.getSourceBillId()))) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_UPSTREAM_DOCUMENTS_DELETE_ERROR);
        }

        // 校验制单人
        if (claims.stream().anyMatch(claim ->
                !Objects.equals(claim.getCreateBy(), SecurityUtil.getUser().getUserId()))) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_CREATOR_CANNOT_DELETE);
        }
        return null;
    }

    /**
     * 校验提交的数据是否满足
     *
     * @param upsertVo 入参
     * @return 是否有误
     */
    private BaseResult<Object> checkSubmit(FmsCollectionUpsertVo upsertVo) {
        Long orderId = upsertVo.getClaim().getOrderId();
        BaseResult<Object> result = checkClaimSubmit(orderId);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 订单手续费必填
        List<FmsCollectionClaimRelate> relateList =
                fmsCollectionClaimRelateService.getAllRelateList(Collections.singletonList(orderId));
        if (relateList.stream().anyMatch(relate -> Objects.isNull(relate.getTroubleCharge()))) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_TROUBLE_CHARGE_ERROR);
        }

        // 实收人民币必填
        if (relateList.stream().anyMatch(relate -> Objects.isNull(relate.getRealIncomeAmount()))) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_REAL_INCOME_AMOUNT_ERROR);
        }
        return null;
    }

    /**
     * 提交判断
     *
     * @param orderId 主键id
     * @return 是否有错
     */
    private BaseResult<Object> checkClaimSubmit(Long orderId) {
        FmsCollectionClaim claim = getById(orderId);
        if (Objects.isNull(claim)) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_NOT_EXIST);
        }
        // 收款金额 >= 订单金额的 * 97%
        BigDecimal value = sysParamSettingService.getBigDecimalValue(
                SysParamKeyEnum.COLLECTION_CLAIM_ERROR_RANGE_FLOOR,
                SecurityUtil.getUser().getOrgId());
        // todo 计算后仅作校验的不用格式化
        BigDecimal receivedAmountCny = AmountUtil.multiplySevenPlaces(claim.getReceivedAmountCNY(), value);
        if (NumberUtil.isLess(claim.getRealIncomeAmount(), receivedAmountCny)) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_PAID_IN_AMOUNT_NOT_SATISFIED_ERROR);
        }
        // 到账日期必填
        if (Objects.isNull(claim.getReceiveDate())) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_RECEIVE_DATE_ERROR);
        }
        // 到账金额必填
        if (Objects.isNull(claim.getArrivalAmount())) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_ARRIVAL_AMOUNT_ERROR);
        }
        // 到账币别必填
        if (Objects.isNull(claim.getCurrencyId())) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_CURRENCY_ERROR);
        }
        return null;
    }

    /**
     * 获取红单信息
     *
     * @param collectionClaim 收款认领
     * @return
     */
    private FmsCollectionClaimVo getDetailClaim(FmsCollectionClaim collectionClaim) {
        FmsCollectionClaimVo vo = new FmsCollectionClaimVo();
        BeanUtil.copyProperties(collectionClaim, vo);
        if (vo.getIsRedBill()) {
            Long sourceBillId = vo.getSourceBillId();
            FmsCollectionClaim claim = getById(sourceBillId);
            if (Objects.nonNull(claim)) {
                vo.setSourceBillCode(claim.getOrderCode());
            }
        }
        return vo;
    }

    /**
     * 获取收款单编号
     *
     * @param orderId  收款单id
     * @param code     收款单编码
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return 收款单编号
     */
    private String getCode(Long orderId, String code, Long orgId, Long tenantId) {
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.COLLECTION_SHEET,
                BizSourceBillTypeEnum.RECEIPT, orderId, code, orgId, tenantId);
        return sysCodeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    public Map<Integer, List<Long>> getSaleOrderIdsByReceiveDate(Date startTime, Date endTime, Long orgId) {
        List<DownListTypeVo> saleOrderIds = baseMapper.getCollectionOrdersByReceiveDate(startTime, endTime, orgId);
        return saleOrderIds.stream()
                .collect(Collectors.groupingBy(
                        DownListTypeVo::getType,
                        Collectors.mapping(DownListTypeVo::getId, Collectors.toList())
                ));
    }
}
