package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizOrderLockService;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsForeignExchangeToBillMapper;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.entity.FmsForeignExchangeToBill;
import com.huake.erp.fms.entity.FmsForeignExchangeToBillRelate;
import com.huake.erp.fms.enums.FmsSubmitEnum;
import com.huake.erp.fms.vo.req.FmsCollectionConvertVo;
import com.huake.erp.fms.vo.req.FmsForeignExchangeToBillEditReqVo;
import com.huake.erp.fms.vo.req.FmsForeignExchangeToBillPageReqVo;
import com.huake.erp.fms.vo.req.FmsForeignExchangeToBillShareReqVo;
import com.huake.erp.fms.vo.resp.FmsForeignExchangeToBillDetailVo;
import com.huake.erp.fms.vo.resp.FmsForeignExchangeToBillPageRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DownListTypeVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.RequestBody;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 外汇到账单服务类
 *
 * @author heyangyang
 * @since 2023-06-01
 */
@Service
@Slf4j
public class FmsForeignExchangeToBillService extends ServiceImpl<FmsForeignExchangeToBillMapper, FmsForeignExchangeToBill> {
    @Resource
    private FmsCollectionAmountService collectionAmountService;

    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private FmsForeignExchangeToBillRelateService fmsForeignExchangeToBillRelateService;
    @Resource
    private FmsCollectionClaimRelateService fmsCollectionClaimRelateService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private BizOrderLockService orderLockService;
    @Resource
    private SysCodeRuleBillService billService;
    @Resource
    private FmsCollectionService fmsCollectionService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;


