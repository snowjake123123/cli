package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.dao.BizEcommerceOutboundBaseMapper;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOutboundBase;
import com.huake.erp.business.enums.BizEcommerceOrderTypeEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.business.vo.req.OrderPriceTransmissionVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import com.huake.erp.workbenches.service.StatTimeOrderCollectionService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 电商订单收款回写服务
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Service
public class BizEcommerceOrderReceiptService {

    @Resource
    private BizEcommerceOrderService bizEcommerceOrderService;
    @Resource
    private BizEcommerceOrderStatusRefreshService bizEcommerceOrderStatusRefreshService;
    @Resource
    private BizEcommerceOutboundBaseMapper bizEcommerceOutboundBaseMapper;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private StatTimeOrderCollectionService statTimeOrderCollectionService;

    /**
     * 回写电商订单收款状态
     *
     * @param sourceOrderType       来源订单类型
     * @param orderPriceTransmissions 收款金额信息
     * @param statTimeOrderCollections 实时收款统计
     * @param receiptStateMap       收款状态回写结果
     * @param updateSaleOrderStatus 是否同步刷新订单状态
     */
    public void updateReceiptStatus(Integer sourceOrderType,
                                    List<OrderPriceTransmissionVo> orderPriceTransmissions,
                                    List<StatTimeOrderCollection> statTimeOrderCollections,
                                    Map<Long, Integer> receiptStateMap,
                                    boolean updateSaleOrderStatus) {
        if (CollUtil.isEmpty(orderPriceTransmissions)) {
            return;
        }
        List<Long> orderIds = orderPriceTransmissions.stream().map(OrderPriceTransmissionVo::getId).toList();
        List<BizEcommerceOrderBase> orderBases = bizEcommerceOrderService.listByIds(orderIds);
        if (CollUtil.isEmpty(orderBases) || !NumberUtil.equals(orderPriceTransmissions.size(), orderBases.size())) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }

        Map<Long, BigDecimal> amountMap = orderPriceTransmissions.stream()
                .collect(Collectors.toMap(OrderPriceTransmissionVo::getId, OrderPriceTransmissionVo::getPrice));
        BigDecimal threshold = getReceiptStatusThreshold();
        List<BizEcommerceOrderBase> updateBatch = new ArrayList<>(orderBases.size());
        Map<Long, Integer> orderReceiptStatusMap = new HashMap<>(orderBases.size());
        for (BizEcommerceOrderBase orderBase : orderBases) {
            BigDecimal price = amountMap.getOrDefault(orderBase.getOrderId(), BigDecimal.ZERO);
            BigDecimal receiptAmount = Objects.isNull(orderBase.getReceiptAmount())
                    ? BigDecimal.ZERO : orderBase.getReceiptAmount();
            receiptAmount = receiptAmount.add(price);

            BizEcommerceOrderBase update = new BizEcommerceOrderBase();
            update.setOrderId(orderBase.getOrderId());
            update.setReceiptAmount(receiptAmount);
            Integer receiptStatus = calculateReceiptStatusToWrite(receiptAmount, orderBase.getTotalOrderAmount(),
                    threshold, orderBase.getReceiptStatus());
            if (Objects.nonNull(receiptStatus)) {
                update.setReceiptStatus(receiptStatus);
                orderReceiptStatusMap.put(update.getOrderId(), receiptStatus);
            }
            updateBatch.add(update);
            receiptStateMap.put(update.getOrderId(), getDisplayReceiptStatus(orderBase.getReceiptStatus(), receiptStatus));
        }

        fillReceiptUpdateInfo(updateBatch);
        bizEcommerceOrderService.updateReceiptInfos(updateBatch);
        updateOutboundReceiptStatus(sourceOrderType, orderReceiptStatusMap);

        fillStatTimeOrderInfo(statTimeOrderCollections, orderBases);
        if (CollUtil.isNotEmpty(statTimeOrderCollections)) {
            statTimeOrderCollectionService.insertBatch(statTimeOrderCollections);
        }

