package com.huake.erp.fms.service.cancel;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsCollectionMapper;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.service.FmsCollectionAmountService;
import com.huake.erp.fms.service.FmsCollectionClaimRelateService;
import com.huake.erp.fms.vo.resp.FmsForeignExchangeToBillCancelVo;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderTraceService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 收款单作废服务类
 *
 * @author heyangyang
 * @since 2024-11-13
 */
@Service
@Slf4j
public class FmsCollectionCancelService extends ServiceImpl<FmsCollectionMapper, FmsCollectionClaim> {

    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private FmsCollectionClaimRelateService fmsCollectionClaimRelateService;
    @Resource
    private FmsCollectionAmountService collectionAmountService;

    /**
     * 收款单红冲调整
     *
     * @param claimId 收款认领单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void redFlush(Long claimId) {
        log.info("解除认领触发收款红冲，claimId={}", claimId);
        // 根据收款认领单获取未完全红冲的收款单
        List<FmsCollectionClaim> fmsCollectionClaims = baseMapper
                .selectCancelCollectionByClaimId(claimId);

        if (CollUtil.isEmpty(fmsCollectionClaims)) {
            return;
        }
        // 新增收款单红单
        List<FmsCollectionClaim> claimInsertBatch = Lists.newArrayList();
        // 新增收款单管理按订单红单
        List<FmsCollectionClaimRelate> claimRelateInsertBatch = Lists.newArrayList();
        // 新增红单溯源信息
        List<WmsOrderTrace> wmsOrderTraces = com.google.common.collect.Lists.newArrayList();

        // 收款单
        List<Long> orderIdList = Lists.newArrayList();
        // 原单数据
        List<Long> sourceBillIdList = Lists.newArrayList();

        // 收款单关联单据
        for (FmsCollectionClaim fmsCollectionClaim : fmsCollectionClaims) {
            orderIdList.add(fmsCollectionClaim.getOrderId());
            sourceBillIdList.add(fmsCollectionClaim.getSourceBillId());
        }
        // 收款单关联单据
        List<FmsCollectionClaimRelate> fmsCollectionClaimRelates = fmsCollectionClaimRelateService.getAllRelateList(orderIdList);
        // 收款单关联的订单map信息
        Map<Long, List<FmsCollectionClaimRelate>> claimRelateMap = fmsCollectionClaimRelates.stream()
                .collect(Collectors.groupingBy(FmsCollectionClaimRelate::getOrderId));
        // 历史红单用于精确冲减剩余额，不按红冲当天汇率重估。
        List<FmsCollectionClaim> redCollectionClaims = previousRedBills(orderIdList);
        // 历史红单订单map信息
        Map<Long, List<FmsCollectionClaim>> redClaimMap = redCollectionClaims.stream()
                .collect(Collectors.groupingBy(FmsCollectionClaim::getSourceBillId));
        Map<Long, List<FmsCollectionClaimRelate>> redRelateMap = MapUtil.newHashMap();
        if (CollUtil.isNotEmpty(redCollectionClaims)) {
            // 红单的关联订单map信息
            List<FmsCollectionClaimRelate> redRelates = fmsCollectionClaimRelateService
                    .getAllRelateList(redCollectionClaims.stream().map(FmsCollectionClaim::getOrderId).toList());
            redRelateMap.putAll(redRelates.stream()
                    .collect(Collectors.groupingBy(FmsCollectionClaimRelate::getOrderId)));
        }
        for (FmsCollectionClaim fmsCollectionClaim : fmsCollectionClaims) {
            // 收款单关联订单
            List<FmsCollectionClaimRelate> fmsCollectionClaimRelate = claimRelateMap.get(fmsCollectionClaim.getOrderId());
            if (fmsCollectionClaimRelate == null) {
                throw new ServiceException(FmsErrorCode.E70850);
            }
            //获取红单
            List<FmsCollectionClaim> redClaim = redClaimMap.get(fmsCollectionClaim.getOrderId());
            List<Long> redRelateOrderIdList = CollUtil.newArrayList();
            if (CollUtil.isNotEmpty(redClaim)) {
                // 红单关联订单
                ArrayList<List<FmsCollectionClaimRelate>> redClaimRelateListList = MapUtil.valuesOfKeys(redRelateMap,
                        redClaim.stream().map(FmsCollectionClaim::getOrderId).iterator());
                // 红单关联订单源单id
                redRelateOrderIdList.addAll(redClaimRelateListList.stream().filter(Objects::nonNull).flatMap(List::stream)
                        .map(FmsCollectionClaimRelate::getRelatedOrderId).collect(Collectors.toList()));
            }
            // 适配旧数据获取未红冲的关联订单作为本次红冲订单
            // 新数据本身不存在已红冲的关联订单，全部为未红冲，因此也可适配
            List<FmsCollectionClaimRelate> unRedRelateList = fmsCollectionClaimRelate.stream()
                    .filter(v -> !redRelateOrderIdList.contains(v.getRelatedOrderId())).toList();
            if (CollUtil.isEmpty(unRedRelateList)) {
                continue;
            }
            // 新增收款单
            FmsCollectionClaim claimInsert = getCollectionClaim(
                    claimInsertBatch,
                    fmsCollectionClaim,
                    unRedRelateList,
                    redClaim == null ? List.of() : redClaim);

            // 收款单关联订单
            unRedRelateList.forEach(v -> {
                FmsCollectionClaimRelate claimRelateInsert = new FmsCollectionClaimRelate();
                BeanUtil.copyProperties(v, claimRelateInsert);
                claimRelateInsert.setOrderId(claimInsert.getOrderId());
                claimRelateInsert.setExchangeSettlementAmount(getAmountNegate(v.getExchangeSettlementAmount()));
                claimRelateInsert.setRealIncomeAmount(getAmountNegate(v.getRealIncomeAmount()));
                claimRelateInsert.setOrderAmount(getAmountNegate(v.getOrderAmount()));
                claimRelateInsert.setRemittanceAmount(getAmountNegate(v.getRemittanceAmount()));
                claimRelateInsert.setForeignExchangeCollectionFee(getAmountNegate(v.getForeignExchangeCollectionFee()));
                claimRelateInsert.setForeignExchangeSettlementFee(getAmountNegate(v.getForeignExchangeSettlementFee()));
                claimRelateInsert.setExchangeGainOrLoss(getAmountNegate(v.getExchangeGainOrLoss()));
                claimRelateInsert.setTroubleCharge(getAmountNegate(v.getTroubleCharge()));
                claimRelateInsert.setId(IdWorker.getId(claimRelateInsert));
                claimRelateInsertBatch.add(claimRelateInsert);
            });
            // 源收款单已红冲金额
            fmsCollectionClaim.setRedFlushedAmount(Objects.isNull(fmsCollectionClaim.getRedFlushedAmount())
                    ? getAmountNegate(claimInsert.getArrivalAmount())
                    : fmsCollectionClaim.getRedFlushedAmount().add(getAmountNegate(claimInsert.getArrivalAmount())));
            fmsCollectionClaim.setIsAbnormal(Boolean.FALSE);
            // 订单溯源
            WmsOrderTrace wmsOrderTrace = new WmsOrderTrace();
            wmsOrderTrace.setOrderType(BizSourceBillTypeEnum.RECEIPT.getValue());
            wmsOrderTrace.setOrderId(claimInsert.getOrderId());
            wmsOrderTrace.setOrderCode(claimInsert.getOrderCode());
            wmsOrderTrace.setPreOrderId(fmsCollectionClaim.getOrderId());
            wmsOrderTrace.setTraceTime(System.currentTimeMillis());
            wmsOrderTraces.add(wmsOrderTrace);
        }
        if (claimInsertBatch.isEmpty()) {
            return;
        }
        // 批量新增收款单红单信息
        baseMapper.insertBatchSomeColumn(claimInsertBatch);
        // 批量新增收款单红单关联订单信息
        fmsCollectionClaimRelateService.saveBatch(claimRelateInsertBatch);
        // 批量更新收款单已红冲金额信息
        this.updateBatchById(fmsCollectionClaims);
        // 批量新增订单溯源信息
        orderTraceService.saveBatch(wmsOrderTraces);
    }

    @NotNull
    private FmsCollectionClaim getCollectionClaim(List<FmsCollectionClaim> claimInsertBatch,
                                                  FmsCollectionClaim fmsCollectionClaim,
                                                  List<FmsCollectionClaimRelate> unRedRelateList,
                                                  List<FmsCollectionClaim> previousRedBills) {
        FmsCollectionClaim claimInsert = new FmsCollectionClaim();
        BeanUtil.copyProperties(fmsCollectionClaim, claimInsert);
        claimInsert.setOrderId(IdWorker.getId());
        claimInsert.setIsRedBill(Boolean.TRUE);
        claimInsert.setIsAbnormal(Boolean.FALSE);
        claimInsert.setRedFlushedAmount(BigDecimal.ZERO);

        // 生成收款单编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.COLLECTION_SHEET,
                BizSourceBillTypeEnum.RECEIPT, claimInsert.getOrderId(), StringUtils.EMPTY, claimInsert.getOrgId(), claimInsert.getTenantId());
        claimInsert.setOrderCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        claimInsert.setExchangeSettlementAmountSum(getAmountNegate(unRedRelateList.stream()
                .map(FmsCollectionClaimRelate::getExchangeSettlementAmount).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        // 实收总额
        claimInsert.setRealIncomeAmount(getAmountNegate(unRedRelateList.stream()
                .map(FmsCollectionClaimRelate::getRealIncomeAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        //手续费总额
        claimInsert.setTroubleCharge(getAmountNegate(unRedRelateList.stream()
                .map(FmsCollectionClaimRelate::getTroubleCharge)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        // 收回金额金额总额
        claimInsert.setRemittanceAmount(getAmountNegate(unRedRelateList.stream()
                .map(FmsCollectionClaimRelate::getRemittanceAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        // 本入口一次解除全部尚未红冲的认领，直接冲减剩余额，保留最后一笔尾差。
        collectionAmountService.reverseRemaining(fmsCollectionClaim, previousRedBills, claimInsert);

        claimInsert.setSourceBillId(fmsCollectionClaim.getOrderId());
        claimInsert.setSourceBillType(BizSourceBillTypeEnum.RECEIPT.getValue());
        claimInsert.setCreateTime(new Date());
        claimInsert.setUpdateTime(new Date());
        claimInsertBatch.add(claimInsert);
        return claimInsert;
    }

    /**
     * 收款单作废调整
     *
     * @param saleId          销售订单id
     * @param sourceOrderType 来源订单类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCancelOrder(Long saleId, Integer sourceOrderType) {
        log.info("销售订单触发收款红冲，saleId={}, sourceOrderType={}", saleId, sourceOrderType);
        List<FmsForeignExchangeToBillCancelVo> list = baseMapper
                .selectCancelCollection(saleId, sourceOrderType, BizSourceBillTypeEnum.RECEIPT.getValue());

        if (CollUtil.isEmpty(list)) {
            return;
        }

        // 新增收款单红单
        List<FmsCollectionClaim> claimInsertBatch = Lists.newArrayList();
        // 新增收款单管理按订单红单
        List<FmsCollectionClaimRelate> claimRelateInsertBatch = Lists.newArrayList();
        // 新增红单溯源信息
        List<WmsOrderTrace> wmsOrderTraces = com.google.common.collect.Lists.newArrayList();

        List<Long> orderIdList = list.stream().map(FmsForeignExchangeToBillCancelVo::getOrderId).toList();
        List<FmsCollectionClaim> fmsCollectionClaims = listByIds(orderIdList);
        List<FmsCollectionClaimRelate> allRows = fmsCollectionClaimRelateService.getAllRelateList(orderIdList);
        Map<Long, List<FmsCollectionClaimRelate>> rowsByOrder = allRows.stream()
                .collect(Collectors.groupingBy(FmsCollectionClaimRelate::getOrderId));
        Map<Long, List<FmsCollectionClaim>> redByOrder = previousRedBills(orderIdList).stream()
                .collect(Collectors.groupingBy(FmsCollectionClaim::getSourceBillId));
        List<Long> relatedOrderIdList = new ArrayList<>();

        for (FmsCollectionClaim fmsCollectionClaim : fmsCollectionClaims) {
            FmsCollectionClaim remaining = new FmsCollectionClaim();
            collectionAmountService.reverseRemaining(fmsCollectionClaim,
                    redByOrder.getOrDefault(fmsCollectionClaim.getOrderId(), List.of()), remaining);
            if (remaining.getArrivalAmount().signum() == 0 && remaining.getReceivedAmountCNY().signum() == 0) {
                continue;
            }
            List<FmsCollectionClaimRelate> receiptRows = rowsByOrder.getOrDefault(fmsCollectionClaim.getOrderId(), List.of());
            List<FmsCollectionClaimRelate> selected = receiptRows.stream()
                    .filter(row -> Objects.equals(row.getRelatedOrderId(), saleId)
                            && Objects.equals(row.getSourceOrderType(), sourceOrderType)
                            && !BizOrderIsCancelEnum.CANCEL.getValue().equals(row.getIsCancel())).toList();
            if (selected.isEmpty()) {
                continue;
            }
            if (selected.size() != 1) {
                throw new ServiceException(FmsErrorCode.COLLECTION_AMOUNT_BASIS_INVALID);
            }
            FmsCollectionClaimRelate fmsCollectionClaimRelate = selected.get(0);
            relatedOrderIdList.add(fmsCollectionClaimRelate.getId());
            FmsCollectionClaim claimInsert = getFmsCollectionClaim(fmsCollectionClaim, fmsCollectionClaimRelate,
                    receiptRows, remaining);
            fmsCollectionClaim.setRedFlushedAmount((fmsCollectionClaim.getRedFlushedAmount() == null
                    ? BigDecimal.ZERO : fmsCollectionClaim.getRedFlushedAmount()).subtract(claimInsert.getArrivalAmount()));
            claimInsertBatch.add(claimInsert);

            // 收款单关联订单
            FmsCollectionClaimRelate claimRelateInsert = new FmsCollectionClaimRelate();
            BeanUtil.copyProperties(fmsCollectionClaimRelate, claimRelateInsert);
            claimRelateInsert.setOrderId(claimInsert.getOrderId());
            claimRelateInsert.setExchangeSettlementAmount(getAmountNegate(fmsCollectionClaimRelate.getExchangeSettlementAmount()));
            claimRelateInsert.setRealIncomeAmount(getAmountNegate(fmsCollectionClaimRelate.getRealIncomeAmount()));
            claimRelateInsert.setOrderAmount(getAmountNegate(fmsCollectionClaimRelate.getOrderAmount()));
            claimRelateInsert.setRemittanceAmount(getAmountNegate(fmsCollectionClaimRelate.getRemittanceAmount()));
            claimRelateInsert.setForeignExchangeCollectionFee(getAmountNegate(fmsCollectionClaimRelate.getForeignExchangeCollectionFee()));
            claimRelateInsert.setForeignExchangeSettlementFee(getAmountNegate(fmsCollectionClaimRelate.getForeignExchangeSettlementFee()));
            claimRelateInsert.setExchangeGainOrLoss(getAmountNegate(fmsCollectionClaimRelate.getExchangeGainOrLoss()));
            claimRelateInsert.setTroubleCharge(getAmountNegate(fmsCollectionClaimRelate.getTroubleCharge()));
            claimRelateInsert.setId(IdWorker.getId(claimRelateInsert));
            claimRelateInsertBatch.add(claimRelateInsert);

            // 订单溯源
            WmsOrderTrace wmsOrderTrace = new WmsOrderTrace();
            wmsOrderTrace.setOrderType(BizSourceBillTypeEnum.RECEIPT.getValue());
            wmsOrderTrace.setOrderId(claimInsert.getOrderId());
            wmsOrderTrace.setOrderCode(claimInsert.getOrderCode());
            wmsOrderTrace.setPreOrderId(fmsCollectionClaim.getOrderId());
            wmsOrderTrace.setTraceTime(System.currentTimeMillis());
            wmsOrderTraces.add(wmsOrderTrace);
        }

        if (claimInsertBatch.isEmpty()) {
            return;
        }
        updateBatchById(fmsCollectionClaims);
        // 原收款单关联单据增加作废标识
        LambdaUpdateWrapper<FmsCollectionClaimRelate> updateWrapper = new LambdaUpdateWrapper<FmsCollectionClaimRelate>()
                .set(FmsCollectionClaimRelate::getIsCancel, BizOrderIsCancelEnum.CANCEL.getValue())
                .in(FmsCollectionClaimRelate::getId, relatedOrderIdList);
        fmsCollectionClaimRelateService.update(updateWrapper);
        // 批量新增收款单红单信息
        baseMapper.insertBatchSomeColumn(claimInsertBatch);
        // 批量新增收款单红单关联订单信息
        fmsCollectionClaimRelateService.getBaseMapper().insertBatchSomeColumn(claimRelateInsertBatch);
        // 批量新增订单溯源信息
        orderTraceService.saveBatch(wmsOrderTraces);
    }

    /**
     * 单笔销售订单红冲沿用原收款单已落位金额，最后一笔消化历史尾差。
     */
    private FmsCollectionClaim getFmsCollectionClaim(FmsCollectionClaim fmsCollectionClaim,
                                                     FmsCollectionClaimRelate fmsCollectionClaimRelate,
                                                     List<FmsCollectionClaimRelate> receiptRows,
                                                     FmsCollectionClaim remaining) {
        FmsCollectionClaim claimInsert = new FmsCollectionClaim();
        BeanUtil.copyProperties(fmsCollectionClaim, claimInsert);
        claimInsert.setOrderId(IdWorker.getId());
        claimInsert.setIsRedBill(Boolean.TRUE);

        // 生成收款单编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.COLLECTION_SHEET,
                BizSourceBillTypeEnum.RECEIPT, claimInsert.getOrderId(), StringUtils.EMPTY, claimInsert.getOrgId(), claimInsert.getTenantId());
        claimInsert.setOrderCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        claimInsert.setExchangeSettlementAmountSum(getAmountNegate(fmsCollectionClaimRelate.getExchangeSettlementAmount()));
        claimInsert.setRealIncomeAmount(getAmountNegate(fmsCollectionClaimRelate.getRealIncomeAmount()));
        claimInsert.setTroubleCharge(getAmountNegate(fmsCollectionClaimRelate.getTroubleCharge()));
        claimInsert.setRemittanceAmount(getAmountNegate(fmsCollectionClaimRelate.getRemittanceAmount()));
        claimInsert.setArrivalAmount(getAmountNegate(fmsCollectionClaim.getArrivalAmount()));
        claimInsert.setReceivedAmountCNY(getAmountNegate(fmsCollectionClaim.getReceivedAmountCNY()));