    /**
     * 分页获取外汇到账单
     *
     * @param selVo 查询条件
     * @return 分页后的的数据
     */
    public BaseResult<Page<FmsForeignExchangeToBillPageRespVo>> page(
            @RequestBody FmsForeignExchangeToBillPageReqVo selVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        selVo.setOrderType(BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue());
        selVo.setOrgId(orgId);
        Page<FmsForeignExchangeToBillPageRespVo> page = new Page<>(selVo.getPageNum(), selVo.getPageSize());
        Page<FmsForeignExchangeToBillPageRespVo> result = baseMapper.page(page, selVo);
        List<FmsForeignExchangeToBillPageRespVo> records = result.getRecords();
        // 设置关联的订单数量
        setNumberOfRelatedOrderAndCreator(records);
        // 获取关联订单
        Set<Long> orderSet = records.stream()
                .map(FmsForeignExchangeToBillPageRespVo::getOrderId).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(orderSet)) {
            List<FmsForeignExchangeToBillRelate> relates = fmsForeignExchangeToBillRelateService.listByOrderIds(orderSet);
            if (CollUtil.isNotEmpty(relates)) {
                Map<Long, List<FmsForeignExchangeToBillRelate>> orderByMap =
                        relates.stream().collect(Collectors.groupingBy(FmsForeignExchangeToBillRelate::getOrderId));
                records.forEach(i -> {
                    List<DownListTypeVo> sourceOrders = new LinkedList<>();
                    if (orderByMap.containsKey(i.getOrderId())) {
                        List<FmsForeignExchangeToBillRelate> orderByRelates = orderByMap.get(i.getOrderId());
                        orderByRelates.forEach(e -> {
                            DownListTypeVo listVo = new DownListTypeVo();
                            listVo.setId(e.getRelatedOrderId());
                            listVo.setValue(e.getSourceOrderCode());
                            listVo.setType(e.getSourceOrderType());
                            sourceOrders.add(listVo);
                        });
                    }
                    i.setSourceOrderCode(sourceOrders);
                });
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取外汇到账单详情
     *
     * @param orderId 订单id
     * @return 详情
     */
    public BaseResult<FmsForeignExchangeToBillDetailVo> detail(Long orderId) {
        FmsForeignExchangeToBillDetailVo detailVo = new FmsForeignExchangeToBillDetailVo();
        FmsForeignExchangeToBill collectionClaim = getById(orderId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(collectionClaim) || !Objects.equals(collectionClaim.getOrderType(),
                BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue())
                || !Objects.equals(collectionClaim.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        collectionClaim.setBankReceiptFileVo(sysFileService.getFileByFileId(collectionClaim.getBankReceipt()));
        detailVo.setCollectionClaim(collectionClaim);
        detailVo.setRelatedList(fmsForeignExchangeToBillRelateService.getAllRelateList(CollUtil.toList(orderId)));
        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 外汇到账单编辑
     *
     * @param reqVo  请求参数
     * @param submit 是否提交
     * @return 是否执行成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsForeignExchangeToBill.class, ids = "#reqVo.claim.orderId", statusColumn = "order_status")
    public BaseResult<Object> edit(FmsForeignExchangeToBillEditReqVo reqVo, Boolean submit) {
        FmsForeignExchangeToBillEditReqVo.Claim claim = reqVo.getClaim();
        List<FmsForeignExchangeToBillEditReqVo.Relate> relates = reqVo.getRelates();
        // 校验数据
        BaseResult<Object> result = checkData(claim, relates, submit);
        if (Objects.nonNull(result)) {
            return result;
        }
        FmsCollectionClaim collectionClaim = getById(claim.getOrderId());
        // copy数据
        FmsForeignExchangeToBill updateClaim = BeanUtil.toBean(collectionClaim, FmsForeignExchangeToBill.class);
        BeanUtil.copyProperties(reqVo.getClaim(), updateClaim);
        updateClaim.setReceivedAmountCNY(collectionClaim.getReceivedAmountCNY());
        updateClaim.setCurrentRate(collectionClaim.getCurrentRate());
        updateClaim.setRemittanceAmount(collectionClaim.getRemittanceAmount());

        // 获取需要更新的关联订单
        List<FmsForeignExchangeToBillRelate> relateUpdate = calculationData(relates, collectionClaim);
        updateClaim.setTroubleCharge(relateUpdate.stream().map(FmsCollectionClaimRelate::getTroubleCharge)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        // 混币手续费先折算到主单币别，保存与生成沿用同一汇总口径。
        setTotalAmount(updateClaim, relateUpdate, Boolean.FALSE);

        // 主单汇总与明细在同一事务内落位。
        SecurityUserInfo user = SecurityUtil.getUser();
        updateClaim.setCreateBy(user.getUserId());
        updateClaim.setCreateName(user.getRealName());
        if (Boolean.TRUE.equals(submit)) {
            updateClaim.setSubmitTime(new Date());
            updateClaim.setSubmitBy(user.getUserId());
            updateClaim.setSubmitName(user.getRealName());
        }

        fmsForeignExchangeToBillRelateService.updateBatchById(relateUpdate);
        syncSourceCollectionClaimRelates(Collections.singletonList(collectionClaim), relateUpdate);

        Map<Long, Integer> submitMap = getSubmit(Collections.singletonList(updateClaim));
        updateClaim.setSubmit(submitMap.getOrDefault(updateClaim.getOrderId(),
                FmsSubmitEnum.MISSING_SETTLEMENT_ACCOUNT.getValue()));
        // 更新基本信息
        updateById(updateClaim);
        return BaseResult.ofSuccess();
    }

    /**
     * 分摊操作
     *
     * @param shareReqVo 请求参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsForeignExchangeToBill.class, ids = "#shareReqVo.orderIds", statusColumn = "order_status")
    public BaseResult<Object> share(FmsForeignExchangeToBillShareReqVo shareReqVo) {
        List<Long> orderIds = shareReqVo.getOrderIds();
        LambdaQueryWrapper<FmsForeignExchangeToBill> queryWrapper = new LambdaQueryWrapper<FmsForeignExchangeToBill>()
                .in(FmsCollectionClaim::getOrderId, orderIds)
                .eq(FmsCollectionClaim::getOrderType, BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue())
                .eq(FmsCollectionClaim::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue());
        List<FmsForeignExchangeToBill> list = list(queryWrapper);
        // 校验数据
        BaseResult<Object> result = checkShareData(list, shareReqVo.getOrderIds());
        if (Objects.nonNull(result)) {
            return result;
        }

        // 实收总额分摊 + 手续费分摊
        List<FmsForeignExchangeToBillRelate> relateUpdates = allocationTotalPaidAmount(shareReqVo, list);
        list.forEach(claim -> {
            claim.setSettlementAccountId(shareReqVo.getSettlementAccountId());
            claim.setSettlementAccountName(shareReqVo.getSettlementAccountName());
            claim.setSettlementAccount(shareReqVo.getSettlementAccount());
            claim.setSettlementAccountBank(shareReqVo.getSettlementAccountBank());
            claim.setSettlementAccountBankAccount(shareReqVo.getSettlementAccountBankAccount());
        });

        // 更新外汇到账单分摊批次号
        for (FmsCollectionClaim fmsCollectionClaim : list) {
            fmsCollectionClaim.setAllocationBatchNumber(shareReqVo.getAllocationBatchNumber());
        }
        // 判断订单是否可以提交
        Map<Long, Integer> submitMap = getSubmit(list);
        List<FmsForeignExchangeToBill> updateBatch = Lists.newArrayList();
        for (FmsCollectionClaim fmsCollectionClaim : list) {
            FmsForeignExchangeToBill update = BeanUtil.toBean(fmsCollectionClaim, FmsForeignExchangeToBill.class);
            update.setOrderId(fmsCollectionClaim.getOrderId());
            update.setAllocationBatchNumber(fmsCollectionClaim.getAllocationBatchNumber());
            update.setRealIncomeAmount(fmsCollectionClaim.getRealIncomeAmount());
            update.setTroubleCharge(fmsCollectionClaim.getTroubleCharge());
            update.setExchangeSettlementAmountSum(fmsCollectionClaim.getExchangeSettlementAmountSum());
            update.setForeignExchangeSettlementFee(fmsCollectionClaim.getForeignExchangeSettlementFee());
            update.setSettlementAccountId(fmsCollectionClaim.getSettlementAccountId());
            update.setSettlementAccountName(fmsCollectionClaim.getSettlementAccountName());
            update.setSettlementAccount(fmsCollectionClaim.getSettlementAccount());
            update.setSettlementAccountBank(fmsCollectionClaim.getSettlementAccountBank());
            update.setSettlementAccountBankAccount(fmsCollectionClaim.getSettlementAccountBankAccount());
            update.setSubmit(submitMap.getOrDefault(update.getOrderId(),
                    FmsSubmitEnum.MISSING_SETTLEMENT_ACCOUNT.getValue()));
            update.setCreateBy(SecurityUtil.getUser().getUserId());
            update.setCreateName(SecurityUtil.getUser().getRealName());
            updateBatch.add(update);
        }
        updateBatchById(updateBatch);
        syncSourceCollectionClaimRelates(list, relateUpdates);
        return BaseResult.ofSuccess();
    }

    /**
     * 外汇到账单 单个提交
     *
     * @param reqVo 参数
     * @return 是否成功
     */
    @Transactional
    @CancelOrderOperateCheck(objClass = FmsForeignExchangeToBill.class, ids = "#reqVo.claim.orderId", statusColumn = "order_status")
    public BaseResult<Object> submit(FmsForeignExchangeToBillEditReqVo reqVo) {
        BaseResult<Object> baseEditResult = edit(reqVo, Boolean.TRUE);
        if (!baseEditResult.isSuccess()) {
            return baseEditResult;
        }

        Long orderId = reqVo.getClaim().getOrderId();
        FmsCollectionClaim claim = getById(orderId);

        // 判断数据的准确性
        ErrorCodeModel desc = FmsSubmitEnum.getDesc(claim.getSubmit());
        if (Objects.nonNull(desc)) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return BaseResult.ofFail(desc);
        }

        // 更改订单为已完成
        setOrderStats(Collections.singletonList(orderId));

        // 生成收款单
        generateCollection(Collections.singletonList(orderId));

        return BaseResult.ofSuccess();
    }

    /**
     * 批量提交
     *
     * @param orderIds 订单id集合
     * @return 返回结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsForeignExchangeToBill.class, ids = "#orderIds", statusColumn = "order_status")
    public BaseResult<Object> batchSubmit(List<Long> orderIds) {
        BaseResult<Object> result = checkBatchSubmit(orderIds);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 更改单据状态
        setOrderStats(orderIds);

        // 生成收款单
        generateCollection(orderIds);

        return BaseResult.ofSuccess();
    }

    /**
     * 收款认领单转单外汇结账单
     */
    public void generateForeignExchangeToBill(FmsCollectionClaim claim, List<FmsCollectionClaimRelate> relateList) {
        FmsForeignExchangeToBill orderBase = transOrderBase(claim);

        // 汇总价格
        setTotalAmount(orderBase, relateList, Boolean.TRUE);

        save(orderBase);

        if (CollUtil.isNotEmpty(relateList)) {
            for (FmsCollectionClaimRelate fmsCollectionClaimRelate : relateList) {
                fmsCollectionClaimRelate.setId(null);
                fmsCollectionClaimRelate.setOrderId(orderBase.getOrderId());
            }
            List<FmsForeignExchangeToBillRelate> fmsForeignExchangeToBillRelates =
                    BeanUtil.copyToList(relateList, FmsForeignExchangeToBillRelate.class);
            fmsForeignExchangeToBillRelateService.saveBatch(fmsForeignExchangeToBillRelates);
        }

        // 新增流转单据
        orderTraceService.insert(
                BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL,
                orderBase.getOrderId(), orderBase.getOrderCode(), orderBase.getSourceBillId());

        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(orderBase.getOrderId(), orderBase.getOrderCode(), null);
    }

    /**
     * 转换base数据
     *
     * @param fmsCollectionClaim 收款单数据
     * @return 返回外汇结账单主单信息
     */
    private FmsForeignExchangeToBill transOrderBase(FmsCollectionClaim fmsCollectionClaim) {
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsForeignExchangeToBill result = new FmsForeignExchangeToBill();
        Locale locale = UserLocaleContextHolder.getLocale();
        BeanUtil.copyProperties(fmsCollectionClaim, result);
        result.setOrderId(IdWorker.getId());
        // 获取单据编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.FOREIGN_EXCHANGE_TO_BILL,
                BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL, result.getOrderId(), StringUtils.EMPTY, user.getOrgId(), user.getTenantId());
        result.setOrderCode(billService.getCodeAndValidRepeat(paramVo));
        result.setOrderType(BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue());
        result.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        result.setCreateBy(CommonConstants.SYSTEM_BY);
        result.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale));
        result.setSourceBillId(fmsCollectionClaim.getOrderId());
        result.setSourceBillType(BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue());
        result.setOrgId(user.getOrgId());
        result.setOrderDate(DateUtil.beginOfDay(new Date()));
        return result;
    }

    /**
     * 数据校验
     *
     * @param claim   外汇到账单基本信息
     * @param relates 外汇到账单关联信息
     * @param submit  是否提交
     * @return 是否有误
     */
    private BaseResult<Object> checkData(FmsForeignExchangeToBillEditReqVo.Claim claim,
                                         List<FmsForeignExchangeToBillEditReqVo.Relate> relates, Boolean submit) {
        // 校验基础信息
        BaseResult<Object> result = checkBaseData(claim, submit);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 校验关联订单信息
        return checkRelate(relates, claim.getOrderId());
    }

    /**
     * 管理按订单数据校验
     *
     * @param relates 关联订单数据
     * @param orderId 外汇到账单主键
     * @return 是否有错
     */
    private BaseResult<Object> checkRelate(List<FmsForeignExchangeToBillEditReqVo.Relate> relates, Long orderId) {
        // 关联订单校验
        if (relates.stream().anyMatch(relate -> Objects.isNull(relate.getId()))) {
            return BaseResult.ofFail(FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_ORDER_NOT_EXISTS);
        }

        // 判断数据与管理按订单数据是否一致
        List<FmsForeignExchangeToBillRelate> relateList =
                fmsForeignExchangeToBillRelateService.getAllRelateList(Collections.singletonList(orderId));

        List<Long> dbIds = relateList.stream().map(FmsCollectionClaimRelate::getId).toList();
        if (!NumberUtil.equals(dbIds.size(), relates.size())) {
            return BaseResult.ofFail(FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_ORDER_NOT_EXISTS);
        }

        if (relates.stream().anyMatch(relate -> !dbIds.contains(relate.getId()))) {
            return BaseResult.ofFail(FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_ORDER_NOT_EXISTS);
        }
        return null;
    }

    /**
     * 校验基础信息
     *
     * @param claim  外汇到账单
     * @param submit 是否提交操作 false 修改
     * @return 是否有错
     */
    private BaseResult<Object> checkBaseData(FmsForeignExchangeToBillEditReqVo.Claim claim, Boolean submit) {
        // 校验参数是否存在
        FmsCollectionClaim collectionClaim = getById(claim.getOrderId());
        if (Objects.isNull(collectionClaim) || !Objects.equals(
                collectionClaim.getOrderType(), BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 已完成的外汇到账单不能修改
        if (Objects.equals(collectionClaim.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            ErrorCodeModel errorCodeModel = Boolean.TRUE.equals(submit)
                    ? FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_SUBMIT_STATUS_ERROR
                    : FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_STATUS_ERROR;
            return BaseResult.ofFail(errorCodeModel);
        }

        // 校验出库检验单的制单人是否为系统制单人
        boolean operation = orderLockService.billCanBeEdit(collectionClaim.getOrderId(),
                BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue(), collectionClaim.getCreateBy());
        if (!operation) {
            return BaseResult.ofFail(FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_ORDER_LOCK);
        }

        // 非系统制单 修改人是否为当前操作人
        if (!Objects.equals(collectionClaim.getCreateBy(), CommonConstants.SYSTEM_BY)
                && !Objects.equals(collectionClaim.getCreateBy(), SecurityUtil.getUser().getUserId())) {
            ErrorCodeModel errorCodeModel = Boolean.TRUE.equals(submit)
                    ? FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_CREATOR_CANNOT_SUBMIT
                    : FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_CREATOR_CANNOT_MODIFY;
            return BaseResult.ofFail(errorCodeModel);
        }
        return null;
    }

    /**
     * 计算总价格
     *
     * @param orderBase  基础信息
     * @param relateList 关联订单新
     * @param generate   是否生成
     */
    private void setTotalAmount(FmsForeignExchangeToBill orderBase, List<? extends FmsCollectionClaimRelate> relateList, Boolean generate) {
        if (CollUtil.isEmpty(relateList)) {
            return;
        }

        if (Boolean.TRUE.equals(generate)) {
            // 获取收汇总额
            BigDecimal remittanceAmount = relateList.stream()
                    .map(FmsCollectionClaimRelate::getRemittanceAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (relateList.stream().map(FmsCollectionClaimRelate::getCurrencyName).distinct().toList().size() > 1) {
                remittanceAmount = BigDecimal.ZERO;
                for (FmsCollectionClaimRelate relate : relateList) {
                    BigDecimal relateRemittanceAmount = Objects.isNull(relate.getRemittanceAmount()) ? BigDecimal.ZERO : relate.getRemittanceAmount();
                    remittanceAmount = remittanceAmount.add(relateRemittanceAmount.multiply(relate.getCurrentRate())
                            .divide(orderBase.getCurrentRate(), NumberConstants.SEVEN, RoundingMode.DOWN));
                }
            }
            orderBase.setRemittanceAmount(settingAmountFormat(remittanceAmount));
        }


        // 获取结汇手续费
        BigDecimal foreignExchangeSettlementFee = relateList.stream()
                .map(FmsCollectionClaimRelate::getForeignExchangeSettlementFee)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 关联单据存在不同的币别以基础信息币别为准计算汇率总额
        if (relateList.stream().map(FmsCollectionClaimRelate::getCurrencyName).distinct().toList().size() > 1) {
            foreignExchangeSettlementFee = BigDecimal.ZERO;
            for (FmsCollectionClaimRelate relate : relateList) {
                BigDecimal relateFee = Objects.isNull(relate.getForeignExchangeSettlementFee()) ? BigDecimal.ZERO : relate.getForeignExchangeSettlementFee();
                foreignExchangeSettlementFee = foreignExchangeSettlementFee.add(relateFee.multiply(relate.getCurrentRate())
                        .divide(orderBase.getCurrentRate(), NumberConstants.SEVEN, RoundingMode.DOWN));
            }
        }
        orderBase.setForeignExchangeSettlementFee(settingAmountFormat(foreignExchangeSettlementFee));

        // 获取实收金额
        BigDecimal realIncomeAmount = relateList.stream()
                .map(FmsCollectionClaimRelate::getRealIncomeAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        orderBase.setRealIncomeAmount(settingAmountFormat(realIncomeAmount));
    }

    /**
     * 判断外汇到账单是否可以提交 需满足以下两条规则
     * 1、 结算账户必填 + 结汇手续费必填 + 结汇汇率必填 + 实收金额必填
     * 2、 实收金额 > 到账人民币 * 0.97
     *
     * @param claims 外汇到账单
     * @return 是否可以提交
     */
    private Map<Long, Integer> getSubmit(List<FmsForeignExchangeToBill> claims) {
        Map<Long, Integer> result = Maps.newHashMap();
        for (FmsCollectionClaim claim : claims) {
            result.put(claim.getOrderId(), FmsSubmitEnum.SUBMIT.getValue());
        }
        Long orgId = SecurityUtil.getUser().getOrgId();
        // 收款认领结汇总金额与到账人民币金额误差范围下限
        BigDecimal proportion = sysParamSettingService.getBigDecimalValue(SysParamKeyEnum.COLLECTION_CLAIM_ERROR_RANGE_FLOOR, orgId);
        // 结算账户没有
        for (FmsCollectionClaim claim : claims) {
            // 校验结算账户是否存在
            if (Objects.isNull(claim.getSettlementAccountId()) || Objects.isNull(claim.getReceivedAmountCNY())) {
                result.put(claim.getOrderId(), FmsSubmitEnum.MISSING_SETTLEMENT_ACCOUNT.getValue());
                continue;
            }
            if (Objects.isNull(claim.getRealIncomeAmount())) {
                result.put(claim.getOrderId(), FmsSubmitEnum.PAID_IN_AMOUNT.getValue());
                continue;
            }

            // 判断：实收金额 > 到账人民币 * 0.97
            // todo 计算后仅作校验不进行格式化
            BigDecimal receivedAmountCny = AmountUtil.multiplySevenPlaces(claim.getReceivedAmountCNY(), proportion);
            if (NumberUtil.isLess(claim.getRealIncomeAmount(), receivedAmountCny)) {
                result.put(claim.getOrderId(), FmsSubmitEnum.PAID_IN_AMOUNT_NOT_SATISFIED.getValue());
            }
        }
        List<Long> orderIds = claims.stream().map(FmsCollectionClaim::getOrderId).toList();

        getSubmit(result, orderIds);
        return result;
    }

    /**
     * 分摊数据校验
     * 1、校验订单状态 已完成的外汇到账单不能进行分摊
     * 2、校验非系统制单的外汇到账单是否都是本人的单子
     * 3、系统制单是否有被其他人锁定
     *
     * @param list     分摊的订单
     * @param orderIds 外汇到账单id集合
     * @return 是否有误
     */
    private BaseResult<Object> checkShareData(List<FmsForeignExchangeToBill> list, List<Long> orderIds) {
        // 1、校验订单状态 已完成的外汇到账单不能进行分摊
        if (!NumberUtil.equals(list.size(), orderIds.size())) {
            return BaseResult.ofFail(FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_SHARE_ERROR);
        }

        if (list.stream().map(FmsCollectionClaim::getCurrencyId).distinct().count() != 1
                || list.stream().anyMatch(claim -> claim.getCurrencyId() == null)) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_SHARE_CURRENCY_MISMATCH);
        }

        // 2、校验非系统制单的外汇到账单是否都是本人的单子
        Set<Long> createBys = list.stream().map(FmsCollectionClaim::getCreateBy)
                .filter(creatBy -> !NumberUtil.equals(creatBy, CommonConstants.SYSTEM_BY))
                .collect(Collectors.toSet());
        if ((createBys.size() == NumberConstants.INTEGER_ONE && !createBys.contains(SecurityUtil.getUser().getUserId()))
                || createBys.size() > NumberConstants.INTEGER_ONE) {
            return BaseResult.ofFail(FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_SHARE_OTHER_ERROR);
        }

        // 3、系统制单是否有被其他人锁定
        List<FmsForeignExchangeToBill> claims = list.stream()
                .filter(claim -> NumberUtil.equals(claim.getCreateBy(), CommonConstants.SYSTEM_BY))
                .toList();
        for (FmsCollectionClaim claim : claims) {
            boolean operation = orderLockService.billCanBeEdit(claim.getOrderId(),
                    BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue(), claim.getCreateBy());
            if (!operation) {
                return BaseResult.ofFail(FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_ORDER_LOCK);
            }
        }
        return null;
    }

    /**
     * 判断外汇到账单是否可以提交 需满足以下两条规则
     * 1、 结算账户必填 + 结汇手续费必填 + 结汇汇率必填 + 实收金额必填
     * 2、 实收金额 > 到账人民币 * 0.97
     *
     * @param orderIds 外汇到账单主键id集合
     */
    private void getSubmit(Map<Long, Integer> result, List<Long> orderIds) {
        List<FmsForeignExchangeToBillRelate> relateList = fmsForeignExchangeToBillRelateService.getAllRelateList(orderIds);
        Map<Long, List<FmsCollectionClaimRelate>> relateMap =
                relateList.stream().collect(Collectors.groupingBy(FmsCollectionClaimRelate::getOrderId));

        for (Map.Entry<Long, List<FmsCollectionClaimRelate>> entry : relateMap.entrySet()) {
            // 判断结汇手续费是否存在为空的情况
            boolean foreignExchangeSettlementFee = entry.getValue().stream()
                    .anyMatch(relate -> Objects.isNull(relate.getForeignExchangeSettlementFee()));
            if (foreignExchangeSettlementFee) {
                result.put(entry.getKey(), FmsSubmitEnum.FOREIGN_EXCHANGE_SETTLEMENT_FEE.getValue());
                continue;
            }
            // 判断结汇汇率是否存在为空的情况
            boolean exchangeSettlementRate = entry.getValue().stream()
                    .anyMatch(relate -> Objects.isNull(relate.getExchangeSettlementRate()));
            if (exchangeSettlementRate) {
                result.put(entry.getKey(), FmsSubmitEnum.FOREIGN_EXCHANGE_SETTLEMENT_RATE.getValue());
                continue;
            }
            // 判断实收金额是否存在为空的情况
            boolean realIncomeAmount = entry.getValue().stream()
                    .anyMatch(relate -> Objects.isNull(relate.getRealIncomeAmount()));
            if (realIncomeAmount) {
                result.put(entry.getKey(), FmsSubmitEnum.PAID_IN_AMOUNT.getValue());
            }
        }
    }

    /**
     * 实收总额分摊
     * 外汇到账单每笔关联销售订单的实收金额=实收总额*（每笔关联销售订单的收汇金额/收汇总额）；
     * 外汇到账单每笔关联销售订单的结汇手续费= 分摊手续费*（每笔关联销售订单的收汇金额/收汇总额）；
     *
     * @param shareReqVo 请求参数
     * @param list       订单信息
     */
    private List<FmsForeignExchangeToBillRelate> allocationTotalPaidAmount(
            FmsForeignExchangeToBillShareReqVo shareReqVo, List<FmsForeignExchangeToBill> list) {
        List<Long> orderIds = list.stream().map(FmsCollectionClaim::getOrderId).toList();
        List<FmsForeignExchangeToBillRelate> relateList = fmsForeignExchangeToBillRelateService.getAllRelateList(orderIds);

        Long currencyId = list.get(0).getCurrencyId();
        if (relateList.isEmpty() || relateList.stream().anyMatch(row -> !Objects.equals(currencyId, row.getCurrencyId())
                || row.getRemittanceAmount() == null || row.getRemittanceAmount().signum() < 0)) {
            throw new ServiceException(FmsErrorCode.COLLECTION_SHARE_CURRENCY_MISMATCH);
        }
        list.forEach(collectionAmountService::checkOwner);
        // 同币别明细作为权重基数，确保与实际参与分摊的行一致。
        BigDecimal remittanceAmount = relateList.stream().map(FmsCollectionClaimRelate::getRemittanceAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (remittanceAmount.signum() <= 0) {
            throw new ServiceException(FmsErrorCode.COLLECTION_AMOUNT_BASIS_INVALID);
        }

        // 实收总额
        BigDecimal realIncomeAmount = settingAmountFormat(shareReqVo.getRealIncomeAmount());
        // 分摊手续费
        BigDecimal allocationHandlingFee = settingAmountFormat(shareReqVo.getAllocationHandlingFee());
        if (realIncomeAmount == null || allocationHandlingFee == null
                || realIncomeAmount.signum() < 0 || allocationHandlingFee.signum() < 0) {
            throw new ServiceException(FmsErrorCode.COLLECTION_AMOUNT_BASIS_INVALID);
        }

        // 排序最小的收汇金额放在上面 防止收汇金额过大的时候 没有计算到此数据
        relateList.sort(Comparator.comparing(FmsCollectionClaimRelate::getRemittanceAmount));
        for (int i = 0; i < relateList.size(); i++) {
            FmsCollectionClaimRelate fmsCollectionClaimRelate = relateList.get(i);
            // 最后一笔数据
            if (i == relateList.size() - NumberConstants.INTEGER_ONE) {
                // 已适配
                fmsCollectionClaimRelate.setRealIncomeAmount(settingAmountFormat(realIncomeAmount));
                fmsCollectionClaimRelate.setForeignExchangeSettlementFee(settingAmountFormat(allocationHandlingFee));
                continue;
            }

            // 获取实收金额
            realIncomeAmount = getRealIncomeAmount(realIncomeAmount, shareReqVo.getRealIncomeAmount(),
                    remittanceAmount, fmsCollectionClaimRelate);

            // 获取结汇手续费
            allocationHandlingFee = getAllocationHandlingFee(allocationHandlingFee,
                    shareReqVo.getAllocationHandlingFee(), remittanceAmount, fmsCollectionClaimRelate);
        }

        // 更新的数据
        List<FmsForeignExchangeToBillRelate> updateBatch = Lists.newArrayList();
        for (FmsCollectionClaimRelate relate : relateList) {
            FmsForeignExchangeToBillRelate update = BeanUtil.toBean(relate, FmsForeignExchangeToBillRelate.class);
            update.setId(relate.getId());
            update.setRealIncomeAmount(relate.getRealIncomeAmount());
            update.setForeignExchangeSettlementFee(relate.getForeignExchangeSettlementFee());
            update.setExchangeSettlementRate(shareReqVo.getExchangeSettlementRate());
            update.setOrderId(relate.getOrderId());
            update.setRelatedOrderId(relate.getRelatedOrderId());
            update.setSourceOrderType(relate.getSourceOrderType());

            // 与认领页面共用原公式，各费用项缺少字段时按零计。
            collectionAmountService.calculateFee(update);
            updateBatch.add(update);
        }

        // 计算外汇到账单 实收金额 + 结汇手续费
        for (FmsCollectionClaim fmsCollectionClaim : list) {
            //  结汇手续费
            BigDecimal foreignExchangeSettlementFeeTotal = updateBatch.stream()
                    .filter(relate -> Objects.equals(relate.getOrderId(), fmsCollectionClaim.getOrderId()))
                    .map(FmsCollectionClaimRelate::getForeignExchangeSettlementFee)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            fmsCollectionClaim.setForeignExchangeSettlementFee(
                    AmountUtil.setSevenDecimalPlaces(foreignExchangeSettlementFeeTotal));

            // 实收金额
            BigDecimal realIncomeAmountTotal = updateBatch.stream()
                    .filter(relate -> Objects.equals(relate.getOrderId(), fmsCollectionClaim.getOrderId()))
                    .map(FmsCollectionClaimRelate::getRealIncomeAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            fmsCollectionClaim.setRealIncomeAmount(AmountUtil.setSevenDecimalPlaces(realIncomeAmountTotal));
            fmsCollectionClaim.setTroubleCharge(updateBatch.stream()
                    .filter(row -> Objects.equals(row.getOrderId(), fmsCollectionClaim.getOrderId()))
                    .map(FmsCollectionClaimRelate::getTroubleCharge).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            fmsCollectionClaim.setExchangeSettlementAmountSum(updateBatch.stream()
                    .filter(row -> Objects.equals(row.getOrderId(), fmsCollectionClaim.getOrderId()))
                    .map(FmsCollectionClaimRelate::getExchangeSettlementAmount).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));

        }

        fmsForeignExchangeToBillRelateService.updateBatchById(updateBatch);

        return updateBatch;
    }

    /**
     * 分摊获取实收金额
     *
     * @param realIncomeAmount         剩余实收金额
     * @param residueRealIncomeAmount  分摊实收金额
     * @param remittanceAmount         收汇总额
     * @param fmsCollectionClaimRelate 关联订单信息
     * @return 剩余实收金额
     */
    private BigDecimal getRealIncomeAmount(BigDecimal realIncomeAmount,
                                           BigDecimal residueRealIncomeAmount,
                                           BigDecimal remittanceAmount,
                                           FmsCollectionClaimRelate fmsCollectionClaimRelate) {
        BigDecimal allocated = BigDecimal.ZERO;
        if (realIncomeAmount.signum() > 0 && remittanceAmount.signum() > 0) {
            BigDecimal amount = AmountUtil.multiplySevenPlaces(residueRealIncomeAmount, fmsCollectionClaimRelate.getRemittanceAmount());
            allocated = settingAmountFormat(AmountUtil.divideSevenPlaces(amount, remittanceAmount)).min(realIncomeAmount);
        }
        fmsCollectionClaimRelate.setRealIncomeAmount(allocated);
        // 扣除实际保存的格式化金额，最后一笔取得真实剩余，保持主从合计。
        return realIncomeAmount.subtract(allocated);
    }

    /**
     * 分摊获取结汇手续费
     *
     * @param allocationHandlingFee        剩余分摊手续费
     * @param residueAllocationHandlingFee 分摊手续费
     * @param remittanceAmount             收汇总额
     * @param fmsCollectionClaimRelate     关联订单信息
     * @return 剩余分摊手续费
     */
    private BigDecimal getAllocationHandlingFee(BigDecimal allocationHandlingFee,
                                                BigDecimal residueAllocationHandlingFee,
                                                BigDecimal remittanceAmount,
                                                FmsCollectionClaimRelate fmsCollectionClaimRelate) {
        BigDecimal allocated = BigDecimal.ZERO;
        if (allocationHandlingFee.signum() > 0 && remittanceAmount.signum() > 0) {
            BigDecimal amount = AmountUtil.multiplySevenPlaces(residueAllocationHandlingFee, fmsCollectionClaimRelate.getRemittanceAmount());
            allocated = settingAmountFormat(AmountUtil.divideSevenPlaces(amount, remittanceAmount)).min(allocationHandlingFee);
        }
        fmsCollectionClaimRelate.setForeignExchangeSettlementFee(allocated);
        // 扣除实际保存的格式化金额，最后一笔取得真实剩余，保持主从合计。
        return allocationHandlingFee.subtract(allocated);
    }

    /**
     * 设置外汇到账单关联的订单数量
     *
     * @param records 页面返回数据
     */
    private void setNumberOfRelatedOrderAndCreator(List<FmsForeignExchangeToBillPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> orderIds = records.stream()
                .map(FmsForeignExchangeToBillPageRespVo::getOrderId).toList();

        List<FmsForeignExchangeToBillRelate> relateList = fmsForeignExchangeToBillRelateService.getAllRelateList(orderIds);
        Map<Long, List<FmsCollectionClaimRelate>> relateOrderMap =
                relateList.stream().collect(Collectors.groupingBy(FmsCollectionClaimRelate::getOrderId));

        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        for (FmsForeignExchangeToBillPageRespVo r : records) {
            List<FmsCollectionClaimRelate> fmsCollectionClaimRelates = relateOrderMap.get(r.getOrderId());
            r.setNumberOfRelatedOrder(fmsCollectionClaimRelates.size());
            if (CommonConstants.SYSTEM_BY.equals(r.getCreateBy())) {
                r.setCreateName(systemCreator);
            }
        }

    }

    /**
     * 校验批量提交的数据
     *
     * @param orderIds 外汇到账单主键id集合
     * @return 是否有错
     */
    private BaseResult<Object> checkBatchSubmit(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return BaseResult.ofFail(FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_NOT_ORDER);
        }

        LambdaQueryWrapper<FmsForeignExchangeToBill> queryWrapper = new LambdaQueryWrapper<FmsForeignExchangeToBill>()
                .in(FmsCollectionClaim::getOrderId, orderIds)
                .eq(FmsCollectionClaim::getOrderType, BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue());
        List<FmsForeignExchangeToBill> list = list(queryWrapper);
        // 校验外汇到账单数量
        if (orderIds.size() != list.size()) {
            return BaseResult.ofFail(FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_ORDER_NOT_EXISTS);
        }

        // 校验状态
        if (list.stream().anyMatch(claim ->
                Objects.equals(claim.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))) {
            return BaseResult.ofFail(FmsErrorCode.FOREIGN_EXCHANGE_TO_BILL_SUBMIT_STATUS_ERROR);
        }

        // 校验数据是否可以提交
        for (FmsCollectionClaim fmsCollectionClaim : list) {
            // 判断数据的准确性
            ErrorCodeModel desc = FmsSubmitEnum.getDesc(fmsCollectionClaim.getSubmit());
            if (Objects.nonNull(desc)) {
                return BaseResult.ofFail(desc);
            }
        }
        return null;
    }

    /**
     * 设置单据状态
     *
     * @param orderIds 外汇到账单id集合
     */
    private void setOrderStats(List<Long> orderIds) {
        LambdaUpdateWrapper<FmsForeignExchangeToBill> updateWrapper = new LambdaUpdateWrapper<FmsForeignExchangeToBill>()
                .set(FmsCollectionClaim::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .in(FmsCollectionClaim::getOrderId, orderIds);
        update(updateWrapper);
    }

    /**
     * 在原水单币别及快照上重算费用和损益，主从金额同步保存。
     */
    private List<FmsForeignExchangeToBillRelate> calculationData(List<FmsForeignExchangeToBillEditReqVo.Relate> relates,
                                                                 FmsCollectionClaim claim) {
        collectionAmountService.checkOwner(claim);
        List<FmsForeignExchangeToBillRelate> rows = fmsForeignExchangeToBillRelateService.list(
                new LambdaQueryWrapper<FmsForeignExchangeToBillRelate>().eq(FmsCollectionClaimRelate::getOrderId, claim.getOrderId()));
        Map<Long, FmsForeignExchangeToBillRelate> rowMap = rows.stream()
                .collect(Collectors.toMap(FmsCollectionClaimRelate::getId, Function.identity()));
        if (relates.stream().map(FmsForeignExchangeToBillEditReqVo.Relate::getId).distinct().count() != relates.size()
                || relates.size() != rows.size()) {
            throw new ServiceException(FmsErrorCode.E70850);
        }
        for (FmsForeignExchangeToBillEditReqVo.Relate input : relates) {
            FmsForeignExchangeToBillRelate row = rowMap.get(input.getId());
            if (row == null) {
                throw new ServiceException(FmsErrorCode.E70850);
            }
            row.setForeignExchangeSettlementFee(input.getForeignExchangeSettlementFee());
            row.setExchangeSettlementRate(input.getExchangeSettlementRate());
            row.setRealIncomeAmount(input.getRealIncomeAmount());
            collectionAmountService.calculateFee(row);
        }
        return rows;
    }

    /**
     * 将外汇到账单关联数据回写到其上游收款认领单的对应关联行。
     */
    private void syncSourceCollectionClaimRelates(List<? extends FmsCollectionClaim> foreignBills,
                                                  List<FmsForeignExchangeToBillRelate> foreignRelates) {
        Map<Long, FmsCollectionClaim> foreignBillMap = new HashMap<>();
        for (FmsCollectionClaim foreignBill : foreignBills) {
            foreignBillMap.put(foreignBill.getOrderId(), foreignBill);
        }
        List<Long> sourceBillIds = foreignBills.stream().map(FmsCollectionClaim::getSourceBillId)
                .filter(Objects::nonNull).distinct().toList();
        if (foreignBills.stream().anyMatch(bill -> Objects.isNull(bill.getSourceBillId()))) {
            throw new ServiceException(FmsErrorCode.DATA_ERROR);
        }
        List<FmsCollectionClaimRelate> sourceRelates =
                fmsCollectionClaimRelateService.getBaseMapper().selectAllByOrderIds(sourceBillIds);
        Map<String, FmsCollectionClaimRelate> sourceRelateMap = new HashMap<>();
        for (FmsCollectionClaimRelate sourceRelate : sourceRelates) {
            String key = buildRelateKey(sourceRelate.getOrderId(), sourceRelate.getRelatedOrderId(),
                    sourceRelate.getSourceOrderType());
            if (Objects.nonNull(sourceRelateMap.put(key, sourceRelate))) {
                throw new ServiceException(FmsErrorCode.DATA_ERROR);
            }
        }

        List<FmsCollectionClaimRelate> sourceUpdates = Lists.newArrayList();
        for (FmsForeignExchangeToBillRelate foreignRelate : foreignRelates) {
            FmsCollectionClaim foreignBill = foreignBillMap.get(foreignRelate.getOrderId());
            FmsCollectionClaimRelate sourceRelate = sourceRelateMap.get(buildRelateKey(
                    foreignBill.getSourceBillId(), foreignRelate.getRelatedOrderId(), foreignRelate.getSourceOrderType()));
            if (Objects.isNull(sourceRelate)) {
                throw new ServiceException(FmsErrorCode.DATA_ERROR);
            }
            sourceRelate.setForeignExchangeSettlementFee(foreignRelate.getForeignExchangeSettlementFee());
            sourceRelate.setExchangeGainOrLoss(foreignRelate.getExchangeGainOrLoss());
            sourceRelate.setTroubleCharge(foreignRelate.getTroubleCharge());
            sourceRelate.setExchangeSettlementRate(foreignRelate.getExchangeSettlementRate());
            sourceRelate.setRealIncomeAmount(foreignRelate.getRealIncomeAmount());
            sourceUpdates.add(sourceRelate);
        }
        fmsCollectionClaimRelateService.updateBatchById(sourceUpdates);
    }

    /**
     * 生成上游关联行匹配键。
     */
    private String buildRelateKey(Long orderId, Long relatedOrderId, Integer sourceOrderType) {
        return orderId + ":" + relatedOrderId + ":" + sourceOrderType;
    }

    /**
     * 生成收款单
     *
     * @param orderIds 外汇到账单主键id
     */
    private void generateCollection(List<Long> orderIds) {
        List<FmsForeignExchangeToBill> claims = listByIds(orderIds);
        if (CollUtil.isEmpty(claims)) {
            return;
        }
        List<FmsForeignExchangeToBillRelate> relateList = fmsForeignExchangeToBillRelateService.getAllRelateList(orderIds);
        Map<Long, List<FmsCollectionClaimRelate>> relateMap = relateList.stream()
                .collect(Collectors.groupingBy(FmsCollectionClaimRelate::getOrderId));

        List<FmsCollectionConvertVo> fmsCollectionConvertList = Lists.newArrayList();
        for (FmsCollectionClaim collectionClaim : claims) {
            // 设置基础信息
            FmsCollectionConvertVo fmsCollectionConvertVo = new FmsCollectionConvertVo();
            FmsCollectionConvertVo.FmsReceivedClaim claim = new FmsCollectionConvertVo.FmsReceivedClaim();
            BeanUtil.copyProperties(collectionClaim, claim);
            claim.setSourceBillId(collectionClaim.getOrderId());
            fmsCollectionConvertVo.setClaim(claim);

            // 设置关联信息
            List<FmsCollectionConvertVo.FmsReceivedClaimRelate> relates = Lists.newArrayList();
            List<FmsCollectionClaimRelate> fmsCollectionClaimRelates = relateMap.get(collectionClaim.getOrderId());
            for (FmsCollectionClaimRelate fmsCollectionClaimRelate : fmsCollectionClaimRelates) {
                FmsCollectionConvertVo.FmsReceivedClaimRelate claimRelate =
                        new FmsCollectionConvertVo.FmsReceivedClaimRelate();
                BeanUtil.copyProperties(fmsCollectionClaimRelate, claimRelate);
                relates.add(claimRelate);
            }
            fmsCollectionConvertVo.setRelates(relates);
            fmsCollectionConvertList.add(fmsCollectionConvertVo);
        }
        fmsCollectionService.foreignExchangeToBillGenerateCollection(fmsCollectionConvertList);
    }

    /**
     * 漏斗筛选-认领人
     *
     * @return 认领人集合
     */
    public BaseResult<List<DownListVo>> listClaimant() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<DownListVo> downListVos = baseMapper.listClaimant(new PermissionParamVo(), user.getOrgId());
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        downListVos.forEach(item -> {
            if (Objects.equals(item.getId(), CommonConstants.SYSTEM_BY)) {
                item.setValue(nullStr);
            }
        });
        return BaseResult.ofSuccess(downListVos);
    }

    /**
     * 漏斗筛选-收款账户
     *
     * @return 收款账户集合
     */
    public BaseResult<List<DownListVo>> listAccount(FmsForeignExchangeToBillPageReqVo billPageSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<DownListVo> downListVos = baseMapper.listAccount(new PermissionParamVo(), user.getOrgId(), billPageSelVo.getOrderType());
        return BaseResult.ofSuccess(downListVos);
    }

    public void generateForeignExchangeToBill() {
    }
}