        if (updateSaleOrderStatus) {
            orderIds.forEach(bizEcommerceOrderStatusRefreshService::refreshByOrderId);
        }
    }

    /**
     * 回滚电商订单收款状态
     *
     * @param sourceOrderType       来源订单类型
     * @param orderList             关联订单
     * @param cancelAmountMap       回滚金额
     * @param updateSaleOrderStatus 是否同步刷新订单状态
     */
    public void cancelReceiptStatus(Integer sourceOrderType,
                                    List<FmsCollectionClaimRelate> orderList,
                                    Map<Long, BigDecimal> cancelAmountMap,
                                    boolean updateSaleOrderStatus) {
        if (CollUtil.isEmpty(orderList)) {
            return;
        }
        List<BizEcommerceOrderBase> orderBases = bizEcommerceOrderService.listByIds(orderList.stream()
                .map(FmsCollectionClaimRelate::getRelatedOrderId).toList());
        if (CollUtil.isEmpty(orderBases)) {
            return;
        }
        BigDecimal threshold = getReceiptStatusThreshold();
        List<BizEcommerceOrderBase> updateBatch = new ArrayList<>(orderBases.size());
        Map<Long, Integer> orderReceiptStatusMap = new HashMap<>(orderBases.size());
        for (BizEcommerceOrderBase orderBase : orderBases) {
            BigDecimal cancelAmount = cancelAmountMap.getOrDefault(orderBase.getOrderId(), BigDecimal.ZERO);
            BigDecimal receiptAmount = Objects.isNull(orderBase.getReceiptAmount())
                    ? BigDecimal.ZERO : orderBase.getReceiptAmount();
            receiptAmount = receiptAmount.subtract(cancelAmount);
            if (NumberUtil.isLessOrEqual(receiptAmount, BigDecimal.ZERO)) {
                receiptAmount = BigDecimal.ZERO;
            }

            BizEcommerceOrderBase update = new BizEcommerceOrderBase();
            update.setOrderId(orderBase.getOrderId());
            update.setReceiptAmount(receiptAmount);
            Integer receiptStatus = calculateReceiptStatusToWrite(receiptAmount, orderBase.getTotalOrderAmount(),
                    threshold, orderBase.getReceiptStatus());
            if (Objects.nonNull(receiptStatus)) {
                update.setReceiptStatus(receiptStatus);
                orderReceiptStatusMap.put(update.getOrderId(), receiptStatus);
            }
            updateBatch.add(update);
        }
        fillReceiptUpdateInfo(updateBatch);
        bizEcommerceOrderService.updateReceiptInfos(updateBatch);
        updateOutboundReceiptStatus(sourceOrderType, orderReceiptStatusMap);

        if (updateSaleOrderStatus) {
            orderBases.stream().map(BizEcommerceOrderBase::getOrderId)
                    .forEach(bizEcommerceOrderStatusRefreshService::refreshByOrderId);
        }
    }

    private BigDecimal getReceiptStatusThreshold() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return sysParamSettingService.getBigDecimalValue(SysParamKeyEnum.SALES_ORDER_RECEIPT_STATUS,
                simpleUser.getOrgId());
    }

    /**
     * 电商订单收款状态按两态处理：
     * 1. 金额小于等于0时回写未收款；
     * 2. 订单金额或阈值无效时，仅回写收款金额，不改状态；
     * 3. 达到阈值时回写已收款，未达到阈值保持原状态。
     *
     * @param receiptAmount 当前收款金额
     * @param totalOrderAmount 订单总金额
     * @param threshold 收款阈值
     * @param currentReceiptStatus 当前收款状态
     * @return 需要写库的收款状态；为空表示保持原状态
     */
    private Integer calculateReceiptStatusToWrite(BigDecimal receiptAmount,
                                                  BigDecimal totalOrderAmount,
                                                  BigDecimal threshold,
                                                  Integer currentReceiptStatus) {
        Integer targetReceiptStatus = null;
        if (NumberUtil.isLessOrEqual(receiptAmount, BigDecimal.ZERO)) {
            targetReceiptStatus = BizReceiptStatusEnum.UN_RECEIPT.getValue();
        } else if (isValidReceiptStatusCondition(totalOrderAmount, threshold)
                && NumberUtil.isGreaterOrEqual(receiptAmount, totalOrderAmount.multiply(threshold))) {
            targetReceiptStatus = BizReceiptStatusEnum.RECEIPTED.getValue();
        }
        if (Objects.isNull(targetReceiptStatus) || Objects.equals(targetReceiptStatus, currentReceiptStatus)) {
            return null;
        }
        return targetReceiptStatus;
    }

    private Integer getDisplayReceiptStatus(Integer currentReceiptStatus, Integer newReceiptStatus) {
        if (Objects.nonNull(newReceiptStatus)) {
            return newReceiptStatus;
        }
        return Objects.nonNull(currentReceiptStatus)
                ? currentReceiptStatus : BizReceiptStatusEnum.UN_RECEIPT.getValue();
    }

    private boolean isValidReceiptStatusCondition(BigDecimal totalOrderAmount, BigDecimal threshold) {
        return Objects.nonNull(totalOrderAmount)
                && totalOrderAmount.compareTo(BigDecimal.ZERO) > 0
                && Objects.nonNull(threshold)
                && threshold.compareTo(BigDecimal.ZERO) > 0;
    }

    private void fillReceiptUpdateInfo(List<BizEcommerceOrderBase> updateBatch) {
        if (CollUtil.isEmpty(updateBatch)) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long updateBy = JHLongUtil.isNotNullOrZero(simpleUser.getOriginalUserId())
                ? simpleUser.getOriginalUserId() : simpleUser.getUserId();
        Date updateTime = new Date();
        for (BizEcommerceOrderBase update : updateBatch) {
            // 专用 SQL 不走 MyBatis-Plus 自动填充，需要手动补审计字段。
            update.setUpdateBy(updateBy);
            update.setUpdateTime(updateTime);
        }
    }

    private void fillStatTimeOrderInfo(List<StatTimeOrderCollection> statTimeOrderCollections,
                                       List<BizEcommerceOrderBase> orderBases) {
        if (CollUtil.isEmpty(statTimeOrderCollections) || CollUtil.isEmpty(orderBases)) {
            return;
        }
        Map<Long, BizEcommerceOrderBase> orderMap = orderBases.stream()
                .collect(Collectors.toMap(BizEcommerceOrderBase::getOrderId, Function.identity()));
        for (StatTimeOrderCollection statTimeOrderCollection : statTimeOrderCollections) {
            BizEcommerceOrderBase orderBase = orderMap.get(statTimeOrderCollection.getSaleOrderId());
            if (Objects.isNull(orderBase)) {
                continue;
            }
            statTimeOrderCollection.setDeptId(orderBase.getSaleDepartmentId());
            statTimeOrderCollection.setDeptName(orderBase.getSaleDepartment());
            if (Objects.isNull(statTimeOrderCollection.getOriginalCustomerId())) {
                statTimeOrderCollection.setOriginalCustomerId(orderBase.getOriginalCustomerId());
            }
        }
    }

    private void updateOutboundReceiptStatus(Integer sourceOrderType, Map<Long, Integer> orderReceiptStatusMap) {
        if (CollUtil.isEmpty(orderReceiptStatusMap)) {
            return;
        }
        BizEcommerceOrderTypeEnum orderTypeEnum = getOrderTypeEnum(sourceOrderType);
        if (Objects.isNull(orderTypeEnum)) {
            return;
        }
        List<BizEcommerceOutboundBase> outboundBases = bizEcommerceOutboundBaseMapper.selectList(
                new LambdaQueryWrapper<BizEcommerceOutboundBase>()
                        .eq(BizEcommerceOutboundBase::getSourceBillType, sourceOrderType)
                        .in(BizEcommerceOutboundBase::getSourceBillId, orderReceiptStatusMap.keySet())
                        .eq(BizEcommerceOutboundBase::getDeleteFlag, 0));
        if (CollUtil.isEmpty(outboundBases)) {
            return;
        }
        List<BizEcommerceOutboundBase> updateList = new ArrayList<>(outboundBases.size());
        for (BizEcommerceOutboundBase outboundBase : outboundBases) {
            Integer receiptStatus = orderReceiptStatusMap.get(outboundBase.getSourceBillId());
            if (Objects.isNull(receiptStatus) || Objects.equals(outboundBase.getReceiptStatus(), receiptStatus)) {
                continue;
            }
            BizEcommerceOutboundBase update = new BizEcommerceOutboundBase();
            update.setBillId(outboundBase.getBillId());
            update.setReceiptStatus(receiptStatus);
            updateList.add(update);
        }
        if (CollUtil.isEmpty(updateList)) {
            return;
        }
        bizEcommerceOutboundBaseMapper.batchUpdateReceiptStatusByBillId(updateList);
    }

    private BizEcommerceOrderTypeEnum getOrderTypeEnum(Integer sourceOrderType) {
        if (Objects.equals(sourceOrderType, BizEcommerceOrderTypeEnum.ONLINE_ORDER.getBillTypeEnum().getValue())) {
            return BizEcommerceOrderTypeEnum.ONLINE_ORDER;
        }
        if (Objects.equals(sourceOrderType, BizEcommerceOrderTypeEnum.CROSS_BORDER_ORDER.getBillTypeEnum().getValue())) {
            return BizEcommerceOrderTypeEnum.CROSS_BORDER_ORDER;
        }
        return null;
    }
}