        long activeCount = receiptRows.stream()
                .filter(row -> !BizOrderIsCancelEnum.CANCEL.getValue().equals(row.getIsCancel())).count();
        if (activeCount == 1) {
            claimInsert.setArrivalAmount(remaining.getArrivalAmount());
            claimInsert.setReceivedAmountCNY(remaining.getReceivedAmountCNY());
        } else {
            collectionAmountService.copyArrivalPart(fmsCollectionClaim, receiptRows,
                    List.of(fmsCollectionClaimRelate), claimInsert);
            claimInsert.setArrivalAmount(claimInsert.getArrivalAmount().negate());
            claimInsert.setReceivedAmountCNY(claimInsert.getReceivedAmountCNY().negate());
            if (claimInsert.getArrivalAmount().compareTo(remaining.getArrivalAmount()) < 0
                    || claimInsert.getReceivedAmountCNY().compareTo(remaining.getReceivedAmountCNY()) < 0) {
                throw new ServiceException(FmsErrorCode.COLLECTION_AMOUNT_BASIS_INVALID);
            }
        }
        claimInsert.setRedFlushedAmount(BigDecimal.ZERO);
        claimInsert.setIsAbnormal(Boolean.FALSE);

        claimInsert.setSourceBillId(fmsCollectionClaim.getOrderId());
        claimInsert.setSourceBillType(BizSourceBillTypeEnum.RECEIPT.getValue());
        claimInsert.setCreateTime(new Date());
        claimInsert.setUpdateTime(new Date());
        // 到账人民币计算
        return claimInsert;
    }

    /**
     * 批量读取有效历史红单，供剩余到账原币与本位币金额精确冲减。
     */
    private List<FmsCollectionClaim> previousRedBills(List<Long> sourceIds) {
        return list(new LambdaQueryWrapper<FmsCollectionClaim>()
                .in(FmsCollectionClaim::getSourceBillId, sourceIds)
                .eq(FmsCollectionClaim::getOrderType, BizSourceBillTypeEnum.RECEIPT.getValue())
                .eq(FmsCollectionClaim::getIsRedBill, Boolean.TRUE)
                .eq(FmsCollectionClaim::getSourceBillType, BizSourceBillTypeEnum.RECEIPT.getValue())
                .and(wrapper -> wrapper.isNull(FmsCollectionClaim::getOrderStatus)
                        .or().ne(FmsCollectionClaim::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue()))
                .eq(FmsCollectionClaim::getOrgId, SecurityUtil.getSimpleUser().getOrgId()));
    }

    /**
     * 获取反向值
     *
     * @param amount 金额
     * @return 金额反值
     */
    private BigDecimal getAmountNegate(BigDecimal amount) {
        if (Objects.isNull(amount)) {
            return null;
        }
        return amount.negate();
    }


}
